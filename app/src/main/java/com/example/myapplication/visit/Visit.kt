package com.example.myapplication.visit

enum class SyncStatus {
    PENDING,
    SYNCING,
    SYNCED,
    FAILED,
}

data class Visit(
    val id: String,
    val shopName: String,
    val outcome: String,
    val note: String,
    val createdAt: Long,
    val syncStatus: SyncStatus = SyncStatus.PENDING,
)
