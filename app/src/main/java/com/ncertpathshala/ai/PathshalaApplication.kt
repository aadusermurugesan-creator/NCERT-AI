package com.ncertpathshala.ai

import android.app.Application
import com.google.firebase.FirebaseApp
import com.ncertpathshala.ai.core.firebase.installAppCheck
import dagger.hilt.android.HiltAndroidApp

/** Application entry point; creates the Hilt dependency graph. */
@HiltAndroidApp
class PathshalaApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // App Check only attaches tokens; enforcement is a Firebase console setting.
        if (FirebaseApp.getApps(this).isNotEmpty()) installAppCheck()
    }
}
