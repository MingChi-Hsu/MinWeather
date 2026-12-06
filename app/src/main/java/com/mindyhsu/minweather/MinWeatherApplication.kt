package com.mindyhsu.minweather

import android.app.Application
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.mindyhsu.minweather.logging.CrashReportingTree
import com.mindyhsu.minweather.logging.FirebaseCrashReporter
import dagger.hilt.android.HiltAndroidApp
import timber.log.Timber

@HiltAndroidApp
class MinWeatherApplication : Application() {
    override fun onCreate() {
        super.onCreate()

        if (BuildConfig.TIMBER_VISIABLE) {
            Timber.plant(Timber.DebugTree())
        } else {
            Timber.plant(CrashReportingTree(FirebaseCrashReporter(FirebaseCrashlytics.getInstance())))
        }
    }
}
