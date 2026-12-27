package com.coffee.app.widget.module

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

class ModuleWidgetRefreshWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val moduleId = inputData.getString(KEY_MODULE_ID) ?: return Result.failure()
        ModuleWidgetRegistry.refresh(applicationContext, moduleId)
        CoffeeModuleWidgetUpdater.updateForModule(applicationContext, moduleId)
        return Result.success()
    }

    companion object {
        private const val KEY_MODULE_ID = "module_id"

        fun enqueueOneTime(context: Context, moduleId: String) {
            val request = OneTimeWorkRequestBuilder<ModuleWidgetRefreshWorker>()
                .setInputData(Data.Builder().putString(KEY_MODULE_ID, moduleId).build())
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                "module_widget_refresh_$moduleId",
                ExistingWorkPolicy.REPLACE,
                request,
            )
        }

        fun schedulePeriodic(context: Context, moduleId: String) {
            val request = PeriodicWorkRequestBuilder<ModuleWidgetRefreshWorker>(4, TimeUnit.HOURS)
                .setInputData(Data.Builder().putString(KEY_MODULE_ID, moduleId).build())
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                "module_widget_refresh_periodic_$moduleId",
                ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
        }
    }
}
