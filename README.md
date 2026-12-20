# Field Visits

An offline-first Android app for field agents to record shop visits when signal is unreliable.

## Run

From the repository root:

```bash
./gradlew installDebug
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
- Saves visits locally before attempting sync, so app restarts do not lose them.
- Displays `pending`, `syncing`, `failed`, or `synced` for each visit.
- Offline visits stay pending. WorkManager waits for connectivity and retries failures with exponential backoff. Tap **Retry sync** on a failed visit to request another attempt.
- Uses a local fake endpoint for this take-home: the first sync attempt fails deliberately and the retry succeeds.

The app uses a small MVVM structure. `VisitViewModel` owns screen actions, `VisitRepository` owns local data, and `VisitSyncWorker` owns background synchronization.

## What I would do next

I would move visits to Room so saving one visit updates one row instead of rewriting the entire local list.
