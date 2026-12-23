# LostPawFinder — Architecture & Decisions

## Platform decision
The local `Common-Template` inspected at the start of the project is a **Flutter-oriented template** (`PROMPT.md` specifies Flutter; `Source-Code/` contains no Flutter project, only a README). The target repository `sample-01` contained only `README.md` with a single initial commit. Therefore:

- No existing native Android or Flutter application code needed to be preserved.
- The repository's commit/progression conventions (`setup/AGENTS.md`, `commit-progression-changelog-builder`) are respected as workflow guidance; commits are meaningful, incremental, and preserve `sample-01`'s history.
- **LostPawFinder is implemented as a native Android application** (Kotlin + Jetpack Compose + Material 3), per the master development prompt. It is not a WebView wrapper, PWA, or responsive website.

## Stack
| Layer | Choice |
|---|---|
| Language / UI | Kotlin 2.0, Jetpack Compose, Material 3, dark + light themes |
| Architecture | MVVM: Compose screens → `ViewModel` (StateFlow) → Repositories → Firebase/Room |
| DI | Hilt (Dagger) + `hilt-navigation-compose` |
| Navigation | Navigation Compose (typed routes, bottom bar: Home / Explore / Report / Alerts / Profile) |
| Async | Kotlin Coroutines + Flow |
| Backend | Firebase Authentication, Cloud Firestore, Firebase Storage, Firebase Cloud Messaging |
| Server logic | Firebase Cloud Functions (nearby alert fan-out, photo-matching pipeline, notification delivery) |
| Local persistence | Room (offline-friendly report/notification/message cache) + DataStore (preferences) |
| Networking | Retrofit + OkHttp (Cloud Functions HTTPS endpoints), Firebase SDKs |
| Images | Android Photo Picker + optional camera capture; Coil for display |
| Maps & location | Google Maps Compose, Play Services Location (foreground only), manual coordinate picker fallback |
| Min / Target SDK | minSdk 26, targetSdk 35, compileSdk 35 |

## Data model (Firestore collections)
- `users/{uid}` — name, email, phone, profileImageUrl, location (lat/lng, geohash, label), alertRadiusKm, notification preferences, fcmTokens subcollection, createdAt
- `petReports/{reportId}` — userId, reportType (`MISSING`/`FOUND`), petName, animalType, breed, age, colour, markings, identifyingFeatures, description, latitude, longitude, geohash, lastSeenDate/Time or foundDate/Time, status (`ACTIVE`/`REUNITED`/`CLOSED`), contactEmail, contactPhone, createdAt, updatedAt
- `petReports/{reportId}/images/{imageId}` — storagePath, downloadUrl, uploadedAt, width, height (image URLs also mirrored in report for query efficiency)
- `notifications/{notificationId}` — userId, reportId, type, title, message, isRead, createdAt, dedupeKey (deterministic ID avoids duplicate alerts)
- `photoMatches/{matchId}` — missingReportId, foundReportId, similarityScore (0..1), factors (category, colour, pattern, perceptual hash), matchStatus (`SUGGESTED`/`REJECTED`/`CONFIRMED_BY_USERS`), createdAt
- `conversations/{conversationId}` — participantIds, reportId, matchId, lastMessage, updatedAt
- `conversations/{conversationId}/messages/{messageId}` — senderId, receiverId, text, createdAt
- `sightings/{sightingId}` — reportId, reporterId, latitude, longitude, note, photoUrl, createdAt
- `abuseReports/{id}` — reporterId, targetReportId, reason, createdAt

All private contact data is protected by Firestore security rules (readable only by report owner or authenticated match/message participants). Exact residential addresses are never required; users select approximate last-seen/found points on a map.

## Photo matching (no fake scores)
A deterministic, explainable matching pipeline compares actual image content:
1. Downsample both images, compute HSV/Lab colour histograms (coat colour).
2. Compute texture/pattern descriptor (gradient orientation + local contrast) for fur patterns.
3. Compute perceptual hash (dHash) for structural similarity.
4. Combine with metadata factors (animal category, colour, markings) using fixed weights and a minimum threshold.
5. Persist factor breakdown + score in `photoMatches`; present as "possible match", never as certainty; never auto-reunite; users can reject.

Implemented on-device (`PhotoMatchingEngine`) and mirrored in Cloud Functions (`functions/photoMatching.js`) so matches are generated server-side when a found report is submitted, independent of whether the app is open.

## Nearby alerts
Cloud Function triggers on report creation: computes Haversine distance between the report point and registered users' saved locations, honours each user's `alertRadiusKm` and notification preferences, writes deterministic notification documents (dedupe), and sends FCM messages. No background location permission is requested.

## Security
Firebase Auth (email/password), Firestore & Storage security rules, input validation, HTTPS-only (`usesCleartextTraffic=false`), encrypted local preferences, no hardcoded secrets. Firebase config is supplied at build time via `google-services.json` or `local.properties` (never committed).

## Build & output
- Debug APK: `app/build/outputs/apk/debug/app-debug.apk`
- Release APK: `app/build/outputs/apk/release/app-release.apk` (signed when keystore configuration is provided; otherwise unsigned release build is not claimed as installable-signed)
