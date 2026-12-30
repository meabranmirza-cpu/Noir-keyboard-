package com.example.ime.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.ShiftState

@Composable
fun ShiftKeyIcon(
    shiftState: ShiftState,
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.085f

        val arrow = Path().apply {
            moveTo(w * 0.50f, h * 0.14f)
            lineTo(w * 0.88f, h * 0.54f)
            lineTo(w * 0.67f, h * 0.54f)
            lineTo(w * 0.67f, h * 0.77f)
            lineTo(w * 0.33f, h * 0.77f)
            lineTo(w * 0.33f, h * 0.54f)
            lineTo(w * 0.12f, h * 0.54f)
            close()
        }

        if (shiftState == ShiftState.OFF) {
            drawPath(
                path = arrow,
                color = color,
                style = Stroke(width = stroke, join = StrokeJoin.Round, cap = StrokeCap.Round)
            )
        } else {
            drawPath(path = arrow, color = color)
            if (shiftState == ShiftState.CAPS_LOCK) {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(w * 0.30f, h * 0.86f),
                    size = Size(w * 0.40f, h * 0.10f),
                    cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
                )
            }
        }
    }
}

@Composable
fun BackspaceKeyIcon(
    color: Color,
    filled: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 22.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.075f
        val body = Path().apply {
            moveTo(w * 0.33f, h * 0.22f)
            lineTo(w * 0.86f, h * 0.22f)
            quadraticTo(w * 0.94f, h * 0.22f, w * 0.94f, h * 0.32f)
            lineTo(w * 0.94f, h * 0.68f)
            quadraticTo(w * 0.94f, h * 0.78f, w * 0.86f, h * 0.78f)
            lineTo(w * 0.33f, h * 0.78f)
            lineTo(w * 0.10f, h * 0.50f)
            close()
        }

        if (filled) {
            drawPath(path = body, color = color)
            val luminance = 0.299f * color.red + 0.587f * color.green + 0.114f * color.blue
            val xColor = if (luminance > 0.55f) Color(0xFF1C1C1E) else Color.White
            drawLine(xColor, Offset(w * 0.48f, h * 0.38f), Offset(w * 0.72f, h * 0.62f), stroke, StrokeCap.Round)
            drawLine(xColor, Offset(w * 0.72f, h * 0.38f), Offset(w * 0.48f, h * 0.62f), stroke, StrokeCap.Round)
        } else {
            drawPath(path = body, color = color, style = Stroke(stroke, join = StrokeJoin.Round))
            drawLine(color, Offset(w * 0.48f, h * 0.38f), Offset(w * 0.72f, h * 0.62f), stroke, StrokeCap.Round)
            drawLine(color, Offset(w * 0.72f, h * 0.38f), Offset(w * 0.48f, h * 0.62f), stroke, StrokeCap.Round)
        }
    }
}

@Composable
fun GlobeKeyIcon(
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.07f
        val r = w * 0.40f
        val cx = w / 2f
        val cy = h / 2f
        drawCircle(color = color, radius = r, center = Offset(cx, cy), style = Stroke(stroke))
        drawOval(
            color = color,
            topLeft = Offset(cx - r * 0.48f, cy - r),
            size = Size(r * 0.96f, r * 2f),
            style = Stroke(stroke)
        )
        drawLine(color, Offset(cx - r, cy), Offset(cx + r, cy), stroke)
        drawLine(color, Offset(cx - r * 0.85f, cy - r * 0.45f), Offset(cx + r * 0.85f, cy - r * 0.45f), stroke * 0.85f)
        drawLine(color, Offset(cx - r * 0.85f, cy + r * 0.45f), Offset(cx + r * 0.85f, cy + r * 0.45f), stroke * 0.85f)
    }
}
