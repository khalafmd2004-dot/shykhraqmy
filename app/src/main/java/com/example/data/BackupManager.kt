package com.example.data

import com.example.model.CaseStatus
import com.example.model.MemberStatus
import com.example.model.PaymentStatus
import com.example.model.PaymentType
import com.example.model.Tribe
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import org.json.JSONObject

data class BackupPreview(
  val branchesCount: Int,
  val familiesCount: Int,
  val membersCount: Int,
  val casesCount: Int,
  val caseMembersCount: Int,
  val paymentsCount: Int,
  val rawJson: String,
)

class BackupManager(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
) {
  fun parsePreview(jsonText: String): Result<BackupPreview> {
    return try {
      val root = JSONObject(jsonText)
      val branches = root.optJSONArray("branches")
      val families = root.optJSONArray("families")
      val members = root.optJSONArray("members")
      val cases = root.optJSONArray("cases")
      val caseMembers = root.optJSONArray("case_members")
      val payments = root.optJSONArray("payments")
      Result.success(
        BackupPreview(
          branchesCount = branches?.length() ?: 0,
          familiesCount = families?.length() ?: 0,
          membersCount = members?.length() ?: 0,
          casesCount = cases?.length() ?: 0,
          caseMembersCount = caseMembers?.length() ?: 0,
          paymentsCount = payments?.length() ?: 0,
          rawJson = jsonText,
        )
      )
    } catch (e: Exception) {
      Result.failure(IllegalArgumentException("ملف النسخة الاحتياطية غير صالح أو تالف."))
    }
  }

  suspend fun restoreBackup(
    tribe: Tribe,
    actorName: String,
    jsonText: String,
  ): Result<Int> {
    return try {
      val uid = auth.currentUser?.uid ?: error("يجب تسجيل الدخول أولاً.")
      val staffUids = (tribe.staffUids + tribe.ownerUid).distinct().take(50)
      val root = JSONObject(jsonText)

      val operations = mutableListOf<Pair<com.google.firebase.firestore.DocumentReference, Map<String, Any>>>()

      val branches = root.optJSONArray("branches")
      if (branches != null) {
        for (i in 0 until branches.length()) {
          val o = branches.getJSONObject(i)
          val id = o.getString("id").takeIf { it.isNotBlank() } ?: continue
          val map = mapOf(
            "tribeId" to tribe.id,
            "ownerUid" to tribe.ownerUid,
            "staffUids" to staffUids,
            "name" to o.getString("name").take(120),
            "notes" to o.optString("notes").takeIf { it.isNotBlank() }?.take(500),
            "demoData" to false,
            "archived" to o.optBoolean("archived", false),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ).filterValues { it != null } as Map<String, Any>
          operations.add(db.collection("branches").document(id) to map)
        }
      }

      val families = root.optJSONArray("families")
      if (families != null) {
        for (i in 0 until families.length()) {
          val o = families.getJSONObject(i)
          val id = o.getString("id").takeIf { it.isNotBlank() } ?: continue
          val map = mapOf(
            "tribeId" to tribe.id,
            "branchId" to o.getString("branchId"),
            "ownerUid" to tribe.ownerUid,
            "staffUids" to staffUids,
            "name" to o.getString("name").take(120),
            "headPhone" to o.optString("headPhone").takeIf { it.isNotBlank() }?.take(30),
            "notes" to o.optString("notes").takeIf { it.isNotBlank() }?.take(500),
            "demoData" to false,
            "archived" to o.optBoolean("archived", false),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ).filterValues { it != null } as Map<String, Any>
          operations.add(db.collection("families").document(id) to map)
        }
      }

      val members = root.optJSONArray("members")
      if (members != null) {
        for (i in 0 until members.length()) {
          val o = members.getJSONObject(i)
          val id = o.getString("id").takeIf { it.isNotBlank() } ?: continue
          val map = mapOf(
            "tribeId" to tribe.id,
            "branchId" to o.getString("branchId"),
            "familyId" to o.getString("familyId"),
            "ownerUid" to tribe.ownerUid,
            "staffUids" to staffUids,
            "membershipNumber" to o.getString("membershipNumber").take(40),
            "fullName" to o.getString("fullName").take(120),
            "fatherName" to o.getString("fatherName").take(80),
            "grandFatherName" to o.getString("grandFatherName").take(80),
            "birthDateMillis" to o.getLong("birthDateMillis"),
            "primaryPhone" to o.getString("primaryPhone").take(30),
            "secondaryPhone" to o.optString("secondaryPhone").takeIf { it.isNotBlank() }?.take(30),
            "notes" to o.optString("notes").takeIf { it.isNotBlank() }?.take(1000),
            "consentRecorded" to o.optBoolean("consentRecorded", true),
            "status" to MemberStatus.fromRaw(o.optString("status")).name,
            "demoData" to false,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ).filterValues { it != null } as Map<String, Any>
          operations.add(db.collection("members").document(id) to map)
        }
      }

      val cases = root.optJSONArray("cases")
      if (cases != null) {
        for (i in 0 until cases.length()) {
          val o = cases.getJSONObject(i)
          val id = o.getString("id").takeIf { it.isNotBlank() } ?: continue
          val map = mapOf(
            "tribeId" to tribe.id,
            "ownerUid" to tribe.ownerUid,
            "staffUids" to staffUids,
            "referenceNumber" to o.getString("referenceNumber").take(40),
            "title" to o.getString("title").take(160),
            "description" to o.optString("description").takeIf { it.isNotBlank() }?.take(1000),
            "targetAmount" to o.getLong("targetAmount"),
            "totalSharesAmount" to o.getLong("totalSharesAmount"),
            "totalCollectedAmount" to o.getLong("totalCollectedAmount"),
            "includedCount" to o.getLong("includedCount"),
            "status" to CaseStatus.fromRaw(o.optString("status")).name,
            "demoData" to false,
            "createdByUid" to uid,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ).filterValues { it != null } as Map<String, Any>
          operations.add(db.collection("cases").document(id) to map)
        }
      }

      val caseMembers = root.optJSONArray("case_members")
      if (caseMembers != null) {
        for (i in 0 until caseMembers.length()) {
          val o = caseMembers.getJSONObject(i)
          val id = o.getString("id").takeIf { it.isNotBlank() } ?: continue
          val map = mapOf(
            "tribeId" to tribe.id,
            "caseId" to o.getString("caseId"),
            "memberId" to o.getString("memberId"),
            "branchId" to o.getString("branchId"),
            "familyId" to o.getString("familyId"),
            "ownerUid" to tribe.ownerUid,
            "staffUids" to staffUids,
            "memberName" to o.getString("memberName").take(160),
            "branchName" to o.getString("branchName").take(120),
            "familyName" to o.getString("familyName").take(120),
            "shareAmount" to o.getLong("shareAmount"),
            "paidAmount" to o.getLong("paidAmount"),
            "remainingAmount" to o.getLong("remainingAmount"),
            "paymentStatus" to PaymentStatus.fromRaw(o.optString("paymentStatus")).name,
            "exemptionReason" to o.optString("exemptionReason").takeIf { it.isNotBlank() }?.take(500),
            "exemptionApprovedBy" to o.optString("exemptionApprovedBy").takeIf { it.isNotBlank() }?.take(120),
            "refusalReason" to o.optString("refusalReason").takeIf { it.isNotBlank() }?.take(500),
            "refusalNotes" to o.optString("refusalNotes").takeIf { it.isNotBlank() }?.take(500),
            "exclusionReason" to o.optString("exclusionReason").takeIf { it.isNotBlank() }?.take(500),
            "demoData" to false,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ).filterValues { it != null } as Map<String, Any>
          operations.add(db.collection("case_members").document(id) to map)
        }
      }

      val payments = root.optJSONArray("payments")
      if (payments != null) {
        for (i in 0 until payments.length()) {
          val o = payments.getJSONObject(i)
          val id = o.getString("id").takeIf { it.isNotBlank() } ?: continue
          val map = mapOf(
            "tribeId" to tribe.id,
            "caseId" to o.getString("caseId"),
            "caseMemberId" to o.getString("caseMemberId"),
            "memberId" to o.getString("memberId"),
            "ownerUid" to tribe.ownerUid,
            "staffUids" to staffUids,
            "memberName" to o.getString("memberName").take(160),
            "caseTitle" to o.getString("caseTitle").take(160),
            "amount" to o.getLong("amount"),
            "paymentType" to PaymentType.fromRaw(o.optString("paymentType")).name,
            "reversedPaymentId" to o.optString("reversedPaymentId").takeIf { it.isNotBlank() },
            "paymentDateMillis" to o.getLong("paymentDateMillis"),
            "receiverName" to o.getString("receiverName").take(120),
            "receiptNumber" to o.optString("receiptNumber").takeIf { it.isNotBlank() }?.take(60),
            "notes" to o.optString("notes").takeIf { it.isNotBlank() }?.take(500),
            "recordedByUid" to uid,
            "recordedByName" to actorName.ifBlank { "الشيخ" }.take(120),
            "demoData" to false,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ).filterValues { it != null } as Map<String, Any>
          operations.add(db.collection("payments").document(id) to map)
        }
      }

      // Commit sequentially in safe chunks respecting foreign-key order (branches -> families -> members -> cases -> case_members -> payments)
      operations.chunked(350).forEach { chunk ->
        val batch = db.batch()
        chunk.forEach { (ref, payload) -> batch.set(ref, payload) }
        batch.commit().await()
      }

      db.collection("audit_logs").document().set(
        mapOf(
          "tribeId" to tribe.id,
          "ownerUid" to tribe.ownerUid,
          "staffUids" to staffUids,
          "actorUid" to uid,
          "actorName" to actorName.ifBlank { "الشيخ" }.take(120),
          "actionType" to "BACKUP_RESTORE",
          "entityType" to "SYSTEM",
          "entityId" to tribe.id,
          "summary" to "استعادة نسخة احتياطية (${operations.size} سجل)",
          "createdAt" to FieldValue.serverTimestamp(),
        )
      ).await()

      Result.success(operations.size)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "backup_restore")
      Result.failure(e)
    }
  }
}
