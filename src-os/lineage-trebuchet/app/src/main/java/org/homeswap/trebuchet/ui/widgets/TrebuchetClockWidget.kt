package org.homeswap.trebuchet.ui.widgets

import android.content.Intent
import android.provider.AlarmClock
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin
import org.homeswap.trebuchet.util.SafeIntents

/**
 * The single built-in Trebuchet Clock widget.
 * Scales proportionally larger when resized bigger on the grid.
 * Renders a classic digital clock when wide, and switches to an analog clock dial when tall/square.
 */
@Composable
fun TrebuchetClockWidget(
    nowMs: Long,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val timeText = remember(nowMs) {
        try {
            SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(nowMs))
        } catch (_: Throwable) {
            "--:--"
        }
    }
    val dateText = remember(nowMs) {
        try {
            SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date(nowMs))
        } catch (_: Throwable) {
            ""
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(24.dp))
            .clickable(enabled = enabled) {
                SafeIntents.safeStartActivity(
                    context,
                    Intent(AlarmClock.ACTION_SHOW_ALARMS),
                    "Unable to open Clock",
                )
            }
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        val showAnalog = maxHeight >= 150.dp && maxWidth <= maxHeight * 1.45f

        if (showAnalog) {
            val cal = remember(nowMs) { Calendar.getInstance().apply { timeInMillis = nowMs } }
            val hour = cal.get(Calendar.HOUR)
            val minute = cal.get(Calendar.MINUTE)
            val accentColor = MaterialTheme.colorScheme.primary
            val dialRingColor = Color.White.copy(alpha = 0.85f)
            val dialFillColor = Color(0xFF0B1A1C).copy(alpha = 0.52f)
            val dateSp = (minOf(maxHeight.value, maxWidth.value) * 0.075f).coerceIn(11f, 22f).sp

            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val r = size.minDimension / 2f
                        val cx = size.width / 2f
                        val cy = size.height / 2f

                        drawCircle(color = dialFillColor, radius = r, center = Offset(cx, cy))
                        drawCircle(
                            color = dialRingColor.copy(alpha = 0.35f),
                            radius = r,
                            center = Offset(cx, cy),
                            style = Stroke(width = (r * 0.03f).coerceIn(2f, 5f)),
                        )

                        for (i in 0 until 12) {
                            val angle = Math.toRadians((i * 30 - 90).toDouble())
                            val isCardinal = i % 3 == 0
                            val innerR = r * if (isCardinal) 0.78f else 0.85f
                            val outerR = r * 0.92f
                            drawLine(
                                color = if (isCardinal) dialRingColor else dialRingColor.copy(alpha = 0.45f),
                                start = Offset(cx + (innerR * cos(angle)).toFloat(), cy + (innerR * sin(angle)).toFloat()),
                                end = Offset(cx + (outerR * cos(angle)).toFloat(), cy + (outerR * sin(angle)).toFloat()),
                                strokeWidth = (r * if (isCardinal) 0.042f else 0.024f).coerceIn(2f, 6f),
                                cap = StrokeCap.Round,
                            )
                        }

                        val hAngle = Math.toRadians((((hour + minute / 60f) * 30f) - 90f).toDouble())
                        drawLine(
                            color = Color.White,
                            start = Offset(cx, cy),
                            end = Offset(cx + (r * 0.48f * cos(hAngle)).toFloat(), cy + (r * 0.48f * sin(hAngle)).toFloat()),
                            strokeWidth = (r * 0.075f).coerceIn(4f, 12f),
                            cap = StrokeCap.Round,
                        )

                        val mAngle = Math.toRadians(((minute * 6f) - 90f).toDouble())
                        drawLine(
                            color = accentColor,
                            start = Offset(cx, cy),
                            end = Offset(cx + (r * 0.70f * cos(mAngle)).toFloat(), cy + (r * 0.70f * sin(mAngle)).toFloat()),
                            strokeWidth = (r * 0.055f).coerceIn(3f, 8f),
                            cap = StrokeCap.Round,
                        )

                        drawCircle(
                            color = accentColor,
                            radius = (r * 0.06f).coerceIn(4f, 10f),
                            center = Offset(cx, cy),
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = dateText,
                    style = TextStyle(
                        color = Color.White.copy(alpha = 0.92f),
                        fontSize = dateSp,
                        fontWeight = FontWeight.Medium,
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.55f),
                            offset = Offset(0f, 1.5f),
                            blurRadius = 4f,
                        ),
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        } else {
            val timeSp = minOf(maxHeight.value * 0.56f, maxWidth.value * 0.25f).coerceIn(24f, 120f).sp
            val dateSp = minOf(maxHeight.value * 0.14f, maxWidth.value * 0.055f).coerceIn(11f, 24f).sp
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = timeText,
                    style = TextStyle(
                        color = Color.White,
                        fontSize = timeSp,
                        fontWeight = FontWeight.Light,
                        letterSpacing = (-1.5).sp,
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.45f),
                            offset = Offset(0f, 2f),
                            blurRadius = 6f,
                        ),
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = dateText.uppercase(Locale.getDefault()),
                    style = TextStyle(
                        color = Color.White.copy(alpha = 0.88f),
                        fontSize = dateSp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 1.2.sp,
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.45f),
                            offset = Offset(0f, 1.5f),
                            blurRadius = 4f,
                        ),
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
