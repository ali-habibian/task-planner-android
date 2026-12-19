package io.github.alihabibian.taskchin.data

import androidx.room.Entity
import androidx.room.ColumnInfo
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID

@Entity(
    tableName = "tasks",
    indices = [Index(value = ["generatedFromId"], unique = true)],
)
data class TaskEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val notes: String = "",
    val listId: String = TaskListEntity.INBOX_ID,
    val parentId: String? = null,
    val dueDate: String? = null,
    val dueTime: String? = null,
    val priority: Int = PRIORITY_NORMAL,
    val completed: Boolean = false,
    val completedAt: Long? = null,
    val recurrence: String? = null,
    val recurrenceCalendar: String? = null,
    val recurrenceAnchorDay: Int? = null,
    val seriesId: String? = null,
    val generatedFromId: String? = null,
    @ColumnInfo(defaultValue = "0") val reminderEnabled: Boolean = false,
    @ColumnInfo(defaultValue = "0") val reminderScheduled: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
) {
    fun localDate(): LocalDate? = dueDate?.let(LocalDate::parse)

    fun localTime(): LocalTime? = dueTime?.let(LocalTime::parse)

    fun reminderDateTime() = if (reminderEnabled) {
        localDate()?.let { date -> localTime()?.let { time -> date.atTime(time) } }
    } else null

    companion object {
        const val PRIORITY_LOW = 0
        const val PRIORITY_NORMAL = 1
        const val PRIORITY_HIGH = 2
    }
}
