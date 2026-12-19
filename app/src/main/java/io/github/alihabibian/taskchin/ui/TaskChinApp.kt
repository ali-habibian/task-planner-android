package io.github.alihabibian.taskchin.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.annotation.StringRes
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Divider
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.alihabibian.taskchin.R
import io.github.alihabibian.taskchin.data.TaskEntity
import io.github.alihabibian.taskchin.data.TaskListEntity
import io.github.alihabibian.taskchin.domain.JalaliDate
import io.github.alihabibian.taskchin.domain.QuickTaskParser
import io.github.alihabibian.taskchin.domain.TaskRecurrence
import io.github.alihabibian.taskchin.domain.toPersianDigits
import io.github.alihabibian.taskchin.notification.ReminderScheduler
import java.time.LocalDate
import java.time.ZoneId
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.launch

private enum class PlannerDestination(@StringRes val label: Int) {
    Today(R.string.today),
    Upcoming(R.string.upcoming),
    Unscheduled(R.string.unscheduled),
    Lists(R.string.lists),
    Settings(R.string.settings),
}

private data class TaskEditorDraft(
    val task: TaskEntity?,
    val title: String,
    val notes: String,
    val listId: String,
    val dueDate: LocalDate?,
    val dueTime: LocalTime?,
    val priority: Int,
    val recurrence: String?,
    val reminderEnabled: Boolean,
    val subtasks: List<TaskSubtaskDraft>,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskChinApp(viewModel: TaskPlannerViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val (language, strings) = rememberAppStrings(state.language)
    val context = LocalContext.current
    val reminderScheduler = remember(context) { ReminderScheduler(context) }
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val isPersian = language == "fa"
    val layoutDirection = if (isPersian) LayoutDirection.Rtl else LayoutDirection.Ltr

    var destination by rememberSaveable { mutableStateOf(PlannerDestination.Today) }
    var selectedListId by rememberSaveable { mutableStateOf<String?>(null) }
    var editorTask by remember { mutableStateOf<TaskEntity?>(null) }
    var showEditor by rememberSaveable { mutableStateOf(false) }
    var showListDialog by rememberSaveable { mutableStateOf(false) }
    var listToEdit by remember { mutableStateOf<TaskListEntity?>(null) }
    var taskToDelete by remember { mutableStateOf<TaskEntity?>(null) }
    var listToDelete by remember { mutableStateOf<TaskListEntity?>(null) }
    var pendingReminderDraft by remember { mutableStateOf<TaskEditorDraft?>(null) }
    var isSearching by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    BackHandler(enabled = isSearching) {
        isSearching = false
        searchQuery = ""
    }

    fun finishTaskSave(draft: TaskEditorDraft, remindersAllowed: Boolean, messageId: Int? = null) {
        viewModel.saveTask(
            existing = draft.task,
            title = draft.title,
            notes = draft.notes,
            listId = draft.listId,
            dueDate = draft.dueDate,
            dueTime = draft.dueTime,
            priority = draft.priority,
            recurrence = draft.recurrence,
            reminderEnabled = draft.reminderEnabled && remindersAllowed,
            subtasks = draft.subtasks,
        )
        pendingReminderDraft = null
        showEditor = false
        if (messageId != null) {
            coroutineScope.launch { snackbarHostState.showSnackbar(strings.get(messageId)) }
        }
    }

    val exactAlarmPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        pendingReminderDraft?.let { draft ->
            val allowed = reminderScheduler.canScheduleExactAlarms()
            finishTaskSave(
                draft,
                remindersAllowed = allowed,
                messageId = if (allowed) null else R.string.reminder_saved_without_exact_alarm_permission,
            )
        }
    }

    val notificationSettingsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        pendingReminderDraft?.let { draft ->
            when {
                !reminderScheduler.hasNotificationPermission() || !reminderScheduler.areNotificationsEnabled() -> {
                    finishTaskSave(
                        draft,
                        remindersAllowed = false,
                        messageId = R.string.reminder_saved_without_notification_permission,
                    )
                }
                !reminderScheduler.canScheduleExactAlarms() -> {
                    val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                        .setData(Uri.parse("package:${context.packageName}"))
                    try {
                        exactAlarmPermissionLauncher.launch(intent)
                    } catch (_: android.content.ActivityNotFoundException) {
                        finishTaskSave(
                            draft,
                            remindersAllowed = false,
                            messageId = R.string.reminder_saved_without_exact_alarm_permission,
                        )
                    }
                }
                else -> finishTaskSave(draft, remindersAllowed = true)
            }
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        pendingReminderDraft?.let { draft ->
            when {
                !granted -> finishTaskSave(
                    draft,
                    remindersAllowed = false,
                    messageId = R.string.reminder_saved_without_notification_permission,
                )
                !reminderScheduler.areNotificationsEnabled() -> {
                    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra("android.provider.extra.APP_PACKAGE", context.packageName)
                    try {
                        notificationSettingsLauncher.launch(intent)
                    } catch (_: android.content.ActivityNotFoundException) {
                        finishTaskSave(
                            draft,
                            remindersAllowed = false,
                            messageId = R.string.reminder_saved_without_notification_permission,
                        )
                    }
                }
                !reminderScheduler.canScheduleExactAlarms() -> {
                    val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                        .setData(Uri.parse("package:${context.packageName}"))
                    try {
                        exactAlarmPermissionLauncher.launch(intent)
                    } catch (_: android.content.ActivityNotFoundException) {
                        finishTaskSave(
                            draft,
                            remindersAllowed = false,
                            messageId = R.string.reminder_saved_without_exact_alarm_permission,
                        )
                    }
                }
                else -> finishTaskSave(draft, remindersAllowed = true)
            }
        }
    }

    fun saveTaskDraft(draft: TaskEditorDraft) {
        if (!draft.reminderEnabled) {
            finishTaskSave(draft, remindersAllowed = true)
            return
        }
        val reminderAt = draft.dueDate?.let { date -> draft.dueTime?.let(date::atTime) }
        if (reminderAt != null &&
            reminderAt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli() <= System.currentTimeMillis()
        ) {
            finishTaskSave(
                draft,
                remindersAllowed = true,
                messageId = R.string.reminder_time_has_passed,
            )
            return
        }
        pendingReminderDraft = draft
        when {
            Build.VERSION.SDK_INT >= 33 && !reminderScheduler.hasNotificationPermission() -> {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            !reminderScheduler.areNotificationsEnabled() -> {
                val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra("android.provider.extra.APP_PACKAGE", context.packageName)
                try {
                    notificationSettingsLauncher.launch(intent)
                } catch (_: android.content.ActivityNotFoundException) {
                    finishTaskSave(
                        draft,
                        remindersAllowed = false,
                        messageId = R.string.reminder_saved_without_notification_permission,
                    )
                }
            }
            !reminderScheduler.canScheduleExactAlarms() -> {
                val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                    .setData(Uri.parse("package:${context.packageName}"))
                try {
                    exactAlarmPermissionLauncher.launch(intent)
                } catch (_: android.content.ActivityNotFoundException) {
                    finishTaskSave(
                        draft,
                        remindersAllowed = false,
                        messageId = R.string.reminder_saved_without_exact_alarm_permission,
                    )
                }
            }
            else -> finishTaskSave(draft, remindersAllowed = true)
        }
    }

    fun saveQuickTask(title: String, listId: String, dueDate: LocalDate?, dueTime: LocalTime?) {
        viewModel.saveTask(
            existing = null,
            title = title,
            notes = "",
            listId = listId,
            dueDate = dueDate,
            dueTime = dueTime,
            priority = TaskEntity.PRIORITY_NORMAL,
            recurrence = null,
            reminderEnabled = false,
            subtasks = emptyList(),
        )
        coroutineScope.launch { snackbarHostState.showSnackbar(strings.get(R.string.quick_capture_saved)) }
    }

    val selectedList = state.lists.firstOrNull { it.id == selectedListId }
    val screenTitle = when {
        destination == PlannerDestination.Lists && selectedList != null -> selectedList.name
        else -> strings.get(destination.label)
    }
    val showAddButton = isSearching || (
        destination != PlannerDestination.Settings &&
            (destination != PlannerDestination.Lists || selectedList != null)
        )

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onBackground,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            if (isSearching) strings.get(R.string.search) else screenTitle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    navigationIcon = {
                        if (isSearching) {
                            IconButton(onClick = {
                                isSearching = false
                                searchQuery = ""
                            }) {
                                Icon(Icons.Default.Close, contentDescription = strings.get(R.string.close))
                            }
                        } else if (destination == PlannerDestination.Lists && selectedList != null) {
                            IconButton(onClick = { selectedListId = null }) {
                                Icon(Icons.Default.ArrowBack, contentDescription = strings.get(R.string.close))
                            }
                        }
                    },
                    actions = {
                        if (!isSearching) {
                            if (destination == PlannerDestination.Lists && selectedListId == null) {
                                IconButton(onClick = { listToEdit = null; showListDialog = true }) {
                                    Icon(Icons.Default.Add, contentDescription = strings.get(R.string.new_list))
                                }
                            }
                            IconButton(onClick = {
                                searchQuery = ""
                                isSearching = true
                            }) {
                                Icon(Icons.Default.Search, contentDescription = strings.get(R.string.search))
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground,
                    ),
                )
            },
            bottomBar = {
                if (!isSearching) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 3.dp,
                    ) {
                        PlannerDestination.entries.forEach { item ->
                            NavigationBarItem(
                                selected = destination == item,
                                onClick = {
                                    destination = item
                                    if (item != PlannerDestination.Lists) selectedListId = null
                                },
                                icon = {
                                    Icon(
                                        imageVector = item.icon(),
                                        contentDescription = strings.get(item.label),
                                    )
                                },
                                label = { Text(strings.get(item.label), maxLines = 1) },
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                if (showAddButton) {
                    ExtendedFloatingActionButton(
                        onClick = {
                            editorTask = null
                            showEditor = true
                        },
                        icon = { Icon(Icons.Default.Add, contentDescription = null) },
                        text = { Text(strings.get(R.string.add_task)) },
                    )
                }
            },
        ) { innerPadding ->
            if (isSearching) {
                SearchResultsScreen(
                    query = searchQuery,
                    tasks = state.tasks,
                    lists = state.lists,
                    language = language,
                    strings = strings,
                    contentPadding = innerPadding,
                    onQueryChange = { searchQuery = it },
                    onClearQuery = { searchQuery = "" },
                    onOpenList = { list ->
                        destination = PlannerDestination.Lists
                        selectedListId = list.id
                        isSearching = false
                        searchQuery = ""
                    },
                    onToggle = viewModel::toggleCompleted,
                    onEdit = { task -> editorTask = task; showEditor = true },
                    onDelete = { task -> taskToDelete = task },
                )
            } else {
                when (destination) {
                    PlannerDestination.Today,
                    PlannerDestination.Upcoming,
                    PlannerDestination.Unscheduled,
                    -> TaskFeedScreen(
                        destination = destination,
                        tasks = state.tasks,
                        lists = state.lists,
                        language = language,
                        strings = strings,
                        contentPadding = innerPadding,
                        onQuickSave = ::saveQuickTask,
                        onToggle = viewModel::toggleCompleted,
                        onEdit = { task -> editorTask = task; showEditor = true },
                        onDelete = { task -> taskToDelete = task },
                    )

                    PlannerDestination.Lists -> {
                        if (selectedList == null) {
                            ListsScreen(
                                lists = state.lists,
                                tasks = state.tasks,
                                language = language,
                                strings = strings,
                                contentPadding = innerPadding,
                                onOpenList = { selectedListId = it.id },
                                onEdit = { list -> listToEdit = list; showListDialog = true },
                                onDelete = { listToDelete = it },
                            )
                        } else {
                            TaskFeedScreen(
                                destination = PlannerDestination.Lists,
                                tasks = state.tasks.filter { it.listId == selectedList.id },
                                lists = state.lists,
                                language = language,
                                strings = strings,
                                contentPadding = innerPadding,
                                onQuickSave = ::saveQuickTask,
                                onToggle = viewModel::toggleCompleted,
                                onEdit = { task -> editorTask = task; showEditor = true },
                                onDelete = { task -> taskToDelete = task },
                            )
                        }
                    }

                    PlannerDestination.Settings -> SettingsScreen(
                        languagePreference = state.language,
                        strings = strings,
                        contentPadding = innerPadding,
                        onLanguageSelected = viewModel::setLanguage,
                    )
                }
            }
        }
    }

    if (showEditor) {
        TaskEditorDialog(
            task = editorTask,
            subtasks = state.tasks.filter { it.parentId == editorTask?.id },
            lists = state.lists,
            initialListId = selectedListId,
            language = language,
            strings = strings,
            onDismiss = { showEditor = false },
            onSave = ::saveTaskDraft,
        )
    }

    if (showListDialog) {
        ListEditorDialog(
            existing = listToEdit,
            strings = strings,
            onDismiss = { showListDialog = false },
            onSave = { name ->
                listToEdit?.let { viewModel.renameList(it, name) } ?: viewModel.addList(name)
                showListDialog = false
            },
        )
    }

    taskToDelete?.let { task ->
        AlertDialog(
            onDismissRequest = { taskToDelete = null },
            title = { Text(strings.get(R.string.remove_task)) },
            text = { Text(strings.get(R.string.delete_confirmation)) },
            confirmButton = {
                TextButton(onClick = { viewModel.deleteTask(task); taskToDelete = null }) {
                    Text(strings.get(R.string.delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { taskToDelete = null }) { Text(strings.get(R.string.cancel)) }
            },
        )
    }

    listToDelete?.let { list ->
        AlertDialog(
            onDismissRequest = { listToDelete = null },
            title = { Text(strings.get(R.string.delete_list_title)) },
            text = { Text(strings.get(R.string.delete_list_body)) },
            confirmButton = {
                TextButton(onClick = { viewModel.deleteList(list); listToDelete = null }) {
                    Text(strings.get(R.string.delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { listToDelete = null }) { Text(strings.get(R.string.cancel)) }
            },
        )
    }
}

@Composable
private fun SearchResultsScreen(
    query: String,
    tasks: List<TaskEntity>,
    lists: List<TaskListEntity>,
    language: String,
    strings: AppStrings,
    contentPadding: PaddingValues,
    onQueryChange: (String) -> Unit,
    onClearQuery: () -> Unit,
    onOpenList: (TaskListEntity) -> Unit,
    onToggle: (TaskEntity) -> Unit,
    onEdit: (TaskEntity) -> Unit,
    onDelete: (TaskEntity) -> Unit,
) {
    val normalizedQuery = query.trim()
    val inboxName = strings.get(R.string.inbox)
    val matchingLists = if (normalizedQuery.isBlank()) {
        emptyList()
    } else {
        lists.filter { list ->
            val name = if (list.id == TaskListEntity.INBOX_ID) inboxName else list.name
            name.contains(normalizedQuery, ignoreCase = true)
        }
    }
    val matchingTasks = if (normalizedQuery.isBlank()) {
        emptyList()
    } else {
        tasks.filter { task ->
            task.parentId == null && task.title.contains(normalizedQuery, ignoreCase = true)
        }
    }
    val listNames = lists.associate { list ->
        list.id to if (list.id == TaskListEntity.INBOX_ID) inboxName else list.name
    }

    Column(modifier = Modifier.fillMaxSize().padding(contentPadding)) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            placeholder = { Text(strings.get(R.string.search_placeholder)) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = onClearQuery) {
                        Icon(Icons.Default.Close, contentDescription = strings.get(R.string.clear_search))
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
        )

        when {
            normalizedQuery.isBlank() -> Box(
                modifier = Modifier.fillMaxWidth().weight(1f).padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    strings.get(R.string.search_hint),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            matchingLists.isEmpty() && matchingTasks.isEmpty() -> Box(
                modifier = Modifier.fillMaxWidth().weight(1f).padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    strings.get(R.string.no_search_results),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            else -> LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (matchingLists.isNotEmpty()) {
                    item(key = "matching-lists-header") {
                        SectionHeader(strings.get(R.string.lists))
                    }
                    items(matchingLists, key = { "list-" + it.id }) { list ->
                        val name = if (list.id == TaskListEntity.INBOX_ID) inboxName else list.name
                        val count = tasks.count {
                            it.listId == list.id && !it.completed && it.parentId == null
                        }
                        Card(
                            modifier = Modifier.fillMaxWidth().clickable { onOpenList(list) },
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.58f)),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 13.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    Icons.Default.FolderOpen,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Text(name, modifier = Modifier.weight(1f).padding(horizontal = 12.dp), style = MaterialTheme.typography.titleMedium)
                                Text(
                                    String.format(
                                        strings.get(R.string.active_tasks),
                                        count.toLocalizedDigits(language == "fa"),
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
                if (matchingTasks.isNotEmpty()) {
                    item(key = "matching-tasks-header") {
                        SectionHeader(strings.get(R.string.tasks))
                    }
                    items(matchingTasks, key = { "task-" + it.id }) { task ->
                        TaskRow(
                            task = task,
                            subtasks = tasks.filter { it.parentId == task.id },
                            language = language,
                            strings = strings,
                            onToggle = onToggle,
                            onEdit = onEdit,
                            onDelete = onDelete,
                            listName = listNames[task.listId],
                        )
                    }
                }
            }
        }
    }
}

private fun PlannerDestination.icon() = when (this) {
    PlannerDestination.Today -> Icons.Default.Today
    PlannerDestination.Upcoming -> Icons.Default.Event
    PlannerDestination.Unscheduled -> Icons.Default.Inbox
    PlannerDestination.Lists -> Icons.Default.FolderOpen
    PlannerDestination.Settings -> Icons.Default.Settings
}

@Composable
private fun TaskFeedScreen(
    destination: PlannerDestination,
    tasks: List<TaskEntity>,
    lists: List<TaskListEntity>,
    language: String,
    strings: AppStrings,
    contentPadding: PaddingValues,
    onQuickSave: (String, String, LocalDate?, LocalTime?) -> Unit,
    onToggle: (TaskEntity) -> Unit,
    onEdit: (TaskEntity) -> Unit,
    onDelete: (TaskEntity) -> Unit,
) {
    val today = remember { LocalDate.now() }
    val activeTasks = tasks.filter { it.parentId == null }
    val visible = when (destination) {
        PlannerDestination.Today -> activeTasks.filter { task ->
            task.localDate()?.let { !it.isAfter(today) } == true
        }
        PlannerDestination.Upcoming -> activeTasks.filter { task ->
            task.localDate()?.let { it.isAfter(today) && !it.isAfter(today.plusDays(7)) } == true
        }
        PlannerDestination.Unscheduled -> activeTasks.filter { it.dueDate == null }
        PlannerDestination.Lists -> activeTasks
        PlannerDestination.Settings -> emptyList()
    }
    val emptyText = when (destination) {
        PlannerDestination.Today -> strings.get(R.string.empty_today)
        PlannerDestination.Upcoming -> strings.get(R.string.empty_upcoming)
        PlannerDestination.Unscheduled -> strings.get(R.string.empty_unscheduled)
        PlannerDestination.Lists -> strings.get(R.string.empty_list)
        PlannerDestination.Settings -> ""
    }

    if (visible.isEmpty() && destination != PlannerDestination.Today) {
        Box(
            modifier = Modifier.fillMaxSize().padding(contentPadding).padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            EmptyState(message = emptyText)
        }
        return
    }

    val overdue = if (destination == PlannerDestination.Today) visible.filter { it.localDate()?.isBefore(today) == true } else emptyList()
    val dueToday = if (destination == PlannerDestination.Today) visible.filter { it.localDate() == today } else emptyList()
    val grouped = if (destination == PlannerDestination.Upcoming || destination == PlannerDestination.Lists) {
        visible.groupBy { it.localDate() }.toSortedMap(
            compareBy<LocalDate?> { it == null }.thenBy { it ?: LocalDate.MAX },
        )
    } else emptyMap()

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(contentPadding),
        contentPadding = PaddingValues(start = 16.dp, top = 10.dp, end = 16.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (destination == PlannerDestination.Today) {
            item(key = "today-overview") {
                TodayOverviewCard(
                    date = formatDate(today, language),
                    completed = dueToday.count { it.completed },
                    total = dueToday.size,
                    language = language,
                    strings = strings,
                )
            }
            item(key = "quick-capture") {
                QuickCaptureCard(
                    lists = lists,
                    language = language,
                    strings = strings,
                    onSave = onQuickSave,
                )
            }
            if (overdue.isNotEmpty()) {
                item(key = "overdue-header") {
                    SectionHeader(strings.get(R.string.backlog))
                }
                items(overdue, key = { it.id }) {
                    TaskRow(it, tasks.filter { child -> child.parentId == it.id }, language, strings, onToggle, onEdit, onDelete)
                }
            }
            if (dueToday.isNotEmpty()) {
                item(key = "today-header") {
                    SectionHeader(strings.get(R.string.today))
                }
                items(dueToday, key = { it.id }) {
                    TaskRow(it, tasks.filter { child -> child.parentId == it.id }, language, strings, onToggle, onEdit, onDelete)
                }
            } else if (overdue.isEmpty()) {
                item(key = "today-empty") {
                    EmptyState(message = emptyText)
                }
            }
        } else if (destination == PlannerDestination.Upcoming || destination == PlannerDestination.Lists) {
            grouped.forEach { (date, tasksForDate) ->
                item(key = "group-${date ?: "none"}") {
                    SectionHeader(date?.let { formatDate(it, language) } ?: strings.get(R.string.no_due_date))
                }
                items(tasksForDate, key = { it.id }) {
                    TaskRow(it, tasks.filter { child -> child.parentId == it.id }, language, strings, onToggle, onEdit, onDelete)
                }
            }
        } else {
            items(visible, key = { it.id }) {
                TaskRow(it, tasks.filter { child -> child.parentId == it.id }, language, strings, onToggle, onEdit, onDelete)
            }
        }
    }
}

@Composable
private fun QuickCaptureCard(
    lists: List<TaskListEntity>,
    language: String,
    strings: AppStrings,
    onSave: (String, String, LocalDate?, LocalTime?) -> Unit,
) {
    val today = LocalDate.now()
    var title by rememberSaveable { mutableStateOf("") }
    var selectedListId by rememberSaveable { mutableStateOf(TaskListEntity.INBOX_ID) }
    var dateOverride by rememberSaveable { mutableStateOf<String?>(null) }
    var listMenuExpanded by remember { mutableStateOf(false) }
    val parsed = remember(title, today) { QuickTaskParser.parse(title, today) }
    val parsedTitle = parsed?.title ?: title.trim()
    val dueDate = when (dateOverride) {
        "today" -> today
        "tomorrow" -> today.plusDays(1)
        "none" -> null
        else -> if (parsed?.hasDateToken == true) parsed.dueDate else today
    }
    val dueTime = parsed?.dueTime?.takeIf { dueDate != null }
    val selectedList = lists.firstOrNull { it.id == selectedListId }
    val effectiveListId = selectedList?.id ?: TaskListEntity.INBOX_ID
    val listName = if (effectiveListId == TaskListEntity.INBOX_ID) {
        strings.get(R.string.inbox)
    } else {
        selectedList?.name.orEmpty()
    }
    val canSave = parsedTitle.isNotBlank()
    val selectedShortcut = when {
        dueDate == null -> "none"
        dueDate == today -> "today"
        dueDate == today.plusDays(1) -> "tomorrow"
        else -> null
    }

    val submit = {
        if (canSave) {
            onSave(parsedTitle, effectiveListId, dueDate, dueTime)
            title = ""
            dateOverride = null
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    strings.get(R.string.quick_capture_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    strings.get(R.string.quick_capture_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(strings.get(R.string.quick_capture_placeholder)) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submit() }),
                trailingIcon = {
                    IconButton(onClick = submit, enabled = canSave) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = strings.get(R.string.quick_capture_add),
                            tint = if (canSave) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
            )

            if (parsed != null && parsedTitle.isNotBlank()) {
                val schedule = buildList {
                    dueDate?.let { add(formatDate(it, language)) }
                    dueTime?.let { add(formatTime(it, language)) }
                    if (dueDate == null) add(strings.get(R.string.no_due_date))
                }.joinToString(" · ")
                Text(
                    strings.get(R.string.quick_capture_preview, parsedTitle, schedule),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            } else if (parsed != null) {
                Text(
                    strings.get(R.string.quick_capture_task_required),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = selectedShortcut == "today",
                    onClick = { dateOverride = "today" },
                    label = { Text(strings.get(R.string.today)) },
                )
                FilterChip(
                    selected = selectedShortcut == "tomorrow",
                    onClick = { dateOverride = "tomorrow" },
                    label = { Text(strings.get(R.string.tomorrow)) },
                )
                FilterChip(
                    selected = selectedShortcut == "none",
                    onClick = { dateOverride = "none" },
                    label = { Text(strings.get(R.string.no_due_date)) },
                )
            }

            Box {
                OutlinedButton(
                    onClick = { listMenuExpanded = true },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                ) {
                    Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(
                        listName,
                        modifier = Modifier.padding(horizontal = 8.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Icon(Icons.Default.MoreVert, contentDescription = strings.get(R.string.choose_task_list))
                }
                DropdownMenu(
                    expanded = listMenuExpanded,
                    onDismissRequest = { listMenuExpanded = false },
                ) {
                    lists.forEach { list ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    if (list.id == TaskListEntity.INBOX_ID) strings.get(R.string.inbox) else list.name,
                                )
                            },
                            onClick = {
                                selectedListId = list.id
                                listMenuExpanded = false
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TodayOverviewCard(
    date: String,
    completed: Int,
    total: Int,
    language: String,
    strings: AppStrings,
) {
    val colors = MaterialTheme.colorScheme
    val progress = if (total == 0) 0f else completed.toFloat() / total
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = colors.primaryContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.horizontalGradient(listOf(colors.primaryContainer, colors.secondaryContainer)))
                .padding(20.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        strings.get(R.string.today_summary),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.onPrimaryContainer.copy(alpha = 0.78f),
                    )
                    Text(
                        date,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.onPrimaryContainer,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(colors.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Default.Today,
                        contentDescription = null,
                        tint = colors.onPrimary,
                        modifier = Modifier.size(25.dp),
                    )
                }
            }
            Text(
                text = if (total == 0) {
                    strings.get(R.string.today_no_tasks_planned)
                } else {
                    String.format(
                        strings.get(R.string.today_progress),
                        completed.toLocalizedDigits(language == "fa"),
                        total.toLocalizedDigits(language == "fa"),
                    )
                },
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onPrimaryContainer,
                modifier = Modifier.padding(top = 18.dp, bottom = 10.dp),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(CircleShape)
                    .background(colors.onPrimaryContainer.copy(alpha = 0.12f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.coerceIn(0f, 1f))
                        .height(7.dp)
                        .clip(CircleShape)
                        .background(colors.primary),
                )
            }
        }
    }
}

@Composable
private fun EmptyState(message: String) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(60.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Default.Checklist,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp),
            )
        }
        Text(
            message,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.SemiBold,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
    }
}

@Composable
private fun SectionHeader(text: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(20.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun TaskRow(
    task: TaskEntity,
    subtasks: List<TaskEntity>,
    language: String,
    strings: AppStrings,
    onToggle: (TaskEntity) -> Unit,
    onEdit: (TaskEntity) -> Unit,
    onDelete: (TaskEntity) -> Unit,
    listName: String? = null,
) {
    var menuExpanded by remember(task.id) { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    val priorityText = when (task.priority) {
        TaskEntity.PRIORITY_LOW -> strings.get(R.string.low)
        TaskEntity.PRIORITY_HIGH -> strings.get(R.string.high)
        else -> strings.get(R.string.normal)
    }
    val metadata = buildList {
        task.localDate()?.let { add(formatDate(it, language)) }
        task.localTime()?.let { add(formatTime(it, language)) }
    }

    Card(
        modifier = Modifier.fillMaxWidth().clickable { onEdit(task) },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.58f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 7.dp, top = 10.dp, end = 5.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(checked = task.completed, onCheckedChange = { onToggle(task) })
            Column(
                modifier = Modifier.weight(1f).padding(start = 8.dp, end = 4.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium,
                    color = if (task.completed) colors.onSurfaceVariant else colors.onSurface,
                    textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!listName.isNullOrBlank()) {
                    Text(listName, style = MaterialTheme.typography.labelSmall, color = colors.primary)
                }
                if (task.notes.isNotBlank()) {
                    Text(task.notes, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (subtasks.isNotEmpty()) {
                    val completeCount = subtasks.count { it.completed }
                    val countText = String.format(
                        strings.get(R.string.subtask_progress),
                        completeCount.toLocalizedDigits(language == "fa"),
                        subtasks.size.toLocalizedDigits(language == "fa"),
                    )
                    Text(countText, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                }
                if (metadata.isNotEmpty() || task.priority != TaskEntity.PRIORITY_NORMAL) {
                    Row(
                        modifier = Modifier.padding(top = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (metadata.isNotEmpty()) {
                            Text(
                                metadata.joinToString(" · "),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant,
                            )
                        }
                        if (task.priority != TaskEntity.PRIORITY_NORMAL) {
                            val badgeColor = priorityColor(task.priority)
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(badgeColor.copy(alpha = 0.12f))
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                            ) {
                                Text(
                                    priorityText,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = badgeColor,
                                )
                            }
                        }
                    }
                }
                if (task.reminderEnabled && !task.completed) {
                    Text(
                        strings.get(if (task.reminderScheduled) R.string.reminder else R.string.reminder_not_scheduled),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (task.reminderScheduled) colors.secondary else colors.error,
                    )
                }
            }
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(Icons.Default.MoreVert, contentDescription = strings.get(R.string.more_options), tint = colors.onSurfaceVariant)
                }
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    DropdownMenuItem(
                        text = { Text(strings.get(R.string.edit_task)) },
                        onClick = { menuExpanded = false; onEdit(task) },
                    )
                    DropdownMenuItem(
                        text = { Text(strings.get(R.string.delete)) },
                        onClick = { menuExpanded = false; onDelete(task) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ListsScreen(
    lists: List<TaskListEntity>,
    tasks: List<TaskEntity>,
    language: String,
    strings: AppStrings,
    contentPadding: PaddingValues,
    onOpenList: (TaskListEntity) -> Unit,
    onEdit: (TaskListEntity) -> Unit,
    onDelete: (TaskListEntity) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(contentPadding),
        contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(lists, key = { it.id }) { list ->
            var menuExpanded by remember(list.id) { mutableStateOf(false) }
            val label = if (list.id == TaskListEntity.INBOX_ID) strings.get(R.string.inbox) else list.name
            val count = tasks.count { it.listId == list.id && !it.completed && it.parentId == null }
            Card(
                modifier = Modifier.fillMaxWidth().clickable { onOpenList(list) },
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.58f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, top = 14.dp, end = 8.dp, bottom = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Default.FolderOpen, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                    Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text(label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            String.format(
                                strings.get(R.string.active_tasks),
                                count.toLocalizedDigits(language == "fa"),
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (list.id != TaskListEntity.INBOX_ID) {
                        Box {
                            IconButton(onClick = { menuExpanded = true }) {
                                Icon(
                                    Icons.Default.MoreVert,
                                    contentDescription = strings.get(R.string.more_options),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                                DropdownMenuItem(
                                    text = { Text(strings.get(R.string.edit_list)) },
                                    leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                                    onClick = { menuExpanded = false; onEdit(list) },
                                )
                                DropdownMenuItem(
                                    text = { Text(strings.get(R.string.delete)) },
                                    leadingIcon = { Icon(Icons.Default.DeleteOutline, contentDescription = null) },
                                    onClick = { menuExpanded = false; onDelete(list) },
                                )
                            }
                        }
                    }
                }
            }
        }
        if (lists.isEmpty()) {
            item { EmptyState(message = strings.get(R.string.no_lists)) }
        }
    }
}

@Composable
private fun SettingsScreen(
    languagePreference: String,
    strings: AppStrings,
    contentPadding: PaddingValues,
    onLanguageSelected: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp),
    ) {
        Text(
            strings.get(R.string.choose_language),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(16.dp))
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.58f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                listOf(
                    "system" to strings.get(R.string.system),
                    "fa" to strings.get(R.string.persian),
                    "en" to strings.get(R.string.english),
                ).forEachIndexed { index, (value, label) ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { onLanguageSelected(value) }.padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = languagePreference == value, onClick = { onLanguageSelected(value) })
                        Text(
                            label,
                            modifier = Modifier.padding(start = 8.dp),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    if (index < 2) Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(strings.get(R.string.brand_name), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    strings.get(R.string.daily_planner_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun ListEditorDialog(
    existing: TaskListEntity?,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var name by rememberSaveable(existing?.id) { mutableStateOf(existing?.name.orEmpty()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        title = {
            Text(
                strings.get(if (existing == null) R.string.new_list else R.string.edit_list),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
        },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(strings.get(R.string.list_name)) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            Button(onClick = { if (name.isNotBlank()) onSave(name) }) {
                Text(strings.get(if (existing == null) R.string.save else R.string.rename))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.get(R.string.cancel)) } },
    )
}

@Composable
private fun TaskEditorDialog(
    task: TaskEntity?,
    subtasks: List<TaskEntity>,
    lists: List<TaskListEntity>,
    initialListId: String?,
    language: String,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onSave: (TaskEditorDraft) -> Unit,
) {
    var title by remember(task?.id) { mutableStateOf(task?.title.orEmpty()) }
    var notes by remember(task?.id) { mutableStateOf(task?.notes.orEmpty()) }
    var selectedDate by remember(task?.id) { mutableStateOf(task?.localDate()) }
    var timeText by remember(task?.id) { mutableStateOf(task?.localTime()?.toString().orEmpty()) }
    var selectedListId by remember(task?.id) {
        mutableStateOf(task?.listId ?: initialListId ?: TaskListEntity.INBOX_ID)
    }
    var priority by remember(task?.id) { mutableStateOf(task?.priority ?: TaskEntity.PRIORITY_NORMAL) }
    var recurrence by remember(task?.id) { mutableStateOf(task?.recurrence) }
    var reminderEnabled by remember(task?.id) { mutableStateOf(task?.reminderEnabled ?: false) }
    val subtaskDrafts = remember(task?.id) {
        mutableStateListOf<TaskSubtaskDraft>().apply {
            addAll(subtasks.map { TaskSubtaskDraft(it.id, it.title, it.completed) })
        }
    }
    var newSubtaskTitle by remember(task?.id) { mutableStateOf("") }
    var titleError by remember(task?.id) { mutableStateOf(false) }
    var timeError by remember(task?.id) { mutableStateOf(false) }
    var recurrenceError by remember(task?.id) { mutableStateOf(false) }
    var showCalendar by remember { mutableStateOf(false) }
    var showListMenu by remember { mutableStateOf(false) }
    var showRecurrenceMenu by remember { mutableStateOf(false) }
    val selectedListName = lists.firstOrNull { it.id == selectedListId }?.let {
        if (it.id == TaskListEntity.INBOX_ID) strings.get(R.string.inbox) else it.name
    } ?: strings.get(R.string.inbox)

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        title = {
            Text(
                strings.get(if (task == null) R.string.add_task else R.string.edit_task),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; titleError = false },
                    label = { Text(strings.get(R.string.task_title)) },
                    isError = titleError,
                    supportingText = if (titleError) ({ Text(strings.get(R.string.task_title_required)) }) else null,
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(strings.get(R.string.task_notes)) },
                    minLines = 2,
                    maxLines = 3,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Box {
                    OutlinedButton(
                        onClick = { showListMenu = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Text(selectedListName, modifier = Modifier.weight(1f))
                    }
                    DropdownMenu(expanded = showListMenu, onDismissRequest = { showListMenu = false }) {
                        lists.forEach { list ->
                            DropdownMenuItem(
                                text = { Text(if (list.id == TaskListEntity.INBOX_ID) strings.get(R.string.inbox) else list.name) },
                                onClick = { selectedListId = list.id; showListMenu = false },
                            )
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { showCalendar = true },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(selectedDate?.let { formatDate(it, language) } ?: strings.get(R.string.due_date), maxLines = 1)
                    }
                    if (selectedDate != null) {
                        TextButton(onClick = { selectedDate = null; timeText = ""; reminderEnabled = false }) {
                            Text(strings.get(R.string.clear_date))
                        }
                    }
                }
                OutlinedTextField(
                    value = timeText,
                    onValueChange = { timeText = it; timeError = false; if (it.isBlank()) reminderEnabled = false },
                    label = { Text(strings.get(R.string.due_time)) },
                    placeholder = { Text(strings.get(R.string.time_example)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = timeError,
                    supportingText = if (timeError) ({ Text(strings.get(R.string.invalid_time)) }) else null,
                    singleLine = true,
                    enabled = selectedDate != null,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                val parsedReminderTime = normalizeDigits(timeText).trim().let { value ->
                    if (value.isBlank()) null else runCatching { LocalTime.parse(value) }.getOrNull()
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = reminderEnabled,
                        onCheckedChange = { reminderEnabled = it },
                        enabled = selectedDate != null && parsedReminderTime != null,
                    )
                    Column(modifier = Modifier.padding(start = 4.dp)) {
                        Text(strings.get(R.string.reminder))
                        if (selectedDate == null || parsedReminderTime == null) {
                            Text(strings.get(R.string.reminder_needs_date_time), style = MaterialTheme.typography.bodySmall)
                        } else if (task?.reminderEnabled == true && !task.reminderScheduled) {
                            Text(
                                strings.get(R.string.reminder_not_scheduled),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
                Text(strings.get(R.string.repeat), style = MaterialTheme.typography.labelLarge)
                val recurrenceOptions = listOf(
                    null to R.string.no_repeat,
                    TaskRecurrence.DAILY.storageKey to R.string.repeat_daily,
                    TaskRecurrence.WEEKLY.storageKey to R.string.repeat_weekly,
                    TaskRecurrence.MONTHLY.storageKey to R.string.repeat_monthly,
                )
                val recurrenceLabel = recurrenceOptions.firstOrNull { it.first == recurrence }?.second ?: R.string.no_repeat
                Box {
                    OutlinedButton(
                        onClick = { showRecurrenceMenu = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Text(strings.get(recurrenceLabel), modifier = Modifier.weight(1f))
                    }
                    DropdownMenu(expanded = showRecurrenceMenu, onDismissRequest = { showRecurrenceMenu = false }) {
                        recurrenceOptions.forEach { (value, label) ->
                            DropdownMenuItem(
                                text = { Text(strings.get(label)) },
                                onClick = {
                                    recurrence = value
                                    recurrenceError = false
                                    showRecurrenceMenu = false
                                },
                            )
                        }
                    }
                }
                if (recurrenceError) {
                    Text(strings.get(R.string.repeat_requires_date), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                Text(strings.get(R.string.priority), style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        TaskEntity.PRIORITY_LOW to R.string.low,
                        TaskEntity.PRIORITY_NORMAL to R.string.normal,
                        TaskEntity.PRIORITY_HIGH to R.string.high,
                    ).forEach { (value, label) ->
                        FilterChip(
                            selected = priority == value,
                            onClick = { priority = value },
                            label = { Text(strings.get(label)) },
                        )
                    }
                }
                Text(strings.get(R.string.subtasks), style = MaterialTheme.typography.labelLarge)
                subtaskDrafts.forEachIndexed { index, subtask ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = subtask.completed,
                            onCheckedChange = { checked ->
                                subtaskDrafts[index] = subtask.copy(completed = checked)
                            },
                        )
                        OutlinedTextField(
                            value = subtask.title,
                            onValueChange = { value -> subtaskDrafts[index] = subtask.copy(title = value) },
                            label = { Text(strings.get(R.string.subtask_title)) },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = { subtaskDrafts.removeAt(index) }) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = strings.get(R.string.delete))
                        }
                    }
                }
                OutlinedTextField(
                    value = newSubtaskTitle,
                    onValueChange = { newSubtaskTitle = it },
                    label = { Text(strings.get(R.string.add_subtask)) },
                    singleLine = true,
                    trailingIcon = {
                        IconButton(onClick = {
                            if (newSubtaskTitle.isNotBlank()) {
                                subtaskDrafts += TaskSubtaskDraft(title = newSubtaskTitle.trim())
                                newSubtaskTitle = ""
                            }
                        }) {
                            Icon(Icons.Default.Add, contentDescription = strings.get(R.string.add_subtask))
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                if (title.isBlank()) {
                    titleError = true
                    return@Button
                }
                val normalizedTime = normalizeDigits(timeText).trim()
                val parsedTime = if (normalizedTime.isBlank()) null else runCatching { LocalTime.parse(normalizedTime) }.getOrNull()
                if (normalizedTime.isNotBlank() && parsedTime == null) {
                    timeError = true
                    return@Button
                }
                if (recurrence != null && selectedDate == null) {
                    recurrenceError = true
                    return@Button
                }
                val finalSubtasks = subtaskDrafts.toList() + listOfNotNull(
                    newSubtaskTitle.trim().takeIf { it.isNotEmpty() }?.let { TaskSubtaskDraft(title = it) },
                )
                onSave(
                    TaskEditorDraft(
                        task = task,
                        title = title,
                        notes = notes,
                        listId = selectedListId,
                        dueDate = selectedDate,
                        dueTime = parsedTime,
                        priority = priority,
                        recurrence = recurrence,
                        reminderEnabled = reminderEnabled && selectedDate != null && parsedTime != null,
                        subtasks = finalSubtasks,
                    ),
                )
            }) { Text(strings.get(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.get(R.string.cancel)) } },
    )

    if (showCalendar) {
        CalendarPickerDialog(
            initialDate = selectedDate,
            language = language,
            strings = strings,
            onDismiss = { showCalendar = false },
            onDateSelected = { selectedDate = it; showCalendar = false },
        )
    }
}

private data class CalendarMonth(val year: Int, val month: Int)

@Composable
private fun CalendarPickerDialog(
    initialDate: LocalDate?,
    language: String,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onDateSelected: (LocalDate) -> Unit,
) {
    val isPersian = language == "fa"
    val seedDate = initialDate ?: LocalDate.now()
    val initialMonth = remember(language, seedDate) {
        if (isPersian) JalaliDate.fromGregorian(seedDate).let { CalendarMonth(it.year, it.month) }
        else YearMonth.from(seedDate).let { CalendarMonth(it.year, it.monthValue) }
    }
    var month by remember(language, seedDate) { mutableStateOf(initialMonth) }
    var selectedDate by remember(initialDate) { mutableStateOf(initialDate) }
    val monthLength = if (isPersian) JalaliDate.monthLength(month.year, month.month)
    else YearMonth.of(month.year, month.month).lengthOfMonth()
    val firstDay = if (isPersian) JalaliDate(month.year, month.month, 1).toGregorian()
    else LocalDate.of(month.year, month.month, 1)
    val offset = if (isPersian) (firstDay.dayOfWeek.value + 1) % 7 else firstDay.dayOfWeek.value - 1
    val monthName = if (isPersian) {
        strings.getArray(R.array.calendar_months)[month.month - 1]
    } else {
        java.time.Month.of(month.month).getDisplayName(TextStyle.FULL, Locale.US)
    }
    val weekdays = strings.getArray(R.array.calendar_weekdays)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(
                    onClick = { month = moveMonth(month, -1, isPersian) },
                    modifier = Modifier.semantics { contentDescription = strings.get(R.string.previous_month) },
                ) { Text(if (isPersian) "›" else "‹") }
                Text("$monthName ${month.year.toLocalizedDigits(isPersian)}", style = MaterialTheme.typography.titleMedium)
                TextButton(
                    onClick = { month = moveMonth(month, 1, isPersian) },
                    modifier = Modifier.semantics { contentDescription = strings.get(R.string.next_month) },
                ) { Text(if (isPersian) "‹" else "›") }
            }
        },
        text = {
            Column {
                Row(modifier = Modifier.fillMaxWidth()) {
                    weekdays.forEach { day ->
                        Box(Modifier.weight(1f).padding(vertical = 4.dp), contentAlignment = Alignment.Center) {
                            Text(day, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                LazyVerticalGrid(
                    columns = GridCells.Fixed(7),
                    modifier = Modifier.fillMaxWidth().height(270.dp),
                    userScrollEnabled = false,
                ) {
                    items(42) { index ->
                        val day = index - offset + 1
                        if (day in 1..monthLength) {
                            val date = if (isPersian) JalaliDate(month.year, month.month, day).toGregorian()
                            else LocalDate.of(month.year, month.month, day)
                            val isSelected = date == selectedDate
                            val isToday = date == LocalDate.now()
                            val number = day.toLocalizedDigits(isPersian)
                            Box(
                                modifier = Modifier
                                    .aspectRatio(1f)
                                    .padding(2.dp)
                                    .clip(CircleShape)
                                    .then(if (isSelected) Modifier.background(MaterialTheme.colorScheme.primary) else Modifier)
                                    .then(if (isToday && !isSelected) Modifier.border(1.dp, MaterialTheme.colorScheme.primary, CircleShape) else Modifier)
                                    .clickable { selectedDate = date },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    number,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        } else {
                            Spacer(Modifier.aspectRatio(1f))
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { selectedDate?.let(onDateSelected) }, enabled = selectedDate != null) {
                Text(strings.get(R.string.select))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.get(R.string.cancel)) } },
    )
}

private fun moveMonth(month: CalendarMonth, delta: Int, isPersian: Boolean): CalendarMonth = if (isPersian) {
    JalaliDate(month.year, month.month, 1).plusMonths(delta).let { CalendarMonth(it.year, it.month) }
} else {
    YearMonth.of(month.year, month.month).plusMonths(delta.toLong()).let { CalendarMonth(it.year, it.monthValue) }
}

private fun formatDate(date: LocalDate, language: String): String = if (language == "fa") {
    JalaliDate.fromGregorian(date).let {
        "${it.year.toLocalizedDigits(true)}/${it.month.toString().padStart(2, '0').mapDigitsToPersian()}/${it.day.toString().padStart(2, '0').mapDigitsToPersian()}"
    }
} else {
    date.format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.US))
}

private fun formatTime(time: LocalTime, language: String): String {
    val text = time.format(DateTimeFormatter.ofPattern("HH:mm", Locale.US))
    return if (language == "fa") text.mapDigitsToPersian() else text
}

private fun normalizeDigits(value: String): String = value.map { char ->
    when (char) {
        in '۰'..'۹' -> ('0'.code + char.code - '۰'.code).toChar()
        in '٠'..'٩' -> ('0'.code + char.code - '٠'.code).toChar()
        else -> char
    }
}.joinToString("")

private fun String.mapDigitsToPersian(): String = map { char ->
    if (char in '0'..'9') ('۰'.code + char.code - '0'.code).toChar() else char
}.joinToString("")

private fun Int.toLocalizedDigits(isPersian: Boolean): String = if (isPersian) toPersianDigits() else toString()

private fun priorityColor(priority: Int): Color = when (priority) {
    TaskEntity.PRIORITY_HIGH -> Color(0xFFB3261E)
    TaskEntity.PRIORITY_LOW -> Color(0xFF52615E)
    else -> Color(0xFF675E47)
}
