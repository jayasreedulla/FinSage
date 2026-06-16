package com.finsage.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Curated harmonious colors for charts
val ChartColors = listOf(
    Color(0xFF6C63FF), // Indigo
    Color(0xFF00D2FC), // Bright Blue/Cyan
    Color(0xFFFF6584), // Coral Pink
    Color(0xFFFFB800), // Amber Gold
    Color(0xFF00E676), // Bright Green
    Color(0xFF9C27B0), // Purple
    Color(0xFFFF5722), // Orange
    Color(0xFF009688), // Teal
    Color(0xFFE91E63)  // Deep Pink
)

@Composable
fun DonutPieChart(
    data: Map<String, Double>,
    modifier: Modifier = Modifier,
    donutWidth: Dp = 26.dp
) {
    val total = data.values.sum()
    if (total == 0.0) {
        Box(
            modifier = modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Text("No expense data available", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }

    val animatedProgress = remember { Animatable(0f) }
    LaunchedEffect(data) {
        animatedProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1000)
        )
    }

    val items = data.toList().sortedByDescending { it.second }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceAround
    ) {
        // Pie Chart Circle
        Box(
            modifier = Modifier.size(160.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                var startAngle = -90f
                items.forEachIndexed { index, pair ->
                    val sweepAngle = ((pair.second / total) * 360f).toFloat() * animatedProgress.value
                    val color = ChartColors[index % ChartColors.size]
                    
                    drawArc(
                        color = color,
                        startAngle = startAngle,
                        sweepAngle = sweepAngle,
                        useCenter = false,
                        style = Stroke(width = donutWidth.toPx(), cap = StrokeCap.Round),
                        size = Size(size.width - donutWidth.toPx(), size.height - donutWidth.toPx()),
                        topLeft = Offset(donutWidth.toPx() / 2f, donutWidth.toPx() / 2f)
                    )
                    startAngle += sweepAngle
                }
            }

            // Center details
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Total",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "$${String.format("%.2f", total)}",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        // Legends
        Column(
            modifier = Modifier.padding(start = 16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items.take(4).forEachIndexed { index, pair ->
                val color = ChartColors[index % ChartColors.size]
                val pct = (pair.second / total) * 100
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .background(color, CircleShape)
                    )
                    Column {
                        Text(
                            text = pair.first,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "$${String.format("%.1f", pair.second)} (${String.format("%.0f", pct)}%)",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            if (items.size > 4) {
                Text(
                    text = "+ ${items.size - 4} more categories",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 18.dp)
                )
            }
        }
    }
}

@Composable
fun GradientBarChart(
    data: Map<String, Double>,
    modifier: Modifier = Modifier
) {
    if (data.isEmpty()) {
        Box(
            modifier = modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Text("No spending data available", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }

    val maxVal = data.values.maxOrNull() ?: 1.0
    val maxValueRounded = if (maxVal <= 0.0) 1.0 else maxVal

    val animatedProgress = remember { Animatable(0f) }
    LaunchedEffect(data) {
        animatedProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 800)
        )
    }

    val items = data.toList().take(6) // show up to 6 bars

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(180.dp)
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.Bottom
    ) {
        items.forEachIndexed { index, (label, valAmount) ->
            val fraction = (valAmount / maxValueRounded).toFloat() * animatedProgress.value
            val colorStart = ChartColors[index % ChartColors.size]
            val colorEnd = colorStart.copy(alpha = 0.4f)
            
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom,
                modifier = Modifier
                    .fillMaxHeight()
                    .weight(1f)
            ) {
                Text(
                    text = "$${String.format("%.0f", valAmount)}",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
                
                Canvas(
                    modifier = Modifier
                        .width(22.dp)
                        .weight(1f, fill = false)
                        .fillMaxHeight(fraction.coerceAtLeast(0.02f))
                ) {
                    val brush = Brush.verticalGradient(
                        colors = listOf(colorStart, colorEnd)
                    )
                    
                    // Draw a rounded bar
                    drawRoundRect(
                        brush = brush,
                        size = Size(size.width, size.height),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = label.take(5),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun SpendingTrendChart(
    data: List<Double>,
    labels: List<String>,
    modifier: Modifier = Modifier
) {
    if (data.size < 2) {
        Box(
            modifier = modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Text("Insufficent data for trend line", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }

    val maxVal = data.maxOrNull() ?: 1.0
    val maxValue = if (maxVal <= 0.0) 1.0 else maxVal

    val animatedProgress = remember { Animatable(0f) }
    LaunchedEffect(data) {
        animatedProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1200)
        )
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            val width = size.width
            val height = size.height
            val stepX = width / (data.size - 1)
            
            // Build the trend curve path
            val path = Path()
            val fillPath = Path()

            data.forEachIndexed { index, value ->
                val fraction = (value / maxValue).toFloat() * animatedProgress.value
                val x = index * stepX
                val y = height - (fraction * height)

                if (index == 0) {
                    path.moveTo(x, y)
                    fillPath.moveTo(x, height)
                    fillPath.lineTo(x, y)
                } else {
                    // Draw smooth curves using cubic bezier handles
                    val prevFraction = (data[index - 1] / maxValue).toFloat() * animatedProgress.value
                    val prevX = (index - 1) * stepX
                    val prevY = height - (prevFraction * height)
                    
                    val controlX1 = prevX + (stepX / 2f)
                    val controlY1 = prevY
                    val controlX2 = prevX + (stepX / 2f)
                    val controlY2 = y

                    path.cubicTo(controlX1, controlY1, controlX2, controlY2, x, y)
                    fillPath.cubicTo(controlX1, controlY1, controlX2, controlY2, x, y)
                }

                if (index == data.size - 1) {
                    fillPath.lineTo(x, height)
                    fillPath.close()
                }
            }

            // Fill under the curve with premium glowing gradient
            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF6C63FF).copy(alpha = 0.35f),
                        Color(0xFF6C63FF).copy(alpha = 0.0f)
                    )
                )
            )

            // Draw primary line
            drawPath(
                path = path,
                color = Color(0xFF6C63FF),
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )

            // Draw points
            data.forEachIndexed { index, value ->
                val fraction = (value / maxValue).toFloat() * animatedProgress.value
                val x = index * stepX
                val y = height - (fraction * height)
                
                drawCircle(
                    color = Color.White,
                    radius = 4.dp.toPx(),
                    center = Offset(x, y)
                )
                drawCircle(
                    color = Color(0xFF6C63FF),
                    radius = 2.dp.toPx(),
                    center = Offset(x, y)
                )
            }
        }

        // Labels at the bottom
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            labels.forEach { label ->
                Text(
                    text = label,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
