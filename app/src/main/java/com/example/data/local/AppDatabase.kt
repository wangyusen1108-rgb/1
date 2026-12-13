package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ApiEnvironmentEntity::class,
        ApiEndpointEntity::class,
        RequestHistoryEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun environmentDao(): ApiEnvironmentDao
    abstract fun endpointDao(): ApiEndpointDao
    abstract fun historyDao(): RequestHistoryDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "api_pulse.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
