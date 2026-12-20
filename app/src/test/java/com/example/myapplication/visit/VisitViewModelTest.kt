package com.example.myapplication.visit

import com.example.myapplication.sync.VisitSyncScheduler
import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test

/** Checks that a logged visit starts pending, schedules its own ID, and can record a sync result. */
class VisitViewModelTest {
    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    @Test
    fun loggingVisitSavesPendingVisitAndSchedulesSync() {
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
    fun repositoryUpdatesVisitSyncStatus() {
        val repository = InMemoryVisitRepository()
        val visit = Visit("1", "Corner Shop", "No sale", "", System.currentTimeMillis())
        repository.saveVisit(visit)

        repository.updateSyncStatus(visit.id, SyncStatus.SYNCED)

        assertNotNull(repository.findVisit(visit.id))
        assertEquals(SyncStatus.SYNCED, repository.findVisit(visit.id)?.syncStatus)
    }

    private class RecordingScheduler : VisitSyncScheduler {
        val scheduledIds = mutableListOf<String>()

        override fun schedule(visitId: String) {
            scheduledIds += visitId
        }
    }
}
