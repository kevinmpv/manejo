package com.kevinmpv.manejo.data.repository

import com.kevinmpv.manejo.data.db.ManejoDao
import com.kevinmpv.manejo.data.model.BodyMetricEntity
import com.kevinmpv.manejo.data.model.MealEntryEntity
import com.kevinmpv.manejo.data.model.UserProfileEntity
import com.kevinmpv.manejo.data.model.WorkoutSessionEntity
import com.kevinmpv.manejo.data.model.WorkoutSetEntity
import com.kevinmpv.manejo.data.model.WorkoutWithSets
import com.kevinmpv.manejo.domain.FitnessAnalytics
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class DraftExerciseSet(
    val exerciseName: String,
    val muscleGroup: String,
    val weightKg: Double,
    val reps: Int,
    val sets: Int,
    val rpe: Int
)

class ManejoRepository(private val dao: ManejoDao) {

    val workouts: Flow<List<WorkoutWithSets>> = dao.observeWorkoutsWithSets()
    val bodyMetrics: Flow<List<BodyMetricEntity>> = dao.observeBodyMetrics()
    val meals: Flow<List<MealEntryEntity>> = dao.observeMeals()
    val userProfile: Flow<UserProfileEntity> = dao.observeUserProfile().map { it ?: UserProfileEntity() }

    suspend fun saveWorkout(
        muscleGroup: String,
        durationMinutes: Int,
        notes: String,
        sets: List<DraftExerciseSet>,
        dateMillis: Long = System.currentTimeMillis()
    ) {
        val sessionId = dao.insertWorkoutSession(
            WorkoutSessionEntity(
                dateMillis = dateMillis,
                muscleGroup = muscleGroup,
                durationMinutes = durationMinutes,
                notes = notes
            )
        )
        dao.insertWorkoutSets(
            sets.map {
                WorkoutSetEntity(
                    sessionId = sessionId,
                    exerciseName = it.exerciseName.trim(),
                    muscleGroup = it.muscleGroup.ifBlank { muscleGroup },
                    weightKg = it.weightKg,
                    reps = it.reps,
                    sets = it.sets,
                    rpe = it.rpe,
                    timestampMillis = dateMillis
                )
            }
        )
    }

    suspend fun deleteWorkout(session: WorkoutSessionEntity) = dao.deleteWorkoutSession(session)

    suspend fun saveBodyMetric(metric: BodyMetricEntity) {
        dao.insertBodyMetric(metric)
    }

    suspend fun deleteBodyMetric(metric: BodyMetricEntity) = dao.deleteBodyMetric(metric)

    suspend fun saveMeal(meal: MealEntryEntity) {
        dao.insertMeal(meal)
    }

    suspend fun deleteMeal(meal: MealEntryEntity) = dao.deleteMeal(meal)

    suspend fun saveUserProfile(profile: UserProfileEntity) {
        dao.upsertUserProfile(profile)
    }

    suspend fun clearAllData() {
        dao.clearWorkouts()
        dao.clearBodyMetrics()
        dao.clearMeals()
    }

    suspend fun loadSampleData() {
        val now = System.currentTimeMillis()
        val day = FitnessAnalytics.DAY_MILLIS

        // Seed 6 realistic progressive gym sessions over the last 3 weeks
        val sampleSessions = listOf(
            Triple(20 * day, "Pecho", listOf(
                DraftExerciseSet("Press banca", "Pecho", 60.0, 10, 4, 7),
                DraftExerciseSet("Press inclinado", "Pecho", 45.0, 10, 3, 8),
                DraftExerciseSet("Extensión en polea", "Tríceps", 25.0, 12, 3, 8)
            )),
            Triple(17 * day, "Pierna", listOf(
                DraftExerciseSet("Sentadilla", "Pierna", 80.0, 8, 4, 8),
                DraftExerciseSet("Peso muerto rumano", "Pierna", 70.0, 10, 3, 8),
                DraftExerciseSet("Extensión de cuádriceps", "Pierna", 45.0, 12, 3, 8)
            )),
            Triple(14 * day, "Espalda", listOf(
                DraftExerciseSet("Remo con barra", "Espalda", 60.0, 10, 4, 8),
                DraftExerciseSet("Jalón al pecho", "Espalda", 55.0, 10, 3, 7),
                DraftExerciseSet("Curl con barra", "Bíceps", 30.0, 10, 3, 8)
            )),
            Triple(11 * day, "Pecho", listOf(
                DraftExerciseSet("Press banca", "Pecho", 65.0, 8, 4, 8),
                DraftExerciseSet("Press inclinado", "Pecho", 47.5, 10, 3, 8),
                DraftExerciseSet("Fondos en paralelas", "Pecho", 78.0, 10, 3, 8)
            )),
            Triple(7 * day, "Pierna", listOf(
                DraftExerciseSet("Sentadilla", "Pierna", 85.0, 8, 4, 8),
                DraftExerciseSet("Prensa de piernas", "Pierna", 140.0, 12, 3, 8),
                DraftExerciseSet("Peso muerto rumano", "Pierna", 75.0, 10, 3, 8)
            )),
            Triple(3 * day, "Espalda", listOf(
                DraftExerciseSet("Remo con barra", "Espalda", 65.0, 10, 4, 8),
                DraftExerciseSet("Jalón al pecho", "Espalda", 60.0, 10, 3, 8),
                DraftExerciseSet("Press militar", "Hombro", 42.5, 8, 3, 8)
            )),
            Triple(1 * day, "Pecho", listOf(
                DraftExerciseSet("Press banca", "Pecho", 67.5, 8, 4, 8),
                DraftExerciseSet("Press inclinado", "Pecho", 50.0, 9, 3, 8),
                DraftExerciseSet("Extensión en polea", "Tríceps", 27.5, 12, 3, 9)
            ))
        )

        sampleSessions.forEach { (ago, group, sets) ->
            saveWorkout(
                muscleGroup = group,
                durationMinutes = 55,
                notes = "Sesión progresiva",
                sets = sets,
                dateMillis = now - ago
            )
        }

        // Body metrics over 4 weeks showing steady fat loss & slight muscle retention/gain
        val metrics = listOf(
            BodyMetricEntity(dateMillis = now - 28 * day, weightKg = 80.2, bodyFatPct = 21.0, muscleMassKg = 36.1, energyLevel = 3),
            BodyMetricEntity(dateMillis = now - 21 * day, weightKg = 79.6, bodyFatPct = 20.5, muscleMassKg = 36.2, energyLevel = 4),
            BodyMetricEntity(dateMillis = now - 14 * day, weightKg = 79.0, bodyFatPct = 20.1, muscleMassKg = 36.3, energyLevel = 4),
            BodyMetricEntity(dateMillis = now - 7 * day, weightKg = 78.4, bodyFatPct = 19.6, muscleMassKg = 36.4, energyLevel = 4),
            BodyMetricEntity(dateMillis = now - 1 * day, weightKg = 77.9, bodyFatPct = 19.2, muscleMassKg = 36.6, energyLevel = 5)
        )
        metrics.forEach { dao.insertBodyMetric(it) }

        // Today's sample meals
        val sampleMeals = listOf(
            MealEntryEntity(dateMillis = now - 4 * 3_600_000L, mealType = "Desayuno", description = "Gallo pinto con 3 huevos y aguacate", calories = 560, proteinG = 32, carbsG = 52, fatG = 22),
            MealEntryEntity(dateMillis = now - 1 * 3_600_000L, mealType = "Almuerzo", description = "Casado de pollo a la plancha con ensalada", calories = 640, proteinG = 48, carbsG = 60, fatG = 18),
            MealEntryEntity(dateMillis = now - 1_800_000L, mealType = "Merienda", description = "Batido de proteína con banano", calories = 260, proteinG = 30, carbsG = 28, fatG = 3)
        )
        sampleMeals.forEach { dao.insertMeal(it) }

        dao.upsertUserProfile(
            UserProfileEntity(
                goal = "Pérdida de peso",
                currentWeightKg = 77.9,
                targetWeightKg = 74.0,
                heightCm = 175,
                dailyCalorieGoal = 2100,
                dailyProteinGoal = 150,
                onboardingCompleted = true
            )
        )
    }

    fun exportToCsv(
        workouts: List<WorkoutWithSets>,
        metrics: List<BodyMetricEntity>,
        meals: List<MealEntryEntity>
    ): String {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        val sb = StringBuilder()
        sb.appendLine("tipo,fecha,categoria,detalle,valor1,valor2,valor3,valor4")

        workouts.sortedBy { it.session.dateMillis }.forEach { workout ->
            val date = dateFormat.format(Date(workout.session.dateMillis))
            workout.sets.forEach { set ->
                val oneRm = FitnessAnalytics.formatOneDecimal(FitnessAnalytics.estimate1RM(set.weightKg, set.reps))
                val volume = FitnessAnalytics.formatOneDecimal(FitnessAnalytics.calculateVolume(set.weightKg, set.reps, set.sets))
                sb.appendLine("gym,$date,${csvEscape(set.muscleGroup)},${csvEscape(set.exerciseName)},${set.weightKg}kg,${set.sets}x${set.reps},1RM:$oneRm,Vol:$volume")
            }
        }

        metrics.sortedBy { it.dateMillis }.forEach { m ->
            val date = dateFormat.format(Date(m.dateMillis))
            sb.appendLine("corporal,$date,medicion,${csvEscape(m.notes)},peso:${m.weightKg},grasa:${m.bodyFatPct ?: ""},musculo:${m.muscleMassKg ?: ""},energia:${m.energyLevel}")
        }

        meals.sortedBy { it.dateMillis }.forEach { meal ->
            val date = dateFormat.format(Date(meal.dateMillis))
            sb.appendLine("comida,$date,${csvEscape(meal.mealType)},${csvEscape(meal.description)},kcal:${meal.calories},P:${meal.proteinG},C:${meal.carbsG},G:${meal.fatG}")
        }

        return sb.toString()
    }

    private fun csvEscape(value: String): String {
        val clean = value.replace("\"", "\"\"").replace("\n", " ")
        return "\"$clean\""
    }
}
