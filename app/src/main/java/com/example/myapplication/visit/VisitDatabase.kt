package com.example.myapplication.visit

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RoomDatabase

/** The local source of truth for captured visits and their sync state. */
@Database(entities = [Visit::class], version = 1)
internal abstract class VisitDatabase : RoomDatabase() {
    abstract fun visits(): VisitDao
}

/** Reads visit snapshots and updates individual rows by their stable ID. */
@Dao
internal interface VisitDao {
    @Query("SELECT * FROM visits ORDER BY createdAt DESC")
    fun observeAll(): LiveData<List<Visit>>

    @Query("SELECT * FROM visits WHERE id = :id")
    suspend fun find(id: String): Visit?

    @Insert
    suspend fun insert(visit: Visit)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun importLegacy(visits: List<Visit>)

    @Query("UPDATE visits SET syncStatus = :status WHERE id = :id")
    suspend fun updateStatus(id: String, status: SyncStatus)
}
