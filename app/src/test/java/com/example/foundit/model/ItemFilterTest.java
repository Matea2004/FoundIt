package com.example.foundit.model;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.TimeZone;

public class ItemFilterTest {

    private static final TimeZone SKOPJE = TimeZone.getTimeZone("Europe/Skopje");

    /** 14 Dec 2026, 20:30 in Skopje. */
    private static final long NOW = at(2026, Calendar.DECEMBER, 14, 20, 30);

    private static long at(int year, int month, int day, int hour, int minute) {
        Calendar c = Calendar.getInstance(SKOPJE);
        c.clear();
        c.set(year, month, day, hour, minute);
        return c.getTimeInMillis();
    }

    private static long endOf(int year, int month, int day) {
        return at(year, month, day + 1, 0, 0) - 1;
    }

    @Test
    public void noFilterIsInactiveAndHasNoDateBounds() {
        assertFalse(ItemFilter.NONE.isActive());
        assertNull(ItemFilter.NONE.dateBounds(NOW, SKOPJE));
    }

    @Test
    public void todayCoversTheWholeLocalDay() {
        long[] bounds = ItemFilter.NONE.withDateRange(ItemFilter.DateRange.TODAY).dateBounds(NOW, SKOPJE);
        assertArrayEquals(new long[]{at(2026, Calendar.DECEMBER, 14, 0, 0), endOf(2026, Calendar.DECEMBER, 14)}, bounds);
    }

    @Test
    public void lastSevenDaysIsTodayAndTheSixDaysBefore() {
        long[] bounds = ItemFilter.NONE.withDateRange(ItemFilter.DateRange.LAST_7_DAYS).dateBounds(NOW, SKOPJE);
        assertEquals(at(2026, Calendar.DECEMBER, 8, 0, 0), bounds[0]);
        assertEquals(endOf(2026, Calendar.DECEMBER, 14), bounds[1]);
    }

    @Test
    public void lastThirtyDaysCrossesTheMonthStart() {
        long[] bounds = ItemFilter.NONE.withDateRange(ItemFilter.DateRange.LAST_30_DAYS).dateBounds(NOW, SKOPJE);
        assertEquals(at(2026, Calendar.NOVEMBER, 15, 0, 0), bounds[0]);
    }

    @Test
    public void customRangeIncludesBothEndDays() {
        long start = at(2026, Calendar.DECEMBER, 1, 12, 0);
        long end = at(2026, Calendar.DECEMBER, 3, 12, 0);
        long[] bounds = ItemFilter.NONE.withCustomRange(start, end).dateBounds(NOW, SKOPJE);
        assertArrayEquals(new long[]{at(2026, Calendar.DECEMBER, 1, 0, 0), endOf(2026, Calendar.DECEMBER, 3)}, bounds);
    }

    @Test
    public void customRangeGivenBackwardsIsPutInOrder() {
        long early = at(2026, Calendar.DECEMBER, 1, 12, 0);
        long late = at(2026, Calendar.DECEMBER, 3, 12, 0);
        ItemFilter filter = ItemFilter.NONE.withCustomRange(late, early);
        assertEquals(early, filter.getCustomStart());
        assertEquals(late, filter.getCustomEnd());
    }

    @Test
    public void dayBoundsFollowDaylightSavingChanges() {
        // 29 March 2026: clocks go forward in Skopje, so that day has 23 hours.
        long noon = at(2026, Calendar.MARCH, 29, 12, 0);
        long[] bounds = ItemFilter.NONE.withDateRange(ItemFilter.DateRange.TODAY).dateBounds(noon, SKOPJE);
        assertEquals(23L * 60 * 60 * 1000 - 1, bounds[1] - bounds[0]);
    }

    @Test
    public void searchTextIsTrimmedAndMakesTheFilterActive() {
        ItemFilter filter = ItemFilter.NONE.withQuery("  keys ");
        assertEquals("keys", filter.getQuery());
        assertTrue(filter.isActive());
        assertFalse(ItemFilter.NONE.withQuery("   ").isActive());
    }

    @Test
    public void categoriesCanBeAddedAndRemoved() {
        ItemFilter filter = ItemFilter.NONE.withCategories(Arrays.asList("Bags", "Keys"));
        assertTrue(filter.isActive());
        assertEquals(Collections.singletonList("Keys"), filter.withoutCategory("Bags").getCategories());
        assertFalse(filter.withoutCategory("Bags").withoutCategory("Keys").isActive());
    }

    @Test
    public void equalityIgnoresCustomDatesUnlessTheRangeIsCustom() {
        ItemFilter a = new ItemFilter("", Collections.emptyList(), ItemFilter.DateRange.TODAY, 1, 2);
        ItemFilter b = new ItemFilter("", Collections.emptyList(), ItemFilter.DateRange.TODAY, 5, 9);
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
        assertNotEquals(a.withCustomRange(1, 2), b.withCustomRange(5, 9));
    }
}
