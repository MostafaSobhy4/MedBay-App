# Member 4 – Local Setup (Maps, Location, Nearby Pharmacies)

This guide covers everything needed to build and run the MedBay app **locally** on an Android emulator or a physical Android device. The app does not need a backend server, cloud database, Firebase project, or deployment pipeline. Google Maps and Places are called directly from the Android app with a locally stored API key.

> Never commit API keys, keystores, or other secrets. This document intentionally contains no real keys.

---

## 1. Local development setup

### Prerequisites

- Android Studio (current stable release) with the Android SDK installed.
- A JDK compatible with the project's Gradle wrapper (Java 11+; the project targets Java 11).
- An Android emulator (with **Google APIs** or **Google Play** system image) or a physical Android device running Android 7.0 (API 24) or newer.
- Internet access on the emulator/device, since map tiles and Places search requests come from Google.
- A Google account for obtaining a Google Maps Platform API key (see section 2).

### Project layout

- Android project root: `MedBay/`
- App module: `MedBay/app/`
- Local-only configuration file: `MedBay/local.properties` (ignored by Git)
- Documentation: `docs/`

No backend service needs to be started, and the app's existing medication features work offline. Only map tiles and nearby-pharmacy searches require internet access.

---

## 2. Configure the Google Maps API key

The app reads the key from `MAPS_API_KEY` in `MedBay/local.properties` and injects it into `AndroidManifest.xml` at build time as the `${MAPS_API_KEY}` manifest placeholder.

### Steps

1. Obtain a Google Maps Platform API key from the Google Cloud Console (see section 3 for the required APIs and restrictions).
2. Create or edit `MedBay/local.properties` (this file is already ignored by Git). Add or replace this line:

   ```properties
   MAPS_API_KEY=your_google_maps_api_key_here
   ```

   If Android Studio also needs the SDK location, keep its generated `sdk.dir=...` line in the same file.

   The repository currently ships with a **placeholder value** in the local `local.properties`. Replace it with a real, restricted key before testing map or Places features. A placeholder or invalid key will result in blank map tiles and failed nearby searches.

3. Do **not** put the key anywhere else:
   - Not in `AndroidManifest.xml` (it only references `${MAPS_API_KEY}`).
   - Not in Java/Kotlin source files.
   - Not in `build.gradle.kts`, resource XML, `gradle.properties`, README, or docs.
   - Not in any committed file.

4. Rebuild/sync the project so the key is injected:

   ```bash
   cd MedBay
   ./gradlew assembleDebug
   ```

### How the key reaches the app

- `MedBay/app/build.gradle.kts` loads `MedBay/local.properties`, reads `MAPS_API_KEY`, and sets `manifestPlaceholders["MAPS_API_KEY"]`.
- `MedBay/app/src/main/AndroidManifest.xml` maps that placeholder to the standard Google Maps Platform metadata entry:

  ```xml
  <meta-data
      android:name="com.google.android.geo.API_KEY"
      android:value="${MAPS_API_KEY}" />
  ```

- The same metadata key is used by both the **Maps SDK for Android** and the **Places SDK for Android**, so only one local key is required.
- `local.properties` is listed in `MedBay/.gitignore`. Signing and secret files (`keystore.properties`, `secrets.properties`, `*.jks`, `*.keystore`, `.env*`) are also ignored. Verify with:

  ```bash
  git check-ignore -v MedBay/local.properties
  ```

- Avoid printing the key in screenshots, logs, shared archives, or submission ZIPs.

---

## 3. Required Google APIs (and minimum billing requirements)

The project uses these Google Maps Platform components:

| Component | Purpose | Cloud API to enable |
| --- | --- | --- |
| Maps SDK for Android (`play-services-maps:20.1.0`) | Display the map | **Maps SDK for Android** |
| Places SDK for Android (`places:6.1.0`) | Search nearby pharmacies | **Places API (New)** |
| Location Services (`play-services-location:21.4.0`) | Get device location | No separate Maps Platform API; uses Android location permissions |

Important notes:

- **Places SDK 6.1.0 depends on Places API (New).** Enable `Places API (New)` (service name `places.googleapis.com`), not the legacy Places API. When the Places client is initialized in code, use `Places.initializeWithNewPlacesApiEnabled(...)` (the legacy `Places.initialize()` method was removed in SDK 6.0.2).
- **Minimum billing requirement:** Google Maps Platform requires a billing account to be attached to the Google Cloud project, even though both APIs include a recurring free usage tier. Without billing enabled, map tiles and Places requests are rejected. Review current pricing and free-tier limits on Google's site before enabling anything.
- **API key restrictions (recommended and expected for local development):**
  - **Application restriction:** Android apps, restricted to package name `com.example.medbay` plus the SHA-1 certificate fingerprint(s) of the debug and/or release keystore used on your machine. Get the debug fingerprint with `cd MedBay && ./gradlew signingReport`.
  - **API restriction:** allow only **Maps SDK for Android** and **Places API (New)** for this key.
- The app declares `INTERNET`, `ACCESS_NETWORK_STATE`, `ACCESS_FINE_LOCATION`, and `ACCESS_COARSE_LOCATION` permissions, plus optional location hardware features.

### Approval note

No Google Cloud project, API enablement, billing account, API key, or cloud resource has been created or modified as part of these local changes. Enabling APIs or billing in your own Google Cloud project is a manual step; do not change Cloud Console settings, billing, or API restrictions without the project owner's approval.

---

## 4. How to run the application locally

1. Open the **`MedBay/`** folder (not the repository root) in Android Studio.
2. Ensure `MedBay/local.properties` contains a valid `MAPS_API_KEY` (section 2).
3. Let Gradle sync finish.
4. Start an emulator with Google APIs/Play services, or connect a physical device with USB debugging enabled.
5. Select the `app` run configuration and click **Run**.

Alternatively, from the terminal:

```bash
cd MedBay
ANDROID_HOME=/path/to/Android/Sdk ./gradlew installDebug
adb shell am start -n com.example.medbay/.activities.DashboardActivity
```

No server, database container, or additional process needs to run. If the build fails due to a missing SDK path, set `sdk.dir` in `MedBay/local.properties` or export `ANDROID_HOME`.

---

## 5. How to test location and nearby pharmacies

### On an emulator

1. Launch the app and open the map / nearby-pharmacy screen.
2. Accept the location permission prompt (`ACCESS_FINE_LOCATION` or approximate location).
3. Confirm the blue location dot appears and the map centers on a real position:
   - Emulator: click **... (Extended Controls) → Location**, enter coordinates (for example, a known Cairo location), and click **Send**.
   - Confirm Google Play services is available on the emulator image; otherwise map and Places calls will fail.
4. Wait for the map to load tiles. Blank grey tiles usually mean a missing/invalid key, missing **Maps SDK for Android**, missing billing, or a key restriction mismatch (package/SHA-1).
   - If the nearby list shows results but the map tiles stay blank/grey, the key is authorized for **Places API (New)** but not for **Maps SDK for Android**. Enable **Maps SDK for Android** for the Cloud project and make sure the key's API restrictions include both APIs. The required Android app fingerprint (package name plus SHA-1) is printed in Logcat when Maps SDK authorization fails.
5. Trigger the nearby pharmacy search (for example, search for `pharmacy` or use the nearby button, depending on the screen's UI).
6. Verify that nearby results appear and that selecting a result shows its name and address. If results are empty:
   - Confirm **Places API (New)** is enabled and included in the key's API restrictions.
   - Confirm the Places client is initialized with `Places.initializeWithNewPlacesApiEnabled(...)`.
   - Check Logcat for `Places`/`Google Maps Android API` authorization errors.
7. To re-test first-run permission handling, clear app data or reinstall:

   ```bash
   adb shell pm clear com.example.medbay
   ```

### On a physical device

1. Enable **Location** in device settings and grant the app location permission.
2. Prefer testing outdoors or with high-accuracy location enabled, or mock the location via Developer options → **Select mock location app**.
3. Repeat the map loading and nearby search checks; confirm results change when you move to a different location or send a different mock location.

### Useful checks

```bash
adb logcat | grep -iE "Google Maps|Places|Authorization|API key"
```

- `Authorization failure` / `API key not authorized`: check key restrictions (package + SHA-1, enabled APIs).
- `Places API (New) is not enabled`: enable the correct API in the Cloud project.
- No permission prompt: verify location permissions in `AndroidManifest.xml` and that the runtime request is implemented for Android 6.0+.

---

## 6. Remaining manual configuration

These items are intentionally left manual and are not performed automatically:

1. **Create/choose a Google Cloud project** and attach a billing account (required by Google Maps Platform).
2. **Enable the two APIs:** Maps SDK for Android and Places API (New).
3. **Create a restricted API key** restricted to package `com.example.medbay` plus your debug/release SHA-1 fingerprints, and to the two APIs above.
4. **Paste the real key into `MedBay/local.properties`** as `MAPS_API_KEY=...`, replacing the placeholder.
5. **Run a Gradle sync / rebuild** so the manifest placeholder is populated in the merged manifest.
6. **Test on an emulator/device** with Google Play services and location enabled (section 5).
7. If a release build is used, configure release signing locally and add its SHA-1 to the key's Android app restrictions; keep signing files and `keystore.properties` out of Git.
8. If you want a separate key per build type later, extend the Gradle configuration to select a different local property for debug/release. For this assignment, a single local key is sufficient.

If any step requires enabling billing or changing Google Cloud settings, confirm with the project owner first.
