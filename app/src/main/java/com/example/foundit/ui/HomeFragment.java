package com.example.foundit.ui;

import android.content.Context;
import android.content.Intent;
import android.content.res.Resources;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.ColorRes;
import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.foundit.BuildConfig;
import com.example.foundit.R;
import com.example.foundit.adapter.RecentAdapter;
import com.example.foundit.data.ItemDbHelper;
import com.example.foundit.data.UserSession;
import com.example.foundit.model.Item;
import com.example.foundit.util.Background;
import com.example.foundit.util.Formatters;
import com.example.foundit.util.InsetsHelper;
import com.example.foundit.util.ItemStyle;
import com.example.foundit.util.LocationHelper;
import com.example.foundit.util.MarkerFactory;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.MapView;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.LatLngBounds;
import com.google.android.gms.maps.model.MapStyleOptions;
import com.google.android.gms.maps.model.MarkerOptions;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/**
 * Home: a short overview instead of another list. Greeting, a map preview of nearby
 * reports, quick buttons to report something, the newest reports, and how many items
 * have been returned.
 */
public class HomeFragment extends Fragment {

    private static final int RECENT_COUNT = 6;
    private static final float NEARBY_METERS = 2000f;

    private MapView miniMap;
    @Nullable
    private GoogleMap map;
    private RecentAdapter recentAdapter;
    private TextView mapCardTitle;
    private TextView returnedTitle;
    @Nullable
    private List<Item> items;
    @Nullable
    private List<Item> pinnedItems;   // what the mini map currently shows
    private int loadToken;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View root = inflater.inflate(R.layout.fragment_home, container, false);
        InsetsHelper.padForSystemBars(root, true, false);

        UserSession session = new UserSession(requireContext());
        String name = session.getName().trim();
        String firstName = name.isEmpty() ? "" : name.split("\\s+")[0];
        ((TextView) root.findViewById(R.id.homeDate)).setText(Formatters.longToday());
        ((TextView) root.findViewById(R.id.homeGreeting)).setText(getString(greeting(), firstName));
        ((TextView) root.findViewById(R.id.homeInitials)).setText(firstName.isEmpty()
                ? getString(R.string.no_initials)
                : firstName.substring(0, 1).toUpperCase(Locale.getDefault()));
        root.findViewById(R.id.homeAvatar).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), ProfileActivity.class)));

        mapCardTitle = root.findViewById(R.id.mapCardTitle);
        returnedTitle = root.findViewById(R.id.returnedTitle);
        root.findViewById(R.id.mapCard).setOnClickListener(v -> openMapTab());

        bindActionCard(root.findViewById(R.id.tileLost), R.drawable.ic_lost, R.color.lost,
                R.string.home_lost_title, R.string.home_lost_sub,
                v -> ReportActivity.startNew(requireContext(), Item.TYPE_LOST));
        bindActionCard(root.findViewById(R.id.tileFound), R.drawable.ic_found, R.color.found,
                R.string.home_found_title, R.string.home_found_sub,
                v -> ReportActivity.startNew(requireContext(), Item.TYPE_FOUND));

        recentAdapter = new RecentAdapter();
        RecyclerView recent = root.findViewById(R.id.recentList);
        recent.setLayoutManager(new LinearLayoutManager(requireContext(), RecyclerView.HORIZONTAL, false));
        recent.setAdapter(recentAdapter);

        // Map preview in lite mode (a static, cheap map image).
        // Without a Maps key the map would be blank, so show the aerial photo instead.
        miniMap = root.findViewById(R.id.miniMap);
        miniMap.onCreate(null);
        if (!BuildConfig.HAS_MAPS_KEY) {
            miniMap.setVisibility(View.GONE);
            root.findViewById(R.id.mapFallback).setVisibility(View.VISIBLE);
            return root;
        }
        miniMap.getMapAsync(googleMap -> {
            map = googleMap;
            try {
                map.setMapStyle(MapStyleOptions.loadRawResourceStyle(requireContext(), R.raw.map_style));
            } catch (Resources.NotFoundException ignored) {
                // Default style
            }
            map.getUiSettings().setMapToolbarEnabled(false);
            map.setOnMapClickListener(latLng -> openMapTab());
            map.setOnMarkerClickListener(marker -> {
                openMapTab();
                return true;
            });
            showPinsOnMiniMap();
        });
        return root;
    }

    @Override
    public void onResume() {
        super.onResume();
        miniMap.onResume();
        reload();
    }

    @Override
    public void onPause() {
        miniMap.onPause();
        super.onPause();
    }

    @Override
    public void onDestroyView() {
        miniMap.onDestroy();
        map = null;
        pinnedItems = null;
        super.onDestroyView();
    }

    @Override
    public void onLowMemory() {
        super.onLowMemory();
        if (miniMap != null) miniMap.onLowMemory();
    }

    private void reload() {
        final int token = ++loadToken;
        final Context app = requireContext().getApplicationContext();
        Background.run(() -> {
            ItemDbHelper db = ItemDbHelper.getInstance(app);
            List<Item> all = db.getAll();
            int returned = db.countReturned();
            Background.onMain(() -> {
                if (token == loadToken && getView() != null) show(all, returned);
            });
        });
    }

    private void show(List<Item> all, int returned) {
        items = all;

        // Newest posts first (when they were reported, not when the item was lost), open reports only
        List<Item> recent = new ArrayList<>();
        for (Item item : all) {
            if (!item.isReturned()) recent.add(item);
        }
        recent.sort((a, b) -> Long.compare(b.getCreatedAt(), a.getCreatedAt()));
        recentAdapter.submitList(new ArrayList<>(recent.subList(0, Math.min(RECENT_COUNT, recent.size()))));

        returnedTitle.setText(returned == 0 ? getString(R.string.home_returned_none)
                : getResources().getQuantityString(R.plurals.home_returned, returned, returned));

        int onMap = 0;
        for (Item item : all) {
            if (item.hasCoordinates()) onMap++;
        }
        mapCardTitle.setText(getResources().getQuantityString(R.plurals.reports_on_map, onMap, onMap));
        countNearby();
        showPinsOnMiniMap();
    }

    /** With location permission, says how many reports are within 2 km. */
    private void countNearby() {
        if (!LocationHelper.hasPermission(requireContext())) return;
        LocationHelper.getCurrentLocation(requireContext(), location -> {
            if (!isAdded() || getView() == null || location == null || items == null) return;
            int nearby = 0;
            for (Item item : items) {
                if (item.hasCoordinates() && !item.isReturned()
                        && LocationHelper.distanceMeters(location.getLatitude(), location.getLongitude(),
                        item.getLatitude(), item.getLongitude()) <= NEARBY_METERS) {
                    nearby++;
                }
            }
            mapCardTitle.setText(getResources().getQuantityString(R.plurals.reports_nearby, nearby, nearby));
        });
    }

    /** Redraws the preview pins, but only when the reports actually changed. */
    private void showPinsOnMiniMap() {
        if (map == null || items == null || samePins(pinnedItems, items)) return;
        pinnedItems = items;
        map.clear();
        LatLngBounds.Builder bounds = new LatLngBounds.Builder();
        int count = 0;
        for (Item item : items) {
            if (!item.hasCoordinates() || item.isReturned()) continue;
            LatLng position = new LatLng(item.getLatitude(), item.getLongitude());
            map.addMarker(new MarkerOptions()
                    .position(position)
                    .icon(MarkerFactory.pin(requireContext(), item, false))
                    .anchor(0.5f, MarkerFactory.anchorY(false)));
            bounds.include(position);
            count++;
        }
        // Keep pins clear of the "Near you" text at the top of the card.
        float density = getResources().getDisplayMetrics().density;
        map.setPadding(0, Math.round(64 * density), 0, 0);
        if (count > 1) {
            int padding = Math.round(40 * density);
            miniMap.post(() -> {
                if (map != null) {
                    try {
                        map.moveCamera(CameraUpdateFactory.newLatLngBounds(bounds.build(), padding));
                        // Lite mode only uses whole zoom levels and rounds in, so step out once.
                        map.moveCamera(CameraUpdateFactory.zoomBy(-1f));
                    } catch (IllegalStateException ignored) {
                        // Not laid out yet
                    }
                }
            });
        } else {
            map.moveCamera(CameraUpdateFactory.newLatLngZoom(MapFragment.SKOPJE, 13f));
        }
    }

    private static boolean samePins(@Nullable List<Item> a, List<Item> b) {
        if (a == null || a.size() != b.size()) return false;
        for (int i = 0; i < a.size(); i++) {
            if (!a.get(i).sameContentAs(b.get(i))) return false;
        }
        return true;
    }

    private void openMapTab() {
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).openTab(R.id.nav_map);
        }
    }

    private void bindActionCard(View card, @DrawableRes int icon, @ColorRes int color,
                                @StringRes int title, @StringRes int subtitle, View.OnClickListener click) {
        ((ImageView) card.findViewById(R.id.cardIcon)).setImageResource(icon);
        ItemStyle.tintBackground(card.findViewById(R.id.cardIconBg), color);
        ((TextView) card.findViewById(R.id.cardTitle)).setText(title);
        ((TextView) card.findViewById(R.id.cardSubtitle)).setText(subtitle);
        card.setOnClickListener(click);
    }

    @StringRes
    private static int greeting() {
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if (hour < 12) return R.string.greeting_morning;
        if (hour < 18) return R.string.greeting_afternoon;
        return R.string.greeting_evening;
    }
}
