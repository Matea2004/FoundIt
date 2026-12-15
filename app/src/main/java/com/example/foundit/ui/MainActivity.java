package com.example.foundit.ui;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;

import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import androidx.appcompat.widget.SearchView;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.ViewModelProvider;

import com.example.foundit.R;
import com.example.foundit.model.Item;
import com.example.foundit.util.InsetsHelper;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.chip.ChipGroup;

/**
 * Main screen: a bottom tab bar switching between the Home, Lost Items, Found Items
 * and Map fragments. Lost and Found show a large-title toolbar with the menu
 * (search, filter, new report, switch Lost/Found, profile) and the active filters;
 * Home and Map draw edge to edge with their own header.
 */
public class MainActivity extends BaseActivity {

    private static final String KEY_TAB = "selected_tab";
    private static final long SEARCH_DELAY_MS = 250;

    private View topBar;
    private MaterialToolbar toolbar;
    private BottomNavigationView bottomNav;
    private View filterRow;
    private ChipGroup filterChips;
    @IdRes
    private int selectedTab;

    private FilterViewModel filterModel;
    private MenuItem searchItem;
    private MenuItem switchItem;
    private SearchView searchView;
    private boolean syncingSearch;

    // Typing is applied a moment after the last key, not on every key.
    private final Handler handler = new Handler(Looper.getMainLooper());
    private String pendingQuery = "";
    private boolean searchPending;
    private final Runnable applySearch = () -> {
        searchPending = false;
        filterModel.setQuery(pendingQuery);
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        topBar = findViewById(R.id.topBar);
        InsetsHelper.padForSystemBars(topBar, true, false);

        toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        filterRow = findViewById(R.id.filterRow);
        filterChips = filterRow.findViewById(R.id.filterChips);
        filterModel = new ViewModelProvider(this).get(FilterViewModel.class);
        filterModel.filter().observe(this, filter -> {
            FilterChips.bind(filterRow, filterChips, filter, false, filterModel);
            syncSearchView(filter.getQuery());
        });

        bottomNav = findViewById(R.id.bottomNav);
        bottomNav.setOnItemSelectedListener(item -> {
            showTab(item.getItemId());
            return true;
        });
        bottomNav.setOnItemReselectedListener(item -> { /* already showing */ });

        if (savedInstanceState == null) {
            showTab(R.id.nav_home);
        } else {
            // The fragment manager restores the fragment itself; just restore the top bar.
            selectedTab = savedInstanceState.getInt(KEY_TAB, R.id.nav_home);
            updateTopBar();
        }
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        outState.putInt(KEY_TAB, selectedTab);
        super.onSaveInstanceState(outState);
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(applySearch);
        super.onDestroy();
    }

    /** Lets fragments switch tabs, e.g. tapping the map preview on Home. */
    public void openTab(@IdRes int tabId) {
        bottomNav.setSelectedItemId(tabId);
    }

    /** Opens the category and date filter sheet (toolbar menu and the map's filter button). */
    public void openFilters() {
        if (getSupportFragmentManager().findFragmentByTag(FilterSheet.TAG) == null) {
            new FilterSheet().show(getSupportFragmentManager(), FilterSheet.TAG);
        }
    }

    private void showTab(@IdRes int tabId) {
        selectedTab = tabId;
        Fragment fragment;
        if (tabId == R.id.nav_lost) {
            fragment = new LostItemsFragment();
        } else if (tabId == R.id.nav_found) {
            fragment = new FoundItemsFragment();
        } else if (tabId == R.id.nav_map) {
            fragment = new MapFragment();
        } else {
            fragment = new HomeFragment();
        }
        getSupportFragmentManager().beginTransaction()
                .setReorderingAllowed(true)
                .replace(R.id.fragmentContainer, fragment)
                .commit();
        updateTopBar();
    }

    private void updateTopBar() {
        boolean lost = selectedTab == R.id.nav_lost;
        boolean found = selectedTab == R.id.nav_found;
        topBar.setVisibility(lost || found ? View.VISIBLE : View.GONE);
        toolbar.setTitle(lost ? R.string.title_lost : R.string.title_found);
        updateSwitchTitle();
    }

    /** Not invalidateOptionsMenu(): rebuilding the menu would close the search field and clear the search. */
    private void updateSwitchTitle() {
        if (switchItem != null) {
            switchItem.setTitle(selectedTab == R.id.nav_found
                    ? R.string.action_switch_lost : R.string.action_switch_found);
        }
    }

    // ---------- Toolbar menu ----------

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main_menu, menu);
        switchItem = menu.findItem(R.id.menu_switch);
        updateSwitchTitle();
        searchItem = menu.findItem(R.id.menu_search);
        searchView = (SearchView) searchItem.getActionView();
        if (searchView == null) return true;
        searchView.setQueryHint(getString(R.string.search_hint));
        searchView.setMaxWidth(Integer.MAX_VALUE);

        // Bring back the search text after rotation or a tab switch.
        String query = filterModel.current().getQuery();
        if (!query.isEmpty()) {
            searchItem.expandActionView();
            searchView.setQuery(query, false);
            searchView.clearFocus();
        }

        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String text) {
                handler.removeCallbacks(applySearch);
                searchPending = false;
                filterModel.setQuery(text);
                searchView.clearFocus();
                return true;
            }

            @Override
            public boolean onQueryTextChange(String text) {
                if (syncingSearch) return true;
                pendingQuery = text;
                searchPending = true;
                handler.removeCallbacks(applySearch);
                handler.postDelayed(applySearch, SEARCH_DELAY_MS);
                return true;
            }
        });
        searchItem.setOnActionExpandListener(new MenuItem.OnActionExpandListener() {
            @Override
            public boolean onMenuItemActionExpand(@NonNull MenuItem item) {
                return true;
            }

            @Override
            public boolean onMenuItemActionCollapse(@NonNull MenuItem item) {
                // Closing the search field clears the search. The menu is also torn down when the
                // activity is recreated (rotation); that must not clear the shared search text.
                if (!getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.RESUMED)) return true;
                handler.removeCallbacks(applySearch);
                searchPending = false;
                filterModel.setQuery("");
                return true;
            }
        });
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.menu_filter) {
            openFilters();
            return true;
        }
        if (id == R.id.menu_add) {
            ReportActivity.startNew(this, selectedTab == R.id.nav_found ? Item.TYPE_FOUND : Item.TYPE_LOST);
            return true;
        }
        if (id == R.id.menu_switch) {
            openTab(selectedTab == R.id.nav_found ? R.id.nav_lost : R.id.nav_found);
            return true;
        }
        if (id == R.id.menu_profile) {
            startActivity(new Intent(this, ProfileActivity.class));
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    /** Keeps the search field in step when the search is cleared elsewhere (a chip, "Clear all"). */
    private void syncSearchView(String query) {
        if (searchView == null || searchPending || query.equals(searchView.getQuery().toString())) return;
        syncingSearch = true;
        if (query.isEmpty()) {
            searchItem.collapseActionView();
        } else {
            searchItem.expandActionView();
            searchView.setQuery(query, false);
            searchView.clearFocus();
        }
        syncingSearch = false;
    }
}
