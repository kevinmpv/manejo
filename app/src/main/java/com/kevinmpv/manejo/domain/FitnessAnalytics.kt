package com.kevinmpv.manejo.domain

import com.kevinmpv.manejo.data.model.BodyMetricEntity
import com.kevinmpv.manejo.data.model.MealEntryEntity
import com.kevinmpv.manejo.data.model.UserProfileEntity
import com.kevinmpv.manejo.data.model.WorkoutWithSets
import java.util.Locale
import kotlin.math.roundToInt

data class ExerciseDataPoint(
    val dateMillis: Long,
    val bestWeightKg: Double,
    val bestReps: Int,
    val estimated1RM: Double,
    val totalVolumeKg: Double,
    val averageRpe: Double
)

data class WeeklyVolumeSummary(
    val currentWeekVolumeKg: Double,
    val previousWeekVolumeKg: Double,
    val changePercent: Double?,
    val sessionsLast7Days: Int,
    val totalSetsLast7Days: Int
)

data class MuscleGroupVolume(
    val muscleGroup: String,
    val totalVolumeKg: Double,
    val share: Float
)

data class TrendPoint(
    val dateMillis: Long,
    val value: Double,
    val movingAverage: Double
)

data class WeightTrendSummary(
    val points: List<TrendPoint>,
    val latestWeightKg: Double?,
    val startWeightKg: Double?,
    val totalDeltaKg: Double?,
    val weeklyRateKg: Double?
)

data class MuscleTrendSummary(
    val points: List<TrendPoint>,
    val latestMuscleKg: Double?,
    val totalDeltaKg: Double?
)

data class DailyNutritionSummary(
    val calories: Int,
    val proteinG: Int,
    val carbsG: Int,
    val fatG: Int,
    val mealCount: Int
)

enum class InsightTone {
    POSITIVE,
    INFO,
    ATTENTION
}

data class InsightItem(
    val title: String,
    val message: String,
    val tone: InsightTone
)

object ExerciseCatalog {
    val muscleGroups = listOf(
        "Pecho",
        "Espalda",
        "Pierna",
        "Hombro",
        "Bíceps",
        "Tríceps",
        "Core",
        "Full Body"
    )

    val exercisesByGroup: Map<String, List<String>> = mapOf(
        "Pecho" to listOf("Press banca", "Press inclinado", "Aperturas con mancuernas", "Fondos en paralelas", "Cruce de poleas"),
        "Espalda" to listOf("Dominadas", "Remo con barra", "Jalón al pecho", "Remo con mancuerna", "Peso muerto"),
        "Pierna" to listOf("Sentadilla", "Prensa de piernas", "Peso muerto rumano", "Zancadas", "Extensión de cuádriceps", "Curl femoral"),
        "Hombro" to listOf("Press militar", "Elevaciones laterales", "Face pull", "Press Arnold"),
        "Bíceps" to listOf("Curl con barra", "Curl con mancuernas", "Curl martillo"),
        "Tríceps" to listOf("Extensión en polea", "Press francés", "Fondos cerrados"),
        "Core" to listOf("Plancha con lastre", "Crunch en polea", "Elevación de piernas"),
        "Full Body" to listOf("Sentadilla", "Press banca", "Peso muerto", "Dominadas", "Press militar")
    )

    val mealTypes = listOf("Desayuno", "Almuerzo", "Cena", "Merienda")

    val goals = listOf("Pérdida de peso", "Ganar músculo", "Recomposición", "Mantenimiento")

    fun suggestionsFor(group: String): List<String> =
        exercisesByGroup[group] ?: exercisesByGroup["Full Body"].orEmpty()
}

object FitnessAnalytics {

    const val DAY_MILLIS = 86_400_000L

    /**
     * Epley 1RM formula: weight * (1 + reps / 30).
     * Returns weight directly for 1 rep, and 0.0 for non-positive inputs.
     */
    fun estimate1RM(weightKg: Double, reps: Int): Double {
        if (weightKg <= 0.0 || reps <= 0) return 0.0
        if (reps == 1) return weightKg
        return weightKg * (1.0 + reps / 30.0)
    }

    fun calculateVolume(weightKg: Double, reps: Int, sets: Int): Double {
        if (weightKg <= 0.0 || reps <= 0 || sets <= 0) return 0.0
        return weightKg * reps * sets
    }

    fun workoutVolume(workout: WorkoutWithSets): Double =
        workout.sets.sumOf { calculateVolume(it.weightKg, it.reps, it.sets) }

    fun workoutTotalSets(workout: WorkoutWithSets): Int =
        workout.sets.sumOf { it.sets.coerceAtLeast(0) }

    fun uniqueExercises(workouts: List<WorkoutWithSets>): List<String> {
        val counts = mutableMapOf<String, Int>()
        workouts.forEach { workout ->
            workout.sets.forEach { set ->
                counts[set.exerciseName] = (counts[set.exerciseName] ?: 0) + 1
            }
        }
        return counts.entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .map { it.key }
    }

    fun buildExerciseProgressSeries(
        workouts: List<WorkoutWithSets>,
        exerciseName: String
    ): List<ExerciseDataPoint> {
        return workouts
            .sortedBy { it.session.dateMillis }
            .mapNotNull { workout ->
                val matching = workout.sets.filter {
                    it.exerciseName.equals(exerciseName, ignoreCase = true)
                }
                if (matching.isEmpty()) return@mapNotNull null
                val bestBy1RM = matching.maxBy { estimate1RM(it.weightKg, it.reps) }
                ExerciseDataPoint(
                    dateMillis = workout.session.dateMillis,
                    bestWeightKg = matching.maxOf { it.weightKg },
                    bestReps = bestBy1RM.reps,
                    estimated1RM = estimate1RM(bestBy1RM.weightKg, bestBy1RM.reps),
                    totalVolumeKg = matching.sumOf { calculateVolume(it.weightKg, it.reps, it.sets) },
                    averageRpe = matching.map { it.rpe }.average()
                )
            }
    }

    fun buildWeeklyVolumeSummary(
        workouts: List<WorkoutWithSets>,
        nowMillis: Long
    ): WeeklyVolumeSummary {
        val currentStart = nowMillis - 7 * DAY_MILLIS
        val previousStart = nowMillis - 14 * DAY_MILLIS

        val currentWorkouts = workouts.filter { it.session.dateMillis in currentStart..nowMillis }
        val previousWorkouts = workouts.filter { it.session.dateMillis in previousStart until currentStart }

        val currentVol = currentWorkouts.sumOf { workoutVolume(it) }
        val previousVol = previousWorkouts.sumOf { workoutVolume(it) }

        val changePct = if (previousVol > 0.0) {
            ((currentVol - previousVol) / previousVol) * 100.0
        } else {
            null
        }

        return WeeklyVolumeSummary(
            currentWeekVolumeKg = currentVol,
            previousWeekVolumeKg = previousVol,
            changePercent = changePct,
            sessionsLast7Days = currentWorkouts.size,
            totalSetsLast7Days = currentWorkouts.sumOf { workoutTotalSets(it) }
        )
    }

    fun buildVolumeByMuscleGroup(workouts: List<WorkoutWithSets>): List<MuscleGroupVolume> {
        val totals = mutableMapOf<String, Double>()
        workouts.forEach { workout ->
            workout.sets.forEach { set ->
                val group = set.muscleGroup.ifBlank { workout.session.muscleGroup }
                totals[group] = (totals[group] ?: 0.0) + calculateVolume(set.weightKg, set.reps, set.sets)
            }
        }
        val grandTotal = totals.values.sum()
        if (grandTotal <= 0.0) return emptyList()
        return totals.entries
            .sortedByDescending { it.value }
            .map { (group, vol) ->
                MuscleGroupVolume(
                    muscleGroup = group,
                    totalVolumeKg = vol,
                    share = (vol / grandTotal).toFloat()
                )
            }
    }

    fun buildWeightTrend(metrics: List<BodyMetricEntity>): WeightTrendSummary {
        val sorted = metrics.sortedBy { it.dateMillis }
        if (sorted.isEmpty()) {
            return WeightTrendSummary(emptyList(), null, null, null, null)
        }
        val points = sorted.mapIndexed { index, item ->
            val windowStart = (index - 2).coerceAtLeast(0)
            val avg = sorted.subList(windowStart, index + 1).map { it.weightKg }.average()
            TrendPoint(
                dateMillis = item.dateMillis,
                value = item.weightKg,
                movingAverage = avg
            )
        }
        val first = sorted.first()
        val last = sorted.last()
        val delta = last.weightKg - first.weightKg
        val daysSpan = ((last.dateMillis - first.dateMillis).toDouble() / DAY_MILLIS)
        val weeklyRate = if (daysSpan >= 3.0) (delta / daysSpan) * 7.0 else null

        return WeightTrendSummary(
            points = points,
            latestWeightKg = last.weightKg,
            startWeightKg = first.weightKg,
            totalDeltaKg = delta,
            weeklyRateKg = weeklyRate
        )
    }

    fun buildMuscleTrend(metrics: List<BodyMetricEntity>): MuscleTrendSummary {
        val sorted = metrics
            .filter { it.muscleMassKg != null }
            .sortedBy { it.dateMillis }
        if (sorted.isEmpty()) {
            return MuscleTrendSummary(emptyList(), null, null)
        }
        val points = sorted.mapIndexed { index, item ->
            val windowStart = (index - 2).coerceAtLeast(0)
            val avg = sorted.subList(windowStart, index + 1).mapNotNull { it.muscleMassKg }.average()
            TrendPoint(
                dateMillis = item.dateMillis,
                value = item.muscleMassKg!!,
                movingAverage = avg
            )
        }
        val delta = sorted.last().muscleMassKg!! - sorted.first().muscleMassKg!!
        return MuscleTrendSummary(
            points = points,
            latestMuscleKg = sorted.last().muscleMassKg,
            totalDeltaKg = delta
        )
    }

    fun buildDailyNutritionSummary(
        meals: List<MealEntryEntity>,
        dayStartMillis: Long,
        dayEndMillis: Long
    ): DailyNutritionSummary {
        val todays = meals.filter { it.dateMillis in dayStartMillis..dayEndMillis }
        return DailyNutritionSummary(
            calories = todays.sumOf { it.calories },
            proteinG = todays.sumOf { it.proteinG },
            carbsG = todays.sumOf { it.carbsG },
            fatG = todays.sumOf { it.fatG },
            mealCount = todays.size
        )
    }

    fun generateInsights(
        workouts: List<WorkoutWithSets>,
        weightTrend: WeightTrendSummary,
        muscleTrend: MuscleTrendSummary,
        nutritionToday: DailyNutritionSummary,
        profile: UserProfileEntity,
        selectedExercise: String?,
        nowMillis: Long
    ): List<InsightItem> {
        val insights = mutableListOf<InsightItem>()
        val weekly = buildWeeklyVolumeSummary(workouts, nowMillis)

        if (weekly.sessionsLast7Days > 0) {
            val pctText = weekly.changePercent?.let {
                val sign = if (it >= 0) "+" else ""
                " ($sign${it.roundToInt()}% vs semana anterior)"
            }.orEmpty()
            insights += InsightItem(
                title = "Volumen semanal activo",
                message = "Llevas ${weekly.sessionsLast7Days} ${if (weekly.sessionsLast7Days == 1) "sesión" else "sesiones"} y ${formatNumber(weekly.currentWeekVolumeKg)} kg totales$pctText.",
                tone = if ((weekly.changePercent ?: 0.0) >= 0) InsightTone.POSITIVE else InsightTone.INFO
            )
        } else {
            insights += InsightItem(
                title = "Arranca tu semana en el gym",
                message = "Responde el check-in guiado de entrenamiento para calcular tu volumen y 1RM estimado.",
                tone = InsightTone.INFO
            )
        }

        if (!selectedExercise.isNullOrBlank()) {
            val series = buildExerciseProgressSeries(workouts, selectedExercise)
            if (series.size >= 2) {
                val delta = series.last().estimated1RM - series.first().estimated1RM
                if (delta > 0.2) {
                    insights += InsightItem(
                        title = "Fuerza en alza: $selectedExercise",
                        message = "Tu 1RM estimado subió +${formatOneDecimal(delta)} kg (ahora en ${formatOneDecimal(series.last().estimated1RM)} kg).",
                        tone = InsightTone.POSITIVE
                    )
                } else if (delta < -0.5) {
                    insights += InsightItem(
                        title = "Atención en $selectedExercise",
                        message = "Tu 1RM estimado bajó ${formatOneDecimal(delta)} kg. Revisa tu descanso, calorías o RPE.",
                        tone = InsightTone.ATTENTION
                    )
                }
            }
        }

        val rate = weightTrend.weeklyRateKg
        if (rate != null) {
            val sign = if (rate >= 0) "+" else ""
            val isWeightLossGoal = profile.goal.contains("Pérdida", ignoreCase = true)
            val message = when {
                isWeightLossGoal && rate in -0.8..-0.2 ->
                    "Ritmo ideal de pérdida de peso: ${sign}${formatOneDecimal(rate)} kg/semana."
                isWeightLossGoal && rate < -0.8 ->
                    "Estás bajando rápido (${formatOneDecimal(rate)} kg/semana). Vigila tu proteína para proteger masa muscular."
                isWeightLossGoal && rate > 0.0 ->
                    "Tu peso va en +${formatOneDecimal(rate)} kg/semana. Revisa tu balance calórico diario."
                else ->
                    "Tendencia actual de peso: ${sign}${formatOneDecimal(rate)} kg/semana."
            }
            val tone = if (isWeightLossGoal && rate in -0.8..-0.2) InsightTone.POSITIVE
            else if (isWeightLossGoal && (rate < -0.8 || rate > 0.1)) InsightTone.ATTENTION
            else InsightTone.INFO
            insights += InsightItem(
                title = "Tendencia de peso",
                message = message,
                tone = tone
            )
        }

        val muscleDelta = muscleTrend.totalDeltaKg
        if (muscleDelta != null && muscleTrend.points.size >= 2) {
            val sign = if (muscleDelta >= 0) "+" else ""
            insights += InsightItem(
                title = "Masa muscular",
                message = "Cambio registrado de ${sign}${formatOneDecimal(muscleDelta)} kg desde tu primera medición.",
                tone = if (muscleDelta >= 0) InsightTone.POSITIVE else InsightTone.ATTENTION
            )
        }

        if (nutritionToday.mealCount > 0) {
            val proteinLeft = (profile.dailyProteinGoal - nutritionToday.proteinG).coerceAtLeast(0)
            if (proteinLeft > 0) {
                insights += InsightItem(
                    title = "Proteína del día",
                    message = "Llevas ${nutritionToday.proteinG} g / ${profile.dailyProteinGoal} g. Te faltan $proteinLeft g para tu meta.",
                    tone = if (proteinLeft <= 35) InsightTone.INFO else InsightTone.ATTENTION
                )
            } else {
                insights += InsightItem(
                    title = "Meta de proteína cumplida",
                    message = "¡Excelente! Alcanzaste ${nutritionToday.proteinG} g de proteína hoy.",
                    tone = InsightTone.POSITIVE
                )
            }
        }

        return insights.take(4)
    }

    fun formatOneDecimal(value: Double): String =
        String.format(Locale.US, "%.1f", value)

    fun formatNumber(value: Double): String =
        if (value >= 1000.0) {
            String.format(Locale.US, "%,.0f", value)
        } else {
            String.format(Locale.US, "%.0f", value)
        }
}
