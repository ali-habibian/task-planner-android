package io.github.alihabibian.taskchin.data

import androidx.room.withTransaction
import io.github.alihabibian.taskchin.domain.RecurrenceDates
import io.github.alihabibian.taskchin.domain.TaskRecurrence
import java.util.UUID
import kotlinx.coroutines.flow.Flow

data class TaskCompletionResult(
    val task: TaskEntity,
    val nextOccurrence: TaskEntity? = null,
)

class TaskRepository(private val database: AppDatabase) {
    private val taskDao = database.taskDao()
    private val listDao = database.taskListDao()

    val tasks: Flow<List<TaskEntity>> = taskDao.observeAll()
    val lists: Flow<List<TaskListEntity>> = listDao.observeAll()

    suspend fun ensureInbox() {
        listDao.insertIfMissing(TaskListEntity(id = TaskListEntity.INBOX_ID, name = "Inbox", sortOrder = 0))
    }

    suspend fun saveTask(task: TaskEntity, subtasks: List<TaskEntity>) {
        database.withTransaction {
            val previousChildren = taskDao.findChildren(task.id)
            val retainedIds = subtasks.map { it.id }.toSet()
            previousChildren.filterNot { it.id in retainedIds }.forEach { taskDao.deleteById(it.id) }
            taskDao.upsert(task)
            if (subtasks.isNotEmpty()) taskDao.upsertAll(subtasks)
        }
    }

    suspend fun deleteTask(id: String) {
        database.withTransaction {
            taskDao.deleteChildren(id)
            taskDao.deleteById(id)
        }
    }

    suspend fun setCompleted(id: String, completed: Boolean): TaskCompletionResult? = database.withTransaction {
        val current = taskDao.findById(id) ?: return@withTransaction null
        if (current.completed == completed) return@withTransaction null

        val completedAt = if (completed) System.currentTimeMillis() else null
        val updated = current.copy(
            completed = completed,
            completedAt = completedAt,
            reminderScheduled = false,
        )
        taskDao.upsert(updated)

        val children = taskDao.findChildren(id)
        if (children.isNotEmpty() && completed) {
            taskDao.upsertAll(children.map { it.copy(completed = true, completedAt = completedAt, reminderScheduled = false) })
        }

        val recurrence = TaskRecurrence.fromStorage(current.recurrence)
        val date = current.localDate()
        val next = if (completed && current.parentId == null && recurrence != null && date != null) {
            taskDao.findGeneratedOccurrence(current.id) ?: run {
                val nextId = UUID.randomUUID().toString()
                val nextDate = RecurrenceDates.next(
                    date = date,
                    recurrence = recurrence,
                    calendar = current.recurrenceCalendar ?: RecurrenceDates.GREGORIAN,
                    anchorDay = current.recurrenceAnchorDay,
                )
                val nextTask = current.copy(
                    id = nextId,
                    dueDate = nextDate.toString(),
                    completed = false,
                    completedAt = null,
                    generatedFromId = current.id,
                    reminderScheduled = false,
                    createdAt = System.currentTimeMillis(),
                )
                taskDao.upsert(nextTask)
                val nextChildren = children.map { child ->
                    child.copy(
                        id = UUID.randomUUID().toString(),
                        parentId = nextId,
                        listId = nextTask.listId,
                        completed = false,
                        completedAt = null,
                        reminderEnabled = false,
                        reminderScheduled = false,
                        createdAt = System.currentTimeMillis(),
                    )
                }
                if (nextChildren.isNotEmpty()) taskDao.upsertAll(nextChildren)
                nextTask
            }
        } else null

        TaskCompletionResult(task = updated, nextOccurrence = next)
    }

    suspend fun reminderTasks(): List<TaskEntity> = taskDao.findReminderTasks()

    suspend fun setReminderScheduled(id: String, scheduled: Boolean) {
        taskDao.setReminderScheduled(id, scheduled)
    }

    suspend fun saveList(list: TaskListEntity) = listDao.upsert(list)

    suspend fun renameList(list: TaskListEntity, name: String) = listDao.upsert(list.copy(name = name))

    suspend fun deleteList(id: String) {
        if (id == TaskListEntity.INBOX_ID) return
        database.withTransaction {
            taskDao.moveToInbox(id, TaskListEntity.INBOX_ID)
            listDao.deleteById(id)
        }
    }
}
