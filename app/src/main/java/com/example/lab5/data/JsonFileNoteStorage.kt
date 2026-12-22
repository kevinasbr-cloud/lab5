package com.example.lab5.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException

class JsonFileNoteStorage(context: Context) : NoteStorage {

    private val storageFile = File(context.applicationContext.filesDir, FILE_NAME)

    override fun getAll(): List<Note> {
        if (!storageFile.exists()) return emptyList()
        val raw = runCatching { storageFile.readText(Charsets.UTF_8) }.getOrNull()
        if (raw.isNullOrBlank()) return emptyList()

        return runCatching {
            val array = JSONArray(raw)
            buildList(array.length()) {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val id = obj.optString(KEY_ID)
                    val title = obj.optString(KEY_TITLE)
                    val content = obj.optString(KEY_CONTENT)
                    val updatedAt = obj.optLong(KEY_UPDATED_AT, 0L)
                    if (id.isNotBlank()) {
                        add(Note(id = id, title = title, content = content, updatedAt = updatedAt))
                    }
                }
            }.sortedByDescending { it.updatedAt }
        }.getOrDefault(emptyList())
    }

    override fun getById(id: String): Note? = getAll().firstOrNull { it.id == id }

    override fun upsert(note: Note) {
        val updated = getAll()
            .filterNot { it.id == note.id }
            .toMutableList()
            .apply { add(note) }
            .sortedByDescending { it.updatedAt }
        writeNotes(updated)
    }

    override fun delete(id: String): Boolean {
        val existing = getAll()
        val filtered = existing.filterNot { it.id == id }
        if (filtered.size == existing.size) return false
        writeNotes(filtered)
        return true
    }

    override fun replaceAll(notes: List<Note>) {
        writeNotes(notes.sortedByDescending { it.updatedAt })
    }

    private fun writeNotes(notes: List<Note>) {
        val array = JSONArray()
        for (note in notes) {
            val obj = JSONObject().apply {
                put(KEY_ID, note.id)
                put(KEY_TITLE, note.title)
                put(KEY_CONTENT, note.content)
                put(KEY_UPDATED_AT, note.updatedAt)
            }
            array.put(obj)
        }
        val parentDir = storageFile.parentFile ?: storageFile.absoluteFile.parentFile
        parentDir?.mkdirs()
        val tempFile = File(parentDir, "$FILE_NAME.tmp")
        val bytes = array.toString().toByteArray(Charsets.UTF_8)
        try {
            tempFile.outputStream().use { stream ->
                stream.write(bytes)
                stream.flush()
                stream.fd.sync()
            }
        } catch (e: IOException) {
            tempFile.delete()
            throw e
        }
        if (!tempFile.renameTo(storageFile)) {
            if (storageFile.exists() && !storageFile.delete()) {
                tempFile.delete()
                throw IOException("Failed to replace $FILE_NAME")
            }
            if (!tempFile.renameTo(storageFile)) {
                tempFile.delete()
                throw IOException("Failed to move temp file to $FILE_NAME")
            }
        }
    }

    companion object {
        private const val FILE_NAME = "notes.json"
        private const val KEY_ID = "id"
        private const val KEY_TITLE = "title"
        private const val KEY_CONTENT = "content"
        private const val KEY_UPDATED_AT = "updatedAt"
    }
}
