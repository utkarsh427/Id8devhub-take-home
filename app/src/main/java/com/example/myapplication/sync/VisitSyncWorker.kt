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
        val repository = PersistentVisitRepository.get(applicationContext)
        val visit = repository.findVisit(visitId) ?: return Result.success()

        if (visit.syncStatus == SyncStatus.SYNCED) return Result.success()
        return try {
            repository.updateSyncStatus(visitId, SyncStatus.SYNCING)
            val sent = FakeSyncEndpoint(applicationContext).send(visit)
            repository.updateSyncStatus(visitId, if (sent) SyncStatus.SYNCED else SyncStatus.FAILED)
            if (sent) Result.success() else Result.retry()
        } catch (error: java.io.IOException) {
            Result.retry()
        }
    }

    companion object {
        const val VISIT_ID = "visit_id"
    }
}
