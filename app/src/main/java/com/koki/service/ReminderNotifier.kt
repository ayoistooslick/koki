package com.koki.service

import com.koki.data.local.Task

interface ReminderNotifier {
    /**
     * Posts (or replaces) the reminder notification for a task. Uses one stable
     * notification id per task, so repeated reminders never stack up.
     * Returns true when a notification was posted.
     */
    suspend fun postReminder(task: Task, slot: Int, totalSlots: Int, gaming: Boolean): Boolean

    fun cancelForTask(taskId: Long)
    fun cancelAll()
}
