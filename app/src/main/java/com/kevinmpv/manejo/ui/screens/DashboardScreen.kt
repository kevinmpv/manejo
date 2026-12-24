package com.kevinmpv.manejo.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoGraph
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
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
import com.kevinmpv.manejo.ui.components.MetricLineChart
import com.kevinmpv.manejo.ui.components.MuscleVolumeBars
import com.kevinmpv.manejo.ui.theme.AmberAccent
import com.kevinmpv.manejo.ui.theme.EmeraldPrimary
import com.kevinmpv.manejo.ui.theme.RoseAlert
import com.kevinmpv.manejo.ui.theme.SkyAccent
import kotlin.math.roundToInt

@Composable
fun DashboardScreen(
    state: ManejoUiState,
    onSelectExercise: (String) -> Unit,
    onGoToCheckIn: () -> Unit,
    onLoadSampleData: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showVolumeChart by remember { mutableStateOf(false) }
    val hasAnyData = state.workouts.isNotEmpty() || state.bodyMetrics.isNotEmpty() || state.meals.isNotEmpty()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Manejo",
                    style = MaterialTheme.typography.headlineLarge
                )
                Text(
                    text = "Meta: ${state.profile.goal}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = EmeraldPrimary
                )
            }
            Button(onClick = onGoToCheckIn) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Registrar")
            }
        }

        if (!hasAnyData) {
            EmptyDashboardCard(
                onGoToCheckIn = onGoToCheckIn,
                onLoadSampleData = onLoadSampleData
            )
        }

        // KPI Grid (2x2)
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
                accentColor = EmeraldPrimary,
                modifier = Modifier.weight(1f)
            )
            KpiCard(
                title = "Sesiones 7d",
                value = "${state.weeklyVolume.sessionsLast7Days}",
                subtitle = "${state.workouts.size} en total",
                icon = Icons.Default.AutoGraph,
                accentColor = SkyAccent,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val weightVal = state.weightTrend.latestWeightKg?.let {
                "${FitnessAnalytics.formatOneDecimal(it)} kg"
            } ?: "—"
            val weightSub = state.weightTrend.weeklyRateKg?.let {
                val sign = if (it >= 0) "+" else ""
                "$sign${FitnessAnalytics.formatOneDecimal(it)} kg/sem"
            } ?: "Meta: ${FitnessAnalytics.formatOneDecimal(state.profile.targetWeightKg)} kg"
            KpiCard(
                title = "Peso actual",
                value = weightVal,
                subtitle = weightSub,
                icon = Icons.Default.MonitorWeight,
                accentColor = if ((state.weightTrend.weeklyRateKg ?: 0.0) <= 0.0) EmeraldPrimary else AmberAccent,
                modifier = Modifier.weight(1f)
            )
            val muscleVal = state.muscleTrend.latestMuscleKg?.let {
                "${FitnessAnalytics.formatOneDecimal(it)} kg"
            } ?: "—"
            val muscleSub = state.muscleTrend.totalDeltaKg?.let {
                val sign = if (it >= 0) "+" else ""
                "$sign${FitnessAnalytics.formatOneDecimal(it)} kg total"
            } ?: "Opcional en chequeo"
            KpiCard(
                title = "Masa muscular",
                value = muscleVal,
                subtitle = muscleSub,
                icon = Icons.Default.TrendingUp,
                accentColor = SkyAccent,
                modifier = Modifier.weight(1f)
            )
        }

        // Insights
        if (state.insights.isNotEmpty()) {
            SectionCard(title = "Análisis automático", icon = Icons.Default.Lightbulb) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    state.insights.forEach { insight ->
                        InsightRow(insight)
                    }
                }
            }
        }

        // Exercise Progress (1RM & Volume)
        SectionCard(title = "Progreso de gym (1RM / Volumen)", icon = Icons.Default.FitnessCenter) {
            if (state.exerciseOptions.isEmpty()) {
                Text(
                    "Registra tu primer entrenamiento en Preguntas para ver tu evolución de 1RM y volumen.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                // Exercise selector chips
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
                                selectedContainerColor = EmeraldPrimary.copy(alpha = 0.22f),
                                selectedLabelColor = EmeraldPrimary
                            )
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !showVolumeChart,
                        onClick = { showVolumeChart = false },
                        label = { Text("1RM estimado") }
                    )
                    FilterChip(
                        selected = showVolumeChart,
                        onClick = { showVolumeChart = true },
                        label = { Text("Volumen") }
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))

                val series = state.selectedExerciseSeries
                val chartPoints = series.map {
                    ChartSeriesPoint(
                        dateMillis = it.dateMillis,
                        value = if (showVolumeChart) it.totalVolumeKg else it.estimated1RM
                    )
                }

                if (series.isNotEmpty()) {
                    val last = series.last()
                    val best = series.maxOf { it.estimated1RM }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (showVolumeChart) {
                                "Último vol.: ${FitnessAnalytics.formatNumber(last.totalVolumeKg)} kg"
                            } else {
                                "Último 1RM: ${FitnessAnalytics.formatOneDecimal(last.estimated1RM)} kg"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = EmeraldPrimary
                        )
                        Text(
                            text = "Récord 1RM: ${FitnessAnalytics.formatOneDecimal(best)} kg",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                MetricLineChart(
                    points = chartPoints,
                    lineColor = if (showVolumeChart) SkyAccent else EmeraldPrimary,
                    unitSuffix = "kg"
                )
            }
        }

        // Volume distribution by muscle group
        SectionCard(title = "Volumen por grupo muscular", icon = Icons.Default.AutoGraph) {
            MuscleVolumeBars(
                items = state.volumeByMuscleGroup,
                barColor = EmeraldPrimary
            )
        }

        // Body weight trend
        SectionCard(title = "Tendencia de peso y masa muscular", icon = Icons.Default.TrendingDown) {
            val weightPoints = state.weightTrend.points.map {
                ChartSeriesPoint(
                    dateMillis = it.dateMillis,
                    value = it.value,
                    secondaryValue = it.movingAverage
                )
            }
            Text(
                "Peso (línea azul) y promedio móvil (línea verde)",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            MetricLineChart(
                points = weightPoints,
                lineColor = SkyAccent,
                secondaryLineColor = EmeraldPrimary,
                unitSuffix = "kg"
            )
            if (state.muscleTrend.points.size >= 2) {
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    "Evolución de masa muscular",
                    style = MaterialTheme.typography.labelLarge,
                    color = EmeraldPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                MetricLineChart(
                    points = state.muscleTrend.points.map {
                        ChartSeriesPoint(dateMillis = it.dateMillis, value = it.value)
                    },
                    lineColor = EmeraldPrimary,
                    unitSuffix = "kg"
                )
            }
        }

        // Nutrition Today
        SectionCard(title = "Comidas de hoy", icon = Icons.Default.Restaurant) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MacroProgressBar(
                    label = "Calorías",
                    current = state.nutritionToday.calories,
                    goal = state.profile.dailyCalorieGoal,
                    unit = "kcal",
                    color = AmberAccent
                )
                MacroProgressBar(
                    label = "Proteína",
                    current = state.nutritionToday.proteinG,
                    goal = state.profile.dailyProteinGoal,
                    unit = "g",
                    color = EmeraldPrimary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "Carbohidratos: ${state.nutritionToday.carbsG} g",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "Grasa: ${state.nutritionToday.fatG} g",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "${state.nutritionToday.mealCount} comidas",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SkyAccent
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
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
            Text(
                "¡Bienvenido a Manejo!",
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                "Empieza respondiendo tus primeras preguntas de gym, peso o comidas, o carga un set de ejemplo para ver las gráficas en acción.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = onGoToCheckIn) {
                    Text("Empezar preguntas")
                }
                OutlinedButton(onClick = onLoadSampleData) {
                    Text("Ver ejemplo")
                }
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
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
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
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = accentColor
            )
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = EmeraldPrimary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(title, style = MaterialTheme.typography.titleLarge)
            }
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun InsightRow(insight: InsightItem) {
    val color = when (insight.tone) {
        InsightTone.POSITIVE -> EmeraldPrimary
        InsightTone.INFO -> SkyAccent
        InsightTone.ATTENTION -> RoseAlert
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = color.copy(alpha = 0.1f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = insight.title,
                style = MaterialTheme.typography.titleMedium,
                color = color
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = insight.message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
