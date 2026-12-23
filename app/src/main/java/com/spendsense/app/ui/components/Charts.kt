package com.spendsense.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.spendsense.app.data.Category
import com.spendsense.app.ui.theme.categoryColor
import com.spendsense.app.util.CategorySpend
import com.spendsense.app.util.Formats
import com.spendsense.app.util.MonthSummary
import com.spendsense.app.util.WeekdaySpend
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.roundToInt

data class DonutSlice(
    val category: Category,
    val amount: Double,
    val fraction: Float,
    val color: Color
)

/**
 * Interactive donut chart. Tap a slice to select it, tap the centre to clear.
 */
@Composable
fun SpendingDonut(
    slices: List<DonutSlice>,
    total: Double,
    selected: Category?,
    onSelect: (Category?) -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 224.dp
) {
    val progress = remember { Animatable(0f) }
    val sliceKey = slices.joinToString("|") { "${it.category.name}:${it.amount}" }
    LaunchedEffect(sliceKey) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(850, easing = FastOutSlowInEasing))
    }

    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val gapDegrees = if (slices.size > 1) 3.5f else 0f

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .pointerInput(slices, selected) {
                    detectTapGestures { offset ->
                        if (slices.isEmpty()) return@detectTapGestures
                        val centerX = this.size.width / 2f
                        val centerY = this.size.height / 2f
                        val dx = offset.x - centerX
                        val dy = offset.y - centerY
                        val distance = hypot(dx.toDouble(), dy.toDouble()).toFloat()
                        val outer = minOf(centerX, centerY) - 2.dp.toPx()
                        val inner = outer - 38.dp.toPx()
                        if (distance < inner) {
                            if (selected != null) onSelect(null)
                            return@detectTapGestures
                        }
                        if (distance > outer + 10.dp.toPx()) return@detectTapGestures
                        val angle = (Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat() + 90f + 360f) % 360f
                        var accumulated = 0f
                        for (slice in slices) {
                            val sweep = slice.fraction * 360f
                            if (angle >= accumulated && angle < accumulated + sweep) {
                                onSelect(if (selected == slice.category) null else slice.category)
                                return@detectTapGestures
                            }
                            accumulated += sweep
                        }
                    }
                }
        ) {
            val baseStroke = 26.dp.toPx()
            val selectedStroke = baseStroke + 7.dp.toPx()
            if (slices.isEmpty()) {
                val arcSize = Size(this.size.width - baseStroke, this.size.height - baseStroke)
                drawArc(
                    color = trackColor,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(baseStroke / 2f, baseStroke / 2f),
                    size = arcSize,
                    style = Stroke(width = baseStroke, cap = StrokeCap.Butt)
                )
            } else {
                var start = -90f
                for (slice in slices) {
                    val animatedSweep = slice.fraction * 360f * progress.value
                    val drawSweep = if (slices.size > 1) maxOf(0f, animatedSweep - gapDegrees) else animatedSweep
                    val isSelected = selected == slice.category
                    val strokeWidth = if (isSelected) selectedStroke else baseStroke
                    val arcSize = Size(this.size.width - strokeWidth, this.size.height - strokeWidth)
                    val alpha = if (selected == null || isSelected) 1f else 0.24f
                    if (drawSweep > 0f) {
                        drawArc(
                            color = slice.color.copy(alpha = alpha),
                            startAngle = start,
                            sweepAngle = drawSweep,
                            useCenter = false,
                            topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f),
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                        )
                    }
                    start += animatedSweep
                }
            }
        }

        val active = slices.firstOrNull { it.category == selected }
        Column(
            modifier = Modifier.width(size * 0.58f),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (active != null) {
                Text(
                    text = active.category.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 2
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = Formats.inrWhole(active.amount),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
                Text(
                    text = "${(active.fraction * 100f).roundToInt()}% of spending",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            } else {
                Text(
                    text = "Total spent",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = Formats.inrWhole(total),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
                Text(
                    text = "Tap a slice to explore",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/**
 * Six-month bar chart with tappable bars, selection highlight and an optional average line.
 */
@Composable
fun SpendingBarChart(
    data: List<MonthSummary>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 176.dp,
    highlightIndex: Int = data.lastIndex,
    showAverageLine: Boolean = true
) {
    if (data.isEmpty()) return

    val colors = MaterialTheme.colorScheme
    val primary = colors.primary
    val gridColor = colors.outlineVariant.copy(alpha = 0.7f)
    val averageColor = colors.onSurfaceVariant.copy(alpha = 0.45f)
    val highlightBg = primary.copy(alpha = 0.08f)
    val emptyDot = colors.onSurfaceVariant.copy(alpha = 0.25f)
    val selected = selectedIndex.coerceIn(0, data.lastIndex)

    val progress = remember { Animatable(0f) }
    val dataKey = data.joinToString("|") { "${it.month}:${it.spent}" }
    LaunchedEffect(dataKey) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(750, easing = FastOutSlowInEasing))
    }

    val maxValue = maxOf(data.maxOfOrNull { it.spent } ?: 0.0, 1.0)
    val average = data.map { it.spent }.average().let { if (it.isNaN()) 0.0 else it }

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .pointerInput(data) {
                    detectTapGestures { offset ->
                        val slot = size.width.toFloat() / data.size
                        val index = (offset.x / slot).toInt().coerceIn(0, data.lastIndex)
                        onSelect(index)
                    }
                }
        ) {
            val w = size.width
            val h = size.height
            val slot = w / data.size
            val barWidth = slot * 0.44f
            val chartTop = 12.dp.toPx()
            val chartBottom = h - 4.dp.toPx()
            val chartHeight = chartBottom - chartTop

            // Subtle grid
            for (i in 0..2) {
                val y = chartTop + chartHeight * i / 2f
                drawLine(color = gridColor, start = Offset(0f, y), end = Offset(w, y), strokeWidth = 1.dp.toPx())
            }

            // Average line
            if (showAverageLine && average > 0.0) {
                val avgY = chartBottom - (average / maxValue).toFloat() * chartHeight
                drawLine(
                    color = averageColor,
                    start = Offset(0f, avgY),
                    end = Offset(w, avgY),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                )
            }

            // Selected column backdrop
            val selectedCenter = slot * selected + slot / 2f
            drawRoundRect(
                color = highlightBg,
                topLeft = Offset(selectedCenter - slot * 0.42f, chartTop - 4.dp.toPx()),
                size = Size(slot * 0.84f, chartHeight + 6.dp.toPx()),
                cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx())
            )

            data.forEachIndexed { index, summary ->
                val centerX = slot * index + slot / 2f
                if (summary.spent <= 0.0) {
                    drawCircle(color = emptyDot, radius = 3.dp.toPx(), center = Offset(centerX, chartBottom - 4.dp.toPx()))
                } else {
                    val fraction = (summary.spent / maxValue).toFloat()
                    val valueHeight = (fraction * chartHeight * progress.value).coerceAtLeast(4.dp.toPx())
                    val barColor = when {
                        index == selected -> primary
                        index == highlightIndex -> primary.copy(alpha = 0.52f)
                        else -> primary.copy(alpha = 0.22f)
                    }
                    drawRoundRect(
                        color = barColor,
                        topLeft = Offset(centerX - barWidth / 2f, chartBottom - valueHeight),
                        size = Size(barWidth, valueHeight),
                        cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        Row(Modifier.fillMaxWidth()) {
            data.forEachIndexed { index, summary ->
                val isSelected = index == selected
                Text(
                    text = Formats.monthShort(summary.month),
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isSelected) primary else colors.onSurfaceVariant,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                )
            }
        }
    }
}

/**
 * Compact day-of-week spending bars used on the Insights screen.
 */
@Composable
fun WeekdayBarChart(
    data: List<WeekdaySpend>,
    modifier: Modifier = Modifier,
    height: Dp = 116.dp
) {
    if (data.isEmpty()) return
    val primary = MaterialTheme.colorScheme.primary
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val maxValue = maxOf(data.maxOfOrNull { it.amount } ?: 0.0, 1.0)
    val progress = remember { Animatable(0f) }
    val dataKey = data.joinToString("|") { "${it.label}:${it.amount}" }
    LaunchedEffect(dataKey) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(700, easing = FastOutSlowInEasing))
    }

    val maxBarHeight = height - 24.dp

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().height(height),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            data.forEach { day ->
                val fraction = (day.amount / maxValue).toFloat()
                val isHighest = day.amount > 0.0 && day.amount >= maxValue * 0.999
                val barHeight = (maxBarHeight * (fraction * progress.value)).coerceAtLeast(3.dp)
                Column(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(barHeight)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isHighest) primary else primary.copy(alpha = 0.24f))
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            data.forEach { day ->
                Text(
                    text = day.label,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall,
                    color = muted
                )
            }
        }
    }
}

/**
 * Ranked category row with an animated share bar.
 */
@Composable
fun CategoryBarRow(
    item: CategorySpend,
    modifier: Modifier = Modifier
) {
    val color = categoryColor(item.category)
    val fraction by animateFloatAsState(
        targetValue = (item.percent / 100.0).toFloat().coerceIn(0f, 1f),
        animationSpec = tween(750, easing = FastOutSlowInEasing),
        label = "categoryBar"
    )
    Column(modifier = modifier.fillMaxWidth().padding(vertical = 9.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CategoryIcon(item.category, size = 38.dp, iconSize = 19.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = item.category.label,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                Text(
                    text = "${item.count} transaction${if (item.count == 1) "" else "s"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = Formats.inrWhole(item.amount),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${item.percent.roundToInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}
