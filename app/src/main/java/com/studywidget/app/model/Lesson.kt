package com.studywidget.app.model

import java.util.UUID

data class Lesson(
    val id: String = UUID.randomUUID().toString(),
    val number: Int,
    val subject: String,
    val startTime: String,
    val endTime: String
) {
    fun startMinutes(): Int = parseMinutes(startTime)
    fun endMinutes(): Int = parseMinutes(endTime)
    fun timeRange(): String = "$startTime-$endTime"
    fun displayTitle(): String = "$number. $subject"

    companion object {
        fun parseMinutes(hhMm: String): Int {
            val parts = hhMm.trim().split(":")
            if (parts.size != 2) return 0
            val h = parts[0].toIntOrNull() ?: 0
            val m = parts[1].toIntOrNull() ?: 0
            return h * 60 + m
        }
    }
}
