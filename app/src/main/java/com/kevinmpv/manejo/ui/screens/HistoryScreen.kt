package com.kevinmpv.manejo.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kevinmpv.manejo.data.model.BodyMetricEntity
import com.kevinmpv.manejo.data.model.MealEntryEntity
import com.kevinmpv.manejo.data.model.WorkoutSessionEntity
import com.kevinmpv.manejo.data.model.WorkoutWithSets
import com.kevinmpv.manejo.domain.FitnessAnalytics
import com.kevinmpv.manejo.ui.ManejoUiState
import com.kevinmpv.manejo.ui.theme.AmberAccent
import com.kevinmpv.manejo.ui.theme.EmeraldPrimary
import com.kevinmpv.manejo.ui.theme.SkyAccent
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class HistoryFilter(val label: String) {
    ALL("Todo"),
    GYM("Gym"),
    BODY("Corporal"),
    MEALS("Comidas")
}

private sealed class HistoryEntry(val timestamp: Long) {
    data class Workout(val data: WorkoutWithSets) : HistoryEntry(data.session.dateMillis)
    data class Body(val data: BodyMetricEntity) : HistoryEntry(data.dateMillis)
    data class Meal(val data: MealEntryEntity) : HistoryEntry(data.dateMillis)
}

@Composable
fun HistoryScreen(
    state: ManejoUiState,
    onDeleteWorkout: (WorkoutSessionEntity) -> Unit,
    onDeleteBodyMetric: (BodyMetricEntity) -> Unit,
    onDeleteMeal: (MealEntryEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var filter by remember { mutableStateOf(HistoryFilter.ALL) }
    val dateFormat = remember { SimpleDateFormat("dd MMM · HH:mm", Locale("es", "CR")) }

    val entries = remember(state.workouts, state.bodyMetrics, state.meals, filter) {
        buildList {
            if (filter == HistoryFilter.ALL || filter == HistoryFilter.GYM) {
                addAll(state.workouts.map { HistoryEntry.Workout(it) })
            }
            if (filter == HistoryFilter.ALL || filter == HistoryFilter.BODY) {
                addAll(state.bodyMetrics.map { HistoryEntry.Body(it) })
            }
            if (filter == HistoryFilter.ALL || filter == HistoryFilter.MEALS) {
                addAll(state.meals.map { HistoryEntry.Meal(it) })
            }
        }.sortedByDescending { it.timestamp }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp, vertical = 16.dp)
    ) {
        Text("Historial", style = MaterialTheme.typography.headlineLarge)
        Spacer(modifier = Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HistoryFilter.entries.forEach { option ->
                FilterChip(
                    selected = filter == option,
                    onClick = { filter = option },
                    label = { Text(option.label) }
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))

        if (entries.isEmpty()) {
            Text(
                text = "No hay registros en esta categoría todavía.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(entries) { entry ->
                    when (entry) {
                        is HistoryEntry.Workout -> WorkoutHistoryCard(
                            workout = entry.data,
                            dateText = dateFormat.format(Date(entry.timestamp)),
                            onDelete = { onDeleteWorkout(entry.data.session) }
                        )
                        is HistoryEntry.Body -> BodyHistoryCard(
                            metric = entry.data,
                            dateText = dateFormat.format(Date(entry.timestamp)),
                            onDelete = { onDeleteBodyMetric(entry.data) }
                        )
                        is HistoryEntry.Meal -> MealHistoryCard(
                            meal = entry.data,
                            dateText = dateFormat.format(Date(entry.timestamp)),
                            onDelete = { onDeleteMeal(entry.data) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkoutHistoryCard(
    workout: WorkoutWithSets,
    dateText: String,
    onDelete: () -> Unit
) {
    val totalVol = FitnessAnalytics.workoutVolume(workout)
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.FitnessCenter, contentDescription = null, tint = EmeraldPrimary)
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Gym · ${workout.session.muscleGroup}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "$dateText · ${workout.session.durationMinutes} min · Vol ${FitnessAnalytics.formatNumber(totalVol)} kg",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Eliminar", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            workout.sets.forEach { set ->
                val oneRm = FitnessAnalytics.formatOneDecimal(FitnessAnalytics.estimate1RM(set.weightKg, set.reps))
                Text(
                    "• ${set.exerciseName}: ${set.weightKg} kg · ${set.sets}x${set.reps} (1RM $oneRm kg)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun BodyHistoryCard(
    metric: BodyMetricEntity,
    dateText: String,
    onDelete: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.MonitorWeight, contentDescription = null, tint = SkyAccent)
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Peso: ${FitnessAnalytics.formatOneDecimal(metric.weightKg)} kg",
                    style = MaterialTheme.typography.titleMedium
                )
                val extras = buildList {
                    metric.bodyFatPct?.let { add("Grasa ${FitnessAnalytics.formatOneDecimal(it)}%") }
                    metric.muscleMassKg?.let { add("Músculo ${FitnessAnalytics.formatOneDecimal(it)} kg") }
                    add("Energía ${metric.energyLevel}/5")
                }.joinToString(" · ")
                Text(
                    "$dateText · $extras",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Eliminar", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun MealHistoryCard(
    meal: MealEntryEntity,
    dateText: String,
    onDelete: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Restaurant, contentDescription = null, tint = AmberAccent)
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "${meal.mealType}: ${meal.description}",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    "$dateText · ${meal.calories} kcal · P:${meal.proteinG}g C:${meal.carbsG}g G:${meal.fatG}g",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Eliminar", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
