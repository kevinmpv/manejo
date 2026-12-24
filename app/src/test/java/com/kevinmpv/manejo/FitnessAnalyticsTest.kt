package com.kevinmpv.manejo

import com.kevinmpv.manejo.data.model.BodyMetricEntity
import com.kevinmpv.manejo.data.model.MealEntryEntity
import com.kevinmpv.manejo.data.model.UserProfileEntity
import com.kevinmpv.manejo.data.model.WorkoutSessionEntity
import com.kevinmpv.manejo.data.model.WorkoutSetEntity
import com.kevinmpv.manejo.data.model.WorkoutWithSets
import com.kevinmpv.manejo.domain.FitnessAnalytics
import com.kevinmpv.manejo.domain.InsightTone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FitnessAnalyticsTest {

    @Test
    fun estimate1RM_epleyAndEdgeCases() {
        assertEquals(100.0, FitnessAnalytics.estimate1RM(100.0, 1), 0.001)
        assertEquals(80.0, FitnessAnalytics.estimate1RM(60.0, 10), 0.001)
        assertEquals(0.0, FitnessAnalytics.estimate1RM(0.0, 10), 0.001)
        assertEquals(0.0, FitnessAnalytics.estimate1RM(60.0, 0), 0.001)
    }

    @Test
    fun calculateVolume_computesCorrectly() {
        assertEquals(2400.0, FitnessAnalytics.calculateVolume(60.0, 10, 4), 0.001)
        assertEquals(0.0, FitnessAnalytics.calculateVolume(-10.0, 10, 4), 0.001)
    }

    @Test
    fun exerciseProgressAndWeeklyVolume_workCorrectly() {
        val now = 20 * FitnessAnalytics.DAY_MILLIS
        val workouts = listOf(
            WorkoutWithSets(
                session = WorkoutSessionEntity(id = 1, dateMillis = now - 10 * FitnessAnalytics.DAY_MILLIS, muscleGroup = "Pecho"),
                sets = listOf(
                    WorkoutSetEntity(id = 1, sessionId = 1, exerciseName = "Press banca", muscleGroup = "Pecho", weightKg = 60.0, reps = 10, sets = 4)
                )
            ),
            WorkoutWithSets(
                session = WorkoutSessionEntity(id = 2, dateMillis = now - 2 * FitnessAnalytics.DAY_MILLIS, muscleGroup = "Pecho"),
                sets = listOf(
                    WorkoutSetEntity(id = 2, sessionId = 2, exerciseName = "Press banca", muscleGroup = "Pecho", weightKg = 70.0, reps = 10, sets = 4),
                    WorkoutSetEntity(id = 3, sessionId = 2, exerciseName = "Extensión en polea", muscleGroup = "Tríceps", weightKg = 25.0, reps = 12, sets = 3)
                )
            )
        )

        val series = FitnessAnalytics.buildExerciseProgressSeries(workouts, "Press banca")
        assertEquals(2, series.size)
        assertEquals(80.0, series.first().estimated1RM, 0.01)
        assertTrue(series.last().estimated1RM > series.first().estimated1RM)

        val weekly = FitnessAnalytics.buildWeeklyVolumeSummary(workouts, now)
        assertEquals(1, weekly.sessionsLast7Days)
        assertEquals(3700.0, weekly.currentWeekVolumeKg, 0.01)
        assertEquals(2400.0, weekly.previousWeekVolumeKg, 0.01)
        assertNotNull(weekly.changePercent)
        assertTrue(weekly.changePercent!! > 50.0)

        val groups = FitnessAnalytics.buildVolumeByMuscleGroup(workouts)
        assertEquals("Pecho", groups.first().muscleGroup)
        assertEquals(1.0f, groups.map { it.share }.sum(), 0.01f)
    }

    @Test
    fun weightMuscleTrendsAndInsights_workCorrectly() {
        val now = 30 * FitnessAnalytics.DAY_MILLIS
        val metrics = listOf(
            BodyMetricEntity(dateMillis = now - 14 * FitnessAnalytics.DAY_MILLIS, weightKg = 80.0, muscleMassKg = 36.0),
            BodyMetricEntity(dateMillis = now - 7 * FitnessAnalytics.DAY_MILLIS, weightKg = 79.5, muscleMassKg = 36.2),
            BodyMetricEntity(dateMillis = now, weightKg = 79.0, muscleMassKg = 36.4)
        )

        val weightTrend = FitnessAnalytics.buildWeightTrend(metrics)
        assertEquals(-1.0, weightTrend.totalDeltaKg ?: 0.0, 0.01)
        assertEquals(-0.5, weightTrend.weeklyRateKg ?: 0.0, 0.01)

        val muscleTrend = FitnessAnalytics.buildMuscleTrend(metrics)
        assertEquals(0.4, muscleTrend.totalDeltaKg ?: 0.0, 0.01)

        val meals = listOf(
            MealEntryEntity(dateMillis = now - 1000, mealType = "Almuerzo", description = "Casado", calories = 650, proteinG = 45, carbsG = 60, fatG = 18)
        )
        val nutrition = FitnessAnalytics.buildDailyNutritionSummary(meals, now - FitnessAnalytics.DAY_MILLIS, now)
        assertEquals(650, nutrition.calories)
        assertEquals(45, nutrition.proteinG)

        val insights = FitnessAnalytics.generateInsights(
            workouts = emptyList(),
            weightTrend = weightTrend,
            muscleTrend = muscleTrend,
            nutritionToday = nutrition,
            profile = UserProfileEntity(goal = "Pérdida de peso", dailyProteinGoal = 150),
            selectedExercise = null,
            nowMillis = now
        )
        assertTrue(insights.any { it.title == "Tendencia de peso" && it.tone == InsightTone.POSITIVE })
        assertTrue(insights.any { it.title == "Masa muscular" && it.tone == InsightTone.POSITIVE })
        assertTrue(insights.any { it.title == "Proteína del día" })
    }
}
