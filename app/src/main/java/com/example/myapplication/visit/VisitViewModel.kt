package com.example.myapplication.visit

import androidx.lifecycle.LiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.map
import java.util.Calendar
import java.util.UUID

class VisitViewModel(
    private val repository: VisitRepository,
) : ViewModel() {
    val visits: LiveData<List<Visit>> = repository.observeVisits().map { allVisits ->
        allVisits
            .filter(::isToday)
            .sortedByDescending(Visit::createdAt)
    }

    fun logVisit(shopName: String, outcome: String, note: String) {
        repository.saveVisit(
            Visit(
                id = UUID.randomUUID().toString(),
                shopName = shopName.trim(),
                outcome = outcome.trim(),
                note = note.trim(),
                createdAt = System.currentTimeMillis(),
            ),
        )
    }

    private fun isToday(visit: Visit): Boolean {
        val today = Calendar.getInstance()
        val visitDate = Calendar.getInstance().apply { timeInMillis = visit.createdAt }
        return today.get(Calendar.YEAR) == visitDate.get(Calendar.YEAR) &&
            today.get(Calendar.DAY_OF_YEAR) == visitDate.get(Calendar.DAY_OF_YEAR)
    }
}
