package com.example.data

object SampleSeedData {

  data class ClassSeed(
    val name: String,
    val subject: String,
    val roomOrPeriod: String,
    val colorIndex: Int,
    val students: List<Pair<String, String>>,
  )

  val classes: List<ClassSeed> = listOf(
    ClassSeed(
      name = "8th A",
      subject = "Homeroom & Science",
      roomOrPeriod = "Period 1 · Room 204",
      colorIndex = 0,
      students = listOf(
        "Student One" to "001",
        "Aarav Sharma" to "002",
        "Maya Patel" to "003",
        "Liam O'Connor" to "004",
        "Sofia Alvarez" to "005",
        "Noah Kim" to "006",
        "Zoe Brooks" to "007",
        "Ethan Wallace" to "008",
        "Ananya Nair" to "009",
        "Lucas Meyer" to "010",
      ),
    ),
    ClassSeed(
      name = "Grade 10B",
      subject = "Algebra II",
      roomOrPeriod = "Period 3 · Room 118",
      colorIndex = 1,
      students = listOf(
        "Priya Menon" to "10B-01",
        "Daniel Carter" to "10B-02",
        "Hana Sato" to "10B-03",
        "Mateo Rivera" to "10B-04",
        "Amira Hassan" to "10B-05",
        "Oliver Grant" to "10B-06",
        "Isabella Cruz" to "10B-07",
        "Rohan Verma" to "10B-08",
      ),
    ),
    ClassSeed(
      name = "Grade 11A",
      subject = "World Literature",
      roomOrPeriod = "Period 5 · Room 302",
      colorIndex = 2,
      students = listOf(
        "Grace Thompson" to "11A-01",
        "Kabir Joshi" to "11A-02",
        "Freya Lindqvist" to "11A-03",
        "Samuel Adeyemi" to "11A-04",
        "Elena Novak" to "11A-05",
        "Jayden Park" to "11A-06",
      ),
    ),
  )

  fun buildAttendanceHistory(
    classIndex: Int,
    classId: Long,
    studentIds: List<Long>,
    days: List<Long>,
    today: Long,
  ): List<AttendanceRecordEntity> {
    val records = mutableListOf<AttendanceRecordEntity>()
    days.forEachIndexed { dayIdx, epochDay ->
      // Leave today partially unmarked on Grade 10B and unmarked on Grade 11A so teachers
      // can immediately experience taking live roll call right from the Today screen.
      if (epochDay == today && classIndex == 2) return@forEachIndexed

      studentIds.forEachIndexed { studentIdx, studentId ->
        if (epochDay == today && classIndex == 1 && studentIdx >= 3) return@forEachIndexed

        val status = when {
          // Intentionally create two realistic watchlist students (<80%) for insights
          classIndex == 0 && studentIdx == 4 ->
            if (dayIdx % 2 == 0) AttendanceStatus.ABSENT else AttendanceStatus.LATE
          classIndex == 1 && studentIdx == 3 ->
            if (dayIdx == 1 || dayIdx == 3 || dayIdx == 4) AttendanceStatus.ABSENT else AttendanceStatus.PRESENT
          classIndex == 0 && studentIdx == 2 && dayIdx == 2 -> AttendanceStatus.LATE
          classIndex == 0 && studentIdx == 7 && dayIdx == 3 -> AttendanceStatus.EXCUSED
          classIndex == 1 && studentIdx == 6 && dayIdx == 0 -> AttendanceStatus.LATE
          classIndex == 2 && studentIdx == 1 && dayIdx == 1 -> AttendanceStatus.ABSENT
          classIndex == 2 && studentIdx == 4 && dayIdx == 3 -> AttendanceStatus.LATE
          else -> AttendanceStatus.PRESENT
        }
        val note = when {
          classIndex == 0 && studentIdx == 7 && dayIdx == 3 -> "Medical appointment"
          status == AttendanceStatus.LATE && dayIdx == 2 -> "Morning bus delayed"
          status == AttendanceStatus.ABSENT && classIndex == 0 && studentIdx == 4 && dayIdx == 4 ->
            "Parent notified via call"
          else -> ""
        }
        records.add(
          AttendanceRecordEntity(
            classId = classId,
            studentId = studentId,
            dateEpochDay = epochDay,
            status = status.name,
            note = note,
          )
        )
      }
    }
    return records
  }
}
