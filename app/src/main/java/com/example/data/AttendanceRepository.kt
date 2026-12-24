package com.example.data

import kotlinx.coroutines.flow.Flow

class AttendanceRepository(private val dao: AttendanceDao) {

  val classes: Flow<List<SchoolClassEntity>> = dao.observeAllClasses()
  val students: Flow<List<StudentEntity>> = dao.observeAllStudents()
  val records: Flow<List<AttendanceRecordEntity>> = dao.observeAllRecords()
  val messages: Flow<List<TeacherMessageEntity>> = dao.observeAllMessages()

  suspend fun ensureSeededIfEmpty() {
    if (dao.countClasses() == 0) {
      seedSampleData()
    }
  }

  suspend fun seedSampleData() {
    val today = DateUtils.todayEpochDay()
    val historyDays = DateUtils.recentWeekdays(6, endEpochDay = today)
    SampleSeedData.classes.forEachIndexed { classIdx, seed ->
      val classId = dao.insertClass(
        SchoolClassEntity(
          name = seed.name,
          subject = seed.subject,
          roomOrPeriod = seed.roomOrPeriod,
          colorIndex = seed.colorIndex,
        )
      )
      val studentEntities = seed.students.map { (name, roll) ->
        StudentEntity(
          classId = classId,
          fullName = name,
          rollNumber = roll,
          guardianContact = "",
        )
      }
      val studentIds = dao.insertStudents(studentEntities)
      val records = SampleSeedData.buildAttendanceHistory(
        classIndex = classIdx,
        classId = classId,
        studentIds = studentIds,
        days = historyDays,
        today = today,
      )
      if (records.isNotEmpty()) {
        dao.upsertRecords(records)
      }
      dao.insertMessage(
        TeacherMessageEntity(
          classId = classId,
          studentId = null,
          title = "${seed.name} · Welcome Notice",
          body = "Use your child's join code (${QrCodeUtils.buildParentJoinCode(seed.name, seed.students.first().second)}) or scan their QR ID card to receive daily arrival updates.",
          statusTag = "NOTICE",
          createdAt = System.currentTimeMillis() - (classIdx + 1) * 3_600_000L,
        )
      )
      if (classIdx == 0 && studentIds.isNotEmpty()) {
        dao.insertMessage(
          TeacherMessageEntity(
            classId = classId,
            studentId = studentIds.first(),
            title = "Arrived at School · PRESENT",
            body = "${seed.students.first().first} (Roll ${seed.students.first().second}) checked in for ${seed.name}.",
            statusTag = AttendanceStatus.PRESENT.name,
            createdAt = System.currentTimeMillis() - 1_200_000L,
          )
        )
      }
    }
  }

  suspend fun addClass(
    name: String,
    subject: String,
    roomOrPeriod: String,
    colorIndex: Int,
  ): Long = dao.insertClass(
    SchoolClassEntity(
      name = name.trim(),
      subject = subject.trim(),
      roomOrPeriod = roomOrPeriod.trim(),
      colorIndex = colorIndex,
    )
  )

  suspend fun updateClass(schoolClass: SchoolClassEntity) {
    dao.updateClass(
      schoolClass.copy(
        name = schoolClass.name.trim(),
        subject = schoolClass.subject.trim(),
        roomOrPeriod = schoolClass.roomOrPeriod.trim(),
      )
    )
  }

  suspend fun deleteClass(classId: Long) {
    dao.deleteClassById(classId)
  }

  suspend fun addStudent(
    classId: Long,
    fullName: String,
    rollNumber: String,
    guardianContact: String,
  ): Long = dao.insertStudent(
    StudentEntity(
      classId = classId,
      fullName = fullName.trim(),
      rollNumber = rollNumber.trim(),
      guardianContact = guardianContact.trim(),
    )
  )

  suspend fun bulkImportStudents(classId: Long, className: String, rawText: String): Int {
    val existing = dao.getStudentsForClass(classId)
    val prefix = className.filter { it.isLetterOrDigit() }.take(4).uppercase().ifEmpty { "ST" }
    val names = rawText
      .lines()
      .flatMap { it.split(",") }
      .map { it.trim() }
      .filter { it.isNotBlank() }

    if (names.isEmpty()) return 0

    var nextNumber = existing.size + 1
    val toInsert = names.map { name ->
      val roll = "$prefix-${nextNumber.toString().padStart(2, '0')}"
      nextNumber += 1
      StudentEntity(
        classId = classId,
        fullName = name,
        rollNumber = roll,
      )
    }
    dao.insertStudents(toInsert)
    return toInsert.size
  }

  suspend fun updateStudent(student: StudentEntity) {
    dao.updateStudent(
      student.copy(
        fullName = student.fullName.trim(),
        rollNumber = student.rollNumber.trim(),
        guardianContact = student.guardianContact.trim(),
      )
    )
  }

  suspend fun deleteStudent(studentId: Long) {
    dao.deleteStudentById(studentId)
  }

  suspend fun markAttendance(
    classId: Long,
    studentId: Long,
    dateEpochDay: Long,
    status: AttendanceStatus,
    note: String? = null,
  ) {
    val existing = dao.getRecord(studentId, dateEpochDay)
    val updatedNote = note ?: existing?.note.orEmpty()
    val now = System.currentTimeMillis()
    dao.upsertRecord(
      AttendanceRecordEntity(
        id = existing?.id ?: 0L,
        classId = classId,
        studentId = studentId,
        dateEpochDay = dateEpochDay,
        status = status.name,
        note = updatedNote.trim(),
        markedAt = now,
      )
    )
    // Auto-create a parent alert message when status changes or is marked for the first time
    if (existing == null || existing.status != status.name) {
      val student = dao.getStudentById(studentId)
      val schoolClass = dao.getClassById(classId)
      if (student != null && schoolClass != null) {
        val headline = when (status) {
          AttendanceStatus.PRESENT -> "Arrived at School · PRESENT"
          AttendanceStatus.LATE -> "Arrived Late · LATE"
          AttendanceStatus.ABSENT -> "Marked Absent · ABSENT"
          AttendanceStatus.EXCUSED -> "Excused Absence · EXCUSED"
        }
        val viaText = if (updatedNote.isNotBlank()) " · $updatedNote" else ""
        dao.insertMessage(
          TeacherMessageEntity(
            classId = classId,
            studentId = studentId,
            title = headline,
            body = "${student.fullName} (Roll ${student.rollNumber}) in ${schoolClass.name} on ${DateUtils.formatShortDate(dateEpochDay)}$viaText",
            statusTag = status.name,
            createdAt = now,
          )
        )
      }
    }
  }

  suspend fun postTeacherNotice(
    classId: Long,
    studentId: Long?,
    title: String,
    body: String,
  ): Long = dao.insertMessage(
    TeacherMessageEntity(
      classId = classId,
      studentId = studentId,
      title = title.trim(),
      body = body.trim(),
      statusTag = "NOTICE",
      createdAt = System.currentTimeMillis(),
    )
  )

  suspend fun updateAttendanceNote(
    classId: Long,
    studentId: Long,
    dateEpochDay: Long,
    note: String,
  ) {
    val existing = dao.getRecord(studentId, dateEpochDay)
    val status = existing?.status ?: AttendanceStatus.PRESENT.name
    dao.upsertRecord(
      AttendanceRecordEntity(
        id = existing?.id ?: 0L,
        classId = classId,
        studentId = studentId,
        dateEpochDay = dateEpochDay,
        status = status,
        note = note.trim(),
        markedAt = System.currentTimeMillis(),
      )
    )
  }

  suspend fun markAllPresent(classId: Long, dateEpochDay: Long) {
    val students = dao.getStudentsForClass(classId)
    if (students.isEmpty()) return
    val now = System.currentTimeMillis()
    val records = students.map { student ->
      val existing = dao.getRecord(student.id, dateEpochDay)
      AttendanceRecordEntity(
        id = existing?.id ?: 0L,
        classId = classId,
        studentId = student.id,
        dateEpochDay = dateEpochDay,
        status = AttendanceStatus.PRESENT.name,
        note = existing?.note.orEmpty(),
        markedAt = now,
      )
    }
    dao.upsertRecords(records)
  }

  suspend fun clearAllData() {
    dao.clearAllClasses()
  }

  suspend fun getClassById(classId: Long): SchoolClassEntity? = dao.getClassById(classId)

  suspend fun getStudentById(studentId: Long): StudentEntity? = dao.getStudentById(studentId)

  suspend fun getStudentsForClass(classId: Long): List<StudentEntity> = dao.getStudentsForClass(classId)

  suspend fun getRecordsForStudent(studentId: Long): List<AttendanceRecordEntity> =
    dao.getRecordsForStudent(studentId)

  fun buildCsvReport(
    classes: List<SchoolClassEntity>,
    students: List<StudentEntity>,
    records: List<AttendanceRecordEntity>,
  ): String {
    val classMap = classes.associateBy { it.id }
    val studentMap = students.associateBy { it.id }
    val builder = StringBuilder()
    builder.appendLine("Date,Class,Subject,Roll Number,Student Name,Status,Note")
    records
      .sortedWith(compareByDescending<AttendanceRecordEntity> { it.dateEpochDay }.thenBy { it.classId })
      .forEach { rec ->
        val schoolClass = classMap[rec.classId]
        val student = studentMap[rec.studentId]
        if (schoolClass != null && student != null) {
          builder.append(DateUtils.formatCsvDate(rec.dateEpochDay)).append(',')
          builder.append(csvEscape(schoolClass.name)).append(',')
          builder.append(csvEscape(schoolClass.subject)).append(',')
          builder.append(csvEscape(student.rollNumber)).append(',')
          builder.append(csvEscape(student.fullName)).append(',')
          builder.append(rec.statusEnum.label).append(',')
          builder.appendLine(csvEscape(rec.note))
        }
      }
    return builder.toString()
  }

  private fun csvEscape(value: String): String {
    val clean = value.replace("\"", "\"\"")
    return if (clean.contains(',') || clean.contains('"') || clean.contains('\n')) {
      "\"$clean\""
    } else {
      clean
    }
  }
}
