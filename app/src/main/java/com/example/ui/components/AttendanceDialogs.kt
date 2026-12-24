package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AttendanceRecordEntity
import com.example.data.DateUtils
import com.example.data.SchoolClassEntity
import com.example.data.StudentEntity
import com.example.ui.StudentStats
import com.example.ui.theme.ClassAccents
import com.example.ui.theme.MonoFontFamily

@Composable
fun ClassEditorDialog(
  initialClass: SchoolClassEntity? = null,
  onDismiss: () -> Unit,
  onSave: (name: String, subject: String, roomOrPeriod: String, colorIndex: Int) -> Unit,
) {
  var name by remember(initialClass) { mutableStateOf(initialClass?.name.orEmpty()) }
  var subject by remember(initialClass) { mutableStateOf(initialClass?.subject.orEmpty()) }
  var room by remember(initialClass) { mutableStateOf(initialClass?.roomOrPeriod.orEmpty()) }
  var colorIndex by remember(initialClass) { mutableIntStateOf(initialClass?.colorIndex ?: 0) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        text = stringResource(
          if (initialClass == null) R.string.classes_add_class else R.string.classes_edit_class
        ),
        style = MaterialTheme.typography.headlineSmall,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text(stringResource(R.string.class_name_label)) },
          placeholder = { Text("e.g. Grade 9C") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("class_name_input"),
        )
        OutlinedTextField(
          value = subject,
          onValueChange = { subject = it },
          label = { Text(stringResource(R.string.class_subject_label)) },
          placeholder = { Text("e.g. Biology") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("class_subject_input"),
        )
        OutlinedTextField(
          value = room,
          onValueChange = { room = it },
          label = { Text(stringResource(R.string.class_room_label)) },
          placeholder = { Text("e.g. Period 2 · Room 105") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("class_room_input"),
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = stringResource(R.string.class_color_label),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            ClassAccents.forEachIndexed { idx, color ->
              val selected = idx == colorIndex
              Box(
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .size(48.dp)
                  .clip(CircleShape)
                  .clickable { colorIndex = idx },
                contentAlignment = Alignment.Center,
              ) {
                Box(
                  modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(color)
                    .then(
                      if (selected) {
                        Modifier.border(
                          width = 3.dp,
                          color = MaterialTheme.colorScheme.onSurface,
                          shape = CircleShape,
                        )
                      } else {
                        Modifier
                      }
                    ),
                  contentAlignment = Alignment.Center,
                ) {
                  if (selected) {
                    Icon(
                      imageVector = Icons.Rounded.Check,
                      contentDescription = null,
                      tint = Color.White,
                      modifier = Modifier.size(18.dp),
                    )
                  }
                }
              }
            }
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onSave(name, subject, room, colorIndex) },
        enabled = name.isNotBlank(),
        modifier = Modifier.testTag("save_class_button"),
      ) {
        Text(stringResource(R.string.action_save))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(stringResource(R.string.action_cancel))
      }
    },
  )
}

@Composable
fun StudentEditorDialog(
  initialStudent: StudentEntity? = null,
  suggestedRoll: String = "",
  onDismiss: () -> Unit,
  onSave: (fullName: String, rollNumber: String, guardianContact: String) -> Unit,
) {
  var fullName by remember(initialStudent) { mutableStateOf(initialStudent?.fullName.orEmpty()) }
  var rollNumber by remember(initialStudent) {
    mutableStateOf(initialStudent?.rollNumber ?: suggestedRoll)
  }
  var guardian by remember(initialStudent) {
    mutableStateOf(initialStudent?.guardianContact.orEmpty())
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        text = stringResource(
          if (initialStudent == null) R.string.students_add else R.string.students_edit
        ),
        style = MaterialTheme.typography.headlineSmall,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
          value = fullName,
          onValueChange = { fullName = it },
          label = { Text(stringResource(R.string.student_name_label)) },
          placeholder = { Text("e.g. Jordan Lee") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("student_name_input"),
        )
        OutlinedTextField(
          value = rollNumber,
          onValueChange = { rollNumber = it },
          label = { Text(stringResource(R.string.student_roll_label)) },
          placeholder = { Text("e.g. 10A-11") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("student_roll_input"),
        )
        OutlinedTextField(
          value = guardian,
          onValueChange = { guardian = it },
          label = { Text(stringResource(R.string.student_guardian_label)) },
          placeholder = { Text("e.g. +1 555 0148") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("student_guardian_input"),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onSave(fullName, rollNumber, guardian) },
        enabled = fullName.isNotBlank(),
        modifier = Modifier.testTag("save_student_button"),
      ) {
        Text(stringResource(R.string.action_save))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(stringResource(R.string.action_cancel))
      }
    },
  )
}

@Composable
fun BulkImportDialog(
  className: String,
  onDismiss: () -> Unit,
  onImport: (rawText: String) -> Unit,
) {
  var rawText by remember { mutableStateOf("") }
  val parsedCount = remember(rawText) {
    rawText.lines().flatMap { it.split(",") }.count { it.isNotBlank() }
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    icon = {
      Icon(
        imageVector = Icons.Rounded.GroupAdd,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
      )
    },
    title = {
      Text(
        text = stringResource(R.string.students_bulk_import),
        style = MaterialTheme.typography.headlineSmall,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = "Paste names for $className separated by new lines or commas. Roll numbers are assigned automatically.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
          value = rawText,
          onValueChange = { rawText = it },
          placeholder = { Text("Maya Patel\nNoah Kim\nSofia Alvarez") },
          minLines = 5,
          maxLines = 8,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("bulk_import_input"),
        )
        Text(
          text = "$parsedCount student${if (parsedCount == 1) "" else "s"} ready to add",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.primary,
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onImport(rawText) },
        enabled = parsedCount > 0,
        modifier = Modifier.testTag("confirm_bulk_import_button"),
      ) {
        Text(stringResource(R.string.action_import))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(stringResource(R.string.action_cancel))
      }
    },
  )
}

@Composable
fun AttendanceNoteDialog(
  studentName: String,
  initialNote: String,
  onDismiss: () -> Unit,
  onSave: (String) -> Unit,
) {
  var note by remember(initialNote) { mutableStateOf(initialNote) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        text = stringResource(R.string.roll_call_note_title),
        style = MaterialTheme.typography.headlineSmall,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = studentName,
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.primary,
        )
        OutlinedTextField(
          value = note,
          onValueChange = { note = it },
          placeholder = { Text(stringResource(R.string.roll_call_note_hint)) },
          minLines = 2,
          maxLines = 4,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("attendance_note_input"),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onSave(note) },
        modifier = Modifier.testTag("save_note_button"),
      ) {
        Text(stringResource(R.string.action_save))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(stringResource(R.string.action_cancel))
      }
    },
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentProfileSheet(
  stats: StudentStats,
  records: List<AttendanceRecordEntity>,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val studentRecords = remember(records, stats.student.id) {
    records
      .filter { it.studentId == stats.student.id }
      .sortedByDescending { it.dateEpochDay }
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp)
        .padding(bottom = 28.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        InitialsAvatar(
          name = stats.student.fullName,
          tintColor = if (stats.isAtRisk) {
            MaterialTheme.colorScheme.error
          } else {
            MaterialTheme.colorScheme.primary
          },
          size = 52.dp,
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = stats.student.fullName,
            style = MaterialTheme.typography.headlineSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "${stats.className} · ${stats.student.rollNumber}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          if (stats.student.guardianContact.isNotBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Rounded.Phone,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
                tint = MaterialTheme.colorScheme.primary,
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = stats.student.guardianContact,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
              )
            }
          }
        }
        IconButton(onClick = onDismiss) {
          Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = stringResource(R.string.action_close),
          )
        }
      }

      Spacer(modifier = Modifier.height(18.dp))

      Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(18.dp),
        ) {
          AttendanceDonutChart(
            breakdown = stats.breakdown,
            size = 96.dp,
            strokeWidth = 10.dp,
          )
          Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = if (stats.isAtRisk) "Needs follow-up (< 80%)" else "Attendance standing",
              style = MaterialTheme.typography.titleSmall,
              color = if (stats.isAtRisk) {
                MaterialTheme.colorScheme.error
              } else {
                MaterialTheme.colorScheme.onSurface
              },
            )
            RecentDotsRow(dots = stats.recentDots)
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = "P: ${stats.breakdown.present}  ·  L: ${stats.breakdown.late}  ·  A: ${stats.breakdown.absent}  ·  E: ${stats.breakdown.excused}",
              style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(16.dp))

      StudentQrBadgeCard(
        studentName = stats.student.fullName,
        className = stats.className,
        rollNumber = stats.student.rollNumber,
      )

      Spacer(modifier = Modifier.height(16.dp))
      Text(
        text = "Recent Attendance Log",
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Spacer(modifier = Modifier.height(8.dp))

      if (studentRecords.isEmpty()) {
        Text(
          text = "No attendance records logged yet.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(vertical = 12.dp),
        )
      } else {
        Column(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          studentRecords.take(10).forEach { rec ->
            val st = rec.statusEnum
            val color = statusColor(st)
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = MaterialTheme.colorScheme.surfaceContainerLowest,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = DateUtils.formatFullDate(rec.dateEpochDay),
                    style = MaterialTheme.typography.titleSmall,
                  )
                  if (rec.note.isNotBlank()) {
                    Text(
                      text = rec.note,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(color.copy(alpha = 0.14f))
                    .padding(horizontal = 12.dp, vertical = 5.dp),
                ) {
                  Text(
                    text = st.label,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = color,
                  )
                }
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(12.dp))
      OutlinedButton(
        onClick = onDismiss,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(stringResource(R.string.action_close))
      }
    }
  }
}

@Composable
fun ConfirmActionDialog(
  title: String,
  body: String,
  confirmLabel: String,
  isDestructive: Boolean = true,
  onDismiss: () -> Unit,
  onConfirm: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(title, style = MaterialTheme.typography.headlineSmall) },
    text = { Text(body, style = MaterialTheme.typography.bodyMedium) },
    confirmButton = {
      Button(
        onClick = onConfirm,
        colors = if (isDestructive) {
          androidx.compose.material3.ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.error,
            contentColor = MaterialTheme.colorScheme.onError,
          )
        } else {
          androidx.compose.material3.ButtonDefaults.buttonColors()
        },
        modifier = Modifier.testTag("confirm_action_button"),
      ) {
        Text(confirmLabel)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(stringResource(R.string.action_cancel))
      }
    },
  )
}
