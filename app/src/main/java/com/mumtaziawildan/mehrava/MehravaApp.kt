package com.mumtaziawildan.mehrava

import android.app.Application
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
    }
}
