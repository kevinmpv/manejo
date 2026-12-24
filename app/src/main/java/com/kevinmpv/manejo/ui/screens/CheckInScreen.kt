package com.kevinmpv.manejo.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.kevinmpv.manejo.data.repository.DraftExerciseSet
import com.kevinmpv.manejo.domain.ExerciseCatalog
import com.kevinmpv.manejo.domain.FitnessAnalytics
import com.kevinmpv.manejo.ui.theme.AmberAccent
import com.kevinmpv.manejo.ui.theme.EmeraldPrimary
import com.kevinmpv.manejo.ui.theme.SkyAccent
import kotlin.math.roundToInt

private enum class CheckInFlow {
    NONE,
    GYM,
    BODY,
    MEAL
}

@Composable
fun CheckInScreen(
    onSaveWorkout: (muscleGroup: String, durationMinutes: Int, notes: String, sets: List<DraftExerciseSet>) -> Unit,
    onSaveBodyMetric: (weightKg: Double, bodyFatPct: Double?, muscleMassKg: Double?, energyLevel: Int, notes: String) -> Unit,
    onSaveMeal: (mealType: String, description: String, calories: Int, proteinG: Int, carbsG: Int, fatG: Int) -> Unit,
    onFinishedToDashboard: () -> Unit,
    hasData: Boolean,
    onLoadSampleData: () -> Unit,
    initialFlowKey: String? = null,
    onConsumeInitialFlow: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var activeFlow by remember { mutableStateOf(CheckInFlow.NONE) }

    androidx.compose.runtime.LaunchedEffect(initialFlowKey) {
        when (initialFlowKey) {
            "GYM" -> { activeFlow = CheckInFlow.GYM; onConsumeInitialFlow() }
            "BODY" -> { activeFlow = CheckInFlow.BODY; onConsumeInitialFlow() }
            "MEAL" -> { activeFlow = CheckInFlow.MEAL; onConsumeInitialFlow() }
        }
    }

    AnimatedContent(
        targetState = activeFlow,
        label = "checkin_flow",
        modifier = modifier.fillMaxSize()
    ) { flow ->
        when (flow) {
            CheckInFlow.NONE -> CheckInHub(
                onSelectGym = { activeFlow = CheckInFlow.GYM },
                onSelectBody = { activeFlow = CheckInFlow.BODY },
                onSelectMeal = { activeFlow = CheckInFlow.MEAL },
                hasData = hasData,
                onLoadSampleData = onLoadSampleData
            )

            CheckInFlow.GYM -> GymWizard(
                onCancel = { activeFlow = CheckInFlow.NONE },
                onComplete = { group, duration, notes, sets ->
                    onSaveWorkout(group, duration, notes, sets)
                    activeFlow = CheckInFlow.NONE
                    onFinishedToDashboard()
                }
            )

            CheckInFlow.BODY -> BodyWizard(
                onCancel = { activeFlow = CheckInFlow.NONE },
                onComplete = { weight, fat, muscle, energy, notes ->
                    onSaveBodyMetric(weight, fat, muscle, energy, notes)
                    activeFlow = CheckInFlow.NONE
                    onFinishedToDashboard()
                }
            )

            CheckInFlow.MEAL -> MealWizard(
                onCancel = { activeFlow = CheckInFlow.NONE },
                onComplete = { type, desc, kcal, protein, carbs, fat ->
                    onSaveMeal(type, desc, kcal, protein, carbs, fat)
                    activeFlow = CheckInFlow.NONE
                    onFinishedToDashboard()
                }
            )
        }
    }
}

@Composable
private fun CheckInHub(
    onSelectGym: () -> Unit,
    onSelectBody: () -> Unit,
    onSelectMeal: () -> Unit,
    hasData: Boolean,
    onLoadSampleData: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "¿Qué registramos hoy?",
            style = MaterialTheme.typography.headlineLarge
        )
        Text(
            text = "Responde unas preguntas rápidas y Manejo actualiza tus gráficas, 1RM y tendencias automáticamente.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(4.dp))

        FlowLaunchCard(
            title = "Entrenamiento de gym",
            subtitle = "5 preguntas rápidas · Ejercicios, series, reps, peso, RPE y cálculo automático de 1RM y volumen",
            badge = "Principal",
            icon = Icons.Default.FitnessCenter,
            accentColor = EmeraldPrimary,
            highlighted = true,
            onClick = onSelectGym
        )

        FlowLaunchCard(
            title = "Chequeo corporal",
            subtitle = "3 preguntas · Peso del día, % grasa y masa muscular opcionales, y nivel de energía",
            badge = "Tendencia",
            icon = Icons.Default.MonitorWeight,
            accentColor = SkyAccent,
            highlighted = false,
            onClick = onSelectBody
        )

        FlowLaunchCard(
            title = "Comida y macros",
            subtitle = "3 preguntas · Qué comiste, calorías estimadas, proteína, carbohidratos y grasa",
            badge = "Nutrición",
            icon = Icons.Default.Restaurant,
            accentColor = AmberAccent,
            highlighted = false,
            onClick = onSelectMeal
        )

        if (!hasData) {
            Spacer(modifier = Modifier.height(8.dp))
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Spa,
                            contentDescription = null,
                            tint = EmeraldPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "¿Quieres explorar las gráficas ya?",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "Puedes cargar un historial de ejemplo (3 semanas de gym, peso, masa muscular y comidas) y borrarlo cuando gustes.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(onClick = onLoadSampleData) {
                        Text("Cargar datos de ejemplo")
                    }
                }
            }
        }
    }
}

@Composable
private fun FlowLaunchCard(
    title: String,
    subtitle: String,
    badge: String,
    icon: ImageVector,
    accentColor: Color,
    highlighted: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (highlighted) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        border = BorderStroke(
            width = if (highlighted) 1.5.dp else 1.dp,
            color = if (highlighted) accentColor.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(accentColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = accentColor.copy(alpha = 0.15f)
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelMedium,
                        color = accentColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(title, style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = accentColor
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GymWizard(
    onCancel: () -> Unit,
    onComplete: (muscleGroup: String, durationMinutes: Int, notes: String, sets: List<DraftExerciseSet>) -> Unit
) {
    var step by remember { mutableIntStateOf(0) } // 0 group, 1 exercise, 2 weight/reps/sets, 3 rpe, 4 summary
    var selectedGroup by remember { mutableStateOf("Pecho") }
    var exerciseName by remember { mutableStateOf("Press banca") }
    var weightText by remember { mutableStateOf("60") }
    var setsCount by remember { mutableIntStateOf(4) }
    var repsCount by remember { mutableIntStateOf(10) }
    var rpeValue by remember { mutableIntStateOf(8) }
    var durationMinutes by remember { mutableIntStateOf(55) }
    var notes by remember { mutableStateOf("") }
    val draftSets = remember { mutableStateListOf<DraftExerciseSet>() }

    val parsedWeight = weightText.replace(",", ".").toDoubleOrNull() ?: 0.0
    val preview1RM = FitnessAnalytics.estimate1RM(parsedWeight, repsCount)
    val previewVolume = FitnessAnalytics.calculateVolume(parsedWeight, repsCount, setsCount)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        WizardHeader(
            title = "Entrenamiento de gym",
            step = step + 1,
            totalSteps = 5,
            onClose = onCancel
        )

        Spacer(modifier = Modifier.height(16.dp))

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            AnimatedContent(targetState = step, label = "gym_step") { s ->
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    when (s) {
                        0 -> {
                            QuestionTitle(
                                prompt = "¿Qué grupo muscular entrenaste hoy?",
                                helper = "Elige el enfoque principal de tu sesión."
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ExerciseCatalog.muscleGroups.forEach { group ->
                                    FilterChip(
                                        selected = selectedGroup == group,
                                        onClick = {
                                            selectedGroup = group
                                            exerciseName = ExerciseCatalog.suggestionsFor(group).firstOrNull().orEmpty()
                                        },
                                        label = { Text(group) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = EmeraldPrimary.copy(alpha = 0.22f),
                                            selectedLabelColor = EmeraldPrimary
                                        )
                                    )
                                }
                            }
                        }

                        1 -> {
                            QuestionTitle(
                                prompt = "¿Qué ejercicio realizaste?",
                                helper = "Toca una sugerencia de $selectedGroup o escribe el nombre que prefieras."
                            )
                            OutlinedTextField(
                                value = exerciseName,
                                onValueChange = { exerciseName = it },
                                label = { Text("Nombre del ejercicio") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = "Sugerencias frecuentes:",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ExerciseCatalog.suggestionsFor(selectedGroup).forEach { suggestion ->
                                    FilterChip(
                                        selected = exerciseName.equals(suggestion, ignoreCase = true),
                                        onClick = { exerciseName = suggestion },
                                        label = { Text(suggestion) }
                                    )
                                }
                            }
                        }

                        2 -> {
                            QuestionTitle(
                                prompt = "¿Cuánto peso, series y reps hiciste en $exerciseName?",
                                helper = "Calculamos tu 1RM estimado (fórmula Epley) y el volumen al instante."
                            )
                            OutlinedTextField(
                                value = weightText,
                                onValueChange = { weightText = it },
                                label = { Text("Peso por serie (kg)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                StepperCard(
                                    label = "Series",
                                    value = setsCount,
                                    onDecrement = { if (setsCount > 1) setsCount-- },
                                    onIncrement = { if (setsCount < 20) setsCount++ },
                                    modifier = Modifier.weight(1f)
                                )
                                StepperCard(
                                    label = "Reps",
                                    value = repsCount,
                                    onDecrement = { if (repsCount > 1) repsCount-- },
                                    onIncrement = { if (repsCount < 50) repsCount++ },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    PreviewMetric(
                                        label = "1RM estimado",
                                        value = "${FitnessAnalytics.formatOneDecimal(preview1RM)} kg"
                                    )
                                    PreviewMetric(
                                        label = "Volumen total",
                                        value = "${FitnessAnalytics.formatNumber(previewVolume)} kg"
                                    )
                                }
                            }
                        }

                        3 -> {
                            QuestionTitle(
                                prompt = "¿Qué tan exigente se sintió?",
                                helper = "Escala RPE (1 = muy fácil, 10 = al fallo absoluto)."
                            )
                            val rpeDescription = when {
                                rpeValue <= 5 -> "Calentamiento / muy ligero"
                                rpeValue <= 7 -> "Moderado, te quedaban 3–4 reps"
                                rpeValue == 8 -> "Fuerte y productivo, ~2 reps en reserva"
                                rpeValue == 9 -> "Muy exigente, ~1 rep en reserva"
                                else -> "Esfuerzo máximo / al fallo"
                            }
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "RPE $rpeValue / 10",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = if (rpeValue >= 9) AmberAccent else EmeraldPrimary
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = rpeDescription,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Slider(
                                        value = rpeValue.toFloat(),
                                        onValueChange = { rpeValue = it.roundToInt() },
                                        valueRange = 1f..10f,
                                        steps = 8
                                    )
                                }
                            }
                        }

                        4 -> {
                            QuestionTitle(
                                prompt = "¿Agregamos otro ejercicio o guardamos?",
                                helper = "Resumen de tu sesión de $selectedGroup."
                            )
                            draftSets.forEachIndexed { idx, item ->
                                Card(
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(item.exerciseName, style = MaterialTheme.typography.titleMedium)
                                            val oneRm = FitnessAnalytics.formatOneDecimal(
                                                FitnessAnalytics.estimate1RM(item.weightKg, item.reps)
                                            )
                                            Text(
                                                "${item.weightKg} kg · ${item.sets}x${item.reps} · RPE ${item.rpe} · 1RM $oneRm kg",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(onClick = { draftSets.removeAt(idx) }) {
                                            Icon(Icons.Default.Close, contentDescription = "Quitar")
                                        }
                                    }
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    exerciseName = ""
                                    step = 1
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Agregar otro ejercicio")
                            }
                            StepperCard(
                                label = "Duración aprox (min)",
                                value = durationMinutes,
                                onDecrement = { if (durationMinutes > 10) durationMinutes -= 5 },
                                onIncrement = { if (durationMinutes < 180) durationMinutes += 5 },
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = notes,
                                onValueChange = { notes = it },
                                label = { Text("Notas de la sesión (opcional)") },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (step > 0) {
                OutlinedButton(
                    onClick = { step-- },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Atrás")
                }
            }
            Button(
                onClick = {
                    when (step) {
                        0 -> step = 1
                        1 -> if (exerciseName.isNotBlank()) step = 2
                        2 -> if (parsedWeight > 0.0) step = 3
                        3 -> {
                            draftSets.add(
                                DraftExerciseSet(
                                    exerciseName = exerciseName.trim(),
                                    muscleGroup = selectedGroup,
                                    weightKg = parsedWeight,
                                    reps = repsCount,
                                    sets = setsCount,
                                    rpe = rpeValue
                                )
                            )
                            step = 4
                        }
                        4 -> if (draftSets.isNotEmpty()) {
                            onComplete(selectedGroup, durationMinutes, notes.trim(), draftSets.toList())
                        }
                    }
                },
                enabled = when (step) {
                    1 -> exerciseName.isNotBlank()
                    2 -> parsedWeight > 0.0
                    4 -> draftSets.isNotEmpty()
                    else -> true
                },
                modifier = Modifier.weight(1.4f)
            ) {
                if (step == 4) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Guardar sesión")
                } else {
                    Text("Siguiente")
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                }
            }
        }
    }
}

@Composable
private fun BodyWizard(
    onCancel: () -> Unit,
    onComplete: (weightKg: Double, bodyFatPct: Double?, muscleMassKg: Double?, energyLevel: Int, notes: String) -> Unit
) {
    var step by remember { mutableIntStateOf(0) }
    var weightText by remember { mutableStateOf("78.0") }
    var bodyFatText by remember { mutableStateOf("") }
    var muscleText by remember { mutableStateOf("") }
    var energy by remember { mutableIntStateOf(4) }
    var notes by remember { mutableStateOf("") }

    val parsedWeight = weightText.replace(",", ".").toDoubleOrNull() ?: 0.0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        WizardHeader(
            title = "Chequeo corporal",
            step = step + 1,
            totalSteps = 3,
            onClose = onCancel
        )
        Spacer(modifier = Modifier.height(16.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            AnimatedContent(targetState = step, label = "body_step") { s ->
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    when (s) {
                        0 -> {
                            QuestionTitle(
                                prompt = "¿Cuál es tu peso de hoy (kg)?",
                                helper = "Ideal pesarse en ayunas para una tendencia más precisa."
                            )
                            OutlinedTextField(
                                value = weightText,
                                onValueChange = { weightText = it },
                                label = { Text("Peso actual (kg)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        1 -> {
                            QuestionTitle(
                                prompt = "¿Mediste % de grasa o masa muscular?",
                                helper = "Opcional: puedes dejarlo vacío si solo te pesaste."
                            )
                            OutlinedTextField(
                                value = bodyFatText,
                                onValueChange = { bodyFatText = it },
                                label = { Text("% de grasa corporal (opcional)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = muscleText,
                                onValueChange = { muscleText = it },
                                label = { Text("Masa muscular en kg (opcional)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        2 -> {
                            QuestionTitle(
                                prompt = "¿Cómo sientes tu energía y recuperación?",
                                helper = "Ayuda a cruzar tu rendimiento en gym con tu déficit calórico."
                            )
                            Card(shape = RoundedCornerShape(16.dp)) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "Energía: $energy / 5",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = SkyAccent
                                    )
                                    Slider(
                                        value = energy.toFloat(),
                                        onValueChange = { energy = it.roundToInt() },
                                        valueRange = 1f..5f,
                                        steps = 3
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = notes,
                                onValueChange = { notes = it },
                                label = { Text("Notas (sueño, estrés, etc. - opcional)") },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (step > 0) {
                OutlinedButton(onClick = { step-- }, modifier = Modifier.weight(1f)) {
                    Text("Atrás")
                }
            }
            Button(
                onClick = {
                    if (step < 2) {
                        step++
                    } else if (parsedWeight > 0.0) {
                        onComplete(
                            parsedWeight,
                            bodyFatText.replace(",", ".").toDoubleOrNull(),
                            muscleText.replace(",", ".").toDoubleOrNull(),
                            energy,
                            notes.trim()
                        )
                    }
                },
                enabled = step != 0 || parsedWeight > 0.0,
                modifier = Modifier.weight(1.4f)
            ) {
                Text(if (step < 2) "Siguiente" else "Guardar chequeo")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MealWizard(
    onCancel: () -> Unit,
    onComplete: (mealType: String, description: String, calories: Int, proteinG: Int, carbsG: Int, fatG: Int) -> Unit
) {
    var step by remember { mutableIntStateOf(0) }
    var mealType by remember { mutableStateOf("Almuerzo") }
    var description by remember { mutableStateOf("") }
    var caloriesText by remember { mutableStateOf("550") }
    var proteinText by remember { mutableStateOf("40") }
    var carbsText by remember { mutableStateOf("50") }
    var fatText by remember { mutableStateOf("18") }

    val quickMeals = listOf(
        "Gallo pinto con huevos" to Triple(520, 28, 52),
        "Casado de pollo" to Triple(640, 45, 62),
        "Batido de proteína" to Triple(220, 30, 18),
        "Atún con arroz" to Triple(460, 38, 48)
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        WizardHeader(
            title = "Registro de comida",
            step = step + 1,
            totalSteps = 3,
            onClose = onCancel
        )
        Spacer(modifier = Modifier.height(16.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            AnimatedContent(targetState = step, label = "meal_step") { s ->
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    when (s) {
                        0 -> {
                            QuestionTitle(
                                prompt = "¿Qué comida fue?",
                                helper = "Organizamos tu consumo diario por tiempo de comida."
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ExerciseCatalog.mealTypes.forEach { type ->
                                    FilterChip(
                                        selected = mealType == type,
                                        onClick = { mealType = type },
                                        label = { Text(type) }
                                    )
                                }
                            }
                        }

                        1 -> {
                            QuestionTitle(
                                prompt = "¿Qué comiste?",
                                helper = "Describe brevemente tu plato o usa un atajo rápido."
                            )
                            OutlinedTextField(
                                value = description,
                                onValueChange = { description = it },
                                label = { Text("Descripción de la comida") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                "Atajos rápidos:",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                quickMeals.forEach { (name, macros) ->
                                    FilterChip(
                                        selected = description == name,
                                        onClick = {
                                            description = name
                                            caloriesText = macros.first.toString()
                                            proteinText = macros.second.toString()
                                            carbsText = macros.third.toString()
                                        },
                                        label = { Text(name) }
                                    )
                                }
                            }
                        }

                        2 -> {
                            QuestionTitle(
                                prompt = "¿Cuántas calorías y macros tuvo aprox?",
                                helper = "Con un estimado basta para seguir tu tendencia diaria."
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = caloriesText,
                                    onValueChange = { caloriesText = it },
                                    label = { Text("Calorías (kcal)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = proteinText,
                                    onValueChange = { proteinText = it },
                                    label = { Text("Proteína (g)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = carbsText,
                                    onValueChange = { carbsText = it },
                                    label = { Text("Carbos (g)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = fatText,
                                    onValueChange = { fatText = it },
                                    label = { Text("Grasa (g)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (step > 0) {
                OutlinedButton(onClick = { step-- }, modifier = Modifier.weight(1f)) {
                    Text("Atrás")
                }
            }
            Button(
                onClick = {
                    if (step < 2) {
                        step++
                    } else {
                        onComplete(
                            mealType,
                            description.trim(),
                            caloriesText.toIntOrNull() ?: 0,
                            proteinText.toIntOrNull() ?: 0,
                            carbsText.toIntOrNull() ?: 0,
                            fatText.toIntOrNull() ?: 0
                        )
                    }
                },
                modifier = Modifier.weight(1.4f)
            ) {
                Text(if (step < 2) "Siguiente" else "Guardar comida")
            }
        }
    }
}

@Composable
private fun WizardHeader(
    title: String,
    step: Int,
    totalSteps: Int,
    onClose: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            TextButton(onClick = onClose) {
                Text("Cancelar")
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { step.toFloat() / totalSteps.toFloat() },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = EmeraldPrimary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Pregunta $step de $totalSteps",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun QuestionTitle(prompt: String, helper: String) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(prompt, style = MaterialTheme.typography.headlineMedium)
        Text(
            helper,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun StepperCard(
    label: String,
    value: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .size(34.dp)
                        .clickable(onClick = onDecrement)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("-", style = MaterialTheme.typography.titleLarge)
                    }
                }
                Text("$value", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Surface(
                    shape = CircleShape,
                    color = EmeraldPrimary.copy(alpha = 0.2f),
                    modifier = Modifier
                        .size(34.dp)
                        .clickable(onClick = onIncrement)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("+", style = MaterialTheme.typography.titleLarge, color = EmeraldPrimary)
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewMetric(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.height(2.dp))
        Text(value, style = MaterialTheme.typography.titleLarge, color = EmeraldPrimary, fontWeight = FontWeight.Bold)
    }
}
