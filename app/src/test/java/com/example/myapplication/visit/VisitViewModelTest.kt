package com.example.myapplication.visit

import com.example.myapplication.sync.VisitSyncScheduler
import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import androidx.lifecycle.Observer
import java.util.Calendar
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test

/** Checks that a logged visit starts pending, schedules its own ID, and can record a sync result. */
class VisitViewModelTest {
    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    @Test
    fun loggingVisitSavesPendingVisitAndSchedulesSync() = runBlocking {
        val repository = InMemoryVisitRepository()
        val scheduler = RecordingScheduler()
        val viewModel = VisitViewModel(repository, scheduler)

        viewModel.logVisit("Corner Shop", "Successful", "Met the owner")

        val saved = repository.observeVisits().value.orEmpty().single()
        assertEquals("Corner Shop", saved.shopName)
        assertEquals("Successful", saved.outcome)
        assertEquals("Met the owner", saved.note)
        assertEquals(SyncStatus.PENDING, saved.syncStatus)
        assertEquals(listOf(saved.id), scheduler.scheduledIds)
    }

    @Test
    fun repositoryUpdatesVisitSyncStatus() = runBlocking {
        val repository = InMemoryVisitRepository()
        val visit = Visit("1", "Corner Shop", "No sale", "", System.currentTimeMillis())
        repository.saveVisit(visit)

        repository.updateSyncStatus(visit.id, SyncStatus.SYNCED)

        assertNotNull(repository.findVisit(visit.id))
        assertEquals(SyncStatus.SYNCED, repository.findVisit(visit.id)?.syncStatus)
    }

    @Test
    fun dailyListExcludesYesterdayAndOrdersTodayNewestFirst() = runBlocking {
        val morning = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, 8) }
        val afternoon = (morning.clone() as Calendar).apply { add(Calendar.HOUR_OF_DAY, 4) }
        val yesterday = (morning.clone() as Calendar).apply { add(Calendar.DATE, -1) }
        val repository = InMemoryVisitRepository()
        for ((id, time) in listOf("later" to afternoon, "earlier" to morning, "old" to yesterday)) {
            repository.saveVisit(Visit(id, "Shop", "Successful", "", time.timeInMillis))
        }
        val visits = VisitViewModel(repository, RecordingScheduler()).visits
        val observer = Observer<List<Visit>> { }
        visits.observeForever(observer)
        try {
            assertEquals(listOf("later", "earlier"), visits.value.orEmpty().map { it.id })
        } finally {
            visits.removeObserver(observer)
        }
    }

    @Test
    fun reopeningSchedulesUnfinishedVisitsEvenFromPreviousDays() = runBlocking {
        val repository = InMemoryVisitRepository()
        SyncStatus.values().forEach {
            repository.saveVisit(Visit(it.name, "Shop", "Successful", "", 0L, it))
        }
        val scheduler = RecordingScheduler()
        val visits = VisitViewModel(repository, scheduler).visits
        val observer = Observer<List<Visit>> { }
        visits.observeForever(observer)
        try {
            assertEquals(listOf("FAILED", "PENDING", "SYNCING"), scheduler.scheduledIds.sorted())
        } finally {
            visits.removeObserver(observer)
        }
    }

    @Test
    fun manualRetrySchedulesOnlyFailedVisits() = runBlocking {
        val repository = InMemoryVisitRepository()
        val scheduler = RecordingScheduler()
        val model = VisitViewModel(repository, scheduler)
        SyncStatus.values().forEach {
            repository.saveVisit(Visit(it.name, "Shop", "Successful", "", 0L, it))
            model.retryVisit(it.name)
        }
        model.retryVisit("missing")
        assertEquals(listOf("FAILED"), scheduler.retriedIds)
        assertEquals(emptyList<String>(), scheduler.scheduledIds)
    }

    private class RecordingScheduler : VisitSyncScheduler {
        val scheduledIds = mutableListOf<String>()
        val retriedIds = mutableListOf<String>()

        override fun retry(visitId: String) {
            retriedIds += visitId
        }

        override fun schedule(visitId: String) {
            scheduledIds += visitId
        }
    }
}
