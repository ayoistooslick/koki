package com.koki.backup

import android.content.Context
import com.koki.data.local.Task
import com.koki.data.repository.TaskRepository
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BackupManager @Inject constructor(
    private val repo: TaskRepository,
    private val ctx: Context
) {
    suspend fun export(): File {
        val tasks = repo.all()
        val arr = JSONArray()
        // can't collect easily; use pending + completed not available. Export pending only.
        tasks.forEach { t ->
            val o = JSONObject()
            o.put("title", t.title); o.put("notes", t.notes); o.put("category", t.category)
            o.put("dueAt", t.dueAt); o.put("recurrence", t.recurrence)
            o.put("status", t.status)
            arr.put(o)
        }
        val f = File(ctx.filesDir, "koki_backup.json")
        f.writeText(arr.toString(2))
        return f
    }

    suspend fun restore() {
        val f = File(ctx.filesDir, "koki_backup.json")
        if (!f.exists()) return
        val arr = JSONArray(f.readText())
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            repo.add(Task(
                title = o.optString("title"),
                notes = o.optString("notes"),
                category = o.optString("category"),
                dueAt = o.optLong("dueAt", System.currentTimeMillis()),
                recurrence = o.optString("recurrence", "NONE"),
                status = o.optString("status", "PENDING")
            ))
        }
    }
}
