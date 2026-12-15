package com.example.foundit.ui;

import android.animation.Animator;
import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.animation.ValueAnimator;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.PointF;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.LinearInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.foundit.R;
import com.example.foundit.data.Categories;
import com.example.foundit.data.UserSession;
import com.example.foundit.ui.widget.AuthBackdrop;
import com.example.foundit.ui.widget.ConnectorView;
import com.example.foundit.util.Formatters;
import com.example.foundit.util.InsetsHelper;
import com.example.foundit.util.MarkerFactory;

import java.util.ArrayList;
import java.util.List;

/**
 * Sign-in screen. Over an aerial photo, a short three-scene story plays on a loop:
 * 1. someone loses something (red pin),
 * 2. someone nearby finds it (green pin, connected by a line),
 * 3. it goes back to its owner (the pins merge into one).
 * Progress bars at the top show which scene is playing.
 */
public class LoginActivity extends BaseActivity {

    private static final long SCENE = 2800;          // length of one scene
    private static final long FADE = 500;            // fade between loops

    /** The items the story cycles through. */
    private static final StoryItem[] STORY = {
            new StoryItem(Categories.WALLETS, R.string.story_wallet, 300),
            new StoryItem(Categories.PHONES, R.string.story_phone, 450),
            new StoryItem(Categories.BAGS, R.string.story_backpack, 200),
            new StoryItem(Categories.KEYS, R.string.story_keychain, 600),
    };

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final List<Animator> running = new ArrayList<>();
    private ObjectAnimator drift;
    private int loop;
    private int topInset;

    private View root;
    private View storyLayer;
    private View storyHeader;
    private View brandRow;
    private TextView caption;
    private View[] barFills;
    private ConnectorView connector;
    private ImageView pinA;
    private ImageView pinB;
    private ImageView pinMerged;
    private View pulseA;
    private View pulseB;
    private View burst;
    private View bubbleA;
    private View bubbleB;
    private View badge;

    // Positions for the current loop
    private PointF pointA;
    private PointF pointB;
    private PointF meet;
    private StoryItem item;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        UserSession session = new UserSession(this);
        if (session.isLoggedIn()) {
            openMain();
            return;
        }

        setContentView(R.layout.activity_login);
        AuthBackdrop.useLightBars(this);
        findStoryViews();

        InsetsHelper.padForSystemBars(findViewById(R.id.scroll), true, true);
        // Keep the progress bars below the status bar; hide the story while typing.
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            topInset = insets.getInsets(WindowInsetsCompat.Type.systemBars()).top;
            storyHeader.setPadding(storyHeader.getPaddingLeft(), topInset + Math.round(dp(12)),
                    storyHeader.getPaddingRight(), 0);
            boolean keyboard = insets.isVisible(WindowInsetsCompat.Type.ime());
            storyLayer.animate().alpha(keyboard ? 0f : 1f).setDuration(200).start();
            return insets;
        });

        drift = AuthBackdrop.startDrift(findViewById(R.id.authPhoto));
        AuthBackdrop.animateEntrance(findViewById(R.id.content), 150);
        handler.postDelayed(this::playLoop, 900);

        EditText email = findViewById(R.id.email);
        EditText password = findViewById(R.id.password);
        findViewById(R.id.loginButton).setOnClickListener(v -> {
            String e = email.getText().toString().trim();
            String p = password.getText().toString();
            if (e.isEmpty() || p.isEmpty()) {
                Toast.makeText(this, R.string.error_fill_login, Toast.LENGTH_SHORT).show();
            } else if (session.login(e, p)) {
                openMain();
            } else {
                Toast.makeText(this, R.string.error_bad_login, Toast.LENGTH_LONG).show();
            }
        });
        findViewById(R.id.registerLink).setOnClickListener(v ->
                startActivity(new Intent(this, RegisterActivity.class)));
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        stopRunning();
        if (drift != null) drift.cancel();
        super.onDestroy();
    }

    private void openMain() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }

    private void findStoryViews() {
        root = findViewById(R.id.root);
        storyLayer = findViewById(R.id.storyLayer);
        storyHeader = findViewById(R.id.storyHeader);
        brandRow = findViewById(R.id.brandRow);
        caption = findViewById(R.id.storyCaption);
        barFills = new View[]{
                findViewById(R.id.bar1).findViewById(R.id.barFill),
                findViewById(R.id.bar2).findViewById(R.id.barFill),
                findViewById(R.id.bar3).findViewById(R.id.barFill)
        };
        connector = findViewById(R.id.connector);
        pinA = findViewById(R.id.pinA);
        pinB = findViewById(R.id.pinB);
        pinMerged = findViewById(R.id.pinMerged);
        pulseA = findViewById(R.id.pulseA);
        pulseB = findViewById(R.id.pulseB);
        burst = findViewById(R.id.burst);
        bubbleA = findViewById(R.id.bubbleA);
        bubbleB = findViewById(R.id.bubbleB);
        badge = findViewById(R.id.badge);
    }

    // ---------- The loop ----------

    private void playLoop() {
        if (isFinishing()) return;
        handler.removeCallbacksAndMessages(null);
        if (!prepareLoop()) {
            storyLayer.setVisibility(View.GONE);   // not enough room (small screen)
            return;
        }
        storyLayer.setVisibility(View.VISIBLE);
        sceneLost();
        handler.postDelayed(this::sceneFound, SCENE);
        handler.postDelayed(this::sceneReturned, 2 * SCENE);
        handler.postDelayed(this::fadeOutLoop, 3 * SCENE);
        handler.postDelayed(this::playLoop, 3 * SCENE + FADE);
    }

    /** Works out where everything goes for this loop. Returns false if there isn't room. */
    private boolean prepareLoop() {
        stopRunning();
        item = STORY[loop % STORY.length];
        boolean flip = loop % 2 == 1;   // alternate sides so the loop doesn't look repetitive
        loop++;

        int[] rootPos = new int[2];
        int[] brandPos = new int[2];
        root.getLocationInWindow(rootPos);
        brandRow.getLocationInWindow(brandPos);
        float top = storyHeader.getBottom() + dp(12);
        float bottom = brandPos[1] - rootPos[1] - dp(20);
        float width = root.getWidth();
        float height = bottom - top;
        if (height < dp(230)) return false;

        pointA = new PointF(width * (flip ? 0.70f : 0.30f), top + height * 0.46f);
        pointB = new PointF(width * (flip ? 0.30f : 0.70f), top + height * 0.94f);
        meet = new PointF((pointA.x + pointB.x) / 2f, (pointA.y + pointB.y) / 2f + dp(8));

        int lost = ContextCompat.getColor(this, R.color.lost);
        int found = ContextCompat.getColor(this, R.color.found);
        int returned = ContextCompat.getColor(this, R.color.returned);
        placePin(pinA, MarkerFactory.pinBitmap(this, Categories.icon(item.category), lost, true), pointA);
        placePin(pinB, MarkerFactory.pinBitmap(this, Categories.icon(item.category), found, true), pointB);
        placePin(pinMerged, MarkerFactory.pinBitmap(this, R.drawable.ic_check, returned, true), meet);
        placeCentered(pulseA, pointA);
        placeCentered(pulseB, pointB);
        placeCentered(burst, meet);

        String name = getString(item.name);
        String title = Character.toUpperCase(name.charAt(0)) + name.substring(1);
        bindBubble(bubbleA, title, getString(R.string.story_lost_bubble), lost);
        bindBubble(bubbleB, title, getString(R.string.story_found_bubble, Formatters.distance(item.meters)), found);
        placeAbove(bubbleA, pinA, pointA, width);
        placeAbove(bubbleB, pinB, pointB, width);

        connector.setPoints(pointA.x, pointA.y, pointB.x, pointB.y);
        connector.setProgress(0f);

        measure(badge);
        badge.setX(clampX(meet.x - badge.getMeasuredWidth() / 2f, badge.getMeasuredWidth(), width));
        badge.setY(meet.y - pinMerged.getLayoutParams().height * MarkerFactory.anchorY(true)
                - badge.getMeasuredHeight() - dp(8));

        for (View v : new View[]{pinA, pinB, pinMerged, pulseA, pulseB, burst, bubbleA, bubbleB, badge}) {
            v.animate().cancel();
            v.setAlpha(0f);
        }
        for (View fill : barFills) {
            fill.animate().cancel();
            fill.setPivotX(0f);
            fill.setScaleX(0f);
        }
        return true;
    }

    /** Scene 1: someone loses something. */
    private void sceneLost() {
        startBar(0);
        showCaption(getString(R.string.story_lost, getString(item.name)));
        dropPin(pinA, 200);
        pulse(pulseA, 550);
        popIn(bubbleA, 800);
    }

    /** Scene 2: someone nearby finds it. */
    private void sceneFound() {
        startBar(1);
        showCaption(getString(R.string.story_found));
        dropPin(pinB, 100);
        pulse(pulseB, 450);
        popIn(bubbleB, 650);

        ValueAnimator line = ValueAnimator.ofFloat(0f, 1f);
        line.addUpdateListener(a -> connector.setProgress((float) a.getAnimatedValue()));
        line.setStartDelay(1000);
        line.setDuration(800);
        line.setInterpolator(new AccelerateDecelerateInterpolator());
        start(line);
    }

    /** Scene 3: the two pins come together and it's returned. */
    private void sceneReturned() {
        startBar(2);
        showCaption(getString(R.string.story_returned));
        stopRunning();   // stop the pulsing rings

        for (View v : new View[]{bubbleA, bubbleB, pulseA, pulseB}) {
            v.animate().alpha(0f).setStartDelay(0).setDuration(220).start();
        }
        ValueAnimator line = ValueAnimator.ofFloat(1f, 0f);
        line.addUpdateListener(a -> connector.setProgress((float) a.getAnimatedValue()));
        line.setDuration(350);
        start(line);

        float pinHeight = pinA.getLayoutParams().height;
        float pinWidth = pinA.getLayoutParams().width;
        float targetX = meet.x - pinWidth / 2f;
        float targetY = meet.y - pinHeight * MarkerFactory.anchorY(true);
        for (ImageView pin : new ImageView[]{pinA, pinB}) {
            pin.animate().x(targetX).y(targetY)
                    .setStartDelay(250).setDuration(520)
                    .setInterpolator(new AccelerateDecelerateInterpolator())
                    .withEndAction(() -> pin.animate().alpha(0f).setStartDelay(0).setDuration(120).start())
                    .start();
        }

        pinMerged.setScaleX(0.4f);
        pinMerged.setScaleY(0.4f);
        pinMerged.setPivotX(pinMerged.getLayoutParams().width / 2f);
        pinMerged.setPivotY(pinHeight * MarkerFactory.anchorY(true));
        pinMerged.animate().alpha(1f).scaleX(1f).scaleY(1f)
                .setStartDelay(760).setDuration(480)
                .setInterpolator(new OvershootInterpolator(2.4f)).start();

        burst.setScaleX(0.4f);
        burst.setScaleY(0.4f);
        ObjectAnimator ring = ObjectAnimator.ofPropertyValuesHolder(burst,
                PropertyValuesHolder.ofFloat(View.SCALE_X, 0.4f, 2.8f),
                PropertyValuesHolder.ofFloat(View.SCALE_Y, 0.4f, 2.8f),
                PropertyValuesHolder.ofFloat(View.ALPHA, 0.9f, 0f));
        ring.setStartDelay(780);
        ring.setDuration(900);
        ring.setInterpolator(new DecelerateInterpolator());
        start(ring);

        popIn(badge, 1050);
    }

    private void fadeOutLoop() {
        stopRunning();
        for (View v : new View[]{pinA, pinB, pinMerged, badge, caption, bubbleA, bubbleB}) {
            v.animate().alpha(0f).setStartDelay(0).setDuration(FADE - 100).start();
        }
    }

    // ---------- Building blocks ----------

    private void startBar(int index) {
        for (int i = 0; i < index; i++) {
            barFills[i].animate().cancel();
            barFills[i].setScaleX(1f);
        }
        barFills[index].animate().scaleX(1f).setStartDelay(0).setDuration(SCENE)
                .setInterpolator(new LinearInterpolator()).start();
    }

    private void showCaption(String text) {
        float shift = dp(8);
        caption.animate().cancel();
        caption.animate().alpha(0f).translationY(-shift).setStartDelay(0).setDuration(160)
                .withEndAction(() -> {
                    caption.setText(text);
                    caption.setTranslationY(shift);
                    caption.animate().alpha(1f).translationY(0f).setDuration(340)
                            .setInterpolator(new DecelerateInterpolator(2f)).start();
                })
                .start();
    }

    /** Drops the pin into the position set by placePin(), from a little above it. */
    private void dropPin(ImageView pin, long delay) {
        float restingY = pin.getTranslationY();
        pin.setAlpha(0f);
        pin.setTranslationY(restingY - dp(44));
        pin.animate().alpha(1f).translationY(restingY)
                .setStartDelay(delay).setDuration(560)
                .setInterpolator(new OvershootInterpolator(1.8f)).start();
    }

    /** Fades and scales a view in with a small bounce, growing from its bottom edge. */
    private void popIn(View view, long delay) {
        measure(view);
        view.setPivotX(view.getMeasuredWidth() / 2f);
        view.setPivotY(view.getMeasuredHeight());
        view.setScaleX(0.8f);
        view.setScaleY(0.8f);
        view.animate().alpha(1f).scaleX(1f).scaleY(1f)
                .setStartDelay(delay).setDuration(380)
                .setInterpolator(new OvershootInterpolator(1.6f)).start();
    }

    /** A soft ring that keeps expanding from the pin's tip. */
    private void pulse(View ring, long delay) {
        ObjectAnimator anim = ObjectAnimator.ofPropertyValuesHolder(ring,
                PropertyValuesHolder.ofFloat(View.SCALE_X, 0.3f, 1.7f),
                PropertyValuesHolder.ofFloat(View.SCALE_Y, 0.3f, 1.7f),
                PropertyValuesHolder.ofFloat(View.ALPHA, 0.8f, 0f));
        anim.setStartDelay(delay);
        anim.setDuration(1700);
        anim.setRepeatCount(ValueAnimator.INFINITE);
        anim.setInterpolator(new DecelerateInterpolator());
        start(anim);
    }

    private void bindBubble(View bubble, String title, String subtitle, int color) {
        ((TextView) bubble.findViewById(R.id.bubbleTitle)).setText(title);
        TextView sub = bubble.findViewById(R.id.bubbleSubtitle);
        sub.setText(subtitle);
        sub.setTextColor(color);
    }

    /** Positions a pin so the tip of its tail sits exactly on the point. */
    private void placePin(ImageView pin, Bitmap bitmap, PointF tip) {
        pin.setImageBitmap(bitmap);
        ViewGroup.LayoutParams lp = pin.getLayoutParams();
        lp.width = bitmap.getWidth();
        lp.height = bitmap.getHeight();
        pin.setLayoutParams(lp);
        pin.setScaleX(1f);
        pin.setScaleY(1f);
        pin.setX(tip.x - bitmap.getWidth() / 2f);
        pin.setY(tip.y - bitmap.getHeight() * MarkerFactory.anchorY(true));
    }

    /** Puts a bubble just above a pin, kept inside the screen. */
    private void placeAbove(View bubble, ImageView pin, PointF tip, float screenWidth) {
        measure(bubble);
        float pinTop = tip.y - pin.getLayoutParams().height * MarkerFactory.anchorY(true);
        bubble.setX(clampX(tip.x - bubble.getMeasuredWidth() / 2f, bubble.getMeasuredWidth(), screenWidth));
        bubble.setY(pinTop - bubble.getMeasuredHeight() + dp(2));
    }

    private void placeCentered(View view, PointF point) {
        int size = view.getLayoutParams().width;
        view.setX(point.x - size / 2f);
        view.setY(point.y - size / 2f);
    }

    private float clampX(float x, float viewWidth, float screenWidth) {
        return Math.max(dp(16), Math.min(screenWidth - viewWidth - dp(16), x));
    }

    private static void measure(View view) {
        view.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED);
    }

    private void start(Animator animator) {
        running.add(animator);
        animator.start();
    }

    private void stopRunning() {
        for (Animator animator : running) {
            animator.cancel();
        }
        running.clear();
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }

    /** One item the story is about. */
    private static final class StoryItem {
        final String category;
        @StringRes
        final int name;
        final float meters;   // how far away the finder is

        StoryItem(String category, @StringRes int name, float meters) {
            this.category = category;
            this.name = name;
            this.meters = meters;
        }
    }
}
