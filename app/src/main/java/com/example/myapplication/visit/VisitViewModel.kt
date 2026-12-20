package com.example.myapplication.visit

import androidx.lifecycle.LiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.MediatorLiveData
import com.example.myapplication.sync.VisitSyncScheduler
import java.util.Calendar
import java.util.UUID

/** Coordinates logging and sync. On creation, schedules unfinished visits from every date. */
class VisitViewModel(
    private val repository: VisitRepository,
    private val syncScheduler: VisitSyncScheduler,
) : ViewModel() {
    private val allVisits = repository.observeVisits()
    private var recovered = false
    private val today = MediatorLiveData<List<Visit>>()

    /** Requests another attempt if the visit is still marked failed. */
    suspend fun retryVisit(id: String) {
        if (repository.findVisit(id)?.syncStatus == SyncStatus.FAILED) syncScheduler.retry(id)
    }

    /** Visits captured on the device’s current local date, newest first. */
    val visits: LiveData<List<Visit>> = today

    init {
        today.addSource(allVisits) { stored ->
            if (!recovered) {
                stored.filter { it.syncStatus != SyncStatus.SYNCED }
                    .forEach { syncScheduler.schedule(it.id) }
                recovered = true
            }
            refresh()
        }
    }

    /**
     * Saves a pending visit locally before scheduling its first sync attempt.
     *
     * @throws android.database.sqlite.SQLiteException if Room cannot commit the visit.
     */
    suspend fun logVisit(shopName: String, outcome: String, note: String) {
        val visit = Visit(
                id = UUID.randomUUID().toString(),
                shopName = shopName.trim(),
                outcome = outcome.trim(),
                note = note.trim(),
                createdAt = System.currentTimeMillis(),
        )
        repository.saveVisit(visit)
        syncScheduler.schedule(visit.id)
    }

    /** Reapplies the date filter when the screen resumes or the device clock changes. */
    fun refresh() {
        allVisits.value?.let { stored ->
            today.value = stored.filter(::isToday).sortedByDescending(Visit::createdAt)
        }
    }

    private fun isToday(visit: Visit): Boolean {
        val today = Calendar.getInstance()
        val visitDate = Calendar.getInstance().apply { timeInMillis = visit.createdAt }
        return today.get(Calendar.YEAR) == visitDate.get(Calendar.YEAR) &&
            today.get(Calendar.DAY_OF_YEAR) == visitDate.get(Calendar.DAY_OF_YEAR)
    }
}
