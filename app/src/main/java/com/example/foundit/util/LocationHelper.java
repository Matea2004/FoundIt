package com.example.foundit.util;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.net.Uri;

import androidx.annotation.Nullable;
import androidx.annotation.WorkerThread;
import androidx.core.content.ContextCompat;

import com.example.foundit.model.Item;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.tasks.CancellationTokenSource;

import java.io.IOException;
import java.util.List;
import java.util.Locale;

/**
 * Location features: permission check, current location (Fused Location Provider),
 * address lookup (Geocoder), distances, and opening a maps app.
 */
public final class LocationHelper {

    public static final String[] PERMISSIONS = {
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
    };

    public interface LocationCallback {
        void onResult(@Nullable Location location);
    }

    public interface AddressCallback {
        void onResult(@Nullable String address);
    }

    private LocationHelper() {
    }

    public static boolean hasPermission(Context context) {
        return ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    /**
     * Gets a fresh location fix, falling back to the last known location.
     * Delivers null when permission is missing or location is turned off.
     */
    @SuppressLint("MissingPermission") // checked by hasPermission() first
    public static void getCurrentLocation(Context context, LocationCallback callback) {
        if (!hasPermission(context)) {
            callback.onResult(null);
            return;
        }
        FusedLocationProviderClient client = LocationServices.getFusedLocationProviderClient(context);
        client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, new CancellationTokenSource().getToken())
                .addOnSuccessListener(location -> {
                    if (location != null) {
                        callback.onResult(location);
                    } else {
                        client.getLastLocation()
                                .addOnSuccessListener(callback::onResult)
                                .addOnFailureListener(e -> callback.onResult(null));
                    }
                })
                .addOnFailureListener(e -> callback.onResult(null));
    }

    /** Looks up a readable address for coordinates, e.g. "Rugjer Boshkovikj 18, Skopje". */
    public static void reverseGeocode(Context context, double lat, double lng, AddressCallback callback) {
        Context app = context.getApplicationContext();
        Background.network(() -> {
            String address = reverseGeocodeNow(app, lat, lng);
            Background.onMain(() -> callback.onResult(address));
        });
    }

    @WorkerThread
    @Nullable
    @SuppressWarnings("deprecation") // the blocking call works on every API level we support
    private static String reverseGeocodeNow(Context context, double lat, double lng) {
        if (!Geocoder.isPresent()) return null;
        try {
            List<Address> results = new Geocoder(context, Locale.getDefault()).getFromLocation(lat, lng, 1);
            if (results != null && !results.isEmpty()) {
                return format(results.get(0));
            }
        } catch (IOException | IllegalArgumentException ignored) {
            // No network or no result: the caller falls back to coordinates.
        }
        return null;
    }

    /** Finds coordinates for a typed address. Returns {lat, lng} or null. */
    @WorkerThread
    @Nullable
    @SuppressWarnings("deprecation")
    public static double[] geocodeNow(Context context, String address) {
        if (!Geocoder.isPresent() || address == null || address.trim().isEmpty()) return null;
        try {
            List<Address> results = new Geocoder(context, Locale.getDefault()).getFromLocationName(address, 1);
            if (results != null && !results.isEmpty()) {
                Address a = results.get(0);
                return new double[]{a.getLatitude(), a.getLongitude()};
            }
        } catch (IOException | IllegalArgumentException ignored) {
            // Leave the report without coordinates.
        }
        return null;
    }

    /** Short "place, city" form, e.g. "Partizanska 12, Skopje". */
    private static String format(Address a) {
        String place = a.getThoroughfare();
        if (place != null && a.getSubThoroughfare() != null) {
            place = place + " " + a.getSubThoroughfare();
        }
        if (place == null && a.getFeatureName() != null && !a.getFeatureName().matches("\\d.*")
                && !a.getFeatureName().contains("+")) {
            place = a.getFeatureName();   // a named place; skip bare house numbers and plus codes
        }
        String city = a.getLocality() != null ? a.getLocality() : a.getSubAdminArea();
        if (place != null && city != null && !place.equals(city)) return place + ", " + city;
        if (place != null) return place;
        if (city != null) return city;
        return a.getMaxAddressLineIndex() >= 0 ? a.getAddressLine(0) : null;
    }

    /** Straight-line distance in meters. */
    public static float distanceMeters(double fromLat, double fromLng, double toLat, double toLng) {
        float[] result = new float[1];
        Location.distanceBetween(fromLat, fromLng, toLat, toLng, result);
        return result[0];
    }

    /** Opens the item's location in a maps app. Returns false if none is installed. */
    public static boolean openInMaps(Context context, Item item) {
        Uri uri;
        if (item.hasCoordinates()) {
            String latLng = item.getLatitude() + "," + item.getLongitude();
            uri = Uri.parse("geo:" + latLng + "?q=" + latLng + "(" + Uri.encode(item.getTitle()) + ")");
        } else {
            uri = Uri.parse("geo:0,0?q=" + Uri.encode(item.getLocation()));
        }
        try {
            context.startActivity(new Intent(Intent.ACTION_VIEW, uri));
            return true;
        } catch (ActivityNotFoundException e) {
            // No maps app: try the browser instead.
            String query = item.hasCoordinates()
                    ? item.getLatitude() + "," + item.getLongitude()
                    : item.getLocation();
            Uri web = Uri.parse("https://www.google.com/maps/search/?api=1&query=" + Uri.encode(query));
            try {
                context.startActivity(new Intent(Intent.ACTION_VIEW, web));
                return true;
            } catch (ActivityNotFoundException ignored) {
                return false;
            }
        }
    }
}
