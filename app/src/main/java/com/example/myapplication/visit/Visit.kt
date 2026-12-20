package com.example.myapplication.visit

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Local record of sync progress. FAILED visits remain on the device and are eligible for retry. */
enum class SyncStatus {
    PENDING,
    SYNCING,
    SYNCED,
    FAILED,
}

/**
 * A shop visit captured on the device.
 *
 * @property id Stable identifier shared by the local record and every sync attempt.
 * @property shopName Shop entered by the agent.
 * @property outcome Result selected on the visit form.
 * @property note Optional field notes, stored as an empty string when omitted.
 * @property createdAt Capture time in milliseconds since the Unix epoch.
 * @property syncStatus Most recently recorded sync state.
 */
@Entity(tableName = "visits")
data class Visit(
    @PrimaryKey
    val id: String,
    val shopName: String,
    val outcome: String,
    val note: String,
    val createdAt: Long,
    val syncStatus: SyncStatus = SyncStatus.PENDING,
)
