package com.studywidget.app.widget

import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.studywidget.app.R
import com.studywidget.app.data.ScheduleRepository
import com.studywidget.app.model.Lesson

class LessonsWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        return LessonsRemoteViewsFactory(applicationContext)
    }
}

private class LessonsRemoteViewsFactory(
    private val context: Context
) : RemoteViewsService.RemoteViewsFactory {

    private var lessons: List<Lesson> = emptyList()

    override fun onCreate() {
        loadData()
    }

    override fun onDataSetChanged() {
        loadData()
    }

    private fun loadData() {
        val repo = ScheduleRepository(context)
        lessons = repo.getWidgetState().upcomingLessons
    }

    override fun onDestroy() {
        lessons = emptyList()
    }

    override fun getCount(): Int = lessons.size

    override fun getViewAt(position: Int): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_lesson_item)
        if (position in lessons.indices) {
            val lesson = lessons[position]
            views.setTextViewText(R.id.tvItemTitle, lesson.displayTitle())
            views.setTextViewText(R.id.tvItemTime, lesson.timeRange())
            views.setOnClickFillInIntent(R.id.itemRoot, Intent())
        }
        return views
    }

    override fun getLoadingView(): RemoteViews? = null
    override fun getViewTypeCount(): Int = 1
    override fun getItemId(position: Int): Long = position.toLong()
    override fun hasStableIds(): Boolean = true
}
