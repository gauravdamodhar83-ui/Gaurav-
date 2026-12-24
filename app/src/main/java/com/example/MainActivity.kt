package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.auth.attemptAutoSignIn
import com.example.data.AttendanceDatabase
import com.example.data.AttendanceRepository
import com.example.data.CloudSyncRepository
import com.example.data.QrCodeUtils
import com.example.data.RolePreferences
import com.example.data.UserRole
import com.example.notifications.AttendanceNotifier
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.flowOf
import com.example.ui.ActiveRoute
import com.example.ui.AppTab
import com.example.ui.AttendanceViewModel
import com.example.ui.QrScanResult
import com.example.ui.StudentStats
import com.example.ui.components.ClassEditorDialog
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.StudentProfileSheet
import com.example.ui.screens.ClassDetailScreen
import com.example.ui.screens.ClassesScreen
import com.example.ui.screens.ParentPortalScreen
import com.example.ui.screens.QrScannerScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.RoleSelectionScreen
import com.example.ui.screens.RollCallScreen
import com.example.ui.screens.TodayDashboardScreen
import com.example.ui.theme.RollCallTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    AttendanceNotifier.ensureChannel(applicationContext)

    val database = AttendanceDatabase.getInstance(applicationContext)
    val repository = AttendanceRepository(database.attendanceDao())
    val cloudRepo = CloudSyncRepository(applicationContext)
    val rolePrefs = RolePreferences(applicationContext)
    val factory = AttendanceViewModel.Factory(repository, cloudRepo)

    setContent {
      RollCallTheme {
        val viewModel: AttendanceViewModel = viewModel(factory = factory)
        RollCallApp(viewModel = viewModel, rolePrefs = rolePrefs)
      }
    }
  }
}

@Composable
private fun RollCallApp(
  viewModel: AttendanceViewModel,
  rolePrefs: RolePreferences,
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val isSyncingCloud by viewModel.isSyncingCloud.collectAsStateWithLifecycle()
  var selectedRole by remember { mutableStateOf(rolePrefs.getSelectedRole()) }
  var parentName by remember { mutableStateOf(rolePrefs.getParentName()) }
  var linkedStudentId by remember { mutableStateOf(rolePrefs.getLinkedStudentId()) }
  var linkedJoinCode by remember { mutableStateOf(rolePrefs.getLinkedJoinCode()) }
  var parentScanningQr by remember { mutableStateOf(false) }

  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }
  val auth = remember { Firebase.auth }
  var currentUserUid by remember { mutableStateOf(auth.currentUser?.uid) }
  var currentUserEmail by remember { mutableStateOf(auth.currentUser?.email) }
  val isCloudSignedIn = currentUserUid != null

  DisposableEffect(auth) {
    val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
      currentUserUid = firebaseAuth.currentUser?.uid
      currentUserEmail = firebaseAuth.currentUser?.email
    }
    auth.addAuthStateListener(listener)
    onDispose { auth.removeAuthStateListener(listener) }
  }

  LaunchedEffect(Unit) {
    attemptAutoSignIn(
      context = context,
      credentialManager = credentialManager,
      scope = scope,
      onAuthSuccess = {
        currentUserUid = auth.currentUser?.uid
        currentUserEmail = auth.currentUser?.email
      },
      onUnauthenticated = {},
    )
  }

  LaunchedEffect(viewModel) {
    viewModel.notificationAlerts.collect { alert ->
      if (rolePrefs.isNotificationsEnabled()) {
        AttendanceNotifier.showAlert(context, alert.title, alert.body)
      }
    }
  }

  val cloudFeedFlow = remember(viewModel, linkedJoinCode, currentUserUid, selectedRole) {
    val code = linkedJoinCode
    if (selectedRole == UserRole.PARENT && !code.isNullOrBlank() && currentUserUid != null) {
      viewModel.observeCloudParentFeed(code)
    } else {
      flowOf(null)
    }
  }
  val cloudFeed by cloudFeedFlow.collectAsStateWithLifecycle(initialValue = null)

  LaunchedEffect(cloudFeed?.eventVersion, linkedJoinCode) {
    val feed = cloudFeed ?: return@LaunchedEffect
    val code = linkedJoinCode ?: return@LaunchedEffect
    val lastSeen = rolePrefs.getLastSeenEventVersion(code)
    if (feed.eventVersion > lastSeen) {
      rolePrefs.setLastSeenEventVersion(code, feed.eventVersion)
      if (lastSeen > 0L && rolePrefs.isNotificationsEnabled()) {
        val statusTitle = when (feed.lastStatus) {
          "PRESENT" -> "${feed.studentName} reached school!"
          "LATE" -> "${feed.studentName} arrived late"
          "ABSENT" -> "${feed.studentName} marked absent"
          "EXCUSED" -> "${feed.studentName} excused"
          else -> feed.latestNoticeTitle.ifBlank { "${feed.studentName} update" }
        }
        val bodyText = buildString {
          append("${feed.className} · Status: ${feed.lastStatus}")
          if (feed.latestNoticeBody.isNotBlank()) append("\n${feed.latestNoticeBody}")
        }
        AttendanceNotifier.showAlert(context, statusTitle, bodyText)
      }
    }
  }

  var currentRoute by remember { mutableStateOf<ActiveRoute>(ActiveRoute.Tab(AppTab.TODAY)) }
  var inspectedStudent by remember { mutableStateOf<StudentStats?>(null) }
  var showQuickAddClass by remember { mutableStateOf(false) }
  var showClearAllConfirm by remember { mutableStateOf(false) }
  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(state.snackbarMessage) {
    val msg = state.snackbarMessage
    if (msg != null) {
      snackbarHostState.showSnackbar(msg)
      viewModel.consumeSnackbar()
    }
  }

  if (state.isLoading) {
    Box(
      modifier = Modifier.fillMaxSize(),
      contentAlignment = Alignment.Center,
    ) {
      CircularProgressIndicator()
    }
    return
  }

  // Dual-Role Entry: One app with Teacher App & Parent App selector
  when (selectedRole) {
    UserRole.NONE -> {
      RoleSelectionScreen(
        onSelectRole = { role ->
          rolePrefs.setSelectedRole(role)
          selectedRole = role
          currentRoute = ActiveRoute.Tab(AppTab.TODAY)
          parentScanningQr = false
        },
      )
      return
    }

    UserRole.PARENT -> {
      if (parentScanningQr) {
        QrScannerScreen(
          targetClassName = "Link Student QR",
          dateEpochDay = state.todayEpochDay,
          onBack = { parentScanningQr = false },
          onQrDetected = { rawQr, onResult ->
            val found = viewModel.findStudentByJoinInput(rawQr)
            if (found != null) {
              val clsName = state.classes.firstOrNull { it.id == found.classId }?.name.orEmpty()
              val joinCode = QrCodeUtils.buildParentJoinCode(clsName, found.rollNumber)
              rolePrefs.setLinkedStudentId(found.id)
              rolePrefs.setLinkedJoinCode(joinCode)
              linkedStudentId = found.id
              linkedJoinCode = joinCode
              parentScanningQr = false
              viewModel.showMessage("Linked to ${found.fullName}")
              onResult(
                QrScanResult.MarkedPresent(
                  studentName = found.fullName,
                  className = clsName,
                  rollNumber = found.rollNumber,
                  newlyAdded = false,
                )
              )
            } else {
              val parts = rawQr.trim().split("|")
              if (isCloudSignedIn && parts.size == 4 && parts[0].trim().uppercase() == "SMARTSCHOOL") {
                val clsCode = parts[1].trim()
                val roll = parts[2].trim()
                val stName = parts[3].trim()
                val joinCode = QrCodeUtils.buildParentJoinCode(clsCode, roll)
                rolePrefs.setLinkedStudentId(null)
                rolePrefs.setLinkedJoinCode(joinCode)
                linkedStudentId = null
                linkedJoinCode = joinCode
                parentScanningQr = false
                viewModel.showMessage("Linked to cloud code $joinCode")
                onResult(
                  QrScanResult.MarkedPresent(
                    studentName = stName,
                    className = clsCode,
                    rollNumber = roll,
                    newlyAdded = false,
                  )
                )
              } else {
                onResult(
                  QrScanResult.Invalid(
                    reason = "Could not match that QR code. Sign in with Google to link across devices.",
                    rawValue = rawQr,
                  )
                )
              }
            }
          },
        )
      } else {
        ParentPortalScreen(
          state = state,
          parentName = parentName,
          linkedStudentId = linkedStudentId,
          linkedJoinCode = linkedJoinCode,
          cloudFeed = cloudFeed,
          isCloudSignedIn = isCloudSignedIn,
          userEmail = currentUserEmail,
          onSaveParentName = { name ->
            rolePrefs.setParentName(name)
            parentName = name.trim().ifEmpty { null }
          },
          onLinkStudent = { student, joinCode ->
            rolePrefs.setLinkedStudentId(student.id)
            rolePrefs.setLinkedJoinCode(joinCode)
            linkedStudentId = student.id
            linkedJoinCode = joinCode
            viewModel.showMessage("Connected to ${student.fullName}")
          },
          onLinkJoinCode = { joinCode ->
            rolePrefs.setLinkedStudentId(null)
            rolePrefs.setLinkedJoinCode(joinCode)
            linkedStudentId = null
            linkedJoinCode = joinCode
            viewModel.showMessage("Linked to cloud code $joinCode")
          },
          onUnlinkStudent = {
            rolePrefs.setLinkedStudentId(null)
            rolePrefs.setLinkedJoinCode(null)
            linkedStudentId = null
            linkedJoinCode = null
          },
          onFindStudentByInput = viewModel::findStudentByJoinInput,
          onFindStudentsByQuery = viewModel::findStudentsByNameOrCode,
          onOpenQrToJoin = { parentScanningQr = true },
          onAuthChanged = {
            currentUserUid = auth.currentUser?.uid
            currentUserEmail = auth.currentUser?.email
          },
          onSwitchRole = {
            rolePrefs.setSelectedRole(UserRole.NONE)
            selectedRole = UserRole.NONE
            parentScanningQr = false
          },
        )
      }
      return
    }

    UserRole.TEACHER -> Unit
  }

  // Teacher App Routes
  when (val route = currentRoute) {
    is ActiveRoute.RollCall -> {
      RollCallScreen(
        classId = route.classId,
        initialDateEpochDay = route.dateEpochDay,
        state = state,
        onBack = { currentRoute = ActiveRoute.Tab(AppTab.TODAY) },
        onMarkStatus = { studentId, day, status ->
          viewModel.markAttendance(route.classId, studentId, day, status)
        },
        onSaveNote = { studentId, day, note ->
          viewModel.updateAttendanceNote(route.classId, studentId, day, note)
        },
        onMarkAllPresent = { day ->
          viewModel.markAllPresent(route.classId, day)
        },
        onOpenQrScanner = { day ->
          currentRoute = ActiveRoute.QrScanner(route.classId, day)
        },
        onOpenClassRoster = { classId ->
          currentRoute = ActiveRoute.ClassDetail(classId)
        },
        onInspectStudent = { inspectedStudent = it },
        onFinishSession = { message ->
          viewModel.showMessage(message)
          currentRoute = ActiveRoute.Tab(AppTab.TODAY)
        },
      )
    }

    is ActiveRoute.QrScanner -> {
      val targetClassName = route.classId?.let { id ->
        state.classes.firstOrNull { it.id == id }?.name
      }
      QrScannerScreen(
        targetClassName = targetClassName,
        dateEpochDay = route.dateEpochDay,
        onBack = {
          currentRoute = if (route.classId != null) {
            ActiveRoute.RollCall(route.classId, route.dateEpochDay)
          } else {
            ActiveRoute.Tab(AppTab.TODAY)
          }
        },
        onQrDetected = { rawQr, onResult ->
          viewModel.processQrScan(
            rawQr = rawQr,
            targetClassId = route.classId,
            dateEpochDay = route.dateEpochDay,
            onResult = onResult,
          )
        },
      )
    }

    is ActiveRoute.ClassDetail -> {
      ClassDetailScreen(
        classId = route.classId,
        state = state,
        onBack = { currentRoute = ActiveRoute.Tab(AppTab.CLASSES) },
        onTakeRollCall = { classId ->
          currentRoute = ActiveRoute.RollCall(classId, state.todayEpochDay)
        },
        onUpdateClass = viewModel::updateClass,
        onDeleteClass = viewModel::deleteClass,
        onAddStudent = { name, roll, guardian ->
          viewModel.addStudent(route.classId, name, roll, guardian)
        },
        onBulkImportStudents = { className, raw ->
          viewModel.bulkImportStudents(route.classId, className, raw)
        },
        onUpdateStudent = viewModel::updateStudent,
        onDeleteStudent = viewModel::deleteStudent,
        onInspectStudent = { inspectedStudent = it },
        onPostNotice = { classId, title, body ->
          viewModel.postTeacherNotice(classId, null, title, body)
        },
      )
    }

    is ActiveRoute.Tab -> {
      val selectedTab = route.tab
      BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
          containerColor = MaterialTheme.colorScheme.background,
          snackbarHost = { SnackbarHost(snackbarHostState) },
          bottomBar = {
            if (!useRail) {
              NavigationBar(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
              ) {
                AppTab.entries.forEach { tab ->
                  val isSelected = tab == selectedTab
                  NavigationBarItem(
                    selected = isSelected,
                    onClick = { currentRoute = ActiveRoute.Tab(tab) },
                    icon = {
                      Icon(
                        imageVector = tabIcon(tab, isSelected),
                        contentDescription = tabLabel(tab),
                      )
                    },
                    label = { Text(tabLabel(tab)) },
                    modifier = Modifier.testTag("nav_tab_${tab.name}"),
                  )
                }
              }
            }
          },
        ) { innerPadding ->
          Row(
            modifier = Modifier
              .fillMaxSize()
              .padding(innerPadding),
          ) {
            if (useRail) {
              NavigationRail(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxHeight(),
              ) {
                Spacer(modifier = Modifier.weight(1f))
                AppTab.entries.forEach { tab ->
                  val isSelected = tab == selectedTab
                  NavigationRailItem(
                    selected = isSelected,
                    onClick = { currentRoute = ActiveRoute.Tab(tab) },
                    icon = {
                      Icon(
                        imageVector = tabIcon(tab, isSelected),
                        contentDescription = tabLabel(tab),
                      )
                    },
                    label = { Text(tabLabel(tab)) },
                  )
                }
                Spacer(modifier = Modifier.weight(1f))
              }
            }

            Box(
              modifier = Modifier.fillMaxSize(),
              contentAlignment = Alignment.TopCenter,
            ) {
              val contentModifier = Modifier.widthIn(max = 760.dp)
              when (selectedTab) {
                AppTab.TODAY -> TodayDashboardScreen(
                  state = state,
                  onOpenRollCall = { classId, day ->
                    currentRoute = ActiveRoute.RollCall(classId, day)
                  },
                  onOpenQrScanner = { classId, day ->
                    currentRoute = ActiveRoute.QrScanner(classId, day)
                  },
                  onAddClassClick = { showQuickAddClass = true },
                  onInspectStudent = { inspectedStudent = it },
                  onRestoreSampleData = viewModel::restoreSampleData,
                  onRequestClearAll = { showClearAllConfirm = true },
                  onSwitchRole = {
                    rolePrefs.setSelectedRole(UserRole.NONE)
                    selectedRole = UserRole.NONE
                  },
                  isCloudSignedIn = isCloudSignedIn,
                  userEmail = currentUserEmail,
                  isSyncingCloud = isSyncingCloud,
                  onSyncNow = viewModel::syncAllToCloud,
                  onAuthChanged = {
                    currentUserUid = auth.currentUser?.uid
                    currentUserEmail = auth.currentUser?.email
                  },
                  modifier = contentModifier,
                )

                AppTab.CLASSES -> ClassesScreen(
                  state = state,
                  onOpenClassDetail = { classId ->
                    currentRoute = ActiveRoute.ClassDetail(classId)
                  },
                  onOpenRollCall = { classId ->
                    currentRoute = ActiveRoute.RollCall(classId, state.todayEpochDay)
                  },
                  onAddClass = viewModel::addClass,
                  modifier = contentModifier,
                )

                AppTab.REPORTS -> ReportsScreen(
                  state = state,
                  onRangeChange = viewModel::setReportRange,
                  onClassFilterChange = viewModel::setReportClassFilter,
                  onInspectStudent = { inspectedStudent = it },
                  onBuildCsv = viewModel::buildFilteredCsv,
                  modifier = contentModifier,
                )
              }
            }
          }
        }
      }
    }
  }

  inspectedStudent?.let { stats ->
    val freshStats = state.studentStatsMap[stats.student.id] ?: stats
    StudentProfileSheet(
      stats = freshStats,
      records = state.records,
      onDismiss = { inspectedStudent = null },
    )
  }

  if (showQuickAddClass) {
    ClassEditorDialog(
      onDismiss = { showQuickAddClass = false },
      onSave = { name, subject, room, colorIdx ->
        viewModel.addClass(name, subject, room, colorIdx)
        showQuickAddClass = false
      },
    )
  }

  if (showClearAllConfirm) {
    ConfirmActionDialog(
      title = stringResource(R.string.clear_all_confirm_title),
      body = stringResource(R.string.clear_all_confirm_body),
      confirmLabel = stringResource(R.string.action_clear_all),
      onDismiss = { showClearAllConfirm = false },
      onConfirm = {
        viewModel.clearAllData()
        rolePrefs.setLinkedStudentId(null)
        linkedStudentId = null
        showClearAllConfirm = false
      },
    )
  }
}

@Composable
private fun tabLabel(tab: AppTab): String = when (tab) {
  AppTab.TODAY -> stringResource(R.string.nav_today)
  AppTab.CLASSES -> stringResource(R.string.nav_classes)
  AppTab.REPORTS -> stringResource(R.string.nav_reports)
}

private fun tabIcon(tab: AppTab, selected: Boolean) = when (tab) {
  AppTab.TODAY -> if (selected) Icons.Rounded.Today else Icons.Outlined.Today
  AppTab.CLASSES -> if (selected) Icons.Rounded.Groups else Icons.Outlined.Groups
  AppTab.REPORTS -> if (selected) Icons.Rounded.Assessment else Icons.Outlined.Assessment
}
