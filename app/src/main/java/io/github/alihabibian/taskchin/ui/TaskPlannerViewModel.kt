package io.github.alihabibian.taskchin.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.alihabibian.taskchin.data.AppDatabase
import io.github.alihabibian.taskchin.data.AppPreferences
import io.github.alihabibian.taskchin.data.TaskEntity
import io.github.alihabibian.taskchin.data.TaskListEntity
import io.github.alihabibian.taskchin.data.TaskRepository
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TaskPlannerUiState(
    val tasks: List<TaskEntity> = emptyList(),
    val lists: List<TaskListEntity> = emptyList(),
    val language: String = "system",
)

class TaskPlannerViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = TaskRepository(AppDatabase.get(application))
    private val preferences = AppPreferences(application)

    val uiState: StateFlow<TaskPlannerUiState> = combine(
        repository.tasks,
        repository.lists,
        preferences.language,
    ) { tasks, lists, language ->
        TaskPlannerUiState(tasks = tasks, lists = lists, language = language)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TaskPlannerUiState())

    init {
        viewModelScope.launch { repository.ensureInbox() }
    }

    fun saveTask(
        existing: TaskEntity?,
        title: String,
        notes: String,
        listId: String,
        dueDate: LocalDate?,
        dueTime: LocalTime?,
        priority: Int,
    ) {
        val trimmedTitle = title.trim()
        if (trimmedTitle.isEmpty()) return
        viewModelScope.launch {
            repository.saveTask(
                TaskEntity(
                    id = existing?.id ?: UUID.randomUUID().toString(),
                    title = trimmedTitle,
                    notes = notes.trim(),
                    listId = listId,
                    parentId = existing?.parentId,
                    dueDate = dueDate?.toString(),
                    dueTime = dueTime?.toString(),
                    priority = priority,
                    completed = existing?.completed ?: false,
                    createdAt = existing?.createdAt ?: System.currentTimeMillis(),
                ),
            )
        }
    }

    fun toggleCompleted(task: TaskEntity) {
        viewModelScope.launch { repository.toggleCompleted(task) }
    }

    fun deleteTask(task: TaskEntity) {
        viewModelScope.launch { repository.deleteTask(task.id) }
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

    fun deleteList(list: TaskListEntity) {
        viewModelScope.launch { repository.deleteList(list.id) }
    }

    fun setLanguage(language: String) {
        viewModelScope.launch { preferences.setLanguage(language) }
    }
}
