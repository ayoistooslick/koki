package com.koki.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks WHERE status = 'PENDING' ORDER BY dueAt ASC")
    fun observeActive(): Flow<List<Task>>

    @Query("SELECT * FROM tasks WHERE status != 'PENDING' ORDER BY CASE WHEN completedAt > 0 THEN completedAt ELSE updatedAt END DESC")
    fun observeHistory(): Flow<List<Task>>

    @Query("SELECT * FROM tasks ORDER BY dueAt ASC")
    fun observeAll(): Flow<List<Task>>

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun getById(id: Long): Task?

    @Query("SELECT * FROM tasks WHERE id = :id")
    fun observeById(id: Long): Flow<Task?>

    @Insert
    suspend fun insert(task: Task): Long

    @Update
    suspend fun update(task: Task)

    @Insert
    suspend fun insertAll(tasks: List<Task>): List<Long>

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT * FROM tasks WHERE status = 'PENDING' ORDER BY dueAt ASC")
    suspend fun getPending(): List<Task>

    @Query("SELECT * FROM tasks")
    suspend fun getAll(): List<Task>

    @Query("DELETE FROM tasks")
    suspend fun deleteAll()

    /**
     * Moves a pending task to a terminal state. Returns the number of changed rows.
     * Returns 0 when the task is already completed or dismissed, which makes
     * duplicate completion impossible even when several callers race.
     */
    @Query("UPDATE tasks SET status = :status, updatedAt = :updatedAt, completedAt = :completedAt WHERE id = :id AND status = 'PENDING'")
    suspend fun transitionFromPending(id: Long, status: String, updatedAt: Long, completedAt: Long): Int

    /** Snoozes a pending task. Returns 0 when the task is no longer pending. */
    @Query("UPDATE tasks SET dueAt = :dueAt, snoozedUntil = :snoozedUntil, updatedAt = :updatedAt WHERE id = :id AND status = 'PENDING'")
    suspend fun snooze(id: Long, dueAt: Long, snoozedUntil: Long, updatedAt: Long): Int
}
