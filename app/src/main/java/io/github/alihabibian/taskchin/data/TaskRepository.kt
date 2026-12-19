package io.github.alihabibian.taskchin.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow

class TaskRepository(private val database: AppDatabase) {
    private val taskDao = database.taskDao()
    private val listDao = database.taskListDao()

    val tasks: Flow<List<TaskEntity>> = taskDao.observeAll()
    val lists: Flow<List<TaskListEntity>> = listDao.observeAll()

    suspend fun ensureInbox() {
        listDao.insertIfMissing(TaskListEntity(id = TaskListEntity.INBOX_ID, name = "Inbox", sortOrder = 0))
    }

    suspend fun saveTask(task: TaskEntity) = taskDao.upsert(task)

    suspend fun deleteTask(id: String) = taskDao.deleteById(id)

    suspend fun toggleCompleted(task: TaskEntity) = taskDao.setCompleted(task.id, !task.completed)

    suspend fun saveList(list: TaskListEntity) = listDao.upsert(list)

    suspend fun deleteList(id: String) {
        if (id == TaskListEntity.INBOX_ID) return
        database.withTransaction {
            taskDao.moveToInbox(id, TaskListEntity.INBOX_ID)
            listDao.deleteById(id)
        }
    }
}
