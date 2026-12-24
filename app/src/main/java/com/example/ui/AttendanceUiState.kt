package com.example.ui

import com.example.data.AttendanceRecordEntity
import com.example.data.AttendanceStatus
import com.example.data.DateUtils
import com.example.data.ReportRange
import com.example.data.SchoolClassEntity
import com.example.data.StudentEntity
import com.example.data.TeacherMessageEntity

enum class AppTab { TODAY, CLASSES, REPORTS }

sealed interface ActiveRoute {
  data class Tab(val tab: AppTab) : ActiveRoute
  data class RollCall(val classId: Long, val dateEpochDay: Long) : ActiveRoute
  data class ClassDetail(val classId: Long) : ActiveRoute
  data class QrScanner(val classId: Long?, val dateEpochDay: Long) : ActiveRoute
}

sealed interface QrScanResult {
  data class MarkedPresent(
    val studentName: String,
    val className: String,
    val rollNumber: String,
    val newlyAdded: Boolean,
  ) : QrScanResult

  data class Invalid(
    val reason: String,
    val rawValue: String,
  ) : QrScanResult
}

data class StatusBreakdown(
  val present: Int = 0,
  val absent: Int = 0,
  val late: Int = 0,
  val excused: Int = 0,
) {
  val total: Int get() = present + absent + late + excused
  val effectiveTotal: Int get() = present + absent + late
  val attendanceRate: Float
    get() = when {
      effectiveTotal > 0 -> (present + late).toFloat() / effectiveTotal.toFloat()
      excused > 0 -> 1f
      else -> 0f
    }
  val attendancePercent: Int
    get() = (attendanceRate * 100f).toInt().coerceIn(0, 100)
}

data class ClassSummary(
  val schoolClass: SchoolClassEntity,
  val studentCount: Int,
  val todayBreakdown: StatusBreakdown,
  val overallBreakdown: StatusBreakdown,
  val isTodayComplete: Boolean,
  val recentRates: List<Float>,
)

data class DayStatusDot(
  val epochDay: Long,
  val status: AttendanceStatus?,
)

data class StudentStats(
  val student: StudentEntity,
  val className: String,
  val breakdown: StatusBreakdown,
  val recentDots: List<DayStatusDot>,
  val isAtRisk: Boolean,
)

data class DailyTrendPoint(
  val epochDay: Long,
  val shortLabel: String,
  val breakdown: StatusBreakdown,
)

data class ReportSummary(
  val range: ReportRange,
  val selectedClassId: Long?,
  val breakdown: StatusBreakdown,
  val totalSessions: Int,
  val perfectAttendanceCount: Int,
  val watchlist: List<StudentStats>,
  val dailyTrend: List<DailyTrendPoint>,
)

data class AttendanceUiState(
  val isLoading: Boolean = true,
  val todayEpochDay: Long = DateUtils.todayEpochDay(),
  val classes: List<SchoolClassEntity> = emptyList(),
  val students: List<StudentEntity> = emptyList(),
  val records: List<AttendanceRecordEntity> = emptyList(),
  val messages: List<TeacherMessageEntity> = emptyList(),
  val classSummaries: List<ClassSummary> = emptyList(),
  val studentStatsMap: Map<Long, StudentStats> = emptyMap(),
  val todayTotalBreakdown: StatusBreakdown = StatusBreakdown(),
  val todaySessionsCompleted: Int = 0,
  val totalStudentsCount: Int = 0,
  val globalWatchlist: List<StudentStats> = emptyList(),
  val reportRange: ReportRange = ReportRange.LAST_7_DAYS,
  val reportClassFilterId: Long? = null,
  val reportSummary: ReportSummary = ReportSummary(
    range = ReportRange.LAST_7_DAYS,
    selectedClassId = null,
    breakdown = StatusBreakdown(),
    totalSessions = 0,
    perfectAttendanceCount = 0,
    watchlist = emptyList(),
    dailyTrend = emptyList(),
  ),
  val snackbarMessage: String? = null,
)
