package com.kevinmpv.manejo.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.kevinmpv.manejo.data.model.BodyMetricEntity
import com.kevinmpv.manejo.data.model.MealEntryEntity
import com.kevinmpv.manejo.data.model.UserProfileEntity
import com.kevinmpv.manejo.data.model.WorkoutSessionEntity
import com.kevinmpv.manejo.data.model.WorkoutWithSets
import com.kevinmpv.manejo.data.repository.DraftExerciseSet
import com.kevinmpv.manejo.data.repository.ManejoRepository
import com.kevinmpv.manejo.domain.DailyNutritionSummary
import com.kevinmpv.manejo.domain.ExerciseDataPoint
import com.kevinmpv.manejo.domain.FitnessAnalytics
import com.kevinmpv.manejo.domain.InsightItem
import com.kevinmpv.manejo.domain.MuscleGroupVolume
import com.kevinmpv.manejo.domain.MuscleTrendSummary
import com.kevinmpv.manejo.domain.WeeklyVolumeSummary
import com.kevinmpv.manejo.domain.WeightTrendSummary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

data class ManejoUiState(
    val workouts: List<WorkoutWithSets> = emptyList(),
    val bodyMetrics: List<BodyMetricEntity> = emptyList(),
    val meals: List<MealEntryEntity> = emptyList(),
    val profile: UserProfileEntity = UserProfileEntity(),
    val exerciseOptions: List<String> = emptyList(),
    val selectedExercise: String? = null,
    val selectedExerciseSeries: List<ExerciseDataPoint> = emptyList(),
    val weeklyVolume: WeeklyVolumeSummary = WeeklyVolumeSummary(0.0, 0.0, null, 0, 0),
    val volumeByMuscleGroup: List<MuscleGroupVolume> = emptyList(),
    val weightTrend: WeightTrendSummary = WeightTrendSummary(emptyList(), null, null, null, null),
    val muscleTrend: MuscleTrendSummary = MuscleTrendSummary(emptyList(), null, null),
    val nutritionToday: DailyNutritionSummary = DailyNutritionSummary(0, 0, 0, 0, 0),
    val insights: List<InsightItem> = emptyList(),
    val toastMessage: String? = null
)

class ManejoViewModel(private val repository: ManejoRepository) : ViewModel() {

    private val selectedExerciseFlow = MutableStateFlow<String?>(null)
    private val toastFlow = MutableStateFlow<String?>(null)

    val uiState: StateFlow<ManejoUiState> = combine(
        repository.workouts,
        repository.bodyMetrics,
        repository.meals,
        repository.userProfile,
        selectedExerciseFlow,
        toastFlow
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val workouts = values[0] as List<WorkoutWithSets>
        @Suppress("UNCHECKED_CAST")
        val metrics = values[1] as List<BodyMetricEntity>
        @Suppress("UNCHECKED_CAST")
        val meals = values[2] as List<MealEntryEntity>
        val profile = values[3] as UserProfileEntity
        val requestedExercise = values[4] as String?
        val toast = values[5] as String?

        val now = System.currentTimeMillis()
        val (dayStart, dayEnd) = todayBounds(now)

        val exerciseOptions = FitnessAnalytics.uniqueExercises(workouts)
        val activeExercise = requestedExercise?.takeIf { it in exerciseOptions }
            ?: exerciseOptions.firstOrNull()

        val exerciseSeries = activeExercise?.let {
            FitnessAnalytics.buildExerciseProgressSeries(workouts, it)
        }.orEmpty()

        val weeklyVolume = FitnessAnalytics.buildWeeklyVolumeSummary(workouts, now)
        val muscleGroups = FitnessAnalytics.buildVolumeByMuscleGroup(workouts)
        val weightTrend = FitnessAnalytics.buildWeightTrend(metrics)
        val muscleTrend = FitnessAnalytics.buildMuscleTrend(metrics)
        val nutritionToday = FitnessAnalytics.buildDailyNutritionSummary(meals, dayStart, dayEnd)
        val insights = FitnessAnalytics.generateInsights(
            workouts = workouts,
            weightTrend = weightTrend,
            muscleTrend = muscleTrend,
            nutritionToday = nutritionToday,
            profile = profile,
            selectedExercise = activeExercise,
            nowMillis = now
        )

        ManejoUiState(
            workouts = workouts,
            bodyMetrics = metrics,
            meals = meals,
            profile = profile,
            exerciseOptions = exerciseOptions,
            selectedExercise = activeExercise,
            selectedExerciseSeries = exerciseSeries,
            weeklyVolume = weeklyVolume,
            volumeByMuscleGroup = muscleGroups,
            weightTrend = weightTrend,
            muscleTrend = muscleTrend,
            nutritionToday = nutritionToday,
            insights = insights,
            toastMessage = toast
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ManejoUiState()
    )

    fun selectExercise(exerciseName: String) {
        selectedExerciseFlow.value = exerciseName
    }

    fun clearToast() {
        toastFlow.value = null
    }

    fun saveWorkout(
        muscleGroup: String,
        durationMinutes: Int,
        notes: String,
        sets: List<DraftExerciseSet>
    ) {
        if (sets.isEmpty()) return
        viewModelScope.launch {
            repository.saveWorkout(
                muscleGroup = muscleGroup,
                durationMinutes = durationMinutes,
                notes = notes,
                sets = sets
            )
            selectedExerciseFlow.value = sets.first().exerciseName
            toastFlow.value = "Entrenamiento guardado (${sets.size} ${if (sets.size == 1) "ejercicio" else "ejercicios"})"
        }
    }

    fun deleteWorkout(session: WorkoutSessionEntity) {
        viewModelScope.launch {
            repository.deleteWorkout(session)
            toastFlow.value = "Sesión eliminada"
        }
    }

    fun saveBodyMetric(
        weightKg: Double,
        bodyFatPct: Double?,
        muscleMassKg: Double?,
        energyLevel: Int,
        notes: String
    ) {
        viewModelScope.launch {
            repository.saveBodyMetric(
                BodyMetricEntity(
                    dateMillis = System.currentTimeMillis(),
                    weightKg = weightKg,
                    bodyFatPct = bodyFatPct,
                    muscleMassKg = muscleMassKg,
                    energyLevel = energyLevel,
                    notes = notes
                )
            )
            toastFlow.value = "Chequeo corporal guardado"
        }
    }

    fun deleteBodyMetric(metric: BodyMetricEntity) {
        viewModelScope.launch {
            repository.deleteBodyMetric(metric)
            toastFlow.value = "Medición eliminada"
        }
    }

    fun saveMeal(
        mealType: String,
        description: String,
        calories: Int,
        proteinG: Int,
        carbsG: Int,
        fatG: Int
    ) {
        viewModelScope.launch {
            repository.saveMeal(
                MealEntryEntity(
                    dateMillis = System.currentTimeMillis(),
                    mealType = mealType,
                    description = description.ifBlank { mealType },
                    calories = calories,
                    proteinG = proteinG,
                    carbsG = carbsG,
                    fatG = fatG
                )
            )
            toastFlow.value = "$mealType registrado ($calories kcal)"
        }
    }

    fun deleteMeal(meal: MealEntryEntity) {
        viewModelScope.launch {
            repository.deleteMeal(meal)
            toastFlow.value = "Comida eliminada"
        }
    }

    fun saveProfile(profile: UserProfileEntity) {
        viewModelScope.launch {
            repository.saveUserProfile(profile.copy(onboardingCompleted = true))
            toastFlow.value = "Metas actualizadas"
        }
    }

    fun loadSampleData() {
        viewModelScope.launch {
            repository.clearAllData()
            repository.loadSampleData()
            toastFlow.value = "Datos de ejemplo cargados"
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            repository.clearAllData()
            toastFlow.value = "Historial borrado"
        }
    }

    fun buildExportCsv(): String {
        val state = uiState.value
        return repository.exportToCsv(state.workouts, state.bodyMetrics, state.meals)
    }

    private fun todayBounds(nowMillis: Long): Pair<Long, Long> {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val start = cal.timeInMillis
        cal.add(Calendar.DAY_OF_YEAR, 1)
        val end = cal.timeInMillis - 1
        return start to end
    }

    class Factory(private val repository: ManejoRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ManejoViewModel(repository) as T
        }
    }
}
