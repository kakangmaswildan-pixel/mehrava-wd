package com.mumtaziawildan.mehrava

import android.app.Application
import android.content.Intent
import com.google.android.gms.maps.MapsInitializer
import com.google.android.gms.security.ProviderInstaller
import com.google.android.libraries.places.api.Places
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import com.mumtaziawildan.mehrava.utils.LocalNotificationHelper
import com.mumtaziawildan.mehrava.utils.ThemePreferenceManager

class MehravaApp : Application() {
    override fun onCreate() {
        super.onCreate()
        ThemePreferenceManager.applySavedTheme(this)
        LocalNotificationHelper.ensureChannel(this)

        try {
            val settings = FirebaseFirestoreSettings.Builder()
                .setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
                .build()
            FirebaseFirestore.getInstance().firestoreSettings = settings
        } catch (_: Exception) {
            // Firestore settings can only be set before first usage
        }

        // Safely initialize ProviderInstaller, Google Maps LATEST renderer & Places SDK
        try {
            ProviderInstaller.installIfNeededAsync(
                applicationContext,
                object : ProviderInstaller.ProviderInstallListener {
                    override fun onProviderInstalled() {}
                    override fun onProviderInstallFailed(errorCode: Int, recoveryIntent: Intent?) {}
                }
            )
        } catch (_: Exception) {
            // Non-fatal if ProviderInstaller is unavailable on emulator
        }

        try {
            val apiKey = BuildConfig.MAPS_API_KEY.trim()
            if (apiKey.isNotBlank() && !apiKey.startsWith("YOUR_")) {
                if (!Places.isInitialized()) {
                    Places.initialize(applicationContext, apiKey)
                }
            }
            MapsInitializer.initialize(applicationContext, MapsInitializer.Renderer.LATEST) {
                // Maps renderer initialized successfully
            }
        } catch (_: Exception) {
            // Non-fatal if maps API key is missing or emulator lacks Google Play services broker
        }
    }
}
