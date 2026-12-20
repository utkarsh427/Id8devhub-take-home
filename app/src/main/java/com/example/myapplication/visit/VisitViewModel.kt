package com.example.myapplication.visit

import androidx.lifecycle.LiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.map
import com.example.myapplication.sync.VisitSyncScheduler
import java.util.Calendar
import java.util.UUID

class VisitViewModel(
    private val repository: VisitRepository,
    private val syncScheduler: VisitSyncScheduler,
) : ViewModel() {
    init {
        repository.observeVisits().value.orEmpty()
            .filter { it.syncStatus != SyncStatus.SYNCED }
            .forEach { syncScheduler.schedule(it.id) }
    }

    fun retryVisit(id: String) {
        if (repository.findVisit(id)?.syncStatus == SyncStatus.FAILED) syncScheduler.retry(id)
    }

    val visits: LiveData<List<Visit>> = repository.observeVisits().map { allVisits ->
        allVisits
            .filter(::isToday)
            .sortedByDescending(Visit::createdAt)
    }

    fun logVisit(shopName: String, outcome: String, note: String) {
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

    fun refresh() = repository.refresh()

    private fun isToday(visit: Visit): Boolean {
        val today = Calendar.getInstance()
        val visitDate = Calendar.getInstance().apply { timeInMillis = visit.createdAt }
        return today.get(Calendar.YEAR) == visitDate.get(Calendar.YEAR) &&
            today.get(Calendar.DAY_OF_YEAR) == visitDate.get(Calendar.DAY_OF_YEAR)
    }
}
