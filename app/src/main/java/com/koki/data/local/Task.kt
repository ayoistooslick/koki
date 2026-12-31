package com.koki.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

const val STATUS_PENDING = "PENDING"
const val STATUS_COMPLETED = "COMPLETED"
const val STATUS_DISMISSED = "DISMISSED"

const val RECURRENCE_NONE = "NONE"
const val RECURRENCE_DAILY = "DAILY"
const val RECURRENCE_WEEKLY = "WEEKLY"
const val RECURRENCE_MONTHLY = "MONTHLY"

val TASK_CATEGORIES = listOf("General", "Personal", "Work", "Study", "Health", "Errand")
val TASK_RECURRENCES = listOf(RECURRENCE_NONE, RECURRENCE_DAILY, RECURRENCE_WEEKLY, RECURRENCE_MONTHLY)
val SNOOZE_OPTIONS = listOf(5, 10, 15, 30, 60)
val REMINDER_PRESETS = listOf(0, 5, 10, 15, 30, 60, 120, 1440)

@Entity(tableName = "tasks")
data class Task(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val notes: String = "",
    val category: String = "General",
    val dueAt: Long,
    val recurrence: String = RECURRENCE_NONE,
    val recurrenceInterval: Int = 1,
    /** Comma separated list of minutes before due time. 0 means at the due time. */
    val reminderMinutes: String = "0",
    val snoozeMinutes: Int = 10,
    val status: String = STATUS_PENDING,
    val snoozedUntil: Long = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val completedAt: Long = 0
)
