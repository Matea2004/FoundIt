package com.example.foundit.ui;

import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.ColorRes;
import androidx.annotation.DrawableRes;
import androidx.annotation.IdRes;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.widget.NestedScrollView;
import androidx.core.widget.TextViewCompat;

import com.bumptech.glide.Glide;
import com.example.foundit.R;
import com.example.foundit.data.Categories;
import com.example.foundit.data.ItemDbHelper;
import com.example.foundit.data.UserSession;
import com.example.foundit.model.Item;
import com.example.foundit.util.Background;
import com.example.foundit.util.ContactActions;
import com.example.foundit.util.Formatters;
import com.example.foundit.util.InsetsHelper;
import com.example.foundit.util.ItemStyle;
import com.example.foundit.util.LocationHelper;
import com.example.foundit.util.PhotoStorage;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.io.File;
import java.util.Locale;

/**
 * Shows one report. Opened with an Intent carrying the item's id; the report is then read from SQLite.
 * The person who posted it can edit, delete or mark it returned. Everyone else sees how to
 * contact them: call, text or email, depending on what they left.
 */
public class DetailsActivity extends BaseActivity {

    public static final String EXTRA_ITEM_ID = "item_id";

    private long itemId;
    @Nullable
    private Item item;
    private boolean isOwner;
    private int loadToken;

    public static void start(Context context, long itemId) {
        Intent intent = new Intent(context, DetailsActivity.class);
        intent.putExtra(EXTRA_ITEM_ID, itemId);
        context.startActivity(intent);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_details);

        itemId = getIntent().getLongExtra(EXTRA_ITEM_ID, -1);

        InsetsHelper.marginBelowStatusBar(findViewById(R.id.backButton));
        InsetsHelper.padForSystemBars(findViewById(R.id.sheet), false, true);
        setUpStatusBarBackground();

        findViewById(R.id.backButton).setOnClickListener(v -> finish());
        findViewById(R.id.editButton).setOnClickListener(v -> ReportActivity.startEdit(this, itemId));
        findViewById(R.id.deleteButton).setOnClickListener(v -> confirmDelete());

        bindAction(R.id.actionDirections, R.drawable.ic_directions, R.string.action_directions, v -> {
            if (item != null && !LocationHelper.openInMaps(this, item)) {
                Toast.makeText(this, R.string.no_maps_app, Toast.LENGTH_SHORT).show();
            }
        });
        bindAction(R.id.actionContact, R.drawable.ic_sms, R.string.action_contact, v -> scrollToContact());
        bindAction(R.id.actionReturned, R.drawable.ic_check, R.string.action_mark_returned, v -> toggleReturned());
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Reload in case the report was just edited.
        final int token = ++loadToken;
        final Context app = getApplicationContext();
        Background.run(() -> {
            Item loaded = ItemDbHelper.getInstance(app).getById(itemId);
            Background.onMain(() -> {
                if (token != loadToken || isFinishing() || isDestroyed()) return;
                if (loaded == null) {
                    finish();
                    return;
                }
                item = loaded;
                isOwner = loaded.isOwnedBy(new UserSession(this).getEmail());
                bind(loaded);
            });
        });
    }

    private void bind(Item item) {
        // Header: the photo, or the category icon on the status colour.
        View header = findViewById(R.id.header);
        ImageView headerIcon = findViewById(R.id.headerIcon);
        ImageView headerPhoto = findViewById(R.id.headerPhoto);
        View scrim = findViewById(R.id.headerScrim);
        if (item.hasPhoto()) {
            headerPhoto.setVisibility(View.VISIBLE);
            scrim.setVisibility(View.VISIBLE);
            Glide.with(this).load(new File(item.getPhotoPath())).centerCrop().into(headerPhoto);
        } else {
            Glide.with(this).clear(headerPhoto);
            headerPhoto.setVisibility(View.GONE);
            scrim.setVisibility(View.GONE);
            header.setBackgroundColor(ContextCompat.getColor(this, ItemStyle.tint(item)));
            headerIcon.setImageResource(Categories.icon(item.getCategory()));
            ItemStyle.tintImage(headerIcon, ItemStyle.color(item));
        }
        updateStatusBarIcons();

        ItemStyle.bindStatusPill(findViewById(R.id.detailStatus), item);
        ((TextView) findViewById(R.id.detailTitle)).setText(item.getTitle());
        ((TextView) findViewById(R.id.detailSubtitle)).setText(
                getString(R.string.dot_separated, item.getLocation(), Formatters.relativeDay(item.getDate())));

        String description = item.getDescription();
        ((TextView) findViewById(R.id.detailDescription)).setText(
                description == null || description.trim().isEmpty() ? getString(R.string.no_description) : description);

        bindRow(R.id.rowCategory, R.drawable.ic_tag, R.color.icon_orange, R.string.row_category, item.getCategory());
        bindRow(R.id.rowDate, R.drawable.ic_calendar, R.color.lost,
                item.isLost() ? R.string.row_date_lost : R.string.row_date_found, Formatters.date(item.getDate()));
        bindRow(R.id.rowLocation, R.drawable.ic_place, R.color.primary, R.string.row_location, item.getLocation());
        View coordsRow = findViewById(R.id.rowCoordinates);
        if (item.hasCoordinates()) {
            coordsRow.setVisibility(View.VISIBLE);
            bindRow(R.id.rowCoordinates, R.drawable.ic_my_location, R.color.icon_teal, R.string.row_coordinates,
                    Formatters.coordinates(item.getLatitude(), item.getLongitude()));
        } else {
            coordsRow.setVisibility(View.GONE);
        }
        bindRow(R.id.rowReporter, R.drawable.ic_person, R.color.icon_gray, R.string.row_reporter, reporterName(item));

        // Owners manage the report; everyone else can contact the owner.
        findViewById(R.id.actionContact).setVisibility(isOwner ? View.GONE : View.VISIBLE);
        findViewById(R.id.actionReturned).setVisibility(isOwner ? View.VISIBLE : View.GONE);
        findViewById(R.id.editButton).setVisibility(isOwner ? View.VISIBLE : View.GONE);
        findViewById(R.id.deleteButton).setVisibility(isOwner ? View.VISIBLE : View.GONE);
        if (isOwner) {
            bindOwnCard(item);
        } else {
            bindContact(item);
        }

        // "Mark Returned" becomes a filled "Returned" state once done; tapping it again undoes it.
        View returnedTile = findViewById(R.id.actionReturned);
        TextView returnedLabel = returnedTile.findViewById(R.id.actionLabel);
        returnedLabel.setText(item.isReturned() ? R.string.action_returned : R.string.action_mark_returned);
        returnedTile.setContentDescription(getString(item.isReturned()
                ? R.string.action_undo_returned : R.string.action_mark_returned));
        tintTile(returnedLabel, item.isReturned() ? R.color.returned : R.color.primary);
    }

    private void tintTile(TextView label, @ColorRes int color) {
        ColorStateList tint = ColorStateList.valueOf(ContextCompat.getColor(this, color));
        label.setTextColor(tint);
        TextViewCompat.setCompoundDrawableTintList(label, tint);
    }

    // ---------- Contact ----------

    /** Name, number and the Call / Message / Email buttons, showing only what the reporter left. */
    private void bindContact(Item item) {
        findViewById(R.id.ownCard).setVisibility(View.GONE);
        TextView header = findViewById(R.id.contactHeader);
        header.setVisibility(View.VISIBLE);
        header.setText(item.isLost() ? R.string.contact_header_owner : R.string.contact_header_finder);
        findViewById(R.id.contactCard).setVisibility(View.VISIBLE);

        String name = reporterName(item);
        ((TextView) findViewById(R.id.contactName)).setText(name);
        ((TextView) findViewById(R.id.contactInitials)).setText(initial(name));
        ((TextView) findViewById(R.id.contactRole)).setText(
                item.isLost() ? R.string.contact_role_owner : R.string.contact_role_finder);

        String phone = item.getReporterPhone();
        String email = item.getReporterEmail();
        boolean hasPhone = phone != null && !phone.trim().isEmpty();
        boolean hasEmail = email != null && !email.trim().isEmpty();

        TextView phoneLine = findViewById(R.id.contactPhone);
        TextView emailLine = findViewById(R.id.contactEmail);
        phoneLine.setVisibility(hasPhone ? View.VISIBLE : View.GONE);
        phoneLine.setText(phone);
        emailLine.setVisibility(hasEmail ? View.VISIBLE : View.GONE);
        emailLine.setText(email);

        View call = findViewById(R.id.contactCall);
        View sms = findViewById(R.id.contactSms);
        View mail = findViewById(R.id.contactMail);
        call.setVisibility(hasPhone ? View.VISIBLE : View.GONE);
        sms.setVisibility(hasPhone ? View.VISIBLE : View.GONE);
        mail.setVisibility(hasEmail ? View.VISIBLE : View.GONE);
        findViewById(R.id.contactActions).setVisibility(hasPhone || hasEmail ? View.VISIBLE : View.GONE);

        String message = contactMessage(item, name);
        call.setOnClickListener(v -> ContactActions.launch(v, ContactActions.dial(phone), phone, R.string.copied_phone));
        sms.setOnClickListener(v -> ContactActions.launch(v, ContactActions.sms(phone, message), phone, R.string.copied_phone));
        mail.setOnClickListener(v -> ContactActions.launch(v,
                ContactActions.email(email, getString(R.string.contact_subject, item.getTitle()), message),
                email, R.string.copied_email));

        ((TextView) findViewById(R.id.contactNote)).setText(hasPhone || hasEmail
                ? R.string.contact_note : R.string.no_contact);
    }

    private void bindOwnCard(Item item) {
        findViewById(R.id.contactHeader).setVisibility(View.GONE);
        findViewById(R.id.contactCard).setVisibility(View.GONE);
        findViewById(R.id.ownCard).setVisibility(View.VISIBLE);
        String phone = item.getReporterPhone();
        String reach = phone != null && !phone.trim().isEmpty()
                ? getString(R.string.own_report_reach_both, phone, item.getReporterEmail())
                : getString(R.string.own_report_reach_email, item.getReporterEmail());
        ((TextView) findViewById(R.id.ownText)).setText(reach);
    }

    /**
     * The text put into the message or email. On a lost report the reader may have found it;
     * on a found report the reader may be the owner.
     */
    private String contactMessage(Item item, String name) {
        String date = Formatters.date(item.getDate());
        String firstName = name.trim().split("\\s+")[0];
        return getString(item.isLost() ? R.string.contact_message_found_it : R.string.contact_message_its_mine,
                firstName, item.getTitle(), item.getLocation(), date);
    }

    private void scrollToContact() {
        NestedScrollView scroll = findViewById(R.id.scroll);
        View header = findViewById(R.id.contactHeader);
        scroll.smoothScrollTo(0, findViewById(R.id.sheet).getTop() + header.getTop());
    }

    private String reporterName(Item item) {
        String name = item.getReporterName();
        return name == null || name.trim().isEmpty() ? getString(R.string.community) : name;
    }

    private static String initial(String name) {
        String trimmed = name.trim();
        return trimmed.isEmpty() ? "" : trimmed.substring(0, 1).toUpperCase(Locale.getDefault());
    }

    // ---------- Layout helpers ----------

    /** Gives the status bar a solid background once the content sheet scrolls up under it. */
    private void setUpStatusBarBackground() {
        View statusBarBg = findViewById(R.id.statusBarBg);
        View header = findViewById(R.id.header);
        ViewCompat.setOnApplyWindowInsetsListener(statusBarBg, (v, insets) -> {
            ViewGroup.LayoutParams lp = v.getLayoutParams();
            lp.height = insets.getInsets(WindowInsetsCompat.Type.systemBars()).top;
            v.setLayoutParams(lp);
            return insets;
        });
        float fadeDistance = 48 * getResources().getDisplayMetrics().density;
        NestedScrollView scroll = findViewById(R.id.scroll);
        scroll.setOnScrollChangeListener((NestedScrollView.OnScrollChangeListener) (v, x, y, oldX, oldY) -> {
            float fadeStart = header.getHeight() - statusBarBg.getHeight() - 2 * fadeDistance;
            float alpha = Math.max(0f, Math.min(1f, (y - fadeStart) / fadeDistance));
            if (alpha != statusBarBg.getAlpha()) {
                statusBarBg.setAlpha(alpha);
                updateStatusBarIcons();
            }
        });
    }

    /** White icons over a photo (it has a dark scrim); otherwise follow light/dark theme. */
    private void updateStatusBarIcons() {
        boolean nightMode = (getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        boolean overPhoto = item != null && item.hasPhoto() && findViewById(R.id.statusBarBg).getAlpha() < 0.5f;
        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView())
                .setAppearanceLightStatusBars(!nightMode && !overPhoto);
    }

    private void bindAction(@IdRes int tileId, @DrawableRes int icon, @StringRes int label, View.OnClickListener click) {
        View tile = findViewById(tileId);
        TextView text = tile.findViewById(R.id.actionLabel);
        text.setCompoundDrawablesRelativeWithIntrinsicBounds(0, icon, 0, 0);
        text.setText(label);
        tintTile(text, R.color.primary);
        tile.setOnClickListener(click);
    }

    private void bindRow(@IdRes int rowId, @DrawableRes int icon, @ColorRes int color, @StringRes int label, String value) {
        View row = findViewById(rowId);
        ((ImageView) row.findViewById(R.id.rowIcon)).setImageResource(icon);
        ItemStyle.tintBackground(row.findViewById(R.id.rowIconBg), color);
        ((TextView) row.findViewById(R.id.rowLabel)).setText(label);
        ((TextView) row.findViewById(R.id.rowValue)).setText(value);
    }

    // ---------- Owner actions ----------

    private void toggleReturned() {
        if (item == null || !isOwner) return;
        final long id = item.getId();
        final boolean nowReturned = !item.isReturned();
        final Context app = getApplicationContext();
        Background.run(() -> {
            boolean ok = ItemDbHelper.getInstance(app).setReturned(id, nowReturned);
            Background.onMain(() -> {
                if (!ok || isFinishing() || isDestroyed() || item == null) return;
                item.setReturned(nowReturned);
                bind(item);
                Toast.makeText(this, nowReturned ? R.string.marked_returned : R.string.marked_not_returned,
                        Toast.LENGTH_SHORT).show();
            });
        });
    }

    private void confirmDelete() {
        if (item == null || !isOwner) return;
        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.delete_title)
                .setMessage(R.string.delete_message)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete, (d, which) -> deleteItem())
                .show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(ContextCompat.getColor(this, R.color.lost));
    }

    private void deleteItem() {
        if (item == null) return;
        final Item doomed = item;
        final Context app = getApplicationContext();
        Background.run(() -> {
            boolean ok = ItemDbHelper.getInstance(app).delete(doomed.getId());
            if (ok) PhotoStorage.delete(doomed.getPhotoPath());
            Background.onMain(() -> {
                if (!ok) return;
                Toast.makeText(app, R.string.report_deleted, Toast.LENGTH_SHORT).show();
                if (!isFinishing()) finish();
            });
        });
    }
}
