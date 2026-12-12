package com.example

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
import com.example.util.ClanFormatters
import com.example.util.ExportUtils
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ClanLogicUnitTest {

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
  fun ageCalculationAndAdultThreshold_workCorrectly() {
    val ref = dateMillis(2026, 6, 15)
    val birth16 = dateMillis(2010, 6, 15)
    val birth17 = dateMillis(2009, 6, 15)
    val birth18 = dateMillis(2008, 6, 15)

    assertEquals(16, ClanFormatters.calculateAgeYears(birth16, ref))
    assertFalse(ClanFormatters.isAdult(birth16, ClanFormatters.DEFAULT_ADULT_AGE_THRESHOLD, ref))

    assertEquals(17, ClanFormatters.calculateAgeYears(birth17, ref))
    assertTrue(ClanFormatters.isAdult(birth17, ClanFormatters.DEFAULT_ADULT_AGE_THRESHOLD, ref))

    assertEquals(18, ClanFormatters.calculateAgeYears(birth18, ref))
    assertTrue(ClanFormatters.isAdult(birth18, ClanFormatters.DEFAULT_ADULT_AGE_THRESHOLD, ref))

    // Legacy 18 in settings still resolves to 17 effective threshold
    assertEquals(17, ClanFormatters.effectiveAdultAgeThreshold(18L))
    assertEquals(17, ClanFormatters.effectiveAdultAgeThreshold(17L))
  }

  @Test
  fun currencyAndNumberFormatting_usesThousandsCommasAndIqd() {
    assertEquals("250,000 د.ع", ClanFormatters.formatIqd(250_000L))
    assertEquals("1,500,000 د.ع", ClanFormatters.formatIqd(1_500_000L))
    assertEquals("0 د.ع", ClanFormatters.formatIqd(0L))
  }

  @Test
  fun membershipAndCaseReferences_skipExistingIds() {
    val nextMember = ClanFormatters.generateMembershipNumber(setOf("SH-1001", "SH-1002"))
    assertEquals("SH-1003", nextMember)

    val nextCase = ClanFormatters.generateCaseReference(setOf("DY-2026-001"), year = 2026)
    assertEquals("DY-2026-002", nextCase)
  }

  @Test
  fun duplicateMemberDetection_normalizesArabicVariants() {
    val existing = listOf(
      Member(
        id = "m1",
        fullName = "أحمد حسين",
        birthDateMillis = dateMillis(1995, 3, 10),
      )
    )
    val matches = ClanFormatters.findDuplicateMembersByName(
      fullName = "احمد  حسين",
      existingMembers = existing,
    )
    assertEquals(1, matches.size)

    val nonMatch = ClanFormatters.findDuplicateMembersByName(
      fullName = "علي حسين",
      existingMembers = existing,
    )
    assertTrue(nonMatch.isEmpty())
  }

  @Test
  fun inviteDocIdForEmail_sanitizesSafely() {
    assertEquals("staff_user_gmail_com", ClanFormatters.inviteDocIdForEmail(" Staff.User@Gmail.com "))
  }

  @Test
  fun csvAndBackupExport_preserveStructuredFields() {
    val branch = Branch(id = "b1", name = "فخذ البو حسن")
    val family = Family(id = "f1", branchId = "b1", name = "آل كريم")
    val member = Member(
      id = "m1",
      branchId = "b1",
      familyId = "f1",
      membershipNumber = "SH-1001",
      fullName = "علي",
      fatherName = "كريم",
      grandFatherName = "حسن",
      birthDateMillis = dateMillis(1990, 1, 1),
      primaryPhone = "07701234567",
      status = MemberStatus.ACTIVE.name,
    )
    val caseObj = DiyahCase(
      id = "c1",
      referenceNumber = "DY-2026-001",
      title = "دية صلح عشائري",
      targetAmount = 1_000_000L,
      totalSharesAmount = 1_000_000L,
      totalCollectedAmount = 400_000L,
      includedCount = 1L,
      status = CaseStatus.OPEN.name,
    )
    val cm = CaseMember(
      id = "cm1",
      caseId = "c1",
      memberId = "m1",
      branchId = "b1",
      familyId = "f1",
      memberName = "علي كريم حسن",
      branchName = branch.name,
      familyName = family.name,
      shareAmount = 1_000_000L,
      paidAmount = 400_000L,
      remainingAmount = 600_000L,
      paymentStatus = PaymentStatus.PARTIAL.name,
    )
    val payment = Payment(
      id = "p1",
      caseId = "c1",
      caseMemberId = "cm1",
      memberId = "m1",
      memberName = "علي كريم حسن",
      caseTitle = caseObj.title,
      amount = 400_000L,
      paymentType = PaymentType.PAYMENT.name,
      paymentDateMillis = dateMillis(2026, 2, 1),
      receiverName = "أمين الصندوق",
    )

    val csv = ExportUtils.buildMembersCsv(
      members = listOf(member),
      branchesById = mapOf("b1" to branch),
      familiesById = mapOf("f1" to family),
      adultAgeThreshold = ClanFormatters.DEFAULT_ADULT_AGE_THRESHOLD,
    )
    assertTrue(csv.startsWith("\uFEFF"))
    assertTrue(csv.contains("SH-1001"))
    assertTrue(csv.contains("فخذ البو حسن"))

    val json = ExportUtils.buildFullBackupJson(
      branches = listOf(branch),
      families = listOf(family),
      members = listOf(member),
      cases = listOf(caseObj),
      caseMembers = listOf(cm),
      payments = listOf(payment),
    )
    val parsed = JSONObject(json)
    assertEquals(1, parsed.getJSONArray("branches").length())
    assertEquals(1, parsed.getJSONArray("members").length())
    assertEquals(1, parsed.getJSONArray("payments").length())
  }
}
