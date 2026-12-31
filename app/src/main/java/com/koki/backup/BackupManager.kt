package com.koki.backup

import android.content.Context
import android.net.Uri
import com.koki.data.local.RECURRENCE_NONE
import com.koki.data.local.SNOOZE_OPTIONS
import com.koki.data.local.STATUS_COMPLETED
import com.koki.data.local.STATUS_DISMISSED
import com.koki.data.local.STATUS_PENDING
import com.koki.data.local.TASK_CATEGORIES
import com.koki.data.local.TASK_RECURRENCES
import com.koki.data.local.Task
import com.koki.data.repository.TaskRepository
import com.koki.domain.ReminderPlanner
import com.koki.service.ReminderNotifier
import com.koki.service.ReminderScheduler
import com.koki.widget.WidgetUpdater
import dagger.hilt.android.qualifiers.ApplicationContext
import org.json.JSONArray
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

class BackupException(message: String) : Exception(message)

/** Pure JSON codec for backup files. */
object BackupCodec {
    const val FORMAT_VERSION = 1

    fun serialize(tasks: List<Task>, exportedAt: Long = System.currentTimeMillis()): String {
        val root = JSONObject()
        root.put("app", "Koki")
        root.put("format", FORMAT_VERSION)
        root.put("exportedAt", exportedAt)
        val arr = JSONArray()
        tasks.forEach { t ->
            arr.put(
                JSONObject().apply {
                    put("title", t.title)
                    put("notes", t.notes)
                    put("category", t.category)
                    put("dueAt", t.dueAt)
                    put("recurrence", t.recurrence)
                    put("recurrenceInterval", t.recurrenceInterval)
                    put("reminderMinutes", t.reminderMinutes)
                    put("snoozeMinutes", t.snoozeMinutes)
                    put("status", t.status)
                    put("snoozedUntil", t.snoozedUntil)
                    put("createdAt", t.createdAt)
                    put("updatedAt", t.updatedAt)
                    put("completedAt", t.completedAt)
                }
            )
        }
        root.put("tasks", arr)
        return root.toString(2)
    }

    fun parse(json: String, now: Long = System.currentTimeMillis()): List<Task> {
        val root = try {
            JSONObject(json)
        } catch (_: Exception) {
            throw BackupException("This file is not a valid Koki backup.")
        }
        val arr = root.optJSONArray("tasks") ?: throw BackupException("This file is not a Koki backup.")
        val result = ArrayList<Task>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val title = o.optString("title", "").trim().take(200)
            val dueAt = o.optLong("dueAt", 0L)
            if (title.isBlank() || dueAt <= 0L) continue
            val rawStatus = o.optString("status", STATUS_PENDING)
            val status = if (rawStatus in setOf(STATUS_PENDING, STATUS_COMPLETED, STATUS_DISMISSED)) rawStatus else STATUS_PENDING
            val rawRecurrence = o.optString("recurrence", RECURRENCE_NONE)
            val recurrence = if (rawRecurrence in TASK_RECURRENCES) rawRecurrence else RECURRENCE_NONE
            val rawCategory = o.optString("category", "General")
            val category = if (rawCategory in TASK_CATEGORIES) rawCategory else "General"
            val reminderMinutes = ReminderPlanner.encodeOffsets(
                ReminderPlanner.parseOffsets(o.optString("reminderMinutes", "0"))
            )
            val createdAt = o.optLong("createdAt", now).takeIf { it > 0 } ?: now
            val completedAt = o.optLong("completedAt", if (status == STATUS_PENDING) 0L else now)
            result.add(
                Task(
                    title = title,
                    notes = o.optString("notes", "").take(4000),
                    category = category,
                    dueAt = dueAt,
                    recurrence = recurrence,
                    recurrenceInterval = o.optInt("recurrenceInterval", 1).coerceIn(1, 3650),
                    reminderMinutes = reminderMinutes,
                    snoozeMinutes = o.optInt("snoozeMinutes", 10).coerceIn(1, 24 * 60),
                    status = status,
                    snoozedUntil = o.optLong("snoozedUntil", 0L),
                    createdAt = createdAt,
                    updatedAt = now,
                    completedAt = if (status == STATUS_PENDING) 0L else completedAt
                )
            )
        }
        if (result.isEmpty() && arr.length() > 0) {
            throw BackupException("No valid tasks were found in this backup.")
        }
        return result
    }
}

@Singleton
class BackupManager @Inject constructor(
    @ApplicationContext private val ctx: Context,
    private val repo: TaskRepository,
    private val scheduler: ReminderScheduler,
    private val notifier: ReminderNotifier,
    private val widget: WidgetUpdater
) {
    /** Writes every task (pending and history) to the user-selected file. */
    suspend fun exportTo(uri: Uri): Int {
        val tasks = repo.all()
        val json = BackupCodec.serialize(tasks)
        val out = ctx.contentResolver.openOutputStream(uri)
            ?: throw BackupException("Koki could not open the selected file for writing.")
        out.use { it.write(json.toByteArray(Charsets.UTF_8)) }
        return tasks.size
    }

    /**
     * Restores tasks from a backup file. With [replace] the current tasks are
     * removed first. Alarms and notifications are rebuilt from the restored data.
     */
    suspend fun restoreFrom(uri: Uri, replace: Boolean = true, now: Long = System.currentTimeMillis()): Int {
        val text = ctx.contentResolver.openInputStream(uri)
            ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
            ?: throw BackupException("Koki could not read the selected file.")
        val parsed = BackupCodec.parse(text, now)

        repo.all().forEach {
            scheduler.cancel(it.id)
            notifier.cancelForTask(it.id)
        }
        if (replace) {
            repo.deleteAll()
            notifier.cancelAll()
        }
        var restored = 0
        parsed.forEach { task ->
            val id = repo.add(task)
            repo.get(id)?.let { saved ->
                if (saved.status == STATUS_PENDING) scheduler.schedule(saved)
            }
            restored++
        }
        widget.update()
        return restored
    }
}
