package com.example.foundit.ui;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.SavedStateHandle;
import androidx.lifecycle.ViewModel;

import com.example.foundit.model.ItemFilter;

import java.util.ArrayList;

/**
 * The one search and filter state for MainActivity, shared by the Lost, Found and Map tabs.
 * Scoped to the activity, so it survives tab switches; saved in the SavedStateHandle,
 * so it also survives rotation and the app being killed in the background.
 */
public class FilterViewModel extends ViewModel {

    private static final String KEY_QUERY = "filter_query";
    private static final String KEY_CATEGORIES = "filter_categories";
    private static final String KEY_RANGE = "filter_range";
    private static final String KEY_START = "filter_start";
    private static final String KEY_END = "filter_end";

    private final SavedStateHandle state;
    private final MutableLiveData<ItemFilter> filter;

    public FilterViewModel(SavedStateHandle state) {
        this.state = state;
        filter = new MutableLiveData<>(restore());
    }

    public LiveData<ItemFilter> filter() {
        return filter;
    }

    public ItemFilter current() {
        ItemFilter value = filter.getValue();
        return value != null ? value : ItemFilter.NONE;
    }

    public void set(ItemFilter newFilter) {
        if (newFilter.equals(current())) return;
        filter.setValue(newFilter);
        state.set(KEY_QUERY, newFilter.getQuery());
        state.set(KEY_CATEGORIES, new ArrayList<>(newFilter.getCategories()));
        state.set(KEY_RANGE, newFilter.getDateRange().name());
        state.set(KEY_START, newFilter.getCustomStart());
        state.set(KEY_END, newFilter.getCustomEnd());
    }

    public void setQuery(String query) {
        set(current().withQuery(query));
    }

    private ItemFilter restore() {
        String range = state.get(KEY_RANGE);
        if (range == null) return ItemFilter.NONE;
        ArrayList<String> categories = state.get(KEY_CATEGORIES);
        Long start = state.get(KEY_START);
        Long end = state.get(KEY_END);
        return new ItemFilter(state.get(KEY_QUERY),
                categories != null ? categories : new ArrayList<>(),
                ItemFilter.DateRange.valueOf(range),
                start != null ? start : 0, end != null ? end : 0);
    }
}
