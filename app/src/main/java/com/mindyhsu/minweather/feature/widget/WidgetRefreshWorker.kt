package com.mindyhsu.minweather.feature.widget

import android.content.Context
import androidx.glance.appwidget.updateAll
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.mindyhsu.minweather.domain.model.RefreshTrigger
import dagger.hilt.android.EntryPointAccessors
import java.time.Duration
import com.mindyhsu.minweather.domain.model.Result as RefreshResult

class WidgetRefreshWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val refreshWidgetWeather = EntryPointAccessors
            .fromApplication(applicationContext, WeatherWidgetEntryPoint::class.java)
            .refreshWidgetWeather()

        val result = refreshWidgetWeather(RefreshTrigger.Background)
        WeatherWidget().updateAll(applicationContext)
        return if (result is RefreshResult.Success) Result.success() else Result.failure()
    }

    companion object {
        private const val WORK_NAME = "widget-refresh"
        private val CHECK_INTERVAL = Duration.ofHours(3)

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<WidgetRefreshWorker>(CHECK_INTERVAL)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }
    }
}
