package io.github.alihabibian.taskchin.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks ORDER BY completed ASC, dueDate IS NULL, dueDate, dueTime, priority DESC, createdAt DESC")
    fun observeAll(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE id = :id LIMIT 1")
    suspend fun findById(id: String): TaskEntity?

    @Query("SELECT * FROM tasks WHERE parentId = :parentId ORDER BY createdAt, id")
    suspend fun findChildren(parentId: String): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE generatedFromId = :taskId LIMIT 1")
    suspend fun findGeneratedOccurrence(taskId: String): TaskEntity?

    @Query("SELECT * FROM tasks WHERE reminderEnabled = 1 AND completed = 0 AND parentId IS NULL")
    suspend fun findReminderTasks(): List<TaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(task: TaskEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(tasks: List<TaskEntity>)

    @Query("UPDATE tasks SET reminderScheduled = :scheduled WHERE id = :id")
    suspend fun setReminderScheduled(id: String, scheduled: Boolean)

    @Query("UPDATE tasks SET listId = :inboxId WHERE listId = :deletedListId")
    suspend fun moveToInbox(deletedListId: String, inboxId: String)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM tasks WHERE parentId = :parentId")
    suspend fun deleteChildren(parentId: String)
}
