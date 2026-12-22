package com.example.soundlevel.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.soundlevel.audio.DbMath
import com.example.soundlevel.ui.LOUD_THRESHOLD
import com.example.soundlevel.ui.LevelAmber
import com.example.soundlevel.ui.LevelGreen
import com.example.soundlevel.ui.LevelRed
import com.example.soundlevel.ui.MODERATE_THRESHOLD

private val GRID_LINES = listOf(30f, 60f, 90f, 120f)

/**
 * Scrolling line chart of recent levels. The newest sample is at the right edge;
 * [capacity] samples fill the full width.
 */
@Composable
fun HistoryChart(history: List<Float>, capacity: Int, modifier: Modifier = Modifier) {
    val textMeasurer = rememberTextMeasurer()
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val labelStyle = TextStyle(color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)

    Canvas(modifier) {
        val labelWidth = 28.dp.toPx()
        val chartLeft = labelWidth
        val chartWidth = size.width - chartLeft
        val h = size.height
        fun yFor(db: Float) = h - (db / DbMath.MAX_SPL).coerceIn(0f, 1f) * h

        GRID_LINES.forEach { db ->
            val y = yFor(db)
            drawLine(gridColor, Offset(chartLeft, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
            val label = textMeasurer.measure(db.toInt().toString(), labelStyle)
            val labelY = (y - label.size.height / 2f).coerceIn(0f, h - label.size.height)
            drawText(label, topLeft = Offset(0f, labelY))
        }

        if (history.size < 2) return@Canvas

        val step = chartWidth / (capacity - 1).coerceAtLeast(1)
        val startX = size.width - step * (history.size - 1)
        val path = Path()
        history.forEachIndexed { i, db ->
            val x = startX + i * step
            val y = yFor(db)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }

        // Colour bands follow the gauge: red at the top, amber in the middle, green below.
        val loudStop = 1f - LOUD_THRESHOLD / DbMath.MAX_SPL
        val moderateStop = 1f - MODERATE_THRESHOLD / DbMath.MAX_SPL
        val brush = Brush.verticalGradient(
            0f to LevelRed,
            loudStop to LevelRed,
            loudStop + 0.001f to LevelAmber,
            moderateStop to LevelAmber,
            moderateStop + 0.001f to LevelGreen,
            1f to LevelGreen,
            startY = 0f,
            endY = h,
        )
        drawPath(path, brush, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}
