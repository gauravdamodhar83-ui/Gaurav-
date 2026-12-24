package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.HowToReg
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.SchoolClassEntity
import com.example.data.StudentEntity
import com.example.ui.AttendanceUiState
import com.example.ui.ClassSummary
import com.example.ui.StudentStats
import com.example.ui.components.BulkImportDialog
import com.example.ui.components.ClassEditorDialog
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.InitialsAvatar
import com.example.ui.components.MiniSparkline
import com.example.ui.components.PostNoticeDialog
import com.example.ui.components.RecentDotsRow
import com.example.ui.components.StudentEditorDialog
import com.example.ui.components.classAccentColor
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.StatusAbsent
import com.example.ui.theme.StatusPresent

@Composable
fun ClassesScreen(
  state: AttendanceUiState,
  onOpenClassDetail: (classId: Long) -> Unit,
  onOpenRollCall: (classId: Long) -> Unit,
  onAddClass: (name: String, subject: String, room: String, colorIndex: Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  var showAddDialog by remember { mutableStateOf(false) }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    floatingActionButton = {
      FloatingActionButton(
        onClick = { showAddDialog = true },
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        modifier = Modifier.testTag("add_class_fab"),
      ) {
        Icon(
          imageVector = Icons.Rounded.Add,
          contentDescription = stringResource(R.string.classes_add_class),
        )
      }
    },
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 92.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = stringResource(R.string.classes_title),
            style = MaterialTheme.typography.displaySmall,
          )
          Text(
            text = "${state.classes.size} classes · ${state.totalStudentsCount} students enrolled",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      if (state.classes.isEmpty()) {
        item {
          EmptyClassesCard(onAddClassClick = { showAddDialog = true })
        }
      } else {
        items(state.classSummaries, key = { it.schoolClass.id }) { summary ->
          ClassManageCard(
            summary = summary,
            onOpenDetail = { onOpenClassDetail(summary.schoolClass.id) },
            onTakeRollCall = { onOpenRollCall(summary.schoolClass.id) },
          )
        }
      }
    }
  }

  if (showAddDialog) {
    ClassEditorDialog(
      onDismiss = { showAddDialog = false },
      onSave = { name, subject, room, colorIdx ->
        onAddClass(name, subject, room, colorIdx)
        showAddDialog = false
      },
    )
  }
}

@Composable
private fun ClassManageCard(
  summary: ClassSummary,
  onOpenDetail: () -> Unit,
  onTakeRollCall: () -> Unit,
) {
  val accent = classAccentColor(summary.schoolClass.colorIndex)

  Surface(
    shape = RoundedCornerShape(22.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLowest,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onOpenDetail)
      .testTag("manage_class_card_${summary.schoolClass.id}"),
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
            .size(46.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(accent.copy(alpha = 0.14f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.Groups,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(24.dp),
          )
        }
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
          Text(
            text = if (summary.overallBreakdown.total > 0) {
              "${summary.overallBreakdown.attendancePercent}%"
            } else {
              "—"
            },
            style = MaterialTheme.typography.titleLarge.copy(
              fontFamily = MonoFontFamily,
              fontWeight = FontWeight.Bold,
            ),
            color = accent,
          )
          Text(
            text = "${summary.studentCount} students",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        MiniSparkline(
          rates = summary.recentRates,
          lineColor = accent,
          modifier = Modifier
            .width(84.dp)
            .height(24.dp),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedButton(
            onClick = onOpenDetail,
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
          ) {
            Text("Roster")
          }
          Button(
            onClick = onTakeRollCall,
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
          ) {
            Icon(Icons.Rounded.HowToReg, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Mark")
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClassDetailScreen(
  classId: Long,
  state: AttendanceUiState,
  onBack: () -> Unit,
  onTakeRollCall: (classId: Long) -> Unit,
  onUpdateClass: (SchoolClassEntity) -> Unit,
  onDeleteClass: (Long) -> Unit,
  onAddStudent: (fullName: String, rollNumber: String, guardianContact: String) -> Unit,
  onBulkImportStudents: (className: String, rawText: String) -> Unit,
  onUpdateStudent: (StudentEntity) -> Unit,
  onDeleteStudent: (Long) -> Unit,
  onInspectStudent: (StudentStats) -> Unit,
  onPostNotice: (classId: Long, title: String, body: String) -> Unit,
) {
  BackHandler(onBack = onBack)

  val schoolClass = state.classes.firstOrNull { it.id == classId }
  val students = remember(state.students, classId) {
    state.students.filter { it.classId == classId }
  }
  val accent = classAccentColor(schoolClass?.colorIndex ?: 0)

  var showEditClass by remember { mutableStateOf(false) }
  var showDeleteClassConfirm by remember { mutableStateOf(false) }
  var showAddStudent by remember { mutableStateOf(false) }
  var showBulkImport by remember { mutableStateOf(false) }
  var showPostNotice by remember { mutableStateOf(false) }
  var editingStudent by remember { mutableStateOf<StudentEntity?>(null) }
  var deletingStudent by remember { mutableStateOf<StudentEntity?>(null) }

  val suggestedRoll = remember(schoolClass, students.size) {
    val prefix = schoolClass?.name.orEmpty().filter { it.isLetterOrDigit() }.take(4).uppercase().ifEmpty { "ST" }
    "$prefix-${(students.size + 1).toString().padStart(2, '0')}"
  }

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    topBar = {
      TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.background,
        ),
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("class_detail_back_button")) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
              contentDescription = stringResource(R.string.action_back),
            )
          }
        },
        title = {
          Column {
            Text(
              text = schoolClass?.name ?: "Class",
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
              )
            }
          }
        },
        actions = {
          if (schoolClass != null) {
            IconButton(
              onClick = { showEditClass = true },
              modifier = Modifier.testTag("edit_class_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = stringResource(R.string.classes_edit_class),
              )
            }
            IconButton(
              onClick = { showDeleteClassConfirm = true },
              modifier = Modifier.testTag("delete_class_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = stringResource(R.string.classes_delete_class),
                tint = MaterialTheme.colorScheme.error,
              )
            }
          }
        },
      )
    },
    floatingActionButton = {
      FloatingActionButton(
        onClick = { showAddStudent = true },
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        modifier = Modifier.testTag("add_student_fab"),
      ) {
        Icon(
          imageVector = Icons.Rounded.PersonAdd,
          contentDescription = stringResource(R.string.students_add),
        )
      }
    },
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 92.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Button(
            onClick = { onTakeRollCall(classId) },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .weight(1f)
              .height(48.dp),
          ) {
            Icon(Icons.Rounded.HowToReg, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.today_resume_roll_call))
          }
          OutlinedButton(
            onClick = { showBulkImport = true },
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(horizontal = 12.dp),
            modifier = Modifier
              .height(48.dp)
              .testTag("bulk_import_button"),
          ) {
            Icon(Icons.Rounded.GroupAdd, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Paste")
          }
          OutlinedButton(
            onClick = { showPostNotice = true },
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(horizontal = 12.dp),
            modifier = Modifier
              .height(48.dp)
              .testTag("post_notice_button"),
          ) {
            Icon(Icons.Rounded.Campaign, contentDescription = null, modifier = Modifier.size(18.dp))
          }
        }
      }

      item {
        Text(
          text = "Student Roster (${students.size})",
          style = MaterialTheme.typography.titleMedium,
          modifier = Modifier.padding(top = 6.dp),
        )
      }

      if (students.isEmpty()) {
        item {
          Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(24.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = "No students enrolled yet",
                style = MaterialTheme.typography.titleMedium,
              )
              Text(
                text = "Tap + to add students one by one, or use Paste to import an entire roster at once.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      } else {
        items(students, key = { it.id }) { student ->
          val stats = state.studentStatsMap[student.id]
          Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
              .fillMaxWidth()
              .clickable { stats?.let(onInspectStudent) },
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              InitialsAvatar(
                name = student.fullName,
                tintColor = if (stats?.isAtRisk == true) StatusAbsent else accent,
                size = 42.dp,
              )
              Spacer(modifier = Modifier.width(12.dp))
              Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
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
                    RecentDotsRow(dots = stats.recentDots.takeLast(5))
                  }
                }
              }
              IconButton(onClick = { editingStudent = student }) {
                Icon(
                  imageVector = Icons.Rounded.Edit,
                  contentDescription = stringResource(R.string.action_edit),
                  modifier = Modifier.size(20.dp),
                )
              }
              IconButton(onClick = { deletingStudent = student }) {
                Icon(
                  imageVector = Icons.Rounded.DeleteOutline,
                  contentDescription = stringResource(R.string.action_delete),
                  tint = MaterialTheme.colorScheme.error,
                  modifier = Modifier.size(20.dp),
                )
              }
            }
          }
        }
      }
    }
  }

  if (showEditClass && schoolClass != null) {
    ClassEditorDialog(
      initialClass = schoolClass,
      onDismiss = { showEditClass = false },
      onSave = { name, subject, room, colorIdx ->
        onUpdateClass(
          schoolClass.copy(
            name = name,
            subject = subject,
            roomOrPeriod = room,
            colorIndex = colorIdx,
          )
        )
        showEditClass = false
      },
    )
  }

  if (showDeleteClassConfirm && schoolClass != null) {
    ConfirmActionDialog(
      title = stringResource(R.string.classes_delete_confirm_title),
      body = stringResource(R.string.classes_delete_confirm_body),
      confirmLabel = stringResource(R.string.action_delete),
      onDismiss = { showDeleteClassConfirm = false },
      onConfirm = {
        showDeleteClassConfirm = false
        onDeleteClass(schoolClass.id)
        onBack()
      },
    )
  }

  if (showAddStudent) {
    StudentEditorDialog(
      suggestedRoll = suggestedRoll,
      onDismiss = { showAddStudent = false },
      onSave = { fullName, roll, guardian ->
        onAddStudent(fullName, roll, guardian)
        showAddStudent = false
      },
    )
  }

  editingStudent?.let { target ->
    StudentEditorDialog(
      initialStudent = target,
      onDismiss = { editingStudent = null },
      onSave = { fullName, roll, guardian ->
        onUpdateStudent(
          target.copy(fullName = fullName, rollNumber = roll, guardianContact = guardian)
        )
        editingStudent = null
      },
    )
  }

  deletingStudent?.let { target ->
    ConfirmActionDialog(
      title = "Remove ${target.fullName}?",
      body = stringResource(R.string.student_delete_confirm),
      confirmLabel = stringResource(R.string.action_delete),
      onDismiss = { deletingStudent = null },
      onConfirm = {
        onDeleteStudent(target.id)
        deletingStudent = null
      },
    )
  }

  if (showBulkImport && schoolClass != null) {
    BulkImportDialog(
      className = schoolClass.name,
      onDismiss = { showBulkImport = false },
      onImport = { raw ->
        onBulkImportStudents(schoolClass.name, raw)
        showBulkImport = false
      },
    )
  }

  if (showPostNotice && schoolClass != null) {
    PostNoticeDialog(
      targetLabel = schoolClass.name,
      onDismiss = { showPostNotice = false },
      onSend = { title, body ->
        onPostNotice(schoolClass.id, title, body)
        showPostNotice = false
      },
    )
  }
}
