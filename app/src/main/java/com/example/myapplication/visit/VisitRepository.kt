package com.example.myapplication.visit

import android.content.Context
import android.content.SharedPreferences
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import org.json.JSONArray
import org.json.JSONObject

/** Local source of visit records used by the daily list and the sync worker. */
interface VisitRepository {
    /** Observes visits across all dates, including older visits awaiting sync. */
    fun observeVisits(): LiveData<List<Visit>>
    /** Returns the current record for [id], or null if it is absent. */
    fun findVisit(id: String): Visit?
    /** Adds a newly logged [visit] to the local collection. */
    fun saveVisit(visit: Visit)
    /** Records [status] for the matching visit while preserving its captured details. */
    fun updateSyncStatus(id: String, status: SyncStatus)
    /** Allows observers to re-evaluate the current list when the local calendar date changes. */
    fun refresh()
}

/** Process-local store used by unit tests. */
class InMemoryVisitRepository : VisitRepository {
    private val visits = MutableLiveData<List<Visit>>(emptyList())

    override fun observeVisits(): LiveData<List<Visit>> = visits

    override fun findVisit(id: String): Visit? = visits.value?.find { it.id == id }

    override fun saveVisit(visit: Visit) {
        visits.value = listOf(visit) + (visits.value ?: emptyList())
    }

    override fun updateSyncStatus(id: String, status: SyncStatus) {
        visits.value = (visits.value ?: emptyList()).map {
            if (it.id == id) it.copy(syncStatus = status) else it
        }
    }

    override fun refresh() = Unit
}

/**
 * Stores visits in app-private preferences. Form saves and worker updates share one lock.
 * A write commits the updated list to disk before publishing it to observers.
 */
class PersistentVisitRepository internal constructor(private val preferences: SharedPreferences) : VisitRepository {
    private var current = loadVisits()
    private val visits = MutableLiveData(current)

    override fun observeVisits(): LiveData<List<Visit>> = visits

    @Synchronized
    override fun findVisit(id: String): Visit? = current.find { it.id == id }

    override fun saveVisit(visit: Visit) {
        update { current -> listOf(visit) + current }
    }

    override fun updateSyncStatus(id: String, status: SyncStatus) {
        update { current ->
            current.map { visit ->
                if (visit.id == id) visit.copy(syncStatus = status) else visit
            }
        }
    }

    @Synchronized
    override fun refresh() {
        visits.postValue(current)
    }

    @Synchronized
    private fun update(transform: (List<Visit>) -> List<Visit>) {
        val updated = transform(current)
        persist(updated)
        current = updated
        visits.postValue(updated)
    }

    private fun loadVisits(): List<Visit> {
        val stored = preferences.getString(VISITS_KEY, null) ?: return emptyList()
        return run {
            val array = JSONArray(stored)
            buildList(array.length()) {
                for (index in 0 until array.length()) {
                    val item = array.getJSONObject(index)
                    add(
                        Visit(
                            id = item.getString("id"),
                            shopName = item.getString("shopName"),
                            outcome = item.getString("outcome"),
                            note = item.getString("note"),
                            createdAt = item.getLong("createdAt"),
                            syncStatus = SyncStatus.valueOf(item.getString("syncStatus")),
                        ),
                    )
                }
            }
        }
    }

    private fun persist(items: List<Visit>) {
        val array = JSONArray()
        items.forEach { visit ->
            array.put(
                JSONObject().apply {
                    put("id", visit.id)
                    put("shopName", visit.shopName)
                    put("outcome", visit.outcome)
                    put("note", visit.note)
                    put("createdAt", visit.createdAt)
                    put("syncStatus", visit.syncStatus.name)
                },
            )
        }
        if (!preferences.edit().putString(VISITS_KEY, array.toString()).commit()) {
            throw java.io.IOException("Could not save visits on this device")
        }
    }

    companion object {
        private const val PREFERENCES_NAME = "field_visits"
        private const val VISITS_KEY = "visits"
        private var instance: PersistentVisitRepository? = null

        /** Returns the process-wide store shared by the activity and background workers. */
        @Synchronized
        fun get(context: Context): PersistentVisitRepository =
            instance ?: PersistentVisitRepository(
                context.applicationContext.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE),
            ).also { instance = it }
    }
}
