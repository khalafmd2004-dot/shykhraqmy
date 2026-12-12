package com.example.data

import com.example.model.Branch
import com.example.model.CaseMember
import com.example.model.CaseStatus
import com.example.model.DiyahCase
import com.example.model.Family
import com.example.model.Member
import com.example.model.MemberStatus
import com.example.model.Payment
import com.example.model.PaymentStatus
import com.example.model.PaymentType
import com.example.model.Tribe
import com.example.util.ClanFormatters
import com.example.util.FieldPatchHelper
import org.json.JSONArray
import org.json.JSONObject

data class BackupPreview(
  val branchesCount: Int,
  val familiesCount: Int,
  val membersCount: Int,
  val casesCount: Int,
  val caseMembersCount: Int,
  val paymentsCount: Int,
  val rawJson: String,
  val schemaVersion: Int = 1,
  val auditLogsCount: Int = 0,
  val includesTribeProfile: Boolean = false,
  val includesSettings: Boolean = false,
  val integrityWarnings: List<String> = emptyList(),
)

data class BackupExistingState(
  val branchesById: Map<String, Branch> = emptyMap(),
  val familiesById: Map<String, Family> = emptyMap(),
  val membersById: Map<String, Member> = emptyMap(),
  val casesById: Map<String, DiyahCase> = emptyMap(),
  val caseMembersById: Map<String, CaseMember> = emptyMap(),
  val paymentsById: Map<String, Payment> = emptyMap(),
  val existingAuditLogsCount: Int = 0,
)

sealed interface RestoreWriteOp {
  val collection: String
  val docId: String

  data class SetDoc(
    override val collection: String,
    override val docId: String,
    val fields: Map<String, Any>,
  ) : RestoreWriteOp

  data class UpdateDoc(
    override val collection: String,
    override val docId: String,
    val fields: Map<String, Any>,
    val deleteKeys: Set<String> = emptySet(),
  ) : RestoreWriteOp
}

data class BackupRestorePlan(
  val schemaVersion: Int,
  val ops: List<RestoreWriteOp>,
  val createdCount: Int,
  val updatedCount: Int,
  val skippedPaymentsCount: Int,
  val preservedExistingAuditLogsCount: Int,
  val backupAuditLogsCount: Int,
) {
  val appliedWriteCount: Int get() = ops.size
}

object BackupValidator {
  private val validIdRegex = Regex("^[a-zA-Z0-9_\\-]{1,128}$")

  private fun requireValidId(raw: String, label: String): String {
    val clean = raw.trim()
    require(validIdRegex.matches(clean)) { "معرّف غير صالح في ($label): $raw" }
    return clean
  }

  private fun requireOptionalArray(root: JSONObject, key: String): JSONArray {
    if (!root.has(key) || root.isNull(key)) return JSONArray()
    val arr = root.optJSONArray(key)
      ?: throw IllegalArgumentException("تنسيق القسم ($key) في النسخة الاحتياطية غير صالح.")
    return arr
  }

  fun parsePreview(jsonText: String): Result<BackupPreview> {
    return try {
      require(jsonText.isNotBlank()) { "ملف النسخة الاحتياطية فارغ." }
      val root = JSONObject(jsonText)
      val version = root.optInt("version", 1)
      require(version in 1..2) { "إصدار النسخة الاحتياطية ($version) غير مدعوم في هذا الإصدار." }

      val branches = requireOptionalArray(root, "branches")
      val families = requireOptionalArray(root, "families")
      val members = requireOptionalArray(root, "members")
      val cases = requireOptionalArray(root, "cases")
      val caseMembers = requireOptionalArray(root, "case_members")
      val payments = requireOptionalArray(root, "payments")
      val auditLogs = requireOptionalArray(root, "audit_logs")

      val warnings = mutableListOf<String>()
      val integrity = root.optJSONObject("integrity")
      if (integrity != null) {
        if (integrity.optInt("branches", branches.length()) != branches.length()) {
          warnings.add("تعارض في عدد الأفخاذ المعلن بالملف")
        }
        if (integrity.optInt("families", families.length()) != families.length()) {
          warnings.add("تعارض في عدد العوائل المعلن بالملف")
        }
        if (integrity.optInt("members", members.length()) != members.length()) {
          warnings.add("تعارض في عدد الأفراد المعلن بالملف")
        }
        if (integrity.optInt("cases", cases.length()) != cases.length()) {
          warnings.add("تعارض في عدد الديات المعلن بالملف")
        }
        if (integrity.optInt("caseMembers", caseMembers.length()) != caseMembers.length()) {
          warnings.add("تعارض في عدد سجلات المشمولين المعلن بالملف")
        }
        if (integrity.optInt("payments", payments.length()) != payments.length()) {
          warnings.add("تعارض في عدد الدفعات المعلن بالملف")
        }
        if (integrity.optInt("auditLogs", auditLogs.length()) != auditLogs.length()) {
          warnings.add("تعارض في عدد سجلات التدقيق المعلن بالملف")
        }
      }

      Result.success(
        BackupPreview(
          branchesCount = branches.length(),
          familiesCount = families.length(),
          membersCount = members.length(),
          casesCount = cases.length(),
          caseMembersCount = caseMembers.length(),
          paymentsCount = payments.length(),
          rawJson = jsonText,
          schemaVersion = version,
          auditLogsCount = auditLogs.length(),
          includesTribeProfile = root.optJSONObject("tribe") != null,
          includesSettings = root.optJSONObject("app_settings") != null,
          integrityWarnings = warnings,
        )
      )
    } catch (e: IllegalArgumentException) {
      Result.failure(e)
    } catch (_: Exception) {
      Result.failure(IllegalArgumentException("ملف النسخة الاحتياطية غير صالح أو تالف."))
    }
  }

  fun validateAndBuildPlan(
    jsonText: String,
    tribe: Tribe,
    actingUid: String,
    actingName: String,
    existing: BackupExistingState,
  ): Result<BackupRestorePlan> {
    return try {
      requireValidId(tribe.id, "tribe.id")
      requireValidId(actingUid, "actingUid")
      require(tribe.ownerUid == actingUid) { "استعادة النسخة الاحتياطية متاحة للشيخ مالك الديوان فقط." }
      require(jsonText.isNotBlank()) { "ملف النسخة الاحتياطية فارغ." }

      val root = JSONObject(jsonText)
      val version = root.optInt("version", 1)
      require(version in 1..2) { "إصدار النسخة الاحتياطية ($version) غير مدعوم." }

      val branchesArr = requireOptionalArray(root, "branches")
      val familiesArr = requireOptionalArray(root, "families")
      val membersArr = requireOptionalArray(root, "members")
      val casesArr = requireOptionalArray(root, "cases")
      val caseMembersArr = requireOptionalArray(root, "case_members")
      val paymentsArr = requireOptionalArray(root, "payments")
      val auditLogsArr = requireOptionalArray(root, "audit_logs")

      val integrity = root.optJSONObject("integrity")
      if (integrity != null) {
        require(
          integrity.optInt("branches", branchesArr.length()) == branchesArr.length() &&
            integrity.optInt("families", familiesArr.length()) == familiesArr.length() &&
            integrity.optInt("members", membersArr.length()) == membersArr.length() &&
            integrity.optInt("cases", casesArr.length()) == casesArr.length() &&
            integrity.optInt("caseMembers", caseMembersArr.length()) == caseMembersArr.length() &&
            integrity.optInt("payments", paymentsArr.length()) == paymentsArr.length() &&
            integrity.optInt("auditLogs", auditLogsArr.length()) == auditLogsArr.length()
        ) {
          "فشل التحقق من سلامة النسخة الاحتياطية: أعداد السجلات لا تطابق ملخص السلامة."
        }
      }

      val tribeObj = root.optJSONObject("tribe")
      val settingsObj = root.optJSONObject("app_settings")
      val hasAnyRecords = tribeObj != null ||
        settingsObj != null ||
        branchesArr.length() > 0 ||
        familiesArr.length() > 0 ||
        membersArr.length() > 0 ||
        casesArr.length() > 0 ||
        caseMembersArr.length() > 0 ||
        paymentsArr.length() > 0
      require(hasAnyRecords) { "ملف النسخة الاحتياطية فارغ ولا يحتوي على بيانات للاستعادة." }

      // Pre-validate audit_logs format if present (we never mutate/delete existing live audit logs)
      val seenAuditIds = HashSet<String>()
      for (i in 0 until auditLogsArr.length()) {
        val o = auditLogsArr.getJSONObject(i)
        val logId = requireValidId(o.optString("id"), "audit_logs[$i].id")
        require(seenAuditIds.add(logId)) { "تكرار في معرّف سجل التدقيق: $logId" }
        require(o.optString("actionType").isNotBlank()) { "نوع العملية مفقود في سجل التدقيق ($logId)." }
      }

      val staffUids = (tribe.staffUids + tribe.ownerUid).distinct().take(50)
      val safeActor = actingName.trim().ifBlank { "الشيخ" }.take(120)
      val ops = mutableListOf<RestoreWriteOp>()
      var createdCount = 0
      var updatedCount = 0
      var skippedPaymentsCount = 0

      // 1. Optional Tribe metadata update (never creates/deletes tribe document)
      if (tribeObj != null) {
        val tribeName = tribeObj.optString("name").trim()
        require(tribeName.length in 1..120) { "اسم العشيرة في النسخة الاحتياطية غير صالح." }
        val tribeDesc = FieldPatchHelper.sanitizeTribeDescription(tribeObj.optString("description"))
        ops.add(
          RestoreWriteOp.UpdateDoc(
            collection = "tribes",
            docId = tribe.id,
            fields = mapOf(
              "name" to tribeName,
              "description" to tribeDesc,
              "staffUids" to staffUids,
            ),
          )
        )
        updatedCount++
      }

      // 2. Optional AppSettings update (never creates/deletes app_settings document)
      if (settingsObj != null) {
        val threshold = settingsObj.optLong("adultAgeThreshold", 17L)
        val retention = settingsObj.optLong("retentionPolicyDays", 1825L)
        val policy = settingsObj.optString("privacyPolicyText").trim().take(2000)
        require(threshold in 10L..30L) { "سن البلوغ الإداري في النسخة غير صالح ($threshold)." }
        require(retention in 30L..3650L) { "فترة الاحتفاظ في النسخة غير صالحة ($retention)." }
        ops.add(
          RestoreWriteOp.UpdateDoc(
            collection = "app_settings",
            docId = tribe.id,
            fields = mapOf(
              "adultAgeThreshold" to threshold,
              "privacyPolicyText" to policy,
              "retentionPolicyDays" to retention,
              "staffUids" to staffUids,
            ),
          )
        )
        updatedCount++
      }

      // 3. Branches
      val backupBranchIds = HashSet<String>()
      for (i in 0 until branchesArr.length()) {
        val o = branchesArr.getJSONObject(i)
        val id = requireValidId(o.optString("id"), "branches[$i].id")
        require(backupBranchIds.add(id)) { "تكرار في معرّف الفخذ ($id) داخل النسخة." }
        val name = o.optString("name").trim()
        require(name.length in 1..120) { "اسم الفخذ ($id) يجب أن يكون بين 1 و 120 حرفاً." }
        val cleanNotes = FieldPatchHelper.normalizeOptional(o.optString("notes"), 500)
        val archived = o.optBoolean("archived", false)

        val live = existing.branchesById[id]
        if (live == null) {
          val fields = mutableMapOf<String, Any>(
            "tribeId" to tribe.id,
            "ownerUid" to tribe.ownerUid,
            "staffUids" to staffUids,
            "name" to name,
            "demoData" to false,
            "archived" to archived,
          )
          if (cleanNotes != null) fields["notes"] = cleanNotes
          ops.add(RestoreWriteOp.SetDoc("branches", id, fields))
          createdCount++
        } else {
          val fields = mutableMapOf<String, Any>(
            "name" to name,
            "archived" to archived,
            "staffUids" to staffUids,
          )
          val deleteKeys = mutableSetOf<String>()
          if (cleanNotes != null) fields["notes"] = cleanNotes else deleteKeys.add("notes")
          ops.add(RestoreWriteOp.UpdateDoc("branches", id, fields, deleteKeys))
          updatedCount++
        }
      }
      val knownBranchIds = backupBranchIds + existing.branchesById.keys

      // 4. Families
      val backupFamilyIds = HashSet<String>()
      for (i in 0 until familiesArr.length()) {
        val o = familiesArr.getJSONObject(i)
        val id = requireValidId(o.optString("id"), "families[$i].id")
        require(backupFamilyIds.add(id)) { "تكرار في معرّف العائلة ($id) داخل النسخة." }
        val branchId = requireValidId(o.optString("branchId"), "families[$id].branchId")
        require(branchId in knownBranchIds) { "العائلة ($id) تشير إلى فخذ غير موجود ($branchId)." }
        val name = o.optString("name").trim()
        require(name.length in 1..120) { "اسم العائلة ($id) يجب أن يكون بين 1 و 120 حرفاً." }
        val cleanHeadPhone = FieldPatchHelper.normalizeOptional(o.optString("headPhone"), 30)
        val cleanNotes = FieldPatchHelper.normalizeOptional(o.optString("notes"), 500)
        val archived = o.optBoolean("archived", false)

        val live = existing.familiesById[id]
        if (live == null) {
          val fields = mutableMapOf<String, Any>(
            "tribeId" to tribe.id,
            "branchId" to branchId,
            "ownerUid" to tribe.ownerUid,
            "staffUids" to staffUids,
            "name" to name,
            "demoData" to false,
            "archived" to archived,
          )
          if (cleanHeadPhone != null) fields["headPhone"] = cleanHeadPhone
          if (cleanNotes != null) fields["notes"] = cleanNotes
          ops.add(RestoreWriteOp.SetDoc("families", id, fields))
          createdCount++
        } else {
          val fields = mutableMapOf<String, Any>(
            "branchId" to branchId,
            "name" to name,
            "archived" to archived,
            "staffUids" to staffUids,
          )
          val deleteKeys = mutableSetOf<String>()
          if (cleanHeadPhone != null) fields["headPhone"] = cleanHeadPhone else deleteKeys.add("headPhone")
          if (cleanNotes != null) fields["notes"] = cleanNotes else deleteKeys.add("notes")
          ops.add(RestoreWriteOp.UpdateDoc("families", id, fields, deleteKeys))
          updatedCount++
        }
      }
      val knownFamilyIds = backupFamilyIds + existing.familiesById.keys

      // 5. Members
      val backupMemberIds = HashSet<String>()
      for (i in 0 until membersArr.length()) {
        val o = membersArr.getJSONObject(i)
        val id = requireValidId(o.optString("id"), "members[$i].id")
        require(backupMemberIds.add(id)) { "تكرار في معرّف الفرد ($id) داخل النسخة." }
        val branchId = requireValidId(o.optString("branchId"), "members[$id].branchId")
        val familyId = requireValidId(o.optString("familyId"), "members[$id].familyId")
        require(branchId in knownBranchIds) { "الفرد ($id) يشير إلى فخذ غير موجود ($branchId)." }
        require(familyId in knownFamilyIds) { "الفرد ($id) يشير إلى عائلة غير موجودة ($familyId)." }

        val membershipNumber = o.optString("membershipNumber").trim()
        require(membershipNumber.length in 1..40) { "رقم العضوية للفرد ($id) غير صالح." }
        val rawFullName = o.optString("fullName").trim()
        val rawFatherName = o.optString("fatherName").trim()
        val rawGrandFatherName = o.optString("grandFatherName").trim()
        val fullName = listOf(rawFullName, rawFatherName, rawGrandFatherName)
          .filter { it.isNotBlank() && it != "-" }
          .joinToString(" ")
          .replace(Regex("\\s+"), " ")
          .take(120)
        require(fullName.length in 2..120) { "الاسم الكامل للفرد ($id) غير صالح." }
        val primaryPhone = o.optString("primaryPhone").trim()
        require(primaryPhone.length <= 30) { "رقم الهاتف الأساسي للفرد ($id) يتجاوز الحد المسموح (30)." }

        val birthDateMillis = o.optLong("birthDateMillis", 0L)
        require(birthDateMillis == 0L || ClanFormatters.hasKnownBirthDate(birthDateMillis)) {
          "تاريخ الميلاد للفرد ($fullName) خارج النطاق المنطقي."
        }
        val cleanSecondary = FieldPatchHelper.normalizeOptional(o.optString("secondaryPhone"), 30)
        val cleanNotes = FieldPatchHelper.normalizeOptional(o.optString("notes"), 1000)
        val consentRecorded = o.optBoolean("consentRecorded", true)
        val rawStatus = o.optString("status").trim()
        require(rawStatus == MemberStatus.ACTIVE.name || rawStatus == MemberStatus.ARCHIVED.name) {
          "حالة الفرد ($fullName) غير معروفة ($rawStatus)."
        }

        val live = existing.membersById[id]
        if (live == null) {
          val fields = mutableMapOf<String, Any>(
            "tribeId" to tribe.id,
            "branchId" to branchId,
            "familyId" to familyId,
            "ownerUid" to tribe.ownerUid,
            "staffUids" to staffUids,
            "membershipNumber" to membershipNumber,
            "fullName" to fullName,
            "fatherName" to "-",
            "grandFatherName" to "-",
            "birthDateMillis" to birthDateMillis,
            "primaryPhone" to primaryPhone,
            "consentRecorded" to consentRecorded,
            "status" to rawStatus,
            "demoData" to false,
          )
          if (cleanSecondary != null) fields["secondaryPhone"] = cleanSecondary
          if (cleanNotes != null) fields["notes"] = cleanNotes
          ops.add(RestoreWriteOp.SetDoc("members", id, fields))
          createdCount++
        } else {
          require(live.membershipNumber == membershipNumber) {
            "تعارض رقم العضوية للفرد ($fullName): السجل الموجود يحمل الرقم (${live.membershipNumber}) بدلاً من ($membershipNumber)."
          }
          val fields = mutableMapOf<String, Any>(
            "branchId" to branchId,
            "familyId" to familyId,
            "fullName" to fullName,
            "fatherName" to "-",
            "grandFatherName" to "-",
            "birthDateMillis" to birthDateMillis,
            "primaryPhone" to primaryPhone,
            "consentRecorded" to consentRecorded,
            "status" to rawStatus,
            "staffUids" to staffUids,
          )
          val deleteKeys = mutableSetOf<String>()
          if (cleanSecondary != null) fields["secondaryPhone"] = cleanSecondary else deleteKeys.add("secondaryPhone")
          if (cleanNotes != null) fields["notes"] = cleanNotes else deleteKeys.add("notes")
          ops.add(RestoreWriteOp.UpdateDoc("members", id, fields, deleteKeys))
          updatedCount++
        }
      }
      val knownMemberIds = backupMemberIds + existing.membersById.keys

      // 6. Cases
      val backupCaseIds = HashSet<String>()
      for (i in 0 until casesArr.length()) {
        val o = casesArr.getJSONObject(i)
        val id = requireValidId(o.optString("id"), "cases[$i].id")
        require(backupCaseIds.add(id)) { "تكرار في معرّف الدية ($id) داخل النسخة." }
        val refNum = o.optString("referenceNumber").trim()
        val title = o.optString("title").trim()
        require(refNum.length in 1..40) { "الرقم المرجعي للدية ($id) غير صالح." }
        require(title.length in 2..160) { "عنوان الدية ($id) يجب أن يكون بين 2 و 160 حرفاً." }
        val cleanDesc = FieldPatchHelper.normalizeOptional(o.optString("description"), 1000)
        val targetAmount = o.optLong("targetAmount", 0L)
        val totalSharesAmount = o.optLong("totalSharesAmount", 0L)
        val totalCollectedAmount = o.optLong("totalCollectedAmount", 0L)
        val includedCount = o.optLong("includedCount", 0L)
        require(targetAmount > 0L) { "المبلغ المستهدف للدية ($title) يجب أن يكون أكبر من صفر." }
        require(totalSharesAmount >= 0L && totalCollectedAmount >= 0L && includedCount >= 0L) {
          "القيم المالية أو عدد المشمولين للدية ($title) غير صالحة."
        }
        val rawStatus = o.optString("status").trim()
        require(rawStatus in CaseStatus.entries.map { it.name }) {
          "حالة الدية ($title) غير مدعومة ($rawStatus)."
        }

        val live = existing.casesById[id]
        if (live == null) {
          val fields = mutableMapOf<String, Any>(
            "tribeId" to tribe.id,
            "ownerUid" to tribe.ownerUid,
            "staffUids" to staffUids,
            "referenceNumber" to refNum,
            "title" to title,
            "targetAmount" to targetAmount,
            "totalSharesAmount" to totalSharesAmount,
            "totalCollectedAmount" to totalCollectedAmount,
            "includedCount" to includedCount,
            "status" to rawStatus,
            "demoData" to false,
            "createdByUid" to actingUid,
          )
          if (cleanDesc != null) fields["description"] = cleanDesc
          ops.add(RestoreWriteOp.SetDoc("cases", id, fields))
          createdCount++
        } else {
          require(live.referenceNumber == refNum) {
            "تعارض الرقم المرجعي للدية ($title): السجل الحالي (${live.referenceNumber}) لا يطابق ($refNum)."
          }
          val fields = mutableMapOf<String, Any>(
            "title" to title,
            "targetAmount" to targetAmount,
            "totalSharesAmount" to totalSharesAmount,
            "totalCollectedAmount" to totalCollectedAmount,
            "includedCount" to includedCount,
            "status" to rawStatus,
            "staffUids" to staffUids,
          )
          val deleteKeys = mutableSetOf<String>()
          if (cleanDesc != null) fields["description"] = cleanDesc else deleteKeys.add("description")
          ops.add(RestoreWriteOp.UpdateDoc("cases", id, fields, deleteKeys))
          updatedCount++
        }
      }
      val knownCaseIds = backupCaseIds + existing.casesById.keys

      // 7. Case Members
      val backupCaseMemberIds = HashSet<String>()
      for (i in 0 until caseMembersArr.length()) {
        val o = caseMembersArr.getJSONObject(i)
        val id = requireValidId(o.optString("id"), "case_members[$i].id")
        require(backupCaseMemberIds.add(id)) { "تكرار في معرّف سجل المشمول ($id) داخل النسخة." }
        val caseId = requireValidId(o.optString("caseId"), "case_members[$id].caseId")
        val memberId = requireValidId(o.optString("memberId"), "case_members[$id].memberId")
        val branchId = requireValidId(o.optString("branchId"), "case_members[$id].branchId")
        val familyId = requireValidId(o.optString("familyId"), "case_members[$id].familyId")
        require(caseId in knownCaseIds) { "سجل المشمول ($id) يشير إلى دية غير موجودة ($caseId)." }
        require(memberId in knownMemberIds) { "سجل المشمول ($id) يشير إلى فرد غير موجود ($memberId)." }
        require(branchId in knownBranchIds) { "سجل المشمول ($id) يشير إلى فخذ غير موجود ($branchId)." }
        require(familyId in knownFamilyIds) { "سجل المشمول ($id) يشير إلى عائلة غير موجودة ($familyId)." }

        val memberName = o.optString("memberName").trim()
        val branchName = o.optString("branchName").trim()
        val familyName = o.optString("familyName").trim()
        require(memberName.length in 1..160 && branchName.length in 1..120 && familyName.length in 1..120) {
          "بيانات أسماء سجل المشمول ($id) غير صالحة."
        }
        val shareAmount = o.optLong("shareAmount", -1L)
        val paidAmount = o.optLong("paidAmount", -1L)
        val remainingAmount = o.optLong("remainingAmount", -1L)
        val rawStatus = o.optString("paymentStatus").trim()
        val statusEnum = PaymentStatus.entries.firstOrNull { it.name == rawStatus }
          ?: throw IllegalArgumentException("حالة سداد المشمول ($memberName) غير صالحة: $rawStatus")
        require(shareAmount >= 0L && paidAmount in 0L..shareAmount) {
          "قيم الحصة أو المدفوع للمشمول ($memberName) غير صالحة."
        }
        val expectedRemaining =
          if (statusEnum == PaymentStatus.EXEMPTED || statusEnum == PaymentStatus.NOT_INCLUDED) 0L
          else (shareAmount - paidAmount)
        require(remainingAmount == expectedRemaining) {
          "تعارض محاسبي في المتبقي للمشمول ($memberName): المتوقع $expectedRemaining بدلاً من $remainingAmount."
        }

        val exemptionReason = FieldPatchHelper.normalizeOptional(o.optString("exemptionReason"), 500)
        val exemptionApprovedBy = FieldPatchHelper.normalizeOptional(o.optString("exemptionApprovedBy"), 120)
        val refusalReason = FieldPatchHelper.normalizeOptional(o.optString("refusalReason"), 500)
        val refusalNotes = FieldPatchHelper.normalizeOptional(o.optString("refusalNotes"), 500)
        val exclusionReason = FieldPatchHelper.normalizeOptional(o.optString("exclusionReason"), 500)
        val addedByUid = o.optString("addedByUid").trim().takeIf { validIdRegex.matches(it) }
        val addedByName = FieldPatchHelper.normalizeOptional(o.optString("addedByName"), 120)
        val excludedByUid = o.optString("excludedByUid").trim().takeIf { validIdRegex.matches(it) }
        val excludedByName = FieldPatchHelper.normalizeOptional(o.optString("excludedByName"), 120)

        val live = existing.caseMembersById[id]
        if (live == null) {
          val fields = mutableMapOf<String, Any>(
            "tribeId" to tribe.id,
            "caseId" to caseId,
            "memberId" to memberId,
            "branchId" to branchId,
            "familyId" to familyId,
            "ownerUid" to tribe.ownerUid,
            "staffUids" to staffUids,
            "memberName" to memberName,
            "branchName" to branchName,
            "familyName" to familyName,
            "shareAmount" to shareAmount,
            "paidAmount" to paidAmount,
            "remainingAmount" to remainingAmount,
            "paymentStatus" to statusEnum.name,
            "demoData" to false,
          )
          exemptionReason?.let { fields["exemptionReason"] = it }
          exemptionApprovedBy?.let { fields["exemptionApprovedBy"] = it }
          refusalReason?.let { fields["refusalReason"] = it }
          refusalNotes?.let { fields["refusalNotes"] = it }
          exclusionReason?.let { fields["exclusionReason"] = it }
          addedByUid?.let { fields["addedByUid"] = it }
          addedByName?.let { fields["addedByName"] = it }
          excludedByUid?.let { fields["excludedByUid"] = it }
          excludedByName?.let { fields["excludedByName"] = it }
          ops.add(RestoreWriteOp.SetDoc("case_members", id, fields))
          createdCount++
        } else {
          require(live.caseId == caseId && live.memberId == memberId) {
            "تعارض ربط المشمول ($memberName) بين الدية والفرد في السجل الحالي."
          }
          val fields = mutableMapOf<String, Any>(
            "branchId" to branchId,
            "familyId" to familyId,
            "memberName" to memberName,
            "branchName" to branchName,
            "familyName" to familyName,
            "shareAmount" to shareAmount,
            "paidAmount" to paidAmount,
            "remainingAmount" to remainingAmount,
            "paymentStatus" to statusEnum.name,
            "staffUids" to staffUids,
          )
          val deleteKeys = mutableSetOf<String>()
          fun optField(key: String, value: String?) {
            if (value != null) fields[key] = value else deleteKeys.add(key)
          }
          optField("exemptionReason", exemptionReason)
          optField("exemptionApprovedBy", exemptionApprovedBy)
          optField("refusalReason", refusalReason)
          optField("refusalNotes", refusalNotes)
          optField("exclusionReason", exclusionReason)
          optField("addedByUid", addedByUid)
          optField("addedByName", addedByName)
          optField("excludedByUid", excludedByUid)
          optField("excludedByName", excludedByName)
          ops.add(RestoreWriteOp.UpdateDoc("case_members", id, fields, deleteKeys))
          updatedCount++
        }
      }
      val knownCaseMemberIds = backupCaseMemberIds + existing.caseMembersById.keys

      // 8. Payments (immutable ledger: create missing only, verify & skip identical existing)
      val backupPaymentIds = HashSet<String>()
      for (i in 0 until paymentsArr.length()) {
        val o = paymentsArr.getJSONObject(i)
        val id = requireValidId(o.optString("id"), "payments[$i].id")
        require(backupPaymentIds.add(id)) { "تكرار في معرّف الدفعة ($id) داخل النسخة." }
        val caseId = requireValidId(o.optString("caseId"), "payments[$id].caseId")
        val caseMemberId = requireValidId(o.optString("caseMemberId"), "payments[$id].caseMemberId")
        val memberId = requireValidId(o.optString("memberId"), "payments[$id].memberId")
        require(caseId in knownCaseIds) { "الدفعة ($id) تشير إلى دية غير موجودة ($caseId)." }
        require(caseMemberId in knownCaseMemberIds) { "الدفعة ($id) تشير إلى سجل مشمول غير موجود ($caseMemberId)." }
        require(memberId in knownMemberIds) { "الدفعة ($id) تشير إلى فرد غير موجود ($memberId)." }

        val memberName = o.optString("memberName").trim()
        val caseTitle = o.optString("caseTitle").trim()
        val receiverName = o.optString("receiverName").trim()
        require(memberName.length in 1..160 && caseTitle.length in 1..160 && receiverName.length in 1..120) {
          "الأسماء الأساسية للدفعة ($id) غير صالحة."
        }
        val rawType = o.optString("paymentType").trim()
        val typeEnum = PaymentType.entries.firstOrNull { it.name == rawType }
          ?: throw IllegalArgumentException("نوع الحركة المالية ($id) غير صالح: $rawType")
        val amount = o.optLong("amount", 0L)
        if (typeEnum == PaymentType.PAYMENT) {
          require(amount > 0L) { "مبلغ الدفعة ($id) يجب أن يكون موجباً." }
        } else {
          require(amount < 0L) { "مبلغ حركة العكس ($id) يجب أن يكون سالباً." }
        }
        val reversedPaymentId = o.optString("reversedPaymentId").trim().takeIf { it.isNotEmpty() }
        if (reversedPaymentId != null) {
          requireValidId(reversedPaymentId, "payments[$id].reversedPaymentId")
        }
        val paymentDateMillis = o.optLong("paymentDateMillis", 0L)
        val receiptNumber = FieldPatchHelper.normalizeOptional(o.optString("receiptNumber"), 60)
        val notes = FieldPatchHelper.normalizeOptional(o.optString("notes"), 500)

        val live = existing.paymentsById[id]
        if (live != null) {
          require(
            live.caseId == caseId &&
              live.caseMemberId == caseMemberId &&
              live.memberId == memberId &&
              live.amount == amount &&
              live.paymentType == typeEnum.name
          ) {
            "تم رفض الاستعادة لحماية السجل المالي: الدفعة ($id) لا تطابق السجل الثابت في قاعدة البيانات."
          }
          skippedPaymentsCount++
        } else {
          val fields = mutableMapOf<String, Any>(
            "tribeId" to tribe.id,
            "caseId" to caseId,
            "caseMemberId" to caseMemberId,
            "memberId" to memberId,
            "ownerUid" to tribe.ownerUid,
            "staffUids" to staffUids,
            "memberName" to memberName,
            "caseTitle" to caseTitle,
            "amount" to amount,
            "paymentType" to typeEnum.name,
            "paymentDateMillis" to paymentDateMillis,
            "receiverName" to receiverName,
            "recordedByUid" to actingUid,
            "recordedByName" to safeActor,
            "demoData" to false,
          )
          reversedPaymentId?.let { fields["reversedPaymentId"] = it }
          receiptNumber?.let { fields["receiptNumber"] = it }
          notes?.let { fields["notes"] = it }
          ops.add(RestoreWriteOp.SetDoc("payments", id, fields))
          createdCount++
        }
      }

      Result.success(
        BackupRestorePlan(
          schemaVersion = version,
          ops = ops,
          createdCount = createdCount,
          updatedCount = updatedCount,
          skippedPaymentsCount = skippedPaymentsCount,
          preservedExistingAuditLogsCount = existing.existingAuditLogsCount,
          backupAuditLogsCount = auditLogsArr.length(),
        )
      )
    } catch (e: IllegalArgumentException) {
      Result.failure(e)
    } catch (_: Exception) {
      Result.failure(IllegalArgumentException("تعذر التحقق من صحة النسخة الاحتياطية؛ قد يكون الملف تالفاً أو ناقصاً."))
    }
  }
}
