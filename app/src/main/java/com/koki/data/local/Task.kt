package com.koki.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tasks")
data class Task(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val notes: String = "",
    val category: String = "",
    val dueAt: Long,
    val recurrence: String = "NONE", // NONE, DAILY, WEEKLY, MONTHLY, CUSTOM
    val recurrenceInterval: Int = 1,
    val reminderMinutes: String = "0", // comma separated minutes before due
    val status: String = "PENDING", // PENDING, COMPLETED, POSTPONED, MISSED
    val snoozedUntil: Long = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val completedAt: Long = 0
)
