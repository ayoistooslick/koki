package com.koki.data.repository

import com.koki.data.local.Task
import com.koki.data.local.TaskDao
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TaskRepository @Inject constructor(private val dao: TaskDao) {
    fun observeAll(): Flow<List<Task>> = dao.observeAll()
    fun observeByStatus(status: String): Flow<List<Task>> = dao.observeByStatus(status)
    suspend fun get(id: Long): Task? = dao.getById(id)
    suspend fun add(task: Task): Long = dao.insert(task)
    suspend fun update(task: Task) = dao.update(task)
    suspend fun delete(task: Task) = dao.delete(task)
    suspend fun deleteById(id: Long) = dao.deleteById(id)
    suspend fun pending(): List<Task> = dao.getPending()
    suspend fun all(): List<Task> = dao.getAll()
}
