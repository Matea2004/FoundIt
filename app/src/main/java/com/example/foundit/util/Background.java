package com.example.foundit.util;

import android.os.Handler;
import android.os.Looper;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Runs slow work off the main thread, then delivers the result back on the main thread.
 * Database and file work share one thread, so writes and the reads after them stay in order.
 * Network lookups (Geocoder) get their own threads, so a slow network never holds up the lists.
 */
public final class Background {

    private static final ExecutorService DISK = Executors.newSingleThreadExecutor();
    private static final ExecutorService NETWORK = Executors.newCachedThreadPool();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private Background() {
    }

    /** Database queries, file copies and photo deletes. */
    public static void run(Runnable work) {
        DISK.execute(work);
    }

    /** Geocoder lookups. */
    public static void network(Runnable work) {
        NETWORK.execute(work);
    }

    public static void onMain(Runnable work) {
        MAIN.post(work);
    }
}
