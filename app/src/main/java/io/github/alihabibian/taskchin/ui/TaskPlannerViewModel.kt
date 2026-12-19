package io.github.alihabibian.taskchin.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.alihabibian.taskchin.data.AppDatabase
import io.github.alihabibian.taskchin.data.AppPreferences
import io.github.alihabibian.taskchin.data.TaskEntity
import io.github.alihabibian.taskchin.data.TaskListEntity
import io.github.alihabibian.taskchin.data.TaskRepository
import io.github.alihabibian.taskchin.domain.JalaliDate
import io.github.alihabibian.taskchin.domain.RecurrenceDates
import io.github.alihabibian.taskchin.domain.TaskRecurrence
import io.github.alihabibian.taskchin.notification.ReminderScheduleResult
import io.github.alihabibian.taskchin.notification.ReminderScheduler
import java.time.LocalDate
import java.time.LocalTime
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TaskSubtaskDraft(
    val id: String? = null,
    val title: String,
    val completed: Boolean = false,
)

data class TaskPlannerUiState(
    val tasks: List<TaskEntity> = emptyList(),
    val lists: List<TaskListEntity> = emptyList(),
    val language: String = "system",
)

class TaskPlannerViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = TaskRepository(AppDatabase.get(application))
    private val preferences = AppPreferences(application)
    private val reminderScheduler = ReminderScheduler(application)

    val uiState: StateFlow<TaskPlannerUiState> = combine(
        repository.tasks,
        repository.lists,
        preferences.language,
    ) { tasks, lists, language ->
        TaskPlannerUiState(tasks = tasks, lists = lists, language = language)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TaskPlannerUiState())

    init {
        viewModelScope.launch {
            repository.ensureInbox()
            rescheduleReminders()
        }
    }

    fun saveTask(
        existing: TaskEntity?,
        title: String,
        notes: String,
        listId: String,
        dueDate: LocalDate?,
        dueTime: LocalTime?,
        priority: Int,
        recurrence: String?,
        reminderEnabled: Boolean,
        subtasks: List<TaskSubtaskDraft>,
    ) {
        val trimmedTitle = title.trim()
        if (trimmedTitle.isEmpty()) return

        viewModelScope.launch {
            val id = existing?.id ?: UUID.randomUUID().toString()
            val language = activeLanguage()
            val unchangedSchedule = existing != null &&
                existing.recurrence == recurrence &&
                existing.dueDate == dueDate?.toString()
            val recurrenceCalendar = when {
                recurrence == null -> null
                unchangedSchedule && existing?.recurrenceCalendar != null -> existing?.recurrenceCalendar
                language == "fa" -> RecurrenceDates.JALALI
                else -> RecurrenceDates.GREGORIAN
            }
            val recurrenceAnchorDay = when {
                recurrence != TaskRecurrence.MONTHLY.storageKey || dueDate == null -> null
                unchangedSchedule && existing?.recurrenceAnchorDay != null -> existing?.recurrenceAnchorDay
                language == "fa" -> JalaliDate.fromGregorian(dueDate).day
                else -> dueDate.dayOfMonth
            }
            val task = TaskEntity(
                id = id,
                title = trimmedTitle,
                notes = notes.trim(),
                listId = listId,
                parentId = existing?.parentId,
                dueDate = dueDate?.toString(),
                dueTime = dueTime?.toString(),
                priority = priority,
                completed = existing?.completed ?: false,
                completedAt = existing?.completedAt,
                recurrence = recurrence,
                recurrenceCalendar = recurrenceCalendar,
                recurrenceAnchorDay = recurrenceAnchorDay,
                seriesId = if (recurrence != null) existing?.seriesId ?: existing?.id ?: id else existing?.seriesId,
                generatedFromId = existing?.generatedFromId,
                reminderEnabled = reminderEnabled && dueDate != null && dueTime != null,
                reminderScheduled = false,
                createdAt = existing?.createdAt ?: System.currentTimeMillis(),
            )
            val oldChildren = uiState.value.tasks.filter { it.parentId == id }.associateBy { it.id }
            val childEntities = subtasks.mapNotNull { draft ->
                val childTitle = draft.title.trim()
                if (childTitle.isEmpty()) return@mapNotNull null
                val childId = draft.id ?: UUID.randomUUID().toString()
                val oldChild = oldChildren[childId]
                TaskEntity(
                    id = childId,
                    title = childTitle,
                    listId = listId,
                    parentId = id,
                    priority = TaskEntity.PRIORITY_NORMAL,
                    completed = draft.completed,
                    completedAt = if (draft.completed) oldChild?.completedAt ?: System.currentTimeMillis() else null,
                    createdAt = oldChild?.createdAt ?: System.currentTimeMillis(),
                )
            }

            reminderScheduler.cancel(id)
            repository.saveTask(task, childEntities)
            updateReminderStatus(task)
        }
    }

    fun toggleCompleted(task: TaskEntity) {
        viewModelScope.launch {
            val result = repository.setCompleted(task.id, completed = !task.completed) ?: return@launch
            reminderScheduler.cancel(task.id)
            repository.setReminderScheduled(task.id, false)
            if (!result.task.completed && result.task.reminderEnabled) updateReminderStatus(result.task)
            result.nextOccurrence?.let { updateReminderStatus(it) }
        }
    }

    fun deleteTask(task: TaskEntity) {
        viewModelScope.launch {
            reminderScheduler.cancel(task.id)
            repository.deleteTask(task.id)
        }
    }

    fun addList(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            repository.saveList(
                TaskListEntity(
                    name = trimmed,
                    sortOrder = uiState.value.lists.size,
                ),
            )
        }
    }

    fun renameList(list: TaskListEntity, name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty() || list.id == TaskListEntity.INBOX_ID) return
        viewModelScope.launch { repository.renameList(list, trimmed) }
    }

    fun deleteList(list: TaskListEntity) {
        viewModelScope.launch { repository.deleteList(list.id) }
    }

    fun setLanguage(language: String) {
        viewModelScope.launch {
            preferences.setLanguage(language)
            rescheduleReminders()
        }
    }

    fun refreshReminderScheduling() {
        viewModelScope.launch { rescheduleReminders() }
    }

    private suspend fun rescheduleReminders() {
        for (task in repository.reminderTasks()) updateReminderStatus(task)
    }

    private suspend fun updateReminderStatus(task: TaskEntity) {
        val result = reminderScheduler.schedule(task)
        val scheduled = result == ReminderScheduleResult.SCHEDULED
        if (!scheduled) reminderScheduler.cancel(task.id)
        repository.setReminderScheduled(task.id, scheduled)
    }

    private fun activeLanguage(): String {
        val selected = uiState.value.language
        if (selected == "fa" || selected == "en") return selected
        return getApplication<Application>().resources.configuration.locales[0]?.language
            ?.takeIf { it == "fa" || it == "en" }
            ?: Locale.getDefault().language.takeIf { it == "fa" || it == "en" }
            ?: "en"
    }
}
