package com.example.data

import android.content.Context
import com.example.R
import com.example.model.AppSettings
import com.example.model.AuditLog
import com.example.model.Branch
import com.example.model.CaseMember
import com.example.model.CaseStatus
import com.example.model.DiyahCase
import com.example.model.Family
import com.example.model.InviteStatus
import com.example.model.Member
import com.example.model.MemberStatus
import com.example.model.Payment
import com.example.model.PaymentStatus
import com.example.model.PaymentType
import com.example.model.StaffInvite
import com.example.model.Tribe
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.model.UserStatus
import com.example.util.ClanFormatters
import com.example.util.DiyahCaseSafety
import com.example.util.DiyahMath
import com.example.util.FieldPatchHelper
import com.example.util.OptionalFieldPatch
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Locale

class DiwanRepository(
  val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  companion object {
    const val BOOTSTRAPPED_SHEIKH_EMAIL = "khalafkdp@gmail.com"
    const val DEFAULT_TRIBE_ID = "diwan_main"

    fun isPlatformOwnerEmail(email: String?): Boolean =
      email?.trim()?.lowercase(Locale.ROOT) == BOOTSTRAPPED_SHEIKH_EMAIL
  }

  private fun requireUserId(): String {
    val uid = auth.currentUser?.uid
    check(!uid.isNullOrBlank()) { "يجب تسجيل الدخول بحساب Google قبل تنفيذ هذه العملية." }
    return uid
  }

  private fun MutableMap<String, Any>.putOptionalField(
    key: String,
    raw: String?,
    maxLength: Int,
  ) {
    when (val patch = FieldPatchHelper.optionalPatch(raw, maxLength)) {
      is OptionalFieldPatch.SetValue -> this[key] = patch.value
      OptionalFieldPatch.DeleteField -> this[key] = FieldValue.delete()
    }
  }

  private fun <T> Query.safeSnapshots(
    path: String,
    uid: String,
    mapper: (com.google.firebase.firestore.QuerySnapshot) -> List<T>,
  ): Flow<List<T>> = flow {
    emitAll(
      this@safeSnapshots.snapshots()
        .map(mapper)
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  fun observeMyProfile(uid: String): Flow<UserProfile?> = flow {
    if (uid.isBlank()) {
      emit(null)
      return@flow
    }
    val path = "users_profiles/$uid"
    emitAll(
      db.collection("users_profiles").document(uid)
        .snapshots()
        .map { snapshot ->
          if (snapshot.exists()) {
            snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

  fun observeMyPendingInvites(uid: String, email: String): Flow<List<StaffInvite>> {
    val normalized = email.trim().lowercase(Locale.ROOT)
    if (uid.isBlank() || normalized.isBlank()) return flow { emit(emptyList()) }
    return db.collection("invites")
      .whereEqualTo("email", normalized)
      .safeSnapshots("invites", uid) { snap ->
        snap.toObjects(StaffInvite::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          .filter { it.status == InviteStatus.PENDING.name }
      }
  }

  fun observeTribes(uid: String): Flow<List<Tribe>> {
    if (uid.isBlank()) return flow { emit(emptyList()) }
    return db.collection("tribes")
      .whereArrayContains("staffUids", uid)
      .safeSnapshots("tribes", uid) { snap ->
        snap.toObjects(Tribe::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
      }
  }

  fun observeSettings(uid: String): Flow<List<AppSettings>> {
    if (uid.isBlank()) return flow { emit(emptyList()) }
    return db.collection("app_settings")
      .whereArrayContains("staffUids", uid)
      .safeSnapshots("app_settings", uid) { snap ->
        snap.toObjects(AppSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
      }
  }

  fun observeTeamProfiles(ownerUid: String, currentUid: String): Flow<List<UserProfile>> {
    if (ownerUid.isBlank() || currentUid.isBlank()) return flow { emit(emptyList()) }
    return db.collection("users_profiles")
      .whereEqualTo("ownerUid", ownerUid)
      .safeSnapshots("users_profiles", currentUid) { snap ->
        snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
      }
  }

  fun observeTeamInvites(ownerUid: String, currentUid: String): Flow<List<StaffInvite>> {
    if (ownerUid.isBlank() || currentUid.isBlank()) return flow { emit(emptyList()) }
    return db.collection("invites")
      .whereEqualTo("ownerUid", ownerUid)
      .safeSnapshots("invites", currentUid) { snap ->
        snap.toObjects(StaffInvite::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
      }
  }

  fun observePlatformSheikhProfiles(currentUid: String): Flow<List<UserProfile>> {
    if (currentUid.isBlank()) return flow { emit(emptyList()) }
    return db.collection("users_profiles")
      .whereEqualTo("role", UserRole.SHEIKH.name)
      .safeSnapshots("users_profiles", currentUid) { snap ->
        snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
      }
  }

  fun observeBranches(uid: String): Flow<List<Branch>> {
    if (uid.isBlank()) return flow { emit(emptyList()) }
    return db.collection("branches")
      .whereArrayContains("staffUids", uid)
      .safeSnapshots("branches", uid) { snap ->
        snap.toObjects(Branch::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
      }
  }

  fun observeFamilies(uid: String): Flow<List<Family>> {
    if (uid.isBlank()) return flow { emit(emptyList()) }
    return db.collection("families")
      .whereArrayContains("staffUids", uid)
      .safeSnapshots("families", uid) { snap ->
        snap.toObjects(Family::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
      }
  }

  fun observeMembers(uid: String): Flow<List<Member>> {
    if (uid.isBlank()) return flow { emit(emptyList()) }
    return db.collection("members")
      .whereArrayContains("staffUids", uid)
      .safeSnapshots("members", uid) { snap ->
        snap.toObjects(Member::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
      }
  }

  fun observeCases(uid: String): Flow<List<DiyahCase>> {
    if (uid.isBlank()) return flow { emit(emptyList()) }
    return db.collection("cases")
      .whereArrayContains("staffUids", uid)
      .safeSnapshots("cases", uid) { snap ->
        snap.toObjects(DiyahCase::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
      }
  }

  fun observeCaseMembers(uid: String): Flow<List<CaseMember>> {
    if (uid.isBlank()) return flow { emit(emptyList()) }
    return db.collection("case_members")
      .whereArrayContains("staffUids", uid)
      .safeSnapshots("case_members", uid) { snap ->
        snap.toObjects(CaseMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
      }
  }

  fun observePayments(uid: String): Flow<List<Payment>> {
    if (uid.isBlank()) return flow { emit(emptyList()) }
    return db.collection("payments")
      .whereArrayContains("staffUids", uid)
      .safeSnapshots("payments", uid) { snap ->
        snap.toObjects(Payment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
      }
  }

  fun observeAuditLogs(uid: String): Flow<List<AuditLog>> {
    if (uid.isBlank()) return flow { emit(emptyList()) }
    return db.collection("audit_logs")
      .whereArrayContains("staffUids", uid)
      .safeSnapshots("audit_logs", uid) { snap ->
        snap.toObjects(AuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
      }
  }

  // --- Bootstrap & Invite Claiming ---

  private fun mergedStaffUids(existing: Any?, newOwnerUid: String, oldOwnerUid: String?): List<String> {
    val raw = (existing as? List<*>)?.mapNotNull { it as? String }.orEmpty()
    val filtered = if (oldOwnerUid.isNullOrBlank()) raw else raw.filter { it != oldOwnerUid }
    return (listOf(newOwnerUid) + filtered).distinct().take(50)
  }

  suspend fun ensureBootstrappedSheikh(
    email: String,
    displayName: String,
  ): Result<Unit> {
    val path = "users_profiles/${auth.currentUser?.uid ?: ""}"
    return try {
      val uid = requireUserId()
      val user = auth.currentUser
      val resolvedEmail = (
        email.takeIf { it.isNotBlank() }
          ?: user?.email?.takeIf { it.isNotBlank() }
          ?: user?.providerData?.firstOrNull { !it.email.isNullOrBlank() }?.email
          ?: cachedGoogleEmailForUid(uid).takeIf { it.isNotBlank() }
          ?: ""
        ).trim().lowercase(Locale.ROOT)
      require(resolvedEmail == BOOTSTRAPPED_SHEIKH_EMAIL) { "هذا الحساب غير مخوّل لإنشاء حساب الشيخ الأول." }

      val profileRef = db.collection("users_profiles").document(uid)
      val tribeRef = db.collection("tribes").document(DEFAULT_TRIBE_ID)
      val settingsRef = db.collection("app_settings").document(DEFAULT_TRIBE_ID)

      val profileSnap = profileRef.get().await()
      val tribeSnap = tribeRef.get().await()
      val settingsSnap = settingsRef.get().await()

      val profileExists = profileSnap.exists()
      val tribeExists = tribeSnap.exists()
      val settingsExists = settingsSnap.exists()

      val profileNeedsRepair = profileExists && (
        profileSnap.getString("role") != UserRole.SHEIKH.name ||
          profileSnap.getString("status") != UserStatus.ACTIVE.name ||
          profileSnap.getString("ownerUid") != uid ||
          profileSnap.getBoolean("canManageMembers") != true ||
          profileSnap.getBoolean("canManageCases") != true ||
          profileSnap.getBoolean("canRecordPayments") != true ||
          profileSnap.getBoolean("canViewReports") != true
        )

      val existingTribeOwner = if (tribeExists) tribeSnap.getString("ownerUid")?.takeIf { it.isNotBlank() } else null
      val existingSettingsOwner = if (settingsExists) settingsSnap.getString("ownerUid")?.takeIf { it.isNotBlank() } else null
      val oldOwnerUid = listOfNotNull(existingTribeOwner, existingSettingsOwner).firstOrNull { it != uid }

      if (oldOwnerUid == null) {
        // Fresh bootstrap or idempotent self-check
        val batch = db.batch()
        var ops = 0
        if (!profileExists) {
          val safeName = displayName.trim().ifBlank { "الشيخ" }.take(100)
          batch.set(
            profileRef,
            mapOf(
              "uid" to uid,
              "ownerUid" to uid,
              "tribeId" to DEFAULT_TRIBE_ID,
              "email" to resolvedEmail,
              "displayName" to safeName,
              "role" to UserRole.SHEIKH.name,
              "status" to UserStatus.ACTIVE.name,
              "canManageMembers" to true,
              "canManageCases" to true,
              "canRecordPayments" to true,
              "canViewReports" to true,
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          ops++
        } else if (profileNeedsRepair) {
          val safeName = displayName.trim().ifBlank { profileSnap.getString("displayName") ?: "الشيخ" }.take(100)
          batch.update(
            profileRef,
            mapOf(
              "ownerUid" to uid,
              "displayName" to safeName,
              "role" to UserRole.SHEIKH.name,
              "status" to UserStatus.ACTIVE.name,
              "canManageMembers" to true,
              "canManageCases" to true,
              "canRecordPayments" to true,
              "canViewReports" to true,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          ops++
        }
        if (!tribeExists) {
          batch.set(
            tribeRef,
            mapOf(
              "name" to "الديوان العشائري",
              "description" to "الديوان المركزي لإدارة شؤون العشيرة والديات",
              "ownerUid" to uid,
              "staffUids" to listOf(uid),
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          ops++
        }
        if (!settingsExists) {
          val initialStaff = if (tribeExists) {
            mergedStaffUids(tribeSnap.get("staffUids"), uid, null)
          } else {
            listOf(uid)
          }
          batch.set(
            settingsRef,
            mapOf(
              "tribeId" to DEFAULT_TRIBE_ID,
              "ownerUid" to uid,
              "staffUids" to initialStaff,
              "adultAgeThreshold" to 17L,
              "currencyCode" to "IQD",
              "privacyPolicyText" to AppSettings().privacyPolicyText,
              "retentionPolicyDays" to 1825L,
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          ops++
        }
        if (ops > 0) {
          batch.commit().await()
        }
      } else {
        // One-time safe ownership transfer from previous Sheikh account (oldOwnerUid -> uid)
        // Step 1: Create or upgrade new Sheikh profile first so isActiveUser() holds for final audit log
        if (!profileExists) {
          val safeName = displayName.trim().ifBlank { "الشيخ" }.take(100)
          profileRef.set(
            mapOf(
              "uid" to uid,
              "ownerUid" to uid,
              "tribeId" to DEFAULT_TRIBE_ID,
              "email" to resolvedEmail,
              "displayName" to safeName,
              "role" to UserRole.SHEIKH.name,
              "status" to UserStatus.ACTIVE.name,
              "canManageMembers" to true,
              "canManageCases" to true,
              "canRecordPayments" to true,
              "canViewReports" to true,
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          ).await()
        } else if (profileNeedsRepair) {
          val safeName = displayName.trim().ifBlank { profileSnap.getString("displayName") ?: "الشيخ" }.take(100)
          profileRef.update(
            mapOf(
              "ownerUid" to uid,
              "displayName" to safeName,
              "role" to UserRole.SHEIKH.name,
              "status" to UserStatus.ACTIVE.name,
              "canManageMembers" to true,
              "canManageCases" to true,
              "canRecordPayments" to true,
              "canViewReports" to true,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          ).await()
        }

        // Step 2a: Transfer team profiles & demote old Sheikh profile safely
        val oldProfilesSnap = db.collection("users_profiles")
          .whereEqualTo("ownerUid", oldOwnerUid)
          .get()
          .await()
        oldProfilesSnap.documents
          .filter { it.id != uid }
          .chunked(350)
          .forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { doc ->
              val isOldSheikh = doc.getString("role") == UserRole.SHEIKH.name
              if (isOldSheikh) {
                batch.update(
                  doc.reference,
                  mapOf(
                    "ownerUid" to uid,
                    "role" to UserRole.ADMIN_STAFF.name,
                    "status" to UserStatus.SUSPENDED.name,
                    "canManageMembers" to false,
                    "canManageCases" to false,
                    "canRecordPayments" to false,
                    "canViewReports" to false,
                    "updatedAt" to FieldValue.serverTimestamp(),
                  )
                )
              } else {
                batch.update(
                  doc.reference,
                  mapOf(
                    "ownerUid" to uid,
                    "updatedAt" to FieldValue.serverTimestamp(),
                  )
                )
              }
            }
            batch.commit().await()
          }

        // Step 2b: Transfer invites ownership (without altering status/permissions)
        val oldInvitesSnap = db.collection("invites")
          .whereEqualTo("ownerUid", oldOwnerUid)
          .get()
          .await()
        oldInvitesSnap.documents.chunked(350).forEach { chunk ->
          val batch = db.batch()
          chunk.forEach { doc ->
            batch.update(
              doc.reference,
              mapOf(
                "ownerUid" to uid,
                "updatedAt" to FieldValue.serverTimestamp(),
              )
            )
          }
          batch.commit().await()
        }

        // Step 2c: Transfer clan, case, and financial records without deleting any document
        val staffScopedCollections = listOf(
          "branches", "families", "members", "cases", "case_members", "payments"
        )
        for (col in staffScopedCollections) {
          val docsSnap = db.collection(col)
            .whereEqualTo("ownerUid", oldOwnerUid)
            .get()
            .await()
          docsSnap.documents.chunked(350).forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { doc ->
              val nextStaff = mergedStaffUids(doc.get("staffUids"), uid, oldOwnerUid)
              batch.update(
                doc.reference,
                mapOf(
                  "ownerUid" to uid,
                  "staffUids" to nextStaff,
                  "updatedAt" to FieldValue.serverTimestamp(),
                )
              )
            }
            batch.commit().await()
          }
        }

        // Step 2d: Transfer existing audit logs (preserving all historical audit fields immutably)
        val oldAuditSnap = db.collection("audit_logs")
          .whereEqualTo("ownerUid", oldOwnerUid)
          .get()
          .await()
        oldAuditSnap.documents.chunked(350).forEach { chunk ->
          val batch = db.batch()
          chunk.forEach { doc ->
            val nextStaff = mergedStaffUids(doc.get("staffUids"), uid, oldOwnerUid)
            batch.update(
              doc.reference,
              mapOf(
                "ownerUid" to uid,
                "staffUids" to nextStaff,
              )
            )
          }
          batch.commit().await()
        }

        // Step 3: Commit tribe + settings ownership transfer + immutable audit log last (resumable if interrupted earlier)
        val finalBatch = db.batch()
        val finalStaff = mergedStaffUids(
          if (tribeExists) tribeSnap.get("staffUids") else settingsSnap.get("staffUids"),
          uid,
          oldOwnerUid
        )

        if (!tribeExists) {
          finalBatch.set(
            tribeRef,
            mapOf(
              "name" to "الديوان العشائري",
              "description" to "الديوان المركزي لإدارة شؤون العشيرة والديات",
              "ownerUid" to uid,
              "staffUids" to finalStaff,
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
        } else if (existingTribeOwner != uid) {
          finalBatch.update(
            tribeRef,
            mapOf(
              "ownerUid" to uid,
              "staffUids" to mergedStaffUids(tribeSnap.get("staffUids"), uid, oldOwnerUid),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
        }

        if (!settingsExists) {
          finalBatch.set(
            settingsRef,
            mapOf(
              "tribeId" to DEFAULT_TRIBE_ID,
              "ownerUid" to uid,
              "staffUids" to finalStaff,
              "adultAgeThreshold" to 17L,
              "currencyCode" to "IQD",
              "privacyPolicyText" to AppSettings().privacyPolicyText,
              "retentionPolicyDays" to 1825L,
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
        } else if (existingSettingsOwner != uid) {
          finalBatch.update(
            settingsRef,
            mapOf(
              "ownerUid" to uid,
              "staffUids" to mergedStaffUids(settingsSnap.get("staffUids"), uid, oldOwnerUid),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
        }

        appendAuditLogToBatch(
          batch = finalBatch,
          tribeId = DEFAULT_TRIBE_ID,
          ownerUid = uid,
          staffUids = finalStaff,
          actorUid = uid,
          actorName = displayName.trim().ifBlank { "الشيخ" },
          actionType = "SHEIKH_TRANSFER",
          entityType = "SYSTEM",
          entityId = DEFAULT_TRIBE_ID,
          summary = "نقل ملكية الديوان وصلاحيات الشيخ الرئيسي إلى الحساب المعتمد ($resolvedEmail)",
          oldValue = oldOwnerUid,
          newValue = "$uid ($resolvedEmail)",
        )
        finalBatch.commit().await()
      }

      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun claimInvite(invite: StaffInvite, displayName: String): Result<Unit> {
    val path = "users_profiles/${auth.currentUser?.uid ?: ""}"
    return try {
      val uid = requireUserId()
      val normalizedInviteEmail = invite.email.trim().lowercase(Locale.ROOT)
      val batch = db.batch()
      val profileRef = db.collection("users_profiles").document(uid)
      val inviteRef = db.collection("invites").document(invite.id)
      val tribeRef = db.collection("tribes").document(invite.tribeId)
      val settingsRef = db.collection("app_settings").document(invite.tribeId)

      if (invite.roleEnum == UserRole.SHEIKH) {
        require(invite.tribeId.isNotBlank() && invite.tribeId != DEFAULT_TRIBE_ID) {
          "معرّف الديوان في الدعوة غير صالح."
        }
        val tribeName = invite.tribeName.trim().ifBlank { "ديوان ${invite.staffName}" }.take(120)
        val sheikhName = invite.staffName.trim().ifBlank { displayName.trim() }.ifBlank { "الشيخ" }.take(100)
        batch.set(
          tribeRef,
          mapOf(
            "name" to tribeName,
            "description" to "الديوان العشائري — $tribeName".take(500),
            "ownerUid" to uid,
            "staffUids" to listOf(uid),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        batch.set(
          settingsRef,
          mapOf(
            "tribeId" to invite.tribeId,
            "ownerUid" to uid,
            "staffUids" to listOf(uid),
            "adultAgeThreshold" to 17L,
            "currencyCode" to "IQD",
            "privacyPolicyText" to AppSettings().privacyPolicyText,
            "retentionPolicyDays" to 1825L,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        batch.set(
          profileRef,
          mapOf(
            "uid" to uid,
            "ownerUid" to uid,
            "tribeId" to invite.tribeId,
            "email" to normalizedInviteEmail,
            "displayName" to sheikhName,
            "role" to UserRole.SHEIKH.name,
            "status" to UserStatus.ACTIVE.name,
            "canManageMembers" to true,
            "canManageCases" to true,
            "canRecordPayments" to true,
            "canViewReports" to true,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        batch.update(
          inviteRef,
          mapOf(
            "status" to InviteStatus.ACCEPTED.name,
            "acceptedByUid" to uid,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
      } else {
        val safeName = displayName.trim().ifBlank { invite.staffName }.take(100)
        batch.set(
          profileRef,
          mapOf(
            "uid" to uid,
            "ownerUid" to invite.ownerUid,
            "tribeId" to invite.tribeId,
            "email" to normalizedInviteEmail,
            "displayName" to safeName,
            "role" to UserRole.ADMIN_STAFF.name,
            "status" to UserStatus.ACTIVE.name,
            "canManageMembers" to invite.canManageMembers,
            "canManageCases" to invite.canManageCases,
            "canRecordPayments" to invite.canRecordPayments,
            "canViewReports" to invite.canViewReports,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        batch.update(
          inviteRef,
          mapOf(
            "status" to InviteStatus.ACCEPTED.name,
            "acceptedByUid" to uid,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        batch.update(
          tribeRef,
          mapOf(
            "staffUids" to FieldValue.arrayUnion(uid),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        batch.update(
          settingsRef,
          mapOf(
            "staffUids" to FieldValue.arrayUnion(uid),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
      }
      batch.commit().await()
      val acceptedActorName = if (invite.roleEnum == UserRole.SHEIKH) {
        invite.staffName.trim().ifBlank { displayName.trim() }.ifBlank { "الشيخ" }.take(100)
      } else {
        displayName.trim().ifBlank { invite.staffName }.ifBlank { "الإدارة" }.take(100)
      }
      val ownerForLog = if (invite.roleEnum == UserRole.SHEIKH) uid else invite.ownerUid
      val staffForLog = if (invite.roleEnum == UserRole.SHEIKH) listOf(uid) else listOf(invite.ownerUid, uid).distinct()
      runCatching {
        val auditBatch = db.batch()
        appendAuditLogToBatch(
          batch = auditBatch,
          tribeId = invite.tribeId,
          ownerUid = ownerForLog,
          staffUids = staffForLog,
          actorUid = uid,
          actorName = acceptedActorName,
          actionType = "INVITE_ACCEPT",
          entityType = "INVITE",
          entityId = invite.id,
          summary = "قبول دعوة الانضمام وتفعيل الحساب ($normalizedInviteEmail)",
          oldValue = InviteStatus.PENDING.name,
          newValue = "${InviteStatus.ACCEPTED.name} | ${invite.role}",
        )
        auditBatch.commit().await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  private fun appendAuditLogToBatch(
    batch: com.google.firebase.firestore.WriteBatch,
    tribeId: String,
    ownerUid: String,
    staffUids: List<String>,
    actorUid: String,
    actorName: String,
    actionType: String,
    entityType: String,
    entityId: String,
    summary: String,
    oldValue: String? = null,
    newValue: String? = null,
  ) {
    val logRef = db.collection("audit_logs").document()
    val payload = mutableMapOf<String, Any?>(
      "tribeId" to tribeId,
      "ownerUid" to ownerUid,
      "staffUids" to staffUids.distinct().take(50),
      "actorUid" to actorUid,
      "actorName" to actorName.trim().ifBlank { "الإدارة" }.take(120),
      "actionType" to actionType.take(60),
      "entityType" to entityType.take(40),
      "entityId" to entityId.take(128),
      "summary" to summary.take(300),
      "oldValue" to oldValue?.take(1000),
      "newValue" to newValue?.take(1000),
      "createdAt" to FieldValue.serverTimestamp(),
    ).filterValues { it != null } as Map<String, Any>
    batch.set(logRef, payload)
  }

  // --- Tribe Identity ---

  suspend fun updateTribeProfile(
    tribe: Tribe,
    actorName: String,
    newName: String,
    newDescription: String?,
  ): Result<Unit> {
    val path = "tribes/${tribe.id}"
    return try {
      val uid = requireUserId()
      require(tribe.ownerUid == uid) { "تعديل اسم ووصف العشيرة متاح للشيخ مالك الديوان فقط." }
      val trimmedName = newName.trim()
      require(trimmedName.length in 1..120) { "اسم العشيرة أو الديوان يجب أن يكون بين 1 و 120 حرفاً." }
      val cleanDesc = FieldPatchHelper.sanitizeTribeDescription(newDescription)
      val safeActor = actorName.trim().ifBlank { "الشيخ" }.take(120)
      val staffUids = (tribe.staffUids + tribe.ownerUid).distinct().take(50)
      val batch = db.batch()
      batch.update(
        db.collection("tribes").document(tribe.id),
        mapOf(
          "name" to trimmedName,
          "description" to cleanDesc,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      )
      appendAuditLogToBatch(
        batch = batch,
        tribeId = tribe.id,
        ownerUid = tribe.ownerUid,
        staffUids = staffUids,
        actorUid = uid,
        actorName = safeActor,
        actionType = "TRIBE_UPDATE",
        entityType = "TRIBE",
        entityId = tribe.id,
        summary = "تحديث هوية العشيرة والديوان: $trimmedName",
        oldValue = "${tribe.name} | ${tribe.description.ifBlank { "بدون وصف" }}",
        newValue = "$trimmedName | ${cleanDesc.ifBlank { "بدون وصف" }}",
      )
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  // --- Branches & Families ---

  suspend fun addBranch(
    tribe: Tribe,
    actorName: String,
    name: String,
    notes: String?,
  ): Result<Unit> {
    val path = "branches"
    return try {
      val uid = requireUserId()
      val trimmed = name.trim()
      require(trimmed.length in 1..120) { "اسم الفخذ يجب أن يكون بين 1 و 120 حرفاً." }
      val staffUids = (tribe.staffUids + tribe.ownerUid).distinct().take(50)
      val batch = db.batch()
      val docRef = db.collection("branches").document()
      val payload = mapOf(
        "tribeId" to tribe.id,
        "ownerUid" to tribe.ownerUid,
        "staffUids" to staffUids,
        "name" to trimmed,
        "notes" to notes?.trim()?.takeIf { it.isNotEmpty() }?.take(500),
        "demoData" to false,
        "archived" to false,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      ).filterValues { it != null } as Map<String, Any>
      batch.set(docRef, payload)
      appendAuditLogToBatch(
        batch, tribe.id, tribe.ownerUid, staffUids, uid, actorName,
        "BRANCH_ADD", "BRANCH", docRef.id, "إضافة فخذ: $trimmed", newValue = trimmed
      )
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun updateBranch(
    branch: Branch,
    actorName: String,
    newName: String,
    newNotes: String?,
  ): Result<Unit> {
    val path = "branches/${branch.id}"
    return try {
      val uid = requireUserId()
      val trimmed = newName.trim()
      require(trimmed.length in 1..120) { "اسم الفخذ يجب أن يكون بين 1 و 120 حرفاً." }
      val cleanNotes = FieldPatchHelper.normalizeOptional(newNotes, 500)
      val batch = db.batch()
      val docRef = db.collection("branches").document(branch.id)
      val updateMap = mutableMapOf<String, Any>(
        "name" to trimmed,
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      updateMap.putOptionalField("notes", newNotes, 500)
      batch.update(docRef, updateMap)
      appendAuditLogToBatch(
        batch, branch.tribeId, branch.ownerUid, branch.staffUids, uid, actorName,
        "BRANCH_UPDATE", "BRANCH", branch.id, "تعديل بيانات فخذ: $trimmed",
        oldValue = "${branch.name} | ملاحظات: ${branch.notes ?: "لا توجد"}",
        newValue = "$trimmed | ملاحظات: ${cleanNotes ?: "لا توجد"}",
      )
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun setBranchArchived(
    branch: Branch,
    actorName: String,
    archived: Boolean,
  ): Result<Unit> {
    val path = "branches/${branch.id}"
    return try {
      val uid = requireUserId()
      val batch = db.batch()
      batch.update(
        db.collection("branches").document(branch.id),
        mapOf(
          "archived" to archived,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      )
      val action = if (archived) "BRANCH_ARCHIVE" else "BRANCH_RESTORE"
      val label = if (archived) "أرشفة الفخذ" else "استعادة الفخذ"
      appendAuditLogToBatch(
        batch, branch.tribeId, branch.ownerUid, branch.staffUids, uid, actorName,
        action, "BRANCH", branch.id, "$label: ${branch.name}",
        oldValue = if (branch.archived) "مؤرشف" else "نشط",
        newValue = if (archived) "مؤرشف" else "نشط",
      )
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun addFamily(
    tribe: Tribe,
    branch: Branch,
    actorName: String,
    name: String,
    headPhone: String?,
    notes: String?,
  ): Result<Unit> {
    val path = "families"
    return try {
      val uid = requireUserId()
      val trimmed = name.trim()
      require(trimmed.length in 1..120) { "اسم العائلة يجب أن يكون بين 1 و 120 حرفاً." }
      val staffUids = (tribe.staffUids + tribe.ownerUid).distinct().take(50)
      val batch = db.batch()
      val docRef = db.collection("families").document()
      val payload = mapOf(
        "tribeId" to tribe.id,
        "branchId" to branch.id,
        "ownerUid" to tribe.ownerUid,
        "staffUids" to staffUids,
        "name" to trimmed,
        "headPhone" to headPhone?.trim()?.takeIf { it.isNotEmpty() }?.take(30),
        "notes" to notes?.trim()?.takeIf { it.isNotEmpty() }?.take(500),
        "demoData" to false,
        "archived" to false,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      ).filterValues { it != null } as Map<String, Any>
      batch.set(docRef, payload)
      appendAuditLogToBatch(
        batch, tribe.id, tribe.ownerUid, staffUids, uid, actorName,
        "FAMILY_ADD", "FAMILY", docRef.id, "إضافة عائلة: $trimmed (${branch.name})",
        newValue = trimmed
      )
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun updateFamily(
    family: Family,
    newBranchId: String,
    actorName: String,
    newName: String,
    headPhone: String?,
    notes: String?,
  ): Result<Unit> {
    val path = "families/${family.id}"
    return try {
      val uid = requireUserId()
      val trimmed = newName.trim()
      require(trimmed.length in 1..120) { "اسم العائلة يجب أن يكون بين 1 و 120 حرفاً." }
      require(newBranchId.isNotBlank()) { "يجب اختيار الفخذ التابع للعائلة." }
      val cleanPhone = FieldPatchHelper.normalizeOptional(headPhone, 30)
      val cleanNotes = FieldPatchHelper.normalizeOptional(notes, 500)
      val batch = db.batch()
      val docRef = db.collection("families").document(family.id)
      val updateMap = mutableMapOf<String, Any>(
        "branchId" to newBranchId,
        "name" to trimmed,
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      updateMap.putOptionalField("headPhone", headPhone, 30)
      updateMap.putOptionalField("notes", notes, 500)
      batch.update(docRef, updateMap)
      appendAuditLogToBatch(
        batch, family.tribeId, family.ownerUid, family.staffUids, uid, actorName,
        "FAMILY_UPDATE", "FAMILY", family.id, "تعديل بيانات عائلة: $trimmed",
        oldValue = "${family.name} | هاتف: ${family.headPhone ?: "لا يوجد"} | ملاحظات: ${family.notes ?: "لا توجد"}",
        newValue = "$trimmed | هاتف: ${cleanPhone ?: "لا يوجد"} | ملاحظات: ${cleanNotes ?: "لا توجد"}",
      )
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun setFamilyArchived(
    family: Family,
    parentBranch: Branch?,
    actorName: String,
    archived: Boolean,
  ): Result<Unit> {
    val path = "families/${family.id}"
    return try {
      val uid = requireUserId()
      if (!archived) {
        require(parentBranch?.archived != true) {
          "لا يمكن استعادة العائلة لأن الفخذ التابع لها مؤرشف. يرجى استعادة الفخذ أولاً."
        }
      }
      val batch = db.batch()
      batch.update(
        db.collection("families").document(family.id),
        mapOf(
          "archived" to archived,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      )
      val action = if (archived) "FAMILY_ARCHIVE" else "FAMILY_RESTORE"
      val label = if (archived) "أرشفة العائلة" else "استعادة العائلة"
      appendAuditLogToBatch(
        batch, family.tribeId, family.ownerUid, family.staffUids, uid, actorName,
        action, "FAMILY", family.id, "$label: ${family.name}",
        oldValue = if (family.archived) "مؤرشف" else "نشط",
        newValue = if (archived) "مؤرشف" else "نشط",
      )
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  // --- Members ---

  suspend fun addMember(
    tribe: Tribe,
    actorName: String,
    membershipNumber: String,
    fullName: String,
    birthDateMillis: Long,
    primaryPhone: String,
    secondaryPhone: String?,
    branchId: String,
    familyId: String,
    notes: String?,
    consentRecorded: Boolean,
  ): Result<Unit> {
    val path = "members"
    return try {
      val uid = requireUserId()
      val cleanFullName = fullName.trim().replace(Regex("\\s+"), " ").take(120)
      require(cleanFullName.length >= 2) { "الاسم الكامل يجب أن يكون حرفين على الأقل." }
      val cleanPrimaryPhone = primaryPhone.trim()
      require(cleanPrimaryPhone.length <= 30) { "رقم الهاتف الأساسي طويل جداً (الحد الأقصى 30 حرفاً)." }
      require(branchId.isNotBlank() && familyId.isNotBlank()) { "يجب ربط الفرد بفخذ وعائلة." }
      require(consentRecorded) { "يجب تأكيد الموافقة على حفظ البيانات وفق سياسة الخصوصية." }

      val staffUids = (tribe.staffUids + tribe.ownerUid).distinct().take(50)
      val batch = db.batch()
      val docRef = db.collection("members").document()
      val payload = mapOf(
        "tribeId" to tribe.id,
        "branchId" to branchId,
        "familyId" to familyId,
        "ownerUid" to tribe.ownerUid,
        "staffUids" to staffUids,
        "membershipNumber" to membershipNumber.trim().take(40),
        "fullName" to cleanFullName,
        "fatherName" to "-",
        "grandFatherName" to "-",
        "birthDateMillis" to birthDateMillis,
        "primaryPhone" to cleanPrimaryPhone,
        "secondaryPhone" to secondaryPhone?.trim()?.takeIf { it.isNotEmpty() }?.take(30),
        "notes" to notes?.trim()?.takeIf { it.isNotEmpty() }?.take(1000),
        "consentRecorded" to consentRecorded,
        "status" to MemberStatus.ACTIVE.name,
        "demoData" to false,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      ).filterValues { it != null } as Map<String, Any>
      batch.set(docRef, payload)
      appendAuditLogToBatch(
        batch, tribe.id, tribe.ownerUid, staffUids, uid, actorName,
        "MEMBER_ADD", "MEMBER", docRef.id,
        "إضافة فرد جديد: $cleanFullName (${membershipNumber.trim()})",
        newValue = cleanFullName
      )
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun updateMember(
    existingMember: Member,
    actorName: String,
    fullName: String,
    birthDateMillis: Long,
    primaryPhone: String,
    secondaryPhone: String?,
    branchId: String,
    familyId: String,
    notes: String?,
  ): Result<Unit> {
    val path = "members/${existingMember.id}"
    return try {
      val uid = requireUserId()
      val cleanFullName = fullName.trim().replace(Regex("\\s+"), " ").take(120)
      require(cleanFullName.length >= 2) { "الاسم الكامل يجب أن يكون حرفين على الأقل." }
      val cleanPrimaryPhone = primaryPhone.trim()
      require(cleanPrimaryPhone.length <= 30) { "رقم الهاتف الأساسي طويل جداً (الحد الأقصى 30 حرفاً)." }
      require(branchId.isNotBlank() && familyId.isNotBlank()) { "يجب ربط الفرد بفخذ وعائلة." }

      val transferredFamily = existingMember.familyId != familyId || existingMember.branchId != branchId
      val cleanSecondary = FieldPatchHelper.normalizeOptional(secondaryPhone, 30)
      val cleanNotes = FieldPatchHelper.normalizeOptional(notes, 1000)
      val batch = db.batch()
      val docRef = db.collection("members").document(existingMember.id)
      val updateMap = mutableMapOf<String, Any>(
        "branchId" to branchId,
        "familyId" to familyId,
        "fullName" to cleanFullName,
        "fatherName" to "-",
        "grandFatherName" to "-",
        "birthDateMillis" to birthDateMillis,
        "primaryPhone" to cleanPrimaryPhone,
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      updateMap.putOptionalField("secondaryPhone", secondaryPhone, 30)
      updateMap.putOptionalField("notes", notes, 1000)
      batch.update(docRef, updateMap)

      appendAuditLogToBatch(
        batch,
        existingMember.tribeId,
        existingMember.ownerUid,
        existingMember.staffUids,
        uid,
        actorName,
        if (transferredFamily) "MEMBER_TRANSFER" else "MEMBER_UPDATE",
        "MEMBER",
        existingMember.id,
        if (transferredFamily) "نقل/تعديل سجل الفرد: $cleanFullName" else "تعديل بيانات الفرد: $cleanFullName",
        oldValue = "${existingMember.fullLineageName} | ${existingMember.primaryPhone.ifBlank { "لا يوجد" }} | بديل: ${existingMember.secondaryPhone ?: "لا يوجد"}",
        newValue = "$cleanFullName | ${cleanPrimaryPhone.ifBlank { "لا يوجد" }} | بديل: ${cleanSecondary ?: "لا يوجد"} | ملاحظات: ${cleanNotes ?: "لا توجد"}"
      )
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun setMemberStatus(
    member: Member,
    actorName: String,
    newStatus: MemberStatus,
  ): Result<Unit> {
    val path = "members/${member.id}"
    return try {
      val uid = requireUserId()
      val batch = db.batch()
      batch.update(
        db.collection("members").document(member.id),
        mapOf(
          "status" to newStatus.name,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      )
      val action = if (newStatus == MemberStatus.ARCHIVED) "MEMBER_ARCHIVE" else "MEMBER_RESTORE"
      val label = if (newStatus == MemberStatus.ARCHIVED) "أرشفة سجل الفرد" else "استعادة سجل الفرد"
      appendAuditLogToBatch(
        batch, member.tribeId, member.ownerUid, member.staffUids, uid, actorName,
        action, "MEMBER", member.id, "$label: ${member.fullLineageName}",
        oldValue = member.status, newValue = newStatus.name
      )
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  // --- Diyah Cases & Shares ---

  data class MemberShareDraft(
    val member: Member,
    val branchName: String,
    val familyName: String,
    val shareAmount: Long,
  )

  suspend fun createDiyahCase(
    tribe: Tribe,
    actorName: String,
    referenceNumber: String,
    title: String,
    description: String?,
    targetAmount: Long,
    shares: List<MemberShareDraft>,
    selectionSummary: String? = null,
    excludedSummary: String? = null,
  ): Result<String> {
    val path = "cases"
    return try {
      val uid = requireUserId()
      require(title.trim().length in 2..160) { "عنوان القضية يجب أن يكون بين 2 و 160 حرفاً." }
      require(targetAmount > 0L) { "المبلغ المستهدف يجب أن يكون أكبر من صفر." }
      val uniqueShares = shares.distinctBy { it.member.id }
      require(uniqueShares.isNotEmpty()) { "يجب اختيار شخص واحد على الأقل ضمن الدية." }
      require(uniqueShares.all { it.shareAmount >= 0L }) { "قيمة الحصة لا يمكن أن تكون سالبة." }

      val staffUids = (tribe.staffUids + tribe.ownerUid).distinct().take(50)
      val totalShares = uniqueShares.sumOf { it.shareAmount }
      val caseRef = db.collection("cases").document()
      val safeActor = actorName.trim().ifBlank { "الإدارة" }.take(120)

      val casePayload = mapOf(
        "tribeId" to tribe.id,
        "ownerUid" to tribe.ownerUid,
        "staffUids" to staffUids,
        "referenceNumber" to referenceNumber.trim().take(40),
        "title" to title.trim().take(160),
        "description" to description?.trim()?.takeIf { it.isNotEmpty() }?.take(1000),
        "targetAmount" to targetAmount,
        "totalSharesAmount" to totalShares,
        "totalCollectedAmount" to 0L,
        "includedCount" to uniqueShares.size.toLong(),
        "status" to CaseStatus.OPEN.name,
        "demoData" to false,
        "createdByUid" to uid,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      ).filterValues { it != null } as Map<String, Any>

      val firstBatch = db.batch()
      firstBatch.set(caseRef, casePayload)
      val firstChunk = uniqueShares.take(350)
      firstChunk.forEach { draft ->
        val cmRef = db.collection("case_members").document()
        val status = if (draft.shareAmount == 0L) PaymentStatus.COMPLETED.name else PaymentStatus.UNPAID.name
        val cmPayload = mapOf(
          "tribeId" to tribe.id,
          "caseId" to caseRef.id,
          "memberId" to draft.member.id,
          "branchId" to draft.member.branchId,
          "familyId" to draft.member.familyId,
          "ownerUid" to tribe.ownerUid,
          "staffUids" to staffUids,
          "memberName" to draft.member.fullLineageName.take(160),
          "branchName" to draft.branchName.ifBlank { "فخذ" }.take(120),
          "familyName" to draft.familyName.ifBlank { "عائلة" }.take(120),
          "shareAmount" to draft.shareAmount,
          "paidAmount" to 0L,
          "remainingAmount" to draft.shareAmount,
          "paymentStatus" to status,
          "addedByUid" to uid,
          "addedByName" to safeActor,
          "demoData" to false,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        firstBatch.set(cmRef, cmPayload)
      }
      val methodNote = selectionSummary?.takeIf { it.isNotBlank() }?.let { " | طريقة الاختيار: $it" }.orEmpty()
      val excludedNote = excludedSummary?.takeIf { it.isNotBlank() }?.let { " | المستبعدون يدوياً: $it" }.orEmpty()
      appendAuditLogToBatch(
        firstBatch, tribe.id, tribe.ownerUid, staffUids, uid, safeActor,
        "CASE_CREATE", "CASE", caseRef.id,
        "إنشاء دية جديدة: ${title.trim()} (${uniqueShares.size} مشمول، إجمالي الحصص ${ClanFormatters.formatIqd(totalShares)})",
        newValue = "المستهدف: ${ClanFormatters.formatIqd(targetAmount)}$methodNote$excludedNote"
      )
      firstBatch.commit().await()

      if (uniqueShares.size > 350) {
        uniqueShares.drop(350).chunked(400).forEach { chunk ->
          val nextBatch = db.batch()
          chunk.forEach { draft ->
            val cmRef = db.collection("case_members").document()
            val status = if (draft.shareAmount == 0L) PaymentStatus.COMPLETED.name else PaymentStatus.UNPAID.name
            val cmPayload = mapOf(
              "tribeId" to tribe.id,
              "caseId" to caseRef.id,
              "memberId" to draft.member.id,
              "branchId" to draft.member.branchId,
              "familyId" to draft.member.familyId,
              "ownerUid" to tribe.ownerUid,
              "staffUids" to staffUids,
              "memberName" to draft.member.fullLineageName.take(160),
              "branchName" to draft.branchName.ifBlank { "فخذ" }.take(120),
              "familyName" to draft.familyName.ifBlank { "عائلة" }.take(120),
              "shareAmount" to draft.shareAmount,
              "paidAmount" to 0L,
              "remainingAmount" to draft.shareAmount,
              "paymentStatus" to status,
              "addedByUid" to uid,
              "addedByName" to safeActor,
              "demoData" to false,
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
            nextBatch.set(cmRef, cmPayload)
          }
          nextBatch.commit().await()
        }
      }

      Result.success(caseRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun updateCaseStatus(
    diyahCase: DiyahCase,
    actorName: String,
    newStatus: CaseStatus,
  ): Result<Unit> {
    val path = "cases/${diyahCase.id}"
    return try {
      val uid = requireUserId()
      val batch = db.batch()
      batch.update(
        db.collection("cases").document(diyahCase.id),
        mapOf(
          "status" to newStatus.name,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      )
      appendAuditLogToBatch(
        batch, diyahCase.tribeId, diyahCase.ownerUid, diyahCase.staffUids, uid, actorName,
        "CASE_STATUS", "CASE", diyahCase.id,
        "تغيير حالة الدية (${diyahCase.title}) إلى ${newStatus.arabicLabel}",
        oldValue = diyahCase.status, newValue = newStatus.name
      )
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun updateDiyahCase(
    diyahCase: DiyahCase,
    actorName: String,
    newTitle: String,
    newDescription: String?,
    newTargetAmount: Long,
  ): Result<Unit> {
    val path = "cases/${diyahCase.id}"
    return try {
      val uid = requireUserId()
      require(diyahCase.status != CaseStatus.CLOSED.name) { "القضية مغلقة ولا يمكن تعديل بياناتها." }
      val trimmedTitle = newTitle.trim()
      require(trimmedTitle.length in 2..160) { "عنوان القضية يجب أن يكون بين 2 و 160 حرفاً." }
      require(newTargetAmount > 0L) { "المبلغ المستهدف يجب أن يكون أكبر من صفر." }
      val cleanDesc = FieldPatchHelper.normalizeOptional(newDescription, 1000)
      val safeActor = actorName.trim().ifBlank { "الإدارة" }.take(120)

      val batch = db.batch()
      val updateMap = mutableMapOf<String, Any>(
        "title" to trimmedTitle,
        "targetAmount" to newTargetAmount,
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      updateMap.putOptionalField("description", newDescription, 1000)
      batch.update(db.collection("cases").document(diyahCase.id), updateMap)
      appendAuditLogToBatch(
        batch,
        diyahCase.tribeId,
        diyahCase.ownerUid,
        diyahCase.staffUids,
        uid,
        safeActor,
        "CASE_UPDATE",
        "CASE",
        diyahCase.id,
        "تعديل بيانات الدية: $trimmedTitle (${diyahCase.referenceNumber})",
        oldValue = "${diyahCase.title} | المستهدف: ${ClanFormatters.formatIqd(diyahCase.targetAmount)} | الوصف: ${diyahCase.description ?: "لا يوجد"}",
        newValue = "$trimmedTitle | المستهدف: ${ClanFormatters.formatIqd(newTargetAmount)} | الوصف: ${cleanDesc ?: "لا يوجد"}",
      )
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun cancelUncollectedCase(
    diyahCase: DiyahCase,
    actorName: String,
    reason: String,
  ): Result<Unit> {
    val path = "cases/${diyahCase.id}"
    return try {
      val uid = requireUserId()
      require(diyahCase.ownerUid == uid) { "إلغاء وحذف الدية متاح للشيخ مالك الديوان فقط." }
      require(reason.trim().length in 2..500) { "يرجى ذكر سبب إلغاء الدية." }
      val safeActor = actorName.trim().ifBlank { "الشيخ" }.take(120)

      val caseSnap = db.collection("cases").document(diyahCase.id).get().await()
      val freshCase = caseSnap.toObject(DiyahCase::class.java) ?: diyahCase

      val livePayments = db.collection("payments")
        .whereArrayContains("staffUids", uid)
        .get()
        .await()
        .toObjects(Payment::class.java)
        .filter { it.caseId == freshCase.id }

      val liveCaseMembers = db.collection("case_members")
        .whereArrayContains("staffUids", uid)
        .get()
        .await()
        .toObjects(CaseMember::class.java)
        .filter { it.caseId == freshCase.id }

      val eligibility = DiyahCaseSafety.evaluateCancelEligibility(
        diyahCase = freshCase,
        caseMembers = liveCaseMembers,
        payments = livePayments,
        isSheikhOwner = freshCase.ownerUid == uid,
      )
      require(eligibility.canCancel) {
        eligibility.blockingReason ?: "لا يمكن إلغاء هذه الدية لوجود تحصيلات مالية."
      }

      if (liveCaseMembers.isNotEmpty()) {
        liveCaseMembers.chunked(350).forEach { chunk ->
          val batch = db.batch()
          chunk.forEach { cm ->
            batch.delete(db.collection("case_members").document(cm.id))
          }
          batch.commit().await()
        }
      }

      val finalBatch = db.batch()
      finalBatch.delete(db.collection("cases").document(freshCase.id))
      appendAuditLogToBatch(
        batch = finalBatch,
        tribeId = freshCase.tribeId,
        ownerUid = freshCase.ownerUid,
        staffUids = freshCase.staffUids,
        actorUid = uid,
        actorName = safeActor,
        actionType = "CASE_CANCEL",
        entityType = "CASE",
        entityId = freshCase.id,
        summary = "إلغاء الدية غير المحصّلة: ${freshCase.title} (${freshCase.referenceNumber})",
        oldValue = "الحالة: ${freshCase.status} | المستهدف: ${ClanFormatters.formatIqd(freshCase.targetAmount)} | المشمولون: ${liveCaseMembers.size}",
        newValue = "ملغاة (بدون تحصيلات) | السبب: ${reason.trim()}",
      )
      finalBatch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  suspend fun addMembersToCase(
    diyahCase: DiyahCase,
    actorName: String,
    existingCaseMembers: List<CaseMember>,
    newDrafts: List<MemberShareDraft>,
    selectionSummary: String? = null,
  ): Result<Int> {
    val path = "case_members"
    return try {
      val uid = requireUserId()
      require(diyahCase.status != CaseStatus.CLOSED.name) { "القضية مغلقة ولا يمكن تعديل المشمولين فيها." }
      val uniqueDrafts = newDrafts.distinctBy { it.member.id }
      require(uniqueDrafts.isNotEmpty()) { "يرجى اختيار فرد واحد على الأقل لإضافته." }
      require(uniqueDrafts.all { it.shareAmount >= 0L }) { "قيمة الحصة لا يمكن أن تكون سالبة." }

      val safeActor = actorName.trim().ifBlank { "الإدارة" }.take(120)
      val existingByMemberId = existingCaseMembers.associateBy { it.memberId }
      val toAddOrReactivate = uniqueDrafts.filter { draft ->
        val existing = existingByMemberId[draft.member.id]
        existing == null || existing.statusEnum == PaymentStatus.NOT_INCLUDED
      }
      require(toAddOrReactivate.isNotEmpty()) { "جميع الأفراد المختارين مشمولون مسبقاً في هذه الدية." }

      var addedShareDelta = 0L
      var addedCountDelta = 0L
      var reactivatedPaidDelta = 0L
      val namesPreview = toAddOrReactivate.take(5).joinToString("، ") { it.member.fullName }

      toAddOrReactivate.chunked(350).forEachIndexed { chunkIdx, chunk ->
        val batch = db.batch()
        chunk.forEach { draft ->
          val existing = existingByMemberId[draft.member.id]
          if (existing != null && existing.statusEnum == PaymentStatus.NOT_INCLUDED) {
            val share = draft.shareAmount.coerceAtLeast(existing.paidAmount)
            val newRemaining = (share - existing.paidAmount).coerceAtLeast(0L)
            val newStatus = when {
              newRemaining == 0L -> PaymentStatus.COMPLETED.name
              existing.paidAmount > 0L -> PaymentStatus.PARTIAL.name
              else -> PaymentStatus.UNPAID.name
            }
            addedShareDelta += share
            addedCountDelta += 1L
            reactivatedPaidDelta += existing.paidAmount.coerceAtLeast(0L)
            batch.update(
              db.collection("case_members").document(existing.id),
              mapOf(
                "shareAmount" to share,
                "remainingAmount" to newRemaining,
                "paymentStatus" to newStatus,
                "addedByUid" to uid,
                "addedByName" to safeActor,
                "updatedAt" to FieldValue.serverTimestamp(),
              )
            )
          } else {
            val cmRef = db.collection("case_members").document()
            val status = if (draft.shareAmount == 0L) PaymentStatus.COMPLETED.name else PaymentStatus.UNPAID.name
            addedShareDelta += draft.shareAmount
            addedCountDelta += 1L
            batch.set(
              cmRef,
              mapOf(
                "tribeId" to diyahCase.tribeId,
                "caseId" to diyahCase.id,
                "memberId" to draft.member.id,
                "branchId" to draft.member.branchId,
                "familyId" to draft.member.familyId,
                "ownerUid" to diyahCase.ownerUid,
                "staffUids" to diyahCase.staffUids,
                "memberName" to draft.member.fullLineageName.take(160),
                "branchName" to draft.branchName.ifBlank { "فخذ" }.take(120),
                "familyName" to draft.familyName.ifBlank { "عائلة" }.take(120),
                "shareAmount" to draft.shareAmount,
                "paidAmount" to 0L,
                "remainingAmount" to draft.shareAmount,
                "paymentStatus" to status,
                "addedByUid" to uid,
                "addedByName" to safeActor,
                "demoData" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
              )
            )
          }
        }
        if (chunkIdx == 0) {
          val extraMore = if (toAddOrReactivate.size > 5) " وآخرين (${toAddOrReactivate.size})" else ""
          val methodInfo = selectionSummary?.takeIf { it.isNotBlank() }?.let { " | $it" }.orEmpty()
          appendAuditLogToBatch(
            batch, diyahCase.tribeId, diyahCase.ownerUid, diyahCase.staffUids, uid, safeActor,
            "CASE_MEMBER_INCLUDE", "CASE_MEMBER", diyahCase.id,
            "إضافة ${toAddOrReactivate.size} مشمول في ${diyahCase.title}: $namesPreview$extraMore",
            newValue = "الحصص المضافة: ${ClanFormatters.formatIqd(addedShareDelta)}$methodInfo"
          )
        }
        batch.commit().await()
      }

      db.runTransaction { tx ->
        val caseRef = db.collection("cases").document(diyahCase.id)
        val snap = tx.get(caseRef)
        val curShares = snap.getLong("totalSharesAmount") ?: 0L
        val curCollected = snap.getLong("totalCollectedAmount") ?: 0L
        val curCount = snap.getLong("includedCount") ?: 0L
        tx.update(
          caseRef,
          mapOf(
            "totalSharesAmount" to (curShares + addedShareDelta).coerceAtLeast(0L),
            "totalCollectedAmount" to (curCollected + reactivatedPaidDelta).coerceAtLeast(0L),
            "includedCount" to (curCount + addedCountDelta).coerceAtLeast(0L),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
      }.await()

      Result.success(toAddOrReactivate.size)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun excludeMemberFromCase(
    diyahCase: DiyahCase,
    caseMember: CaseMember,
    actorName: String,
    reason: String,
  ): Result<Unit> {
    val path = "case_members/${caseMember.id}"
    return try {
      val uid = requireUserId()
      require(diyahCase.status != CaseStatus.CLOSED.name) { "القضية مغلقة ولا يمكن استبعاد مشمولين منها." }
      require(reason.trim().length in 2..500) { "يرجى ذكر سبب استبعاد الفرد من الدية." }
      val safeActor = actorName.trim().ifBlank { "الإدارة" }.take(120)

      db.runTransaction { tx ->
        val cmRef = db.collection("case_members").document(caseMember.id)
        val caseRef = db.collection("cases").document(diyahCase.id)
        val cmSnap = tx.get(cmRef)
        val caseSnap = tx.get(caseRef)

        val currentStatus = cmSnap.getString("paymentStatus") ?: PaymentStatus.UNPAID.name
        require(currentStatus != PaymentStatus.NOT_INCLUDED.name) { "هذا الفرد غير مشمول في الدية مسبقاً." }

        val currentShare = cmSnap.getLong("shareAmount") ?: 0L
        val currentPaid = cmSnap.getLong("paidAmount") ?: 0L
        val curTotalShares = caseSnap.getLong("totalSharesAmount") ?: 0L
        val curTotalCollected = caseSnap.getLong("totalCollectedAmount") ?: 0L
        val curCount = caseSnap.getLong("includedCount") ?: 0L

        // Preserve any prior paidAmount & payments ledger intact while zeroing share for unpaid exclusions
        val preservedShare = if (currentPaid > 0L) currentPaid else 0L

        tx.update(
          cmRef,
          mapOf(
            "shareAmount" to preservedShare,
            "remainingAmount" to 0L,
            "paymentStatus" to PaymentStatus.NOT_INCLUDED.name,
            "exclusionReason" to reason.trim().take(500),
            "excludedByUid" to uid,
            "excludedByName" to safeActor,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        tx.update(
          caseRef,
          mapOf(
            "totalSharesAmount" to (curTotalShares - currentShare).coerceAtLeast(0L),
            "totalCollectedAmount" to (curTotalCollected - currentPaid).coerceAtLeast(0L),
            "includedCount" to (curCount - 1L).coerceAtLeast(0L),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )

        val logRef = db.collection("audit_logs").document()
        tx.set(
          logRef,
          mapOf(
            "tribeId" to diyahCase.tribeId,
            "ownerUid" to diyahCase.ownerUid,
            "staffUids" to diyahCase.staffUids,
            "actorUid" to uid,
            "actorName" to safeActor,
            "actionType" to "CASE_MEMBER_EXCLUDE",
            "entityType" to "CASE_MEMBER",
            "entityId" to caseMember.id,
            "summary" to "استبعاد ${caseMember.memberName} من ${diyahCase.title}",
            "oldValue" to "$currentStatus | الحصة: ${ClanFormatters.formatIqd(currentShare)}",
            "newValue" to "غير مشمول بالدية | السبب: ${reason.trim()}",
            "createdAt" to FieldValue.serverTimestamp(),
          )
        )
      }.await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun markMemberRefused(
    diyahCase: DiyahCase,
    caseMember: CaseMember,
    actorName: String,
    reason: String,
    notes: String?,
  ): Result<Unit> {
    val path = "case_members/${caseMember.id}"
    return try {
      val uid = requireUserId()
      require(diyahCase.status != CaseStatus.CLOSED.name) { "القضية مغلقة." }
      require(reason.trim().length in 2..500) { "يرجى ذكر سبب الامتناع عن الدفع." }
      val safeActor = actorName.trim().ifBlank { "الإدارة" }.take(120)

      db.runTransaction { tx ->
        val cmRef = db.collection("case_members").document(caseMember.id)
        val cmSnap = tx.get(cmRef)
        val share = cmSnap.getLong("shareAmount") ?: 0L
        val paid = cmSnap.getLong("paidAmount") ?: 0L
        val curStatus = cmSnap.getString("paymentStatus") ?: PaymentStatus.UNPAID.name
        require(curStatus != PaymentStatus.NOT_INCLUDED.name) { "لا يمكن تسجيل امتناع لفرد غير مشمول بالدية." }
        require(curStatus != PaymentStatus.EXEMPTED.name) { "هذا الفرد معفى إدارياً من الدفع." }
        val remaining = (share - paid).coerceAtLeast(0L)
        require(remaining > 0L) { "هذا الفرد مسدد حصته بالكامل ولا توجد عليه ذمة متبقية." }

        val updateMap = mutableMapOf<String, Any>(
          "remainingAmount" to remaining,
          "paymentStatus" to PaymentStatus.REFUSED.name,
          "refusalReason" to reason.trim().take(500),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        updateMap.putOptionalField("refusalNotes", notes, 500)
        tx.update(cmRef, updateMap)

        val logRef = db.collection("audit_logs").document()
        tx.set(
          logRef,
          mapOf(
            "tribeId" to diyahCase.tribeId,
            "ownerUid" to diyahCase.ownerUid,
            "staffUids" to diyahCase.staffUids,
            "actorUid" to uid,
            "actorName" to safeActor,
            "actionType" to "MEMBER_REFUSE",
            "entityType" to "CASE_MEMBER",
            "entityId" to caseMember.id,
            "summary" to "تسجيل امتناع ${caseMember.memberName} عن الدفع في ${diyahCase.title}",
            "oldValue" to curStatus,
            "newValue" to "ممتنع عن الدفع | السبب: ${reason.trim()}",
            "createdAt" to FieldValue.serverTimestamp(),
          )
        )
      }.await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun restoreCaseMember(
    diyahCase: DiyahCase,
    caseMember: CaseMember,
    actorName: String,
    targetShareAmount: Long,
  ): Result<Unit> {
    val path = "case_members/${caseMember.id}"
    return try {
      val uid = requireUserId()
      require(diyahCase.status != CaseStatus.CLOSED.name) { "القضية مغلقة." }
      require(targetShareAmount >= 0L) { "قيمة الحصة يجب أن تكون موجبة أو صفر." }
      require(targetShareAmount >= caseMember.paidAmount) {
        "الحصة لا يمكن أن تقل عن المبلغ المدفوع مسبقاً (${ClanFormatters.formatIqd(caseMember.paidAmount)})."
      }
      val safeActor = actorName.trim().ifBlank { "الإدارة" }.take(120)

      db.runTransaction { tx ->
        val cmRef = db.collection("case_members").document(caseMember.id)
        val caseRef = db.collection("cases").document(diyahCase.id)
        val cmSnap = tx.get(cmRef)
        val caseSnap = tx.get(caseRef)

        val curStatus = cmSnap.getString("paymentStatus") ?: PaymentStatus.UNPAID.name
        val curShare = cmSnap.getLong("shareAmount") ?: 0L
        val curPaid = cmSnap.getLong("paidAmount") ?: 0L
        val curTotalShares = caseSnap.getLong("totalSharesAmount") ?: 0L
        val curTotalCollected = caseSnap.getLong("totalCollectedAmount") ?: 0L
        val curCount = caseSnap.getLong("includedCount") ?: 0L

        val newRemaining = (targetShareAmount - curPaid).coerceAtLeast(0L)
        val newStatus = when {
          newRemaining == 0L -> PaymentStatus.COMPLETED.name
          curPaid > 0L -> PaymentStatus.PARTIAL.name
          else -> PaymentStatus.UNPAID.name
        }

        val wasOutOfCount = curStatus == PaymentStatus.NOT_INCLUDED.name || curStatus == PaymentStatus.EXEMPTED.name
        val shareDelta = if (wasOutOfCount) targetShareAmount else (targetShareAmount - curShare)
        val paidDelta = if (wasOutOfCount) curPaid else 0L
        val countDelta = if (wasOutOfCount) 1L else 0L

        tx.update(
          cmRef,
          mapOf(
            "shareAmount" to targetShareAmount,
            "remainingAmount" to newRemaining,
            "paymentStatus" to newStatus,
            "addedByUid" to uid,
            "addedByName" to safeActor,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        tx.update(
          caseRef,
          mapOf(
            "totalSharesAmount" to (curTotalShares + shareDelta).coerceAtLeast(0L),
            "totalCollectedAmount" to (curTotalCollected + paidDelta).coerceAtLeast(0L),
            "includedCount" to (curCount + countDelta).coerceAtLeast(0L),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )

        val logRef = db.collection("audit_logs").document()
        tx.set(
          logRef,
          mapOf(
            "tribeId" to diyahCase.tribeId,
            "ownerUid" to diyahCase.ownerUid,
            "staffUids" to diyahCase.staffUids,
            "actorUid" to uid,
            "actorName" to safeActor,
            "actionType" to "MEMBER_STATUS_RESTORE",
            "entityType" to "CASE_MEMBER",
            "entityId" to caseMember.id,
            "summary" to "إعادة شمول/تفعيل ${caseMember.memberName} في ${diyahCase.title}",
            "oldValue" to curStatus,
            "newValue" to "$newStatus | الحصة: ${ClanFormatters.formatIqd(targetShareAmount)}",
            "createdAt" to FieldValue.serverTimestamp(),
          )
        )
      }.await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun updateCaseMemberShare(
    diyahCase: DiyahCase,
    caseMember: CaseMember,
    actorName: String,
    newShareAmount: Long,
  ): Result<Unit> {
    val path = "case_members/${caseMember.id}"
    return try {
      val uid = requireUserId()
      require(newShareAmount >= 0L) { "قيمة الحصة يجب أن تكون موجبة أو صفر." }
      require(newShareAmount >= caseMember.paidAmount) {
        "لا يمكن تقليل الحصة لأقل من المبلغ المدفوع مسبقاً (${ClanFormatters.formatIqd(caseMember.paidAmount)})."
      }

      db.runTransaction { tx ->
        val cmRef = db.collection("case_members").document(caseMember.id)
        val caseRef = db.collection("cases").document(diyahCase.id)
        val cmSnap = tx.get(cmRef)
        val caseSnap = tx.get(caseRef)

        val currentShare = cmSnap.getLong("shareAmount") ?: 0L
        val currentPaid = cmSnap.getLong("paidAmount") ?: 0L
        val currentStatus = cmSnap.getString("paymentStatus") ?: PaymentStatus.UNPAID.name
        require(currentStatus != PaymentStatus.NOT_INCLUDED.name && currentStatus != PaymentStatus.EXEMPTED.name) {
          "هذا الفرد مستبعد من حسبة الدية (معفى أو غير مشمول). أعد شموله أولاً لتعديل حصته."
        }
        val currentTotalShares = caseSnap.getLong("totalSharesAmount") ?: 0L

        val newRemaining = (newShareAmount - currentPaid).coerceAtLeast(0L)
        val newStatus = when {
          newRemaining == 0L -> PaymentStatus.COMPLETED.name
          currentStatus == PaymentStatus.REFUSED.name -> PaymentStatus.REFUSED.name
          currentPaid > 0L -> PaymentStatus.PARTIAL.name
          else -> PaymentStatus.UNPAID.name
        }
        val delta = newShareAmount - currentShare

        tx.update(
          cmRef,
          mapOf(
            "shareAmount" to newShareAmount,
            "remainingAmount" to newRemaining,
            "paymentStatus" to newStatus,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        tx.update(
          caseRef,
          mapOf(
            "totalSharesAmount" to (currentTotalShares + delta).coerceAtLeast(0L),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        val logRef = db.collection("audit_logs").document()
        tx.set(
          logRef,
          mapOf(
            "tribeId" to diyahCase.tribeId,
            "ownerUid" to diyahCase.ownerUid,
            "staffUids" to diyahCase.staffUids,
            "actorUid" to uid,
            "actorName" to actorName.ifBlank { "الإدارة" }.take(120),
            "actionType" to "SHARE_UPDATE",
            "entityType" to "CASE_MEMBER",
            "entityId" to caseMember.id,
            "summary" to "تعديل حصة ${caseMember.memberName} في ${diyahCase.title}",
            "oldValue" to ClanFormatters.formatIqd(currentShare),
            "newValue" to ClanFormatters.formatIqd(newShareAmount),
            "createdAt" to FieldValue.serverTimestamp(),
          )
        )
      }.await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun recalculateCasePerHeadShares(
    diyahCase: DiyahCase,
    caseMembers: List<CaseMember>,
    actorName: String,
  ): Result<Int> {
    val path = "cases/${diyahCase.id}"
    return try {
      val uid = requireUserId()
      require(diyahCase.status != CaseStatus.CLOSED.name) { "القضية مغلقة ولا يمكن إعادة توزيع الحصص عليها." }
      require(diyahCase.targetAmount > 0L) { "المبلغ المستهدف يجب أن يكون أكبر من صفر." }
      val safeActor = actorName.trim().ifBlank { "الإدارة" }.take(120)

      val countedMembers = caseMembers
        .filter { it.caseId == diyahCase.id && it.statusEnum.isIncludedInDiyah }
        .sortedWith(compareBy<CaseMember> { it.memberName }.thenBy { it.memberId }.thenBy { it.id })
      require(countedMembers.isNotEmpty()) { "لا يوجد أفراد مشمولون (عدد الرؤوس = 0) لإعادة التوزيع." }

      val distribution = DiyahMath.distributeEqually(
        targetAmount = diyahCase.targetAmount,
        memberIds = countedMembers.map { it.id },
      )
      val conflicting = countedMembers.firstOrNull { cm ->
        val newShare = distribution[cm.id] ?: 0L
        cm.paidAmount > newShare
      }
      require(conflicting == null) {
        "تعذر إعادة التوزيع التلقائي لأن الفرد (${conflicting?.memberName}) دفع مسبقاً (${ClanFormatters.formatIqd(conflicting?.paidAmount ?: 0L)}) وهو أكثر من حصة الفرد الجديدة."
      }

      countedMembers.chunked(350).forEach { chunk ->
        val batch = db.batch()
        chunk.forEach { cm ->
          val newShare = distribution[cm.id] ?: 0L
          val newRemaining = (newShare - cm.paidAmount).coerceAtLeast(0L)
          val newStatus = when {
            newRemaining == 0L -> PaymentStatus.COMPLETED.name
            cm.statusEnum == PaymentStatus.REFUSED -> PaymentStatus.REFUSED.name
            cm.paidAmount > 0L -> PaymentStatus.PARTIAL.name
            else -> PaymentStatus.UNPAID.name
          }
          batch.update(
            db.collection("case_members").document(cm.id),
            mapOf(
              "shareAmount" to newShare,
              "remainingAmount" to newRemaining,
              "paymentStatus" to newStatus,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
        }
        batch.commit().await()
      }

      val totalDistributed = distribution.values.sum()
      val totalCollected = countedMembers.sumOf { it.paidAmount.coerceAtLeast(0L) }
      val caseBatch = db.batch()
      caseBatch.update(
        db.collection("cases").document(diyahCase.id),
        mapOf(
          "totalSharesAmount" to totalDistributed,
          "totalCollectedAmount" to totalCollected,
          "includedCount" to countedMembers.size.toLong(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      )
      appendAuditLogToBatch(
        batch = caseBatch,
        tribeId = diyahCase.tribeId,
        ownerUid = diyahCase.ownerUid,
        staffUids = diyahCase.staffUids,
        actorUid = uid,
        actorName = safeActor,
        actionType = "CASE_SHARE_REDISTRIBUTE",
        entityType = "CASE",
        entityId = diyahCase.id,
        summary = "إعادة توزيع دية (${diyahCase.title}) على رأس الفرد (${countedMembers.size} رأس مشمول)",
        oldValue = "الحصص السابقة: ${ClanFormatters.formatIqd(diyahCase.totalSharesAmount)}",
        newValue = "الحصص الجديدة: ${ClanFormatters.formatIqd(totalDistributed)} | حصة الفرد: ${ClanFormatters.formatIqd(diyahCase.targetAmount / countedMembers.size)}",
      )
      caseBatch.commit().await()
      Result.success(countedMembers.size)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  // --- Payments (Transactional + Reversal + Exemption) ---

  suspend fun recordPayment(
    diyahCase: DiyahCase,
    caseMember: CaseMember,
    actorName: String,
    amount: Long,
    paymentDateMillis: Long,
    receiverName: String,
    receiptNumber: String?,
    notes: String?,
  ): Result<Unit> {
    val path = "payments"
    return try {
      val uid = requireUserId()
      require(amount > 0L) { "يجب أن يكون مبلغ الدفعة أكبر من صفر." }
      require(receiverName.trim().length in 1..120) { "يرجى إدخال اسم مستلم المبلغ." }
      require(diyahCase.status != CaseStatus.CLOSED.name) { "القضية مغلقة ولا يمكن تسجيل دفعات جديدة عليها." }

      db.runTransaction { tx ->
        val cmRef = db.collection("case_members").document(caseMember.id)
        val caseRef = db.collection("cases").document(diyahCase.id)
        val cmSnap = tx.get(cmRef)
        val caseSnap = tx.get(caseRef)

        val share = cmSnap.getLong("shareAmount") ?: 0L
        val currentPaid = cmSnap.getLong("paidAmount") ?: 0L
        val status = cmSnap.getString("paymentStatus") ?: PaymentStatus.UNPAID.name
        require(status != PaymentStatus.EXEMPTED.name) { "هذا الفرد معفى إدارياً من هذه الدية." }
        require(status != PaymentStatus.NOT_INCLUDED.name) { "هذا الفرد غير مشمول بهذه الدية." }
        require(currentPaid + amount <= share) {
          "مجموع المدفوعات (${ClanFormatters.formatIqd(currentPaid + amount)}) يتجاوز الحصة المستحقة (${ClanFormatters.formatIqd(share)})."
        }

        val newPaid = currentPaid + amount
        val newRemaining = share - newPaid
        val newStatus = if (newRemaining == 0L) PaymentStatus.COMPLETED.name else PaymentStatus.PARTIAL.name
        val currentCollected = caseSnap.getLong("totalCollectedAmount") ?: 0L

        tx.update(
          cmRef,
          mapOf(
            "paidAmount" to newPaid,
            "remainingAmount" to newRemaining,
            "paymentStatus" to newStatus,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        tx.update(
          caseRef,
          mapOf(
            "totalCollectedAmount" to currentCollected + amount,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )

        val paymentRef = db.collection("payments").document()
        val paymentPayload = mapOf(
          "tribeId" to diyahCase.tribeId,
          "caseId" to diyahCase.id,
          "caseMemberId" to caseMember.id,
          "memberId" to caseMember.memberId,
          "ownerUid" to diyahCase.ownerUid,
          "staffUids" to diyahCase.staffUids,
          "memberName" to caseMember.memberName.take(160),
          "caseTitle" to diyahCase.title.take(160),
          "amount" to amount,
          "paymentType" to PaymentType.PAYMENT.name,
          "paymentDateMillis" to paymentDateMillis,
          "receiverName" to receiverName.trim().take(120),
          "receiptNumber" to receiptNumber?.trim()?.takeIf { it.isNotEmpty() }?.take(60),
          "notes" to notes?.trim()?.takeIf { it.isNotEmpty() }?.take(500),
          "recordedByUid" to uid,
          "recordedByName" to actorName.ifBlank { "الإدارة" }.take(120),
          "demoData" to false,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null } as Map<String, Any>
        tx.set(paymentRef, paymentPayload)

        val logRef = db.collection("audit_logs").document()
        tx.set(
          logRef,
          mapOf(
            "tribeId" to diyahCase.tribeId,
            "ownerUid" to diyahCase.ownerUid,
            "staffUids" to diyahCase.staffUids,
            "actorUid" to uid,
            "actorName" to actorName.ifBlank { "الإدارة" }.take(120),
            "actionType" to "PAYMENT_RECORD",
            "entityType" to "PAYMENT",
            "entityId" to paymentRef.id,
            "summary" to "تسجيل دفعة ${ClanFormatters.formatIqd(amount)} من ${caseMember.memberName} (${diyahCase.title})",
            "oldValue" to "المدفوع: ${ClanFormatters.formatIqd(currentPaid)}",
            "newValue" to "المدفوع: ${ClanFormatters.formatIqd(newPaid)}",
            "createdAt" to FieldValue.serverTimestamp(),
          )
        )
      }.await()

      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun reversePayment(
    diyahCase: DiyahCase,
    caseMember: CaseMember,
    originalPayment: Payment,
    actorName: String,
    reason: String,
  ): Result<Unit> {
    val path = "payments/${originalPayment.id}"
    return try {
      val uid = requireUserId()
      require(originalPayment.paymentType == PaymentType.PAYMENT.name && originalPayment.amount > 0L) {
        "لا يمكن عكس حركة عكسية سابقة."
      }
      require(reason.trim().isNotEmpty()) { "يرجى ذكر سبب التصحيح أو العكس." }

      db.runTransaction { tx ->
        val cmRef = db.collection("case_members").document(caseMember.id)
        val caseRef = db.collection("cases").document(diyahCase.id)
        val cmSnap = tx.get(cmRef)
        val caseSnap = tx.get(caseRef)

        val share = cmSnap.getLong("shareAmount") ?: 0L
        val currentPaid = cmSnap.getLong("paidAmount") ?: 0L
        val status = cmSnap.getString("paymentStatus") ?: PaymentStatus.UNPAID.name
        require(currentPaid >= originalPayment.amount) {
          "الرصيد المدفوع الحالي أقل من مبلغ الدفعة المراد عكسها."
        }

        val reversalAmount = -originalPayment.amount
        val newPaid = (currentPaid + reversalAmount).coerceAtLeast(0L)
        val keepZeroRemaining = status == PaymentStatus.EXEMPTED.name || status == PaymentStatus.NOT_INCLUDED.name
        val newRemaining = if (keepZeroRemaining) 0L else (share - newPaid)
        val newStatus = when {
          status == PaymentStatus.EXEMPTED.name -> PaymentStatus.EXEMPTED.name
          status == PaymentStatus.NOT_INCLUDED.name -> PaymentStatus.NOT_INCLUDED.name
          newPaid == 0L -> PaymentStatus.UNPAID.name
          newRemaining == 0L -> PaymentStatus.COMPLETED.name
          else -> PaymentStatus.PARTIAL.name
        }
        val currentCollected = caseSnap.getLong("totalCollectedAmount") ?: 0L

        tx.update(
          cmRef,
          mapOf(
            "paidAmount" to newPaid,
            "remainingAmount" to newRemaining,
            "paymentStatus" to newStatus,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        tx.update(
          caseRef,
          mapOf(
            "totalCollectedAmount" to (currentCollected + reversalAmount).coerceAtLeast(0L),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )

        val revRef = db.collection("payments").document()
        tx.set(
          revRef,
          mapOf(
            "tribeId" to diyahCase.tribeId,
            "caseId" to diyahCase.id,
            "caseMemberId" to caseMember.id,
            "memberId" to caseMember.memberId,
            "ownerUid" to diyahCase.ownerUid,
            "staffUids" to diyahCase.staffUids,
            "memberName" to caseMember.memberName.take(160),
            "caseTitle" to diyahCase.title.take(160),
            "amount" to reversalAmount,
            "paymentType" to PaymentType.REVERSAL.name,
            "reversedPaymentId" to originalPayment.id,
            "paymentDateMillis" to System.currentTimeMillis(),
            "receiverName" to actorName.ifBlank { "الإدارة" }.take(120),
            "notes" to reason.trim().take(500),
            "recordedByUid" to uid,
            "recordedByName" to actorName.ifBlank { "الإدارة" }.take(120),
            "demoData" to false,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )

        val logRef = db.collection("audit_logs").document()
        tx.set(
          logRef,
          mapOf(
            "tribeId" to diyahCase.tribeId,
            "ownerUid" to diyahCase.ownerUid,
            "staffUids" to diyahCase.staffUids,
            "actorUid" to uid,
            "actorName" to actorName.ifBlank { "الإدارة" }.take(120),
            "actionType" to "PAYMENT_REVERSE",
            "entityType" to "PAYMENT",
            "entityId" to revRef.id,
            "summary" to "عكس دفعة ${ClanFormatters.formatIqd(originalPayment.amount)} لـ ${caseMember.memberName}",
            "oldValue" to "المدفوع: ${ClanFormatters.formatIqd(currentPaid)}",
            "newValue" to "المدفوع: ${ClanFormatters.formatIqd(newPaid)} | السبب: ${reason.trim()}",
            "createdAt" to FieldValue.serverTimestamp(),
          )
        )
      }.await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun exemptCaseMember(
    diyahCase: DiyahCase,
    caseMember: CaseMember,
    actorName: String,
    reason: String,
    approvedBy: String? = null,
  ): Result<Unit> {
    val path = "case_members/${caseMember.id}"
    return try {
      val uid = requireUserId()
      require(diyahCase.status != CaseStatus.CLOSED.name) { "القضية مغلقة ولا يمكن تعديل الإعفاء فيها." }
      require(reason.trim().length in 2..500) { "يرجى توثيق سبب الإعفاء الإداري." }
      val safeActor = actorName.trim().ifBlank { "الإدارة" }.take(120)
      val safeApprover = approvedBy?.trim()?.takeIf { it.isNotEmpty() }?.take(120) ?: safeActor

      db.runTransaction { tx ->
        val cmRef = db.collection("case_members").document(caseMember.id)
        val caseRef = db.collection("cases").document(diyahCase.id)
        val cmSnap = tx.get(cmRef)
        val caseSnap = tx.get(caseRef)

        val currentStatus = cmSnap.getString("paymentStatus") ?: PaymentStatus.UNPAID.name
        require(currentStatus != PaymentStatus.EXEMPTED.name) { "هذا الفرد معفى مسبقاً." }
        require(currentStatus != PaymentStatus.NOT_INCLUDED.name) { "هذا الفرد غير مشمول بالدية مسبقاً." }

        val currentShare = cmSnap.getLong("shareAmount") ?: 0L
        val currentPaid = cmSnap.getLong("paidAmount") ?: 0L
        val curTotalShares = caseSnap.getLong("totalSharesAmount") ?: 0L
        val curTotalCollected = caseSnap.getLong("totalCollectedAmount") ?: 0L
        val curCount = caseSnap.getLong("includedCount") ?: 0L

        tx.update(
          cmRef,
          mapOf(
            "remainingAmount" to 0L,
            "paymentStatus" to PaymentStatus.EXEMPTED.name,
            "exemptionReason" to reason.trim().take(500),
            "exemptionApprovedBy" to safeApprover,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        tx.update(
          caseRef,
          mapOf(
            "totalSharesAmount" to (curTotalShares - currentShare).coerceAtLeast(0L),
            "totalCollectedAmount" to (curTotalCollected - currentPaid).coerceAtLeast(0L),
            "includedCount" to (curCount - 1L).coerceAtLeast(0L),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )

        val logRef = db.collection("audit_logs").document()
        tx.set(
          logRef,
          mapOf(
            "tribeId" to diyahCase.tribeId,
            "ownerUid" to diyahCase.ownerUid,
            "staffUids" to diyahCase.staffUids,
            "actorUid" to uid,
            "actorName" to safeActor,
            "actionType" to "MEMBER_EXEMPT",
            "entityType" to "CASE_MEMBER",
            "entityId" to caseMember.id,
            "summary" to "إعفاء ${caseMember.memberName} من ${diyahCase.title}",
            "oldValue" to "$currentStatus | الحصة: ${ClanFormatters.formatIqd(currentShare)}",
            "newValue" to "EXEMPTED: ${reason.trim()} (اعتماد: $safeApprover)",
            "createdAt" to FieldValue.serverTimestamp(),
          )
        )
      }.await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  // --- Settings & Team Management ---

  suspend fun updateSettings(
    settings: AppSettings,
    actorName: String,
    adultAgeThreshold: Long,
    privacyPolicyText: String,
    retentionPolicyDays: Long,
  ): Result<Unit> {
    val path = "app_settings/${settings.id}"
    return try {
      val uid = requireUserId()
      require(adultAgeThreshold in 10L..30L) { "سن البلوغ الإداري يجب أن يكون بين 10 و 30 عاماً." }
      require(retentionPolicyDays in 30L..3650L) { "فترة الاحتفاظ يجب أن تكون بين 30 و 3650 يوماً." }
      val batch = db.batch()
      batch.update(
        db.collection("app_settings").document(settings.id),
        mapOf(
          "adultAgeThreshold" to adultAgeThreshold,
          "privacyPolicyText" to privacyPolicyText.trim().take(2000),
          "retentionPolicyDays" to retentionPolicyDays,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      )
      appendAuditLogToBatch(
        batch, settings.tribeId, settings.ownerUid, settings.staffUids, uid, actorName,
        "SETTINGS_UPDATE", "SETTINGS", settings.id,
        "تحديث إعدادات الديوان (سن البلوغ: $adultAgeThreshold، الاحتفاظ: $retentionPolicyDays يوماً)",
        oldValue = "البلوغ: ${settings.adultAgeThreshold} | الاحتفاظ: ${settings.retentionPolicyDays}",
        newValue = "البلوغ: $adultAgeThreshold | الاحتفاظ: $retentionPolicyDays"
      )
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun createStaffInvite(
    tribe: Tribe,
    actorName: String,
    email: String,
    staffName: String,
    canManageMembers: Boolean,
    canManageCases: Boolean,
    canRecordPayments: Boolean,
    canViewReports: Boolean,
  ): Result<Unit> {
    val normalized = email.trim().lowercase(Locale.ROOT)
    val inviteId = ClanFormatters.inviteDocIdForEmail(normalized)
    val path = "invites/$inviteId"
    return try {
      val uid = requireUserId()
      require(normalized.contains("@") && normalized.length in 5..120) { "البريد الإلكتروني غير صالح." }
      require(staffName.trim().length in 1..100) { "يرجى إدخال اسم الموظف." }

      val inviteRef = db.collection("invites").document(inviteId)
      val existingInvite = inviteRef.get().await()
      val batch = db.batch()
      if (existingInvite.exists()) {
        val currentStatus = existingInvite.getString("status")
        require(currentStatus != InviteStatus.ACCEPTED.name) {
          "هذا البريد الإلكتروني مفعّل مسبقاً."
        }
        if (existingInvite.getString("role") == UserRole.SHEIKH.name) {
          require(isPlatformOwnerEmail(auth.currentUser?.email)) {
            "هذا البريد لديه دعوة شيخ ولا يمكن تعديله من هنا."
          }
          batch.update(
            inviteRef,
            mapOf(
              "tribeId" to tribe.id,
              "staffName" to staffName.trim().take(100),
              "role" to UserRole.ADMIN_STAFF.name,
              "status" to InviteStatus.PENDING.name,
              "canManageMembers" to canManageMembers,
              "canManageCases" to canManageCases,
              "canRecordPayments" to canRecordPayments,
              "canViewReports" to canViewReports,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
        } else {
          batch.update(
            inviteRef,
            mapOf(
              "staffName" to staffName.trim().take(100),
              "status" to InviteStatus.PENDING.name,
              "canManageMembers" to canManageMembers,
              "canManageCases" to canManageCases,
              "canRecordPayments" to canRecordPayments,
              "canViewReports" to canViewReports,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
        }
      } else {
        batch.set(
          inviteRef,
          mapOf(
            "ownerUid" to tribe.ownerUid,
            "tribeId" to tribe.id,
            "email" to normalized,
            "staffName" to staffName.trim().take(100),
            "role" to UserRole.ADMIN_STAFF.name,
            "status" to InviteStatus.PENDING.name,
            "canManageMembers" to canManageMembers,
            "canManageCases" to canManageCases,
            "canRecordPayments" to canRecordPayments,
            "canViewReports" to canViewReports,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
      }
      appendAuditLogToBatch(
        batch, tribe.id, tribe.ownerUid, tribe.staffUids, uid, actorName,
        "INVITE_CREATE", "INVITE", inviteId,
        "إرسال دعوة إدارة إلى: $normalized ($staffName)"
      )
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun createSheikhInvite(
    ownerTribe: Tribe,
    actorName: String,
    email: String,
    sheikhName: String,
    tribeName: String,
  ): Result<Unit> {
    val normalized = email.trim().lowercase(Locale.ROOT)
    val inviteId = ClanFormatters.inviteDocIdForEmail(normalized)
    val path = "invites/$inviteId"
    return try {
      val uid = requireUserId()
      require(isPlatformOwnerEmail(auth.currentUser?.email)) {
        "إرسال دعوات الشيوخ الجدد متاح لمالك التطبيق الرئيسي فقط."
      }
      require(normalized != BOOTSTRAPPED_SHEIKH_EMAIL) {
        "هذا هو البريد الرئيسي لمالك التطبيق بالفعل."
      }
      require(normalized.contains("@") && normalized.length in 5..120) { "البريد الإلكتروني غير صالح." }
      require(sheikhName.trim().length in 1..100) { "يرجى إدخال اسم الشيخ." }
      require(tribeName.trim().length in 1..120) { "يرجى إدخال اسم العشيرة أو الديوان." }

      val newTribeId = "tribe_${java.util.UUID.randomUUID().toString().replace("-", "").take(12)}"
      val safeTribeName = tribeName.trim().take(120)
      val safeSheikhName = sheikhName.trim().take(100)
      val inviteRef = db.collection("invites").document(inviteId)
      val existingInvite = inviteRef.get().await()
      val batch = db.batch()
      if (existingInvite.exists()) {
        val currentStatus = existingInvite.getString("status")
        require(currentStatus != InviteStatus.ACCEPTED.name) {
          "هذا البريد الإلكتروني مفعّل مسبقاً."
        }
        batch.update(
          inviteRef,
          mapOf(
            "tribeId" to newTribeId,
            "tribeName" to safeTribeName,
            "staffName" to safeSheikhName,
            "role" to UserRole.SHEIKH.name,
            "status" to InviteStatus.PENDING.name,
            "canManageMembers" to true,
            "canManageCases" to true,
            "canRecordPayments" to true,
            "canViewReports" to true,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
      } else {
        batch.set(
          inviteRef,
          mapOf(
            "ownerUid" to uid,
            "tribeId" to newTribeId,
            "tribeName" to safeTribeName,
            "email" to normalized,
            "staffName" to safeSheikhName,
            "role" to UserRole.SHEIKH.name,
            "status" to InviteStatus.PENDING.name,
            "canManageMembers" to true,
            "canManageCases" to true,
            "canRecordPayments" to true,
            "canViewReports" to true,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
      }
      appendAuditLogToBatch(
        batch, ownerTribe.id, ownerTribe.ownerUid, ownerTribe.staffUids, uid, actorName,
        "SHEIKH_INVITE_CREATE", "INVITE", inviteId,
        "إرسال دعوة شيخ جديد ($safeSheikhName) لتأسيس «$safeTribeName» — $normalized"
      )
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun updateSheikhStatus(
    ownerTribe: Tribe,
    sheikhProfile: UserProfile,
    actorName: String,
    active: Boolean,
  ): Result<Unit> {
    val path = "users_profiles/${sheikhProfile.uid}"
    return try {
      val uid = requireUserId()
      require(isPlatformOwnerEmail(auth.currentUser?.email)) {
        "تعديل حالة الشيوخ متاح لمالك التطبيق الرئيسي فقط."
      }
      require(sheikhProfile.uid != uid) { "لا يمكن إيقاف حساب المالك الرئيسي." }
      val newStatus = if (active) UserStatus.ACTIVE.name else UserStatus.SUSPENDED.name
      val batch = db.batch()
      batch.update(
        db.collection("users_profiles").document(sheikhProfile.uid),
        mapOf(
          "status" to newStatus,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      )
      appendAuditLogToBatch(
        batch, ownerTribe.id, ownerTribe.ownerUid, ownerTribe.staffUids, uid, actorName,
        "SHEIKH_STATUS_UPDATE", "USER", sheikhProfile.uid,
        "${if (active) "تفعيل" else "إيقاف"} حساب الشيخ: ${sheikhProfile.displayName} (${sheikhProfile.email})",
        oldValue = sheikhProfile.status,
        newValue = newStatus,
      )
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun updateStaffPermissions(
    tribe: Tribe,
    staffProfile: UserProfile,
    actorName: String,
    active: Boolean,
    canManageMembers: Boolean,
    canManageCases: Boolean,
    canRecordPayments: Boolean,
    canViewReports: Boolean,
  ): Result<Unit> {
    val path = "users_profiles/${staffProfile.uid}"
    return try {
      val uid = requireUserId()
      require(staffProfile.uid != uid) { "لا يمكن تعديل صلاحيات الشيخ من هنا." }
      val newStatus = if (active) UserStatus.ACTIVE.name else UserStatus.SUSPENDED.name
      val batch = db.batch()
      batch.update(
        db.collection("users_profiles").document(staffProfile.uid),
        mapOf(
          "status" to newStatus,
          "canManageMembers" to canManageMembers,
          "canManageCases" to canManageCases,
          "canRecordPayments" to canRecordPayments,
          "canViewReports" to canViewReports,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      )
      appendAuditLogToBatch(
        batch, tribe.id, tribe.ownerUid, tribe.staffUids, uid, actorName,
        "PERMISSION_UPDATE", "USER", staffProfile.uid,
        "تعديل صلاحيات الموظف: ${staffProfile.displayName} (${if (active) "نشط" else "موقوف"})",
        oldValue = "${staffProfile.status} | أعضاء:${staffProfile.canManageMembers} ديات:${staffProfile.canManageCases} دفع:${staffProfile.canRecordPayments} تقارير:${staffProfile.canViewReports}",
        newValue = "$newStatus | أعضاء:$canManageMembers ديات:$canManageCases دفع:$canRecordPayments تقارير:$canViewReports"
      )
      batch.commit().await()
      syncStaffUidsAcrossWorkspace(tribe)
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun revokeInvite(tribe: Tribe, invite: StaffInvite, actorName: String): Result<Unit> {
    val path = "invites/${invite.id}"
    return try {
      val uid = requireUserId()
      val batch = db.batch()
      batch.update(
        db.collection("invites").document(invite.id),
        mapOf("status" to InviteStatus.REVOKED.name, "updatedAt" to FieldValue.serverTimestamp())
      )
      appendAuditLogToBatch(
        batch, tribe.id, tribe.ownerUid, tribe.staffUids, uid, actorName,
        "INVITE_REVOKE", "INVITE", invite.id, "إلغاء دعوة: ${invite.email}"
      )
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun syncStaffUidsAcrossWorkspace(tribe: Tribe): Result<Unit> {
    return try {
      val uid = requireUserId()
      if (tribe.ownerUid != uid) return Result.success(Unit)
      val profilesSnap = db.collection("users_profiles")
        .whereEqualTo("ownerUid", tribe.ownerUid)
        .get()
        .await()
      val activeStaffUids = profilesSnap.documents
        .filter { it.getString("status") == UserStatus.ACTIVE.name }
        .mapNotNull { it.getString("uid") }
      val targetStaff = (listOf(tribe.ownerUid) + activeStaffUids).distinct().take(50)

      val collections = listOf(
        "tribes", "app_settings", "branches", "families",
        "members", "cases", "case_members", "payments"
      )
      for (col in collections) {
        val docs = db.collection(col)
          .whereArrayContains("staffUids", tribe.ownerUid)
          .get()
          .await()
        docs.documents.chunked(400).forEach { chunk ->
          val batch = db.batch()
          chunk.forEach { doc ->
            batch.update(
              doc.reference,
              mapOf("staffUids" to targetStaff, "updatedAt" to FieldValue.serverTimestamp())
            )
          }
          batch.commit().await()
        }
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "tribes/${tribe.id}")
      Result.failure(e)
    }
  }
}
