package com.example.myapplication.sync

import android.content.Context
import com.example.myapplication.visit.Visit

/** Local stand-in for a remote endpoint: the first attempt fails, the next succeeds. */
class FakeSyncEndpoint(context: Context) {
    private val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    /** Records an attempt for [visit] in preferences. Returns false on its first attempt and true thereafter. */
    fun send(visit: Visit): Boolean {
        val attempts = preferences.getInt(visit.id, 0)
        preferences.edit().putInt(visit.id, attempts + 1).apply()
        return attempts > 0
    }

    private companion object {
        const val PREFERENCES_NAME = "fake_sync_endpoint"
    }
}
