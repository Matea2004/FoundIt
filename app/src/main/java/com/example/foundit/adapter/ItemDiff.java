package com.example.foundit.adapter;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;

import com.example.foundit.model.Item;

/** Lets the list adapters update only the rows that changed. */
final class ItemDiff extends DiffUtil.ItemCallback<Item> {

    static final ItemDiff INSTANCE = new ItemDiff();

    @Override
    public boolean areItemsTheSame(@NonNull Item a, @NonNull Item b) {
        return a.getId() == b.getId();
    }

    @Override
    public boolean areContentsTheSame(@NonNull Item a, @NonNull Item b) {
        return a.sameContentAs(b);
    }
}
