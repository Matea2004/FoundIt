package com.example.foundit.ui;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.os.BundleCompat;

import com.bumptech.glide.Glide;
import com.example.foundit.R;
import com.example.foundit.data.Categories;
import com.example.foundit.data.ItemDbHelper;
import com.example.foundit.data.UserSession;
import com.example.foundit.model.Item;
import com.example.foundit.util.Background;
import com.example.foundit.util.Formatters;
import com.example.foundit.util.InsetsHelper;
import com.example.foundit.util.LocationHelper;
import com.example.foundit.util.PhoneNumbers;
import com.example.foundit.util.PhotoStorage;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.datepicker.CalendarConstraints;
import com.google.android.material.datepicker.DateValidatorPointBackward;
import com.google.android.material.datepicker.MaterialDatePicker;

import java.io.File;

/**
 * Create a new report, or edit one of your own (when started with an item id).
 * Handles the photo picker, category, date, location (current location, a pin picked
 * on the map, or a typed address) and the contact phone.
 */
public final class ReportActivity extends BaseActivity {

    private static final String EXTRA_ITEM_ID = "item_id";
    private static final String EXTRA_TYPE = "type";

    // Keys for keeping form state across rotation (the text fields keep their own text)
    private static final String KEY_TYPE = "type";
    private static final String KEY_CATEGORY = "category";
    private static final String KEY_DATE = "date";
    private static final String KEY_LAT = "lat";
    private static final String KEY_LNG = "lng";
    private static final String KEY_NEW_PHOTO = "new_photo";
    private static final String KEY_PHOTO_REMOVED = "photo_removed";
    private static final String KEY_PENDING_CAPTURE = "pending_capture";

    private long editingId = -1;
    @Nullable
    private Item editing;            // the report being edited, once loaded; null for a new report

    // Form state
    private String type = Item.TYPE_LOST;
    @Nullable
    private String category;
    private long date = System.currentTimeMillis();
    @Nullable
    private Double latitude;
    @Nullable
    private Double longitude;
    @Nullable
    private Uri newPhoto;            // picked or taken in this session, not yet copied into app storage
    @Nullable
    private Uri pendingCapture;      // file the camera app is writing into right now
    private boolean photoRemoved;    // the existing photo should be deleted on save

    // Views
    private TextView segmentLost;
    private TextView segmentFound;
    private ImageView photoPreview;
    private View photoPlaceholder;
    private View removePhotoButton;
    private EditText titleInput;
    private EditText descriptionInput;
    private EditText locationInput;
    private EditText phoneInput;
    private ChipGroup categoryGroup;
    private TextView dateValue;
    private View coordsRow;
    private TextView coordsText;
    private View locationProgress;
    private MaterialButton saveButton;

    private final ActivityResultLauncher<PickVisualMediaRequest> pickPhoto =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) {
                    newPhoto = uri;
                    photoRemoved = false;
                    showPhoto();
                }
            });

    /** The phone's camera app takes the picture, so the app itself needs no CAMERA permission. */
    private final ActivityResultLauncher<Uri> takePicture =
            registerForActivityResult(new ActivityResultContracts.TakePicture(), saved -> {
                if (Boolean.TRUE.equals(saved) && pendingCapture != null) {
                    newPhoto = pendingCapture;
                    photoRemoved = false;
                    showPhoto();
                }
                pendingCapture = null;
            });

    private final ActivityResultLauncher<String[]> locationPermission =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                if (LocationHelper.hasPermission(this)) {
                    useCurrentLocation();
                } else {
                    Toast.makeText(this, R.string.location_permission_denied_form, Toast.LENGTH_LONG).show();
                }
            });

    private final ActivityResultLauncher<Intent> pickOnMap =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                Intent data = result.getData();
                if (result.getResultCode() != Activity.RESULT_OK || data == null) return;
                double lat = data.getDoubleExtra(PickLocationActivity.EXTRA_LAT, 0);
                double lng = data.getDoubleExtra(PickLocationActivity.EXTRA_LNG, 0);
                setCoordinates(lat, lng);
                String address = data.getStringExtra(PickLocationActivity.EXTRA_ADDRESS);
                if (address != null) {
                    locationInput.setText(address);
                    locationInput.setError(null);
                } else if (locationInput.getText().toString().trim().isEmpty()) {
                    locationInput.setText(Formatters.coordinates(lat, lng));
                }
            });

    /** New report with "Lost" or "Found" already chosen. */
    public static void startNew(Context context, String type) {
        Intent intent = new Intent(context, ReportActivity.class);
        intent.putExtra(EXTRA_TYPE, type);
        context.startActivity(intent);
    }

    public static void startEdit(Context context, long itemId) {
        Intent intent = new Intent(context, ReportActivity.class);
        intent.putExtra(EXTRA_ITEM_ID, itemId);
        context.startActivity(intent);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_report);
        InsetsHelper.padForSystemBars(findViewById(R.id.root), true, true);

        segmentLost = findViewById(R.id.segmentLost);
        segmentFound = findViewById(R.id.segmentFound);
        photoPreview = findViewById(R.id.photoPreview);
        photoPlaceholder = findViewById(R.id.photoPlaceholder);
        removePhotoButton = findViewById(R.id.removePhotoButton);
        titleInput = findViewById(R.id.titleInput);
        descriptionInput = findViewById(R.id.descriptionInput);
        locationInput = findViewById(R.id.locationInput);
        phoneInput = findViewById(R.id.phoneInput);
        categoryGroup = findViewById(R.id.categoryGroup);
        dateValue = findViewById(R.id.dateValue);
        coordsRow = findViewById(R.id.coordsRow);
        coordsText = findViewById(R.id.coordsText);
        locationProgress = findViewById(R.id.locationProgress);
        saveButton = findViewById(R.id.saveButton);

        buildCategoryChips();

        editingId = getIntent().getLongExtra(EXTRA_ITEM_ID, -1);
        if (editingId != -1) {
            ((TextView) findViewById(R.id.formTitle)).setText(R.string.edit_report_title);
            saveButton.setText(R.string.save_changes);
            saveButton.setEnabled(false);   // until the report has loaded
            loadReport(savedInstanceState == null);
        }

        if (savedInstanceState != null) {
            restoreState(savedInstanceState);
        } else if (editingId == -1) {
            if (Item.TYPE_FOUND.equals(getIntent().getStringExtra(EXTRA_TYPE))) {
                type = Item.TYPE_FOUND;
            }
            phoneInput.setText(new UserSession(this).getPhone());
        }

        segmentLost.setOnClickListener(v -> setType(Item.TYPE_LOST));
        segmentFound.setOnClickListener(v -> setType(Item.TYPE_FOUND));
        findViewById(R.id.closeButton).setOnClickListener(v -> finish());
        findViewById(R.id.photoCard).setOnClickListener(v -> showPhotoSources());
        removePhotoButton.setOnClickListener(v -> {
            newPhoto = null;
            photoRemoved = true;
            showPhoto();
        });
        findViewById(R.id.dateRow).setOnClickListener(v -> showDatePicker());
        findViewById(R.id.useLocationRow).setOnClickListener(v -> useCurrentLocation());
        findViewById(R.id.pickOnMapRow).setOnClickListener(v ->
                pickOnMap.launch(PickLocationActivity.intent(this, latitude, longitude)));
        findViewById(R.id.clearCoordsButton).setOnClickListener(v -> setCoordinates(null, null));
        saveButton.setOnClickListener(v -> save());

        showFormState();
    }

    /** Puts the non-text form state on screen. */
    private void showFormState() {
        setType(type);
        selectCategoryChip(category);
        dateValue.setText(Formatters.date(date));
        setCoordinates(latitude, longitude);
        showPhoto();
    }

    /** Loads the report being edited. Only its owner may edit it. */
    private void loadReport(boolean fillForm) {
        final Context app = getApplicationContext();
        final long id = editingId;
        Background.run(() -> {
            Item loaded = ItemDbHelper.getInstance(app).getById(id);
            Background.onMain(() -> {
                if (isFinishing() || isDestroyed()) return;
                if (loaded == null || !loaded.isOwnedBy(new UserSession(this).getEmail())) {
                    Toast.makeText(this, R.string.not_your_report, Toast.LENGTH_SHORT).show();
                    finish();
                    return;
                }
                editing = loaded;
                if (fillForm) fillFromItem(loaded);
                showFormState();
                saveButton.setEnabled(true);
            });
        });
    }

    // ---------- Form setup ----------

    private void buildCategoryChips() {
        LayoutInflater inflater = getLayoutInflater();
        for (String name : Categories.ALL) {
            Chip chip = (Chip) inflater.inflate(R.layout.chip_category, categoryGroup, false);
            chip.setId(View.generateViewId());
            chip.setText(name);
            chip.setTag(name);
            chip.setChipIconResource(Categories.icon(name));
            categoryGroup.addView(chip);
        }
        categoryGroup.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) {
                category = null;
            } else {
                category = (String) group.findViewById(checkedIds.get(0)).getTag();
            }
        });
    }

    private void selectCategoryChip(@Nullable String name) {
        for (int i = 0; i < categoryGroup.getChildCount(); i++) {
            Chip chip = (Chip) categoryGroup.getChildAt(i);
            if (chip.getTag().equals(name)) {
                chip.setChecked(true);
            }
        }
    }

    private void fillFromItem(Item item) {
        type = item.getType();
        category = item.getCategory();
        date = item.getDate();
        latitude = item.getLatitude();
        longitude = item.getLongitude();
        titleInput.setText(item.getTitle());
        descriptionInput.setText(item.getDescription());
        locationInput.setText(item.getLocation());
        phoneInput.setText(item.getReporterPhone());
    }

    private void setType(String newType) {
        type = newType;
        segmentLost.setSelected(Item.TYPE_LOST.equals(type));
        segmentFound.setSelected(Item.TYPE_FOUND.equals(type));
    }

    // ---------- Photo ----------

    /** "Take Photo" or "Choose from Gallery". Without a camera, the gallery opens straight away. */
    @SuppressLint("InflateParams") // the sheet's content has no parent until the dialog adds it
    private void showPhotoSources() {
        if (!getPackageManager().hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)) {
            chooseFromGallery();
            return;
        }
        BottomSheetDialog sheet = new BottomSheetDialog(this);
        View content = getLayoutInflater().inflate(R.layout.sheet_photo_source, null, false);
        content.findViewById(R.id.sourceCamera).setOnClickListener(v -> {
            sheet.dismiss();
            takePhoto();
        });
        content.findViewById(R.id.sourceGallery).setOnClickListener(v -> {
            sheet.dismiss();
            chooseFromGallery();
        });
        sheet.setContentView(content);
        sheet.show();
    }

    private void chooseFromGallery() {
        pickPhoto.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                .build());
    }

    /** Creates the file for the new photo in the background, then opens the camera app. */
    private void takePhoto() {
        final Context app = getApplicationContext();
        Background.run(() -> {
            Uri target = PhotoStorage.newCaptureUri(app);
            Background.onMain(() -> {
                if (isFinishing() || isDestroyed()) return;
                if (target == null) {
                    Toast.makeText(this, R.string.photo_failed, Toast.LENGTH_LONG).show();
                    return;
                }
                pendingCapture = target;
                try {
                    takePicture.launch(target);
                } catch (ActivityNotFoundException e) {
                    pendingCapture = null;
                    Toast.makeText(this, R.string.no_camera_app, Toast.LENGTH_LONG).show();
                }
            });
        });
    }

    private void showPhoto() {
        boolean hasExisting = editing != null && editing.hasPhoto() && !photoRemoved;
        if (newPhoto != null) {
            Glide.with(this).load(newPhoto).centerCrop().into(photoPreview);
        } else if (hasExisting) {
            Glide.with(this).load(new File(editing.getPhotoPath())).centerCrop().into(photoPreview);
        } else {
            Glide.with(this).clear(photoPreview);
        }
        boolean showing = newPhoto != null || hasExisting;
        photoPreview.setVisibility(showing ? View.VISIBLE : View.GONE);
        removePhotoButton.setVisibility(showing ? View.VISIBLE : View.GONE);
        photoPlaceholder.setVisibility(showing ? View.GONE : View.VISIBLE);
    }

    // ---------- Date ----------

    private void showDatePicker() {
        MaterialDatePicker<Long> picker = MaterialDatePicker.Builder.datePicker()
                .setTitleText(R.string.date_picker_title)
                .setSelection(Formatters.toPickerSelection(date))
                .setCalendarConstraints(new CalendarConstraints.Builder()
                        .setValidator(DateValidatorPointBackward.now())   // no future dates
                        .build())
                .build();
        picker.addOnPositiveButtonClickListener(selection -> {
            date = Formatters.fromPickerSelection(selection);
            dateValue.setText(Formatters.date(date));
        });
        picker.show(getSupportFragmentManager(), "date_picker");
    }

    // ---------- Location ----------

    private void useCurrentLocation() {
        if (!LocationHelper.hasPermission(this)) {
            locationPermission.launch(LocationHelper.PERMISSIONS);
            return;
        }
        locationProgress.setVisibility(View.VISIBLE);
        LocationHelper.getCurrentLocation(this, location -> {
            if (isFinishing() || isDestroyed()) return;
            if (location == null) {
                locationProgress.setVisibility(View.GONE);
                Toast.makeText(this, R.string.location_unavailable, Toast.LENGTH_LONG).show();
                return;
            }
            setCoordinates(location.getLatitude(), location.getLongitude());
            LocationHelper.reverseGeocode(this, location.getLatitude(), location.getLongitude(), address -> {
                if (isFinishing() || isDestroyed()) return;
                locationProgress.setVisibility(View.GONE);
                if (address != null) {
                    locationInput.setText(address);
                    locationInput.setError(null);
                } else if (locationInput.getText().toString().trim().isEmpty()) {
                    locationInput.setText(Formatters.coordinates(location.getLatitude(), location.getLongitude()));
                }
            });
        });
    }

    private void setCoordinates(@Nullable Double lat, @Nullable Double lng) {
        latitude = lat;
        longitude = lng;
        if (lat != null && lng != null) {
            coordsText.setText(getString(R.string.coordinates_attached, Formatters.coordinates(lat, lng)));
            coordsRow.setVisibility(View.VISIBLE);
        } else {
            coordsRow.setVisibility(View.GONE);
        }
    }

    // ---------- Save ----------

    private void save() {
        String title = titleInput.getText().toString().trim();
        String description = descriptionInput.getText().toString().trim();
        String location = locationInput.getText().toString().trim();
        String phone = PhoneNumbers.clean(phoneInput.getText().toString());

        if (title.isEmpty()) {
            titleInput.setError(getString(R.string.error_title));
            titleInput.requestFocus();
            return;
        }
        if (category == null) {
            Toast.makeText(this, R.string.error_category, Toast.LENGTH_SHORT).show();
            return;
        }
        if (location.isEmpty() && latitude == null) {
            locationInput.setError(getString(R.string.error_location));
            locationInput.requestFocus();
            return;
        }
        if (!PhoneNumbers.isValidOrEmpty(phone)) {
            phoneInput.setError(getString(R.string.error_phone));
            phoneInput.requestFocus();
            return;
        }
        if (location.isEmpty()) {
            location = Formatters.coordinates(latitude, longitude);
        }

        final boolean isNew = editing == null;
        Item item = isNew ? new Item() : editing;
        item.setType(type);
        item.setTitle(title);
        item.setDescription(description);
        item.setCategory(category);
        item.setDate(date);
        item.setLocation(location);
        item.setLatitude(latitude);
        item.setLongitude(longitude);
        item.setReporterPhone(phone.isEmpty() ? null : phone);
        if (isNew) {
            UserSession session = new UserSession(this);
            item.setReporterName(session.getName());
            item.setReporterEmail(session.getEmail());
        }

        saveButton.setEnabled(false);
        final String oldPhoto = isNew ? null : editing.getPhotoPath();
        final Uri photoToImport = newPhoto;
        final boolean removePhoto = photoRemoved;
        final Context app = getApplicationContext();

        // Copying the photo and looking up coordinates can be slow, so do it in the background,
        // then write the database on the disk thread.
        Background.network(() -> {
            String importedPhoto = null;
            if (photoToImport != null) {
                importedPhoto = PhotoStorage.importPhoto(app, photoToImport);
                if (importedPhoto == null) {
                    Background.onMain(() -> saveFailed(R.string.photo_failed));
                    return;
                }
            }
            // A typed address without a pin: try to find its coordinates for the map.
            if (!item.hasCoordinates()) {
                double[] latLng = LocationHelper.geocodeNow(app, item.getLocation());
                if (latLng != null) {
                    item.setLatitude(latLng[0]);
                    item.setLongitude(latLng[1]);
                }
            }
            final String photo = importedPhoto;
            Background.run(() -> {
                boolean replacingPhoto = photo != null || removePhoto;
                if (photo != null) {
                    item.setPhotoPath(photo);
                } else if (removePhoto) {
                    item.setPhotoPath(null);
                }
                ItemDbHelper db = ItemDbHelper.getInstance(app);
                boolean ok = isNew ? db.insert(item) != -1 : db.update(item);
                if (!ok) {
                    PhotoStorage.delete(photo);
                } else if (replacingPhoto) {
                    PhotoStorage.delete(oldPhoto);
                }
                Background.onMain(() -> {
                    if (!ok) {
                        saveFailed(R.string.save_failed);
                        return;
                    }
                    Toast.makeText(app, isNew ? R.string.report_posted : R.string.report_updated,
                            Toast.LENGTH_SHORT).show();
                    if (!isFinishing()) finish();
                });
            });
        });
    }

    private void saveFailed(int message) {
        if (isFinishing() || isDestroyed()) return;
        saveButton.setEnabled(true);
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    // ---------- Rotation ----------

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(KEY_TYPE, type);
        outState.putString(KEY_CATEGORY, category);
        outState.putLong(KEY_DATE, date);
        if (latitude != null && longitude != null) {
            outState.putDouble(KEY_LAT, latitude);
            outState.putDouble(KEY_LNG, longitude);
        }
        outState.putParcelable(KEY_NEW_PHOTO, newPhoto);
        outState.putBoolean(KEY_PHOTO_REMOVED, photoRemoved);
        outState.putParcelable(KEY_PENDING_CAPTURE, pendingCapture);
    }

    @Override
    protected void onDestroy() {
        if (isFinishing()) {
            // The kept photo (if any) was copied on save; the temporary camera files can go.
            final Context app = getApplicationContext();
            Background.run(() -> PhotoStorage.deleteCaptures(app));
        }
        super.onDestroy();
    }

    private void restoreState(Bundle state) {
        type = state.getString(KEY_TYPE, Item.TYPE_LOST);
        category = state.getString(KEY_CATEGORY);
        date = state.getLong(KEY_DATE, System.currentTimeMillis());
        if (state.containsKey(KEY_LAT)) {
            latitude = state.getDouble(KEY_LAT);
            longitude = state.getDouble(KEY_LNG);
        }
        newPhoto = BundleCompat.getParcelable(state, KEY_NEW_PHOTO, Uri.class);
        photoRemoved = state.getBoolean(KEY_PHOTO_REMOVED);
        pendingCapture = BundleCompat.getParcelable(state, KEY_PENDING_CAPTURE, Uri.class);
    }
}
