# Lost Paw Finder — Setup, Firebase, Maps & Build

Native Android app (Kotlin + Jetpack Compose + Material 3, MVVM with Hilt).
Package/applicationId: `com.lostpawfinder.app` · minSdk 26 · target/compileSdk 35.

The app is **offline-first**: Room is the working local database, so every
screen functions with zero credentials. Sample/demo pets are clearly badged
**“Sample”** in the UI. Firebase and Google Maps activate automatically when
real credentials are supplied — nothing remote is faked.

## 1. Build the APK

Prerequisites: **JDK 17** and **Android SDK Platform 35 / Build-Tools 35**
(`local.properties` must contain `sdk.dir=...`).

```bat
gradlew.bat assembleDebug
:: APK: app\build\outputs\apk\debug\app-debug.apk
gradlew.bat testDebugUnitTest assembleDebug
```

> **Gradle download stalls?** If `gradlew` times out downloading Gradle 8.9,
> download `https://services.gradle.org/distributions/gradle-8.9-bin.zip`
> with resume (`curl.exe -L -C - -o gradle-8.9-bin.zip <url>`), verify
> SHA-256 `D725D707BFABD4DFDC958C624003B3C80ACCC03F7037B5122C4B1D0EF15CECAB`,
> and place it at
> `%USERPROFILE%\.gradle\wrapper\dists\gradle-8.9-bin\<hash>\gradle-8.9-bin.zip`
> (delete any `.part`/`.lck` first), then re-run the build.

## 2. Firebase (Auth, Firestore, Storage, FCM)

1. Create a project at <https://console.firebase.google.com>.
2. **Add Android app** with package name `com.lostpawfinder.app`.
   Add the debug SHA-1 (and release SHA-1 later):
   `keytool -list -v -keystore %USERPROFILE%\.android\debug.keystore -alias androiddebugkey`
   (password `android`), or read it from any built APK with `apksigner`.
3. Download **`google-services.json`** into `app/` — the Google Services
   plugin then applies automatically and Firebase initializes on launch.
   *Alternative:* set `FIREBASE_API_KEY`, `FIREBASE_PROJECT_ID`,
   `FIREBASE_APP_ID`, `FIREBASE_STORAGE_BUCKET` in `local.properties`
   (never commit that file).
4. In **Authentication**, enable *Email/Password* and *Google*.
   Google Sign-In additionally needs an **OAuth 2.0 Web Client ID** created in
   Google Cloud Console for this Firebase project — until then the in-app
   Google button explains this and email sign-in remains fully functional.
5. Create **Firestore Database** and **Storage**; deploy the provided rules:
   ```bat
   npm i -g firebase-tools && firebase login && firebase init
   firebase deploy --only firestore:rules,storage
   ```
   (`firebase/firestore.rules`, `firebase/storage.rules` in this repo.)
6. Collections used by the app: `users`, `missing_pets`, `found_pets`,
   `messages`, `notifications`, `saved_alerts`, `match_results`.
   Reports sync to `missing_pets`/`found_pets` with photos in Storage
   (`pet_reports/<id>.jpg`); matches/messages/saves sync best-effort.
7. **Cloud Messaging**: upload the Firebase server keypair in Console →
   Project settings → Cloud Messaging to send pushes to
   `LostPawMessagingService` token holders.

Without step 3 the app shows “Firebase not configured yet” in
Profile → Settings and keeps working locally — by design.

## 3. Google Maps

1. In Google Cloud Console enable **Maps SDK for Android** and create an
   API key restricted to Android apps (`com.lostpawfinder.app` + your
   SHA-1s from §2.2).
2. Add to `local.properties` (uncommitted):
   ```
   MAPS_API_KEY=AIza...
   ```
3. Rebuild. The map screen and report-form map pin activate automatically.
   Without a key, area presets + manual coordinates + distance-sorted
   lists provide the same flows (the UI says so).

## 4. Install & run

```bat
:: USB debugging on, then:
adb install app\build\outputs\apk\debug\app-debug.apk
adb shell am start -n com.lostpawfinder.app/.MainActivity
```
Or copy the APK to any Android 8.0+ phone and tap it (allow “install
unknown apps” for your file manager/browser).

Demo/preview account (seeded, labelled in-app): `member@lostpawfinder.local`
/ `LostPaw2026!` — or tap **Continue as guest**, or register your own account.

## 5. Release signing (not included)

No keystore is committed. To publish: create a release keystore, add a
`signingConfigs.release` block reading credentials from an uncommitted
`keystore.properties`/environment, register its SHA-1 in Firebase, then
`gradlew.bat assembleRelease`. Never commit `.jks` files or passwords
(see `.gitignore`).
