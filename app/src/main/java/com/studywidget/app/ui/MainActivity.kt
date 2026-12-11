package com.studywidget.app.ui

import android.app.TimePickerDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.tabs.TabLayout
import com.studywidget.app.R
import com.studywidget.app.data.ScheduleRepository
import com.studywidget.app.model.Lesson
import com.studywidget.app.widget.StudyWidgetProvider
import java.util.Calendar
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var repository: ScheduleRepository
    private lateinit var adapter: LessonAdapter
    private lateinit var tvEmpty: TextView

    private val dayTabs = listOf(
        Calendar.MONDAY to "Пн",
        Calendar.TUESDAY to "Вт",
        Calendar.WEDNESDAY to "Ср",
        Calendar.THURSDAY to "Чт",
        Calendar.FRIDAY to "Пт",
        Calendar.SATURDAY to "Сб",
        Calendar.SUNDAY to "Вс"
    )

    private var selectedDayOfWeek: Int = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
    private var currentLessons: MutableList<Lesson> = mutableListOf()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        repository = ScheduleRepository(this)
        tvEmpty = findViewById(R.id.tvEmptyDay)

        val recyclerView = findViewById<RecyclerView>(R.id.rvLessons)
        adapter = LessonAdapter(
            onEdit = { lesson -> showLessonDialog(lesson) },
            onDelete = { lesson -> deleteLesson(lesson) }
        )
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter

        val tabLayout = findViewById<TabLayout>(R.id.tabDays)
        var initialTabIndex = 0
        dayTabs.forEachIndexed { index, (dow, label) ->
            tabLayout.addTab(tabLayout.newTab().setText(label))
            if (dow == selectedDayOfWeek) initialTabIndex = index
        }
        tabLayout.getTabAt(initialTabIndex)?.select()
        tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) {
                selectedDayOfWeek = dayTabs[tab.position].first
                loadSelectedDay()
            }
            override fun onTabUnselected(tab: TabLayout.Tab) = Unit
            override fun onTabReselected(tab: TabLayout.Tab) = Unit
        })

        findViewById<FloatingActionButton>(R.id.fabAddLesson).setOnClickListener {
            showLessonDialog(null)
        }

        findViewById<Button>(R.id.btnRefreshWidget).setOnClickListener {
            StudyWidgetProvider.updateAllWidgets(this)
            Toast.makeText(this, "Виджет обновлён", Toast.LENGTH_SHORT).show()
        }

        loadSelectedDay()
    }

    private fun loadSelectedDay() {
        currentLessons = repository.getLessonsForDay(selectedDayOfWeek)
        adapter.submitList(currentLessons)
        tvEmpty.visibility = if (currentLessons.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun deleteLesson(lesson: Lesson) {
        currentLessons.removeAll { it.id == lesson.id }
        repository.saveLessonsForDay(selectedDayOfWeek, currentLessons)
        loadSelectedDay()
        StudyWidgetProvider.updateAllWidgets(this)
    }

    private fun showLessonDialog(existing: Lesson?) {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_edit_lesson, null)
        val etNumber = dialogView.findViewById<EditText>(R.id.etLessonNumber)
        val etSubject = dialogView.findViewById<EditText>(R.id.etSubjectName)
        val btnStart = dialogView.findViewById<Button>(R.id.btnStartTime)
        val btnEnd = dialogView.findViewById<Button>(R.id.btnEndTime)

        var startTime = existing?.startTime ?: "08:30"
        var endTime = existing?.endTime ?: "09:15"

        etNumber.setText((existing?.number ?: (currentLessons.size + 1)).toString())
        etSubject.setText(existing?.subject ?: "")
        btnStart.text = "Начало: $startTime"
        btnEnd.text = "Конец: $endTime"

        btnStart.setOnClickListener {
            pickTime(startTime) { picked ->
                startTime = picked
                btnStart.text = "Начало: $startTime"
            }
        }

        btnEnd.setOnClickListener {
            pickTime(endTime) { picked ->
                endTime = picked
                btnEnd.text = "Конец: $endTime"
            }
        }

        AlertDialog.Builder(this)
            .setTitle(if (existing == null) "Новый урок" else "Редактировать урок")
            .setView(dialogView)
            .setPositiveButton("Сохранить") { _, _ ->
                val number = etNumber.text.toString().toIntOrNull() ?: (currentLessons.size + 1)
                val subject = etSubject.text.toString().trim()
                if (subject.isEmpty()) {
                    Toast.makeText(this, "Введите название предмета", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                if (Lesson.parseMinutes(endTime) <= Lesson.parseMinutes(startTime)) {
                    Toast.makeText(this, "Время окончания должно быть позже начала", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                val updated = Lesson(
                    id = existing?.id ?: java.util.UUID.randomUUID().toString(),
                    number = number,
                    subject = subject,
                    startTime = startTime,
                    endTime = endTime
                )

                currentLessons.removeAll { it.id == updated.id }
                currentLessons.add(updated)
                repository.saveLessonsForDay(selectedDayOfWeek, currentLessons)
                loadSelectedDay()
                StudyWidgetProvider.updateAllWidgets(this)
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun pickTime(current: String, onPicked: (String) -> Unit) {
        val total = Lesson.parseMinutes(current)
        TimePickerDialog(
            this,
            { _, hour, minute ->
                onPicked(String.format(Locale.US, "%02d:%02d", hour, minute))
            },
            total / 60,
            total % 60,
            true
        ).show()
    }
}
