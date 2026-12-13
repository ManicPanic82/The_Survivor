package com.manicpanic82.survivor

import android.app.Application
import com.manicpanic82.survivor.di.AppContainer

/**
 * Application entry point. Builds the manual-DI [AppContainer] once.
 * Cold start stays free of network/permissions/model loads; Room open is lazy on first DAO use.
 */
class SurvivorApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
