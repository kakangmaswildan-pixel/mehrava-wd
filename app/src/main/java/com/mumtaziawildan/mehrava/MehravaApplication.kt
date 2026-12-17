package com.mumtaziawildan.mehrava

import android.app.Application
import com.google.android.libraries.places.api.Places

class MehravaApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        if (!Places.isInitialized()) {
            Places.initialize(applicationContext, BuildConfig.MAPS_API_KEY)
        }
    }
}
