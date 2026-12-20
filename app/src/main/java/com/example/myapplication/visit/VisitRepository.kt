package com.example.myapplication.visit

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData

interface VisitRepository {
    fun observeVisits(): LiveData<List<Visit>>
    fun saveVisit(visit: Visit)
}

class InMemoryVisitRepository : VisitRepository {
    private val visits = MutableLiveData<List<Visit>>(emptyList())

    override fun observeVisits(): LiveData<List<Visit>> = visits

    override fun saveVisit(visit: Visit) {
        visits.value = listOf(visit) + (visits.value ?: emptyList())
    }
}
