package com.example.foundit.model;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.TimeZone;

/**
 * What the user is looking for: search text, categories and a date range.
 * One instance is shared by the Lost, Found and Map tabs. Immutable: every change returns a copy.
 */
public final class ItemFilter {

    /** Date presets offered in the filter sheet. */
    public enum DateRange { ANY, TODAY, LAST_7_DAYS, LAST_30_DAYS, CUSTOM }

    public static final ItemFilter NONE =
            new ItemFilter("", Collections.emptyList(), DateRange.ANY, 0, 0);

    private final String query;
    private final List<String> categories;
    private final DateRange dateRange;
    private final long customStart;   // CUSTOM only: any time on the first day (local time)
    private final long customEnd;     // CUSTOM only: any time on the last day (local time)

    public ItemFilter(String query, Collection<String> categories, DateRange dateRange,
                      long customStart, long customEnd) {
        this.query = query == null ? "" : query.trim();
        this.categories = Collections.unmodifiableList(new ArrayList<>(categories));
        this.dateRange = dateRange == null ? DateRange.ANY : dateRange;
        this.customStart = Math.min(customStart, customEnd);
        this.customEnd = Math.max(customStart, customEnd);
    }

    public String getQuery() { return query; }
    public List<String> getCategories() { return categories; }
    public DateRange getDateRange() { return dateRange; }
    public long getCustomStart() { return customStart; }
    public long getCustomEnd() { return customEnd; }

    /** True when anything narrows the results. */
    public boolean isActive() {
        return !query.isEmpty() || !categories.isEmpty() || dateRange != DateRange.ANY;
    }

    public ItemFilter withQuery(String newQuery) {
        return new ItemFilter(newQuery, categories, dateRange, customStart, customEnd);
    }

    public ItemFilter withCategories(Collection<String> newCategories) {
        return new ItemFilter(query, newCategories, dateRange, customStart, customEnd);
    }

    public ItemFilter withoutCategory(String category) {
        List<String> rest = new ArrayList<>(categories);
        rest.remove(category);
        return withCategories(rest);
    }

    public ItemFilter withDateRange(DateRange range) {
        return new ItemFilter(query, categories, range, customStart, customEnd);
    }

    public ItemFilter withCustomRange(long start, long end) {
        return new ItemFilter(query, categories, DateRange.CUSTOM, start, end);
    }

    /**
     * The inclusive [from, to] window in epoch millis for the date filter, or null for "any time".
     * Whole local days: "Last 7 days" is today plus the 6 days before it.
     */
    public long[] dateBounds(long now, TimeZone zone) {
        switch (dateRange) {
            case TODAY:
                return new long[]{startOfDay(now, zone, 0), endOfDay(now, zone)};
            case LAST_7_DAYS:
                return new long[]{startOfDay(now, zone, -6), endOfDay(now, zone)};
            case LAST_30_DAYS:
                return new long[]{startOfDay(now, zone, -29), endOfDay(now, zone)};
            case CUSTOM:
                return new long[]{startOfDay(customStart, zone, 0), endOfDay(customEnd, zone)};
            default:
                return null;
        }
    }

    private static long startOfDay(long millis, TimeZone zone, int addDays) {
        Calendar c = Calendar.getInstance(zone);
        c.setTimeInMillis(millis);
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        c.add(Calendar.DAY_OF_MONTH, addDays);
        return c.getTimeInMillis();
    }

    private static long endOfDay(long millis, TimeZone zone) {
        Calendar c = Calendar.getInstance(zone);
        c.setTimeInMillis(startOfDay(millis, zone, 1));
        c.add(Calendar.MILLISECOND, -1);
        return c.getTimeInMillis();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ItemFilter)) return false;
        ItemFilter f = (ItemFilter) o;
        boolean customEqual = dateRange != DateRange.CUSTOM
                || (customStart == f.customStart && customEnd == f.customEnd);
        return query.equals(f.query) && categories.equals(f.categories)
                && dateRange == f.dateRange && customEqual;
    }

    @Override
    public int hashCode() {
        return Objects.hash(query, categories, dateRange);
    }
}
