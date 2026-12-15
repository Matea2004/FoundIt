package com.example.foundit.data;

import com.example.foundit.model.ItemFilter;

import java.util.ArrayList;
import java.util.List;
import java.util.TimeZone;

/**
 * Turns a report type and an {@link ItemFilter} into one SQL WHERE clause with "?" placeholders.
 * User input only ever goes into {@link #args}, never into the SQL text.
 */
public final class ItemQuery {

    /** Null when nothing is filtered. */
    public final String selection;
    public final String[] args;

    private ItemQuery(String selection, String[] args) {
        this.selection = selection;
        this.args = args;
    }

    /**
     * @param type {@code Item.TYPE_LOST}, {@code Item.TYPE_FOUND}, or null for both
     * @param now  current time, for the date presets
     */
    public static ItemQuery build(String type, ItemFilter filter, long now, TimeZone zone) {
        List<String> clauses = new ArrayList<>();
        List<String> args = new ArrayList<>();

        if (type != null) {
            clauses.add(ItemDbHelper.COL_TYPE + " = ?");
            args.add(type);
        }

        // The search_text column holds title, description, place and category, folded by SearchText,
        // so Cyrillic and Latin spellings (and upper/lower case) match each other.
        String query = SearchText.fold(filter.getQuery()).trim();
        if (!query.isEmpty()) {
            clauses.add(ItemDbHelper.COL_SEARCH + " LIKE ? ESCAPE '\\'");
            args.add("%" + escapeLike(query) + "%");
        }

        List<String> categories = filter.getCategories();
        if (!categories.isEmpty()) {
            StringBuilder in = new StringBuilder(ItemDbHelper.COL_CATEGORY).append(" IN (");
            for (int i = 0; i < categories.size(); i++) {
                in.append(i == 0 ? "?" : ", ?");
                args.add(categories.get(i));
            }
            clauses.add(in.append(')').toString());
        }

        long[] bounds = filter.dateBounds(now, zone);
        if (bounds != null) {
            clauses.add(ItemDbHelper.COL_DATE + " BETWEEN ? AND ?");
            args.add(String.valueOf(bounds[0]));
            args.add(String.valueOf(bounds[1]));
        }

        if (clauses.isEmpty()) return new ItemQuery(null, null);
        StringBuilder where = new StringBuilder();
        for (String clause : clauses) {
            if (where.length() > 0) where.append(" AND ");
            where.append(clause);
        }
        return new ItemQuery(where.toString(), args.toArray(new String[0]));
    }

    /** Makes %, _ and \ in the search text match literally. */
    static String escapeLike(String text) {
        return text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
