package com.example.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class AttendanceStatus(val shortCode: String, val label: String) {
  PRESENT("P", "Present"),
  ABSENT("A", "Absent"),
  LATE("L", "Late"),
  EXCUSED("E", "Excused");

  companion object {
    fun fromNameSafe(raw: String): AttendanceStatus =
      entries.firstOrNull { it.name == raw } ?: PRESENT
  }
}

enum class ReportRange(val label: String, val daysBack: Int?) {
  LAST_7_DAYS("7 Days", 7),
  LAST_30_DAYS("30 Days", 30),
  ALL_TIME("All Time", null),
}

@Entity(tableName = "school_classes")
data class SchoolClassEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val name: String,
  val subject: String,
  val roomOrPeriod: String,
  val colorIndex: Int = 0,
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "students",
  foreignKeys = [
    ForeignKey(
      entity = SchoolClassEntity::class,
      parentColumns = ["id"],
      childColumns = ["classId"],
      onDelete = ForeignKey.CASCADE,
    )
  ],
  indices = [Index("classId")],
)
data class StudentEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val classId: Long,
  val fullName: String,
  val rollNumber: String,
  val guardianContact: String = "",
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "attendance_records",
  foreignKeys = [
    ForeignKey(
      entity = SchoolClassEntity::class,
      parentColumns = ["id"],
      childColumns = ["classId"],
      onDelete = ForeignKey.CASCADE,
    ),
    ForeignKey(
      entity = StudentEntity::class,
      parentColumns = ["id"],
      childColumns = ["studentId"],
      onDelete = ForeignKey.CASCADE,
    ),
  ],
  indices = [
    Index("classId"),
    Index("studentId"),
    Index(value = ["studentId", "dateEpochDay"], unique = true),
    Index(value = ["classId", "dateEpochDay"]),
  ],
)
data class AttendanceRecordEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val classId: Long,
  val studentId: Long,
  val dateEpochDay: Long,
  val status: String,
  val note: String = "",
  val markedAt: Long = System.currentTimeMillis(),
) {
  val statusEnum: AttendanceStatus
    get() = AttendanceStatus.fromNameSafe(status)
}

@Entity(
  tableName = "teacher_messages",
  foreignKeys = [
    ForeignKey(
      entity = SchoolClassEntity::class,
      parentColumns = ["id"],
      childColumns = ["classId"],
      onDelete = ForeignKey.CASCADE,
    )
  ],
  indices = [Index("classId"), Index("studentId")],
)
data class TeacherMessageEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val classId: Long,
  val studentId: Long? = null,
  val title: String,
  val body: String,
  val statusTag: String = "NOTICE",
  val createdAt: Long = System.currentTimeMillis(),
)
