package com.example.foundit.ui;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.foundit.R;
import com.example.foundit.adapter.ItemAdapter;
import com.example.foundit.data.ItemDbHelper;
import com.example.foundit.model.Item;
import com.example.foundit.model.ItemFilter;
import com.example.foundit.util.Background;

import java.util.List;

/**
 * Shared list screen for Lost Items and Found Items: a RecyclerView of reports loaded
 * from SQLite with the shared search text, categories and date range applied.
 */
public abstract class BaseItemsFragment extends Fragment {

    private FilterViewModel filterModel;
    private ItemAdapter adapter;
    private TextView sectionCount;
    private View emptyState;
    private TextView emptyTitle;
    private TextView emptyText;
    private View emptyClear;
    private View root;
    private int loadToken;
    private boolean loadScheduled;

    /** {@link Item#TYPE_LOST} or {@link Item#TYPE_FOUND}. */
    protected abstract String type();

    @StringRes
    protected abstract int sectionTitle();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        root = inflater.inflate(R.layout.fragment_items, container, false);
        loadScheduled = false;

        ((TextView) root.findViewById(R.id.sectionTitle)).setText(sectionTitle());
        sectionCount = root.findViewById(R.id.sectionCount);
        emptyState = root.findViewById(R.id.emptyState);
        emptyTitle = root.findViewById(R.id.emptyTitle);
        emptyText = root.findViewById(R.id.emptyText);
        emptyClear = root.findViewById(R.id.emptyClear);

        adapter = new ItemAdapter();
        RecyclerView list = root.findViewById(R.id.itemsList);
        list.setLayoutManager(new LinearLayoutManager(requireContext()));
        list.setHasFixedSize(true);   // the list fills the screen whatever it contains
        list.setAdapter(adapter);

        filterModel = new ViewModelProvider(requireActivity()).get(FilterViewModel.class);
        emptyClear.setOnClickListener(v -> filterModel.set(ItemFilter.NONE));
        return root;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        filterModel.filter().observe(getViewLifecycleOwner(), filter -> requestLoad());
    }

    @Override
    public void onResume() {
        super.onResume();
        // Reload every time the screen is shown, so new, edited and deleted reports appear.
        requestLoad();
    }

    /** Several requests in the same frame (filter observer + onResume) become one query. */
    private void requestLoad() {
        if (loadScheduled) return;
        loadScheduled = true;
        root.post(() -> {
            loadScheduled = false;
            load();
        });
    }

    private void load() {
        if (getView() == null) return;
        final int token = ++loadToken;
        final ItemFilter filter = filterModel.current();
        final String type = type();
        final Context app = requireContext().getApplicationContext();
        Background.run(() -> {
            List<Item> items = ItemDbHelper.getInstance(app).find(type, filter);
            Background.onMain(() -> {
                // Ignore results that a newer query has replaced, or that arrive after the view is gone.
                if (token != loadToken || getView() == null) return;
                adapter.submitList(items);
                showCount(items.size(), filter);
            });
        });
    }

    /** Updates the "N reports" count and shows the empty message when nothing matches. */
    private void showCount(int shown, ItemFilter filter) {
        sectionCount.setText(getResources().getQuantityString(R.plurals.report_count, shown, shown));
        boolean empty = shown == 0;
        emptyState.setVisibility(empty ? View.VISIBLE : View.GONE);
        if (empty) {
            boolean filtered = filter.isActive();
            emptyTitle.setText(filtered ? R.string.empty_filtered_title : R.string.empty_title);
            emptyText.setText(filtered ? R.string.empty_filtered_text : R.string.empty_text);
            emptyClear.setVisibility(filtered ? View.VISIBLE : View.GONE);
        }
    }
}
