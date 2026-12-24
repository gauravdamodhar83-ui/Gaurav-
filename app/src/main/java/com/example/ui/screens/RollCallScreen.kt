package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AttendanceRecordEntity
import com.example.data.AttendanceStatus
import com.example.data.DateUtils
import com.example.data.StudentEntity
import com.example.ui.AttendanceUiState
import com.example.ui.StatusBreakdown
import com.example.ui.StudentStats
import com.example.ui.components.AttendanceDonutChart
import com.example.ui.components.AttendanceNoteDialog
import com.example.ui.components.InitialsAvatar
import com.example.ui.components.RecentDotsRow
import com.example.ui.components.StatusLegendPill
import com.example.ui.components.classAccentColor
import com.example.ui.components.statusColor
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.StatusAbsent
import com.example.ui.theme.StatusExcused
import com.example.ui.theme.StatusLate
import com.example.ui.theme.StatusPresent

private enum class RosterFilter(val label: String) {
  ALL("All"),
  UNMARKED("Unmarked"),
  PRESENT("Present"),
  ABSENT("Absent"),
  LATE("Late"),
  EXCUSED("Excused"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RollCallScreen(
  classId: Long,
  initialDateEpochDay: Long,
  state: AttendanceUiState,
  onBack: () -> Unit,
  onMarkStatus: (studentId: Long, dateEpochDay: Long, status: AttendanceStatus) -> Unit,
  onSaveNote: (studentId: Long, dateEpochDay: Long, note: String) -> Unit,
  onMarkAllPresent: (dateEpochDay: Long) -> Unit,
  onOpenQrScanner: (dateEpochDay: Long) -> Unit,
  onOpenClassRoster: (classId: Long) -> Unit,
  onInspectStudent: (StudentStats) -> Unit,
  onFinishSession: (message: String) -> Unit,
) {
  BackHandler(onBack = onBack)

  val haptics = LocalHapticFeedback.current
  val schoolClass = state.classes.firstOrNull { it.id == classId }
  val students = remember(state.students, classId) {
    state.students.filter { it.classId == classId }
  }

  var activeDate by remember(classId, initialDateEpochDay) {
    mutableLongStateOf(initialDateEpochDay)
  }
  var focusMode by remember { mutableStateOf(false) }
  var focusIndex by remember(classId, activeDate) { mutableIntStateOf(0) }
  var searchQuery by remember { mutableStateOf("") }
  var activeFilter by remember { mutableStateOf(RosterFilter.ALL) }
  var showDatePicker by remember { mutableStateOf(false) }
  var noteTarget by remember { mutableStateOf<Pair<StudentEntity, String>?>(null) }

  val dayRecordsMap = remember(state.records, classId, activeDate) {
    state.records
      .filter { it.classId == classId && it.dateEpochDay == activeDate }
      .associateBy { it.studentId }
  }

  val dayBreakdown = remember(dayRecordsMap) {
    var p = 0; var a = 0; var l = 0; var e = 0
    dayRecordsMap.values.forEach { rec ->
      when (rec.statusEnum) {
        AttendanceStatus.PRESENT -> p++
        AttendanceStatus.ABSENT -> a++
        AttendanceStatus.LATE -> l++
        AttendanceStatus.EXCUSED -> e++
      }
    }
    StatusBreakdown(p, a, l, e)
  }

  val filteredStudents = remember(students, dayRecordsMap, searchQuery, activeFilter) {
    students.filter { student ->
      val queryMatch = searchQuery.isBlank() ||
        student.fullName.contains(searchQuery, ignoreCase = true) ||
        student.rollNumber.contains(searchQuery, ignoreCase = true)
      val status = dayRecordsMap[student.id]?.statusEnum
      val filterMatch = when (activeFilter) {
        RosterFilter.ALL -> true
        RosterFilter.UNMARKED -> status == null
        RosterFilter.PRESENT -> status == AttendanceStatus.PRESENT
        RosterFilter.ABSENT -> status == AttendanceStatus.ABSENT
        RosterFilter.LATE -> status == AttendanceStatus.LATE
        RosterFilter.EXCUSED -> status == AttendanceStatus.EXCUSED
      }
      queryMatch && filterMatch
    }
  }

  val accent = classAccentColor(schoolClass?.colorIndex ?: 0)
  val progress = if (students.isNotEmpty()) {
    (dayBreakdown.total.toFloat() / students.size.toFloat()).coerceIn(0f, 1f)
  } else {
    0f
  }

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    topBar = {
      TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.background,
        ),
        navigationIcon = {
          IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("roll_call_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
              contentDescription = stringResource(R.string.action_back),
            )
          }
        },
        title = {
          Column {
            Text(
              text = schoolClass?.name ?: "Roll Call",
              style = MaterialTheme.typography.titleLarge,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            if (schoolClass != null) {
              Text(
                text = listOf(schoolClass.subject, schoolClass.roomOrPeriod)
                  .filter { it.isNotBlank() }
                  .joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        },
        actions = {
          IconButton(
            onClick = { onOpenQrScanner(activeDate) },
            modifier = Modifier.testTag("roll_call_scan_qr_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.QrCodeScanner,
              contentDescription = stringResource(R.string.qr_scanner_open),
              tint = accent,
            )
          }
          IconButton(
            onClick = { focusMode = !focusMode },
            modifier = Modifier.testTag("toggle_focus_mode_button"),
          ) {
            Icon(
              imageVector = if (focusMode) Icons.Rounded.FormatListBulleted else Icons.Rounded.ViewCarousel,
              contentDescription = if (focusMode) {
                stringResource(R.string.roll_call_mode_list)
              } else {
                stringResource(R.string.roll_call_mode_focus)
              },
              tint = accent,
            )
          }
        },
      )
    },
    bottomBar = {
      if (students.isNotEmpty()) {
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainerLowest,
          shadowElevation = 6.dp,
          tonalElevation = 2.dp,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .navigationBarsPadding()
              .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                StatusLegendPill("P", dayBreakdown.present, StatusPresent)
                StatusLegendPill("A", dayBreakdown.absent, StatusAbsent)
                StatusLegendPill("L", dayBreakdown.late, StatusLate)
                StatusLegendPill("E", dayBreakdown.excused, StatusExcused)
              }
              Text(
                text = "${dayBreakdown.total}/${students.size}",
                style = MaterialTheme.typography.labelSmall.copy(
                  fontFamily = MonoFontFamily,
                  fontWeight = FontWeight.Bold,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Button(
              onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                val name = schoolClass?.name ?: "class"
                onFinishSession("Saved attendance for $name (${DateUtils.formatShortDate(activeDate)})")
              },
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("save_finish_roll_call_button"),
            ) {
              Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Text(stringResource(R.string.roll_call_save_complete))
            }
          }
        }
      }
    },
  ) { innerPadding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
    ) {
      // Date Switcher Bar
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          IconButton(
            onClick = { activeDate -= 1 },
            modifier = Modifier.testTag("previous_day_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
              contentDescription = stringResource(R.string.roll_call_previous_day),
            )
          }
          Row(
            modifier = Modifier
              .clip(RoundedCornerShape(12.dp))
              .clickable { showDatePicker = true }
              .padding(horizontal = 12.dp, vertical = 10.dp)
              .testTag("pick_date_button"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.CalendarMonth,
              contentDescription = stringResource(R.string.roll_call_pick_date),
              tint = accent,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = DateUtils.formatFullDate(activeDate),
              style = MaterialTheme.typography.titleSmall,
            )
          }
          IconButton(
            onClick = { activeDate += 1 },
            modifier = Modifier.testTag("next_day_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
              contentDescription = stringResource(R.string.roll_call_next_day),
            )
          }
        }
      }

      LinearProgressIndicator(
        progress = { progress },
        color = if (progress >= 1f) StatusPresent else accent,
        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        strokeCap = StrokeCap.Round,
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 18.dp, vertical = 10.dp)
          .height(6.dp)
          .clip(RoundedCornerShape(50)),
      )

      if (students.isEmpty()) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
          contentAlignment = Alignment.Center,
        ) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Text(
              text = stringResource(R.string.roll_call_no_students),
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
              onClick = { onOpenClassRoster(classId) },
              modifier = Modifier.testTag("roll_call_add_students_button"),
            ) {
              Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(stringResource(R.string.roll_call_add_students_cta))
            }
          }
        }
      } else {
        AnimatedContent(targetState = focusMode, label = "roll_call_mode") { isFocus ->
          if (isFocus) {
            FocusCardRollCall(
              students = students,
              currentIndex = focusIndex.coerceIn(0, students.lastIndex),
              onIndexChange = { focusIndex = it.coerceIn(0, students.lastIndex) },
              dayRecordsMap = dayRecordsMap,
              studentStatsMap = state.studentStatsMap,
              onMark = { studentId, status ->
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onMarkStatus(studentId, activeDate, status)
                if (focusIndex < students.lastIndex) {
                  focusIndex += 1
                }
              },
              onEditNote = { student, existingNote ->
                noteTarget = student to existingNote
              },
              onMarkAllPresent = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onMarkAllPresent(activeDate)
              },
            )
          } else {
            Column(modifier = Modifier.fillMaxSize()) {
              // Quick action row: Search + All Present
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                OutlinedTextField(
                  value = searchQuery,
                  onValueChange = { searchQuery = it },
                  placeholder = {
                    Text(
                      stringResource(R.string.roll_call_search_hint),
                      style = MaterialTheme.typography.bodySmall,
                    )
                  },
                  leadingIcon = {
                    Icon(
                      Icons.Rounded.Search,
                      contentDescription = null,
                      modifier = Modifier.size(18.dp),
                    )
                  },
                  trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                      IconButton(onClick = { searchQuery = "" }) {
                        Icon(
                          Icons.Rounded.Close,
                          contentDescription = stringResource(R.string.action_clear),
                          modifier = Modifier.size(18.dp),
                        )
                      }
                    }
                  },
                  singleLine = true,
                  shape = RoundedCornerShape(14.dp),
                  modifier = Modifier
                    .weight(1f)
                    .testTag("roll_call_search_input"),
                )
                OutlinedButton(
                  onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onMarkAllPresent(activeDate)
                  },
                  shape = RoundedCornerShape(14.dp),
                  contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                  modifier = Modifier.testTag("mark_all_present_button"),
                ) {
                  Icon(Icons.Rounded.DoneAll, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(
                    text = "All P",
                    style = MaterialTheme.typography.labelLarge,
                  )
                }
              }

              // Filter Chips
              LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                items(RosterFilter.entries) { filter ->
                  val selected = filter == activeFilter
                  FilterChip(
                    selected = selected,
                    onClick = { activeFilter = filter },
                    label = { Text(filter.label, style = MaterialTheme.typography.labelMedium) },
                  )
                }
              }

              LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                items(filteredStudents, key = { it.id }) { student ->
                  val record = dayRecordsMap[student.id]
                  val stats = state.studentStatsMap[student.id]
                  StudentRollCallRow(
                    student = student,
                    record = record,
                    stats = stats,
                    accentColor = accent,
                    onSelectStatus = { status ->
                      haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                      onMarkStatus(student.id, activeDate, status)
                    },
                    onEditNote = {
                      noteTarget = student to record?.note.orEmpty()
                    },
                    onInspect = {
                      stats?.let(onInspectStudent)
                    },
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  if (showDatePicker) {
    val pickerState = rememberDatePickerState(
      initialSelectedDateMillis = DateUtils.epochDayToUtcMillis(activeDate)
    )
    DatePickerDialog(
      onDismissRequest = { showDatePicker = false },
      confirmButton = {
        TextButton(
          onClick = {
            pickerState.selectedDateMillis?.let { millis ->
              activeDate = DateUtils.epochMillisUtcToEpochDay(millis)
            }
            showDatePicker = false
          },
        ) {
          Text(stringResource(R.string.action_save))
        }
      },
      dismissButton = {
        TextButton(onClick = { showDatePicker = false }) {
          Text(stringResource(R.string.action_cancel))
        }
      },
    ) {
      DatePicker(state = pickerState)
    }
  }

  noteTarget?.let { (student, existingNote) ->
    AttendanceNoteDialog(
      studentName = student.fullName,
      initialNote = existingNote,
      onDismiss = { noteTarget = null },
      onSave = { updated ->
        onSaveNote(student.id, activeDate, updated)
        noteTarget = null
      },
    )
  }
}

@Composable
private fun StudentRollCallRow(
  student: StudentEntity,
  record: AttendanceRecordEntity?,
  stats: StudentStats?,
  accentColor: Color,
  onSelectStatus: (AttendanceStatus) -> Unit,
  onEditNote: () -> Unit,
  onInspect: () -> Unit,
) {
  val activeStatus = record?.statusEnum
  val hasNote = !record?.note.isNullOrBlank()

  Surface(
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLowest,
    border = BorderStroke(
      width = 1.dp,
      color = activeStatus?.let { statusColor(it).copy(alpha = 0.35f) }
        ?: MaterialTheme.colorScheme.outlineVariant,
    ),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onInspect)
            .padding(end = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          InitialsAvatar(
            name = student.fullName,
            tintColor = activeStatus?.let { statusColor(it) } ?: accentColor,
            size = 40.dp,
          )
          Spacer(modifier = Modifier.width(10.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = student.fullName,
              style = MaterialTheme.typography.titleMedium,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = student.rollNumber,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              if (stats != null && stats.breakdown.total > 0) {
                Text(
                  text = "${stats.breakdown.attendancePercent}%",
                  style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                  ),
                  color = if (stats.isAtRisk) StatusAbsent else StatusPresent,
                )
              }
            }
          }
        }

        IconButton(
          onClick = onEditNote,
          modifier = Modifier.testTag("note_button_${student.id}"),
        ) {
          Icon(
            imageVector = Icons.Rounded.EditNote,
            contentDescription = stringResource(R.string.action_add_note),
            tint = if (hasNote) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      if (hasNote) {
        Text(
          text = "Note: ${record?.note}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.primary,
          modifier = Modifier.padding(horizontal = 4.dp),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      // 4 accessible 48.dp segmented status pill buttons
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(end = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        AttendanceStatus.entries.forEach { st ->
          val selected = activeStatus == st
          val color = statusColor(st)
          val scale by animateFloatAsState(
            targetValue = if (selected) 1.02f else 1f,
            animationSpec = spring(stiffness = Spring.StiffnessMedium),
            label = "pill_scale",
          )

          Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (selected) color else color.copy(alpha = 0.08f),
            border = if (selected) null else BorderStroke(1.dp, color.copy(alpha = 0.22f)),
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .scale(scale)
              .clip(RoundedCornerShape(12.dp))
              .clickable { onSelectStatus(st) }
              .testTag("status_${student.id}_${st.shortCode}"),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center,
              modifier = Modifier.fillMaxSize(),
            ) {
              if (selected) {
                Icon(
                  imageVector = Icons.Rounded.Check,
                  contentDescription = null,
                  tint = Color.White,
                  modifier = Modifier.size(14.dp),
                )
                Spacer(modifier = Modifier.width(3.dp))
              }
              Text(
                text = st.shortCode,
                style = MaterialTheme.typography.labelLarge.copy(
                  fontFamily = MonoFontFamily,
                  fontWeight = FontWeight.Bold,
                ),
                color = if (selected) Color.White else color,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun FocusCardRollCall(
  students: List<StudentEntity>,
  currentIndex: Int,
  onIndexChange: (Int) -> Unit,
  dayRecordsMap: Map<Long, AttendanceRecordEntity>,
  studentStatsMap: Map<Long, StudentStats>,
  onMark: (studentId: Long, status: AttendanceStatus) -> Unit,
  onEditNote: (StudentEntity, String) -> Unit,
  onMarkAllPresent: () -> Unit,
) {
  val student = students[currentIndex]
  val record = dayRecordsMap[student.id]
  val stats = studentStatsMap[student.id]
  val activeStatus = record?.statusEnum

  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = 18.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = "Student ${currentIndex + 1} of ${students.size}",
        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      TextButton(onClick = onMarkAllPresent) {
        Icon(Icons.Rounded.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(stringResource(R.string.roll_call_mark_all_present))
      }
    }

    Surface(
      shape = RoundedCornerShape(28.dp),
      color = MaterialTheme.colorScheme.surfaceContainerLowest,
      border = BorderStroke(
        1.5.dp,
        activeStatus?.let { statusColor(it).copy(alpha = 0.5f) }
          ?: MaterialTheme.colorScheme.outlineVariant,
      ),
      tonalElevation = 2.dp,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        InitialsAvatar(
          name = student.fullName,
          tintColor = activeStatus?.let { statusColor(it) } ?: MaterialTheme.colorScheme.primary,
          size = 76.dp,
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(
            text = student.rollNumber,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = student.fullName,
            style = MaterialTheme.typography.headlineMedium.copy(fontFamily = DisplayFontFamily),
            maxLines = 2,
          )
        }
        if (stats != null) {
          AttendanceDonutChart(
            breakdown = stats.breakdown,
            size = 92.dp,
            strokeWidth = 9.dp,
          )
          RecentDotsRow(dots = stats.recentDots)
        }
        OutlinedButton(
          onClick = { onEditNote(student, record?.note.orEmpty()) },
          shape = RoundedCornerShape(12.dp),
        ) {
          Icon(Icons.Rounded.EditNote, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(if (record?.note.isNullOrBlank()) "Add note" else record?.note.orEmpty(), maxLines = 1)
        }
      }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        FocusActionButton(
          status = AttendanceStatus.PRESENT,
          selected = activeStatus == AttendanceStatus.PRESENT,
          onClick = { onMark(student.id, AttendanceStatus.PRESENT) },
          modifier = Modifier.weight(1f),
        )
        FocusActionButton(
          status = AttendanceStatus.ABSENT,
          selected = activeStatus == AttendanceStatus.ABSENT,
          onClick = { onMark(student.id, AttendanceStatus.ABSENT) },
          modifier = Modifier.weight(1f),
        )
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        FocusActionButton(
          status = AttendanceStatus.LATE,
          selected = activeStatus == AttendanceStatus.LATE,
          onClick = { onMark(student.id, AttendanceStatus.LATE) },
          modifier = Modifier.weight(1f),
        )
        FocusActionButton(
          status = AttendanceStatus.EXCUSED,
          selected = activeStatus == AttendanceStatus.EXCUSED,
          onClick = { onMark(student.id, AttendanceStatus.EXCUSED) },
          modifier = Modifier.weight(1f),
        )
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        TextButton(
          onClick = { onIndexChange(currentIndex - 1) },
          enabled = currentIndex > 0,
        ) {
          Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = null)
          Text("Previous")
        }
        TextButton(
          onClick = { onIndexChange(currentIndex + 1) },
          enabled = currentIndex < students.lastIndex,
        ) {
          Text("Next")
          Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
        }
      }
    }
  }
}

@Composable
private fun FocusActionButton(
  status: AttendanceStatus,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val color = statusColor(status)
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = if (selected) color else color.copy(alpha = 0.12f),
    border = if (selected) null else BorderStroke(1.dp, color.copy(alpha = 0.35f)),
    modifier = modifier
      .height(56.dp)
      .clip(RoundedCornerShape(16.dp))
      .clickable(onClick = onClick),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
      modifier = Modifier.fillMaxSize(),
    ) {
      Text(
        text = status.label,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        color = if (selected) Color.White else color,
      )
    }
  }
}
