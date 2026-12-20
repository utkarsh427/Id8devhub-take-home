package com.example.myapplication.visit

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

/** Reopens an isolated preferences store to exercise the production serialization path. */
@RunWith(AndroidJUnit4::class)
class VisitPersistenceTest {
    @Test
    fun reopeningRestoresVisitDetailsAndLastSyncState() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "visit-test-" + UUID.randomUUID()
        val prefs = context.getSharedPreferences(name, Context.MODE_PRIVATE)
        val visit = Visit("123", "Corner Shop", "Needs follow-up", "Call tomorrow", 123456789L)
        try {
            PersistentVisitRepository(prefs).saveVisit(visit)
            val reopened = PersistentVisitRepository(prefs)
            assertEquals(visit, reopened.findVisit(visit.id))
            reopened.updateSyncStatus(visit.id, SyncStatus.FAILED)
            assertEquals(visit.copy(syncStatus = SyncStatus.FAILED), PersistentVisitRepository(prefs).findVisit(visit.id))
        } finally {
            context.deleteSharedPreferences(name)
        }
    }
}
