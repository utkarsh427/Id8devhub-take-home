package com.example.myapplication.visit

import android.content.Context
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import org.json.JSONArray
import org.json.JSONObject

interface VisitRepository {
    fun observeVisits(): LiveData<List<Visit>>
    fun findVisit(id: String): Visit?
    fun saveVisit(visit: Visit)
    fun updateSyncStatus(id: String, status: SyncStatus)
    fun refresh()
}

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

class PersistentVisitRepository(context: Context) : VisitRepository {
    private val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
    private val visits = MutableLiveData(loadVisits())

    init {
        preferences.registerOnSharedPreferenceChangeListener { _, key ->
            if (key == VISITS_KEY) visits.postValue(loadVisits())
        }
    }

    override fun observeVisits(): LiveData<List<Visit>> = visits

    override fun findVisit(id: String): Visit? = visits.value?.find { it.id == id }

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

    override fun refresh() {
        visits.value = loadVisits()
    }

    private fun update(transform: (List<Visit>) -> List<Visit>) {
        val updated = transform(visits.value ?: emptyList())
        visits.value = updated
        persist(updated)
    }

    private fun loadVisits(): List<Visit> {
        val stored = preferences.getString(VISITS_KEY, null) ?: return emptyList()
        return runCatching {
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
        }.getOrDefault(emptyList())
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
        preferences.edit().putString(VISITS_KEY, array.toString()).apply()
    }

    private companion object {
        const val PREFERENCES_NAME = "field_visits"
        const val VISITS_KEY = "visits"
    }
}
