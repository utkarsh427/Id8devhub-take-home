package com.example.myapplication.sync

import android.content.Context
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.example.myapplication.visit.PersistentVisitRepository
import com.example.myapplication.visit.SyncStatus

class VisitSyncWorker(
    context: Context,
    workerParameters: WorkerParameters,
) : Worker(context, workerParameters) {
    override fun doWork(): Result {
        val visitId = inputData.getString(VISIT_ID) ?: return Result.failure()
        val repository = PersistentVisitRepository(applicationContext)
        val visit = repository.findVisit(visitId) ?: return Result.success()

        repository.updateSyncStatus(visitId, SyncStatus.SYNCING)
        return if (FakeSyncEndpoint(applicationContext).send(visit)) {
            repository.updateSyncStatus(visitId, SyncStatus.SYNCED)
            Result.success()
        } else {
            repository.updateSyncStatus(visitId, SyncStatus.FAILED)
            Result.retry()
        }
    }

    companion object {
        const val VISIT_ID = "visit_id"
    }
}
