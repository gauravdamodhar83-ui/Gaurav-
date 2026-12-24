package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CloudSyncRepository(private val db: FirebaseFirestore) {

  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  private val auth = Firebase.auth

  private fun requireUserId(): String =
    auth.currentUser?.uid
      ?: throw IllegalStateException("Sign in with Google to enable cloud sync.")

  fun sanitizeDocId(raw: String): String =
    raw.trim()
      .uppercase()
      .replace(Regex("[^A-Z0-9_\\-]"), "-")
      .take(120)
      .ifEmpty { "ITEM" }

  suspend fun publishStudentFeed(
    joinCodeRaw: String,
    className: String,
    studentName: String,
    rollNumber: String,
    lastStatus: String,
    lastDateEpochDay: Long,
    lastNote: String,
    presentCount: Int,
    absentCount: Int,
    lateCount: Int,
    excusedCount: Int,
    noticeTitle: String? = null,
    noticeBody: String? = null,
  ): Result<Unit> {
    val joinCode = sanitizeDocId(joinCodeRaw)
    val path = "shared_students/$joinCode"
    return try {
      val uid = requireUserId()
      val effectiveTotal = presentCount + absentCount + lateCount
      val pct = if (effectiveTotal > 0) {
        (((presentCount + lateCount).toFloat() / effectiveTotal.toFloat()) * 100f).toInt().coerceIn(0, 100)
      } else if (excusedCount > 0) {
        100
      } else {
        0
      }
      val docRef = db.collection("shared_students").document(joinCode)
      val existingSnap = docRef.get().await()

      if (existingSnap.exists()) {
        val updateMap = mutableMapOf<String, Any?>(
          "className" to className.take(80),
          "studentName" to studentName.take(100),
          "rollNumber" to rollNumber.take(40),
          "lastStatus" to lastStatus,
          "lastDateEpochDay" to lastDateEpochDay.coerceIn(0L, 100000L),
          "lastNote" to lastNote.take(300),
          "attendancePercent" to pct,
          "presentCount" to presentCount.coerceIn(0, 10000),
          "absentCount" to absentCount.coerceIn(0, 10000),
          "lateCount" to lateCount.coerceIn(0, 10000),
          "excusedCount" to excusedCount.coerceIn(0, 10000),
          "eventVersion" to FieldValue.increment(1L),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        if (!noticeTitle.isNullOrBlank()) {
          updateMap["latestNoticeTitle"] = noticeTitle.take(120)
        }
        if (!noticeBody.isNullOrBlank()) {
          updateMap["latestNoticeBody"] = noticeBody.take(500)
        }
        val cleanMap = updateMap.filterValues { it != null }
        docRef.update(cleanMap).await()
      } else {
        val createMap = mutableMapOf<String, Any?>(
          "teacherUid" to uid,
          "joinCode" to joinCode,
          "className" to className.take(80),
          "studentName" to studentName.take(100),
          "rollNumber" to rollNumber.take(40),
          "lastStatus" to lastStatus,
          "lastDateEpochDay" to lastDateEpochDay.coerceIn(0L, 100000L),
          "lastNote" to lastNote.take(300),
          "attendancePercent" to pct,
          "presentCount" to presentCount.coerceIn(0, 10000),
          "absentCount" to absentCount.coerceIn(0, 10000),
          "lateCount" to lateCount.coerceIn(0, 10000),
          "excusedCount" to excusedCount.coerceIn(0, 10000),
          "eventVersion" to 1L,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        if (!noticeTitle.isNullOrBlank()) {
          createMap["latestNoticeTitle"] = noticeTitle.take(120)
        }
        if (!noticeBody.isNullOrBlank()) {
          createMap["latestNoticeBody"] = noticeBody.take(500)
        }
        val cleanMap = createMap.filterValues { it != null }
        docRef.set(cleanMap).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun logTeacherMessageToCloud(
    className: String,
    studentName: String?,
    joinCode: String?,
    title: String,
    body: String,
    statusTag: String,
  ): Result<Unit> {
    var path = "users/unauthenticated/messages"
    return try {
      val uid = requireUserId()
      val docRef = db.collection("users").document(uid).collection("messages").document()
      path = docRef.path
      val payload = mapOf(
        "userId" to uid,
        "className" to className.take(80),
        "studentName" to studentName?.take(100),
        "joinCode" to joinCode?.take(64),
        "title" to title.take(120),
        "body" to body.take(500),
        "statusTag" to statusTag,
        "createdAt" to FieldValue.serverTimestamp(),
      ).filterValues { it != null }
      docRef.set(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun syncClassToCloud(
    localClassId: Long,
    name: String,
    subject: String,
    roomOrPeriod: String,
    colorIndex: Int,
  ): Result<Unit> {
    val docId = "cls_$localClassId"
    var path = "users/unauthenticated/classes/$docId"
    return try {
      val uid = requireUserId()
      val docRef = db.collection("users").document(uid).collection("classes").document(docId)
      path = docRef.path
      val existing = docRef.get().await()
      if (existing.exists()) {
        docRef.update(
          mapOf(
            "name" to name.take(80),
            "subject" to subject.take(80),
            "roomOrPeriod" to roomOrPeriod.take(80),
            "colorIndex" to colorIndex.coerceIn(0, 10),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      } else {
        docRef.set(
          mapOf(
            "userId" to uid,
            "name" to name.take(80),
            "subject" to subject.take(80),
            "roomOrPeriod" to roomOrPeriod.take(80),
            "colorIndex" to colorIndex.coerceIn(0, 10),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  fun observeSharedStudentFeed(joinCodeRaw: String): Flow<SharedStudentFeed?> {
    val joinCode = sanitizeDocId(joinCodeRaw)
    val path = "shared_students/$joinCode"
    return db.collection("shared_students").document(joinCode)
      .snapshots()
      .map { snapshot ->
        if (!snapshot.exists()) null
        else snapshot.toObject(SharedStudentFeed::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
      }
      .catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser != null) {
          handleFirestoreError(exceptionToLog, OperationType.GET, path)
        }
        throw error
      }
  }
}
