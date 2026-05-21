package com.example.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.Category
import com.example.data.model.Event
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(entities = [Category::class, Event::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun eventDao(): EventDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context, scope: CoroutineScope): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "event_reminder_database"
                )
                .addCallback(DatabaseCallback(scope))
                .build()
                INSTANCE = instance
                instance
            }
        }
    }

    private class DatabaseCallback(
        private val scope: CoroutineScope
    ) : RoomDatabase.Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            INSTANCE?.let { database ->
                scope.launch(Dispatchers.IO) {
                    populateDefaultCategories(database.categoryDao())
                }
            }
        }

        private suspend fun populateDefaultCategories(categoryDao: CategoryDao) {
            val defaults = listOf(
                Category(id = 1, name = "Personal", colorHex = "#6750A4", iconName = "person"),
                Category(id = 2, name = "Health & Checkup", colorHex = "#E91E63", iconName = "medical_services"),
                Category(id = 3, name = "Vehicle Service", colorHex = "#F44336", iconName = "directions_car"),
                Category(id = 4, name = "House Maintenance", colorHex = "#4CAF50", iconName = "home"),
                Category(id = 5, name = "Subscriptions", colorHex = "#FF9800", iconName = "subscriptions"),
                Category(id = 6, name = "Other", colorHex = "#9C27B0", iconName = "event")
            )
            categoryDao.insertCategories(defaults)
        }
    }
}
