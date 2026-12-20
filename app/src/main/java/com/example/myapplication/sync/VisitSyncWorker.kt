package com.example.myapplication.sync

import android.content.Context
import androidx.work.CoroutineWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.work.WorkerParameters
import com.example.myapplication.visit.PersistentVisitRepository

/** Runs one delivery attempt for the visit identified by the work request. */
class VisitSyncWorker(
    context: Context,
    workerParameters: WorkerParameters,
) : CoroutineWorker(context, workerParameters) {
    /** Requests WorkManager backoff for a retryable outcome. A missing input ID is a permanent request error. */
    override suspend fun doWork(): Result {
        val visitId = inputData.getString(VISIT_ID) ?: return Result.failure()
        val repository = PersistentVisitRepository.get(applicationContext)
        val complete = withContext(Dispatchers.IO) {
            syncVisit(visitId, repository, FakeSyncEndpoint(applicationContext)::send)
        }
        return if (complete) Result.success() else Result.retry()
    }

    companion object {
        /** Work request input key containing the local visit ID. */
        const val VISIT_ID = "visit_id"
    }
}
