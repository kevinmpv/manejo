package com.kevinmpv.manejo.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.kevinmpv.manejo.data.model.BodyMetricEntity
import com.kevinmpv.manejo.data.model.MealEntryEntity
import com.kevinmpv.manejo.data.model.UserProfileEntity
import com.kevinmpv.manejo.data.model.WorkoutSessionEntity
import com.kevinmpv.manejo.data.model.WorkoutSetEntity
import com.kevinmpv.manejo.data.model.WorkoutWithSets
import kotlinx.coroutines.flow.Flow

@Dao
interface ManejoDao {

    @Transaction
    @Query("SELECT * FROM workout_sessions ORDER BY dateMillis DESC")
    fun observeWorkoutsWithSets(): Flow<List<WorkoutWithSets>>

    @Insert
    suspend fun insertWorkoutSession(session: WorkoutSessionEntity): Long

    @Insert
    suspend fun insertWorkoutSets(sets: List<WorkoutSetEntity>)

    @Delete
    suspend fun deleteWorkoutSession(session: WorkoutSessionEntity)

    @Query("DELETE FROM workout_sessions")
    suspend fun clearWorkouts()

    @Query("SELECT * FROM body_metrics ORDER BY dateMillis DESC")
    fun observeBodyMetrics(): Flow<List<BodyMetricEntity>>

    @Insert
    suspend fun insertBodyMetric(metric: BodyMetricEntity): Long

    @Delete
    suspend fun deleteBodyMetric(metric: BodyMetricEntity)

    @Query("DELETE FROM body_metrics")
    suspend fun clearBodyMetrics()

    @Query("SELECT * FROM meal_entries ORDER BY dateMillis DESC")
    fun observeMeals(): Flow<List<MealEntryEntity>>

    @Insert
    suspend fun insertMeal(meal: MealEntryEntity): Long

    @Delete
    suspend fun deleteMeal(meal: MealEntryEntity)

    @Query("DELETE FROM meal_entries")
    suspend fun clearMeals()

    @Query("SELECT * FROM user_profile WHERE id = 1 LIMIT 1")
    fun observeUserProfile(): Flow<UserProfileEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUserProfile(profile: UserProfileEntity)

    @Query("SELECT COUNT(*) FROM workout_sessions")
    suspend fun countWorkouts(): Int
}
