package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AttendanceStatus
import com.example.data.DateUtils
import com.example.data.QrCodeUtils
import com.example.data.SharedStudentFeed
import com.example.data.StudentEntity
import com.example.data.TeacherMessageEntity
import com.example.ui.AttendanceUiState
import com.example.ui.StatusBreakdown
import com.example.ui.components.AttendanceDonutChart
import com.example.ui.components.CloudSyncBanner
import com.example.ui.components.InitialsAvatar
import com.example.ui.components.NotificationPermissionBanner
import com.example.ui.components.RecentDotsRow
import com.example.ui.components.StudentQrBadgeCard
import com.example.ui.components.statusColor
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.StatusAbsent
import com.example.ui.theme.StatusExcused
import com.example.ui.theme.StatusLate
import com.example.ui.theme.StatusPresent
import com.example.ui.theme.SunlitAmber

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ParentPortalScreen(
  state: AttendanceUiState,
  parentName: String?,
  linkedStudentId: Long?,
  linkedJoinCode: String?,
  cloudFeed: SharedStudentFeed?,
  isCloudSignedIn: Boolean,
  userEmail: String?,
  onSaveParentName: (String) -> Unit,
  onLinkStudent: (StudentEntity, String) -> Unit,
  onLinkJoinCode: (String) -> Unit,
  onUnlinkStudent: () -> Unit,
  onFindStudentByInput: (String) -> StudentEntity?,
  onFindStudentsByQuery: (String) -> List<StudentEntity>,
  onOpenQrToJoin: () -> Unit,
  onAuthChanged: () -> Unit,
  onSwitchRole: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val linkedStudent = remember(state.students, linkedStudentId) {
    state.students.firstOrNull { it.id == linkedStudentId }
  }
  val classMap = remember(state.classes) { state.classes.associateBy { it.id } }
  val hasAnyLink = linkedStudent != null || !linkedJoinCode.isNullOrBlank()
  val parentPrefix = parentName?.takeIf { it.isNotBlank() }?.let { "$it · " }.orEmpty()
  val headerSubtitle = when {
    cloudFeed != null -> "${parentPrefix}Parent of ${cloudFeed.studentName} (${cloudFeed.className})"
    linkedStudent != null -> {
      val clsName = classMap[linkedStudent.classId]?.name.orEmpty()
      "${parentPrefix}Parent of ${linkedStudent.fullName} ($clsName)"
    }
    !linkedJoinCode.isNullOrBlank() -> "${parentPrefix}Code: $linkedJoinCode"
    !parentName.isNullOrBlank() -> "Welcome, $parentName"
    else -> "Whose parent are you?"
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    topBar = {
      TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.background,
        ),
        title = {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Box(
              modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(SunlitAmber.copy(alpha = 0.16f)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.FamilyRestroom,
                contentDescription = null,
                tint = SunlitAmber,
                modifier = Modifier.size(20.dp),
              )
            }
            Column {
              Text(
                text = stringResource(R.string.role_parent_title),
                style = MaterialTheme.typography.titleLarge,
              )
              Text(
                text = headerSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        },
        actions = {
          if (hasAnyLink) {
            TextButton(
              onClick = onUnlinkStudent,
              modifier = Modifier.testTag("parent_change_child_button"),
            ) {
              Text(stringResource(R.string.parent_change_child))
            }
          }
          IconButton(
            onClick = onSwitchRole,
            modifier = Modifier.testTag("parent_switch_role_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.SwapHoriz,
              contentDescription = stringResource(R.string.action_switch_role),
            )
          }
        },
      )
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      val contentMod = Modifier.widthIn(max = 680.dp)
      when {
        cloudFeed != null -> {
          ParentCloudDashboard(
            feed = cloudFeed,
            isCloudSignedIn = isCloudSignedIn,
            userEmail = userEmail,
            onAuthChanged = onAuthChanged,
            todayEpochDay = state.todayEpochDay,
            modifier = contentMod,
          )
        }
        linkedStudent != null -> {
          ParentChildDashboard(
            student = linkedStudent,
            className = classMap[linkedStudent.classId]?.name.orEmpty(),
            state = state,
            isCloudSignedIn = isCloudSignedIn,
            userEmail = userEmail,
            onAuthChanged = onAuthChanged,
            modifier = contentMod,
          )
        }
        !linkedJoinCode.isNullOrBlank() -> {
          ParentWaitingForCloudView(
            joinCode = linkedJoinCode,
            isCloudSignedIn = isCloudSignedIn,
            userEmail = userEmail,
            onAuthChanged = onAuthChanged,
            onChangeCode = onUnlinkStudent,
            modifier = contentMod,
          )
        }
        else -> {
          ParentJoinView(
            state = state,
            initialParentName = parentName.orEmpty(),
            isCloudSignedIn = isCloudSignedIn,
            userEmail = userEmail,
            onAuthChanged = onAuthChanged,
            onSaveParentName = onSaveParentName,
            onFindStudentByInput = onFindStudentByInput,
            onFindStudentsByQuery = onFindStudentsByQuery,
            onLinkStudent = onLinkStudent,
            onLinkJoinCode = onLinkJoinCode,
            onOpenQrToJoin = onOpenQrToJoin,
            modifier = contentMod,
          )
        }
      }
    }
  }
}

@Composable
private fun ParentJoinView(
  state: AttendanceUiState,
  initialParentName: String,
  isCloudSignedIn: Boolean,
  userEmail: String?,
  onAuthChanged: () -> Unit,
  onSaveParentName: (String) -> Unit,
  onFindStudentByInput: (String) -> StudentEntity?,
  onFindStudentsByQuery: (String) -> List<StudentEntity>,
  onLinkStudent: (StudentEntity, String) -> Unit,
  onLinkJoinCode: (String) -> Unit,
  onOpenQrToJoin: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var parentNameInput by remember(initialParentName) { mutableStateOf(initialParentName) }
  var inputCode by remember { mutableStateOf("") }
  var errorMsg by remember { mutableStateOf<String?>(null) }
  val notFoundMsg = stringResource(R.string.parent_not_found)
  val multipleMatchesMsg = stringResource(R.string.parent_multiple_matches)
  val classMap = remember(state.classes) { state.classes.associateBy { it.id } }
  val matchingStudents = remember(inputCode, state.students) {
    if (inputCode.trim().length >= 2 && !inputCode.contains("|")) {
      onFindStudentsByQuery(inputCode).take(6)
    } else {
      emptyList()
    }
  }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    item {
      NotificationPermissionBanner()
    }
    item {
      CloudSyncBanner(
        isSignedIn = isCloudSignedIn,
        userEmail = userEmail,
        promptText = stringResource(R.string.cloud_sync_parent_prompt),
        onAuthChanged = onAuthChanged,
      )
    }
    item {
      Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(20.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Text(
            text = stringResource(R.string.parent_join_title),
            style = MaterialTheme.typography.headlineMedium,
          )
          Text(
            text = stringResource(R.string.parent_join_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          OutlinedTextField(
            value = parentNameInput,
            onValueChange = { parentNameInput = it },
            label = { Text(stringResource(R.string.parent_name_label)) },
            placeholder = { Text(stringResource(R.string.parent_name_hint)) },
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("parent_name_input"),
          )

          OutlinedTextField(
            value = inputCode,
            onValueChange = {
              inputCode = it
              errorMsg = null
            },
            label = { Text(stringResource(R.string.parent_join_code_label)) },
            placeholder = { Text(stringResource(R.string.parent_join_code_hint)) },
            singleLine = true,
            isError = errorMsg != null,
            supportingText = errorMsg?.let { msg -> { Text(msg) } },
            modifier = Modifier
              .fillMaxWidth()
              .testTag("parent_join_code_input"),
          )

          if (matchingStudents.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Text(
                text = "Matching children — tap to open",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              matchingStudents.forEach { st ->
                val clsName = classMap[st.classId]?.name.orEmpty()
                val joinCode = QrCodeUtils.buildParentJoinCode(clsName, st.rollNumber)
                Surface(
                  shape = RoundedCornerShape(14.dp),
                  color = SunlitAmber.copy(alpha = 0.08f),
                  border = BorderStroke(1.dp, SunlitAmber.copy(alpha = 0.32f)),
                  modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable {
                      onSaveParentName(parentNameInput)
                      onLinkStudent(st, joinCode)
                    }
                    .testTag("parent_match_student_${st.id}"),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                  ) {
                    InitialsAvatar(
                      name = st.fullName,
                      tintColor = SunlitAmber,
                      size = 36.dp,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = st.fullName,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                      Text(
                        text = "$clsName · Roll ${st.rollNumber} · Code $joinCode",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                      )
                    }
                    Icon(
                      imageVector = Icons.Rounded.CheckCircle,
                      contentDescription = "Open ${st.fullName}",
                      tint = SunlitAmber,
                      modifier = Modifier.size(20.dp),
                    )
                  }
                }
              }
            }
          }

          Button(
            onClick = {
              val trimmedName = parentNameInput.trim()
              if (trimmedName.isNotEmpty()) {
                onSaveParentName(trimmedName)
              }
              val found = onFindStudentByInput(inputCode)
              val looksLikeCode = inputCode.contains("-") || inputCode.contains("|") || inputCode.any { it.isDigit() }
              when {
                found != null -> {
                  val clsName = classMap[found.classId]?.name.orEmpty()
                  val joinCode = QrCodeUtils.buildParentJoinCode(clsName, found.rollNumber)
                  onLinkStudent(found, joinCode)
                }
                matchingStudents.size > 1 -> {
                  errorMsg = multipleMatchesMsg
                }
                isCloudSignedIn && looksLikeCode && inputCode.trim().length >= 3 -> {
                  val normalized = inputCode.trim().let { raw ->
                    if (raw.contains("|")) {
                      val parts = raw.split("|")
                      if (parts.size == 4) QrCodeUtils.buildParentJoinCode(parts[1], parts[2]) else raw
                    } else {
                      raw.uppercase().replace(" ", "")
                    }
                  }
                  onLinkJoinCode(normalized)
                }
                else -> {
                  errorMsg = notFoundMsg
                }
              }
            },
            enabled = inputCode.isNotBlank(),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("parent_join_submit_button"),
          ) {
            Text(stringResource(R.string.parent_join_button))
          }

          OutlinedButton(
            onClick = onOpenQrToJoin,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("parent_scan_qr_button"),
          ) {
            Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Scan Child's QR Card")
          }
        }
      }
    }

    if (state.students.isNotEmpty()) {
      item {
        Text(
          text = "Quick Select Student (Local Preview)",
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      item {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(state.students.take(10), key = { it.id }) { st ->
            val clsName = classMap[st.classId]?.name.orEmpty()
            val code = QrCodeUtils.buildParentJoinCode(clsName, st.rollNumber)
            FilterChip(
              selected = false,
              onClick = {
                if (parentNameInput.isNotBlank()) onSaveParentName(parentNameInput.trim())
                onLinkStudent(st, code)
              },
              label = { Text("${st.fullName} ($code)") },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun ParentChildDashboard(
  student: StudentEntity,
  className: String,
  state: AttendanceUiState,
  isCloudSignedIn: Boolean,
  userEmail: String?,
  onAuthChanged: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val todayRecord = remember(state.records, student.id, state.todayEpochDay) {
    state.records.firstOrNull {
      it.studentId == student.id && it.dateEpochDay == state.todayEpochDay
    }
  }
  val stats = state.studentStatsMap[student.id]
  val relevantMessages = remember(state.messages, student.id, student.classId) {
    state.messages.filter { msg ->
      msg.classId == student.classId && (msg.studentId == null || msg.studentId == student.id)
    }
  }
  val studentHistory = remember(state.records, student.id) {
    state.records
      .filter { it.studentId == student.id }
      .sortedByDescending { it.dateEpochDay }
      .take(12)
  }
  var showQrBadge by remember { mutableStateOf(false) }

  val todayStatus = todayRecord?.statusEnum
  val statusBg = when (todayStatus) {
    AttendanceStatus.PRESENT -> StatusPresent
    AttendanceStatus.LATE -> StatusLate
    AttendanceStatus.ABSENT -> StatusAbsent
    AttendanceStatus.EXCUSED -> StatusExcused
    null -> MaterialTheme.colorScheme.surfaceContainerHigh
  }
  val statusFg = if (todayStatus != null) Color.White else MaterialTheme.colorScheme.onSurface

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    item {
      NotificationPermissionBanner()
    }
    item {
      CloudSyncBanner(
        isSignedIn = isCloudSignedIn,
        userEmail = userEmail,
        promptText = stringResource(R.string.cloud_sync_parent_prompt),
        onAuthChanged = onAuthChanged,
      )
    }
    // Live Today Arrival Banner
    item {
      Surface(
        shape = RoundedCornerShape(26.dp),
        color = statusBg,
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(20.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = if (todayStatus == AttendanceStatus.PRESENT) {
                Icons.Rounded.CheckCircle
              } else {
                Icons.Rounded.Schedule
              },
              contentDescription = null,
              tint = statusFg,
              modifier = Modifier.size(28.dp),
            )
            Text(
              text = DateUtils.formatFullDate(state.todayEpochDay),
              style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold,
              ),
              color = statusFg.copy(alpha = 0.88f),
            )
          }

          Text(
            text = when (todayStatus) {
              AttendanceStatus.PRESENT -> "${student.fullName} reached school!"
              AttendanceStatus.LATE -> "${student.fullName} arrived late today"
              AttendanceStatus.ABSENT -> "${student.fullName} is marked absent"
              AttendanceStatus.EXCUSED -> "${student.fullName} has an excused absence"
              null -> "Attendance not marked yet today"
            },
            style = MaterialTheme.typography.headlineSmall.copy(
              fontFamily = DisplayFontFamily,
              color = statusFg,
            ),
          )

          Text(
            text = if (todayRecord != null) {
              buildString {
                append("Status: ${todayRecord.statusEnum.label.uppercase()} · Updated ${DateUtils.formatTime(todayRecord.markedAt)}")
                if (todayRecord.note.isNotBlank()) append(" · ${todayRecord.note}")
              }
            } else {
              "You'll see an automatic update here as soon as the teacher marks attendance."
            },
            style = MaterialTheme.typography.bodySmall,
            color = statusFg.copy(alpha = 0.9f),
          )
        }
      }
    }

    // Student Summary + Stats
    if (stats != null) {
      item {
        Surface(
          shape = RoundedCornerShape(22.dp),
          color = MaterialTheme.colorScheme.surfaceContainerLowest,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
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
                text = "$className · Roll ${student.rollNumber}",
                style = MaterialTheme.typography.titleMedium,
              )
              RecentDotsRow(dots = stats.recentDots)
              Text(
                text = "P: ${stats.breakdown.present} · L: ${stats.breakdown.late} · A: ${stats.breakdown.absent} · E: ${stats.breakdown.excused}",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }

    // Expandable Student QR ID Card
    item {
      Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(18.dp))
          .clickable { showQrBadge = !showQrBadge },
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Rounded.QrCode2,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
          )
          Spacer(modifier = Modifier.width(12.dp))
          Text(
            text = stringResource(R.string.qr_id_card_title),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f),
          )
          Icon(
            imageVector = if (showQrBadge) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
            contentDescription = null,
          )
        }
      }
      AnimatedVisibility(visible = showQrBadge) {
        StudentQrBadgeCard(
          studentName = student.fullName,
          className = className,
          rollNumber = student.rollNumber,
          modifier = Modifier.padding(top = 10.dp),
        )
      }
    }

    // Teacher Messages & Alerts Feed
    item {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Campaign,
          contentDescription = null,
          tint = SunlitAmber,
        )
        Text(
          text = stringResource(R.string.parent_messages_title),
          style = MaterialTheme.typography.headlineSmall,
        )
      }
    }

    if (relevantMessages.isEmpty()) {
      item {
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = MaterialTheme.colorScheme.surfaceContainerLowest,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = stringResource(R.string.parent_no_messages),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp),
          )
        }
      }
    } else {
      items(relevantMessages, key = { it.id }) { msg ->
        ParentMessageCard(message = msg)
      }
    }

    // Daily Attendance Log
    if (studentHistory.isNotEmpty()) {
      item {
        Text(
          text = "Recent Attendance Log",
          style = MaterialTheme.typography.titleMedium,
          modifier = Modifier.padding(top = 4.dp),
        )
      }
      items(studentHistory, key = { it.id }) { rec ->
        val st = rec.statusEnum
        val color = statusColor(st)
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surfaceContainerLowest,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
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
}

@Composable
private fun ParentMessageCard(message: TeacherMessageEntity) {
  val accent = when (message.statusTag) {
    AttendanceStatus.PRESENT.name -> StatusPresent
    AttendanceStatus.LATE.name -> StatusLate
    AttendanceStatus.ABSENT.name -> StatusAbsent
    AttendanceStatus.EXCUSED.name -> StatusExcused
    else -> SunlitAmber
  }

  Surface(
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLowest,
    border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.padding(14.dp),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      verticalAlignment = Alignment.Top,
    ) {
      InitialsAvatar(
        name = if (message.statusTag == "NOTICE") "NT" else message.statusTag.take(1),
        tintColor = accent,
        size = 38.dp,
      )
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(3.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = message.title,
            style = MaterialTheme.typography.titleSmall,
            color = accent,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = DateUtils.formatTime(message.createdAt),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Text(
          text = message.body,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }
    }
  }
}

@Composable
private fun ParentWaitingForCloudView(
  joinCode: String,
  isCloudSignedIn: Boolean,
  userEmail: String?,
  onAuthChanged: () -> Unit,
  onChangeCode: () -> Unit,
  modifier: Modifier = Modifier,
) {
  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    item {
      NotificationPermissionBanner()
    }
    item {
      CloudSyncBanner(
        isSignedIn = isCloudSignedIn,
        userEmail = userEmail,
        promptText = stringResource(R.string.cloud_sync_parent_prompt),
        onAuthChanged = onAuthChanged,
      )
    }
    item {
      Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(20.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Text(
            text = "Linked Code: $joinCode",
            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = MonoFontFamily),
            color = MaterialTheme.colorScheme.primary,
          )
          Text(
            text = stringResource(R.string.cloud_waiting_for_teacher, joinCode),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          OutlinedButton(
            onClick = onChangeCode,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("parent_change_code_button"),
          ) {
            Text(stringResource(R.string.parent_change_child))
          }
        }
      }
    }
  }
}

@Composable
private fun ParentCloudDashboard(
  feed: SharedStudentFeed,
  isCloudSignedIn: Boolean,
  userEmail: String?,
  onAuthChanged: () -> Unit,
  todayEpochDay: Long,
  modifier: Modifier = Modifier,
) {
  val statusEnum = AttendanceStatus.entries.firstOrNull { it.name == feed.lastStatus }
  val isToday = feed.lastDateEpochDay == todayEpochDay
  val statusBg = when {
    !isToday && statusEnum == null -> MaterialTheme.colorScheme.surfaceContainerHigh
    statusEnum == AttendanceStatus.PRESENT -> StatusPresent
    statusEnum == AttendanceStatus.LATE -> StatusLate
    statusEnum == AttendanceStatus.ABSENT -> StatusAbsent
    statusEnum == AttendanceStatus.EXCUSED -> StatusExcused
    else -> MaterialTheme.colorScheme.surfaceContainerHigh
  }
  val statusFg = if (statusEnum != null) Color.White else MaterialTheme.colorScheme.onSurface
  val breakdown = StatusBreakdown(
    present = feed.presentCount.toInt(),
    absent = feed.absentCount.toInt(),
    late = feed.lateCount.toInt(),
    excused = feed.excusedCount.toInt(),
  )
  var showQrBadge by remember { mutableStateOf(false) }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    item {
      NotificationPermissionBanner()
    }
    item {
      CloudSyncBanner(
        isSignedIn = isCloudSignedIn,
        userEmail = userEmail,
        promptText = stringResource(R.string.cloud_sync_parent_prompt),
        onAuthChanged = onAuthChanged,
      )
    }

    // Live Cloud Arrival Banner
    item {
      Surface(
        shape = RoundedCornerShape(26.dp),
        color = statusBg,
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(20.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = if (statusEnum == AttendanceStatus.PRESENT) {
                Icons.Rounded.CheckCircle
              } else {
                Icons.Rounded.Schedule
              },
              contentDescription = null,
              tint = statusFg,
              modifier = Modifier.size(28.dp),
            )
            Text(
              text = if (feed.lastDateEpochDay > 0L) {
                DateUtils.formatFullDate(feed.lastDateEpochDay)
              } else {
                DateUtils.formatFullDate(todayEpochDay)
              },
              style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold,
              ),
              color = statusFg.copy(alpha = 0.88f),
            )
          }

          Text(
            text = when (statusEnum) {
              AttendanceStatus.PRESENT -> "${feed.studentName} reached school!"
              AttendanceStatus.LATE -> "${feed.studentName} arrived late"
              AttendanceStatus.ABSENT -> "${feed.studentName} is marked absent"
              AttendanceStatus.EXCUSED -> "${feed.studentName} has an excused absence"
              null -> "Waiting for first attendance mark"
            },
            style = MaterialTheme.typography.headlineSmall.copy(
              fontFamily = DisplayFontFamily,
              color = statusFg,
            ),
          )

          Text(
            text = buildString {
              append("${feed.className} · Code ${feed.joinCode}")
              if (feed.lastNote.isNotBlank()) append(" · ${feed.lastNote}")
              feed.updatedAt?.let { ts ->
                append(" · Updated ${DateUtils.formatTime(ts.toDate().time)}")
              }
            },
            style = MaterialTheme.typography.bodySmall,
            color = statusFg.copy(alpha = 0.9f),
          )
        }
      }
    }

    // Attendance Breakdown Donut
    item {
      Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(16.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          AttendanceDonutChart(
            breakdown = breakdown,
            size = 96.dp,
            strokeWidth = 10.dp,
          )
          Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = "${feed.className} · Roll ${feed.rollNumber}",
              style = MaterialTheme.typography.titleMedium,
            )
            Text(
              text = "Live cloud attendance record",
              style = MaterialTheme.typography.bodySmall,
              color = StatusPresent,
            )
            Text(
              text = "P: ${breakdown.present} · L: ${breakdown.late} · A: ${breakdown.absent} · E: ${breakdown.excused}",
              style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }

    // Latest Teacher Notice
    if (feed.latestNoticeTitle.isNotBlank() || feed.latestNoticeBody.isNotBlank()) {
      item {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Campaign,
            contentDescription = null,
            tint = SunlitAmber,
          )
          Text(
            text = stringResource(R.string.parent_messages_title),
            style = MaterialTheme.typography.headlineSmall,
          )
        }
      }
      item {
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = MaterialTheme.colorScheme.surfaceContainerLowest,
          border = BorderStroke(1.dp, SunlitAmber.copy(alpha = 0.35f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
          ) {
            InitialsAvatar(
              name = "NT",
              tintColor = SunlitAmber,
              size = 38.dp,
            )
            Column(
              modifier = Modifier.weight(1f),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Text(
                text = feed.latestNoticeTitle.ifBlank { "Teacher Notice" },
                style = MaterialTheme.typography.titleSmall,
                color = SunlitAmber,
              )
              Text(
                text = feed.latestNoticeBody,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        }
      }
    }

    // Expandable Student QR ID Card
    item {
      Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(18.dp))
          .clickable { showQrBadge = !showQrBadge },
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Rounded.QrCode2,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
          )
          Spacer(modifier = Modifier.width(12.dp))
          Text(
            text = stringResource(R.string.qr_id_card_title),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f),
          )
          Icon(
            imageVector = if (showQrBadge) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
            contentDescription = null,
          )
        }
      }
      AnimatedVisibility(visible = showQrBadge) {
        StudentQrBadgeCard(
          studentName = feed.studentName,
          className = feed.className,
          rollNumber = feed.rollNumber,
          modifier = Modifier.padding(top = 10.dp),
        )
      }
    }
  }
}
