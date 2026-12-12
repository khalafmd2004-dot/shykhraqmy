package com.example

import com.example.data.BackupValidator
import com.example.model.Branch
import com.example.model.CaseMember
import com.example.model.CaseStatus
import com.example.model.DiyahCase
import com.example.model.Family
import com.example.model.Member
import com.example.model.Payment
import com.example.model.PaymentStatus
import com.example.model.PaymentType
import com.example.model.Tribe
import com.example.util.ClanFormatters
import com.example.util.DiyahCaseSafety
import com.example.util.DiyahMath
import com.example.util.ExportUtils
import com.example.util.FieldPatchHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase1UnitTest {

  private fun dateMillis(year: Int, month: Int, day: Int): Long =
    Calendar.getInstance().apply {
      clear()
      set(Calendar.YEAR, year)
      set(Calendar.MONTH, month - 1)
      set(Calendar.DAY_OF_MONTH, day)
      set(Calendar.HOUR_OF_DAY, 12)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis

  @Test
  fun test1_unknownBirthDateAndAgeCalculation() {
    val ref = dateMillis(2026, 6, 15)
    // 0L birthdate must not be treated as known birthdate or adult
    assertFalse(ClanFormatters.hasKnownBirthDate(0L, ref))
    assertEquals(0, ClanFormatters.calculateAgeYears(0L, ref))
    assertFalse(ClanFormatters.isAdult(0L, ClanFormatters.DEFAULT_ADULT_AGE_THRESHOLD, ref))

    // Age 16 is minor; age 17 is adult
    assertFalse(ClanFormatters.isAdult(dateMillis(2010, 1, 1), ClanFormatters.DEFAULT_ADULT_AGE_THRESHOLD, ref))
    assertTrue(ClanFormatters.isAdult(dateMillis(2009, 1, 1), ClanFormatters.DEFAULT_ADULT_AGE_THRESHOLD, ref))

    // Pre-1970 negative epoch millis (e.g. 1955-06-15) must be valid and adult
    val eldersMillis = dateMillis(1955, 6, 15)
    assertTrue(ClanFormatters.hasKnownBirthDate(eldersMillis, ref))
    assertEquals(71, ClanFormatters.calculateAgeYears(eldersMillis, ref))
    assertTrue(ClanFormatters.isAdult(eldersMillis, ClanFormatters.DEFAULT_ADULT_AGE_THRESHOLD, ref))

    // Invalid date inputs or future dates rejected by parser
    assertEquals(null, ClanFormatters.parseBirthDateInput("2040-01-01"))
    assertEquals(null, ClanFormatters.parseBirthDateInput("2025-02-31"))
    assertEquals(null, ClanFormatters.parseBirthDateInput("invalid"))
  }

  @Test
  fun test2_diyahFinancialMathSeparation() {
    val caseObj = DiyahCase(id = "c1", targetAmount = 2_000_000L)
    val cms = listOf(
      CaseMember(id = "cm1", caseId = "c1", shareAmount = 1_000_000L, paidAmount = 1_000_000L, remainingAmount = 0L, paymentStatus = PaymentStatus.COMPLETED.name),
      CaseMember(id = "cm2", caseId = "c1", shareAmount = 1_000_000L, paidAmount = 0L, remainingAmount = 1_000_000L, paymentStatus = PaymentStatus.UNPAID.name),
      CaseMember(id = "cm3", caseId = "c1", shareAmount = 500_000L, paidAmount = 0L, remainingAmount = 0L, paymentStatus = PaymentStatus.EXEMPTED.name),
      CaseMember(id = "cm4", caseId = "c1", shareAmount = 300_000L, paidAmount = 300_000L, remainingAmount = 0L, paymentStatus = PaymentStatus.NOT_INCLUDED.name),
    )
    val summary = DiyahMath.summarizeCase(caseObj, cms)
    assertEquals(2, summary.includedCount)
    assertEquals(1, summary.exemptedCount)
    assertEquals(1, summary.notIncludedCount)
    assertEquals(2_000_000L, summary.totalSharesAmount)
    assertEquals(1_000_000L, summary.totalCollectedAmount)
    assertEquals(500_000L, summary.totalExemptedAmount)
    assertEquals(1_000_000L, summary.totalRemainingAmount)
    assertEquals(300_000L, summary.excludedPaidAmount)
  }

  @Test
  fun test3_fieldPatchHelperClearing() {
    val blankPatch = FieldPatchHelper.optionalPatch("   ", 100)
    assertTrue(blankPatch is com.example.util.OptionalFieldPatch.DeleteField)

    val validPatch = FieldPatchHelper.optionalPatch("  ملاحظة هامة  ", 100)
    assertTrue(validPatch is com.example.util.OptionalFieldPatch.SetValue)
    assertEquals("ملاحظة هامة", (validPatch as com.example.util.OptionalFieldPatch.SetValue).value)

    assertEquals("", FieldPatchHelper.sanitizeTribeDescription(null))
    assertEquals("ديوان", FieldPatchHelper.sanitizeTribeDescription(" ديوان "))
  }

  @Test
  fun test4_diyahCaseSafetyCancellationRules() {
    val caseOpen = DiyahCase(id = "c1", status = CaseStatus.OPEN.name, totalCollectedAmount = 0L)
    val eligible = DiyahCaseSafety.evaluateCancelEligibility(
      diyahCase = caseOpen,
      caseMembers = emptyList(),
      payments = emptyList(),
      isSheikhOwner = true,
    )
    assertTrue(eligible.canCancel)

    // Blocked if collections or payments exist
    val blockedByPayment = DiyahCaseSafety.evaluateCancelEligibility(
      diyahCase = caseOpen,
      caseMembers = emptyList(),
      payments = listOf(Payment(id = "p1", caseId = "c1", amount = 50_000L)),
      isSheikhOwner = true,
    )
    assertFalse(blockedByPayment.canCancel)
    assertNotNull(blockedByPayment.blockingReason)

    // Blocked if non-owner
    val blockedByRole = DiyahCaseSafety.evaluateCancelEligibility(
      diyahCase = caseOpen,
      caseMembers = emptyList(),
      payments = emptyList(),
      isSheikhOwner = false,
    )
    assertFalse(blockedByRole.canCancel)
  }

  @Test
  fun test5_exportUtilsAndBackupValidatorVersion2() {
    val branch = Branch(id = "b1", tribeId = "t1", ownerUid = "u1", name = "الفخذ الأول")
    val family = Family(id = "f1", tribeId = "t1", branchId = "b1", ownerUid = "u1", name = "العائلة الأولى")
    val member = Member(
      id = "m1",
      tribeId = "t1",
      branchId = "b1",
      familyId = "f1",
      ownerUid = "u1",
      membershipNumber = "SH-1001",
      fullName = "محمد",
      fatherName = "علي",
      grandFatherName = "حسن",
      birthDateMillis = 0L, // unknown birthdate
      primaryPhone = "07700000000",
    )
    val caseObj = DiyahCase(id = "c1", tribeId = "t1", ownerUid = "u1", referenceNumber = "DY-2026-001", title = "دية", targetAmount = 100_000L)
    val cm = CaseMember(id = "cm1", tribeId = "t1", caseId = "c1", memberId = "m1", branchId = "b1", familyId = "f1", ownerUid = "u1", memberName = "محمد علي حسن", branchName = "الفخذ الأول", familyName = "العائلة الأولى", shareAmount = 100_000L, remainingAmount = 100_000L)

    val csv = ExportUtils.buildMembersCsv(listOf(member), mapOf("b1" to branch), mapOf("f1" to family), 17)
    assertTrue(csv.contains("غير محدد"))
    assertTrue(csv.contains("غير محدد التاريخ"))

    val json = ExportUtils.buildFullBackupJson(
      branches = listOf(branch),
      families = listOf(family),
      members = listOf(member),
      cases = listOf(caseObj),
      caseMembers = listOf(cm),
      payments = emptyList(),
      tribe = Tribe(id = "t1", name = "العشيرة"),
      settings = com.example.model.AppSettings(id = "s1", tribeId = "t1"),
      auditLogs = emptyList(),
    )

    val previewRes = BackupValidator.parsePreview(json)
    assertTrue(previewRes.isSuccess)
    val preview = previewRes.getOrNull()
    assertNotNull(preview)
    assertEquals(2, preview?.schemaVersion)
    assertTrue(preview?.includesTribeProfile == true)
  }
}
