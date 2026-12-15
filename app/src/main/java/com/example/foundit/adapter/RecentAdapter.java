package com.example.foundit.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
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

/** Horizontal "Just reported" cards on the Home screen. */
public final class RecentAdapter extends ListAdapter<Item, RecentAdapter.Holder> {

    public RecentAdapter() {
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
        Holder holder = new Holder(LayoutInflater.from(parent.getContext()).inflate(R.layout.row_recent, parent, false));
        holder.itemView.setOnClickListener(v -> {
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
        h.subtitle.setText(h.itemView.getContext().getString(R.string.dot_separated,
                Formatters.relativeDay(item.getDate()), item.getLocation()));
        ItemStyle.bindStatusPill(h.status, item);

        h.imageBg.setBackgroundColor(ContextCompat.getColor(h.itemView.getContext(), ItemStyle.tint(item)));
        h.icon.setImageResource(Categories.icon(item.getCategory()));
        ItemStyle.tintImage(h.icon, ItemStyle.color(item));
        if (item.hasPhoto()) {
            h.photo.setVisibility(View.VISIBLE);
            Glide.with(h.photo).load(new File(item.getPhotoPath()))
                    .override(h.photoWidth, h.photoHeight).centerCrop().into(h.photo);
        } else {
            Glide.with(h.photo).clear(h.photo);
            h.photo.setVisibility(View.GONE);
        }
    }

    static class Holder extends RecyclerView.ViewHolder {
        final View imageBg;
        final ImageView icon;
        final ImageView photo;
        final TextView status;
        final TextView title;
        final TextView subtitle;
        final int photoWidth;
        final int photoHeight;

        Holder(View v) {
            super(v);
            imageBg = v.findViewById(R.id.recentImageBg);
            icon = v.findViewById(R.id.recentIcon);
            photo = v.findViewById(R.id.recentPhoto);
            status = v.findViewById(R.id.recentStatus);
            title = v.findViewById(R.id.recentTitle);
            subtitle = v.findViewById(R.id.recentSubtitle);
            photoWidth = v.getResources().getDimensionPixelSize(R.dimen.recent_card_width);
            photoHeight = v.getResources().getDimensionPixelSize(R.dimen.recent_photo_height);
        }
    }
}
