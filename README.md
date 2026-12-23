# Lost Paw Finder

**Every Paw Deserves to Come Home.**

A community lost-and-found alert network for pets. Owners post a missing alert with photos and last-seen location, nearby users are notified instantly, and a photo-matching feature compares found-animal reports with missing ones. Does not issue ID tags or QR codes.

Complete native Android app (Kotlin, Jetpack Compose, Material 3, MVVM/Hilt, Room offline-first database, on-device photo matching) for reporting missing and found pets, nearby map/list alerts, sightings, owner messaging, saved pets and reunions — with credential-gated Firebase (Auth/Firestore/Storage/FCM) and Google Maps integration.

- Build: `gradlew.bat assembleDebug` → `app\build\outputs\apk\debug\app-debug.apk`
- Setup (Firebase, Maps keys, install, release signing): see **SETUP.md**
- Architecture notes: **ARCHITECTURE.md** · Security rules: **firebase/**
