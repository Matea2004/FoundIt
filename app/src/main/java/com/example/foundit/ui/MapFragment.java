package com.example.foundit.ui;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.res.Resources;
import android.location.Location;
import android.os.Bundle;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.DividerItemDecoration;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.foundit.BuildConfig;
import com.example.foundit.R;
import com.example.foundit.adapter.MapListAdapter;
import com.example.foundit.data.Categories;
import com.example.foundit.data.ItemDbHelper;
import com.example.foundit.model.Item;
import com.example.foundit.model.ItemFilter;
import com.example.foundit.util.Background;
import com.example.foundit.util.Formatters;
import com.example.foundit.util.ItemStyle;
import com.example.foundit.util.LocationHelper;
import com.example.foundit.util.MarkerFactory;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.UiSettings;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.LatLngBounds;
import com.google.android.gms.maps.model.MapStyleOptions;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.chip.ChipGroup;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Map tab: a Google Map with a pin for every report, and a draggable sheet listing them.
 * Tapping a report (in the list or on the map) moves the map to its pin, shows a bubble
 * with what it is and when it was reported, and shows the report in the sheet.
 * The shared search and filters apply to both the pins and the list.
 */
public final class MapFragment extends Fragment implements OnMapReadyCallback {

    static final LatLng SKOPJE = new LatLng(41.9981, 21.4254);
    private static final float ITEM_ZOOM = 15.5f;

    private GoogleMap map;
    private final Map<Long, Marker> markers = new HashMap<>();
    private final Map<Long, Item> markerItems = new HashMap<>();   // what each pin currently shows
    private final List<Item> items = new ArrayList<>();
    @Nullable
    private Item selected;
    @Nullable
    private String typeFilter;           // null = all reports
    @Nullable
    private Location userLocation;
    private boolean cameraPlaced;
    private boolean loaded;
    private int topInset;
    private int loadToken;

    private FilterViewModel filterModel;
    private View root;
    private BottomSheetBehavior<View> sheet;
    private View listMode;
    private View detailMode;
    private View mapControls;
    private View keyNotice;
    private View filterDot;
    private View filterRow;
    private ChipGroup filterChips;
    private View emptyState;
    private TextView sheetCount;
    private TextView segmentAll;
    private TextView segmentLost;
    private TextView segmentFound;
    private MapListAdapter adapter;
    private OnBackPressedCallback backCallback;

    private final ActivityResultLauncher<String[]> permissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                if (!isAdded()) return;
                if (LocationHelper.hasPermission(requireContext())) {
                    enableMyLocationLayer();
                    locateUser(true);
                } else {
                    Toast.makeText(requireContext(), R.string.location_permission_needed, Toast.LENGTH_LONG).show();
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        root = inflater.inflate(R.layout.fragment_map, container, false);
        View sheetView = root.findViewById(R.id.sheet);
        listMode = root.findViewById(R.id.listMode);
        detailMode = root.findViewById(R.id.detailMode);
        mapControls = root.findViewById(R.id.mapControls);
        keyNotice = root.findViewById(R.id.keyNotice);
        filterDot = root.findViewById(R.id.filterDot);
        filterRow = root.findViewById(R.id.filterRow);
        filterChips = filterRow.findViewById(R.id.filterChips);
        emptyState = root.findViewById(R.id.emptyState);
        sheetCount = root.findViewById(R.id.sheetCount);
        segmentAll = root.findViewById(R.id.filterAll);
        segmentLost = root.findViewById(R.id.filterLost);
        segmentFound = root.findViewById(R.id.filterFound);

        keyNotice.setVisibility(BuildConfig.HAS_MAPS_KEY ? View.GONE : View.VISIBLE);

        // Sheet
        sheet = BottomSheetBehavior.from(sheetView);
        sheet.addBottomSheetCallback(new BottomSheetBehavior.BottomSheetCallback() {
            @Override
            public void onStateChanged(@NonNull View bottomSheet, int newState) {
                updateBackCallback();
            }

            @Override
            public void onSlide(@NonNull View bottomSheet, float slideOffset) {
            }
        });

        // The map draws behind the status bar; floating views move below it.
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, windowInsets) -> {
            Insets bars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            topInset = bars.top;
            setTopMargin(mapControls, topInset + dp(12));
            setTopMargin(keyNotice, topInset + dp(12));
            sheet.setExpandedOffset(topInset + dp(56));
            updateMapPadding();
            return windowInsets;
        });
        ViewCompat.requestApplyInsets(root);

        // List
        adapter = new MapListAdapter(this::select);
        RecyclerView list = root.findViewById(R.id.mapList);
        list.setLayoutManager(new LinearLayoutManager(requireContext()));
        list.setHasFixedSize(true);
        list.setAdapter(adapter);
        DividerItemDecoration divider = new DividerItemDecoration(requireContext(), DividerItemDecoration.VERTICAL);
        divider.setDrawable(ContextCompat.getDrawable(requireContext(), R.drawable.divider_map));
        list.addItemDecoration(divider);

        filterModel = new ViewModelProvider(requireActivity()).get(FilterViewModel.class);
        root.findViewById(R.id.emptyClear).setOnClickListener(v -> filterModel.set(ItemFilter.NONE));

        segmentAll.setOnClickListener(v -> setTypeFilter(null));
        segmentLost.setOnClickListener(v -> setTypeFilter(Item.TYPE_LOST));
        segmentFound.setOnClickListener(v -> setTypeFilter(Item.TYPE_FOUND));
        root.findViewById(R.id.addButton).setOnClickListener(v ->
                ReportActivity.startNew(requireContext(), typeFilter == null ? Item.TYPE_LOST : typeFilter));
        root.findViewById(R.id.locateButton).setOnClickListener(v -> onLocateClicked());
        root.findViewById(R.id.fitButton).setOnClickListener(v -> {
            deselect();
            fitAll(true);
        });
        root.findViewById(R.id.filterButton).setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) ((MainActivity) getActivity()).openFilters();
        });

        // Selected report
        root.findViewById(R.id.detailClose).setOnClickListener(v -> deselect());
        root.findViewById(R.id.detailDirections).setOnClickListener(v -> {
            if (selected != null && !LocationHelper.openInMaps(requireContext(), selected)) {
                Toast.makeText(requireContext(), R.string.no_maps_app, Toast.LENGTH_SHORT).show();
            }
        });
        root.findViewById(R.id.detailOpen).setOnClickListener(v -> {
            if (selected != null) DetailsActivity.start(requireContext(), selected.getId());
        });

        // Back closes the selected report, then lowers the sheet.
        backCallback = new OnBackPressedCallback(false) {
            @Override
            public void handleOnBackPressed() {
                if (selected != null) {
                    deselect();
                } else {
                    sheet.setState(BottomSheetBehavior.STATE_COLLAPSED);
                }
            }
        };
        requireActivity().getOnBackPressedDispatcher().addCallback(getViewLifecycleOwner(), backCallback);

        setTypeFilter(null);

        SupportMapFragment mapFragment = (SupportMapFragment) getChildFragmentManager().findFragmentById(R.id.map);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }
        return root;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        filterModel.filter().observe(getViewLifecycleOwner(), filter -> {
            FilterChips.bind(filterRow, filterChips, filter, true, filterModel);
            filterDot.setVisibility(filter.isActive() ? View.VISIBLE : View.GONE);
            if (isResumed()) reload();
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        reload();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        map = null;
        markers.clear();
        markerItems.clear();
    }

    /** Loads the matching reports from SQLite, then refreshes the list, the pins and the selected report. */
    private void reload() {
        final int token = ++loadToken;
        final ItemFilter filter = filterModel.current();
        final Context app = requireContext().getApplicationContext();
        Background.run(() -> {
            List<Item> found = ItemDbHelper.getInstance(app).find(null, filter);
            Background.onMain(() -> {
                if (token == loadToken && getView() != null) show(found, filter);
            });
        });
        if (userLocation == null && LocationHelper.hasPermission(requireContext())) {
            locateUser(false);
        }
    }

    private void show(List<Item> found, ItemFilter filter) {
        boolean first = !loaded;
        loaded = true;
        items.clear();
        items.addAll(found);
        adapter.setItems(items);
        updateCount(filter);

        if (selected != null) {
            Item fresh = findItem(selected.getId());
            if (fresh == null) {
                // Deleted, or no longer matches the filters
                selected = null;
                showList();
            } else {
                selected = fresh;
                bindDetail(fresh);
            }
        }
        syncMarkers();
        if (first) placeCamera();
    }

    // ---------- Map ----------

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        map = googleMap;
        try {
            map.setMapStyle(MapStyleOptions.loadRawResourceStyle(requireContext(), R.raw.map_style));
        } catch (Resources.NotFoundException ignored) {
            // Default Google style
        }
        UiSettings ui = map.getUiSettings();
        ui.setMapToolbarEnabled(false);
        ui.setMyLocationButtonEnabled(false);
        ui.setTiltGesturesEnabled(false);
        ui.setCompassEnabled(true);

        map.setInfoWindowAdapter(new BubbleAdapter());
        map.setOnMarkerClickListener(marker -> {
            Item item = itemFor(marker);
            if (item != null) select(item);
            return true;
        });
        map.setOnInfoWindowClickListener(marker -> {
            Item item = itemFor(marker);
            if (item != null) DetailsActivity.start(requireContext(), item.getId());
        });
        map.setOnMapClickListener(latLng -> deselect());

        map.moveCamera(CameraUpdateFactory.newLatLngZoom(SKOPJE, 13f));
        updateMapPadding();
        enableMyLocationLayer();
        syncMarkers();
        if (loaded) placeCamera();
    }

    /** Fits all pins once, when both the map and the reports are ready. */
    private void placeCamera() {
        if (map == null || cameraPlaced) return;
        root.post(() -> {
            if (map != null && !cameraPlaced) {
                cameraPlaced = true;
                if (selected != null) {
                    focusOn(selected, false);
                } else {
                    fitAll(false);
                }
            }
        });
    }

    /**
     * Brings the pins in line with {@link #items}: adds new ones, removes ones that are gone,
     * redraws only pins whose look changed, and hides pins outside the Lost/Found choice.
     */
    private void syncMarkers() {
        if (map == null) return;
        Set<Long> current = new HashSet<>();
        for (Item item : items) {
            if (!item.hasCoordinates()) continue;
            long id = item.getId();
            current.add(id);
            boolean isSelected = selected != null && selected.getId() == id;
            Marker marker = markers.get(id);
            if (marker == null) {
                marker = map.addMarker(new MarkerOptions()
                        .position(new LatLng(item.getLatitude(), item.getLongitude()))
                        .icon(MarkerFactory.pin(requireContext(), item, isSelected))
                        .anchor(0.5f, MarkerFactory.anchorY(isSelected))
                        .infoWindowAnchor(0.5f, 0.1f)
                        .zIndex(isSelected ? 1f : 0f));
                if (marker == null) continue;
                marker.setTag(id);
                markers.put(id, marker);
                if (isSelected) marker.showInfoWindow();
            } else if (!looksTheSame(markerItems.get(id), item)) {
                marker.setPosition(new LatLng(item.getLatitude(), item.getLongitude()));
                marker.setIcon(MarkerFactory.pin(requireContext(), item, isSelected));
            }
            markerItems.put(id, item);
            marker.setVisible(isSelected || matchesType(item));
        }
        Iterator<Map.Entry<Long, Marker>> it = markers.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Long, Marker> entry = it.next();
            if (!current.contains(entry.getKey())) {
                entry.getValue().remove();
                markerItems.remove(entry.getKey());
                it.remove();
            }
        }
    }

    /** Whether a pin drawn for {@code old} still fits {@code now}. */
    private static boolean looksTheSame(@Nullable Item old, Item now) {
        return old != null && old.isReturned() == now.isReturned()
                && Objects.equals(old.getType(), now.getType())
                && Objects.equals(old.getCategory(), now.getCategory())
                && Objects.equals(old.getLatitude(), now.getLatitude())
                && Objects.equals(old.getLongitude(), now.getLongitude());
    }

    private void styleMarker(Item item, boolean isSelected) {
        Marker marker = markers.get(item.getId());
        if (marker == null) return;
        marker.setIcon(MarkerFactory.pin(requireContext(), item, isSelected));
        marker.setAnchor(0.5f, MarkerFactory.anchorY(isSelected));
        marker.setZIndex(isSelected ? 1f : 0f);
        marker.setVisible(isSelected || matchesType(item));
        if (isSelected) {
            marker.showInfoWindow();
        } else {
            marker.hideInfoWindow();
        }
    }

    /** Keeps the Google logo and the centre of the map above the lowered sheet. */
    private void updateMapPadding() {
        if (map == null) return;
        map.setPadding(0, topInset, 0, sheet.getPeekHeight());
    }

    private void focusOn(Item item, boolean animate) {
        if (map == null || !item.hasCoordinates()) return;
        LatLng position = new LatLng(item.getLatitude(), item.getLongitude());
        float zoom = Math.max(map.getCameraPosition().zoom, ITEM_ZOOM);
        if (animate) {
            map.animateCamera(CameraUpdateFactory.newLatLngZoom(position, zoom), 450, null);
        } else {
            map.moveCamera(CameraUpdateFactory.newLatLngZoom(position, zoom));
        }
    }

    /** Zooms the map so every visible pin fits. */
    private void fitAll(boolean animate) {
        if (map == null) return;
        LatLngBounds.Builder bounds = new LatLngBounds.Builder();
        int count = 0;
        LatLng only = null;
        for (Item item : items) {
            if (item.hasCoordinates() && matchesType(item)) {
                only = new LatLng(item.getLatitude(), item.getLongitude());
                bounds.include(only);
                count++;
            }
        }
        try {
            if (count == 0) {
                map.animateCamera(CameraUpdateFactory.newLatLngZoom(SKOPJE, 13f));
            } else if (count == 1) {
                map.animateCamera(CameraUpdateFactory.newLatLngZoom(only, ITEM_ZOOM));
            } else if (animate) {
                map.animateCamera(CameraUpdateFactory.newLatLngBounds(bounds.build(), dp(64)), 500, null);
            } else {
                map.moveCamera(CameraUpdateFactory.newLatLngBounds(bounds.build(), dp(64)));
            }
        } catch (IllegalStateException e) {
            // Map not laid out yet
            map.moveCamera(CameraUpdateFactory.newLatLngZoom(SKOPJE, 13f));
        }
    }

    // ---------- Selecting a report ----------

    private void select(Item item) {
        if (selected != null && selected.getId() != item.getId()) {
            Item previous = selected;
            selected = null;
            styleMarker(previous, false);
        }
        selected = item;
        bindDetail(item);
        listMode.setVisibility(View.GONE);
        detailMode.setVisibility(View.VISIBLE);
        sheet.setState(BottomSheetBehavior.STATE_COLLAPSED);

        if (item.hasCoordinates() && markers.containsKey(item.getId())) {
            styleMarker(item, true);
            focusOn(item, true);
        } else {
            Toast.makeText(requireContext(), R.string.map_no_position, Toast.LENGTH_SHORT).show();
        }
        updateBackCallback();
    }

    private void deselect() {
        if (selected == null) return;
        Item previous = selected;
        selected = null;
        styleMarker(previous, false);
        showList();
    }

    private void showList() {
        detailMode.setVisibility(View.GONE);
        listMode.setVisibility(View.VISIBLE);
        updateBackCallback();
    }

    private void bindDetail(Item item) {
        ((TextView) root.findViewById(R.id.detailTitle)).setText(item.getTitle());
        ((TextView) root.findViewById(R.id.detailLocation)).setText(item.getLocation());
        ItemStyle.bindStatusPill(root.findViewById(R.id.detailStatus), item);

        String meta = Formatters.reported(requireContext(), item.getDate());
        if (userLocation != null && item.hasCoordinates()) {
            float meters = LocationHelper.distanceMeters(userLocation.getLatitude(), userLocation.getLongitude(),
                    item.getLatitude(), item.getLongitude());
            meta = getString(R.string.dot_separated, meta,
                    getString(R.string.distance_away, Formatters.distance(meters)));
        }
        ((TextView) root.findViewById(R.id.detailMeta)).setText(meta);

        TextView description = root.findViewById(R.id.detailDescription);
        boolean hasDescription = item.getDescription() != null && !item.getDescription().trim().isEmpty();
        description.setVisibility(hasDescription ? View.VISIBLE : View.GONE);
        description.setText(item.getDescription());

        FrameLayout avatarBg = root.findViewById(R.id.detailAvatarBg);
        ImageView icon = root.findViewById(R.id.detailAvatarIcon);
        ImageView photo = root.findViewById(R.id.detailAvatarPhoto);
        icon.setImageResource(Categories.icon(item.getCategory()));
        ItemStyle.tintImage(icon, ItemStyle.color(item));
        ItemStyle.tintBackground(avatarBg, ItemStyle.tint(item));
        if (item.hasPhoto()) {
            photo.setVisibility(View.VISIBLE);
            int size = getResources().getDimensionPixelSize(R.dimen.map_detail_photo);
            Glide.with(this).load(new File(item.getPhotoPath())).override(size).centerCrop().into(photo);
        } else {
            Glide.with(this).clear(photo);
            photo.setVisibility(View.GONE);
        }
    }

    // ---------- All / Lost / Found ----------

    private void setTypeFilter(@Nullable String type) {
        typeFilter = type;
        segmentAll.setSelected(type == null);
        segmentLost.setSelected(Item.TYPE_LOST.equals(type));
        segmentFound.setSelected(Item.TYPE_FOUND.equals(type));
        adapter.setTypeFilter(type);
        updateCount(filterModel.current());

        if (selected != null && !matchesType(selected)) {
            deselect();
        }
        for (Item item : items) {
            Marker marker = markers.get(item.getId());
            if (marker != null) {
                boolean isSelected = selected != null && selected.getId() == item.getId();
                marker.setVisible(isSelected || matchesType(item));
            }
        }
    }

    private boolean matchesType(Item item) {
        return typeFilter == null || typeFilter.equals(item.getType());
    }

    private void updateCount(ItemFilter filter) {
        int count = adapter.countShown();
        sheetCount.setText(getResources().getQuantityString(R.plurals.report_count, count, count));
        boolean empty = loaded && count == 0;
        emptyState.setVisibility(empty ? View.VISIBLE : View.GONE);
        if (empty) {
            boolean filtered = filter.isActive();
            ((TextView) emptyState.findViewById(R.id.emptyTitle))
                    .setText(filtered ? R.string.empty_filtered_title : R.string.empty_title);
            ((TextView) emptyState.findViewById(R.id.emptyText))
                    .setText(filtered ? R.string.empty_filtered_text : R.string.empty_text);
            emptyState.findViewById(R.id.emptyClear).setVisibility(filtered ? View.VISIBLE : View.GONE);
        }
    }

    // ---------- Location ----------

    private void onLocateClicked() {
        if (LocationHelper.hasPermission(requireContext())) {
            locateUser(true);
        } else {
            permissionLauncher.launch(LocationHelper.PERMISSIONS);
        }
    }

    private void locateUser(boolean moveCamera) {
        LocationHelper.getCurrentLocation(requireContext(), location -> {
            if (!isAdded() || getView() == null) return;
            if (location == null) {
                if (moveCamera) {
                    Toast.makeText(requireContext(), R.string.location_unavailable, Toast.LENGTH_LONG).show();
                }
                return;
            }
            userLocation = location;
            adapter.setUserLocation(location);
            if (selected != null) bindDetail(selected);
            if (moveCamera && map != null) {
                deselect();
                map.animateCamera(CameraUpdateFactory.newLatLngZoom(
                        new LatLng(location.getLatitude(), location.getLongitude()), ITEM_ZOOM));
            }
        });
    }

    /** The blue "you are here" dot. */
    @SuppressLint("MissingPermission") // checked by hasPermission()
    private void enableMyLocationLayer() {
        if (map != null && LocationHelper.hasPermission(requireContext())) {
            map.setMyLocationEnabled(true);
        }
    }

    // ---------- Helpers ----------

    @Nullable
    private Item itemFor(Marker marker) {
        Object tag = marker.getTag();
        return tag instanceof Long ? findItem((Long) tag) : null;
    }

    @Nullable
    private Item findItem(long id) {
        for (Item item : items) {
            if (item.getId() == id) return item;
        }
        return null;
    }

    private void updateBackCallback() {
        int state = sheet.getState();
        backCallback.setEnabled(selected != null
                || state == BottomSheetBehavior.STATE_EXPANDED
                || state == BottomSheetBehavior.STATE_HALF_EXPANDED);
    }

    private void setTopMargin(View view, int margin) {
        ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) view.getLayoutParams();
        lp.topMargin = margin;
        view.setLayoutParams(lp);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    /** The bubble above a pin: title, status and when it was reported. */
    private class BubbleAdapter implements GoogleMap.InfoWindowAdapter {

        @Nullable
        @Override
        @SuppressLint("InflateParams") // an info window has no parent view; the map draws it as an image
        public View getInfoWindow(@NonNull Marker marker) {
            Item item = itemFor(marker);
            if (item == null) return null;
            View bubble = LayoutInflater.from(requireContext()).inflate(R.layout.info_bubble, null);
            ((TextView) bubble.findViewById(R.id.bubbleTitle)).setText(item.getTitle());

            SpannableStringBuilder subtitle = new SpannableStringBuilder(getString(ItemStyle.label(item)));
            subtitle.setSpan(new ForegroundColorSpan(ContextCompat.getColor(requireContext(), ItemStyle.color(item))),
                    0, subtitle.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            subtitle.append(getString(R.string.dot_prefix)).append(Formatters.reported(requireContext(), item.getDate()));
            ((TextView) bubble.findViewById(R.id.bubbleSubtitle)).setText(subtitle);
            return bubble;
        }

        @Nullable
        @Override
        public View getInfoContents(@NonNull Marker marker) {
            return null;
        }
    }
}
