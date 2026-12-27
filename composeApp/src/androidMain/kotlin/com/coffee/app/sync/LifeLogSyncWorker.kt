package com.coffee.app.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.coffee.app.core.createDatabase
import com.coffee.app.core.DatabaseDriverFactory
import com.coffee.app.features.diary.DiaryRepository
import com.coffee.app.features.diary.AndroidLifeLogSyncController
import com.coffee.app.features.habits.HabitRepository
import java.util.concurrent.TimeUnit

class LifeLogSyncWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val database = createDatabase(DatabaseDriverFactory(applicationContext))
        val repository = DiaryRepository(database)
        val habitRepository = HabitRepository(database)
        val sync = AndroidLifeLogSyncController(applicationContext, repository, habitRepository)
        if (sync.readConfig() == null) return Result.success()
        return sync.syncNow().fold(
            onSuccess = { Result.success() },
            onFailure = { Result.retry() },
        )
    }

    companion object {
        private const val WORK_NAME = "life_log_sync"

        fun schedulePeriodic(context: Context) {
            val request = PeriodicWorkRequestBuilder<LifeLogSyncWorker>(30, TimeUnit.MINUTES)
                .build()
            WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
        }
    }
}
