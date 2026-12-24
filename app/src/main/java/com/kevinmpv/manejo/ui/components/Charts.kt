package com.kevinmpv.manejo.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kevinmpv.manejo.domain.FitnessAnalytics
import com.kevinmpv.manejo.domain.MuscleGroupVolume
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

data class ChartSeriesPoint(
    val dateMillis: Long,
    val value: Double,
    val secondaryValue: Double? = null,
    val detail: String? = null
)

@Composable
fun MetricLineChart(
    points: List<ChartSeriesPoint>,
    lineColor: Color,
    secondaryLineColor: Color? = null,
    secondaryLabel: String? = null,
    unitSuffix: String,
    modifier: Modifier = Modifier
) {
    if (points.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(140.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Registra al menos 1 medición para ver tu gráfica",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    var selectedIndex by remember(points.size) { mutableIntStateOf(points.lastIndex) }
    LaunchedEffect(points) {
        selectedIndex = selectedIndex.coerceIn(0, points.lastIndex)
    }

    val allValues = points.flatMap { listOfNotNull(it.value, it.secondaryValue) }
    val rawMin = allValues.minOrNull() ?: 0.0
    val rawMax = allValues.maxOrNull() ?: 1.0
    val span = (rawMax - rawMin).coerceAtLeast(1.0)
    val minVal = rawMin - span * 0.14
    val maxVal = rawMax + span * 0.14
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    val dateFormat = remember { SimpleDateFormat("dd MMM", Locale("es", "CR")) }
    val shortDateFormat = remember { SimpleDateFormat("dd/MM", Locale.getDefault()) }

    val selectedPoint = points[selectedIndex]
    val prevPoint = points.getOrNull(selectedIndex - 1)
    val delta = prevPoint?.let { selectedPoint.value - it.value }

    Column(modifier = modifier.fillMaxWidth()) {
        // Interactive tooltip banner for the currently tapped/dragged point
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = lineColor.copy(alpha = 0.11f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = dateFormat.format(Date(selectedPoint.dateMillis)),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${FitnessAnalytics.formatOneDecimal(selectedPoint.value)} $unitSuffix",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = lineColor
                    )
                    if (!selectedPoint.detail.isNullOrBlank()) {
                        Text(
                            text = selectedPoint.detail,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    if (delta != null) {
                        val sign = if (delta >= 0) "+" else ""
                        Text(
                            text = "$sign${FitnessAnalytics.formatOneDecimal(delta)} $unitSuffix",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (delta >= 0) lineColor else MaterialTheme.colorScheme.error
                        )
                        Text(
                            text = "vs anterior",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (secondaryLabel != null && selectedPoint.secondaryValue != null && secondaryLineColor != null) {
                        Text(
                            text = "$secondaryLabel: ${FitnessAnalytics.formatOneDecimal(selectedPoint.secondaryValue)} $unitSuffix",
                            style = MaterialTheme.typography.labelMedium,
                            color = secondaryLineColor
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Máx ${FitnessAnalytics.formatOneDecimal(rawMax)} $unitSuffix",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Toca o desliza sobre la gráfica",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
            )
            Text(
                text = "Mín ${FitnessAnalytics.formatOneDecimal(rawMin)} $unitSuffix",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(162.dp)
                .pointerInput(points.size) {
                    detectTapGestures { offset ->
                        if (points.size > 1) {
                            val padX = 16f
                            val plotW = (size.width - padX * 2).coerceAtLeast(1f)
                            val frac = ((offset.x - padX) / plotW).coerceIn(0f, 1f)
                            selectedIndex = (frac * points.lastIndex).roundToInt()
                        }
                    }
                }
                .pointerInput(points.size) {
                    detectHorizontalDragGestures { change, _ ->
                        if (points.size > 1) {
                            change.consume()
                            val padX = 16f
                            val plotW = (size.width - padX * 2).coerceAtLeast(1f)
                            val frac = ((change.position.x - padX) / plotW).coerceIn(0f, 1f)
                            selectedIndex = (frac * points.lastIndex).roundToInt()
                        }
                    }
                }
        ) {
            val w = size.width
            val h = size.height
            val padX = 16f
            val padY = 16f
            val plotW = (w - padX * 2).coerceAtLeast(1f)
            val plotH = (h - padY * 2).coerceAtLeast(1f)

            for (i in 0..3) {
                val y = padY + plotH * (i / 3f)
                drawLine(
                    color = gridColor,
                    start = Offset(padX, y),
                    end = Offset(w - padX, y),
                    strokeWidth = 1.5f
                )
            }

            fun xFor(index: Int): Float =
                if (points.size == 1) w / 2f else padX + plotW * (index.toFloat() / (points.size - 1))

            fun yFor(value: Double): Float {
                val normalized = ((value - minVal) / (maxVal - minVal)).toFloat().coerceIn(0f, 1f)
                return padY + plotH * (1f - normalized)
            }

            // Crosshair for selected point
            val selX = xFor(selectedIndex)
            val selY = yFor(selectedPoint.value)
            drawLine(
                color = lineColor.copy(alpha = 0.45f),
                start = Offset(selX, padY),
                end = Offset(selX, h - padY),
                strokeWidth = 2.5f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
            )

            if (points.size >= 2) {
                val fillPath = Path().apply {
                    moveTo(xFor(0), h - padY)
                    points.forEachIndexed { idx, p -> lineTo(xFor(idx), yFor(p.value)) }
                    lineTo(xFor(points.lastIndex), h - padY)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(lineColor.copy(alpha = 0.30f), Color.Transparent)
                    )
                )

                val linePath = Path().apply {
                    points.forEachIndexed { idx, p ->
                        val x = xFor(idx)
                        val y = yFor(p.value)
                        if (idx == 0) moveTo(x, y) else lineTo(x, y)
                    }
                }
                drawPath(
                    path = linePath,
                    color = lineColor,
                    style = Stroke(width = 6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                if (secondaryLineColor != null && points.all { it.secondaryValue != null }) {
                    val trendPath = Path().apply {
                        points.forEachIndexed { idx, p ->
                            val x = xFor(idx)
                            val y = yFor(p.secondaryValue!!)
                            if (idx == 0) moveTo(x, y) else lineTo(x, y)
                        }
                    }
                    drawPath(
                        path = trendPath,
                        color = secondaryLineColor.copy(alpha = 0.85f),
                        style = Stroke(
                            width = 4f,
                            cap = StrokeCap.Round,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                        )
                    )
                }
            }

            // Data point dots
            points.forEachIndexed { idx, p ->
                val center = Offset(xFor(idx), yFor(p.value))
                if (idx == selectedIndex) {
                    drawCircle(color = lineColor.copy(alpha = 0.22f), radius = 20f, center = center)
                    drawCircle(color = lineColor, radius = 11f, center = center)
                    drawCircle(color = Color.White, radius = 4.5f, center = center)
                } else {
                    drawCircle(color = lineColor, radius = 7f, center = center)
                    drawCircle(color = Color.White, radius = 3f, center = center)
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = shortDateFormat.format(Date(points.first().dateMillis)),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (points.size > 2) {
                Text(
                    text = shortDateFormat.format(Date(points[points.size / 2].dateMillis)),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
            }
            if (points.size > 1) {
                Text(
                    text = shortDateFormat.format(Date(points.last().dateMillis)),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun MiniSparkline(
    values: List<Double>,
    color: Color,
    modifier: Modifier = Modifier
) {
    if (values.size < 2) return
    val minV = values.minOrNull() ?: 0.0
    val maxV = values.maxOrNull() ?: 1.0
    val span = (maxV - minV).coerceAtLeast(0.1)

    Canvas(modifier = modifier.height(22.dp).fillMaxWidth()) {
        val padY = 3f
        val plotH = (size.height - padY * 2).coerceAtLeast(1f)
        val path = Path().apply {
            values.forEachIndexed { idx, v ->
                val x = size.width * (idx.toFloat() / (values.size - 1))
                val y = padY + plotH * (1f - ((v - minV) / span).toFloat())
                if (idx == 0) moveTo(x, y) else lineTo(x, y)
            }
        }
        drawPath(
            path = path,
            color = color.copy(alpha = 0.9f),
            style = Stroke(width = 4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
fun ProgressRing(
    progress: Float,
    label: String,
    valueText: String,
    color: Color,
    size: Dp = 78.dp,
    modifier: Modifier = Modifier
) {
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 650),
        label = "ring_progress"
    )
    val trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val stroke = 8.dp.toPx()
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(stroke / 2, stroke / 2),
                size = Size(this.size.width - stroke, this.size.height - stroke),
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            drawArc(
                color = color,
                startAngle = -90f,
                sweepAngle = 360f * animated,
                useCenter = false,
                topLeft = Offset(stroke / 2, stroke / 2),
                size = Size(this.size.width - stroke, this.size.height - stroke),
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = valueText,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun MuscleVolumeBars(
    items: List<MuscleGroupVolume>,
    palette: List<Color>,
    selectedGroup: String?,
    onSelectGroup: (String?) -> Unit,
    exercisesByGroup: Map<String, Double>,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) {
        Text(
            text = "Sin volumen registrado todavía.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = modifier
        )
        return
    }
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items.take(6).forEachIndexed { idx, item ->
            val color = palette[idx % palette.size]
            val isSelected = selectedGroup == item.muscleGroup
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isSelected) color.copy(alpha = 0.12f) else Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        onSelectGroup(if (isSelected) null else item.muscleGroup)
                    }
            ) {
                Column(modifier = Modifier.padding(horizontal = if (isSelected) 10.dp else 0.dp, vertical = 6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(color)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = item.muscleGroup,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                        Text(
                            text = "${FitnessAnalytics.formatNumber(item.totalVolumeKg)} kg (${(item.share * 100).toInt()}%)",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isSelected) color else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(5.dp))
                    LinearProgressIndicator(
                        progress = { item.share.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(6.dp)),
                        color = color,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                    AnimatedVisibility(visible = isSelected && exercisesByGroup.isNotEmpty()) {
                        Column(
                            modifier = Modifier.padding(top = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            exercisesByGroup.entries
                                .sortedByDescending { it.value }
                                .take(4)
                                .forEach { (ex, vol) ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            "• $ex",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            "${FitnessAnalytics.formatNumber(vol)} kg",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = color
                                        )
                                    }
                                }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MacroProgressBar(
    label: String,
    current: Int,
    goal: Int,
    unit: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    val progress = if (goal > 0) (current.toFloat() / goal).coerceIn(0f, 1f) else 0f
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    "$current / $goal $unit",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = color
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = color,
                trackColor = MaterialTheme.colorScheme.surface
            )
        }
    }
}

@Composable
fun MacroSplitBar(
    proteinG: Int,
    carbsG: Int,
    fatG: Int,
    proteinColor: Color,
    carbsColor: Color,
    fatColor: Color,
    modifier: Modifier = Modifier
) {
    val pKcal = proteinG * 4f
    val cKcal = carbsG * 4f
    val fKcal = fatG * 9f
    val total = (pKcal + cKcal + fKcal).coerceAtLeast(1f)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(10.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        if (proteinG > 0) Box(modifier = Modifier.weight(pKcal / total).height(10.dp).background(proteinColor))
        if (carbsG > 0) Box(modifier = Modifier.weight(cKcal / total).height(10.dp).background(carbsColor))
        if (fatG > 0) Box(modifier = Modifier.weight(fKcal / total).height(10.dp).background(fatColor))
    }
}
