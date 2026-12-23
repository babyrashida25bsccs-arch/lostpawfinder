package com.lostpawfinder.app

import android.app.Application
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.lostpawfinder.app.notifications.NotificationHelper
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class LostPawFinderApp : Application() {
    override fun onCreate() {
        super.onCreate()
        NotificationHelper(this).ensureChannel()
        // Firebase is initialised only when a real configuration is supplied either via
        // google-services.json (Google Services plugin) or via local.properties BuildConfig fields.
        if (FirebaseApp.getApps(this).isEmpty() && BuildConfig.FIREBASE_PROJECT_ID.isNotBlank() &&
            BuildConfig.FIREBASE_API_KEY.isNotBlank() && BuildConfig.FIREBASE_APP_ID.isNotBlank()
        ) {
            val options = FirebaseOptions.Builder()
                .setApiKey(BuildConfig.FIREBASE_API_KEY)
                .setProjectId(BuildConfig.FIREBASE_PROJECT_ID)
                .setApplicationId(BuildConfig.FIREBASE_APP_ID)
                .apply {
                    if (BuildConfig.FIREBASE_STORAGE_BUCKET.isNotBlank()) {
                        setStorageBucket(BuildConfig.FIREBASE_STORAGE_BUCKET)
                    }
                }
                .build()
            FirebaseApp.initializeApp(this, options)
        }
        isFirebaseConfigured = FirebaseApp.getApps(this).isNotEmpty()
    }

    companion object {
        @Volatile
        var isFirebaseConfigured: Boolean = false
            private set
    }
}
