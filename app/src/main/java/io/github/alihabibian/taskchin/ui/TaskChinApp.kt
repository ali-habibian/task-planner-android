package io.github.alihabibian.taskchin.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Divider
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.alihabibian.taskchin.R
import io.github.alihabibian.taskchin.data.TaskEntity
import io.github.alihabibian.taskchin.data.TaskListEntity
import io.github.alihabibian.taskchin.domain.JalaliDate
import io.github.alihabibian.taskchin.domain.toPersianDigits
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private enum class PlannerDestination(@StringRes val label: Int) {
    Today(R.string.today),
    Upcoming(R.string.upcoming),
    Unscheduled(R.string.unscheduled),
    Lists(R.string.lists),
    Settings(R.string.settings),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskChinApp(viewModel: TaskPlannerViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val (language, strings) = rememberAppStrings(state.language)
    val isPersian = language == "fa"
    val layoutDirection = if (isPersian) LayoutDirection.Rtl else LayoutDirection.Ltr

    var destination by rememberSaveable { mutableStateOf(PlannerDestination.Today) }
    var selectedListId by rememberSaveable { mutableStateOf<String?>(null) }
    var editorTask by remember { mutableStateOf<TaskEntity?>(null) }
    var showEditor by rememberSaveable { mutableStateOf(false) }
    var showListDialog by rememberSaveable { mutableStateOf(false) }
    var taskToDelete by remember { mutableStateOf<TaskEntity?>(null) }
    var listToDelete by remember { mutableStateOf<TaskListEntity?>(null) }

    val selectedList = state.lists.firstOrNull { it.id == selectedListId }
    val screenTitle = when {
        destination == PlannerDestination.Lists && selectedList != null -> selectedList.name
        else -> strings.get(destination.label)
    }
    val showAddButton = destination != PlannerDestination.Settings &&
        (destination != PlannerDestination.Lists || selectedList != null)

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(screenTitle, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    navigationIcon = {
                        if (destination == PlannerDestination.Lists && selectedList != null) {
                            IconButton(onClick = { selectedListId = null }) {
                                Icon(Icons.Default.ArrowBack, contentDescription = strings.get(R.string.close))
                            }
                        }
                    },
                    actions = {
                        if (destination == PlannerDestination.Lists && selectedListId == null) {
                            IconButton(onClick = { showListDialog = true }) {
                                Icon(Icons.Default.Add, contentDescription = strings.get(R.string.new_list))
                            }
                        }
                    },
                )
            },
            bottomBar = {
                NavigationBar {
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
            },
            floatingActionButton = {
                if (showAddButton) {
                    FloatingActionButton(onClick = {
                        editorTask = null
                        showEditor = true
                    }) {
                        Icon(Icons.Default.Add, contentDescription = strings.get(R.string.add_task))
                    }
                }
            },
        ) { innerPadding ->
            when (destination) {
                PlannerDestination.Today,
                PlannerDestination.Upcoming,
                PlannerDestination.Unscheduled,
                -> TaskFeedScreen(
                    destination = destination,
                    tasks = state.tasks,
                    language = language,
                    strings = strings,
                    contentPadding = innerPadding,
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
                            onDelete = { listToDelete = it },
                        )
                    } else {
                        TaskFeedScreen(
                            destination = PlannerDestination.Lists,
                            tasks = state.tasks.filter { it.listId == selectedList.id },
                            language = language,
                            strings = strings,
                            contentPadding = innerPadding,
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

    if (showEditor) {
        TaskEditorDialog(
            task = editorTask,
            lists = state.lists,
            initialListId = selectedListId,
            language = language,
            strings = strings,
            onDismiss = { showEditor = false },
            onSave = { title, notes, listId, date, time, priority ->
                viewModel.saveTask(editorTask, title, notes, listId, date, time, priority)
                showEditor = false
            },
        )
    }

    if (showListDialog) {
        AddListDialog(
            strings = strings,
            onDismiss = { showListDialog = false },
            onSave = { name -> viewModel.addList(name); showListDialog = false },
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
    language: String,
    strings: AppStrings,
    contentPadding: PaddingValues,
    onToggle: (TaskEntity) -> Unit,
    onEdit: (TaskEntity) -> Unit,
    onDelete: (TaskEntity) -> Unit,
) {
    val today = remember { LocalDate.now() }
    val activeTasks = tasks.filterNot { it.completed }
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

    if (visible.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize().padding(contentPadding).padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(emptyText, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.secondary)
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
        contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (destination == PlannerDestination.Today) {
            item(key = "today-date") {
                Text(
                    formatDate(today, language),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            }
            if (overdue.isNotEmpty()) {
                item(key = "overdue-header") { SectionHeader(strings.get(R.string.backlog)) }
                items(overdue, key = { it.id }) { task -> TaskRow(task, language, strings, onToggle, onEdit, onDelete) }
            }
            if (dueToday.isNotEmpty()) {
                if (overdue.isNotEmpty()) item(key = "today-header") { SectionHeader(strings.get(R.string.today)) }
                items(dueToday, key = { it.id }) { task -> TaskRow(task, language, strings, onToggle, onEdit, onDelete) }
            }
        } else if (destination == PlannerDestination.Upcoming || destination == PlannerDestination.Lists) {
            grouped.forEach { (date, tasksForDate) ->
                item(key = "group-${date ?: "none"}") {
                    SectionHeader(date?.let { formatDate(it, language) } ?: strings.get(R.string.no_due_date))
                }
                items(tasksForDate, key = { it.id }) { task -> TaskRow(task, language, strings, onToggle, onEdit, onDelete) }
            }
        } else {
            items(visible, key = { it.id }) { task -> TaskRow(task, language, strings, onToggle, onEdit, onDelete) }
        }
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 14.dp, bottom = 6.dp),
    )
}

@Composable
private fun TaskRow(
    task: TaskEntity,
    language: String,
    strings: AppStrings,
    onToggle: (TaskEntity) -> Unit,
    onEdit: (TaskEntity) -> Unit,
    onDelete: (TaskEntity) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp).clickable { onEdit(task) },
        shape = RoundedCornerShape(18.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 8.dp, top = 8.dp, end = 4.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(checked = task.completed, onCheckedChange = { onToggle(task) })
            Column(modifier = Modifier.weight(1f).padding(horizontal = 8.dp)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.bodyLarge,
                    textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (task.notes.isNotBlank()) {
                    Text(task.notes, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 4.dp)) {
                    task.localDate()?.let { date ->
                        Text(formatDate(date, language), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                    }
                    task.localTime()?.let { time ->
                        Text(formatTime(time, language), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                    }
                    val priorityText = when (task.priority) {
                        TaskEntity.PRIORITY_LOW -> strings.get(R.string.low)
                        TaskEntity.PRIORITY_HIGH -> strings.get(R.string.high)
                        else -> strings.get(R.string.normal)
                    }
                    Text(priorityText, style = MaterialTheme.typography.labelSmall, color = priorityColor(task.priority))
                }
            }
            IconButton(onClick = { onDelete(task) }) {
                Icon(Icons.Default.DeleteOutline, contentDescription = strings.get(R.string.delete))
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
    onDelete: (TaskListEntity) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(contentPadding),
        contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(lists, key = { it.id }) { list ->
            val label = if (list.id == TaskListEntity.INBOX_ID) strings.get(R.string.inbox) else list.name
            val count = tasks.count { it.listId == list.id && !it.completed }
            Card(modifier = Modifier.fillMaxWidth().clickable { onOpenList(list) }) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Default.FolderOpen, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text(label, style = MaterialTheme.typography.titleMedium)
                        Text(count.toLocalizedDigits(language == "fa"), style = MaterialTheme.typography.bodySmall)
                    }
                    if (list.id != TaskListEntity.INBOX_ID) {
                        IconButton(onClick = { onDelete(list) }) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = strings.get(R.string.delete))
                        }
                    }
                }
            }
        }
        if (lists.isEmpty()) {
            item { Text(strings.get(R.string.no_lists), modifier = Modifier.padding(24.dp)) }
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
        modifier = Modifier.fillMaxSize().padding(contentPadding).verticalScroll(rememberScrollState()).padding(20.dp),
    ) {
        Text(strings.get(R.string.choose_language), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        listOf(
            "system" to strings.get(R.string.system),
            "fa" to strings.get(R.string.persian),
            "en" to strings.get(R.string.english),
        ).forEach { (value, label) ->
            Row(
                modifier = Modifier.fillMaxWidth().clickable { onLanguageSelected(value) }.padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(selected = languagePreference == value, onClick = { onLanguageSelected(value) })
                Text(label, modifier = Modifier.padding(start = 8.dp))
            }
        }
        Divider(modifier = Modifier.padding(vertical = 18.dp))
        Text("TaskChin", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Text(strings.get(R.string.daily_planner_subtitle), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun AddListDialog(strings: AppStrings, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.get(R.string.new_list)) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(strings.get(R.string.list_name)) },
                singleLine = true,
            )
        },
        confirmButton = {
            TextButton(onClick = { if (name.isNotBlank()) onSave(name) }) { Text(strings.get(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.get(R.string.cancel)) } },
    )
}

@Composable
private fun TaskEditorDialog(
    task: TaskEntity?,
    lists: List<TaskListEntity>,
    initialListId: String?,
    language: String,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onSave: (String, String, String, LocalDate?, LocalTime?, Int) -> Unit,
) {
    var title by remember(task?.id) { mutableStateOf(task?.title.orEmpty()) }
    var notes by remember(task?.id) { mutableStateOf(task?.notes.orEmpty()) }
    var selectedDate by remember(task?.id) { mutableStateOf(task?.localDate()) }
    var timeText by remember(task?.id) { mutableStateOf(task?.localTime()?.toString().orEmpty()) }
    var selectedListId by remember(task?.id) {
        mutableStateOf(task?.listId ?: initialListId ?: TaskListEntity.INBOX_ID)
    }
    var priority by remember(task?.id) { mutableStateOf(task?.priority ?: TaskEntity.PRIORITY_NORMAL) }
    var titleError by remember(task?.id) { mutableStateOf(false) }
    var timeError by remember(task?.id) { mutableStateOf(false) }
    var showCalendar by remember { mutableStateOf(false) }
    var showListMenu by remember { mutableStateOf(false) }
    val selectedListName = lists.firstOrNull { it.id == selectedListId }?.let {
        if (it.id == TaskListEntity.INBOX_ID) strings.get(R.string.inbox) else it.name
    } ?: strings.get(R.string.inbox)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.get(if (task == null) R.string.add_task else R.string.edit_task)) },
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
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(strings.get(R.string.task_notes)) },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                Box {
                    OutlinedButton(onClick = { showListMenu = true }, modifier = Modifier.fillMaxWidth()) {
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
                    OutlinedButton(onClick = { showCalendar = true }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(selectedDate?.let { formatDate(it, language) } ?: strings.get(R.string.due_date), maxLines = 1)
                    }
                    if (selectedDate != null) {
                        TextButton(onClick = { selectedDate = null; timeText = "" }) {
                            Text(strings.get(R.string.clear_date))
                        }
                    }
                }
                OutlinedTextField(
                    value = timeText,
                    onValueChange = { timeText = it; timeError = false },
                    label = { Text(strings.get(R.string.due_time)) },
                    placeholder = { Text("09:30") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = timeError,
                    supportingText = if (timeError) ({ Text(strings.get(R.string.invalid_time)) }) else null,
                    singleLine = true,
                    enabled = selectedDate != null,
                    modifier = Modifier.fillMaxWidth(),
                )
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
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (title.isBlank()) {
                    titleError = true
                    return@TextButton
                }
                val normalizedTime = normalizeDigits(timeText).trim()
                val parsedTime = if (normalizedTime.isBlank()) null else runCatching { LocalTime.parse(normalizedTime) }.getOrNull()
                if (normalizedTime.isNotBlank() && parsedTime == null) {
                    timeError = true
                    return@TextButton
                }
                onSave(title, notes, selectedListId, selectedDate, parsedTime, priority)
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
        PERSIAN_MONTHS[month.month - 1]
    } else {
        java.time.Month.of(month.month).getDisplayName(TextStyle.FULL, Locale.US)
    }
    val weekdays = if (isPersian) PERSIAN_WEEKDAYS else ENGLISH_WEEKDAYS

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = { month = moveMonth(month, -1, isPersian) }) { Text("‹") }
                Text("$monthName ${month.year.toLocalizedDigits(isPersian)}", style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = { month = moveMonth(month, 1, isPersian) }) { Text("›") }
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
    YearMonth.of(month.year, month.month).plusMonths(delta).let { CalendarMonth(it.year, it.monthValue) }
}

private fun formatDate(date: LocalDate, language: String): String = if (language == "fa") {
    JalaliDate.fromGregorian(date).let {
        "${it.year.toLocalizedDigits(true)}/${it.month.toString().padStart(2, '0').toLocalizedDigits(true)}/${it.day.toString().padStart(2, '0').toLocalizedDigits(true)}"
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

private val PERSIAN_MONTHS = listOf(
    "فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور",
    "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند",
)
private val PERSIAN_WEEKDAYS = listOf("ش", "ی", "د", "س", "چ", "پ", "ج")
private val ENGLISH_WEEKDAYS = listOf("M", "T", "W", "T", "F", "S", "S")
