package com.example.myapplication.sync

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Data
import androidx.work.Constraints
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkRequest
import androidx.work.ExistingWorkPolicy
import java.util.concurrent.TimeUnit

/** Requests background sync by stable visit ID. */
interface VisitSyncScheduler {
    /** Queues an initial or recovered visit for delivery. */
    fun schedule(visitId: String)
    /** Requests a fresh attempt after a user taps Retry. */
    fun retry(visitId: String) = schedule(visitId)
}

/**
 * Queues one network-constrained WorkManager job per visit with exponential backoff.
 * Ordinary scheduling keeps existing work. A manual retry replaces it and still requires connectivity.
 */
class SyncScheduler(context: Context) : VisitSyncScheduler {
    private val workManager = WorkManager.getInstance(context)

    override fun schedule(visitId: String) = enqueue(visitId, ExistingWorkPolicy.KEEP)

    override fun retry(visitId: String) = enqueue(visitId, ExistingWorkPolicy.REPLACE)

    private fun enqueue(visitId: String, policy: ExistingWorkPolicy) {
        val request = OneTimeWorkRequestBuilder<VisitSyncWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setInputData(Data.Builder().putString(VisitSyncWorker.VISIT_ID, visitId).build())
            .setBackoffCriteria(
                BackoffPolicy.EXPONENTIAL,
                WorkRequest.MIN_BACKOFF_MILLIS,
                TimeUnit.MILLISECONDS,
            )
            .build()
        workManager.enqueueUniqueWork(
            "sync_$visitId",
            policy,
            request,
        )
    }
}
