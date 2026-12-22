package com.example.lab5.data

import java.util.UUID

data class Note(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val content: String,
    val updatedAt: Long = System.currentTimeMillis()
)

data class StoredNote(
    val note: Note,
    val badge: StorageBadge
)

data class SyncResult(
    val addedToSqlite: Int,
    val addedToJson: Int,
    val updatedInSqlite: Int,
    val updatedInJson: Int,
    val totalNotes: Int
) {
    val hasChanges: Boolean
        get() = addedToSqlite > 0 || addedToJson > 0 || updatedInSqlite > 0 || updatedInJson > 0
}
