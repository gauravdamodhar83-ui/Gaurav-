package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AttendanceDao {

  // Classes
  @Query("SELECT * FROM school_classes ORDER BY createdAt ASC, name ASC")
  fun observeAllClasses(): Flow<List<SchoolClassEntity>>

  @Query("SELECT COUNT(*) FROM school_classes")
  suspend fun countClasses(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertClass(schoolClass: SchoolClassEntity): Long

  @Update
  suspend fun updateClass(schoolClass: SchoolClassEntity)

  @Query("DELETE FROM school_classes WHERE id = :classId")
  suspend fun deleteClassById(classId: Long)

  // Students
  @Query("SELECT * FROM students ORDER BY rollNumber ASC, fullName ASC")
  fun observeAllStudents(): Flow<List<StudentEntity>>

  @Query("SELECT * FROM students WHERE classId = :classId ORDER BY rollNumber ASC, fullName ASC")
  suspend fun getStudentsForClass(classId: Long): List<StudentEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertStudent(student: StudentEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertStudents(students: List<StudentEntity>): List<Long>

  @Update
  suspend fun updateStudent(student: StudentEntity)

  @Delete
  suspend fun deleteStudent(student: StudentEntity)

  @Query("DELETE FROM students WHERE id = :studentId")
  suspend fun deleteStudentById(studentId: Long)

  // Attendance Records
  @Query("SELECT * FROM attendance_records ORDER BY dateEpochDay DESC, markedAt DESC")
  fun observeAllRecords(): Flow<List<AttendanceRecordEntity>>

  @Query("SELECT * FROM attendance_records WHERE studentId = :studentId AND dateEpochDay = :dateEpochDay LIMIT 1")
  suspend fun getRecord(studentId: Long, dateEpochDay: Long): AttendanceRecordEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertRecord(record: AttendanceRecordEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertRecords(records: List<AttendanceRecordEntity>)

  @Query("DELETE FROM attendance_records WHERE studentId = :studentId AND dateEpochDay = :dateEpochDay")
  suspend fun deleteRecord(studentId: Long, dateEpochDay: Long)

  @Query("DELETE FROM school_classes")
  suspend fun clearAllClasses()

  // Teacher & Parent Alert Messages
  @Query("SELECT * FROM teacher_messages ORDER BY createdAt DESC LIMIT 100")
  fun observeAllMessages(): Flow<List<TeacherMessageEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertMessage(message: TeacherMessageEntity): Long

  @Query("SELECT * FROM school_classes WHERE id = :classId LIMIT 1")
  suspend fun getClassById(classId: Long): SchoolClassEntity?

  @Query("SELECT * FROM students WHERE id = :studentId LIMIT 1")
  suspend fun getStudentById(studentId: Long): StudentEntity?

  @Query("SELECT * FROM attendance_records WHERE studentId = :studentId ORDER BY dateEpochDay DESC")
  suspend fun getRecordsForStudent(studentId: Long): List<AttendanceRecordEntity>
}
