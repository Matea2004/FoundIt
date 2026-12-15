package com.example.foundit.util;

import android.content.Context;
import android.net.Uri;

import androidx.annotation.Nullable;
import androidx.annotation.WorkerThread;
import androidx.core.content.FileProvider;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * Keeps item photos in the app's private storage.
 *
 * The photo picker only gives temporary access to the chosen image,
 * so we copy it into our own folder and store that file's path in the database.
 * A photo taken with the camera is first written to a temporary file in the cache,
 * then copied the same way.
 */
public final class PhotoStorage {

    private static final String FOLDER = "photos";
    private static final String CAPTURE_FOLDER = "camera";   // must match res/xml/file_paths.xml

    private PhotoStorage() {
    }

    /** Copies the picked image into app storage. Returns the new file path, or null on failure. */
    @WorkerThread
    @Nullable
    public static String importPhoto(Context context, Uri source) {
        File dir = new File(context.getFilesDir(), FOLDER);
        if (!dir.exists() && !dir.mkdirs()) return null;

        File target = new File(dir, "item_" + System.currentTimeMillis());
        try (InputStream in = context.getContentResolver().openInputStream(source);
             OutputStream out = new FileOutputStream(target)) {
            if (in == null) return null;
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
            return target.getAbsolutePath();
        } catch (IOException | SecurityException e) {
            //noinspection ResultOfMethodCallIgnored
            target.delete();
            return null;
        }
    }

    /**
     * Copies a photo bundled in the APK (assets/sample_photos) into app storage, so a sample report's photo
     * works like any other: shown offline, and deleted with the report. Returns the file path, or null.
     */
    @WorkerThread
    @Nullable
    public static String importAsset(Context context, String assetPath) {
        File dir = new File(context.getFilesDir(), FOLDER);
        if (!dir.exists() && !dir.mkdirs()) return null;
        File target = new File(dir, "sample_" + new File(assetPath).getName());
        try (InputStream in = context.getAssets().open(assetPath);
             OutputStream out = new FileOutputStream(target)) {
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
            return target.getAbsolutePath();
        } catch (IOException e) {
            //noinspection ResultOfMethodCallIgnored
            target.delete();
            return null;
        }
    }

    /**
     * A new empty file the camera app can write into, as a content:// Uri it is allowed to open.
     * Returns null if the file can't be created.
     */
    @WorkerThread
    @Nullable
    public static Uri newCaptureUri(Context context) {
        File dir = new File(context.getCacheDir(), CAPTURE_FOLDER);
        if (!dir.exists() && !dir.mkdirs()) return null;
        File file = new File(dir, "capture_" + System.currentTimeMillis() + ".jpg");
        try {
            if (!file.exists() && !file.createNewFile()) return null;
        } catch (IOException e) {
            return null;
        }
        return FileProvider.getUriForFile(context, context.getPackageName() + ".fileprovider", file);
    }

    /** Removes temporary camera files; the photos that were kept are already in the photos folder. */
    @WorkerThread
    public static void deleteCaptures(Context context) {
        File[] files = new File(context.getCacheDir(), CAPTURE_FOLDER).listFiles();
        if (files == null) return;
        for (File file : files) {
            //noinspection ResultOfMethodCallIgnored
            file.delete();
        }
    }

    public static void delete(@Nullable String path) {
        if (path != null && !path.isEmpty()) {
            //noinspection ResultOfMethodCallIgnored
            new File(path).delete();
        }
    }
}
