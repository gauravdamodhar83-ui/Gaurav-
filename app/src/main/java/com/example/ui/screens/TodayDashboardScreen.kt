package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.DateUtils
import com.example.ui.AttendanceUiState
import com.example.ui.ClassSummary
import com.example.ui.StudentStats
import com.example.ui.components.AttendanceDonutChart
import com.example.ui.components.CloudSyncBanner
import com.example.ui.components.InitialsAvatar
import com.example.ui.components.MiniSparkline
import com.example.ui.components.StatusLegendPill
import com.example.ui.components.classAccentColor
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.ForestTealDeep
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.StatusAbsent
import com.example.ui.theme.StatusLate
import com.example.ui.theme.StatusPresent
import com.example.ui.theme.SunlitAmber

@Composable
fun TodayDashboardScreen(
  state: AttendanceUiState,
  onOpenRollCall: (classId: Long, dateEpochDay: Long) -> Unit,
  onOpenQrScanner: (classId: Long?, dateEpochDay: Long) -> Unit,
  onAddClassClick: () -> Unit,
  onInspectStudent: (StudentStats) -> Unit,
  onRestoreSampleData: () -> Unit,
  onRequestClearAll: () -> Unit,
  onSwitchRole: () -> Unit,
  isCloudSignedIn: Boolean = false,
  userEmail: String? = null,
  isSyncingCloud: Boolean = false,
  onSyncNow: () -> Unit = {},
  onAuthChanged: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  var menuExpanded by remember { mutableStateOf(false) }
  val nextPendingClass = remember(state.classSummaries) {
    state.classSummaries.firstOrNull { !it.isTodayComplete && it.studentCount > 0 }
      ?: state.classSummaries.firstOrNull()
  }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 28.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // Editorial Greeting Header
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(modifier = Modifier.size(52.dp)) {
          Surface(
            shape = CircleShape,
            border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)),
            modifier = Modifier.size(50.dp),
          ) {
            Image(
              painter = painterResource(id = R.drawable.img_teacher_avatar),
              contentDescription = stringResource(R.string.cd_teacher_avatar),
              contentScale = ContentScale.Crop,
              modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape),
            )
          }
          Surface(
            shape = CircleShape,
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.background),
            modifier = Modifier
              .size(20.dp)
              .align(Alignment.BottomEnd),
          ) {
            Image(
              painter = painterResource(id = R.drawable.icon_safeschool_fg),
              contentDescription = stringResource(R.string.app_name),
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxSize(),
            )
          }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = stringResource(R.string.today_greeting),
              style = MaterialTheme.typography.headlineSmall,
              color = MaterialTheme.colorScheme.onBackground,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f, fill = false),
            )
            Surface(
              shape = RoundedCornerShape(50),
              color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
            ) {
              Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
              )
            }
          }
          Text(
            text = "${DateUtils.formatFullDate(state.todayEpochDay)} · ${
              stringResource(if (isCloudSignedIn) R.string.cloud_badge_live else R.string.today_local_badge)
            }",
            style = MaterialTheme.typography.bodySmall,
            color = if (isCloudSignedIn) StatusPresent else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Box {
          IconButton(
            onClick = { menuExpanded = true },
            modifier = Modifier.testTag("today_menu_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.MoreVert,
              contentDescription = stringResource(R.string.action_settings),
            )
          }
          DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
          ) {
            DropdownMenuItem(
              text = { Text(stringResource(R.string.action_switch_role)) },
              leadingIcon = { Icon(Icons.Rounded.SwapHoriz, contentDescription = null) },
              onClick = {
                menuExpanded = false
                onSwitchRole()
              },
            )
            DropdownMenuItem(
              text = { Text(stringResource(R.string.action_reset_sample)) },
              leadingIcon = { Icon(Icons.Rounded.Restore, contentDescription = null) },
              onClick = {
                menuExpanded = false
                onRestoreSampleData()
              },
            )
            DropdownMenuItem(
              text = { Text(stringResource(R.string.action_clear_all)) },
              leadingIcon = {
                Icon(
                  Icons.Rounded.DeleteSweep,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.error,
                )
              },
              onClick = {
                menuExpanded = false
                onRequestClearAll()
              },
            )
          }
        }
      }
    }

    // Cloud Sync / Google Sign-In Banner
    item {
      CloudSyncBanner(
        isSignedIn = isCloudSignedIn,
        userEmail = userEmail,
        promptText = stringResource(R.string.cloud_sync_teacher_prompt),
        isSyncing = isSyncingCloud,
        onSyncNow = if (isCloudSignedIn) onSyncNow else null,
        onAuthChanged = onAuthChanged,
      )
    }

    // Illustrated Hero Card with Daily Attendance Donut
    item {
      Surface(
        shape = RoundedCornerShape(26.dp),
        color = ForestTealDeep,
        tonalElevation = 4.dp,
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Box(modifier = Modifier.fillMaxWidth()) {
          Image(
            painter = painterResource(id = R.drawable.img_hero_classroom),
            contentDescription = stringResource(R.string.cd_hero_banner),
            contentScale = ContentScale.Crop,
            modifier = Modifier
              .matchParentSize()
              .clip(RoundedCornerShape(26.dp)),
          )
          Box(
            modifier = Modifier
              .matchParentSize()
              .background(
                Brush.horizontalGradient(
                  colors = listOf(
                    ForestTealDeep.copy(alpha = 0.94f),
                    ForestTealDeep.copy(alpha = 0.86f),
                    ForestTealDeep.copy(alpha = 0.62f),
                  )
                )
              )
          )

          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
          ) {
            Column(
              modifier = Modifier.weight(1f),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = "DAILY OVERVIEW",
                style = MaterialTheme.typography.labelSmall.copy(
                  fontFamily = MonoFontFamily,
                  color = Color(0xFFF3C677),
                  fontWeight = FontWeight.Bold,
                ),
              )
              Text(
                text = if (state.classes.isEmpty()) {
                  "Ready to start"
                } else {
                  "${state.todaySessionsCompleted} of ${state.classes.size} classes complete"
                },
                style = MaterialTheme.typography.headlineSmall.copy(
                  fontFamily = DisplayFontFamily,
                  color = Color.White,
                ),
              )
              Text(
                text = "${state.todayTotalBreakdown.present} present · ${state.todayTotalBreakdown.late} late · ${state.todayTotalBreakdown.absent} absent",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.86f),
              )
              Spacer(modifier = Modifier.height(2.dp))
              Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                if (nextPendingClass != null) {
                  Button(
                    onClick = { onOpenRollCall(nextPendingClass.schoolClass.id, state.todayEpochDay) },
                    colors = ButtonDefaults.buttonColors(
                      containerColor = SunlitAmber,
                      contentColor = Color.White,
                    ),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier.testTag("hero_take_roll_call_button"),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.PlayArrow,
                      contentDescription = null,
                      modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                      text = if (nextPendingClass.isTodayComplete) "Review" else "Roll Call",
                      style = MaterialTheme.typography.labelLarge,
                      maxLines = 1,
                    )
                  }
                }
                Surface(
                  shape = RoundedCornerShape(14.dp),
                  color = Color.White.copy(alpha = 0.18f),
                  border = BorderStroke(1.dp, Color.White.copy(alpha = 0.32f)),
                  modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onOpenQrScanner(null, state.todayEpochDay) }
                    .testTag("hero_scan_qr_button"),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.QrCodeScanner,
                      contentDescription = stringResource(R.string.qr_scanner_open),
                      tint = Color.White,
                      modifier = Modifier.size(18.dp),
                    )
                    Text(
                      text = "Scan QR",
                      style = MaterialTheme.typography.labelLarge,
                      color = Color.White,
                      maxLines = 1,
                    )
                  }
                }
              }
            }

            AttendanceDonutChart(
              breakdown = state.todayTotalBreakdown,
              size = 104.dp,
              strokeWidth = 10.dp,
              centerTextColor = Color.White,
              centerSubColor = Color.White.copy(alpha = 0.82f),
              trackColor = Color.White.copy(alpha = 0.22f),
            )
          }
        }
      }
    }

    // 3 Compact KPI Metric Cards
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        DashboardKpiTile(
          label = stringResource(R.string.today_classes_done),
          value = "${state.todaySessionsCompleted}/${state.classes.size}",
          accent = MaterialTheme.colorScheme.primary,
          modifier = Modifier.weight(1f),
        )
        DashboardKpiTile(
          label = stringResource(R.string.today_students_marked),
          value = "${state.todayTotalBreakdown.total}/${state.totalStudentsCount}",
          accent = StatusPresent,
          modifier = Modifier.weight(1f),
        )
        DashboardKpiTile(
          label = stringResource(R.string.today_at_risk),
          value = "${state.globalWatchlist.size}",
          accent = if (state.globalWatchlist.isNotEmpty()) StatusAbsent else StatusPresent,
          modifier = Modifier.weight(1f),
        )
      }
    }

    // Smart Watchlist Strip (Students < 80%)
    if (state.globalWatchlist.isNotEmpty()) {
      item {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.WarningAmber,
              contentDescription = null,
              tint = StatusLate,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = stringResource(R.string.reports_watchlist_title),
              style = MaterialTheme.typography.titleMedium,
            )
          }

          LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(state.globalWatchlist, key = { it.student.id }) { stats ->
              Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, StatusAbsent.copy(alpha = 0.28f)),
                modifier = Modifier
                  .width(204.dp)
                  .clickable { onInspectStudent(stats) }
                  .testTag("watchlist_student_card_${stats.student.id}"),
              ) {
                Row(
                  modifier = Modifier.padding(12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  InitialsAvatar(
                    name = stats.student.fullName,
                    tintColor = StatusAbsent,
                    size = 38.dp,
                  )
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = stats.student.fullName,
                      style = MaterialTheme.typography.titleSmall,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = "${stats.className} · ${stats.breakdown.attendancePercent}% rate",
                      style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                      color = StatusAbsent,
                      maxLines = 1,
                    )
                  }
                }
              }
            }
          }
        }
      }
    }

    // Today's Classes Section Header
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = stringResource(R.string.today_section_classes),
          style = MaterialTheme.typography.headlineSmall,
        )
        Text(
          text = "${state.classes.size} total",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    // Empty state or Class Cards
    if (state.classes.isEmpty()) {
      item {
        EmptyClassesCard(onAddClassClick = onAddClassClick)
      }
    } else {
      items(state.classSummaries, key = { it.schoolClass.id }) { summary ->
        TodayClassCard(
          summary = summary,
          onClick = { onOpenRollCall(summary.schoolClass.id, state.todayEpochDay) },
        )
      }
    }
  }
}

@Composable
private fun DashboardKpiTile(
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
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = value,
        style = MaterialTheme.typography.headlineSmall.copy(
          fontFamily = MonoFontFamily,
          fontWeight = FontWeight.Bold,
        ),
        color = accent,
        maxLines = 1,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun TodayClassCard(
  summary: ClassSummary,
  onClick: () -> Unit,
) {
  val accent = classAccentColor(summary.schoolClass.colorIndex)
  val progress = if (summary.studentCount > 0) {
    (summary.todayBreakdown.total.toFloat() / summary.studentCount.toFloat()).coerceIn(0f, 1f)
  } else {
    0f
  }

  Surface(
    shape = RoundedCornerShape(22.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLowest,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    tonalElevation = 1.dp,
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onClick)
      .testTag("today_class_card_${summary.schoolClass.id}"),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier = Modifier
            .width(5.dp)
            .height(42.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(accent),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = summary.schoolClass.name,
            style = MaterialTheme.typography.titleLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = listOf(summary.schoolClass.subject, summary.schoolClass.roomOrPeriod)
              .filter { it.isNotBlank() }
              .joinToString(" · "),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Column(horizontalAlignment = Alignment.End) {
          if (summary.isTodayComplete) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(StatusPresent.copy(alpha = 0.14f))
                .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = StatusPresent,
                modifier = Modifier.size(14.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = "Done",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = StatusPresent,
              )
            }
          } else {
            MiniSparkline(
              rates = summary.recentRates,
              lineColor = accent,
              modifier = Modifier
                .width(56.dp)
                .height(22.dp),
            )
          }
        }
      }

      // Progress Bar
      Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = "${summary.todayBreakdown.total} of ${summary.studentCount} marked today",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = if (summary.overallBreakdown.total > 0) {
              "${summary.overallBreakdown.attendancePercent}% avg"
            } else {
              "No history"
            },
            style = MaterialTheme.typography.labelSmall.copy(
              fontFamily = MonoFontFamily,
              fontWeight = FontWeight.Bold,
            ),
            color = accent,
          )
        }
        LinearProgressIndicator(
          progress = { progress },
          color = if (summary.isTodayComplete) StatusPresent else accent,
          trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
          strokeCap = StrokeCap.Round,
          modifier = Modifier
            .fillMaxWidth()
            .height(7.dp)
            .clip(RoundedCornerShape(50)),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        if (summary.todayBreakdown.total > 0) {
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            StatusLegendPill("P", summary.todayBreakdown.present, StatusPresent)
            if (summary.todayBreakdown.late > 0) {
              StatusLegendPill("L", summary.todayBreakdown.late, StatusLate)
            }
            if (summary.todayBreakdown.absent > 0) {
              StatusLegendPill("A", summary.todayBreakdown.absent, StatusAbsent)
            }
          }
        } else {
          Text(
            text = "Tap to begin roll call",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = stringResource(
              if (summary.isTodayComplete) R.string.today_review_roll_call else R.string.today_resume_roll_call
            ),
            style = MaterialTheme.typography.labelLarge,
            color = accent,
          )
          Spacer(modifier = Modifier.width(4.dp))
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }
  }
}

@Composable
fun EmptyClassesCard(
  onAddClassClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(24.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLowest,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Image(
        painter = painterResource(id = R.drawable.img_empty_classes),
        contentDescription = stringResource(R.string.cd_empty_classes),
        contentScale = ContentScale.Fit,
        modifier = Modifier
          .height(140.dp)
          .clip(RoundedCornerShape(16.dp)),
      )
      Text(
        text = stringResource(R.string.today_no_classes_title),
        style = MaterialTheme.typography.headlineSmall,
      )
      Text(
        text = stringResource(R.string.today_no_classes_body),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
      )
      Spacer(modifier = Modifier.height(4.dp))
      Button(
        onClick = onAddClassClick,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.testTag("empty_add_class_button"),
      ) {
        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(stringResource(R.string.today_add_first_class))
      }
    }
  }
}
