package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.AttendanceRecordEntity
import com.example.data.AttendanceRepository
import com.example.data.AttendanceStatus
import com.example.data.CloudSyncRepository
import com.example.data.DateUtils
import com.example.data.QrCodeUtils
import com.example.data.ReportRange
import com.example.data.SchoolClassEntity
import com.example.data.SharedStudentFeed
import com.example.data.StudentEntity
import com.example.data.TeacherMessageEntity
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class NotificationAlert(
  val title: String,
  val body: String,
)

class AttendanceViewModel(
  private val repository: AttendanceRepository,
  private val cloudRepo: CloudSyncRepository? = null,
) : ViewModel() {

  private val reportRangeFlow = MutableStateFlow(ReportRange.LAST_7_DAYS)
  private val reportClassFilterFlow = MutableStateFlow<Long?>(null)
  private val snackbarFlow = MutableStateFlow<String?>(null)
  private val loadedFlow = MutableStateFlow(false)
  private val _isSyncingCloud = MutableStateFlow(false)
  val isSyncingCloud: StateFlow<Boolean> = _isSyncingCloud.asStateFlow()

  private val _notificationAlerts = MutableSharedFlow<NotificationAlert>(extraBufferCapacity = 8)
  val notificationAlerts: SharedFlow<NotificationAlert> = _notificationAlerts.asSharedFlow()

  init {
    viewModelScope.launch {
      repository.ensureSeededIfEmpty()
      loadedFlow.value = true
    }
  }

  val uiState: StateFlow<AttendanceUiState> = combine(
    repository.classes,
    repository.students,
    repository.records,
    reportRangeFlow,
    reportClassFilterFlow,
  ) { classes, students, records, range, classFilterId ->
    buildUiState(classes, students, records, emptyList(), range, classFilterId)
  }.combine(repository.messages) { state, messages ->
    state.copy(messages = messages)
  }.combine(snackbarFlow) { state, message ->
    state.copy(snackbarMessage = message)
  }.combine(loadedFlow) { state, loaded ->
    state.copy(isLoading = !loaded)
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000L),
    initialValue = AttendanceUiState(isLoading = true),
  )

  fun setReportRange(range: ReportRange) {
    reportRangeFlow.value = range
  }

  fun setReportClassFilter(classId: Long?) {
    reportClassFilterFlow.value = classId
  }

  fun consumeSnackbar() {
    snackbarFlow.value = null
  }

  fun showMessage(message: String) {
    snackbarFlow.value = message
  }

  fun addClass(name: String, subject: String, roomOrPeriod: String, colorIndex: Int) {
    if (name.isBlank()) return
    viewModelScope.launch {
      val classId = repository.addClass(name, subject, roomOrPeriod, colorIndex)
      syncClassIfSignedIn(classId, name.trim(), subject.trim(), roomOrPeriod.trim(), colorIndex)
      snackbarFlow.value = "Created class ${name.trim()}"
    }
  }

  fun updateClass(schoolClass: SchoolClassEntity) {
    if (schoolClass.name.isBlank()) return
    viewModelScope.launch {
      repository.updateClass(schoolClass)
      syncClassIfSignedIn(
        schoolClass.id,
        schoolClass.name.trim(),
        schoolClass.subject.trim(),
        schoolClass.roomOrPeriod.trim(),
        schoolClass.colorIndex,
      )
      snackbarFlow.value = "Updated ${schoolClass.name.trim()}"
    }
  }

  fun deleteClass(classId: Long) {
    viewModelScope.launch {
      repository.deleteClass(classId)
      if (reportClassFilterFlow.value == classId) {
        reportClassFilterFlow.value = null
      }
      snackbarFlow.value = "Class removed"
    }
  }

  fun addStudent(classId: Long, fullName: String, rollNumber: String, guardianContact: String) {
    if (fullName.isBlank()) return
    viewModelScope.launch {
      val resolvedRoll = rollNumber.trim().ifEmpty {
        val classStudents = uiState.value.students.count { it.classId == classId } + 1
        val className = uiState.value.classes.firstOrNull { it.id == classId }?.name.orEmpty()
        val prefix = className.filter { it.isLetterOrDigit() }.take(4).uppercase().ifEmpty { "ST" }
        "$prefix-${classStudents.toString().padStart(2, '0')}"
      }
      val studentId = repository.addStudent(classId, fullName, resolvedRoll, guardianContact)
      syncStudentFeedIfSignedIn(
        classId = classId,
        studentId = studentId,
        dateEpochDay = DateUtils.todayEpochDay(),
        lastStatus = "UNMARKED",
        lastNote = "",
      )
      snackbarFlow.value = "Added ${fullName.trim()}"
    }
  }

  fun bulkImportStudents(classId: Long, className: String, rawText: String) {
    viewModelScope.launch {
      val count = repository.bulkImportStudents(classId, className, rawText)
      snackbarFlow.value = if (count > 0) {
        "Imported $count student${if (count == 1) "" else "s"}"
      } else {
        "No student names found to import"
      }
    }
  }

  fun updateStudent(student: StudentEntity) {
    if (student.fullName.isBlank()) return
    viewModelScope.launch {
      repository.updateStudent(student)
      snackbarFlow.value = "Updated ${student.fullName.trim()}"
    }
  }

  fun deleteStudent(studentId: Long) {
    viewModelScope.launch {
      repository.deleteStudent(studentId)
      snackbarFlow.value = "Student removed"
    }
  }

  fun markAttendance(
    classId: Long,
    studentId: Long,
    dateEpochDay: Long,
    status: AttendanceStatus,
  ) {
    viewModelScope.launch {
      repository.markAttendance(classId, studentId, dateEpochDay, status)
      syncStudentFeedIfSignedIn(
        classId = classId,
        studentId = studentId,
        dateEpochDay = dateEpochDay,
        lastStatus = status.name,
        lastNote = "",
        logMessage = true,
      )
    }
  }

  fun updateAttendanceNote(
    classId: Long,
    studentId: Long,
    dateEpochDay: Long,
    note: String,
  ) {
    viewModelScope.launch {
      repository.updateAttendanceNote(classId, studentId, dateEpochDay, note)
      snackbarFlow.value = "Note saved"
    }
  }

  fun markAllPresent(classId: Long, dateEpochDay: Long) {
    viewModelScope.launch {
      repository.markAllPresent(classId, dateEpochDay)
      if (isCloudSignedIn()) {
        val students = repository.getStudentsForClass(classId)
        students.forEach { st ->
          syncStudentFeedIfSignedIn(
            classId = classId,
            studentId = st.id,
            dateEpochDay = dateEpochDay,
            lastStatus = AttendanceStatus.PRESENT.name,
            lastNote = "Class roll call",
          )
        }
      }
      snackbarFlow.value = "All students marked Present"
    }
  }

  /**
   * Parses QR format: SMARTSCHOOL|<CLASS_CODE>|<ROLL_NUMBER>|<STUDENT_NAME>
   * Example: SMARTSCHOOL|8A|001|Student One
   * Matches existing classes flexibly (e.g. "8A" matches "8th A"), marks the student PRESENT
   * in Room, and auto-enrolls the student if the roll number isn't in that class yet.
   */
  fun processQrScan(
    rawQr: String,
    targetClassId: Long?,
    dateEpochDay: Long,
    onResult: (QrScanResult) -> Unit,
  ) {
    val parts = rawQr.trim().split("|")
    if (parts.size != 4 || parts[0].trim().uppercase() != "SMARTSCHOOL") {
      onResult(
        QrScanResult.Invalid(
          reason = "Invalid QR format. Expected SMARTSCHOOL|8A|001|Student Name.",
          rawValue = rawQr,
        )
      )
      return
    }

    val qrClassCode = parts[1].trim()
    val rollNumber = parts[2].trim()
    val studentName = parts[3].trim()
    if (qrClassCode.isBlank() || rollNumber.isBlank() || studentName.isBlank()) {
      onResult(
        QrScanResult.Invalid(
          reason = "QR code is missing class, roll number, or student name.",
          rawValue = rawQr,
        )
      )
      return
    }

    val state = uiState.value
    val matchedClass = if (targetClassId != null) {
      val expectedClass = state.classes.firstOrNull { it.id == targetClassId }
      if (expectedClass != null && normalizeClassCode(expectedClass.name) == normalizeClassCode(qrClassCode)) {
        expectedClass
      } else {
        val expectedName = expectedClass?.name ?: "selected class"
        onResult(
          QrScanResult.Invalid(
            reason = "Wrong class QR ($qrClassCode). Please scan a valid $expectedName QR code.",
            rawValue = rawQr,
          )
        )
        return
      }
    } else {
      state.classes.firstOrNull {
        normalizeClassCode(it.name) == normalizeClassCode(qrClassCode)
      }
    }

    viewModelScope.launch {
      val resolvedClassId: Long
      val resolvedClassName: String
      if (matchedClass != null) {
        resolvedClassId = matchedClass.id
        resolvedClassName = matchedClass.name
      } else {
        resolvedClassId = repository.addClass(
          name = qrClassCode,
          subject = "QR Roster",
          roomOrPeriod = "Scanned",
          colorIndex = state.classes.size,
        )
        resolvedClassName = qrClassCode
      }

      val existingStudent = state.students.firstOrNull {
        it.classId == resolvedClassId && it.rollNumber.equals(rollNumber, ignoreCase = true)
      }
      val resolvedStudentId: Long
      val resolvedStudentName: String
      val newlyAdded: Boolean
      if (existingStudent != null) {
        resolvedStudentId = existingStudent.id
        resolvedStudentName = existingStudent.fullName
        newlyAdded = false
      } else {
        resolvedStudentId = repository.addStudent(
          classId = resolvedClassId,
          fullName = studentName,
          rollNumber = rollNumber,
          guardianContact = "",
        )
        resolvedStudentName = studentName
        newlyAdded = true
      }

      repository.markAttendance(
        classId = resolvedClassId,
        studentId = resolvedStudentId,
        dateEpochDay = dateEpochDay,
        status = AttendanceStatus.PRESENT,
        note = "Marked via QR scan",
      )
      syncStudentFeedIfSignedIn(
        classId = resolvedClassId,
        studentId = resolvedStudentId,
        dateEpochDay = dateEpochDay,
        lastStatus = AttendanceStatus.PRESENT.name,
        lastNote = "Marked via QR scan",
        logMessage = true,
      )
      _notificationAlerts.tryEmit(
        NotificationAlert(
          title = "$resolvedStudentName · PRESENT",
          body = "Checked in via QR scan for $resolvedClassName (Roll $rollNumber).",
        )
      )
      snackbarFlow.value = "$resolvedStudentName marked Present"
      onResult(
        QrScanResult.MarkedPresent(
          studentName = resolvedStudentName,
          className = resolvedClassName,
          rollNumber = rollNumber,
          newlyAdded = newlyAdded,
        )
      )
    }
  }

  fun postTeacherNotice(classId: Long, studentId: Long?, title: String, body: String) {
    if (title.isBlank() || body.isBlank()) return
    viewModelScope.launch {
      repository.postTeacherNotice(classId, studentId, title, body)
      val schoolClass = repository.getClassById(classId)
      val targets = if (studentId != null) {
        listOfNotNull(repository.getStudentById(studentId))
      } else {
        repository.getStudentsForClass(classId)
      }
      if (schoolClass != null && isCloudSignedIn()) {
        val repo = cloudRepo ?: return@launch
        targets.forEach { st ->
          val records = repository.getRecordsForStudent(st.id)
          val latestRec = records.firstOrNull()
          val bd = toBreakdown(records)
          val joinCode = QrCodeUtils.buildParentJoinCode(schoolClass.name, st.rollNumber)
          repo.publishStudentFeed(
            joinCodeRaw = joinCode,
            className = schoolClass.name,
            studentName = st.fullName,
            rollNumber = st.rollNumber,
            lastStatus = latestRec?.status ?: "UNMARKED",
            lastDateEpochDay = latestRec?.dateEpochDay ?: DateUtils.todayEpochDay(),
            lastNote = latestRec?.note.orEmpty(),
            presentCount = bd.present,
            absentCount = bd.absent,
            lateCount = bd.late,
            excusedCount = bd.excused,
            noticeTitle = title.trim(),
            noticeBody = body.trim(),
          )
        }
        val firstJoin = targets.firstOrNull()?.let {
          QrCodeUtils.buildParentJoinCode(schoolClass.name, it.rollNumber)
        }
        repo.logTeacherMessageToCloud(
          className = schoolClass.name,
          studentName = if (studentId != null) targets.firstOrNull()?.fullName else null,
          joinCode = firstJoin,
          title = title.trim(),
          body = body.trim(),
          statusTag = "NOTICE",
        )
      }
      _notificationAlerts.tryEmit(
        NotificationAlert(
          title = title.trim(),
          body = body.trim(),
        )
      )
      snackbarFlow.value = "Notice sent to parents"
    }
  }

  fun syncAllToCloud() {
    val repo = cloudRepo ?: return
    if (!isCloudSignedIn() || _isSyncingCloud.value) return
    viewModelScope.launch {
      _isSyncingCloud.value = true
      var syncedCount = 0
      var firstError: String? = null
      try {
        val snapshot = uiState.value
        val classMap = snapshot.classes.associateBy { it.id }
        snapshot.classes.forEach { cls ->
          val res = repo.syncClassToCloud(
            localClassId = cls.id,
            name = cls.name,
            subject = cls.subject,
            roomOrPeriod = cls.roomOrPeriod,
            colorIndex = cls.colorIndex,
          )
          if (res.isFailure && firstError == null) {
            firstError = res.exceptionOrNull()?.localizedMessage
          }
        }
        snapshot.students.forEach { st ->
          val cls = classMap[st.classId] ?: return@forEach
          val records = repository.getRecordsForStudent(st.id)
          val latestRec = records.firstOrNull()
          val bd = toBreakdown(records)
          val joinCode = QrCodeUtils.buildParentJoinCode(cls.name, st.rollNumber)
          val res = repo.publishStudentFeed(
            joinCodeRaw = joinCode,
            className = cls.name,
            studentName = st.fullName,
            rollNumber = st.rollNumber,
            lastStatus = latestRec?.status ?: "UNMARKED",
            lastDateEpochDay = latestRec?.dateEpochDay ?: DateUtils.todayEpochDay(),
            lastNote = latestRec?.note.orEmpty(),
            presentCount = bd.present,
            absentCount = bd.absent,
            lateCount = bd.late,
            excusedCount = bd.excused,
          )
          if (res.isSuccess) {
            syncedCount += 1
          } else if (firstError == null) {
            firstError = res.exceptionOrNull()?.localizedMessage
          }
        }
        snackbarFlow.value = if (firstError != null && syncedCount == 0) {
          "Cloud sync error: $firstError"
        } else {
          "Synced $syncedCount student profiles to cloud"
        }
      } catch (e: CancellationException) {
        throw e
      } finally {
        _isSyncingCloud.value = false
      }
    }
  }

  fun observeCloudParentFeed(joinCode: String): Flow<SharedStudentFeed?> {
    val repo = cloudRepo ?: return flowOf(null)
    if (!isCloudSignedIn() || joinCode.isBlank()) return flowOf(null)
    return repo.observeSharedStudentFeed(joinCode)
      .catch { e ->
        if (e is CancellationException) throw e
        emit(null)
      }
  }

  private fun isCloudSignedIn(): Boolean =
    cloudRepo != null && Firebase.auth.currentUser != null

  private suspend fun syncClassIfSignedIn(
    classId: Long,
    name: String,
    subject: String,
    roomOrPeriod: String,
    colorIndex: Int,
  ) {
    if (!isCloudSignedIn()) return
    cloudRepo?.syncClassToCloud(classId, name, subject, roomOrPeriod, colorIndex)
  }

  private suspend fun syncStudentFeedIfSignedIn(
    classId: Long,
    studentId: Long,
    dateEpochDay: Long,
    lastStatus: String,
    lastNote: String,
    logMessage: Boolean = false,
  ) {
    if (!isCloudSignedIn()) return
    val repo = cloudRepo ?: return
    val schoolClass = repository.getClassById(classId) ?: return
    val student = repository.getStudentById(studentId) ?: return
    val records = repository.getRecordsForStudent(studentId)
    val bd = toBreakdown(records)
    val joinCode = QrCodeUtils.buildParentJoinCode(schoolClass.name, student.rollNumber)
    repo.publishStudentFeed(
      joinCodeRaw = joinCode,
      className = schoolClass.name,
      studentName = student.fullName,
      rollNumber = student.rollNumber,
      lastStatus = lastStatus,
      lastDateEpochDay = dateEpochDay,
      lastNote = lastNote,
      presentCount = bd.present,
      absentCount = bd.absent,
      lateCount = bd.late,
      excusedCount = bd.excused,
    )
    if (logMessage) {
      val headline = when (lastStatus) {
        AttendanceStatus.PRESENT.name -> "Arrived at School · PRESENT"
        AttendanceStatus.LATE.name -> "Arrived Late · LATE"
        AttendanceStatus.ABSENT.name -> "Marked Absent · ABSENT"
        AttendanceStatus.EXCUSED.name -> "Excused Absence · EXCUSED"
        else -> "Attendance Updated"
      }
      val noteSuffix = if (lastNote.isNotBlank()) " · $lastNote" else ""
      repo.logTeacherMessageToCloud(
        className = schoolClass.name,
        studentName = student.fullName,
        joinCode = joinCode,
        title = headline,
        body = "${student.fullName} (Roll ${student.rollNumber}) in ${schoolClass.name} on ${DateUtils.formatShortDate(dateEpochDay)}$noteSuffix",
        statusTag = lastStatus,
      )
    }
  }

  /**
   * Matches a parent join code such as "8A-001" or a raw QR string
   * "SMARTSCHOOL|8A|001|Student One" to an enrolled student.
   */
  fun findStudentByJoinInput(rawInput: String): StudentEntity? {
    val clean = rawInput.trim()
    if (clean.isEmpty()) return null
    val state = uiState.value
    val classMap = state.classes.associateBy { it.id }

    // 1. Check full QR format SMARTSCHOOL|<CLASS>|<ROLL>|<NAME>
    if (clean.contains("|")) {
      val parts = clean.split("|")
      if (parts.size == 4 && parts[0].trim().uppercase() == "SMARTSCHOOL") {
        val code = QrCodeUtils.normalizeClassCode(parts[1])
        val roll = parts[2].trim()
        return state.students.firstOrNull { st ->
          val cls = classMap[st.classId] ?: return@firstOrNull false
          QrCodeUtils.normalizeClassCode(cls.name) == code &&
            st.rollNumber.equals(roll, ignoreCase = true)
        }
      }
    }

    // 2. Check compact join code e.g. "8A-001", roll number, or exact student full name
    val upper = clean.uppercase().replace(" ", "")
    val exactCodeOrRoll = state.students.firstOrNull { st ->
      val cls = classMap[st.classId] ?: return@firstOrNull false
      val joinCode = QrCodeUtils.buildParentJoinCode(cls.name, st.rollNumber)
      joinCode.equals(upper, ignoreCase = true) ||
        st.rollNumber.equals(upper, ignoreCase = true)
    }
    if (exactCodeOrRoll != null) return exactCodeOrRoll

    val exactName = state.students.firstOrNull { st ->
      st.fullName.trim().equals(clean, ignoreCase = true)
    }
    if (exactName != null) return exactName

    val partialMatches = state.students.filter { st ->
      st.fullName.contains(clean, ignoreCase = true)
    }
    return partialMatches.singleOrNull()
  }

  /**
   * Returns all matching students when a parent types their child's name, roll number, or join code.
   */
  fun findStudentsByNameOrCode(rawInput: String): List<StudentEntity> {
    val clean = rawInput.trim()
    if (clean.isEmpty()) return emptyList()
    val state = uiState.value
    val classMap = state.classes.associateBy { it.id }
    val upper = clean.uppercase().replace(" ", "")
    return state.students.filter { st ->
      val clsName = classMap[st.classId]?.name.orEmpty()
      val joinCode = QrCodeUtils.buildParentJoinCode(clsName, st.rollNumber)
      st.fullName.contains(clean, ignoreCase = true) ||
        st.rollNumber.contains(clean, ignoreCase = true) ||
        joinCode.contains(upper, ignoreCase = true)
    }
  }

  private fun normalizeClassCode(raw: String): String = QrCodeUtils.normalizeClassCode(raw)

  fun buildFilteredCsv(): String {
    val state = uiState.value
    val filteredRecords = filterRecords(
      records = state.records,
      range = state.reportRange,
      classFilterId = state.reportClassFilterId,
      today = state.todayEpochDay,
    )
    return repository.buildCsvReport(state.classes, state.students, filteredRecords)
  }

  fun restoreSampleData() {
    viewModelScope.launch {
      repository.clearAllData()
      repository.seedSampleData()
      reportClassFilterFlow.value = null
      snackbarFlow.value = "Sample classes restored"
    }
  }

  fun clearAllData() {
    viewModelScope.launch {
      repository.clearAllData()
      reportClassFilterFlow.value = null
      snackbarFlow.value = "All local data cleared"
    }
  }

  private fun buildUiState(
    classes: List<SchoolClassEntity>,
    students: List<StudentEntity>,
    records: List<AttendanceRecordEntity>,
    messages: List<TeacherMessageEntity>,
    range: ReportRange,
    classFilterId: Long?,
  ): AttendanceUiState {
    val today = DateUtils.todayEpochDay()
    val classMap = classes.associateBy { it.id }
    val studentsByClass = students.groupBy { it.classId }
    val recordsByClass = records.groupBy { it.classId }
    val recordsByStudent = records.groupBy { it.studentId }
    val recentWeekdays5 = DateUtils.recentWeekdays(5, endEpochDay = today)
    val recentWeekdays7 = DateUtils.recentWeekdays(7, endEpochDay = today)

    val classSummaries = classes.map { schoolClass ->
      val classStudents = studentsByClass[schoolClass.id].orEmpty()
      val classRecords = recordsByClass[schoolClass.id].orEmpty()
      val todayRecords = classRecords.filter { it.dateEpochDay == today }
      val todayBreakdown = toBreakdown(todayRecords)
      val overallBreakdown = toBreakdown(classRecords)
      val isComplete = classStudents.isNotEmpty() && todayBreakdown.total >= classStudents.size
      val sparkline = recentWeekdays5.map { day ->
        val dayRecords = classRecords.filter { it.dateEpochDay == day }
        if (dayRecords.isEmpty()) 0f else toBreakdown(dayRecords).attendanceRate
      }
      ClassSummary(
        schoolClass = schoolClass,
        studentCount = classStudents.size,
        todayBreakdown = todayBreakdown,
        overallBreakdown = overallBreakdown,
        isTodayComplete = isComplete,
        recentRates = sparkline,
      )
    }

    val studentStatsMap = students.associate { student ->
      val sRecords = recordsByStudent[student.id].orEmpty()
      val byDay = sRecords.associateBy { it.dateEpochDay }
      val breakdown = toBreakdown(sRecords)
      val dots = recentWeekdays7.map { day ->
        DayStatusDot(epochDay = day, status = byDay[day]?.statusEnum)
      }
      val isAtRisk = breakdown.effectiveTotal >= 2 && breakdown.attendanceRate < 0.80f
      student.id to StudentStats(
        student = student,
        className = classMap[student.classId]?.name.orEmpty(),
        breakdown = breakdown,
        recentDots = dots,
        isAtRisk = isAtRisk,
      )
    }

    val todayRecordsAll = records.filter { it.dateEpochDay == today }
    val todayTotalBreakdown = toBreakdown(todayRecordsAll)
    val todaySessionsCompleted = classSummaries.count { it.isTodayComplete }
    val globalWatchlist = studentStatsMap.values
      .filter { it.isAtRisk }
      .sortedBy { it.breakdown.attendanceRate }

    // Reports aggregation
    val reportRecords = filterRecords(records, range, classFilterId, today)
    val reportBreakdown = toBreakdown(reportRecords)
    val totalSessions = reportRecords
      .map { it.classId to it.dateEpochDay }
      .distinct()
      .size

    val scopedStudents = if (classFilterId == null) {
      students
    } else {
      students.filter { it.classId == classFilterId }
    }
    val reportRecordsByStudent = reportRecords.groupBy { it.studentId }
    val scopedStats = scopedStudents.mapNotNull { student ->
      val recs = reportRecordsByStudent[student.id].orEmpty()
      if (recs.isEmpty()) return@mapNotNull null
      val breakdown = toBreakdown(recs)
      val byDay = recs.associateBy { it.dateEpochDay }
      StudentStats(
        student = student,
        className = classMap[student.classId]?.name.orEmpty(),
        breakdown = breakdown,
        recentDots = recentWeekdays7.map { day -> DayStatusDot(day, byDay[day]?.statusEnum) },
        isAtRisk = breakdown.effectiveTotal >= 2 && breakdown.attendanceRate < 0.80f,
      )
    }
    val perfectCount = scopedStats.count {
      it.breakdown.effectiveTotal >= 1 && it.breakdown.absent == 0 && it.breakdown.late == 0
    }
    val reportWatchlist = scopedStats
      .filter { it.isAtRisk }
      .sortedBy { it.breakdown.attendanceRate }

    val trendDays = when (range) {
      ReportRange.LAST_7_DAYS -> DateUtils.recentWeekdays(7, today)
      ReportRange.LAST_30_DAYS -> DateUtils.recentWeekdays(10, today)
      ReportRange.ALL_TIME -> {
        val distinctDays = reportRecords.map { it.dateEpochDay }.distinct().sorted()
        if (distinctDays.size > 10) distinctDays.takeLast(10) else distinctDays
      }
    }
    val trendByDay = reportRecords.groupBy { it.dateEpochDay }
    val dailyTrend = trendDays.map { day ->
      DailyTrendPoint(
        epochDay = day,
        shortLabel = if (range == ReportRange.LAST_7_DAYS) {
          DateUtils.formatWeekdayShort(day)
        } else {
          DateUtils.formatShortDate(day)
        },
        breakdown = toBreakdown(trendByDay[day].orEmpty()),
      )
    }

    val reportSummary = ReportSummary(
      range = range,
      selectedClassId = classFilterId,
      breakdown = reportBreakdown,
      totalSessions = totalSessions,
      perfectAttendanceCount = perfectCount,
      watchlist = reportWatchlist,
      dailyTrend = dailyTrend,
    )

    return AttendanceUiState(
      isLoading = false,
      todayEpochDay = today,
      classes = classes,
      students = students,
      records = records,
      messages = messages,
      classSummaries = classSummaries,
      studentStatsMap = studentStatsMap,
      todayTotalBreakdown = todayTotalBreakdown,
      todaySessionsCompleted = todaySessionsCompleted,
      totalStudentsCount = students.size,
      globalWatchlist = globalWatchlist,
      reportRange = range,
      reportClassFilterId = classFilterId,
      reportSummary = reportSummary,
    )
  }

  private fun filterRecords(
    records: List<AttendanceRecordEntity>,
    range: ReportRange,
    classFilterId: Long?,
    today: Long,
  ): List<AttendanceRecordEntity> {
    val minDay = range.daysBack?.let { today - (it - 1) }
    return records.filter { rec ->
      val matchesClass = classFilterId == null || rec.classId == classFilterId
      val matchesRange = minDay == null || rec.dateEpochDay >= minDay
      matchesClass && matchesRange
    }
  }

  private fun toBreakdown(records: List<AttendanceRecordEntity>): StatusBreakdown {
    var present = 0
    var absent = 0
    var late = 0
    var excused = 0
    records.forEach { rec ->
      when (rec.statusEnum) {
        AttendanceStatus.PRESENT -> present += 1
        AttendanceStatus.ABSENT -> absent += 1
        AttendanceStatus.LATE -> late += 1
        AttendanceStatus.EXCUSED -> excused += 1
      }
    }
    return StatusBreakdown(present = present, absent = absent, late = late, excused = excused)
  }

  class Factory(
    private val repository: AttendanceRepository,
    private val cloudRepo: CloudSyncRepository? = null,
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      if (modelClass.isAssignableFrom(AttendanceViewModel::class.java)) {
        return AttendanceViewModel(repository, cloudRepo) as T
      }
      throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
  }
}
