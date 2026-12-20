package com.example.myapplication.visit

import androidx.lifecycle.LiveData
import androidx.lifecycle.ViewModel
import java.util.UUID

class VisitViewModel(
    private val repository: VisitRepository,
) : ViewModel() {
    val visits: LiveData<List<Visit>> = repository.observeVisits()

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
}
