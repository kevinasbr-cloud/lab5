package com.example.lab5

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.lab5.data.StorageBadge
import com.example.lab5.data.StoredNote
import java.text.DateFormat
import java.util.Date

class NoteAdapter(
    private val onNoteClick: (StoredNote) -> Unit
) : ListAdapter<StoredNote, NoteAdapter.NoteViewHolder>(DiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): NoteViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_note, parent, false)
        return NoteViewHolder(view, onNoteClick)
    }

    override fun onBindViewHolder(holder: NoteViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class NoteViewHolder(
        itemView: View,
        private val onNoteClick: (StoredNote) -> Unit
    ) : RecyclerView.ViewHolder(itemView) {

        private val titleText: TextView = itemView.findViewById(R.id.textNoteTitle)
        private val previewText: TextView = itemView.findViewById(R.id.textNotePreview)
        private val updatedText: TextView = itemView.findViewById(R.id.textNoteUpdated)
        private val badgeText: TextView = itemView.findViewById(R.id.textStorageBadge)

        fun bind(item: StoredNote) {
            val context = itemView.context
            titleText.text = item.note.title
            previewText.text = item.note.content

            val formattedDate = DateFormat.getDateTimeInstance(
                DateFormat.MEDIUM,
                DateFormat.SHORT
            ).format(Date(item.note.updatedAt))
            updatedText.text = context.getString(R.string.note_updated_format, formattedDate)

            val (labelRes, bgColorRes, textColorRes) = when (item.badge) {
                StorageBadge.SQLITE -> Triple(
                    R.string.badge_sqlite,
                    R.color.badge_sqlite_bg,
                    R.color.badge_sqlite_text
                )
                StorageBadge.JSON -> Triple(
                    R.string.badge_json,
                    R.color.badge_json_bg,
                    R.color.badge_json_text
                )
                StorageBadge.BOTH -> Triple(
                    R.string.badge_both,
                    R.color.badge_both_bg,
                    R.color.badge_both_text
                )
            }

            badgeText.setText(labelRes)
            badgeText.setBackgroundResource(R.drawable.bg_storage_badge)
            badgeText.backgroundTintList = ColorStateList.valueOf(
                ContextCompat.getColor(context, bgColorRes)
            )
            badgeText.setTextColor(ContextCompat.getColor(context, textColorRes))

            itemView.setOnClickListener { onNoteClick(item) }
        }
    }

    private object DiffCallback : DiffUtil.ItemCallback<StoredNote>() {
        override fun areItemsTheSame(oldItem: StoredNote, newItem: StoredNote): Boolean =
            oldItem.note.id == newItem.note.id

        override fun areContentsTheSame(oldItem: StoredNote, newItem: StoredNote): Boolean =
            oldItem == newItem
    }
}
