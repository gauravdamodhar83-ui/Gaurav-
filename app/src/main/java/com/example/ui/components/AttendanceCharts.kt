package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AttendanceStatus
import com.example.ui.DailyTrendPoint
import com.example.ui.DayStatusDot
import com.example.ui.StatusBreakdown
import com.example.ui.theme.ClassAccents
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.StatusAbsent
import com.example.ui.theme.StatusAbsentSoft
import com.example.ui.theme.StatusExcused
import com.example.ui.theme.StatusExcusedSoft
import com.example.ui.theme.StatusLate
import com.example.ui.theme.StatusLateSoft
import com.example.ui.theme.StatusPresent
import com.example.ui.theme.StatusPresentSoft

fun statusColor(status: AttendanceStatus): Color = when (status) {
  AttendanceStatus.PRESENT -> StatusPresent
  AttendanceStatus.ABSENT -> StatusAbsent
  AttendanceStatus.LATE -> StatusLate
  AttendanceStatus.EXCUSED -> StatusExcused
}

fun statusSoftColor(status: AttendanceStatus): Color = when (status) {
  AttendanceStatus.PRESENT -> StatusPresentSoft
  AttendanceStatus.ABSENT -> StatusAbsentSoft
  AttendanceStatus.LATE -> StatusLateSoft
  AttendanceStatus.EXCUSED -> StatusExcusedSoft
}

fun classAccentColor(index: Int): Color = ClassAccents[index.mod(ClassAccents.size)]

@Composable
fun AttendanceDonutChart(
  breakdown: StatusBreakdown,
  modifier: Modifier = Modifier,
  size: Dp = 112.dp,
  strokeWidth: Dp = 12.dp,
  centerTextColor: Color = MaterialTheme.colorScheme.onSurface,
  centerSubColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
  trackColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
) {
  val cd = stringResource(R.string.cd_attendance_ring)
  val total = breakdown.total
  val animatedSweep by animateFloatAsState(
    targetValue = 1f,
    animationSpec = spring(stiffness = Spring.StiffnessLow),
    label = "donut_sweep",
  )

  Box(
    modifier = modifier
      .size(size)
      .semantics { contentDescription = cd },
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val strokePx = strokeWidth.toPx()
      val diameter = this.size.minDimension - strokePx
      val topLeft = Offset(strokePx / 2f, strokePx / 2f)
      val arcSize = Size(diameter, diameter)
      val stroke = Stroke(width = strokePx, cap = StrokeCap.Round)

      drawArc(
        color = trackColor,
        startAngle = 0f,
        sweepAngle = 360f,
        useCenter = false,
        topLeft = topLeft,
        size = arcSize,
        style = stroke,
      )

      if (total > 0) {
        val segments = listOf(
          breakdown.present to StatusPresent,
          breakdown.late to StatusLate,
          breakdown.excused to StatusExcused,
          breakdown.absent to StatusAbsent,
        ).filter { it.first > 0 }

        var startAngle = -90f
        val gapAngle = if (segments.size > 1) 4f else 0f
        segments.forEach { (count, color) ->
          val rawSweep = (count.toFloat() / total.toFloat()) * 360f * animatedSweep
          val drawSweep = (rawSweep - gapAngle).coerceAtLeast(2f)
          drawArc(
            color = color,
            startAngle = startAngle + gapAngle / 2f,
            sweepAngle = drawSweep,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokePx, cap = StrokeCap.Butt),
          )
          startAngle += rawSweep
        }
      }
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      Text(
        text = if (total > 0) "${breakdown.attendancePercent}%" else "—",
        style = MaterialTheme.typography.titleLarge.copy(
          fontFamily = DisplayFontFamily,
          fontSize = if (size >= 110.dp) 26.sp else 20.sp,
          fontWeight = FontWeight.Bold,
        ),
        color = centerTextColor,
      )
      Text(
        text = if (total > 0) "$total marked" else "No logs",
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
        color = centerSubColor,
      )
    }
  }
}

@Composable
fun DailyTrendBarChart(
  points: List<DailyTrendPoint>,
  modifier: Modifier = Modifier,
) {
  val cd = stringResource(R.string.cd_trend_chart)
  val primaryColor = MaterialTheme.colorScheme.primary
  val gridColor = MaterialTheme.colorScheme.outlineVariant
  val barEmptyColor = MaterialTheme.colorScheme.surfaceContainerHighest
  val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
  val animProgress by animateFloatAsState(
    targetValue = 1f,
    animationSpec = spring(stiffness = Spring.StiffnessLow),
    label = "bar_progress",
  )

  if (points.isEmpty()) {
    Box(
      modifier = modifier
        .fillMaxWidth()
        .height(160.dp),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = stringResource(R.string.reports_no_data),
        style = MaterialTheme.typography.bodyMedium,
        color = labelColor,
      )
    }
    return
  }

  Column(
    modifier = modifier
      .fillMaxWidth()
      .semantics { contentDescription = cd },
  ) {
    Canvas(
      modifier = Modifier
        .fillMaxWidth()
        .height(152.dp),
    ) {
      val bottomPadding = 6.dp.toPx()
      val topPadding = 12.dp.toPx()
      val chartHeight = size.height - topPadding - bottomPadding

      // Horizontal guide lines at 25, 50, 75, 100%
      listOf(0f, 0.25f, 0.5f, 0.75f, 1f).forEach { level ->
        val y = topPadding + chartHeight * (1f - level)
        drawLine(
          color = gridColor,
          start = Offset(0f, y),
          end = Offset(size.width, y),
          strokeWidth = 1.dp.toPx(),
        )
      }

      val slotWidth = size.width / points.size
      val barWidth = (slotWidth * 0.52f).coerceAtMost(32.dp.toPx())

      points.forEachIndexed { index, point ->
        val centerX = slotWidth * index + slotWidth / 2f
        val left = centerX - barWidth / 2f
        val hasData = point.breakdown.total > 0
        val rate = if (hasData) point.breakdown.attendanceRate else 0f

        // Background slot capsule
        drawRoundRect(
          color = barEmptyColor.copy(alpha = 0.55f),
          topLeft = Offset(left, topPadding),
          size = Size(barWidth, chartHeight),
          cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
        )

        if (hasData) {
          val barHeight = (chartHeight * rate * animProgress).coerceAtLeast(8.dp.toPx())
          val barColor = when {
            rate >= 0.90f -> primaryColor
            rate >= 0.80f -> StatusLate
            else -> StatusAbsent
          }
          drawRoundRect(
            color = barColor,
            topLeft = Offset(left, topPadding + chartHeight - barHeight),
            size = Size(barWidth, barHeight),
            cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(6.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
      points.forEach { point ->
        Column(
          modifier = Modifier.weight(1f),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text(
            text = if (point.breakdown.total > 0) "${point.breakdown.attendancePercent}%" else "–",
            style = MaterialTheme.typography.labelSmall.copy(
              fontFamily = MonoFontFamily,
              fontSize = 10.sp,
              fontWeight = FontWeight.Bold,
            ),
            color = if (point.breakdown.total > 0) {
              MaterialTheme.colorScheme.onSurface
            } else {
              labelColor.copy(alpha = 0.6f)
            },
            maxLines = 1,
          )
          Text(
            text = point.shortLabel,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = labelColor,
            maxLines = 1,
            overflow = TextOverflow.Clip,
          )
        }
      }
    }
  }
}

@Composable
fun MiniSparkline(
  rates: List<Float>,
  lineColor: Color,
  modifier: Modifier = Modifier,
) {
  Canvas(modifier = modifier) {
    if (rates.size < 2) return@Canvas
    val pad = 3.dp.toPx()
    val w = size.width - pad * 2
    val h = size.height - pad * 2
    val stepX = w / (rates.size - 1)
    val path = Path()
    rates.forEachIndexed { i, raw ->
      val clamped = raw.coerceIn(0f, 1f)
      val x = pad + i * stepX
      val y = pad + h * (1f - clamped)
      if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    drawPath(
      path = path,
      color = lineColor,
      style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
    )
    rates.forEachIndexed { i, raw ->
      if (raw > 0f) {
        val x = pad + i * stepX
        val y = pad + h * (1f - raw.coerceIn(0f, 1f))
        drawCircle(
          color = lineColor,
          radius = 2.4.dp.toPx(),
          center = Offset(x, y),
        )
      }
    }
  }
}

@Composable
fun InitialsAvatar(
  name: String,
  tintColor: Color,
  modifier: Modifier = Modifier,
  size: Dp = 42.dp,
) {
  val initials = name
    .trim()
    .split(" ")
    .filter { it.isNotBlank() }
    .take(2)
    .joinToString("") { it.first().uppercase() }
    .ifEmpty { "?" }

  Box(
    modifier = modifier
      .size(size)
      .clip(CircleShape)
      .background(tintColor.copy(alpha = 0.14f)),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = initials,
      style = MaterialTheme.typography.titleSmall.copy(
        fontSize = (size.value * 0.34f).sp,
        fontWeight = FontWeight.Bold,
      ),
      color = tintColor,
    )
  }
}

@Composable
fun RecentDotsRow(
  dots: List<DayStatusDot>,
  modifier: Modifier = Modifier,
) {
  val emptyDotColor = MaterialTheme.colorScheme.outlineVariant
  Row(
    modifier = modifier,
    horizontalArrangement = Arrangement.spacedBy(5.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    dots.forEach { dot ->
      val color = dot.status?.let { statusColor(it) } ?: emptyDotColor
      Box(
        modifier = Modifier
          .size(9.dp)
          .clip(CircleShape)
          .background(color),
      )
    }
  }
}

@Composable
fun StatusLegendPill(
  label: String,
  count: Int,
  color: Color,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier
      .clip(RoundedCornerShape(50))
      .background(color.copy(alpha = 0.12f))
      .paddingHorizontalVertical(horizontal = 10.dp, vertical = 5.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(
      modifier = Modifier
        .size(7.dp)
        .clip(CircleShape)
        .background(color),
    )
    Spacer(modifier = Modifier.width(6.dp))
    Text(
      text = "$count",
      style = MaterialTheme.typography.labelSmall.copy(
        fontFamily = MonoFontFamily,
        fontWeight = FontWeight.Bold,
      ),
      color = color,
    )
    Spacer(modifier = Modifier.width(4.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
      color = MaterialTheme.colorScheme.onSurface,
      maxLines = 1,
    )
  }
}

private fun Modifier.paddingHorizontalVertical(horizontal: Dp, vertical: Dp): Modifier =
  this.padding(horizontal = horizontal, vertical = vertical)
