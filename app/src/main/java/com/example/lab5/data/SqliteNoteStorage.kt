package com.example.lab5.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class SqliteNoteStorage(context: Context) :
    SQLiteOpenHelper(context.applicationContext, DATABASE_NAME, null, DATABASE_VERSION),
    NoteStorage {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_NOTES (
                $COL_ID TEXT PRIMARY KEY,
                $COL_TITLE TEXT NOT NULL,
                $COL_CONTENT TEXT NOT NULL,
                $COL_UPDATED_AT INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_NOTES")
        onCreate(db)
    }

    override fun getAll(): List<Note> {
        val notes = mutableListOf<Note>()
        readableDatabase.query(
            TABLE_NOTES,
            arrayOf(COL_ID, COL_TITLE, COL_CONTENT, COL_UPDATED_AT),
            null,
            null,
            null,
            null,
            "$COL_UPDATED_AT DESC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                notes.add(cursor.toNote())
            }
        }
        return notes
    }

    override fun getById(id: String): Note? {
        readableDatabase.query(
            TABLE_NOTES,
            arrayOf(COL_ID, COL_TITLE, COL_CONTENT, COL_UPDATED_AT),
            "$COL_ID = ?",
            arrayOf(id),
            null,
            null,
            null,
            "1"
        ).use { cursor ->
            return if (cursor.moveToFirst()) cursor.toNote() else null
        }
    }

    override fun upsert(note: Note) {
        writableDatabase.insertWithOnConflict(
            TABLE_NOTES,
            null,
            note.toContentValues(),
            SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    override fun delete(id: String): Boolean {
        val deletedRows = writableDatabase.delete(
            TABLE_NOTES,
            "$COL_ID = ?",
            arrayOf(id)
        )
        return deletedRows > 0
    }

    override fun replaceAll(notes: List<Note>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete(TABLE_NOTES, null, null)
            for (note in notes) {
                db.insertWithOnConflict(
                    TABLE_NOTES,
                    null,
                    note.toContentValues(),
                    SQLiteDatabase.CONFLICT_REPLACE
                )
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    private fun Note.toContentValues(): ContentValues = ContentValues().apply {
        put(COL_ID, id)
        put(COL_TITLE, title)
        put(COL_CONTENT, content)
        put(COL_UPDATED_AT, updatedAt)
    }

    private fun Cursor.toNote(): Note = Note(
        id = getString(getColumnIndexOrThrow(COL_ID)),
        title = getString(getColumnIndexOrThrow(COL_TITLE)),
        content = getString(getColumnIndexOrThrow(COL_CONTENT)),
        updatedAt = getLong(getColumnIndexOrThrow(COL_UPDATED_AT))
    )

    companion object {
        private const val DATABASE_NAME = "notes.db"
        private const val DATABASE_VERSION = 1
        private const val TABLE_NOTES = "notes"
        private const val COL_ID = "id"
        private const val COL_TITLE = "title"
        private const val COL_CONTENT = "content"
        private const val COL_UPDATED_AT = "updated_at"
    }
}
