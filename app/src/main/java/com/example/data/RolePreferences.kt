package com.example.data

import android.content.Context

enum class UserRole {
  NONE,
  TEACHER,
  PARENT;

  companion object {
    fun fromNameSafe(raw: String?): UserRole =
      entries.firstOrNull { it.name == raw } ?: NONE
  }
}

class RolePreferences(context: Context) {
  private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  fun getSelectedRole(): UserRole = UserRole.fromNameSafe(prefs.getString(KEY_ROLE, UserRole.NONE.name))

  fun setSelectedRole(role: UserRole) {
    prefs.edit().putString(KEY_ROLE, role.name).apply()
  }

  fun getLinkedStudentId(): Long? {
    val id = prefs.getLong(KEY_LINKED_STUDENT_ID, NO_STUDENT)
    return if (id == NO_STUDENT) null else id
  }

  fun setLinkedStudentId(studentId: Long?) {
    prefs.edit().putLong(KEY_LINKED_STUDENT_ID, studentId ?: NO_STUDENT).apply()
  }

  fun getLinkedJoinCode(): String? =
    prefs.getString(KEY_LINKED_JOIN_CODE, null)?.takeIf { it.isNotBlank() }

  fun setLinkedJoinCode(joinCode: String?) {
    if (joinCode.isNullOrBlank()) {
      prefs.edit().remove(KEY_LINKED_JOIN_CODE).apply()
    } else {
      prefs.edit().putString(KEY_LINKED_JOIN_CODE, joinCode.trim().uppercase()).apply()
    }
  }

  fun getLastSeenEventVersion(joinCode: String): Long =
    prefs.getLong(eventVersionKey(joinCode), 0L)

  fun setLastSeenEventVersion(joinCode: String, version: Long) {
    prefs.edit().putLong(eventVersionKey(joinCode), version).apply()
  }

  fun isNotificationsEnabled(): Boolean = prefs.getBoolean(KEY_NOTIFICATIONS_ENABLED, true)

  fun setNotificationsEnabled(enabled: Boolean) {
    prefs.edit().putBoolean(KEY_NOTIFICATIONS_ENABLED, enabled).apply()
  }

  fun getParentName(): String? =
    prefs.getString(KEY_PARENT_NAME, null)?.takeIf { it.isNotBlank() }

  fun setParentName(name: String?) {
    if (name.isNullOrBlank()) {
      prefs.edit().remove(KEY_PARENT_NAME).apply()
    } else {
      prefs.edit().putString(KEY_PARENT_NAME, name.trim()).apply()
    }
  }

  private fun eventVersionKey(joinCode: String): String =
    "event_ver_${joinCode.trim().uppercase()}"

  private companion object {
    const val PREFS_NAME = "rollcall_role_prefs"
    const val KEY_ROLE = "selected_role"
    const val KEY_LINKED_STUDENT_ID = "linked_student_id"
    const val KEY_LINKED_JOIN_CODE = "linked_join_code"
    const val KEY_NOTIFICATIONS_ENABLED = "notifications_enabled"
    const val KEY_PARENT_NAME = "parent_display_name"
    const val NO_STUDENT = -1L
  }
}
