package com.studywidget.app.data

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.studywidget.app.model.Lesson
import java.util.Calendar

data class WidgetState(
    val badge: String,
    val title: String,
    val timeRange: String,
    val targetTimeMillis: Long?,
    val upcomingLessons: List<Lesson>,
    val rightHeader: String
)

class ScheduleRepository(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val gson = Gson()

    init {
        if (!prefs.getBoolean(KEY_INITIALIZED, false)) {
            seedDefaultSchedule()
            prefs.edit().putBoolean(KEY_INITIALIZED, true).apply()
        }
    }

    fun getLessonsForDay(dayOfWeek: Int): MutableList<Lesson> {
        val json = prefs.getString(dayKey(dayOfWeek), null) ?: return mutableListOf()
        val type = object : TypeToken<MutableList<Lesson>>() {}.type
        val list: MutableList<Lesson> = try {
            gson.fromJson(json, type) ?: mutableListOf()
        } catch (_: Exception) {
            mutableListOf()
        }
        return list.sortedBy { it.startMinutes() }.toMutableList()
    }

    fun saveLessonsForDay(dayOfWeek: Int, lessons: List<Lesson>) {
        val sorted = lessons.sortedBy { it.startMinutes() }
        prefs.edit().putString(dayKey(dayOfWeek), gson.toJson(sorted)).apply()
    }

    fun getWidgetState(now: Calendar = Calendar.getInstance()): WidgetState {
        val todayDow = now.get(Calendar.DAY_OF_WEEK)
        val todayLessons = getLessonsForDay(todayDow)
        val nowMillis = now.timeInMillis

        val currentLesson = todayLessons.firstOrNull { lesson ->
            val startMs = millisForToday(now, lesson.startMinutes())
            val endMs = millisForToday(now, lesson.endMinutes())
            nowMillis in startMs until endMs
        }

        if (currentLesson != null) {
            val endMs = millisForToday(now, currentLesson.endMinutes())
            val upcoming = todayLessons.filter { it.startMinutes() > currentLesson.startMinutes() }
            return WidgetState(
                badge = "СЕЙЧАС",
                title = currentLesson.displayTitle(),
                timeRange = currentLesson.timeRange(),
                targetTimeMillis = endMs,
                upcomingLessons = upcoming,
                rightHeader = "ДАЛЕЕ"
            )
        }

        val nextLesson = todayLessons.firstOrNull { lesson ->
            millisForToday(now, lesson.startMinutes()) > nowMillis
        }

        if (nextLesson != null) {
            val startMs = millisForToday(now, nextLesson.startMinutes())
            val hasStartedDay = todayLessons.any { millisForToday(now, it.endMinutes()) <= nowMillis }
            val upcoming = todayLessons.filter { it.startMinutes() >= nextLesson.startMinutes() }
            return WidgetState(
                badge = if (hasStartedDay) "ПЕРЕМЕНА" else "СКОРО",
                title = if (hasStartedDay) "Перемена" else nextLesson.displayTitle(),
                timeRange = "Далее: ${nextLesson.timeRange()}",
                targetTimeMillis = startMs,
                upcomingLessons = upcoming,
                rightHeader = "ДАЛЕЕ"
            )
        }

        val tomorrow = (now.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
        val tomorrowLessons = getLessonsForDay(tomorrow.get(Calendar.DAY_OF_WEEK))

        return WidgetState(
            badge = "ОТДЫХ",
            title = "Уроки окончены",
            timeRange = if (tomorrowLessons.isNotEmpty()) "Завтра: ${tomorrowLessons.size} ур." else "Нет уроков",
            targetTimeMillis = null,
            upcomingLessons = tomorrowLessons,
            rightHeader = "ЗАВТРА"
        )
    }

    private fun millisForToday(now: Calendar, totalMinutes: Int): Long {
        return (now.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, totalMinutes / 60)
            set(Calendar.MINUTE, totalMinutes % 60)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private fun dayKey(dayOfWeek: Int) = "day_$dayOfWeek"

    private fun seedDefaultSchedule() {
        val sampleWeekdays = listOf(
            Lesson(number = 1, subject = "Алгебра", startTime = "13:15", endTime = "14:00"),
            Lesson(number = 2, subject = "Русский язык", startTime = "14:10", endTime = "14:55"),
            Lesson(number = 3, subject = "Информатика", startTime = "15:05", endTime = "15:50"),
            Lesson(number = 4, subject = "Физика", startTime = "15:50", endTime = "16:35"),
            Lesson(number = 5, subject = "История", startTime = "16:45", endTime = "17:30"),
            Lesson(number = 6, subject = "Английский", startTime = "17:40", endTime = "18:25")
        )
        val days = listOf(
            Calendar.MONDAY,
            Calendar.TUESDAY,
            Calendar.WEDNESDAY,
            Calendar.THURSDAY,
            Calendar.FRIDAY
        )
        for (day in days) {
            saveLessonsForDay(day, sampleWeekdays)
        }
    }

    companion object {
        private const val PREFS_NAME = "study_glass_schedule"
        private const val KEY_INITIALIZED = "initialized"
    }
}
