# Found It

A lost-and-found Android app (Android Programming course project, 2026).
People report items they lost or found, search and filter the reports, see where they were
lost or found on a map, contact the person who posted a report, and mark items as returned.

Written in **Java with XML layouts**, using Material Components and Google Maps.

## Screenshots

| Sign-in | Home | Lost items with filters | Map |
|---|---|---|---|
| <img src="docs/screenshots/signin.webp" width="180" alt="Sign-in screen"> | <img src="docs/screenshots/home.webp" width="180" alt="Home"> | <img src="docs/screenshots/lost_filtered.webp" width="180" alt="Lost items filtered by category and date"> | <img src="docs/screenshots/map.webp" width="180" alt="Map with pins and the report sheet"> |

| Details with contact | Report form | Profile | Map in dark mode |
|---|---|---|---|
| <img src="docs/screenshots/details_contact.webp" width="180" alt="Report details with the contact section"> | <img src="docs/screenshots/report_form.webp" width="180" alt="New report form"> | <img src="docs/screenshots/profile.webp" width="180" alt="Profile with my reports"> | <img src="docs/screenshots/map_dark.webp" width="180" alt="Map in dark mode"> |

| Take Photo or Gallery | Choosing from the gallery | Search across scripts |
|---|---|---|
| <img src="docs/screenshots/photo_source.webp" width="180" alt="Add a Photo sheet with Take Photo and Choose from Gallery"> | <img src="docs/screenshots/gallery.webp" width="180" alt="Android photo picker with three photos"> | <img src="docs/screenshots/search.webp" width="180" alt="Latin search kluchevi finds a Cyrillic report"> |

## Features

- **Account**: register (name, email, optional phone, password) and sign in; edit name and phone on the profile.
- **Post lost and found items**: title, description, category, date, photo, location and contact phone.
- **Photos**: *Take Photo* with the camera, or *Choose from Gallery* (Android photo picker). Either way the photo
  is copied into the app's private storage and shown in the lists, on the map sheet and on the details screen.
- **Location**: use the current location (Fused Location Provider), **pick the spot on a map**, or type an
  address (turned into coordinates with the Geocoder).
- **Tabs**: Home (overview of the newest posts), Lost Items, Found Items, Map.
- **Toolbar menu** on Lost and Found: Search, Filter, New report, Switch to Lost/Found, Profile.
- **Search** by name, description, category or place, in **Cyrillic or Latin**: `клучеви`, `kluchevi`,
  `klucevi` and `ključevi` all find the same reports. **Filter** by several categories and by date
  (Any time, Today, Last 7 days, Last 30 days, custom range). Active filters show as removable chips with
  "Clear all"; the same search and filters apply to the Lost, Found and Map tabs and are kept when you switch tabs.
- **Map**: a pin for every report, a draggable list sheet (All / Lost / Found, sorted by distance),
  info bubbles, Directions, locate and fit buttons, and the same filters.
- **Details**: photo, place, date, description, and a **Contact** section: Call, Message (SMS) and Email
  with a ready-written message. The wording depends on the report: "Found it? Contact the owner" on a lost
  item, "Is it yours? Contact the finder" on a found item.
- **Ownership**: only the person who posted a report can edit, delete or mark it returned (and undo that).
  Everyone else sees the contact options.
- **Profile**: name, email, phone, counts, and the list of your own reports.
- Light and dark mode and large font sizes. Phones in portrait only (no landscape or tablet layouts).
- **Sample reports**: ten example reports from Skopje, written by fictional users in Macedonian
  (5 in Cyrillic, 5 in Latin script). The app's own interface is in English.

## Sample data

On first launch the app adds ten reports, five lost and five found, at real places in Skopje (Градски парк,
Сити Мол, Плоштад Македонија, FEIT, Karposh 4, the Univerzitetska biblioteka, …). Each one reads like a
different person wrote it: five are in Cyrillic and five in Latin script (the way people often type Macedonian
on a phone, e.g. *Najden crn kozhen parichnik*), and each report stays in one script for its title, description
and place. Dates are relative to the install time ("Today", "Yesterday", "3 days ago", …), so the app never looks stale.
One found item is already marked returned. Names, example.com addresses and 555 numbers are fictional.

Seven reports have a real photo (four of the five found items, three of the five lost ones); the other three
show their category icon, because a photo is always optional. The photos ship inside the APK in
`app/src/main/assets/sample_photos/` (WebP, 341 KB together) and are copied into app storage when the database
is created, so they work offline and after a fresh install. See [Credits](#credits) for authors and licenses.

`docs/demo_gallery/` holds three more photos (an umbrella, a watch, headphones) for trying *Choose from
Gallery* on an emulator: drag them onto the emulator window, or
`adb push docs/demo_gallery/watch.jpg /sdcard/Pictures/`.

## Architecture

```
com.example.foundit
├── model/    Item (one report), ItemFilter (search text + categories + date range, immutable)
├── data/     ItemDbHelper (SQLite, all queries), ItemQuery (builds the filter's WHERE clause),
│             SearchText (Cyrillic/Latin folding), SampleData, Categories,
│             UserSession (demo account in SharedPreferences)
├── adapter/  ItemAdapter, RecentAdapter, MapListAdapter (ListAdapter + DiffUtil), ItemDiff
├── ui/       Activities: Login, Register, Main, Details, Report, PickLocation, Profile
│             Fragments: Home, LostItems, FoundItems (share BaseItemsFragment), Map
│             FilterViewModel, FilterSheet (bottom sheet), FilterChips, EditProfileDialog
│   └── widget/  ConnectorView, AuthBackdrop (sign-in animation)
└── util/     Background, LocationHelper, ContactActions, PhoneNumbers, MarkerFactory,
              PhotoStorage, Formatters, InsetsHelper, ItemStyle
```

- **MainActivity** hosts the four fragments behind the bottom tab bar and owns the toolbar menu.
- **Shared filter state**: `FilterViewModel` is scoped to MainActivity and stored in a `SavedStateHandle`,
  so the Lost, Found and Map tabs share one search/filter state across tab switches, and it survives the app being
  stopped in the background.
  Search typing is debounced (250 ms).
- **One filtering code path**: `ItemDbHelper.find(type, filter)` runs one parameterised query built by
  `ItemQuery` (type, `search_text LIKE ? ESCAPE '\'`, `category IN (…)`, `date BETWEEN ? AND ?`).
  User input only ever goes into the selection arguments.
- **Search in both scripts**: `SearchText.fold` lowercases text, turns Cyrillic into Latin letters
  (ч→c, ш→s, ж→z, ќ→k, ѓ→g, љ→l, њ→n, џ→dz, …), removes accents (č→c) and merges the usual Latin spellings
  (ch, sh, zh, kj, gj, lj, nj, dj → one letter). Every report stores its folded title, description, place and
  category (plus Macedonian category words such as чанта, клучеви, паричник) in the `search_text` column, and the
  query is folded the same way, so one `LIKE` finds a report whichever script it or the query was written in.
- **Intents**: tapping a report starts `DetailsActivity` with an Intent carrying the item id; the screen reads
  the item from SQLite. `ReportActivity` gets an item id to edit, or a type for a new report.
  `PickLocationActivity` returns latitude, longitude and address as a result.
- **Background work** (`Background`): database reads/writes and file work run on one disk thread, so writes and
  the reads after them stay in order; Geocoder lookups run on a separate network pool. Results come back on the
  main thread and are ignored if a newer request replaced them.
- **Map**: `SupportMapFragment` with a custom style (`res/raw/map_style.json`, dark version in `raw-night`),
  cached pin bitmaps (`MarkerFactory`), pins updated incrementally when the filter changes.
- **Contact**: there is no backend, so contact uses the phone's own apps through intents:
  `ACTION_DIAL` (no CALL_PHONE permission needed), `ACTION_SENDTO smsto:` and `ACTION_SENDTO mailto:`.
  If no app can handle one, the number or address is copied to the clipboard and a Snackbar says so.
- **Photos and the camera**: *Take Photo* uses `ActivityResultContracts.TakePicture`, which opens the phone's own
  camera app. The camera app writes into a temporary file in the app cache, shared through a `FileProvider`
  (`res/xml/file_paths.xml`); *Choose from Gallery* uses the system photo picker. Both give a `content://` Uri that
  `PhotoStorage` copies into the app's private `files/photos` folder on a background thread, and the database stores
  that file's path. Temporary camera files are deleted when the form closes. Because the photo is taken by the
  camera app, Found It needs **no CAMERA permission** and no storage permission. Devices without a camera skip the
  choice and open the gallery; if no camera app is installed, the app says so. Glide shows photos at the size of
  each view.
### Database: table `items`

| Column | Type | Notes |
|---|---|---|
| `_id` | INTEGER | primary key |
| `title`, `description`, `category` | TEXT | |
| `date` | INTEGER | when it was lost/found (epoch ms) |
| `location` | TEXT | address or place name |
| `latitude`, `longitude` | REAL | null when unknown |
| `type` | TEXT | `LOST` or `FOUND` |
| `photo` | TEXT | path of the photo in app storage |
| `returned` | INTEGER | 0 / 1 |
| `reporter_name`, `reporter_email` | TEXT | who posted it (the email decides ownership) |
| `reporter_phone` | TEXT | optional contact phone (added in version 3) |
| `created_at` | INTEGER | when it was posted |
| `search_text` | TEXT | folded text used by search (added in version 4) |

Indexes: `(type, date)`, `(category)`, `(reporter_email)`.

**Versions and migration**: version 3 adds `reporter_phone` and the indexes with `ALTER TABLE` /
`CREATE INDEX IF NOT EXISTS`. Version 4 adds `search_text`, fills it for every existing report, and replaces
the old English sample reports with the new Macedonian ones and their photos. Reports people posted themselves
are always kept.

## Installation

1. Install Android Studio (a recent version with AGP 8.13 support) with **Android SDK Platform 35**.
2. **File → Open** and select this folder (the one containing `settings.gradle`).
3. Add a Google Maps API key (see below), let Gradle sync, then run the `app` configuration on an emulator or a
   phone with Android 7.0 (API 24) or newer.
4. Create an account on first launch.

Command line: `gradlew assembleDebug` (Windows: `gradlew.bat`), unit tests: `gradlew testDebugUnitTest`,
lint: `gradlew lintDebug`. The release build uses R8 (`minifyEnabled` and `shrinkResources`).

### Google Maps API key

The map uses the **Maps SDK for Android**. Put the key in `maps.properties` in the project folder
(or in `local.properties`):

```
MAPS_API_KEY=your-key-here
```

`maps.properties` is listed in `.gitignore`, so it is not pushed to GitHub. The key is only read at build time
(`app/build.gradle` puts it into the manifest), so it never appears in the source code. Do not paste the key into
any committed file, issue or screenshot. Without a key the app still runs, but the map area stays blank and shows
a short notice.

To create a key: in [Google Cloud Console](https://console.cloud.google.com/) enable **Maps SDK for Android**,
then **APIs & Services → Credentials → Create credentials → API key**, and restrict it to the Maps SDK for Android.
For extra safety, also restrict it to Android apps with the package name `com.example.foundit` and your
debug certificate's SHA-1 (shown by `gradlew signingReport`).

To test location on the emulator, set a position in **Extended Controls → Location**
(or `adb emu geo fix 21.4314 41.9965` for Skopje).

### Camera on the emulator (laptop webcam)

The emulator can use the laptop's webcam as its camera, so *Take Photo* works during a presentation:

1. List the webcams: `emulator -webcam-list` (in `Android\Sdk\emulator`). A built-in camera is usually `webcam0`.
2. In Android Studio open **Device Manager → (your device) → Edit → Show Advanced Settings → Camera** and set
   **Back** to `Webcam0` (or edit the AVD's `config.ini`: `hw.camera.back=webcam0`).
3. Restart the emulator with a **Cold Boot** (Device Manager → ⋮ → Cold Boot Now).
4. The first time, the emulator's Camera app may open the front camera, which shows a generated test picture.
   Tap the ⋯ button in the camera app, then the switch-camera button, to use the back camera (the webcam).
   The camera app remembers this choice.

If Windows blocks the webcam, allow it under **Settings → Privacy & security → Camera** (camera access for
desktop apps). On a physical phone nothing needs to be set up: its own camera app is used.

> Build output goes to `build.nosync` folders. iCloud Drive skips folders with that name, so it can't create
> duplicate files like `activity_details 2.xml` that break the build when the project is in an iCloud folder.

## How to use

1. **Create an account**: tap *Create Account*, enter your name, email, an optional phone and a password.
2. **Browse**: Home shows a map preview and the newest posts; the Lost and Found tabs list the reports.
3. **Search and filter**: on Lost or Found tap the search icon and type a name, category or place (Cyrillic or
   Latin); tap the filter
   icon to choose categories and a date range. Remove a filter with its chip's ✕ or tap *Clear all*. The Map tab
   uses the same filters (filter button on the map).
4. **Post an item**: tap *I lost something* / *I found something* (or + in the toolbar). Tap the photo area and
   choose *Take Photo* (take a picture, then confirm it in the camera app) or *Choose from Gallery*.
   Add a name, category and date. The ✕ on the photo removes it.
5. **Pick the location**: *Use Current Location*, *Pick on Map* (move the map under the pin, then
   *Use This Location*), or type an address.
6. **Contact the reporter**: open a report and use *Call*, *Message* or *Email* in the Contact section.
7. **Mark returned**: on your own report tap *Mark Returned* (tap again to undo). You can also edit or delete it.
8. **Profile**: from the Home avatar or the toolbar menu: edit your name and phone, see your reports, sign out.

## How the course requirements are covered

| Requirement | In the app | In the code |
|---|---|---|
| Post lost items | Report form, Lost tab | `ReportActivity`, `LostItemsFragment` |
| Post found items | Report form, Found tab | `ReportActivity`, `FoundItemsFragment` |
| Photo of the item (camera or gallery) | *Add Photo* on the report form | `ReportActivity`, `PhotoStorage`, `res/xml/file_paths.xml` |
| Search by category, location and date | Toolbar search + filter sheet | `MainActivity`, `FilterSheet`, `FilterViewModel`, `ItemQuery` |
| Show where items were lost or found | Map tab, details, map picker | `MapFragment`, `PickLocationActivity`, `LocationHelper` |
| Contact between owner and finder | Contact section on details | `DetailsActivity`, `ContactActions` |
| Mark as returned | *Mark Returned* on your own report | `DetailsActivity`, `ItemDbHelper.setReturned` |
| ≥ 2 activities incl. Main and Details | 7 activities | `ui/*Activity` |
| ≥ 4 fragments | Home, Lost, Found, Map | `ui/*Fragment` |
| Intents passing the item | Item id to Details/Edit | `DetailsActivity.start`, `ReportActivity.startEdit` |
| SQLite storage | `items` table | `ItemDbHelper` |
| Current location + marking the place | Current location, map picker, typed address | `LocationHelper`, `PickLocationActivity` |
| RecyclerView with adapters | All lists | `adapter/*` |
| Toolbar menu: switch, search, filter, profile | Lost/Found toolbar | `res/menu/main_menu.xml`, `MainActivity` |

## Limitations

- The demo account is stored on the device in SharedPreferences, **including the password in plain text**.
  This is a coursework prototype and is not secure; a real app would use an authentication backend.
- There is one account per device and no server, so reports are only on this device, and contact goes through
  phone, SMS and email intents (no in-app chat).
- The sample reports and their contact details (example.com addresses, 555 numbers) are fictional.

## Credits

Sign-in background: aerial photo by Andrea Leopardi on [Unsplash](https://unsplash.com/photos/N17c03GJGKc) (Unsplash License).

Photos of the sample reports (`app/src/main/assets/sample_photos/`, also listed in `CREDITS.txt` there) and of
the demo gallery (`docs/demo_gallery/`). All were found through [Openverse](https://openverse.org/) and were
only resized and converted to WebP (sample photos) or resized (gallery photos); nothing else was changed.

| File | Photo | Author | License |
|---|---|---|---|
| `backpack.webp` | [Backpack Bag](https://stocksnap.io/photo/backpack-bag-7VXPY1OCJK) | Kristin Hardwick | CC0 1.0 |
| `wallet.webp` | [Black leather wallet](https://wordpress.org/photos/photo/2036a1d3e5/) | Rashed Hossain | CC0 1.0 |
| `keys.webp` | [my keys!](https://www.flickr.com/photos/16176711@N02/54239586667) | conall.. | [CC BY 2.0](https://creativecommons.org/licenses/by/2.0/) |
| `phone.webp` | [Iphone Smartphone](https://stocksnap.io/photo/iphone-smartphone-AQZQ7RGC7R) | Negative Space | CC0 1.0 |
| `earbuds.webp` | [Fairphone True Wireless Earbuds with Charging Case](https://www.flickr.com/photos/60295192@N08/51548822927) | Fairphone | [CC BY-SA 2.0](https://creativecommons.org/licenses/by-sa/2.0/) (this copy too) |
| `handbag.webp` | [Dark leather handbag in a sunlit cafe](https://wordpress.org/photos/photo/85468db960/) | Alina Kakshapati | CC0 1.0 |
| `sunglasses.webp` | [Sunglasses on the ground close up](https://www.flickr.com/photos/26344495@N05/51363949295) | Ivan Radic | [CC BY 2.0](https://creativecommons.org/licenses/by/2.0/) |
| `umbrella.jpg` | [People Umbrella](https://stocksnap.io/photo/people-umbrella-AJTZGAGXM6) | Luca Bravo | CC0 1.0 |
| `watch.jpg` | [Alba vintage wristwatch, 40 years ago](https://www.flickr.com/photos/186773210@N06/52307395606) | eric2b01.ec | [CC BY 2.0](https://creativecommons.org/licenses/by/2.0/) |
| `headphones.jpg` | [Black Smartphone and Black Headphones](https://www.flickr.com/photos/156466858@N02/45087068704) | bradjavernick | [CC BY 2.0](https://creativecommons.org/licenses/by/2.0/) |
