package com.example.myapplication.visit

import android.content.Context
import android.content.SharedPreferences
import androidx.lifecycle.liveData
import androidx.room.Room
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import org.json.JSONArray

/** Local source of visit records used by the daily list and the sync worker. */
interface VisitRepository {
    /** Observes visits across all dates, including older visits awaiting sync. */
    fun observeVisits(): LiveData<List<Visit>>
    /** Returns the current record for [id], or null if it is absent. */
    suspend fun findVisit(id: String): Visit?
    /** Adds a newly logged [visit] to the local collection. */
    suspend fun saveVisit(visit: Visit)
    /** Records [status] for the matching visit while preserving its captured details. */
    suspend fun updateSyncStatus(id: String, status: SyncStatus)
}

/** Process-local store used by unit tests. */
class InMemoryVisitRepository : VisitRepository {
    private val visits = MutableLiveData<List<Visit>>(emptyList())

    override fun observeVisits(): LiveData<List<Visit>> = visits

    override suspend fun findVisit(id: String): Visit? = visits.value?.find { it.id == id }

    override suspend fun saveVisit(visit: Visit) {
        visits.value = listOf(visit) + (visits.value ?: emptyList())
    }

    override suspend fun updateSyncStatus(id: String, status: SyncStatus) {
        visits.value = (visits.value ?: emptyList()).map {
            if (it.id == id) it.copy(syncStatus = status) else it
        }
    }

}

/** Stores visits in Room and imports any visits from older installs before the first read or write. */
class PersistentVisitRepository internal constructor(
    private val dao: VisitDao,
    private val legacy: SharedPreferences,
) : VisitRepository {
    private val importLock = Mutex()
    private var imported = false
    private val visits = liveData {
        importLegacy()
        emitSource(dao.observeAll())
    }

    override fun observeVisits(): LiveData<List<Visit>> = visits

    override suspend fun findVisit(id: String): Visit? {
        importLegacy()
        return dao.find(id)
    }

    override suspend fun saveVisit(visit: Visit) {
        importLegacy()
        dao.insert(visit)
    }

    override suspend fun updateSyncStatus(id: String, status: SyncStatus) {
        importLegacy()
        dao.updateStatus(id, status)
    }

    private suspend fun importLegacy() = withContext(Dispatchers.IO) {
        importLock.withLock {
            if (imported) return@withLock
            legacy.getString(VISITS_KEY, null)?.let { stored ->
                val array = JSONArray(stored)
                val visits = List(array.length()) { index ->
                    val item = array.getJSONObject(index)
                    Visit(
                        id = item.getString("id"),
                        shopName = item.getString("shopName"),
                        outcome = item.getString("outcome"),
                        note = item.getString("note"),
                        createdAt = item.getLong("createdAt"),
                        syncStatus = SyncStatus.valueOf(item.getString("syncStatus")),
                    )
                }
                // If interrupted after insertion, the next import keeps the Room rows.
                dao.importLegacy(visits)
                legacy.edit().remove(VISITS_KEY).commit()
            }
            imported = true
        }
    }

    companion object {
        private const val VISITS_KEY = "visits"
        private var instance: PersistentVisitRepository? = null

        /** Returns the process-wide repository used by both the UI and the sync worker. */
        @Synchronized
        fun get(context: Context): PersistentVisitRepository = instance ?: create(context.applicationContext)
            .also { instance = it }

        private fun create(context: Context): PersistentVisitRepository {
            val database = Room.databaseBuilder(context, VisitDatabase::class.java, "field-visits.db").build()
            return PersistentVisitRepository(
                database.visits(),
                context.getSharedPreferences("field_visits", Context.MODE_PRIVATE),
            )
        }
    }
}
