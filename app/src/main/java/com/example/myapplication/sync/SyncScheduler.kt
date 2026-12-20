package com.example.myapplication.sync

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Data
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkRequest
import androidx.work.ExistingWorkPolicy
import java.util.concurrent.TimeUnit

class SyncScheduler(context: Context) {
    private val workManager = WorkManager.getInstance(context)

    fun schedule(visitId: String) {
        val request = OneTimeWorkRequestBuilder<VisitSyncWorker>()
            .setInputData(Data.Builder().putString(VisitSyncWorker.VISIT_ID, visitId).build())
            .setBackoffCriteria(
                BackoffPolicy.EXPONENTIAL,
                WorkRequest.MIN_BACKOFF_MILLIS,
                TimeUnit.MILLISECONDS,
            )
            .build()
        workManager.enqueueUniqueWork(
            "sync_$visitId",
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }
}
