package com.example.data

import com.example.model.Branch
import com.example.model.CaseMember
import com.example.model.DiyahCase
import com.example.model.Family
import com.example.model.Member
import com.example.model.Payment
import com.example.model.Tribe
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.WriteBatch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

data class BackupRestoreSummary(
  val appliedWrites: Int,
  val createdCount: Int,
  val updatedCount: Int,
  val skippedPaymentsCount: Int,
  val preservedAuditLogsCount: Int,
)

class BackupManager(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  fun parsePreview(jsonText: String): Result<BackupPreview> =
    BackupValidator.parsePreview(jsonText)

  private fun WriteBatch.enqueueOp(op: RestoreWriteOp) {
    val ref = db.collection(op.collection).document(op.docId)
    when (op) {
      is RestoreWriteOp.SetDoc -> {
        val payload = HashMap<String, Any>(op.fields.size + 2)
        payload.putAll(op.fields)
        payload["createdAt"] = FieldValue.serverTimestamp()
        payload["updatedAt"] = FieldValue.serverTimestamp()
        set(ref, payload)
      }
      is RestoreWriteOp.UpdateDoc -> {
        val payload = HashMap<String, Any>(op.fields.size + op.deleteKeys.size + 1)
        payload.putAll(op.fields)
        op.deleteKeys.forEach { key -> payload[key] = FieldValue.delete() }
        payload["updatedAt"] = FieldValue.serverTimestamp()
        update(ref, payload)
      }
    }
  }

  suspend fun restoreBackup(
    tribe: Tribe,
    actorName: String,
    jsonText: String,
  ): Result<BackupRestoreSummary> {
    return try {
      val uid = auth.currentUser?.uid ?: error("يجب تسجيل الدخول أولاً.")
      require(tribe.ownerUid == uid) { "استعادة النسخة الاحتياطية متاحة للشيخ مالك الديوان فقط." }
      val staffUids = (tribe.staffUids + tribe.ownerUid).distinct().take(50)
      val safeActor = actorName.trim().ifBlank { "الشيخ" }.take(120)

      val existingBranches = db.collection("branches")
        .whereArrayContains("staffUids", uid)
        .get()
        .await()
        .toObjects(Branch::class.java)
        .filter { it.tribeId == tribe.id }
        .associateBy { it.id }

      val existingFamilies = db.collection("families")
        .whereArrayContains("staffUids", uid)
        .get()
        .await()
        .toObjects(Family::class.java)
        .filter { it.tribeId == tribe.id }
        .associateBy { it.id }

      val existingMembers = db.collection("members")
        .whereArrayContains("staffUids", uid)
        .get()
        .await()
        .toObjects(Member::class.java)
        .filter { it.tribeId == tribe.id }
        .associateBy { it.id }

      val existingCases = db.collection("cases")
        .whereArrayContains("staffUids", uid)
        .get()
        .await()
        .toObjects(DiyahCase::class.java)
        .filter { it.tribeId == tribe.id }
        .associateBy { it.id }

      val existingCaseMembers = db.collection("case_members")
        .whereArrayContains("staffUids", uid)
        .get()
        .await()
        .toObjects(CaseMember::class.java)
        .filter { it.tribeId == tribe.id }
        .associateBy { it.id }

      val existingPayments = db.collection("payments")
        .whereArrayContains("staffUids", uid)
        .get()
        .await()
        .toObjects(Payment::class.java)
        .filter { it.tribeId == tribe.id }
        .associateBy { it.id }

      val existingAuditLogsCount = db.collection("audit_logs")
        .whereArrayContains("staffUids", uid)
        .get()
        .await()
        .documents
        .count { it.getString("tribeId") == tribe.id }

      val planResult = BackupValidator.validateAndBuildPlan(
        jsonText = jsonText,
        tribe = tribe,
        actingUid = uid,
        actingName = safeActor,
        existing = BackupExistingState(
          branchesById = existingBranches,
          familiesById = existingFamilies,
          membersById = existingMembers,
          casesById = existingCases,
          caseMembersById = existingCaseMembers,
          paymentsById = existingPayments,
          existingAuditLogsCount = existingAuditLogsCount,
        ),
      )
      val plan = planResult.getOrElse { return Result.failure(it) }

      val auditPayload = mapOf(
        "tribeId" to tribe.id,
        "ownerUid" to tribe.ownerUid,
        "staffUids" to staffUids,
        "actorUid" to uid,
        "actorName" to safeActor,
        "actionType" to "BACKUP_RESTORE",
        "entityType" to "SYSTEM",
        "entityId" to tribe.id,
        "summary" to "استعادة نسخة احتياطية معتمدة (إنشاء ${plan.createdCount}، تحديث ${plan.updatedCount})",
        "oldValue" to "سجلات تدقيق محفوظة: ${plan.preservedExistingAuditLogsCount}",
        "newValue" to "إصدار v${plan.schemaVersion} | دفعات ثابتة محمية: ${plan.skippedPaymentsCount} | تدقيق بالنسخة: ${plan.backupAuditLogsCount}",
        "createdAt" to FieldValue.serverTimestamp(),
      )

      if (plan.ops.size <= 450) {
        val batch = db.batch()
        plan.ops.forEach { batch.enqueueOp(it) }
        batch.set(db.collection("audit_logs").document(), auditPayload)
        batch.commit().await()
      } else {
        plan.ops.chunked(350).forEach { chunk ->
          val batch = db.batch()
          chunk.forEach { batch.enqueueOp(it) }
          batch.commit().await()
        }
        db.collection("audit_logs").document().set(auditPayload).await()
      }

      Result.success(
        BackupRestoreSummary(
          appliedWrites = plan.appliedWriteCount,
          createdCount = plan.createdCount,
          updatedCount = plan.updatedCount,
          skippedPaymentsCount = plan.skippedPaymentsCount,
          preservedAuditLogsCount = plan.preservedExistingAuditLogsCount,
        )
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "backup_restore")
      Result.failure(e)
    }
  }
}
