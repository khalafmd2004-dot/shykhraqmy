package com.example.update

import android.content.Context
import com.example.R
import com.example.data.DiwanRepository
import com.example.data.OperationType
import com.example.data.handleFirestoreError
import com.example.model.AppRelease
import com.example.model.Tribe
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Locale

class AppReleaseRepository(
  val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  companion object {
    const val COLLECTION_RELEASES = "app_releases"
    const val DOC_LATEST = "latest"
    private val HEX_64_REGEX = Regex("^[a-fA-F0-9]{64}$")
  }

  private fun requireUserId(): String {
    val uid = auth.currentUser?.uid
    check(!uid.isNullOrBlank()) { "يجب تسجيل الدخول أولاً للتحقق من التحديثات." }
    return uid
  }

  fun observeLatestRelease(uid: String): Flow<AppRelease?> = flow {
    if (uid.isBlank()) {
      emit(null)
      return@flow
    }
    val path = "$COLLECTION_RELEASES/$DOC_LATEST"
    emitAll(
      db.collection(COLLECTION_RELEASES).document(DOC_LATEST)
        .snapshots()
        .map { snapshot ->
          if (snapshot.exists()) {
            snapshot.toObject(AppRelease::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          } else {
            null
          }
        }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.GET, path)
          }
          throw error
        }
    )
  }

  suspend fun fetchLatestRelease(): Result<AppRelease?> {
    val path = "$COLLECTION_RELEASES/$DOC_LATEST"
    return try {
      requireUserId()
      val snap = db.collection(COLLECTION_RELEASES).document(DOC_LATEST).get().await()
      val release = if (snap.exists()) {
        snap.toObject(AppRelease::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
      } else {
        null
      }
      Result.success(release)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.GET, path)
      Result.failure(e)
    }
  }

  fun observeReleaseHistory(uid: String, email: String): Flow<List<AppRelease>> = flow {
    if (uid.isBlank() || !DiwanRepository.isPlatformOwnerEmail(email)) {
      emit(emptyList())
      return@flow
    }
    emitAll(
      db.collection(COLLECTION_RELEASES)
        .snapshots()
        .map { snap ->
          snap.toObjects(AppRelease::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .filter { it.id != DOC_LATEST }
            .sortedByDescending { it.latestVersionCode }
        }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, COLLECTION_RELEASES)
          }
          throw error
        }
    )
  }

  suspend fun publishRelease(
    actorEmail: String,
    actorName: String,
    ownerTribe: Tribe?,
    latestVersionCode: Long,
    latestVersionName: String,
    minSupportedVersionCode: Long,
    apkUrl: String,
    sha256: String,
    expectedSigningSha256: String?,
    fileSizeBytes: Long,
    releaseNotes: String,
    mandatory: Boolean,
  ): Result<Unit> {
    val path = "$COLLECTION_RELEASES/$DOC_LATEST"
    return try {
      val uid = requireUserId()
      val normalizedEmail = actorEmail.trim().lowercase(Locale.ROOT)
      require(DiwanRepository.isPlatformOwnerEmail(normalizedEmail)) {
        "نشر تحديثات التطبيق متاح لحساب مالك المنصة المخوّل فقط."
      }
      require(latestVersionCode >= 1L) { "رقم الإصدار (versionCode) يجب أن يكون 1 أو أكبر." }
      val cleanVersionName = latestVersionName.trim()
      require(cleanVersionName.isNotEmpty() && cleanVersionName.length <= 40) {
        "اسم الإصدار (versionName) مطلوب."
      }
      require(minSupportedVersionCode in 1L..latestVersionCode) {
        "أقل إصدار مدعوم يجب أن يكون بين 1 و $latestVersionCode."
      }
      val cleanUrl = apkUrl.trim()
      require(cleanUrl.startsWith("https://") && cleanUrl.length in 12..1000) {
        "يجب أن يبدأ رابط ملف APK ببروتوكول https:// الآمن."
      }
      val cleanSha = sha256.trim().lowercase(Locale.ROOT)
      require(HEX_64_REGEX.matches(cleanSha)) {
        "تجزئة SHA-256 لملف APK غير صالحة (يجب أن تكون 64 محرفاً سداسياً عشرياً)."
      }
      val cleanSigningSha = expectedSigningSha256?.trim()?.lowercase(Locale.ROOT)?.takeIf { it.isNotEmpty() }
      if (cleanSigningSha != null) {
        require(HEX_64_REGEX.matches(cleanSigningSha)) {
          "بصمة التوقيع (SHA-256) غير صالحة (يجب أن تكون 64 محرفاً سداسياً عشرياً)."
        }
      }
      require(fileSizeBytes >= 0L) { "حجم الملف غير صالح." }
      val cleanNotes = releaseNotes.trim().take(2000)

      val latestRef = db.collection(COLLECTION_RELEASES).document(DOC_LATEST)
      val historyDocId = "v_$latestVersionCode"
      val historyRef = db.collection(COLLECTION_RELEASES).document(historyDocId)

      val latestExists = latestRef.get().await().exists()
      val historyExists = historyRef.get().await().exists()

      val basePayload = mutableMapOf<String, Any?>(
        "latestVersionCode" to latestVersionCode,
        "latestVersionName" to cleanVersionName,
        "minSupportedVersionCode" to minSupportedVersionCode,
        "apkUrl" to cleanUrl,
        "sha256" to cleanSha,
        "expectedSigningSha256" to cleanSigningSha,
        "fileSizeBytes" to fileSizeBytes,
        "releaseNotes" to cleanNotes,
        "mandatory" to mandatory,
        "publishedByUid" to uid,
        "publishedByEmail" to normalizedEmail,
        "updatedAt" to FieldValue.serverTimestamp(),
      ).filterValues { it != null }.toMutableMap()

      val batch = db.batch()
      if (latestExists) {
        batch.update(latestRef, basePayload)
      } else {
        batch.set(latestRef, basePayload + ("createdAt" to FieldValue.serverTimestamp()))
      }

      if (historyExists) {
        batch.update(historyRef, basePayload)
      } else {
        batch.set(historyRef, basePayload + ("createdAt" to FieldValue.serverTimestamp()))
      }

      if (ownerTribe != null && ownerTribe.id.isNotBlank()) {
        val logRef = db.collection("audit_logs").document()
        batch.set(
          logRef,
          mapOf(
            "tribeId" to ownerTribe.id,
            "ownerUid" to ownerTribe.ownerUid,
            "staffUids" to ownerTribe.staffUids,
            "actorUid" to uid,
            "actorName" to actorName.ifBlank { "مالك المنصة" },
            "actionType" to "APP_RELEASE_PUBLISH",
            "entityType" to "APP_RELEASE",
            "entityId" to historyDocId,
            "summary" to "نشر تحديث التطبيق v$cleanVersionName ($latestVersionCode)" +
              if (mandatory) " [إجباري]" else "",
            "newValue" to "SHA256: ${cleanSha.take(12)}... | min:$minSupportedVersionCode",
            "createdAt" to FieldValue.serverTimestamp(),
          )
        )
      }

      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }
}
