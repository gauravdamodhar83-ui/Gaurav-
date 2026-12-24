package com.example.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/**
 * API 24-safe date utilities based on integer local epoch days so dates never shift
 * due to hours/minutes/seconds when matching attendance records.
 */
object DateUtils {
  private const val MILLIS_PER_DAY = 86_400_000L

  fun todayEpochDay(): Long {
    val cal = Calendar.getInstance()
    return calendarToEpochDay(cal)
  }

  private fun calendarToEpochDay(cal: Calendar): Long {
    val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
      clear()
      set(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH))
    }
    return utcCal.timeInMillis / MILLIS_PER_DAY
  }

  fun epochDayToCalendar(epochDay: Long): Calendar {
    val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
      timeInMillis = epochDay * MILLIS_PER_DAY
    }
    return Calendar.getInstance().apply {
      clear()
      set(utc.get(Calendar.YEAR), utc.get(Calendar.MONTH), utc.get(Calendar.DAY_OF_MONTH))
    }
  }

  fun epochMillisUtcToEpochDay(millisUtc: Long): Long = millisUtc / MILLIS_PER_DAY

  fun epochDayToUtcMillis(epochDay: Long): Long = epochDay * MILLIS_PER_DAY

  fun formatFullDate(epochDay: Long): String {
    val today = todayEpochDay()
    val cal = epochDayToCalendar(epochDay)
    val pattern = SimpleDateFormat("EEE, MMM d", Locale.getDefault())
    val formatted = pattern.format(cal.time)
    return when (epochDay) {
      today -> "Today · $formatted"
      today - 1 -> "Yesterday · $formatted"
      today + 1 -> "Tomorrow · $formatted"
      else -> formatted
    }
  }

  fun formatShortDate(epochDay: Long): String {
    val cal = epochDayToCalendar(epochDay)
    return SimpleDateFormat("MMM d", Locale.getDefault()).format(cal.time)
  }

  fun formatWeekdayShort(epochDay: Long): String {
    val cal = epochDayToCalendar(epochDay)
    return SimpleDateFormat("EEE", Locale.getDefault()).format(cal.time)
  }

  fun formatCsvDate(epochDay: Long): String {
    val cal = epochDayToCalendar(epochDay)
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
  }

  fun formatTime(timestampMillis: Long): String {
    val cal = Calendar.getInstance().apply { timeInMillis = timestampMillis }
    return SimpleDateFormat("h:mm a", Locale.getDefault()).format(cal.time)
  }

  fun recentEpochDays(count: Int, endEpochDay: Long = todayEpochDay()): List<Long> =
    (count - 1 downTo 0).map { offset -> endEpochDay - offset }

  fun isWeekday(epochDay: Long): Boolean {
    val dow = epochDayToCalendar(epochDay).get(Calendar.DAY_OF_WEEK)
    return dow != Calendar.SATURDAY && dow != Calendar.SUNDAY
  }

  fun recentWeekdays(count: Int, endEpochDay: Long = todayEpochDay()): List<Long> {
    val result = mutableListOf<Long>()
    var cursor = endEpochDay
    while (result.size < count) {
      if (isWeekday(cursor)) {
        result.add(cursor)
      }
      cursor -= 1
    }
    return result.reversed()
  }
}
