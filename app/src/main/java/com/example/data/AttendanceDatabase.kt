package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
  entities = [
    SchoolClassEntity::class,
    StudentEntity::class,
    AttendanceRecordEntity::class,
    TeacherMessageEntity::class,
  ],
  version = 2,
  exportSchema = false,
)
abstract class AttendanceDatabase : RoomDatabase() {
  abstract fun attendanceDao(): AttendanceDao

  companion object {
    private const val DATABASE_NAME = "rollcall_attendance.db"

    @Volatile
    private var INSTANCE: AttendanceDatabase? = null

    fun getInstance(context: Context): AttendanceDatabase =
      INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          AttendanceDatabase::class.java,
          DATABASE_NAME,
        )
          .fallbackToDestructiveMigration(dropAllTables = true)
          .build()
          .also { INSTANCE = it }
      }
  }
}
