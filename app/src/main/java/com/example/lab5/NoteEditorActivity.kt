package com.example.lab5

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.RadioButton
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.widget.doAfterTextChanged
import com.example.lab5.data.Note
import com.example.lab5.data.NoteRepository
import com.example.lab5.data.StorageBadge
import com.example.lab5.data.StorageSource
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import java.util.UUID

class NoteEditorActivity : AppCompatActivity() {

    private lateinit var repository: NoteRepository
    private lateinit var inputLayoutTitle: TextInputLayout
    private lateinit var inputLayoutContent: TextInputLayout
    private lateinit var editNoteTitle: TextInputEditText
    private lateinit var editNoteContent: TextInputEditText
    private lateinit var radioSqlite: RadioButton
    private lateinit var radioJson: RadioButton
    private lateinit var textCurrentStorage: TextView

    private var editingNoteId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_note_editor)

        val rootView: View = findViewById(R.id.editorRoot)
        ViewCompat.setOnApplyWindowInsetsListener(rootView) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        repository = NoteRepository(this)
        inputLayoutTitle = findViewById(R.id.inputLayoutTitle)
        inputLayoutContent = findViewById(R.id.inputLayoutContent)
        editNoteTitle = findViewById(R.id.editNoteTitle)
        editNoteContent = findViewById(R.id.editNoteContent)
        radioSqlite = findViewById(R.id.radioSqlite)
        radioJson = findViewById(R.id.radioJson)
        textCurrentStorage = findViewById(R.id.textCurrentStorage)

        val toolbar: MaterialToolbar = findViewById(R.id.editorToolbar)
        toolbar.setNavigationOnClickListener { finish() }

        editingNoteId = intent.getStringExtra(EXTRA_NOTE_ID)
        if (editingNoteId != null) {
            toolbar.setTitle(R.string.editor_title_edit)
            toolbar.inflateMenu(R.menu.menu_editor)
            toolbar.setOnMenuItemClickListener { item ->
                when (item.itemId) {
                    R.id.action_delete -> {
                        confirmDelete()
                        true
                    }
                    else -> false
                }
            }
            if (!populateExistingNote(editingNoteId!!)) {
                Toast.makeText(this, R.string.msg_note_not_found, Toast.LENGTH_SHORT).show()
                finish()
                return
            }
        } else {
            toolbar.setTitle(R.string.editor_title_create)
            val defaultSourceName = intent.getStringExtra(EXTRA_DEFAULT_SOURCE)
            if (defaultSourceName == StorageSource.JSON.name) {
                radioJson.isChecked = true
            } else {
                radioSqlite.isChecked = true
            }
        }

        editNoteTitle.doAfterTextChanged { inputLayoutTitle.error = null }
        editNoteContent.doAfterTextChanged { inputLayoutContent.error = null }

        val buttonSave: MaterialButton = findViewById(R.id.buttonSave)
        buttonSave.setOnClickListener { saveNote() }
    }

    private fun populateExistingNote(noteId: String): Boolean {
        val storedNote = repository.getStoredNote(noteId) ?: return false
        editNoteTitle.setText(storedNote.note.title)
        editNoteContent.setText(storedNote.note.content)

        val badgeLabelRes = when (storedNote.badge) {
            StorageBadge.SQLITE -> R.string.badge_sqlite
            StorageBadge.JSON -> R.string.badge_json
            StorageBadge.BOTH -> R.string.badge_both
        }
        textCurrentStorage.visibility = View.VISIBLE
        textCurrentStorage.text = getString(
            R.string.current_storage_format,
            getString(badgeLabelRes)
        )

        when (storedNote.badge) {
            StorageBadge.JSON -> radioJson.isChecked = true
            StorageBadge.SQLITE, StorageBadge.BOTH -> radioSqlite.isChecked = true
        }
        return true
    }

    private fun saveNote() {
        val title = editNoteTitle.text?.toString()?.trim().orEmpty()
        val content = editNoteContent.text?.toString()?.trim().orEmpty()

        var isValid = true
        if (title.isBlank()) {
            inputLayoutTitle.error = getString(R.string.error_title_required)
            isValid = false
        }
        if (content.isBlank()) {
            inputLayoutContent.error = getString(R.string.error_content_required)
            isValid = false
        }
        if (!isValid) {
            Toast.makeText(this, R.string.error_empty_note, Toast.LENGTH_SHORT).show()
            return
        }

        val targetSource = if (radioJson.isChecked) StorageSource.JSON else StorageSource.SQLITE
        val note = Note(
            id = editingNoteId ?: UUID.randomUUID().toString(),
            title = title,
            content = content,
            updatedAt = System.currentTimeMillis()
        )
        repository.save(note, targetSource)

        val resultAction = when (targetSource) {
            StorageSource.SQLITE -> RESULT_SAVED_SQLITE
            StorageSource.JSON -> RESULT_SAVED_JSON
        }
        setResult(
            RESULT_OK,
            Intent().putExtra(EXTRA_RESULT_ACTION, resultAction)
        )
        finish()
    }

    private fun confirmDelete() {
        val noteId = editingNoteId ?: return
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.dialog_delete_title)
            .setMessage(R.string.dialog_delete_message)
            .setNegativeButton(R.string.dialog_cancel, null)
            .setPositiveButton(R.string.dialog_delete_confirm) { _, _ ->
                repository.deleteEverywhere(noteId)
                setResult(
                    RESULT_OK,
                    Intent().putExtra(EXTRA_RESULT_ACTION, RESULT_DELETED)
                )
                finish()
            }
            .show()
    }

    companion object {
        const val EXTRA_NOTE_ID = "extra_note_id"
        const val EXTRA_DEFAULT_SOURCE = "extra_default_source"
        const val EXTRA_RESULT_ACTION = "extra_result_action"
        const val RESULT_SAVED_SQLITE = "saved_sqlite"
        const val RESULT_SAVED_JSON = "saved_json"
        const val RESULT_DELETED = "deleted"
    }
}
