package com.example.myapplication.sync

import com.example.myapplication.visit.SyncStatus
import com.example.myapplication.visit.Visit
import com.example.myapplication.visit.VisitRepository
import java.io.IOException

/** Returns true when no further attempt is needed. */
internal fun syncVisit(id: String, repository: VisitRepository, send: (Visit) -> Boolean): Boolean {
    val visit = repository.findVisit(id) ?: return true
    if (visit.syncStatus == SyncStatus.SYNCED) return true
    return try {
        repository.updateSyncStatus(id, SyncStatus.SYNCING)
        val sent = send(visit)
        repository.updateSyncStatus(id, if (sent) SyncStatus.SYNCED else SyncStatus.FAILED)
        sent
    } catch (error: IOException) {
        false
    }
}
