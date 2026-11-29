package se.sojo.calculator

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
import androidx.compose.ui.unit.dp

@Composable
internal fun CloseIcon(
    color: Color,
    modifier: Modifier = Modifier.size(18.dp),
) {
    Canvas(modifier) {
        val stroke = 2.dp.toPx()
        val padding = size.minDimension * 0.22f
        drawLine(
            color = color,
            start = Offset(padding, padding),
            end = Offset(size.width - padding, size.height - padding),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = color,
            start = Offset(size.width - padding, padding),
            end = Offset(padding, size.height - padding),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
internal fun TrashIcon(
    color: Color,
    modifier: Modifier = Modifier.size(20.dp),
) {
    Canvas(modifier) {
        val stroke = 1.8.dp.toPx()
        val left = size.width * 0.24f
        val right = size.width * 0.76f
        val top = size.height * 0.28f
        val bottom = size.height * 0.86f

        drawLine(
            color = color,
            start = Offset(size.width * 0.18f, top),
            end = Offset(size.width * 0.82f, top),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = color,
            start = Offset(size.width * 0.39f, size.height * 0.15f),
            end = Offset(size.width * 0.61f, size.height * 0.15f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
        drawRoundRect(
            color = color,
            topLeft = Offset(left, top + stroke),
            size = Size(right - left, bottom - top - stroke),
            cornerRadius = CornerRadius(size.width * 0.08f),
            style = Stroke(width = stroke),
        )
        drawLine(
            color = color,
            start = Offset(size.width * 0.42f, size.height * 0.4f),
            end = Offset(size.width * 0.42f, size.height * 0.73f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = color,
            start = Offset(size.width * 0.58f, size.height * 0.4f),
            end = Offset(size.width * 0.58f, size.height * 0.73f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
    }
}

/**
 * Small vibration/feedback glyph. A diagonal slash is drawn when feedback is
 * disabled, keeping the toggle readable without relying on platform emoji.
 */
@Composable
internal fun FeedbackIcon(
    enabled: Boolean,
    color: Color,
    modifier: Modifier = Modifier.size(20.dp),
) {
    Canvas(modifier) {
        val stroke = 1.8.dp.toPx()
        val phoneLeft = size.width * 0.37f
        val phoneRight = size.width * 0.63f
        val phoneTop = size.height * 0.18f
        val phoneBottom = size.height * 0.82f

        drawRoundRect(
            color = color,
            topLeft = Offset(phoneLeft, phoneTop),
            size = Size(phoneRight - phoneLeft, phoneBottom - phoneTop),
            cornerRadius = CornerRadius(size.width * 0.06f),
            style = Stroke(width = stroke),
        )

        val waveStyle = Stroke(width = stroke, cap = StrokeCap.Round)
        val leftWave = Path().apply {
            moveTo(size.width * 0.30f, size.height * 0.32f)
            quadraticTo(
                size.width * 0.17f,
                size.height * 0.50f,
                size.width * 0.30f,
                size.height * 0.68f,
            )
        }
        val rightWave = Path().apply {
            moveTo(size.width * 0.70f, size.height * 0.32f)
            quadraticTo(
                size.width * 0.83f,
                size.height * 0.50f,
                size.width * 0.70f,
                size.height * 0.68f,
            )
        }
        drawPath(leftWave, color, style = waveStyle)
        drawPath(rightWave, color, style = waveStyle)

        if (!enabled) {
            drawLine(
                color = color,
                start = Offset(size.width * 0.18f, size.height * 0.84f),
                end = Offset(size.width * 0.82f, size.height * 0.16f),
                strokeWidth = stroke * 1.2f,
                cap = StrokeCap.Round,
            )
        }
    }
}

@Composable
internal fun ChevronIcon(
    up: Boolean,
    color: Color,
    modifier: Modifier = Modifier.size(16.dp),
) {
    Canvas(modifier) {
        val stroke = 2.dp.toPx()
        val topY = if (up) size.height * 0.64f else size.height * 0.36f
        val tipY = if (up) size.height * 0.36f else size.height * 0.64f
        val path = Path().apply {
            moveTo(size.width * 0.18f, topY)
            lineTo(size.width * 0.5f, tipY)
            lineTo(size.width * 0.82f, topY)
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(
                width = stroke,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
        )
    }
}
