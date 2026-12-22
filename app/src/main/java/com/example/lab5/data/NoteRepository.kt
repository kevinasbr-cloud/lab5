package com.example.lab5.data

import android.content.Context

class NoteRepository(
    private val sqliteStorage: NoteStorage,
    private val jsonStorage: NoteStorage
) {

    constructor(context: Context) : this(
        sqliteStorage = SqliteNoteStorage(context),
        jsonStorage = JsonFileNoteStorage(context)
    )

    private fun storageFor(source: StorageSource): NoteStorage = when (source) {
        StorageSource.SQLITE -> sqliteStorage
        StorageSource.JSON -> jsonStorage
    }

    fun getMergedNotes(filter: StorageFilter = StorageFilter.ALL): List<StoredNote> {
        val sqliteMap = sqliteStorage.getAll().associateBy { it.id }
        val jsonMap = jsonStorage.getAll().associateBy { it.id }
        val allIds = sqliteMap.keys + jsonMap.keys

        return allIds.mapNotNull { id ->
            val sqlNote = sqliteMap[id]
            val jsonNote = jsonMap[id]
            val stored = when {
                sqlNote != null && jsonNote != null -> {
                    val newest = if (sqlNote.updatedAt >= jsonNote.updatedAt) sqlNote else jsonNote
                    StoredNote(newest, StorageBadge.BOTH)
                }
                sqlNote != null -> StoredNote(sqlNote, StorageBadge.SQLITE)
                jsonNote != null -> StoredNote(jsonNote, StorageBadge.JSON)
                else -> null
            } ?: return@mapNotNull null

            val matchesFilter = when (filter) {
                StorageFilter.ALL -> true
                StorageFilter.SQLITE -> stored.badge == StorageBadge.SQLITE || stored.badge == StorageBadge.BOTH
                StorageFilter.JSON -> stored.badge == StorageBadge.JSON || stored.badge == StorageBadge.BOTH
            }
            if (matchesFilter) stored else null
        }.sortedByDescending { it.note.updatedAt }
    }

    fun getStoredNote(id: String): StoredNote? {
        val sqlNote = sqliteStorage.getById(id)
        val jsonNote = jsonStorage.getById(id)
        return when {
            sqlNote != null && jsonNote != null -> {
                val newest = if (sqlNote.updatedAt >= jsonNote.updatedAt) sqlNote else jsonNote
                StoredNote(newest, StorageBadge.BOTH)
            }
            sqlNote != null -> StoredNote(sqlNote, StorageBadge.SQLITE)
            jsonNote != null -> StoredNote(jsonNote, StorageBadge.JSON)
            else -> null
        }
    }

    fun save(note: Note, source: StorageSource) {
        storageFor(source).upsert(note)
    }

    fun deleteEverywhere(id: String): Boolean {
        val deletedFromSqlite = sqliteStorage.delete(id)
        val deletedFromJson = jsonStorage.delete(id)
        return deletedFromSqlite || deletedFromJson
    }

    fun sync(): SyncResult {
        val sqliteMap = sqliteStorage.getAll().associateBy { it.id }
        val jsonMap = jsonStorage.getAll().associateBy { it.id }
        val allIds = sqliteMap.keys + jsonMap.keys

        var addedToSqlite = 0
        var addedToJson = 0
        var updatedInSqlite = 0
        var updatedInJson = 0
        val merged = mutableListOf<Note>()

        for (id in allIds) {
            val sqlNote = sqliteMap[id]
            val jsonNote = jsonMap[id]
            when {
                sqlNote != null && jsonNote == null -> {
                    addedToJson++
                    merged.add(sqlNote)
                }
                sqlNote == null && jsonNote != null -> {
                    addedToSqlite++
                    merged.add(jsonNote)
                }
                sqlNote != null && jsonNote != null -> {
                    when {
                        sqlNote.updatedAt > jsonNote.updatedAt -> {
                            updatedInJson++
                            merged.add(sqlNote)
                        }
                        jsonNote.updatedAt > sqlNote.updatedAt -> {
                            updatedInSqlite++
                            merged.add(jsonNote)
                        }
                        sqlNote != jsonNote -> {
                            updatedInJson++
                            merged.add(sqlNote)
                        }
                        else -> merged.add(sqlNote)
                    }
                }
            }
        }

        val sortedMerged = merged.sortedByDescending { it.updatedAt }
        if (addedToSqlite > 0 || updatedInSqlite > 0) {
            sqliteStorage.replaceAll(sortedMerged)
        }
        if (addedToJson > 0 || updatedInJson > 0) {
            jsonStorage.replaceAll(sortedMerged)
        }

        return SyncResult(
            addedToSqlite = addedToSqlite,
            addedToJson = addedToJson,
            updatedInSqlite = updatedInSqlite,
            updatedInJson = updatedInJson,
            totalNotes = sortedMerged.size
        )
    }
}
