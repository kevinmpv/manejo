package com.kevinmpv.manejo.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.kevinmpv.manejo.data.model.BodyMetricEntity
import com.kevinmpv.manejo.data.model.MealEntryEntity
import com.kevinmpv.manejo.data.model.UserProfileEntity
import com.kevinmpv.manejo.data.model.WorkoutSessionEntity
import com.kevinmpv.manejo.data.model.WorkoutSetEntity

@Database(
    entities = [
        WorkoutSessionEntity::class,
        WorkoutSetEntity::class,
        BodyMetricEntity::class,
        MealEntryEntity::class,
        UserProfileEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class ManejoDatabase : RoomDatabase() {
    abstract fun dao(): ManejoDao

    companion object {
        @Volatile
        private var INSTANCE: ManejoDatabase? = null

        fun getInstance(context: Context): ManejoDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ManejoDatabase::class.java,
                    "manejo.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
