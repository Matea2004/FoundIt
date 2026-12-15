package com.example.foundit.adapter;

import android.location.Location;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.foundit.R;
import com.example.foundit.data.Categories;
import com.example.foundit.model.Item;
import com.example.foundit.util.Formatters;
import com.example.foundit.util.ItemStyle;
import com.example.foundit.util.LocationHelper;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Compact rows for the list in the map's bottom sheet, sorted by distance when the
 * user's location is known. Tapping a row selects the report on the map.
 */
public final class MapListAdapter extends ListAdapter<Item, MapListAdapter.Holder> {

    public interface OnItemClick {
        void onItemClick(Item item);
    }

    private final OnItemClick listener;
    private final List<Item> allItems = new ArrayList<>();
    @Nullable
    private String typeFilter;          // null = all
    @Nullable
    private Location userLocation;

    public MapListAdapter(OnItemClick listener) {
        super(ItemDiff.INSTANCE);
        this.listener = listener;
        setHasStableIds(true);
    }

    @Override
    public long getItemId(int position) {
        return getItem(position).getId();
    }

    public void setItems(List<Item> items) {
        allItems.clear();
        allItems.addAll(items);
        refresh();
    }

    public void setTypeFilter(@Nullable String type) {
        typeFilter = type;
        refresh();
    }

    public void setUserLocation(@Nullable Location location) {
        userLocation = location;
        // Distances changed but the reports didn't, so DiffUtil alone wouldn't rebind the rows.
        submitList(visibleItems(), () -> notifyItemRangeChanged(0, getItemCount()));
    }

    /** How many rows the sheet shows (or will show once the current update is applied). */
    public int countShown() {
        return visibleItems().size();
    }

    private void refresh() {
        submitList(visibleItems());
    }

    private List<Item> visibleItems() {
        List<Item> shown = new ArrayList<>();
        for (Item item : allItems) {
            if (typeFilter == null || typeFilter.equals(item.getType())) {
                shown.add(item);
            }
        }
        if (userLocation != null) {
            Collections.sort(shown, (a, b) -> Float.compare(distanceTo(a), distanceTo(b)));
        }
        return shown;
    }

    private float distanceTo(Item item) {
        if (userLocation == null || !item.hasCoordinates()) return Float.MAX_VALUE;
        return LocationHelper.distanceMeters(userLocation.getLatitude(), userLocation.getLongitude(),
                item.getLatitude(), item.getLongitude());
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        Holder holder = new Holder(LayoutInflater.from(parent.getContext())
                .inflate(R.layout.row_map_item, parent, false));
        holder.itemView.setOnClickListener(v -> {
            int position = holder.getBindingAdapterPosition();
            if (position != RecyclerView.NO_POSITION) listener.onItemClick(getItem(position));
        });
        return holder;
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        Item item = getItem(position);
        h.title.setText(item.getTitle());
        h.subtitle.setText(h.itemView.getContext().getString(R.string.dot_separated,
                item.getLocation(), Formatters.relativeDay(item.getDate())));

        float meters = distanceTo(item);
        h.distance.setText(meters == Float.MAX_VALUE ? "" : Formatters.distance(meters));

        h.icon.setImageResource(Categories.icon(item.getCategory()));
        ItemStyle.tintImage(h.icon, ItemStyle.color(item));
        ItemStyle.tintBackground(h.avatarBg, ItemStyle.tint(item));
        if (item.hasPhoto()) {
            h.photo.setVisibility(View.VISIBLE);
            Glide.with(h.photo).load(new File(item.getPhotoPath()))
                    .override(h.photoSize).centerCrop().into(h.photo);
        } else {
            Glide.with(h.photo).clear(h.photo);
            h.photo.setVisibility(View.GONE);
        }
    }

    static class Holder extends RecyclerView.ViewHolder {
        final FrameLayout avatarBg;
        final ImageView icon;
        final ImageView photo;
        final TextView title;
        final TextView subtitle;
        final TextView distance;
        final int photoSize;

        Holder(View v) {
            super(v);
            avatarBg = v.findViewById(R.id.avatarBg);
            icon = v.findViewById(R.id.avatarIcon);
            photo = v.findViewById(R.id.avatarPhoto);
            title = v.findViewById(R.id.rowTitle);
            subtitle = v.findViewById(R.id.rowSubtitle);
            distance = v.findViewById(R.id.rowDistance);
            photoSize = v.getResources().getDimensionPixelSize(R.dimen.map_row_photo);
        }
    }
}
