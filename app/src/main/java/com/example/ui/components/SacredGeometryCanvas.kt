package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.RitualPhase
import com.example.domain.NumerologyEngine
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalRitualPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

@Composable
fun RitualOrbitalRing(
    morningCount: Int,
    afternoonCount: Int,
    eveningCount: Int,
    selectedPhase: RitualPhase,
    modifier: Modifier = Modifier,
    ringSize: Dp = 188.dp
) {
    val palette = LocalRitualPalette.current
    val trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)

    val morningFrac by animateFloatAsState(
        targetValue = (morningCount.toFloat() / 3f).coerceIn(0f, 1f),
        animationSpec = spring(stiffness = 220f),
        label = "morningArc"
    )
    val afternoonFrac by animateFloatAsState(
        targetValue = (afternoonCount.toFloat() / 6f).coerceIn(0f, 1f),
        animationSpec = spring(stiffness = 220f),
        label = "afternoonArc"
    )
    val eveningFrac by animateFloatAsState(
        targetValue = (eveningCount.toFloat() / 9f).coerceIn(0f, 1f),
        animationSpec = spring(stiffness = 220f),
        label = "eveningArc"
    )

    val total = (morningCount + afternoonCount + eveningCount).coerceIn(0, 18)

    Box(
        modifier = modifier.size(ringSize),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val minDim = min(size.width, size.height)
            val center = Offset(size.width / 2f, size.height / 2f)

            val rings = listOf(
                Triple(minDim * 0.44f, eveningFrac, palette.eveningViolet to (selectedPhase == RitualPhase.EVENING)),
                Triple(minDim * 0.34f, afternoonFrac, palette.afternoonCyan to (selectedPhase == RitualPhase.AFTERNOON)),
                Triple(minDim * 0.24f, morningFrac, palette.morningGold to (selectedPhase == RitualPhase.MORNING))
            )

            rings.forEach { (radius, frac, colorInfo) ->
                val (color, isSelected) = colorInfo
                val strokePx = if (isSelected) 11.dp.toPx() else 8.dp.toPx()
                val topLeft = Offset(center.x - radius, center.y - radius)
                val arcSize = Size(radius * 2f, radius * 2f)

                drawArc(
                    color = trackColor,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )

                if (frac > 0.001f) {
                    drawArc(
                        color = color.copy(alpha = 0.22f),
                        startAngle = -90f,
                        sweepAngle = 360f * frac,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx + 6.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = color,
                        startAngle = -90f,
                        sweepAngle = 360f * frac,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                }
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$total/18",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "3·6·9",
                style = MaterialTheme.typography.labelSmall,
                color = palette.morningGold
            )
        }
    }
}

@Composable
fun VortexEnneagramWheel(
    highlightedDigit: Int,
    modifier: Modifier = Modifier
) {
    val palette = LocalRitualPalette.current
    val surfaceColor = MaterialTheme.colorScheme.surfaceVariant
    val outlineColor = MaterialTheme.colorScheme.outline
    val textPrimary = MaterialTheme.colorScheme.onBackground
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant
    val textMeasurer = rememberTextMeasurer()

    Canvas(modifier = modifier) {
        val minDim = min(size.width, size.height)
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = minDim * 0.39f

        fun nodePos(digit: Int): Offset {
            // Position 9 at top (-90 deg), 1..8 clockwise at 40 deg steps
            val step = if (digit == 9) 0 else digit
            val angleRad = (-90.0 + step * 40.0) * (PI / 180.0)
            return Offset(
                x = center.x + (radius * cos(angleRad)).toFloat(),
                y = center.y + (radius * sin(angleRad)).toFloat()
            )
        }

        // Outer cosmic ring
        drawCircle(
            color = outlineColor.copy(alpha = 0.6f),
            radius = radius,
            center = center,
            style = Stroke(width = 1.5.dp.toPx())
        )
        drawCircle(
            color = palette.morningGold.copy(alpha = 0.08f),
            radius = radius * 0.68f,
            center = center,
            style = Stroke(width = 1.dp.toPx())
        )

        // Draw 1 -> 2 -> 4 -> 8 -> 7 -> 5 -> 1 doubling circuit in EtherCyan
        val circuit = NumerologyEngine.doublingCircuitOrder
        for (i in circuit.indices) {
            val from = circuit[i]
            val to = circuit[(i + 1) % circuit.size]
            val isEdgeActive = from == highlightedDigit || to == highlightedDigit
            drawLine(
                color = palette.afternoonCyan.copy(alpha = if (isEdgeActive) 0.95f else 0.4f),
                start = nodePos(from),
                end = nodePos(to),
                strokeWidth = if (isEdgeActive) 2.5.dp.toPx() else 1.5.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // Draw Tesla 3 - 6 - 9 sacred triangle in ChampagneGold
        val teslaNodes = listOf(3, 6, 9)
        val isTeslaHighlighted = highlightedDigit in teslaNodes
        for (i in teslaNodes.indices) {
            val from = teslaNodes[i]
            val to = teslaNodes[(i + 1) % teslaNodes.size]
            drawLine(
                color = palette.morningGold.copy(alpha = if (isTeslaHighlighted) 1f else 0.7f),
                start = nodePos(from),
                end = nodePos(to),
                strokeWidth = if (isTeslaHighlighted) 3.dp.toPx() else 2.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // Draw 9 digit nodes
        for (digit in 1..9) {
            val pos = nodePos(digit)
            val isTesla = digit in teslaNodes
            val isSelected = digit == highlightedDigit
            val nodeRadius = if (isSelected) 20.dp.toPx() else 16.dp.toPx()
            val fillColor = when {
                isSelected && isTesla -> palette.morningGold
                isSelected -> palette.afternoonCyan
                else -> surfaceColor
            }
            val borderColor = when {
                isTesla -> palette.morningGold
                else -> palette.afternoonCyan.copy(alpha = 0.65f)
            }

            if (isSelected) {
                drawCircle(
                    color = borderColor.copy(alpha = 0.25f),
                    radius = nodeRadius + 7.dp.toPx(),
                    center = pos
                )
            }

            drawCircle(
                color = fillColor,
                radius = nodeRadius,
                center = pos
            )
            drawCircle(
                color = borderColor,
                radius = nodeRadius,
                center = pos,
                style = Stroke(width = if (isSelected) 2.5.dp.toPx() else 1.5.dp.toPx())
            )

            val labelColor = if (isSelected) palette.deepBackdrop else if (isTesla) palette.morningGold else textPrimary
            val measured = textMeasurer.measure(
                text = digit.toString(),
                style = TextStyle(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (isSelected) 16.sp else 14.sp,
                    color = labelColor
                )
            )
            drawText(
                textLayoutResult = measured,
                topLeft = Offset(
                    x = pos.x - measured.size.width / 2f,
                    y = pos.y - measured.size.height / 2f
                )
            )
        }

        // Center vortex root label
        val centerLabel = textMeasurer.measure(
            text = "FLUX $highlightedDigit",
            style = TextStyle(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 11.sp,
                color = textSecondary
            )
        )
        drawText(
            textLayoutResult = centerLabel,
            topLeft = Offset(
                x = center.x - centerLabel.size.width / 2f,
                y = center.y - centerLabel.size.height / 2f
            )
        )
    }
}
