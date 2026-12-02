package com.example.todoapp.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * 应用数据库。数据落盘在 /data/data/<包名>/databases/todo.db，
 * 因此应用重启、甚至手机重启后数据都会保留。
 */
@Database(entities = [Todo::class], version = 2, exportSchema = true)
@TypeConverters(Converters::class)
abstract class TodoDatabase : RoomDatabase() {

    abstract fun todoDao(): TodoDao

    companion object {
        /**
         * v1 -> v2：新增分类与周期时间字段。
         * 旧数据默认归入周任务，周期时间留空，保证升级后不丢失历史任务。
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE todos ADD COLUMN category INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "ALTER TABLE todos ADD COLUMN periodDate INTEGER"
                )
            }
        }

        @Volatile
        private var instance: TodoDatabase? = null

        fun getInstance(context: Context): TodoDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    TodoDatabase::class.java,
                    "todo.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build().also { instance = it }
            }
    }
}
