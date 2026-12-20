package com.example.myapplication.sync

import com.example.myapplication.visit.SyncStatus
import com.example.myapplication.visit.Visit
import com.example.myapplication.visit.VisitRepository
import java.io.IOException
import android.database.sqlite.SQLiteException

/**
 * Attempts delivery of the local visit identified by [id] through [send].
 * Missing and already-synced visits complete without calling the endpoint.
 *
 * @return true when work can finish, or false when delivery or storage needs another attempt.
 */
internal suspend fun syncVisit(id: String, repository: VisitRepository, send: (Visit) -> Boolean): Boolean {
    return try {
        val visit = repository.findVisit(id) ?: return true
        if (visit.syncStatus == SyncStatus.SYNCED) return true
        repository.updateSyncStatus(id, SyncStatus.SYNCING)
        val sent = send(visit)
        repository.updateSyncStatus(id, if (sent) SyncStatus.SYNCED else SyncStatus.FAILED)
        sent
    } catch (error: IOException) {
        false
    } catch (error: SQLiteException) {
        false
    }
}
