package com.manicpanic82.survivor

import android.app.Application

/**
 * Application entry point.
 *
 * Stage 1: intentionally empty. Manual DI (AppContainer) will be wired here
 * in the next stage when persistence (Room/DataStore) is introduced.
 * No initialization here may depend on network or on any permission.
 */
class SurvivorApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // Manual-DI placeholder: construct the AppContainer here in Stage 2.
        // Keep cold start free of any network, database migration, or model load.
    }
}
