package com.example.soundlevel.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.soundlevel.audio.DbMath
import com.example.soundlevel.ui.levelColor
import com.example.soundlevel.ui.levelLabel

private const val START_ANGLE = 150f
private const val SWEEP_ANGLE = 240f

/** Arc gauge with the current level in the centre. [db] is null before the first reading. */
@Composable
fun DbGauge(db: Float?, statusText: String?, modifier: Modifier = Modifier) {
    val value = db ?: 0f
    val fraction by animateFloatAsState((value / DbMath.MAX_SPL).coerceIn(0f, 1f), label = "gauge")
    val color by animateColorAsState(levelColor(value), label = "gaugeColor")
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Box(modifier.aspectRatio(1f), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = size.minDimension * 0.08f
            val inset = stroke / 2
            val arcSize = Size(size.width - stroke, size.height - stroke)
            val topLeft = Offset(inset, inset)
            drawArc(trackColor, START_ANGLE, SWEEP_ANGLE, false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
            if (fraction > 0f) {
                drawArc(color, START_ANGLE, SWEEP_ANGLE * fraction, false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = db?.let { "%.0f".format(it) } ?: "--",
                fontSize = 72.sp,
                fontWeight = FontWeight.Bold,
            )
            Text("dB", style = MaterialTheme.typography.titleLarge)
            Text(
                text = statusText ?: db?.let { stringResource(levelLabel(it)) } ?: "",
                style = MaterialTheme.typography.titleMedium,
                color = if (statusText == null && db != null) color else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
