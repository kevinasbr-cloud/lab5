package com.example.lab5

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.lab5.data.NoteRepository
import com.example.lab5.data.StorageFilter
import com.example.lab5.data.StorageSource
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.chip.ChipGroup
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.snackbar.Snackbar

class MainActivity : AppCompatActivity() {

    private lateinit var repository: NoteRepository
    private lateinit var adapter: NoteAdapter
    private lateinit var recyclerNotes: RecyclerView
    private lateinit var emptyState: LinearLayout
    private lateinit var textEmptySubtitle: TextView
    private lateinit var rootView: View

    private var currentFilter: StorageFilter = StorageFilter.ALL

    private val editorLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode != RESULT_OK) return@registerForActivityResult
        loadNotes()
        val messageRes = when (result.data?.getStringExtra(NoteEditorActivity.EXTRA_RESULT_ACTION)) {
            NoteEditorActivity.RESULT_SAVED_SQLITE -> R.string.msg_note_saved_sqlite
            NoteEditorActivity.RESULT_SAVED_JSON -> R.string.msg_note_saved_json
            NoteEditorActivity.RESULT_DELETED -> R.string.msg_note_deleted
            else -> null
        }
        if (messageRes != null) {
            Snackbar.make(rootView, messageRes, Snackbar.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        rootView = findViewById(R.id.main)
        ViewCompat.setOnApplyWindowInsetsListener(rootView) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        repository = NoteRepository(this)
        recyclerNotes = findViewById(R.id.recyclerNotes)
        emptyState = findViewById(R.id.emptyState)
        textEmptySubtitle = findViewById(R.id.textEmptySubtitle)

        adapter = NoteAdapter { storedNote ->
            val intent = Intent(this, NoteEditorActivity::class.java).apply {
                putExtra(NoteEditorActivity.EXTRA_NOTE_ID, storedNote.note.id)
            }
            editorLauncher.launch(intent)
        }
        recyclerNotes.adapter = adapter

        val toolbar: MaterialToolbar = findViewById(R.id.toolbar)
        toolbar.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.action_sync -> {
                    performSync()
                    true
                }
                else -> false
            }
        }

        val chipGroupFilter: ChipGroup = findViewById(R.id.chipGroupFilter)
        chipGroupFilter.setOnCheckedStateChangeListener { _, checkedIds ->
            currentFilter = when (checkedIds.firstOrNull()) {
                R.id.chipFilterSqlite -> StorageFilter.SQLITE
                R.id.chipFilterJson -> StorageFilter.JSON
                else -> StorageFilter.ALL
            }
            loadNotes()
        }

        val fabAddNote: FloatingActionButton = findViewById(R.id.fabAddNote)
        fabAddNote.setOnClickListener {
            val defaultSource = when (currentFilter) {
                StorageFilter.JSON -> StorageSource.JSON
                StorageFilter.ALL, StorageFilter.SQLITE -> StorageSource.SQLITE
            }
            val intent = Intent(this, NoteEditorActivity::class.java).apply {
                putExtra(NoteEditorActivity.EXTRA_DEFAULT_SOURCE, defaultSource.name)
            }
            editorLauncher.launch(intent)
        }

        loadNotes()
    }

    override fun onResume() {
        super.onResume()
        loadNotes()
    }

    private fun loadNotes() {
        val notes = repository.getMergedNotes(currentFilter)
        adapter.submitList(notes)
        val isEmpty = notes.isEmpty()
        recyclerNotes.visibility = if (isEmpty) View.GONE else View.VISIBLE
        emptyState.visibility = if (isEmpty) View.VISIBLE else View.GONE
        textEmptySubtitle.setText(
            if (currentFilter == StorageFilter.ALL) {
                R.string.empty_notes_subtitle
            } else {
                R.string.empty_filter_subtitle
            }
        )
    }

    private fun performSync() {
        val result = repository.sync()
        loadNotes()
        val message = if (!result.hasChanges) {
            getString(R.string.msg_sync_already_synced, result.totalNotes)
        } else {
            getString(
                R.string.msg_sync_summary_detail,
                result.totalNotes,
                result.addedToSqlite,
                result.updatedInSqlite,
                result.addedToJson,
                result.updatedInJson
            )
        }
        Snackbar.make(rootView, message, Snackbar.LENGTH_LONG).show()
    }
}
