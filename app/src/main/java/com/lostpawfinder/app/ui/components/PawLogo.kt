package com.lostpawfinder.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun PawLogo(
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    background: Color = MaterialTheme.colorScheme.primary,
    foreground: Color = Color.White
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(background),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size * 0.62f)) {
            drawPaw(foreground)
        }
    }
}

private fun DrawScope.drawPaw(color: Color) {
    val w = size.width
    val h = size.height
    // Main pad
    val pad = Path().apply {
        moveTo(w * 0.5f, h * 0.55f)
        cubicTo(w * 0.32f, h * 0.55f, w * 0.22f, h * 0.68f, w * 0.22f, h * 0.80f)
        cubicTo(w * 0.22f, h * 0.92f, w * 0.35f, h * 0.97f, w * 0.5f, h * 0.97f)
        cubicTo(w * 0.65f, h * 0.97f, w * 0.78f, h * 0.92f, w * 0.78f, h * 0.80f)
        cubicTo(w * 0.78f, h * 0.68f, w * 0.68f, h * 0.55f, w * 0.5f, h * 0.55f)
        close()
    }
    drawPath(pad, color)

    val toes = listOf(
        Triple(0.17f, 0.38f, 0.13f),
        Triple(0.38f, 0.24f, 0.14f),
        Triple(0.62f, 0.24f, 0.14f),
        Triple(0.83f, 0.38f, 0.13f)
    )
    for ((cx, cy, r) in toes) {
        drawCircle(
            color = color,
            radius = w * r,
            center = Offset(w * cx, h * cy)
        )
    }
}
