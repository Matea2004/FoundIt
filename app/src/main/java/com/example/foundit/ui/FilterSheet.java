package com.example.foundit.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.util.Pair;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.foundit.R;
import com.example.foundit.data.Categories;
import com.example.foundit.model.ItemFilter;
import com.example.foundit.util.Formatters;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.datepicker.CalendarConstraints;
import com.google.android.material.datepicker.DateValidatorPointBackward;
import com.google.android.material.datepicker.MaterialDatePicker;

import java.util.ArrayList;
import java.util.List;

/**
 * Bottom sheet for filtering by category (several at once) and by the date the item was
 * lost or found. Changes apply to the shared {@link FilterViewModel} when the user taps
 * "Show results"; until then they live here, and survive rotation.
 */
public class FilterSheet extends BottomSheetDialogFragment {

    public static final String TAG = "filter_sheet";
    private static final String TAG_RANGE_PICKER = "range_picker";

    private static final String KEY_CATEGORIES = "categories";
    private static final String KEY_RANGE = "range";
    private static final String KEY_START = "start";
    private static final String KEY_END = "end";

    private FilterViewModel model;

    // Choices not yet applied
    private final ArrayList<String> categories = new ArrayList<>();
    private ItemFilter.DateRange range = ItemFilter.DateRange.ANY;
    private long customStart;
    private long customEnd;

    private ChipGroup categoryGroup;
    private ChipGroup dateGroup;
    private Chip allChip;
    private Chip customChip;
    private boolean updatingChips;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        model = new ViewModelProvider(requireActivity()).get(FilterViewModel.class);
        if (savedInstanceState != null) {
            ArrayList<String> saved = savedInstanceState.getStringArrayList(KEY_CATEGORIES);
            if (saved != null) categories.addAll(saved);
            range = ItemFilter.DateRange.valueOf(savedInstanceState.getString(KEY_RANGE, range.name()));
            customStart = savedInstanceState.getLong(KEY_START);
            customEnd = savedInstanceState.getLong(KEY_END);
        } else {
            ItemFilter current = model.current();
            categories.addAll(current.getCategories());
            range = current.getDateRange();
            customStart = current.getCustomStart();
            customEnd = current.getCustomEnd();
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View root = inflater.inflate(R.layout.sheet_filter, container, false);
        categoryGroup = root.findViewById(R.id.filterCategories);
        dateGroup = root.findViewById(R.id.filterDates);

        allChip = addChip(categoryGroup, getString(R.string.filter_all_categories), R.drawable.ic_check);
        for (String name : Categories.ALL) {
            Chip chip = addChip(categoryGroup, name, Categories.icon(name));
            chip.setTag(name);
        }
        allChip.setOnClickListener(v -> {
            categories.clear();
            showChoices();
        });
        for (int i = 1; i < categoryGroup.getChildCount(); i++) {
            Chip chip = (Chip) categoryGroup.getChildAt(i);
            chip.setOnCheckedChangeListener((button, checked) -> {
                if (updatingChips) return;
                String name = (String) button.getTag();
                if (checked && !categories.contains(name)) categories.add(name);
                if (!checked) categories.remove(name);
                showChoices();
            });
        }

        addDateChip(R.string.date_any, ItemFilter.DateRange.ANY);
        addDateChip(R.string.date_today, ItemFilter.DateRange.TODAY);
        addDateChip(R.string.date_last_7, ItemFilter.DateRange.LAST_7_DAYS);
        addDateChip(R.string.date_last_30, ItemFilter.DateRange.LAST_30_DAYS);
        customChip = addDateChip(R.string.date_custom, ItemFilter.DateRange.CUSTOM);
        customChip.setOnClickListener(v -> showRangePicker());

        root.findViewById(R.id.filterReset).setOnClickListener(v -> {
            categories.clear();
            range = ItemFilter.DateRange.ANY;
            showChoices();
        });
        root.findViewById(R.id.filterApply).setOnClickListener(v -> {
            ItemFilter applied = model.current().withCategories(sortedCategories()).withDateRange(range);
            if (range == ItemFilter.DateRange.CUSTOM) {
                applied = applied.withCustomRange(customStart, customEnd);
            }
            model.set(applied);
            dismiss();
        });

        // A range picker that was open before rotation is recreated without its listeners.
        Fragment picker = getChildFragmentManager().findFragmentByTag(TAG_RANGE_PICKER);
        if (picker instanceof MaterialDatePicker) {
            @SuppressWarnings("unchecked") // only a range picker is ever shown with this tag
            MaterialDatePicker<Pair<Long, Long>> rangePicker = (MaterialDatePicker<Pair<Long, Long>>) picker;
            listenToPicker(rangePicker);
        }
        return root;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        showChoices();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putStringArrayList(KEY_CATEGORIES, categories);
        outState.putString(KEY_RANGE, range.name());
        outState.putLong(KEY_START, customStart);
        outState.putLong(KEY_END, customEnd);
    }

    private Chip addChip(ChipGroup group, String text, int icon) {
        Chip chip = (Chip) getLayoutInflater().inflate(R.layout.chip_category, group, false);
        chip.setId(View.generateViewId());
        chip.setText(text);
        chip.setChipIconResource(icon);
        group.addView(chip);
        return chip;
    }

    private Chip addDateChip(int label, ItemFilter.DateRange value) {
        Chip chip = (Chip) getLayoutInflater().inflate(R.layout.chip_category, dateGroup, false);
        chip.setId(View.generateViewId());
        chip.setText(label);
        chip.setChipIconVisible(false);
        chip.setTag(value);
        chip.setOnClickListener(v -> {
            range = value;
            showChoices();
        });
        dateGroup.addView(chip);
        return chip;
    }

    private void showRangePicker() {
        MaterialDatePicker.Builder<Pair<Long, Long>> builder = MaterialDatePicker.Builder.dateRangePicker()
                .setTitleText(R.string.date_range_title)
                .setCalendarConstraints(new CalendarConstraints.Builder()
                        .setValidator(DateValidatorPointBackward.now())
                        .build());
        if (customStart != 0) {
            builder.setSelection(new Pair<>(Formatters.toPickerSelection(customStart),
                    Formatters.toPickerSelection(customEnd)));
        }
        MaterialDatePicker<Pair<Long, Long>> picker = builder.build();
        listenToPicker(picker);
        picker.show(getChildFragmentManager(), TAG_RANGE_PICKER);
        showChoices();   // keep the previous choice highlighted until a range is picked
    }

    private void listenToPicker(MaterialDatePicker<Pair<Long, Long>> picker) {
        picker.addOnPositiveButtonClickListener(selection -> {
            if (selection.first == null || selection.second == null) return;
            customStart = Formatters.fromPickerSelection(selection.first);
            customEnd = Formatters.fromPickerSelection(selection.second);
            range = ItemFilter.DateRange.CUSTOM;
            showChoices();
        });
    }

    /** Puts the pending choices on the chips. */
    private void showChoices() {
        updatingChips = true;
        allChip.setChecked(categories.isEmpty());
        for (int i = 1; i < categoryGroup.getChildCount(); i++) {
            Chip chip = (Chip) categoryGroup.getChildAt(i);
            chip.setChecked(categories.contains((String) chip.getTag()));
        }
        for (int i = 0; i < dateGroup.getChildCount(); i++) {
            Chip chip = (Chip) dateGroup.getChildAt(i);
            chip.setChecked(chip.getTag() == range);
        }
        customChip.setText(range == ItemFilter.DateRange.CUSTOM
                ? Formatters.dateRange(customStart, customEnd) : getString(R.string.date_custom));
        updatingChips = false;

        View root = getView();
        if (root != null) {
            ((TextView) root.findViewById(R.id.filterCategoryHint)).setText(categories.isEmpty()
                    ? getString(R.string.filter_hint_all)
                    : getResources().getQuantityString(R.plurals.filter_hint_some, categories.size(), categories.size()));
        }
    }

    /** Categories in the same order as the form and the chips. */
    private List<String> sortedCategories() {
        List<String> sorted = new ArrayList<>();
        for (String name : Categories.ALL) {
            if (categories.contains(name)) sorted.add(name);
        }
        return sorted;
    }
}
