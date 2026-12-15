package com.example.foundit.ui;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.ColorRes;
import androidx.annotation.DrawableRes;
import androidx.annotation.IdRes;
import androidx.annotation.StringRes;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.foundit.BuildConfig;
import com.example.foundit.R;
import com.example.foundit.adapter.ItemAdapter;
import com.example.foundit.data.ItemDbHelper;
import com.example.foundit.data.UserSession;
import com.example.foundit.model.Item;
import com.example.foundit.util.Background;
import com.example.foundit.util.InsetsHelper;
import com.example.foundit.util.ItemStyle;
import com.example.foundit.util.LocationHelper;

import java.util.List;
import java.util.Locale;

/**
 * The signed-in account: name, email and phone (editable), how many reports they posted
 * and got back, the list of their own reports, and sign out.
 */
public class ProfileActivity extends BaseActivity {

    private UserSession session;
    private ItemAdapter adapter;
    private int loadToken;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);
        InsetsHelper.padForSystemBars(findViewById(R.id.root), true, true);
        session = new UserSession(this);

        adapter = new ItemAdapter();
        RecyclerView list = findViewById(R.id.myReports);
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(adapter);

        findViewById(R.id.backButton).setOnClickListener(v -> finish());
        findViewById(R.id.editProfileButton).setOnClickListener(v -> {
            if (getSupportFragmentManager().findFragmentByTag(EditProfileDialog.TAG) == null) {
                new EditProfileDialog().show(getSupportFragmentManager(), EditProfileDialog.TAG);
            }
        });
        getSupportFragmentManager().setFragmentResultListener(EditProfileDialog.RESULT_SAVED, this,
                (key, result) -> refresh());
        findViewById(R.id.myReportsAdd).setOnClickListener(v -> ReportActivity.startNew(this, Item.TYPE_LOST));
        findViewById(R.id.logoutButton).setOnClickListener(v -> {
            session.logout();
            // Clear the back stack, so Back from the sign-in screen leaves the app.
            Intent intent = new Intent(this, LoginActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private void refresh() {
        String name = session.getName();
        String phone = session.getPhone();
        ((TextView) findViewById(R.id.profileName)).setText(name);
        ((TextView) findViewById(R.id.profileEmail)).setText(session.getEmail());
        ((TextView) findViewById(R.id.profileInitials)).setText(initials(name));
        bindRow(R.id.rowPhone, R.drawable.ic_phone, R.color.found, R.string.row_phone,
                phone.isEmpty() ? getString(R.string.not_set) : phone);
        bindRow(R.id.rowLocationAccess, R.drawable.ic_my_location, R.color.icon_teal, R.string.row_location_access,
                getString(LocationHelper.hasPermission(this) ? R.string.allowed : R.string.not_allowed));
        bindRow(R.id.rowVersion, R.drawable.ic_info, R.color.icon_gray, R.string.row_version,
                BuildConfig.VERSION_NAME);

        final int token = ++loadToken;
        final String email = session.getEmail();
        final Context app = getApplicationContext();
        Background.run(() -> {
            List<Item> mine = ItemDbHelper.getInstance(app).getByReporter(email);
            Background.onMain(() -> {
                if (token == loadToken && !isDestroyed()) showReports(mine);
            });
        });
    }

    private void showReports(List<Item> mine) {
        int returned = 0;
        for (Item item : mine) {
            if (item.isReturned()) returned++;
        }
        bindStat(R.id.statMine, R.drawable.ic_person, R.color.primary, R.string.stat_my_reports, mine.size());
        bindStat(R.id.statMineReturned, R.drawable.ic_check, R.color.returned, R.string.stat_my_returned, returned);
        adapter.submitList(mine);
        findViewById(R.id.myReportsEmpty).setVisibility(mine.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void bindStat(@IdRes int tileId, @DrawableRes int icon, @ColorRes int color,
                          @StringRes int label, int count) {
        View tile = findViewById(tileId);
        ImageView iconView = tile.findViewById(R.id.statIcon);
        iconView.setImageResource(icon);
        ItemStyle.tintImage(iconView, android.R.color.white);
        ItemStyle.tintBackground(tile.findViewById(R.id.statIconBg), color);
        ((TextView) tile.findViewById(R.id.statCount)).setText(String.valueOf(count));
        ((TextView) tile.findViewById(R.id.statLabel)).setText(label);
    }

    private void bindRow(@IdRes int rowId, @DrawableRes int icon, @ColorRes int color,
                         @StringRes int label, String value) {
        View row = findViewById(rowId);
        ((ImageView) row.findViewById(R.id.rowIcon)).setImageResource(icon);
        ItemStyle.tintBackground(row.findViewById(R.id.rowIconBg), color);
        ((TextView) row.findViewById(R.id.rowLabel)).setText(label);
        ((TextView) row.findViewById(R.id.rowValue)).setText(value);
    }

    /** "Ana Petrova" -> "AP" */
    private String initials(String name) {
        StringBuilder sb = new StringBuilder();
        for (String part : name.trim().split("\\s+")) {
            if (!part.isEmpty() && sb.length() < 2) {
                sb.append(part.charAt(0));
            }
        }
        return sb.length() == 0 ? getString(R.string.no_initials) : sb.toString().toUpperCase(Locale.getDefault());
    }
}
