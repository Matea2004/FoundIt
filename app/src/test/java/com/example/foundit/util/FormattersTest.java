package com.example.foundit.util;

import static org.junit.Assert.assertEquals;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.Calendar;
import java.util.Locale;
import java.util.TimeZone;

public class FormattersTest {

    private Locale savedLocale;
    private TimeZone savedZone;

    @Before
    public void setUp() {
        savedLocale = Locale.getDefault();
        savedZone = TimeZone.getDefault();
        Locale.setDefault(Locale.UK);
        TimeZone.setDefault(TimeZone.getTimeZone("Europe/Skopje"));
    }

    @After
    public void tearDown() {
        Locale.setDefault(savedLocale);
        TimeZone.setDefault(savedZone);
    }

    @Test
    public void coordinatesAlwaysUseADecimalPoint() {
        Locale.setDefault(Locale.GERMANY);
        assertEquals("41.99612, 21.43160", Formatters.coordinates(41.996123, 21.4316));
    }

    @Test
    public void distanceInMetresIsRoundedToTens() {
        assertEquals("350 m", Formatters.distance(347f));
        assertEquals("1.0 km", Formatters.distance(1000f));
        assertEquals("2.4 km", Formatters.distance(2420f));
    }

    @Test
    public void dateUsesDayMonthYear() {
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(2026, Calendar.NOVEMBER, 23, 15, 0);
        assertEquals("23 Nov 2026", Formatters.date(c.getTimeInMillis()));
    }

    @Test
    public void dateRangeShowsTheYearOnce() {
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(2026, Calendar.DECEMBER, 3, 12, 0);
        long start = c.getTimeInMillis();
        c.set(2026, Calendar.DECEMBER, 10, 12, 0);
        assertEquals("3 Dec – 10 Dec 2026", Formatters.dateRange(start, c.getTimeInMillis()));
    }

    @Test
    public void datePickerSelectionRoundTripsToNoonOnTheSameDay() {
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(2026, Calendar.DECEMBER, 14, 23, 45);   // late evening: a different UTC day is a classic bug
        long picker = Formatters.toPickerSelection(c.getTimeInMillis());

        Calendar utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        utc.setTimeInMillis(picker);
        assertEquals(14, utc.get(Calendar.DAY_OF_MONTH));
        assertEquals(0, utc.get(Calendar.HOUR_OF_DAY));

        Calendar back = Calendar.getInstance();
        back.setTimeInMillis(Formatters.fromPickerSelection(picker));
        assertEquals(14, back.get(Calendar.DAY_OF_MONTH));
        assertEquals(12, back.get(Calendar.HOUR_OF_DAY));
    }
}
