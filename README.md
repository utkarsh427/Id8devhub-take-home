# Field Visits

An offline-first Android app for field agents to record shop visits when signal is unreliable.

## Run

With Android SDK 37 installed, `adb` on your PATH, and one Android 7.0 or newer device or emulator connected, run this from the repository root.

```bash
./gradlew installDebug && adb shell am start -n com.example.myapplication/.MainActivity
```

Or build the APK without installing it:

```bash
./gradlew assembleDebug
```

Run the tests with:

```bash
./gradlew testDebugUnitTest
```

## What it does

- Logs a shop name, outcome, and optional note.
- Shows visits logged today.
- Saves visits to Room before attempting sync, so app restarts do not lose them. Existing visits are imported from the previous preferences store on first access.
- Displays `pending`, `syncing`, `failed`, or `synced` for each visit.
- Offline visits stay pending. WorkManager waits for connectivity and retries failures with exponential backoff. Tap **Retry sync** on a failed visit to request another attempt.
- Uses a local fake endpoint for this take-home: the first sync attempt fails deliberately and the retry succeeds.

The app uses a small MVVM structure. `VisitViewModel` owns screen actions, `VisitRepository` owns local data, and `VisitSyncWorker` owns background synchronization.

## Device verification

On a Redmi Note 8 Pro running Android 11, both instrumentation tests passed. With no active network, a visit saved as pending. After a force-stop and cold launch, the list still showed its outcome, note, and pending status. Restoring connectivity triggered the fake endpoint's first failure. WorkManager retried automatically, and the same visit changed to synced without a duplicate row.

To run the device tests on a connected phone or emulator, use `./gradlew connectedDebugAndroidTest`.

## What I would do next

I would replace the local sync stub with an API that deduplicates retries by visit ID.
