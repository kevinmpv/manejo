package com.kevinmpv.manejo.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoGraph
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kevinmpv.manejo.domain.FitnessAnalytics
import com.kevinmpv.manejo.domain.InsightItem
import com.kevinmpv.manejo.domain.InsightTone
import com.kevinmpv.manejo.ui.ManejoUiState
import com.kevinmpv.manejo.ui.components.ChartSeriesPoint
import com.kevinmpv.manejo.ui.components.MacroProgressBar
import com.kevinmpv.manejo.ui.components.MacroSplitBar
import com.kevinmpv.manejo.ui.components.MetricLineChart
import com.kevinmpv.manejo.ui.components.MiniSparkline
import com.kevinmpv.manejo.ui.components.MuscleVolumeBars
import com.kevinmpv.manejo.ui.components.ProgressRing
import com.kevinmpv.manejo.ui.theme.MistBlue
import com.kevinmpv.manejo.ui.theme.MutedCoral
import com.kevinmpv.manejo.ui.theme.TealPrimary
import com.kevinmpv.manejo.ui.theme.WarmSand
import java.util.Calendar
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class TimeRange(val label: String, val days: Int?) {
    D7("7D", 7),
    D14("14D", 14),
    D30("30D", 30),
    ALL("Todo", null)
}

private enum class ExerciseMetricMode(val label: String) {
    ONE_RM("1RM est."),
    VOLUME("Volumen"),
    MAX_WEIGHT("Peso máx")
}

private enum class BodyMetricMode(val label: String) {
    WEIGHT("Peso"),
    MUSCLE("Músculo"),
    FAT("% Grasa")
}

@Composable
fun DashboardScreen(
    state: ManejoUiState,
    onSelectExercise: (String) -> Unit,
    onGoToCheckIn: (String?) -> Unit,
    onLoadSampleData: () -> Unit,
    modifier: Modifier = Modifier
) {
    var range by remember { mutableStateOf(TimeRange.ALL) }
    var exerciseMode by remember { mutableStateOf(ExerciseMetricMode.ONE_RM) }
    var bodyMode by remember { mutableStateOf(BodyMetricMode.WEIGHT) }
    var showMovingAvg by remember { mutableStateOf(true) }
    var selectedMuscleGroup by remember { mutableStateOf<String?>(null) }

    val now = remember(state.workouts, state.bodyMetrics) { System.currentTimeMillis() }
    val cutoff = range.days?.let { now - it * FitnessAnalytics.DAY_MILLIS }

    val filteredWorkouts = remember(state.workouts, cutoff) {
        if (cutoff == null) state.workouts else state.workouts.filter { it.session.dateMillis >= cutoff }
    }
    val filteredMetrics = remember(state.bodyMetrics, cutoff) {
        if (cutoff == null) state.bodyMetrics else state.bodyMetrics.filter { it.dateMillis >= cutoff }
    }

    val filteredVolumeByGroup = remember(filteredWorkouts) {
        FitnessAnalytics.buildVolumeByMuscleGroup(filteredWorkouts)
    }
    val groupExercises = remember(filteredWorkouts, selectedMuscleGroup) {
        val group = selectedMuscleGroup ?: return@remember emptyMap()
        val totals = mutableMapOf<String, Double>()
        filteredWorkouts.forEach { w ->
            w.sets.filter { (it.muscleGroup.ifBlank { w.session.muscleGroup }) == group }.forEach { s ->
                totals[s.exerciseName] = (totals[s.exerciseName] ?: 0.0) +
                    FitnessAnalytics.calculateVolume(s.weightKg, s.reps, s.sets)
            }
        }
        totals
    }

    val filteredExerciseSeries = remember(filteredWorkouts, state.selectedExercise) {
        state.selectedExercise?.let {
            FitnessAnalytics.buildExerciseProgressSeries(filteredWorkouts, it)
        }.orEmpty()
    }
    val filteredWeightTrend = remember(filteredMetrics) {
        FitnessAnalytics.buildWeightTrend(filteredMetrics)
    }
    val filteredMuscleTrend = remember(filteredMetrics) {
        FitnessAnalytics.buildMuscleTrend(filteredMetrics)
    }
    val fatPoints = remember(filteredMetrics) {
        filteredMetrics
            .filter { it.bodyFatPct != null }
            .sortedBy { it.dateMillis }
            .map { ChartSeriesPoint(it.dateMillis, it.bodyFatPct!!) }
    }

    val sessionVolumes = remember(filteredWorkouts) {
        filteredWorkouts.sortedBy { it.session.dateMillis }.map { FitnessAnalytics.workoutVolume(it) }
    }
    val hasAnyData = state.workouts.isNotEmpty() || state.bodyMetrics.isNotEmpty() || state.meals.isNotEmpty()

    val greeting = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "¡Buenos días!"
            in 12..18 -> "¡Buenas tardes!"
            else -> "¡Buenas noches!"
        }
    }

    val weeklySessionGoal = 4
    val weeklyGoalProgress = (state.weeklyVolume.sessionsLast7Days.toFloat() / weeklySessionGoal).coerceIn(0f, 1f)
    val weightDiffToGoal = state.weightTrend.latestWeightKg?.let { it - state.profile.targetWeightKg }

    val chartPalette = listOf(TealPrimary, MistBlue, WarmSand, MutedCoral, Color(0xFF8AB8A8), Color(0xFFB4A7D6))

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Dynamic Hero Header Card with Ring & Quick Actions
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                TealPrimary.copy(alpha = 0.16f),
                                MistBlue.copy(alpha = 0.08f),
                                Color.Transparent
                            )
                        )
                    )
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "$greeting · Manejo",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "Meta: ${state.profile.goal}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TealPrimary,
                                fontWeight = FontWeight.Medium
                            )
                            if (weightDiffToGoal != null) {
                                val label = if (abs(weightDiffToGoal) < 0.2) {
                                    "¡En tu peso meta!"
                                } else {
                                    "A ${FitnessAnalytics.formatOneDecimal(abs(weightDiffToGoal))} kg de tu meta (${FitnessAnalytics.formatOneDecimal(state.profile.targetWeightKg)} kg)"
                                }
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        ProgressRing(
                            progress = weeklyGoalProgress,
                            valueText = "${state.weeklyVolume.sessionsLast7Days}/$weeklySessionGoal",
                            label = "esta sem",
                            color = TealPrimary,
                            size = 82.dp
                        )
                    }

                    // Quick Action Pills directly on Home
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuickActionPill(
                            label = "Gym",
                            icon = Icons.Default.FitnessCenter,
                            accent = TealPrimary,
                            onClick = { onGoToCheckIn("GYM") },
                            modifier = Modifier.weight(1f)
                        )
                        QuickActionPill(
                            label = "Peso",
                            icon = Icons.Default.MonitorWeight,
                            accent = MistBlue,
                            onClick = { onGoToCheckIn("BODY") },
                            modifier = Modifier.weight(1f)
                        )
                        QuickActionPill(
                            label = "Comida",
                            icon = Icons.Default.Restaurant,
                            accent = WarmSand,
                            onClick = { onGoToCheckIn("MEAL") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Interactive Time Range Selector
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Resumen del periodo",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TimeRange.entries.forEach { option ->
                    FilterChip(
                        selected = range == option,
                        onClick = { range = option },
                        label = { Text(option.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = TealPrimary.copy(alpha = 0.22f),
                            selectedLabelColor = TealPrimary
                        )
                    )
                }
            }
        }

        if (!hasAnyData) {
            EmptyDashboardCard(
                onGoToCheckIn = { onGoToCheckIn(null) },
                onLoadSampleData = onLoadSampleData
            )
        }

        // KPI Grid (2x2) with embedded mini sparklines
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val volPct = state.weeklyVolume.changePercent?.let {
                val sign = if (it >= 0) "+" else ""
                "$sign${it.roundToInt()}% vs sem ant."
            } ?: "${state.weeklyVolume.totalSetsLast7Days} series (7d)"
            KpiCard(
                title = "Volumen 7 días",
                value = "${FitnessAnalytics.formatNumber(state.weeklyVolume.currentWeekVolumeKg)} kg",
                subtitle = volPct,
                icon = Icons.Default.FitnessCenter,
                accentColor = TealPrimary,
                sparklineValues = sessionVolumes,
                modifier = Modifier.weight(1f)
            )
            KpiCard(
                title = "Sesiones (${range.label})",
                value = "${filteredWorkouts.size}",
                subtitle = "${state.weeklyVolume.sessionsLast7Days} últimos 7d",
                icon = Icons.Default.AutoGraph,
                accentColor = MistBlue,
                sparklineValues = emptyList(),
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val weightVal = filteredWeightTrend.latestWeightKg?.let {
                "${FitnessAnalytics.formatOneDecimal(it)} kg"
            } ?: "—"
            val weightSub = filteredWeightTrend.weeklyRateKg?.let {
                val sign = if (it >= 0) "+" else ""
                "$sign${FitnessAnalytics.formatOneDecimal(it)} kg/sem"
            } ?: "Meta: ${FitnessAnalytics.formatOneDecimal(state.profile.targetWeightKg)} kg"
            KpiCard(
                title = "Peso actual",
                value = weightVal,
                subtitle = weightSub,
                icon = Icons.Default.MonitorWeight,
                accentColor = WarmSand,
                sparklineValues = filteredWeightTrend.points.map { it.value },
                modifier = Modifier.weight(1f)
            )
            val muscleVal = filteredMuscleTrend.latestMuscleKg?.let {
                "${FitnessAnalytics.formatOneDecimal(it)} kg"
            } ?: "—"
            val muscleSub = filteredMuscleTrend.totalDeltaKg?.let {
                val sign = if (it >= 0) "+" else ""
                "$sign${FitnessAnalytics.formatOneDecimal(it)} kg total"
            } ?: "Opcional en chequeo"
            KpiCard(
                title = "Masa muscular",
                value = muscleVal,
                subtitle = muscleSub,
                icon = Icons.AutoMirrored.Filled.TrendingUp,
                accentColor = TealPrimary,
                sparklineValues = filteredMuscleTrend.points.map { it.value },
                modifier = Modifier.weight(1f)
            )
        }

        // Insights
        if (state.insights.isNotEmpty()) {
            SectionCard(title = "Análisis automático", icon = Icons.Default.Lightbulb) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    state.insights.forEach { insight ->
                        InsightPillCard(insight)
                    }
                }
            }
        }

        // Interactive Exercise Progress (1RM / Volume / Max Weight)
        SectionCard(title = "Progreso de gym", icon = Icons.Default.FitnessCenter) {
            if (state.exerciseOptions.isEmpty()) {
                Text(
                    "Registra tu primer entrenamiento en Preguntas para ver tu evolución interactiva.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    state.exerciseOptions.forEach { exercise ->
                        FilterChip(
                            selected = exercise == state.selectedExercise,
                            onClick = { onSelectExercise(exercise) },
                            label = { Text(exercise) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = TealPrimary.copy(alpha = 0.22f),
                                selectedLabelColor = TealPrimary
                            )
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExerciseMetricMode.entries.forEach { mode ->
                        FilterChip(
                            selected = exerciseMode == mode,
                            onClick = { exerciseMode = mode },
                            label = { Text(mode.label) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))

                AnimatedContent(targetState = Pair(state.selectedExercise, exerciseMode), label = "ex_chart") { (_, mode) ->
                    val chartPoints = filteredExerciseSeries.map { p ->
                        val v = when (mode) {
                            ExerciseMetricMode.ONE_RM -> p.estimated1RM
                            ExerciseMetricMode.VOLUME -> p.totalVolumeKg
                            ExerciseMetricMode.MAX_WEIGHT -> p.bestWeightKg
                        }
                        ChartSeriesPoint(
                            dateMillis = p.dateMillis,
                            value = v,
                            detail = "${FitnessAnalytics.formatOneDecimal(p.bestWeightKg)} kg · ${p.bestReps} reps · RPE ${FitnessAnalytics.formatOneDecimal(p.averageRpe)}"
                        )
                    }
                    val color = when (mode) {
                        ExerciseMetricMode.ONE_RM -> TealPrimary
                        ExerciseMetricMode.VOLUME -> MistBlue
                        ExerciseMetricMode.MAX_WEIGHT -> WarmSand
                    }
                    MetricLineChart(
                        points = chartPoints,
                        lineColor = color,
                        unitSuffix = "kg"
                    )
                }
            }
        }

        // Interactive Volume distribution by muscle group
        SectionCard(title = "Volumen por grupo muscular", icon = Icons.Default.AutoGraph) {
            Text(
                "Toca un grupo muscular para ver el desglose de ejercicios.",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            MuscleVolumeBars(
                items = filteredVolumeByGroup,
                palette = chartPalette,
                selectedGroup = selectedMuscleGroup,
                onSelectGroup = { selectedMuscleGroup = it },
                exercisesByGroup = groupExercises
            )
        }

        // Unified Body Composition Card (Weight / Muscle / Fat %)
        SectionCard(title = "Composición corporal", icon = Icons.AutoMirrored.Filled.TrendingDown) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    BodyMetricMode.entries.forEach { mode ->
                        FilterChip(
                            selected = bodyMode == mode,
                            onClick = { bodyMode = mode },
                            label = { Text(mode.label) }
                        )
                    }
                }
            }
            if (bodyMode == BodyMetricMode.WEIGHT) {
                Spacer(modifier = Modifier.height(4.dp))
                FilterChip(
                    selected = showMovingAvg,
                    onClick = { showMovingAvg = !showMovingAvg },
                    label = { Text("Promedio móvil") }
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            when (bodyMode) {
                BodyMetricMode.WEIGHT -> MetricLineChart(
                    points = filteredWeightTrend.points.map {
                        ChartSeriesPoint(
                            dateMillis = it.dateMillis,
                            value = it.value,
                            secondaryValue = if (showMovingAvg) it.movingAverage else null
                        )
                    },
                    lineColor = MistBlue,
                    secondaryLineColor = if (showMovingAvg) TealPrimary else null,
                    secondaryLabel = if (showMovingAvg) "Promedio" else null,
                    unitSuffix = "kg"
                )
                BodyMetricMode.MUSCLE -> MetricLineChart(
                    points = filteredMuscleTrend.points.map {
                        ChartSeriesPoint(dateMillis = it.dateMillis, value = it.value)
                    },
                    lineColor = TealPrimary,
                    unitSuffix = "kg"
                )
                BodyMetricMode.FAT -> MetricLineChart(
                    points = fatPoints,
                    lineColor = WarmSand,
                    unitSuffix = "%"
                )
            }
        }

        // Nutrition Today with Stacked Macro Bar
        SectionCard(title = "Comidas de hoy", icon = Icons.Default.Restaurant) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MacroProgressBar(
                    label = "Calorías",
                    current = state.nutritionToday.calories,
                    goal = state.profile.dailyCalorieGoal,
                    unit = "kcal",
                    color = WarmSand
                )
                MacroProgressBar(
                    label = "Proteína",
                    current = state.nutritionToday.proteinG,
                    goal = state.profile.dailyProteinGoal,
                    unit = "g",
                    color = TealPrimary
                )
                MacroSplitBar(
                    proteinG = state.nutritionToday.proteinG,
                    carbsG = state.nutritionToday.carbsG,
                    fatG = state.nutritionToday.fatG,
                    proteinColor = TealPrimary,
                    carbsColor = MistBlue,
                    fatColor = WarmSand
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "● Proteína ${state.nutritionToday.proteinG}g",
                        style = MaterialTheme.typography.labelMedium,
                        color = TealPrimary
                    )
                    Text(
                        "● Carbos ${state.nutritionToday.carbsG}g",
                        style = MaterialTheme.typography.labelMedium,
                        color = MistBlue
                    )
                    Text(
                        "● Grasa ${state.nutritionToday.fatG}g",
                        style = MaterialTheme.typography.labelMedium,
                        color = WarmSand
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
    }
}

@Composable
private fun QuickActionPill(
    label: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Add, contentDescription = null, tint = accent, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.width(3.dp))
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.width(5.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = accent)
        }
    }
}

@Composable
private fun EmptyDashboardCard(
    onGoToCheckIn: () -> Unit,
    onLoadSampleData: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        )
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("¡Bienvenido a Manejo!", style = MaterialTheme.typography.titleLarge)
            Text(
                "Empieza respondiendo tus primeras preguntas de gym, peso o comidas, o carga un set de ejemplo para ver las gráficas interactivas.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = onGoToCheckIn) { Text("Empezar preguntas") }
                OutlinedButton(onClick = onLoadSampleData) { Text("Ver ejemplo") }
            }
        }
    }
}

@Composable
private fun KpiCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    sparklineValues: List<Double>,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
    ) {
        Column(modifier = Modifier.padding(13.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(2.dp))
            Text(subtitle, style = MaterialTheme.typography.labelMedium, color = accentColor)
            if (sparklineValues.size >= 2) {
                Spacer(modifier = Modifier.height(6.dp))
                MiniSparkline(values = sparklineValues, color = accentColor)
            }
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = TealPrimary,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(title, style = MaterialTheme.typography.titleLarge)
            }
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun InsightPillCard(insight: InsightItem) {
    val color = when (insight.tone) {
        InsightTone.POSITIVE -> TealPrimary
        InsightTone.INFO -> MistBlue
        InsightTone.ATTENTION -> MutedCoral
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = color.copy(alpha = 0.11f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.30f)),
        modifier = Modifier.width(248.dp)
    ) {
        Column(modifier = Modifier.padding(13.dp)) {
            Text(
                text = insight.title,
                style = MaterialTheme.typography.titleMedium,
                color = color
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = insight.message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
