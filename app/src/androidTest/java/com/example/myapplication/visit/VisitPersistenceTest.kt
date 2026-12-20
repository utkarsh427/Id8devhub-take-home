package com.example.myapplication.visit

import android.content.Context
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID
import kotlinx.coroutines.runBlocking

/** Checks durable Room writes and safe replay of the one-time preferences import. */
@RunWith(AndroidJUnit4::class)
class VisitPersistenceTest {
    @Test
    fun reopeningRestoresVisitDetailsAndLastSyncState() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "visit-test-" + UUID.randomUUID()
        val prefs = context.getSharedPreferences(name, Context.MODE_PRIVATE)
        val visit = Visit("123", "Corner Shop", "Needs follow-up", "Call tomorrow", 123456789L)
        val legacyJson = """[{"id":"123","shopName":"Corner Shop","outcome":"Needs follow-up","note":"Call tomorrow","createdAt":123456789,"syncStatus":"PENDING"}]"""
        val newVisit = visit.copy(id = "456")
        fun open() = Room.databaseBuilder(context, VisitDatabase::class.java, name).build()
        try {
            check(prefs.edit().putString("visits", legacyJson).commit())
            val database = open()
            try {
                val repository = PersistentVisitRepository(database.visits(), prefs)
                assertEquals(visit, repository.findVisit(visit.id))
                repository.saveVisit(newVisit)
                repository.updateSyncStatus(visit.id, SyncStatus.FAILED)
            } finally {
                database.close()
            }
            // Simulate interruption just before the old preference was removed.
            check(prefs.edit().putString("visits", legacyJson).commit())
            val reopened = open()
            try {
                val repository = PersistentVisitRepository(reopened.visits(), prefs)
                assertEquals(visit.copy(syncStatus = SyncStatus.FAILED), repository.findVisit(visit.id))
                assertEquals(newVisit, repository.findVisit(newVisit.id))
            } finally {
                reopened.close()
            }
        } finally {
            context.deleteDatabase(name)
            context.deleteSharedPreferences(name)
        }
        Unit
    }
}
