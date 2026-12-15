package com.example.foundit.ui;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.foundit.BuildConfig;
import com.example.foundit.R;
import com.example.foundit.util.Formatters;
import com.example.foundit.util.LocationHelper;
import com.example.foundit.util.MarkerFactory;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.MapStyleOptions;

/**
 * Lets the user choose where an item was lost or found by moving a map under a fixed pin.
 * Starts at the report's pin, else the user's location, else Skopje. Shows the address of
 * the spot as the map stops moving, and returns latitude, longitude and address.
 * Works without location permission.
 */
public class PickLocationActivity extends BaseActivity implements OnMapReadyCallback {

    public static final String EXTRA_LAT = "lat";
    public static final String EXTRA_LNG = "lng";
    public static final String EXTRA_ADDRESS = "address";

    private static final String KEY_LAT = "target_lat";
    private static final String KEY_LNG = "target_lng";
    private static final String KEY_ZOOM = "zoom";
    private static final float DEFAULT_ZOOM = 16f;
    private static final long ADDRESS_DELAY_MS = 400;

    @Nullable
    private GoogleMap map;
    private LatLng target = MapFragment.SKOPJE;
    private float zoom = DEFAULT_ZOOM;
    private boolean hasStartingPoint;      // from the report or from before rotation
    @Nullable
    private String address;
    private int lookupToken;
    private int topInset;

    private View root;
    private View panel;
    private ImageView pin;
    private View locateButton;
    private TextView addressText;
    private TextView coordsText;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable lookup = this::lookUpAddress;

    /** @param lat the report's current pin, or null */
    public static Intent intent(Context context, @Nullable Double lat, @Nullable Double lng) {
        Intent intent = new Intent(context, PickLocationActivity.class);
        if (lat != null && lng != null) {
            intent.putExtra(EXTRA_LAT, lat);
            intent.putExtra(EXTRA_LNG, lng);
        }
        return intent;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_pick_location);
        root = findViewById(R.id.root);
        panel = findViewById(R.id.pickPanel);
        pin = findViewById(R.id.centerPin);
        locateButton = findViewById(R.id.pickLocate);
        addressText = findViewById(R.id.pickAddress);
        coordsText = findViewById(R.id.pickCoords);

        if (savedInstanceState != null && savedInstanceState.containsKey(KEY_LAT)) {
            target = new LatLng(savedInstanceState.getDouble(KEY_LAT), savedInstanceState.getDouble(KEY_LNG));
            zoom = savedInstanceState.getFloat(KEY_ZOOM, DEFAULT_ZOOM);
            hasStartingPoint = true;
        } else if (getIntent().hasExtra(EXTRA_LAT)) {
            target = new LatLng(getIntent().getDoubleExtra(EXTRA_LAT, 0), getIntent().getDoubleExtra(EXTRA_LNG, 0));
            hasStartingPoint = true;
        }

        findViewById(R.id.pickKeyNotice).setVisibility(BuildConfig.HAS_MAPS_KEY ? View.GONE : View.VISIBLE);
        Bitmap pinBitmap = MarkerFactory.pinBitmap(this, R.drawable.ic_place,
                ContextCompat.getColor(this, R.color.primary), true);
        pin.setImageBitmap(pinBitmap);

        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            topInset = bars.top;
            int margin = Math.round(8 * getResources().getDisplayMetrics().density);
            setTopMargin(findViewById(R.id.pickClose), bars.top + margin);
            setTopMargin(findViewById(R.id.pickKeyNotice), bars.top + margin);
            panel.setPadding(panel.getPaddingLeft(), panel.getPaddingTop(), panel.getPaddingRight(),
                    Math.round(16 * getResources().getDisplayMetrics().density) + bars.bottom);
            return insets;
        });
        root.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> layoutAroundPanel());

        findViewById(R.id.pickClose).setOnClickListener(v -> finish());
        findViewById(R.id.pickConfirm).setOnClickListener(v -> confirm());
        locateButton.setOnClickListener(v -> moveToUser(true));
        showCoordinates();

        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager().findFragmentById(R.id.pickMap);
        if (mapFragment != null) mapFragment.getMapAsync(this);
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putDouble(KEY_LAT, target.latitude);
        outState.putDouble(KEY_LNG, target.longitude);
        outState.putFloat(KEY_ZOOM, zoom);
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(lookup);
        super.onDestroy();
    }

    @Override
    @SuppressLint("MissingPermission") // checked by hasPermission()
    public void onMapReady(@NonNull GoogleMap googleMap) {
        map = googleMap;
        try {
            map.setMapStyle(MapStyleOptions.loadRawResourceStyle(this, R.raw.map_style));
        } catch (Resources.NotFoundException ignored) {
            // Default Google style
        }
        map.getUiSettings().setMapToolbarEnabled(false);
        map.getUiSettings().setMyLocationButtonEnabled(false);
        map.getUiSettings().setTiltGesturesEnabled(false);
        layoutAroundPanel();
        map.moveCamera(CameraUpdateFactory.newLatLngZoom(target, zoom));

        map.setOnCameraMoveStartedListener(reason -> {
            handler.removeCallbacks(lookup);
            lookupToken++;
            addressText.setText(R.string.pick_moving);
        });
        map.setOnCameraIdleListener(() -> {
            if (map == null) return;
            target = map.getCameraPosition().target;
            zoom = map.getCameraPosition().zoom;
            showCoordinates();
            handler.removeCallbacks(lookup);
            handler.postDelayed(lookup, ADDRESS_DELAY_MS);
        });

        if (LocationHelper.hasPermission(this)) {
            map.setMyLocationEnabled(true);
            locateButton.setVisibility(View.VISIBLE);
            if (!hasStartingPoint) moveToUser(false);
        }
    }

    /** Keeps the map's centre, and so the pin, in the middle of the part of the map you can see. */
    private void layoutAroundPanel() {
        int width = root.getWidth();
        int height = root.getHeight();
        if (width == 0 || panel.getHeight() == 0) return;
        int panelTop = height - panel.getHeight();
        float tipY = topInset + (panelTop - topInset) / 2f;
        Bitmap bitmap = MarkerFactory.pinBitmap(this, R.drawable.ic_place,
                ContextCompat.getColor(this, R.color.primary), true);
        pin.setTranslationX(0);
        pin.setTranslationY(tipY - height / 2f - bitmap.getHeight() * (MarkerFactory.anchorY(true) - 0.5f));

        ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) locateButton.getLayoutParams();
        int gap = Math.round(16 * getResources().getDisplayMetrics().density);
        if (lp.bottomMargin != panel.getHeight() + gap) {
            lp.bottomMargin = panel.getHeight() + gap;
            locateButton.setLayoutParams(lp);
        }
        if (map != null) map.setPadding(0, topInset, 0, panel.getHeight());
    }

    private void moveToUser(boolean animate) {
        LocationHelper.getCurrentLocation(this, location -> {
            if (location == null || map == null || isFinishing()) return;
            LatLng here = new LatLng(location.getLatitude(), location.getLongitude());
            if (animate) {
                map.animateCamera(CameraUpdateFactory.newLatLngZoom(here, DEFAULT_ZOOM));
            } else {
                map.moveCamera(CameraUpdateFactory.newLatLngZoom(here, DEFAULT_ZOOM));
            }
        });
    }

    private void showCoordinates() {
        coordsText.setText(Formatters.coordinates(target.latitude, target.longitude));
    }

    /** Reverse geocoding runs in the background; only the newest answer is shown. */
    private void lookUpAddress() {
        final int token = ++lookupToken;
        address = null;
        addressText.setText(R.string.pick_looking_up);
        LocationHelper.reverseGeocode(this, target.latitude, target.longitude, result -> {
            if (token != lookupToken || isFinishing()) return;
            address = result;
            addressText.setText(result != null ? result : getString(R.string.pick_no_address));
        });
    }

    private void confirm() {
        Intent data = new Intent();
        data.putExtra(EXTRA_LAT, target.latitude);
        data.putExtra(EXTRA_LNG, target.longitude);
        if (address != null) data.putExtra(EXTRA_ADDRESS, address);
        setResult(Activity.RESULT_OK, data);
        finish();
    }

    private static void setTopMargin(View view, int margin) {
        ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) view.getLayoutParams();
        lp.topMargin = margin;
        view.setLayoutParams(lp);
    }
}
