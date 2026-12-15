package com.example.foundit.ui;

import android.view.LayoutInflater;
import android.view.View;

import com.example.foundit.R;
import com.example.foundit.data.Categories;
import com.example.foundit.model.ItemFilter;
import com.example.foundit.util.Formatters;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

/**
 * The row of active filters under the toolbar (and in the map sheet).
 * Each filter is a chip with an X that removes it, followed by "Clear all".
 */
final class FilterChips {

    private FilterChips() {
    }

    /**
     * @param row          the scrolling container of the group, hidden when nothing is filtered
     * @param includeQuery show the search text as a chip (the map has no search field of its own)
     */
    static void bind(View row, ChipGroup group, ItemFilter filter, boolean includeQuery, FilterViewModel model) {
        group.removeAllViews();
        boolean show = includeQuery ? filter.isActive()
                : !filter.getCategories().isEmpty() || filter.getDateRange() != ItemFilter.DateRange.ANY;
        row.setVisibility(show ? View.VISIBLE : View.GONE);
        if (!show) return;

        if (includeQuery && !filter.getQuery().isEmpty()) {
            Chip chip = add(group, group.getContext().getString(R.string.filter_chip_query, filter.getQuery()));
            chip.setChipIconResource(R.drawable.ic_search);
            chip.setOnCloseIconClickListener(v -> model.set(model.current().withQuery("")));
        }
        for (String category : filter.getCategories()) {
            Chip chip = add(group, category);
            chip.setChipIconResource(Categories.icon(category));
            chip.setOnCloseIconClickListener(v -> model.set(model.current().withoutCategory(category)));
        }
        if (filter.getDateRange() != ItemFilter.DateRange.ANY) {
            Chip chip = add(group, dateLabel(group, filter));
            chip.setChipIconResource(R.drawable.ic_calendar);
            chip.setOnCloseIconClickListener(v ->
                    model.set(model.current().withDateRange(ItemFilter.DateRange.ANY)));
        }

        Chip clear = (Chip) LayoutInflater.from(group.getContext())
                .inflate(R.layout.chip_clear_all, group, false);
        clear.setOnClickListener(v -> model.set(ItemFilter.NONE));
        group.addView(clear);
    }

    static String dateLabel(View anyView, ItemFilter filter) {
        switch (filter.getDateRange()) {
            case TODAY:
                return anyView.getContext().getString(R.string.date_today);
            case LAST_7_DAYS:
                return anyView.getContext().getString(R.string.date_last_7);
            case LAST_30_DAYS:
                return anyView.getContext().getString(R.string.date_last_30);
            case CUSTOM:
                return Formatters.dateRange(filter.getCustomStart(), filter.getCustomEnd());
            default:
                return anyView.getContext().getString(R.string.date_any);
        }
    }

    private static Chip add(ChipGroup group, String text) {
        Chip chip = (Chip) LayoutInflater.from(group.getContext())
                .inflate(R.layout.chip_active_filter, group, false);
        chip.setText(text);
        chip.setCloseIconContentDescription(group.getContext().getString(R.string.remove_filter, text));
        group.addView(chip);
        return chip;
    }
}
