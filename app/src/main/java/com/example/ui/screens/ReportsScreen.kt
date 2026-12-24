package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ReportRange
import com.example.ui.AttendanceUiState
import com.example.ui.StudentStats
import com.example.ui.components.AttendanceDonutChart
import com.example.ui.components.DailyTrendBarChart
import com.example.ui.components.InitialsAvatar
import com.example.ui.components.RecentDotsRow
import com.example.ui.components.StatusLegendPill
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.StatusAbsent
import com.example.ui.theme.StatusExcused
import com.example.ui.theme.StatusLate
import com.example.ui.theme.StatusPresent

@Composable
fun ReportsScreen(
  state: AttendanceUiState,
  onRangeChange: (ReportRange) -> Unit,
  onClassFilterChange: (Long?) -> Unit,
  onInspectStudent: (StudentStats) -> Unit,
  onBuildCsv: () -> String,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val summary = state.reportSummary
  val chooserTitle = stringResource(R.string.reports_export_chooser)

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 32.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // Header + Export CSV
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = stringResource(R.string.reports_title),
            style = MaterialTheme.typography.displaySmall,
          )
          Text(
            text = stringResource(R.string.reports_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Button(
          onClick = {
            val csv = onBuildCsv()
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
              type = "text/csv"
              putExtra(Intent.EXTRA_SUBJECT, "SafeSchool Attendance Report")
              putExtra(Intent.EXTRA_TEXT, csv)
            }
            context.startActivity(Intent.createChooser(sendIntent, chooserTitle))
          },
          enabled = summary.breakdown.total > 0,
          shape = RoundedCornerShape(14.dp),
          contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
          modifier = Modifier.testTag("export_csv_button"),
        ) {
          Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("CSV")
        }
      }
    }

    // Time Range Chips
    item {
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ReportRange.entries.forEach { range ->
          FilterChip(
            selected = state.reportRange == range,
            onClick = { onRangeChange(range) },
            label = { Text(range.label) },
            modifier = Modifier.testTag("range_chip_${range.name}"),
          )
        }
      }
    }

    // Class Filter Chips
    if (state.classes.size > 1) {
      item {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          item {
            FilterChip(
              selected = state.reportClassFilterId == null,
              onClick = { onClassFilterChange(null) },
              label = { Text(stringResource(R.string.reports_all_classes)) },
            )
          }
          items(state.classes, key = { it.id }) { schoolClass ->
            FilterChip(
              selected = state.reportClassFilterId == schoolClass.id,
              onClick = { onClassFilterChange(schoolClass.id) },
              label = { Text(schoolClass.name) },
            )
          }
        }
      }
    }

    // 4 KPI Cards (2x2 grid)
    item {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          ReportKpiCard(
            label = stringResource(R.string.reports_kpi_rate),
            value = if (summary.breakdown.total > 0) "${summary.breakdown.attendancePercent}%" else "—",
            accent = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f),
          )
          ReportKpiCard(
            label = stringResource(R.string.reports_kpi_sessions),
            value = "${summary.totalSessions}",
            accent = StatusExcused,
            modifier = Modifier.weight(1f),
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          ReportKpiCard(
            label = stringResource(R.string.reports_kpi_perfect),
            value = "${summary.perfectAttendanceCount}",
            accent = StatusPresent,
            modifier = Modifier.weight(1f),
          )
          ReportKpiCard(
            label = stringResource(R.string.reports_kpi_risk),
            value = "${summary.watchlist.size}",
            accent = if (summary.watchlist.isNotEmpty()) StatusAbsent else StatusPresent,
            modifier = Modifier.weight(1f),
          )
        }
      }
    }

    // Daily Trend Bar Chart
    item {
      Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Text(
            text = stringResource(R.string.reports_daily_trend),
            style = MaterialTheme.typography.titleMedium,
          )
          DailyTrendBarChart(points = summary.dailyTrend)
        }
      }
    }

    // Status Breakdown Donut
    item {
      Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Text(
            text = stringResource(R.string.reports_status_breakdown),
            style = MaterialTheme.typography.titleMedium,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(20.dp),
          ) {
            AttendanceDonutChart(
              breakdown = summary.breakdown,
              size = 114.dp,
              strokeWidth = 12.dp,
            )
            Column(
              modifier = Modifier.weight(1f),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              StatusLegendPill(
                label = stringResource(R.string.status_present),
                count = summary.breakdown.present,
                color = StatusPresent,
                modifier = Modifier.fillMaxWidth(),
              )
              StatusLegendPill(
                label = stringResource(R.string.status_late),
                count = summary.breakdown.late,
                color = StatusLate,
                modifier = Modifier.fillMaxWidth(),
              )
              StatusLegendPill(
                label = stringResource(R.string.status_absent),
                count = summary.breakdown.absent,
                color = StatusAbsent,
                modifier = Modifier.fillMaxWidth(),
              )
              StatusLegendPill(
                label = stringResource(R.string.status_excused),
                count = summary.breakdown.excused,
                color = StatusExcused,
                modifier = Modifier.fillMaxWidth(),
              )
            }
          }
        }
      }
    }

    // Watchlist
    item {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = if (summary.watchlist.isNotEmpty()) {
            Icons.Rounded.WarningAmber
          } else {
            Icons.Rounded.CheckCircleOutline
          },
          contentDescription = null,
          tint = if (summary.watchlist.isNotEmpty()) StatusAbsent else StatusPresent,
          modifier = Modifier.size(20.dp),
        )
        Text(
          text = stringResource(R.string.reports_watchlist_title),
          style = MaterialTheme.typography.titleMedium,
        )
      }
    }

    if (summary.watchlist.isEmpty()) {
      item {
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = MaterialTheme.colorScheme.surfaceContainerLowest,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = stringResource(R.string.reports_watchlist_empty),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp),
          )
        }
      }
    } else {
      items(summary.watchlist, key = { it.student.id }) { stats ->
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = MaterialTheme.colorScheme.surfaceContainerLowest,
          border = BorderStroke(1.dp, StatusAbsent.copy(alpha = 0.28f)),
          modifier = Modifier
            .fillMaxWidth()
            .clickable { onInspectStudent(stats) },
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            InitialsAvatar(
              name = stats.student.fullName,
              tintColor = StatusAbsent,
              size = 42.dp,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(
              modifier = Modifier.weight(1f),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Text(
                text = stats.student.fullName,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = "${stats.className} · ${stats.student.rollNumber}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              RecentDotsRow(dots = stats.recentDots)
            }
            Column(horizontalAlignment = Alignment.End) {
              Text(
                text = "${stats.breakdown.attendancePercent}%",
                style = MaterialTheme.typography.titleLarge.copy(
                  fontFamily = MonoFontFamily,
                  fontWeight = FontWeight.Bold,
                ),
                color = StatusAbsent,
              )
              Text(
                text = "${stats.breakdown.absent} absent",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ReportKpiCard(
  label: String,
  value: String,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLowest,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = value,
        style = MaterialTheme.typography.headlineMedium.copy(
          fontFamily = MonoFontFamily,
          fontWeight = FontWeight.Bold,
        ),
        color = accent,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
