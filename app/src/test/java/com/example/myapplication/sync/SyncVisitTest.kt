package com.example.myapplication.sync

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.example.myapplication.visit.InMemoryVisitRepository
import com.example.myapplication.visit.SyncStatus
import com.example.myapplication.visit.Visit
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import kotlinx.coroutines.runBlocking

/** Exercises delivery across failure, retry, and a repeated request after acknowledgement. */
class SyncVisitTest {
    @get:Rule val executor = InstantTaskExecutorRule()

    @Test fun failedVisitSurvivesRetryAndIsSentOnlyUntilAcknowledged() = runBlocking {
        val repository = InMemoryVisitRepository()
        val visit = Visit("one", "Corner Shop", "Successful", "Owner present", 100L)
        repository.saveVisit(visit)

        assertFalse(syncVisit(visit.id, repository) { false })
        assertEquals(visit.copy(syncStatus = SyncStatus.FAILED), repository.findVisit(visit.id))
        assertTrue(syncVisit(visit.id, repository) { it.id == visit.id })
        assertEquals(visit.copy(syncStatus = SyncStatus.SYNCED), repository.findVisit(visit.id))
        assertTrue(syncVisit(visit.id, repository) { error("Already acknowledged") })
    }
}
