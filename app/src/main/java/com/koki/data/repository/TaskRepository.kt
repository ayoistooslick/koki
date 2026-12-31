package com.koki.data.repository

import com.koki.data.local.STATUS_COMPLETED
import com.koki.data.local.STATUS_DISMISSED
import com.koki.data.local.Task
import com.koki.data.local.TaskDao
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TaskRepository @Inject constructor(private val dao: TaskDao) {
    fun observeActive(): Flow<List<Task>> = dao.observeActive()
    fun observeHistory(): Flow<List<Task>> = dao.observeHistory()
    fun observeAll(): Flow<List<Task>> = dao.observeAll()
    fun observeTask(id: Long): Flow<Task?> = dao.observeById(id)

    suspend fun get(id: Long): Task? = dao.getById(id)
    suspend fun add(task: Task): Long = dao.insert(task)
    suspend fun update(task: Task) = dao.update(task)
    suspend fun deleteById(id: Long) = dao.deleteById(id)
    suspend fun pending(): List<Task> = dao.getPending()
    suspend fun all(): List<Task> = dao.getAll()
    suspend fun deleteAll() = dao.deleteAll()
    suspend fun insertAll(tasks: List<Task>): List<Long> = dao.insertAll(tasks)

    suspend fun completeAtomic(id: Long, now: Long): Boolean =
        dao.transitionFromPending(id, STATUS_COMPLETED, now, now) > 0

    suspend fun dismissAtomic(id: Long, now: Long): Boolean =
        dao.transitionFromPending(id, STATUS_DISMISSED, now, now) > 0

    suspend fun snoozeAtomic(id: Long, dueAt: Long, now: Long): Boolean =
        dao.snooze(id, dueAt, dueAt, now) > 0
}
