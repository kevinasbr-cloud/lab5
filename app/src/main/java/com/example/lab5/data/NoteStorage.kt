package com.example.lab5.data

interface NoteStorage {
    fun getAll(): List<Note>
    fun getById(id: String): Note?
    fun upsert(note: Note)
    fun delete(id: String): Boolean
    fun replaceAll(notes: List<Note>)
}
