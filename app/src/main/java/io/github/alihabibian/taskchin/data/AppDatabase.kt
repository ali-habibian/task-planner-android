package io.github.alihabibian.taskchin.data

import android.content.Context
import androidx.room.Database
import androidx.room.migration.Migration
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [TaskEntity::class, TaskListEntity::class],
    version = 2,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
    abstract fun taskListDao(): TaskListDao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN completedAt INTEGER")
                db.execSQL("ALTER TABLE tasks ADD COLUMN recurrence TEXT")
                db.execSQL("ALTER TABLE tasks ADD COLUMN recurrenceCalendar TEXT")
                db.execSQL("ALTER TABLE tasks ADD COLUMN recurrenceAnchorDay INTEGER")
                db.execSQL("ALTER TABLE tasks ADD COLUMN seriesId TEXT")
                db.execSQL("ALTER TABLE tasks ADD COLUMN generatedFromId TEXT")
                db.execSQL("ALTER TABLE tasks ADD COLUMN reminderEnabled INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE tasks ADD COLUMN reminderScheduled INTEGER NOT NULL DEFAULT 0")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_tasks_generatedFromId ON tasks(generatedFromId)")
            }
        }

        @Volatile
        private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "taskchin.db",
            ).addMigrations(MIGRATION_1_2).build().also { instance = it }
        }
    }
}
