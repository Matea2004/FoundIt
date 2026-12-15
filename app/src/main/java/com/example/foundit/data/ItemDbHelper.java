package com.example.foundit.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.DatabaseUtils;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import androidx.annotation.Nullable;

import com.example.foundit.model.Item;
import com.example.foundit.model.ItemFilter;

import java.util.ArrayList;
import java.util.List;
import java.util.TimeZone;

/**
 * SQLite database for item reports, with all CRUD operations.
 * Use {@link #getInstance(Context)} so the whole app shares one connection,
 * and call it from a background thread ({@link com.example.foundit.util.Background}).
 */
public class ItemDbHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "foundit.db";
    /**
     * 1-2: first versions (2 only changed the sample data).
     * 3: reporter_phone column, indexes, contact details for the sample reports.
     * 4: search_text column (Cyrillic/Latin search); new Macedonian sample reports with photos.
     */
    private static final int DB_VERSION = 4;

    public static final String TABLE_ITEMS = "items";
    public static final String COL_ID = "_id";
    public static final String COL_TITLE = "title";
    public static final String COL_DESCRIPTION = "description";
    public static final String COL_CATEGORY = "category";
    public static final String COL_DATE = "date";
    public static final String COL_LOCATION = "location";
    public static final String COL_LATITUDE = "latitude";
    public static final String COL_LONGITUDE = "longitude";
    public static final String COL_TYPE = "type";
    public static final String COL_PHOTO = "photo";
    public static final String COL_RETURNED = "returned";
    public static final String COL_REPORTER_NAME = "reporter_name";
    public static final String COL_REPORTER_EMAIL = "reporter_email";
    public static final String COL_REPORTER_PHONE = "reporter_phone";
    public static final String COL_CREATED_AT = "created_at";
    /** Title, description, place and category folded by {@link SearchText}; only used for searching. */
    public static final String COL_SEARCH = "search_text";

    private static final String SQL_CREATE_ITEMS =
            "CREATE TABLE " + TABLE_ITEMS + " ("
                    + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + COL_TITLE + " TEXT NOT NULL, "
                    + COL_DESCRIPTION + " TEXT, "
                    + COL_CATEGORY + " TEXT NOT NULL, "
                    + COL_DATE + " INTEGER NOT NULL, "
                    + COL_LOCATION + " TEXT NOT NULL, "
                    + COL_LATITUDE + " REAL, "
                    + COL_LONGITUDE + " REAL, "
                    + COL_TYPE + " TEXT NOT NULL CHECK (" + COL_TYPE + " IN ('LOST', 'FOUND')), "
                    + COL_PHOTO + " TEXT, "
                    + COL_RETURNED + " INTEGER NOT NULL DEFAULT 0, "
                    + COL_REPORTER_NAME + " TEXT, "
                    + COL_REPORTER_EMAIL + " TEXT, "
                    + COL_REPORTER_PHONE + " TEXT, "
                    + COL_CREATED_AT + " INTEGER NOT NULL, "
                    + COL_SEARCH + " TEXT)";

    /** Indexes for the list queries (type + date range), category filters and "my reports". */
    private static final String[] SQL_CREATE_INDEXES = {
            "CREATE INDEX IF NOT EXISTS idx_items_type_date ON " + TABLE_ITEMS
                    + " (" + COL_TYPE + ", " + COL_DATE + ")",
            "CREATE INDEX IF NOT EXISTS idx_items_category ON " + TABLE_ITEMS + " (" + COL_CATEGORY + ")",
            "CREATE INDEX IF NOT EXISTS idx_items_reporter ON " + TABLE_ITEMS + " (" + COL_REPORTER_EMAIL + ")"
    };

    /** Open reports first, then newest first. */
    private static final String DEFAULT_ORDER =
            COL_RETURNED + " ASC, " + COL_DATE + " DESC, " + COL_ID + " DESC";

    private static ItemDbHelper instance;

    private final Context appContext;   // for copying the sample photos when the database is created

    public static synchronized ItemDbHelper getInstance(Context context) {
        if (instance == null) {
            instance = new ItemDbHelper(context.getApplicationContext());
        }
        return instance;
    }

    private ItemDbHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
        appContext = context;
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(SQL_CREATE_ITEMS);
        createIndexes(db);
        insertSamples(db);
    }

    /** Example reports, so the app isn't empty on first launch. Their photos come from the APK's assets. */
    private void insertSamples(SQLiteDatabase db) {
        for (Item item : SampleData.items(appContext)) {
            db.insert(TABLE_ITEMS, null, toValues(item));
        }
    }

    /**
     * Upgrades keep every report people have posted: columns are only ever added.
     * Runs inside a transaction, so a failed upgrade leaves the old database untouched.
     */
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 3) {
            db.execSQL("ALTER TABLE " + TABLE_ITEMS + " ADD COLUMN " + COL_REPORTER_PHONE + " TEXT");
            createIndexes(db);
        }
        if (oldVersion < 4) {
            db.execSQL("ALTER TABLE " + TABLE_ITEMS + " ADD COLUMN " + COL_SEARCH + " TEXT");
            // Swap the old English example reports for the new ones; reports people posted stay.
            // Version 2 samples had no email, version 3 samples had example.com addresses.
            db.delete(TABLE_ITEMS, COL_REPORTER_NAME + " = ? AND " + COL_REPORTER_EMAIL + " IS NULL",
                    new String[]{SampleData.LEGACY_REPORTER});
            for (String email : SampleData.LEGACY_SAMPLE_EMAILS) {
                db.delete(TABLE_ITEMS, COL_REPORTER_EMAIL + " = ?", new String[]{email});
            }
            fillSearchText(db);
            insertSamples(db);
        }
    }

    /** Computes search_text for rows written before the column existed. */
    private static void fillSearchText(SQLiteDatabase db) {
        try (Cursor c = db.query(TABLE_ITEMS, new String[]{COL_ID, COL_TITLE, COL_DESCRIPTION, COL_LOCATION, COL_CATEGORY},
                null, null, null, null, null)) {
            while (c.moveToNext()) {
                ContentValues v = new ContentValues();
                v.put(COL_SEARCH, searchText(c.getString(1), c.getString(2), c.getString(3), c.getString(4)));
                db.update(TABLE_ITEMS, v, COL_ID + " = ?", new String[]{String.valueOf(c.getLong(0))});
            }
        }
    }

    static String searchText(String title, String description, String location, String category) {
        return SearchText.fold(title + " \n " + (description == null ? "" : description) + " \n " + location
                + " \n " + category + " " + Categories.searchWords(category));
    }

    private static void createIndexes(SQLiteDatabase db) {
        for (String sql : SQL_CREATE_INDEXES) {
            db.execSQL(sql);
        }
    }

    // ---------- Create ----------

    /** Inserts a new report and returns its new id (or -1 on failure). */
    public long insert(Item item) {
        if (item.getCreatedAt() == 0) {
            item.setCreatedAt(System.currentTimeMillis());
        }
        long id = getWritableDatabase().insert(TABLE_ITEMS, null, toValues(item));
        item.setId(id);
        return id;
    }

    // ---------- Read ----------

    @Nullable
    public Item getById(long id) {
        try (Cursor c = getReadableDatabase().query(TABLE_ITEMS, null,
                COL_ID + " = ?", new String[]{String.valueOf(id)}, null, null, null)) {
            return c.moveToFirst() ? fromCursor(c) : null;
        }
    }

    public List<Item> getAll() {
        return query(null, null);
    }

    /**
     * Reports matching the filter. This is the one query behind the Lost, Found and Map tabs.
     * @param type {@link Item#TYPE_LOST}, {@link Item#TYPE_FOUND}, or null for both
     */
    public List<Item> find(@Nullable String type, ItemFilter filter) {
        ItemQuery q = ItemQuery.build(type, filter, System.currentTimeMillis(), TimeZone.getDefault());
        return query(q.selection, q.args);
    }

    /** Reports posted by one account, for the profile screen. */
    public List<Item> getByReporter(String email) {
        return query(COL_REPORTER_EMAIL + " = ? COLLATE NOCASE", new String[]{email});
    }

    public int countReturned() {
        return (int) DatabaseUtils.queryNumEntries(getReadableDatabase(), TABLE_ITEMS,
                COL_RETURNED + " = 1");
    }

    private List<Item> query(@Nullable String selection, @Nullable String[] args) {
        List<Item> items = new ArrayList<>();
        try (Cursor c = getReadableDatabase().query(TABLE_ITEMS, null, selection, args,
                null, null, DEFAULT_ORDER)) {
            while (c.moveToNext()) {
                items.add(fromCursor(c));
            }
        }
        return items;
    }

    // ---------- Update ----------

    public boolean update(Item item) {
        int rows = getWritableDatabase().update(TABLE_ITEMS, toValues(item),
                COL_ID + " = ?", new String[]{String.valueOf(item.getId())});
        return rows > 0;
    }

    public boolean setReturned(long id, boolean returned) {
        ContentValues values = new ContentValues();
        values.put(COL_RETURNED, returned ? 1 : 0);
        int rows = getWritableDatabase().update(TABLE_ITEMS, values,
                COL_ID + " = ?", new String[]{String.valueOf(id)});
        return rows > 0;
    }

    /** Keeps the name on the user's own reports in step with their profile. */
    public void updateReporterName(String email, String name) {
        ContentValues values = new ContentValues();
        values.put(COL_REPORTER_NAME, name);
        getWritableDatabase().update(TABLE_ITEMS, values,
                COL_REPORTER_EMAIL + " = ? COLLATE NOCASE", new String[]{email});
    }

    // ---------- Delete ----------

    public boolean delete(long id) {
        int rows = getWritableDatabase().delete(TABLE_ITEMS,
                COL_ID + " = ?", new String[]{String.valueOf(id)});
        return rows > 0;
    }

    // ---------- Mapping between Item and database rows ----------

    private static ContentValues toValues(Item item) {
        ContentValues v = new ContentValues();
        v.put(COL_TITLE, item.getTitle());
        v.put(COL_DESCRIPTION, item.getDescription());
        v.put(COL_CATEGORY, item.getCategory());
        v.put(COL_DATE, item.getDate());
        v.put(COL_LOCATION, item.getLocation());
        if (item.hasCoordinates()) {
            v.put(COL_LATITUDE, item.getLatitude());
            v.put(COL_LONGITUDE, item.getLongitude());
        } else {
            v.putNull(COL_LATITUDE);
            v.putNull(COL_LONGITUDE);
        }
        v.put(COL_TYPE, item.getType());
        v.put(COL_PHOTO, item.getPhotoPath());
        v.put(COL_RETURNED, item.isReturned() ? 1 : 0);
        v.put(COL_REPORTER_NAME, item.getReporterName());
        v.put(COL_REPORTER_EMAIL, item.getReporterEmail());
        v.put(COL_REPORTER_PHONE, item.getReporterPhone());
        v.put(COL_CREATED_AT, item.getCreatedAt() == 0 ? System.currentTimeMillis() : item.getCreatedAt());
        v.put(COL_SEARCH, searchText(item.getTitle(), item.getDescription(), item.getLocation(), item.getCategory()));
        return v;
    }

    private static Item fromCursor(Cursor c) {
        Item item = new Item();
        item.setId(c.getLong(c.getColumnIndexOrThrow(COL_ID)));
        item.setTitle(c.getString(c.getColumnIndexOrThrow(COL_TITLE)));
        item.setDescription(c.getString(c.getColumnIndexOrThrow(COL_DESCRIPTION)));
        item.setCategory(c.getString(c.getColumnIndexOrThrow(COL_CATEGORY)));
        item.setDate(c.getLong(c.getColumnIndexOrThrow(COL_DATE)));
        item.setLocation(c.getString(c.getColumnIndexOrThrow(COL_LOCATION)));
        int lat = c.getColumnIndexOrThrow(COL_LATITUDE);
        int lng = c.getColumnIndexOrThrow(COL_LONGITUDE);
        if (!c.isNull(lat) && !c.isNull(lng)) {
            item.setLatitude(c.getDouble(lat));
            item.setLongitude(c.getDouble(lng));
        }
        item.setType(c.getString(c.getColumnIndexOrThrow(COL_TYPE)));
        item.setPhotoPath(c.getString(c.getColumnIndexOrThrow(COL_PHOTO)));
        item.setReturned(c.getInt(c.getColumnIndexOrThrow(COL_RETURNED)) == 1);
        item.setReporterName(c.getString(c.getColumnIndexOrThrow(COL_REPORTER_NAME)));
        item.setReporterEmail(c.getString(c.getColumnIndexOrThrow(COL_REPORTER_EMAIL)));
        item.setReporterPhone(c.getString(c.getColumnIndexOrThrow(COL_REPORTER_PHONE)));
        item.setCreatedAt(c.getLong(c.getColumnIndexOrThrow(COL_CREATED_AT)));
        return item;
    }
}
