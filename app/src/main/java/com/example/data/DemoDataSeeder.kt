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
import java.util.Calendar

class DemoDataSeeder(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
) {

  private fun birthMillis(year: Int, month: Int, day: Int): Long =
    Calendar.getInstance().apply {
      set(Calendar.YEAR, year)
      set(Calendar.MONTH, month - 1)
      set(Calendar.DAY_OF_MONTH, day)
      set(Calendar.HOUR_OF_DAY, 12)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis

  suspend fun seedDemoData(tribe: Tribe, actorName: String): Result<Unit> {
    return try {
      val uid = auth.currentUser?.uid ?: error("يجب تسجيل الدخول أولاً.")
      val staffUids = (tribe.staffUids + tribe.ownerUid).distinct().take(50)
      val batch = db.batch()

      // 1. 3 أفخاذ
      val branchIds = listOf("demo_branch_1", "demo_branch_2", "demo_branch_3")
      val branchNames = listOf("فخذ البو سالم", "فخذ البو حمدان", "فخذ البو ناصر")
      branchIds.forEachIndexed { idx, bId ->
        batch.set(
          db.collection("branches").document(bId),
          mapOf(
            "tribeId" to tribe.id,
            "ownerUid" to tribe.ownerUid,
            "staffUids" to staffUids,
            "name" to branchNames[idx],
            "notes" to "بيانات تجريبية للاختبار",
            "demoData" to true,
            "archived" to false,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
      }

      // 2. 5 عوائل
      data class DemoFamily(val id: String, val branchIdx: Int, val name: String, val phone: String)
      val demoFamilies = listOf(
        DemoFamily("demo_fam_1", 0, "عائلة الحاج جاسم", "07700000101"),
        DemoFamily("demo_fam_2", 0, "عائلة آل ظاهر", "07700000102"),
        DemoFamily("demo_fam_3", 1, "عائلة آل عزيز", "07700000103"),
        DemoFamily("demo_fam_4", 1, "عائلة آل مطلك", "07700000104"),
        DemoFamily("demo_fam_5", 2, "عائلة آل سلمان", "07700000105"),
      )
      demoFamilies.forEach { fam ->
        batch.set(
          db.collection("families").document(fam.id),
          mapOf(
            "tribeId" to tribe.id,
            "branchId" to branchIds[fam.branchIdx],
            "ownerUid" to tribe.ownerUid,
            "staffUids" to staffUids,
            "name" to fam.name,
            "headPhone" to fam.phone,
            "demoData" to true,
            "archived" to false,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
      }

      // 3. 20 فرداً (بيانات وهمية بالكامل شاملة البالغين وغير البالغين)
      data class DemoPerson(
        val id: String,
        val num: String,
        val full: String,
        val father: String,
        val grand: String,
        val year: Int,
        val famIdx: Int,
        val phone: String,
      )
      val people = listOf(
        DemoPerson("demo_m_01", "SH-9001", "حيدر جاسم محمد", "-", "-", 1982, 0, "07700001001"),
        DemoPerson("demo_m_02", "SH-9002", "كرار جاسم محمد", "-", "-", 1988, 0, "07700001002"),
        DemoPerson("demo_m_03", "SH-9003", "مصطفى حيدر جاسم", "-", "-", 2005, 0, "07700001003"),
        DemoPerson("demo_m_04", "SH-9004", "زين العابدين كرار جاسم", "-", "-", 2012, 0, "07700001004"),
        DemoPerson("demo_m_05", "SH-9005", "حسن ظاهر علي", "-", "-", 1979, 1, "07700001005"),
        DemoPerson("demo_m_06", "SH-9006", "حسين ظاهر علي", "-", "-", 1984, 1, "07700001006"),
        DemoPerson("demo_m_07", "SH-9007", "علي حسن ظاهر", "-", "-", 2003, 1, "07700001007"),
        DemoPerson("demo_m_08", "SH-9008", "أمير حسين ظاهر", "-", "-", 2014, 1, "07700001008"),
        DemoPerson("demo_m_09", "SH-9009", "سعد عزيز كاظم", "-", "-", 1975, 2, "07700001009"),
        DemoPerson("demo_m_10", "SH-9010", "أحمد سعد عزيز", "-", "-", 1999, 2, "07700001010"),
        DemoPerson("demo_m_11", "SH-9011", "محمد سعد عزيز", "-", "-", 2002, 2, "07700001011"),
        DemoPerson("demo_m_12", "SH-9012", "عباس عزيز كاظم", "-", "-", 1981, 2, "07700001012"),
        DemoPerson("demo_m_13", "SH-9013", "صادق مطلك خلف", "-", "-", 1972, 3, "07700001013"),
        DemoPerson("demo_m_14", "SH-9014", "جعفر صادق مطلك", "-", "-", 1996, 3, "07700001014"),
        DemoPerson("demo_m_15", "SH-9015", "باقر صادق مطلك", "-", "-", 2000, 3, "07700001015"),
        DemoPerson("demo_m_16", "SH-9016", "رضا جعفر صادق", "-", "-", 2016, 3, "07700001016"),
        DemoPerson("demo_m_17", "SH-9017", "فلاح سلمان هادي", "-", "-", 1980, 4, "07700001017"),
        DemoPerson("demo_m_18", "SH-9018", "ماجد سلمان هادي", "-", "-", 1986, 4, "07700001018"),
        DemoPerson("demo_m_19", "SH-9019", "نور فلاح سلمان", "-", "-", 2004, 4, "07700001019"),
        DemoPerson("demo_m_20", "SH-9020", "ياسر ماجد سلمان", "-", "-", 2013, 4, "07700001020"),
      )

      people.forEachIndexed { idx, p ->
        val fam = demoFamilies[p.famIdx]
        val bId = branchIds[fam.branchIdx]
        batch.set(
          db.collection("members").document(p.id),
          mapOf(
            "tribeId" to tribe.id,
            "branchId" to bId,
            "familyId" to fam.id,
            "ownerUid" to tribe.ownerUid,
            "staffUids" to staffUids,
            "membershipNumber" to p.num,
            "fullName" to p.full,
            "fatherName" to p.father,
            "grandFatherName" to p.grand,
            "birthDateMillis" to birthMillis(p.year, (idx % 12) + 1, ((idx * 3) % 27) + 1),
            "primaryPhone" to p.phone,
            "consentRecorded" to true,
            "status" to MemberStatus.ACTIVE.name,
            "demoData" to true,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
      }

      // 4. 3 ديات متنوعة
      // Case 1: مفتوحة مع مدفوعات جزئية ومكتملة وغير مدفوعة ومعفى
      val case1Id = "demo_case_1"
      val c1Members = listOf(0, 1, 4, 8, 12, 16) // 6 members
      val c1Shares = listOf(1_000_000L, 1_000_000L, 1_000_000L, 1_000_000L, 1_000_000L, 1_000_000L)
      val c1Paid = listOf(1_000_000L, 500_000L, 0L, 750_000L, 0L, 1_000_000L)
      val c1Statuses = listOf(
        PaymentStatus.COMPLETED, PaymentStatus.PARTIAL, PaymentStatus.UNPAID,
        PaymentStatus.PARTIAL, PaymentStatus.EXEMPTED, PaymentStatus.COMPLETED
      )
      val c1CountedIndices = c1Statuses.indices.filter { c1Statuses[it].isIncludedInDiyah }
      batch.set(
        db.collection("cases").document(case1Id),
        mapOf(
          "tribeId" to tribe.id,
          "ownerUid" to tribe.ownerUid,
          "staffUids" to staffUids,
          "referenceNumber" to "DY-DEMO-001",
          "title" to "قضية صلح عشائري - حادث طريق",
          "description" to "قضية تجريبية لاختبار توزيع الحصص والدفعات الجزئية.",
          "targetAmount" to 6_000_000L,
          "totalSharesAmount" to c1CountedIndices.sumOf { c1Shares[it] },
          "totalCollectedAmount" to c1CountedIndices.sumOf { c1Paid[it] },
          "includedCount" to c1CountedIndices.size.toLong(),
          "status" to CaseStatus.OPEN.name,
          "demoData" to true,
          "createdByUid" to uid,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      )

      c1Members.forEachIndexed { idx, pIdx ->
        val p = people[pIdx]
        val fam = demoFamilies[p.famIdx]
        val bName = branchNames[fam.branchIdx]
        val share = c1Shares[idx]
        val paid = c1Paid[idx]
        val status = c1Statuses[idx]
        val remaining = if (status == PaymentStatus.EXEMPTED) 0L else (share - paid)
        val cmId = "demo_cm_1_${idx + 1}"

        val cmMap = mutableMapOf<String, Any>(
          "tribeId" to tribe.id,
          "caseId" to case1Id,
          "memberId" to p.id,
          "branchId" to branchIds[fam.branchIdx],
          "familyId" to fam.id,
          "ownerUid" to tribe.ownerUid,
          "staffUids" to staffUids,
          "memberName" to "${p.full} ${p.father} ${p.grand}",
          "branchName" to bName,
          "familyName" to fam.name,
          "shareAmount" to share,
          "paidAmount" to paid,
          "remainingAmount" to remaining,
          "paymentStatus" to status.name,
          "demoData" to true,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        if (status == PaymentStatus.EXEMPTED) {
          cmMap["exemptionReason"] = "ظرف صحي خاص بقرار الشيخ"
        }
        batch.set(db.collection("case_members").document(cmId), cmMap)

        if (paid > 0L) {
          batch.set(
            db.collection("payments").document("demo_pay_1_${idx + 1}"),
            mapOf(
              "tribeId" to tribe.id,
              "caseId" to case1Id,
              "caseMemberId" to cmId,
              "memberId" to p.id,
              "ownerUid" to tribe.ownerUid,
              "staffUids" to staffUids,
              "memberName" to "${p.full} ${p.father} ${p.grand}",
              "caseTitle" to "قضية صلح عشائري - حادث طريق",
              "amount" to paid,
              "paymentType" to PaymentType.PAYMENT.name,
              "paymentDateMillis" to System.currentTimeMillis() - (idx + 1) * 86_400_000L,
              "receiverName" to actorName.ifBlank { "الشيخ" },
              "receiptNumber" to "REC-D-${100 + idx}",
              "recordedByUid" to uid,
              "recordedByName" to actorName.ifBlank { "الشيخ" },
              "demoData" to true,
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
        }
      }

      // Case 2: مفتوحة حديثاً (معظمها غير مدفوع)
      val case2Id = "demo_case_2"
      val c2Members = listOf(5, 9, 13, 17)
      val c2Shares = listOf(500_000L, 500_000L, 500_000L, 500_000L)
      val c2Paid = listOf(250_000L, 0L, 0L, 0L)
      batch.set(
        db.collection("cases").document(case2Id),
        mapOf(
          "tribeId" to tribe.id,
          "ownerUid" to tribe.ownerUid,
          "staffUids" to staffUids,
          "referenceNumber" to "DY-DEMO-002",
          "title" to "دية تسوية نزاع زراعي",
          "description" to "قضية مفتوحة بانتظار استكمال التحصيل.",
          "targetAmount" to 2_000_000L,
          "totalSharesAmount" to 2_000_000L,
          "totalCollectedAmount" to 250_000L,
          "includedCount" to 4L,
          "status" to CaseStatus.OPEN.name,
          "demoData" to true,
          "createdByUid" to uid,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      )
      c2Members.forEachIndexed { idx, pIdx ->
        val p = people[pIdx]
        val fam = demoFamilies[p.famIdx]
        val paid = c2Paid[idx]
        val share = c2Shares[idx]
        val status = if (paid > 0L) PaymentStatus.PARTIAL else PaymentStatus.UNPAID
        val cmId = "demo_cm_2_${idx + 1}"
        batch.set(
          db.collection("case_members").document(cmId),
          mapOf(
            "tribeId" to tribe.id,
            "caseId" to case2Id,
            "memberId" to p.id,
            "branchId" to branchIds[fam.branchIdx],
            "familyId" to fam.id,
            "ownerUid" to tribe.ownerUid,
            "staffUids" to staffUids,
            "memberName" to "${p.full} ${p.father} ${p.grand}",
            "branchName" to branchNames[fam.branchIdx],
            "familyName" to fam.name,
            "shareAmount" to share,
            "paidAmount" to paid,
            "remainingAmount" to (share - paid),
            "paymentStatus" to status.name,
            "demoData" to true,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        if (paid > 0L) {
          batch.set(
            db.collection("payments").document("demo_pay_2_${idx + 1}"),
            mapOf(
              "tribeId" to tribe.id,
              "caseId" to case2Id,
              "caseMemberId" to cmId,
              "memberId" to p.id,
              "ownerUid" to tribe.ownerUid,
              "staffUids" to staffUids,
              "memberName" to "${p.full} ${p.father} ${p.grand}",
              "caseTitle" to "دية تسوية نزاع زراعي",
              "amount" to paid,
              "paymentType" to PaymentType.PAYMENT.name,
              "paymentDateMillis" to System.currentTimeMillis() - 172_800_000L,
              "receiverName" to actorName.ifBlank { "الشيخ" },
              "receiptNumber" to "REC-D-201",
              "recordedByUid" to uid,
              "recordedByName" to actorName.ifBlank { "الشيخ" },
              "demoData" to true,
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
        }
      }

      // Case 3: مكتملة بالكامل
      val case3Id = "demo_case_3"
      val c3Members = listOf(2, 6, 10)
      batch.set(
        db.collection("cases").document(case3Id),
        mapOf(
          "tribeId" to tribe.id,
          "ownerUid" to tribe.ownerUid,
          "staffUids" to staffUids,
          "referenceNumber" to "DY-DEMO-003",
          "title" to "مساهمة فصل عشائري مغلق",
          "description" to "قضية مكتملة السداد بالكامل.",
          "targetAmount" to 1_500_000L,
          "totalSharesAmount" to 1_500_000L,
          "totalCollectedAmount" to 1_500_000L,
          "includedCount" to 3L,
          "status" to CaseStatus.COMPLETED.name,
          "demoData" to true,
          "createdByUid" to uid,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      )
      c3Members.forEachIndexed { idx, pIdx ->
        val p = people[pIdx]
        val fam = demoFamilies[p.famIdx]
        val cmId = "demo_cm_3_${idx + 1}"
        batch.set(
          db.collection("case_members").document(cmId),
          mapOf(
            "tribeId" to tribe.id,
            "caseId" to case3Id,
            "memberId" to p.id,
            "branchId" to branchIds[fam.branchIdx],
            "familyId" to fam.id,
            "ownerUid" to tribe.ownerUid,
            "staffUids" to staffUids,
            "memberName" to "${p.full} ${p.father} ${p.grand}",
            "branchName" to branchNames[fam.branchIdx],
            "familyName" to fam.name,
            "shareAmount" to 500_000L,
            "paidAmount" to 500_000L,
            "remainingAmount" to 0L,
            "paymentStatus" to PaymentStatus.COMPLETED.name,
            "demoData" to true,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        batch.set(
          db.collection("payments").document("demo_pay_3_${idx + 1}"),
          mapOf(
            "tribeId" to tribe.id,
            "caseId" to case3Id,
            "caseMemberId" to cmId,
            "memberId" to p.id,
            "ownerUid" to tribe.ownerUid,
            "staffUids" to staffUids,
            "memberName" to "${p.full} ${p.father} ${p.grand}",
            "caseTitle" to "مساهمة فصل عشائري مغلق",
            "amount" to 500_000L,
            "paymentType" to PaymentType.PAYMENT.name,
            "paymentDateMillis" to System.currentTimeMillis() - 604_800_000L,
            "receiverName" to actorName.ifBlank { "الشيخ" },
            "receiptNumber" to "REC-D-30${idx + 1}",
            "recordedByUid" to uid,
            "recordedByName" to actorName.ifBlank { "الشيخ" },
            "demoData" to true,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
      }

      // Audit log
      batch.set(
        db.collection("audit_logs").document(),
        mapOf(
          "tribeId" to tribe.id,
          "ownerUid" to tribe.ownerUid,
          "staffUids" to staffUids,
          "actorUid" to uid,
          "actorName" to actorName.ifBlank { "الشيخ" }.take(120),
          "actionType" to "DEMO_SEED",
          "entityType" to "SYSTEM",
          "entityId" to tribe.id,
          "summary" to "تحميل بيانات تجريبية (3 أفخاذ، 5 عوائل، 20 فرداً، 3 ديات)",
          "createdAt" to FieldValue.serverTimestamp(),
        )
      )

      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "demo_seed")
      Result.failure(e)
    }
  }

  suspend fun clearDemoData(tribe: Tribe, actorName: String): Result<Int> {
    return try {
      val uid = auth.currentUser?.uid ?: error("يجب تسجيل الدخول أولاً.")
      val staffUids = (tribe.staffUids + tribe.ownerUid).distinct().take(50)
      var deletedCount = 0
      val collections = listOf("payments", "case_members", "cases", "members", "families", "branches")
      for (col in collections) {
        val snap = db.collection(col)
          .whereArrayContains("staffUids", tribe.ownerUid)
          .get()
          .await()
        val demoDocs = snap.documents.filter { it.getBoolean("demoData") == true }
        demoDocs.chunked(400).forEach { chunk ->
          val batch = db.batch()
          chunk.forEach { batch.delete(it.reference) }
          batch.commit().await()
          deletedCount += chunk.size
        }
      }

      db.collection("audit_logs").document().set(
        mapOf(
          "tribeId" to tribe.id,
          "ownerUid" to tribe.ownerUid,
          "staffUids" to staffUids,
          "actorUid" to uid,
          "actorName" to actorName.ifBlank { "الشيخ" }.take(120),
          "actionType" to "DEMO_CLEAR",
          "entityType" to "SYSTEM",
          "entityId" to tribe.id,
          "summary" to "حذف كافة البيانات التجريبية ($deletedCount سجل)",
          "createdAt" to FieldValue.serverTimestamp(),
        )
      ).await()

      Result.success(deletedCount)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, "demo_clear")
      Result.failure(e)
    }
  }
}
