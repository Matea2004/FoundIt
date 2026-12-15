package com.example.foundit.model;

import java.util.Objects;

/**
 * A lost or found item report. One row in the SQLite "items" table.
 */
public class Item {

    public static final String TYPE_LOST = "LOST";
    public static final String TYPE_FOUND = "FOUND";

    private long id;
    private String title;
    private String description;
    private String category;
    private long date;              // when the item was lost or found (epoch millis)
    private String location;        // human-readable address or place name
    private Double latitude;        // null when no map position is known
    private Double longitude;
    private String type;            // TYPE_LOST or TYPE_FOUND
    private String photoPath;       // file in the app's private storage, or null
    private boolean returned;       // true once the item is back with its owner
    private String reporterName;
    private String reporterEmail;   // the account that owns the report
    private String reporterPhone;   // optional contact phone, may be null
    private long createdAt;

    public Item() {
    }

    public Item(String title, String description, String category, long date,
                String location, Double latitude, Double longitude, String type) {
        this.title = title;
        this.description = description;
        this.category = category;
        this.date = date;
        this.location = location;
        this.latitude = latitude;
        this.longitude = longitude;
        this.type = type;
    }

    public boolean isLost() {
        return TYPE_LOST.equals(type);
    }

    public boolean hasCoordinates() {
        return latitude != null && longitude != null;
    }

    public boolean hasPhoto() {
        return photoPath != null && !photoPath.isEmpty();
    }

    /** True when the signed-in account (by email) posted this report. */
    public boolean isOwnedBy(String email) {
        return reporterEmail != null && !reporterEmail.isEmpty() && reporterEmail.equalsIgnoreCase(email);
    }

    /** Everything a list row shows, for RecyclerView diffing. */
    public boolean sameContentAs(Item o) {
        return id == o.id && date == o.date && returned == o.returned
                && Objects.equals(title, o.title) && Objects.equals(description, o.description)
                && Objects.equals(category, o.category) && Objects.equals(location, o.location)
                && Objects.equals(latitude, o.latitude) && Objects.equals(longitude, o.longitude)
                && Objects.equals(type, o.type) && Objects.equals(photoPath, o.photoPath)
                && Objects.equals(reporterName, o.reporterName)
                && Objects.equals(reporterEmail, o.reporterEmail)
                && Objects.equals(reporterPhone, o.reporterPhone);
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public long getDate() { return date; }
    public void setDate(long date) { this.date = date; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public Double getLatitude() { return latitude; }
    public void setLatitude(Double latitude) { this.latitude = latitude; }

    public Double getLongitude() { return longitude; }
    public void setLongitude(Double longitude) { this.longitude = longitude; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getPhotoPath() { return photoPath; }
    public void setPhotoPath(String photoPath) { this.photoPath = photoPath; }

    public boolean isReturned() { return returned; }
    public void setReturned(boolean returned) { this.returned = returned; }

    public String getReporterName() { return reporterName; }
    public void setReporterName(String reporterName) { this.reporterName = reporterName; }

    public String getReporterEmail() { return reporterEmail; }
    public void setReporterEmail(String reporterEmail) { this.reporterEmail = reporterEmail; }

    public String getReporterPhone() { return reporterPhone; }
    public void setReporterPhone(String reporterPhone) { this.reporterPhone = reporterPhone; }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }
}
