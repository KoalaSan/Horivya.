package com.horivya.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * The single on-device database.
 *
 * Schema changes must ship a [Migration] in [MIGRATIONS] (or an auto-migration) and bump [VERSION]; the exported schema
 * JSON in app/schemas is checked by MigrationTest. There is deliberately no destructive fallback: an upgrade must never
 * silently erase someone's tasks. If a migration is missing the app fails loudly in testing instead.
 */
@Database(
    entities = [
        TaskListEntity::class,
        TaskEntity::class,
        SubtaskEntity::class,
        ReminderEntity::class,
        OccurrenceLogEntity::class,
        ShoppingListEntity::class,
        ShoppingItemEntity::class,
        ItemMemoryEntity::class,
        RoutineEntity::class,
        RoutineStepEntity::class,
        RoutineCheckEntity::class,
        TemplateEntity::class,
        FocusSessionEntity::class,
        WidgetConfigEntity::class,
        AvailabilityBlockEntity::class,
        AvailabilityPreferencesEntity::class,
    ],
    version = HorivyaDatabase.VERSION,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class HorivyaDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
    abstract fun shoppingDao(): ShoppingDao
    abstract fun routineDao(): RoutineDao
    abstract fun templateDao(): TemplateDao
    abstract fun focusDao(): FocusDao
    abstract fun widgetConfigDao(): WidgetConfigDao
    abstract fun availabilityDao(): AvailabilityDao

    companion object {
        const val VERSION = 3
        const val NAME = "horivya.db"

        /** 1 → 2: tasks can be planned for a week, month or year (`due_scope`, 0 = a single day). */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN due_scope INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""CREATE TABLE IF NOT EXISTS availability_blocks (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    date INTEGER,
                    weekday INTEGER NOT NULL,
                    start_minute INTEGER NOT NULL,
                    end_minute INTEGER NOT NULL,
                    kind TEXT NOT NULL DEFAULT 'free',
                    category TEXT NOT NULL DEFAULT 'other',
                    label TEXT NOT NULL DEFAULT '',
                    rotation_key TEXT,
                    energy INTEGER NOT NULL DEFAULT 3,
                    concentration INTEGER NOT NULL DEFAULT 3,
                    minimum_break_minutes INTEGER NOT NULL DEFAULT 0,
                    enabled INTEGER NOT NULL DEFAULT 1
                )""")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_availability_blocks_weekday ON availability_blocks(weekday)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_availability_blocks_date ON availability_blocks(date)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_availability_blocks_kind ON availability_blocks(kind)")
                db.execSQL("""CREATE TABLE IF NOT EXISTS availability_preferences (
                    id INTEGER PRIMARY KEY NOT NULL,
                    setup_completed INTEGER NOT NULL DEFAULT 0,
                    preferred_start_minute INTEGER NOT NULL DEFAULT 480,
                    preferred_end_minute INTEGER NOT NULL DEFAULT 1080,
                    minimum_break_minutes INTEGER NOT NULL DEFAULT 15
                )""")
            }
        }

        /** Every migration ever shipped, oldest first. */
        val MIGRATIONS: Array<Migration> = arrayOf(MIGRATION_1_2, MIGRATION_2_3)

        fun build(context: Context, inMemory: Boolean = false): HorivyaDatabase {
            val builder = if (inMemory) {
                Room.inMemoryDatabaseBuilder(context, HorivyaDatabase::class.java)
            } else {
                Room.databaseBuilder(context, HorivyaDatabase::class.java, NAME)
            }
            return builder
                .addMigrations(*MIGRATIONS)
                .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
                .build()
        }
    }
}
