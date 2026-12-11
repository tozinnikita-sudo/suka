package com.studywidget.app.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.studywidget.app.R
import com.studywidget.app.model.Lesson

class LessonAdapter(
    private val onEdit: (Lesson) -> Unit,
    private val onDelete: (Lesson) -> Unit
) : RecyclerView.Adapter<LessonAdapter.LessonViewHolder>() {

    private val items = mutableListOf<Lesson>()

    fun submitList(newItems: List<Lesson>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): LessonViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_lesson_editor, parent, false)
        return LessonViewHolder(view)
    }

    override fun onBindViewHolder(holder: LessonViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class LessonViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvTitle: TextView = itemView.findViewById(R.id.tvEditorTitle)
        private val tvTime: TextView = itemView.findViewById(R.id.tvEditorTime)
        private val btnDelete: ImageButton = itemView.findViewById(R.id.btnDeleteLesson)

        fun bind(lesson: Lesson) {
            tvTitle.text = lesson.displayTitle()
            tvTime.text = lesson.timeRange()
            itemView.setOnClickListener { onEdit(lesson) }
            btnDelete.setOnClickListener { onDelete(lesson) }
        }
    }
}
