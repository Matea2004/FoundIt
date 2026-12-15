package com.example.foundit.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.foundit.R;
import com.example.foundit.data.Categories;
import com.example.foundit.model.Item;
import com.example.foundit.ui.DetailsActivity;
import com.example.foundit.util.Formatters;
import com.example.foundit.util.ItemStyle;

import java.io.File;

/**
 * Report rows for the Lost and Found lists and the profile's "My reports".
 * Filtering happens in the database query; this adapter only shows the result.
 */
public final class ItemAdapter extends ListAdapter<Item, ItemAdapter.Holder> {

    public ItemAdapter() {
        super(ItemDiff.INSTANCE);
        setHasStableIds(true);
    }

    @Override
    public long getItemId(int position) {
        return getItem(position).getId();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.row_item, parent, false);
        Holder holder = new Holder(view);
        view.setOnClickListener(v -> {
            int position = holder.getBindingAdapterPosition();
            if (position != RecyclerView.NO_POSITION) {
                DetailsActivity.start(v.getContext(), getItem(position).getId());
            }
        });
        return holder;
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        Item item = getItem(position);

        h.title.setText(item.getTitle());
        h.location.setText(item.getLocation());
        h.time.setText(Formatters.relativeDay(item.getDate()));
        ItemStyle.bindStatusPill(h.status, item);

        // Photo if there is one, otherwise the category icon on a tinted square.
        if (item.hasPhoto()) {
            h.photo.setVisibility(View.VISIBLE);
            Glide.with(h.photo).load(new File(item.getPhotoPath()))
                    .override(h.photoSize).centerCrop().into(h.photo);
        } else {
            Glide.with(h.photo).clear(h.photo);
            h.photo.setVisibility(View.GONE);
        }
        h.icon.setImageResource(Categories.icon(item.getCategory()));
        ItemStyle.tintImage(h.icon, ItemStyle.color(item));
        ItemStyle.tintBackground(h.avatarBg, ItemStyle.tint(item));
    }

    static class Holder extends RecyclerView.ViewHolder {
        final FrameLayout avatarBg;
        final ImageView icon;
        final ImageView photo;
        final TextView title;
        final TextView location;
        final TextView status;
        final TextView time;
        final int photoSize;

        Holder(View v) {
            super(v);
            avatarBg = v.findViewById(R.id.avatarBg);
            icon = v.findViewById(R.id.avatarIcon);
            photo = v.findViewById(R.id.avatarPhoto);
            title = v.findViewById(R.id.itemTitle);
            location = v.findViewById(R.id.itemLocation);
            status = v.findViewById(R.id.itemStatus);
            time = v.findViewById(R.id.itemTime);
            photoSize = v.getResources().getDimensionPixelSize(R.dimen.row_photo);
        }
    }
}
