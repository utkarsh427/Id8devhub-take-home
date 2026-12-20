package com.example.myapplication.sync

import android.content.Context
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.example.myapplication.visit.PersistentVisitRepository

class VisitSyncWorker(
    context: Context,
    workerParameters: WorkerParameters,
) : Worker(context, workerParameters) {
    override fun doWork(): Result {
        val visitId = inputData.getString(VISIT_ID) ?: return Result.failure()
        val repository = PersistentVisitRepository.get(applicationContext)
        val complete = syncVisit(visitId, repository, FakeSyncEndpoint(applicationContext)::send)
        return if (complete) Result.success() else Result.retry()
    }

    companion object {
        const val VISIT_ID = "visit_id"
    }
}
