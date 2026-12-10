package com.artem.podhody.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.artem.podhody.data.dao.WorkoutDao
import com.artem.podhody.data.entity.ExerciseEntity
import com.artem.podhody.data.entity.SetEntryEntity
import com.artem.podhody.data.entity.WeekEntity
import com.artem.podhody.data.entity.WorkoutBlockEntity

@Database(
    entities = [
        WeekEntity::class,
        WorkoutBlockEntity::class,
        ExerciseEntity::class,
        SetEntryEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun workoutDao(): WorkoutDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE set_entries ADD COLUMN extraSegments TEXT NOT NULL DEFAULT ''"
                )
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "podhody.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
