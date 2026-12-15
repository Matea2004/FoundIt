package com.example.foundit.util;

import android.content.Context;
import android.text.format.DateUtils;

import com.example.foundit.R;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/**
 * Formatting helpers for dates, distances and coordinates.
 */
public final class Formatters {

    private static final long WEEK = 7 * DateUtils.DAY_IN_MILLIS;

    private Formatters() {
    }

    /** "23 Nov 2026" */
    public static String date(long millis) {
        return new SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(new Date(millis));
    }

    /** "3 Dec – 10 Dec 2026" */
    public static String dateRange(long start, long end) {
        String from = new SimpleDateFormat("d MMM", Locale.getDefault()).format(new Date(start));
        return from + " – " + date(end);
    }

    /** "Today", "Yesterday", "3 days ago" */
    public static String relativeDay(long millis) {
        long now = System.currentTimeMillis();
        return DateUtils.getRelativeTimeSpanString(Math.min(millis, now), now,
                DateUtils.DAY_IN_MILLIS).toString();
    }

    /** "Reported today", "Reported 3 days ago", "Reported on 2 Nov 2026" */
    public static String reported(Context context, long millis) {
        if (System.currentTimeMillis() - millis >= WEEK) {
            return context.getString(R.string.reported_on, date(millis));
        }
        return context.getString(R.string.reported_when,
                relativeDay(millis).toLowerCase(Locale.getDefault()));
    }

    /** "Monday, 30 November" */
    public static String longToday() {
        return new SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(new Date());
    }

    /** "350 m" or "2.4 km" */
    public static String distance(float meters) {
        if (meters < 1000) {
            return String.format(Locale.getDefault(), "%d m", Math.round(meters / 10f) * 10);
        }
        return String.format(Locale.getDefault(), "%.1f km", meters / 1000f);
    }

    /** "41.99612, 21.43160" */
    public static String coordinates(double lat, double lng) {
        return String.format(Locale.US, "%.5f, %.5f", lat, lng);
    }

    /** Converts a local date to the UTC-midnight value MaterialDatePicker expects. */
    public static long toPickerSelection(long localMillis) {
        Calendar local = Calendar.getInstance();
        local.setTimeInMillis(localMillis);
        Calendar utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        utc.clear();
        utc.set(local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH));
        return utc.getTimeInMillis();
    }

    /** Converts a MaterialDatePicker selection to noon on that day in local time. */
    public static long fromPickerSelection(long utcMillis) {
        Calendar utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        utc.setTimeInMillis(utcMillis);
        Calendar local = Calendar.getInstance();
        local.clear();
        local.set(utc.get(Calendar.YEAR), utc.get(Calendar.MONTH), utc.get(Calendar.DAY_OF_MONTH), 12, 0);
        return local.getTimeInMillis();
    }
}
