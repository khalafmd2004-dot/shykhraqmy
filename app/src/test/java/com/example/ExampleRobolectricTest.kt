package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.data.DiwanRepository
import com.example.model.Branch
import com.example.model.CaseMember
import com.example.model.CaseStatus
import com.example.model.DiyahCase
import com.example.model.Family
import com.example.model.Member
import com.example.model.MemberStatus
import com.example.model.PaymentStatus
import com.example.model.Tribe
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.model.UserStatus
import com.example.ui.components.ParticipantSelectorPanel
import com.example.ui.screens.CaseDetailScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.theme.AlSheikhTheme
import com.example.util.DiyahMath
import com.example.util.DiyahParticipantSelection
import com.example.viewmodel.DashboardMetrics
import com.example.viewmodel.DiwanViewModel
import com.example.viewmodel.DiwanWorkspaceData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun `read strings and icon resources from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    assertEquals("الشيخ", context.getString(R.string.app_name))
    assertEquals("الرئيسية", context.getString(R.string.nav_dashboard))
    assertEquals("الأفخاذ", context.getString(R.string.nav_branches))
    assertEquals("الأفراد", context.getString(R.string.nav_members))
    assertEquals("الديات", context.getString(R.string.nav_cases))
    assertEquals("التقارير", context.getString(R.string.nav_reports))
    assertEquals("ai-studio-android-6bd4a74e-0998-4d50-8b85-f6054cc532d0", context.getString(R.string.firestore_database_id))

    assertNotNull(context.getDrawable(R.drawable.alsheikh_emblem_v2))
    assertNotNull(context.getDrawable(R.mipmap.ic_launcher))
    assertNotNull(context.getDrawable(R.mipmap.ic_launcher_round))
  }

  @Test
  fun `dashboard renders concise 7 metrics and 3 quick actions`() {
    val data = DiwanWorkspaceData(
      profile = UserProfile(
        id = "uid-1",
        email = "khalafkdp@gmail.com",
        displayName = "الشيخ خلف",
        role = UserRole.SHEIKH.name,
        status = UserStatus.ACTIVE.name,
      ),
      tribe = Tribe(id = "main_diwan", name = "ديوان العشيرة الرئيسي"),
      cases = listOf(
        DiyahCase(
          id = "c1",
          referenceNumber = "DY-2026-001",
          title = "دية صلح عشائري",
          targetAmount = 10_000_000L,
          totalCollectedAmount = 6_000_000L,
          includedCount = 25L,
          status = CaseStatus.OPEN.name,
        )
      ),
      metrics = DashboardMetrics(
        totalActiveMembers = 120,
        totalBranches = 4,
        totalFamilies = 15,
        adultsCount = 85,
        minorsCount = 35,
        openCasesCount = 1,
        totalRequiredAmount = 10_000_000L,
        totalCollectedAmount = 6_000_000L,
        totalRemainingAmount = 4_000_000L,
      ),
    )

    composeRule.setContent {
      AlSheikhTheme(darkTheme = false) {
        DashboardScreen(
          data = data,
          onOpenGlobalSearch = {},
          onOpenAddMember = {},
          onOpenCreateCase = {},
          onSeedDemoData = {},
          onOpenBranchesTab = {},
          onOpenFamiliesTab = {},
          onOpenMembersTab = {},
          onOpenCasesTab = {},
        )
      }
    }

    composeRule.onNodeWithText("مرحباً، الشيخ خلف").assertIsDisplayed()
    composeRule.onNodeWithTag("dashboard_quick_search").assertIsDisplayed()
    composeRule.onNodeWithTag("quick_add_member").assertIsDisplayed()
    composeRule.onNodeWithTag("quick_create_case").assertIsDisplayed()
    composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("عدد الأفخاذ"))
    composeRule.onNodeWithText("عدد الأفخاذ").assertIsDisplayed()
    composeRule.onNodeWithText("عدد العوائل").assertIsDisplayed()
    composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("عدد الأفراد"))
    composeRule.onNodeWithText("عدد الأفراد").assertIsDisplayed()
    composeRule.onNodeWithText("الديات النشطة").assertIsDisplayed()
    composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("إجمالي المبالغ المطلوبة"))
    composeRule.onNodeWithText("إجمالي المبالغ المطلوبة").assertIsDisplayed()
    composeRule.onNodeWithText("المبالغ المحصلة").assertIsDisplayed()
    composeRule.onNodeWithText("المبالغ المتبقية").assertIsDisplayed()
  }

  @Test
  fun `participant selection combines all modes without duplicates and supports manual exclusion`() {
    val members = listOf(
      Member(id = "m1", branchId = "b1", familyId = "f1", fullName = "أحمد", status = MemberStatus.ACTIVE.name),
      Member(id = "m2", branchId = "b1", familyId = "f2", fullName = "باسم", status = MemberStatus.ACTIVE.name),
      Member(id = "m3", branchId = "b2", familyId = "f3", fullName = "جاسم", status = MemberStatus.ACTIVE.name),
      Member(id = "m4", branchId = "b2", familyId = "f4", fullName = "حيدر", status = MemberStatus.ACTIVE.name),
      Member(id = "m5", branchId = "b2", familyId = "f4", fullName = "خالد", status = MemberStatus.ARCHIVED.name),
    )

    // Combine branch b1 (m1,m2) + family f3 (m3) + overlapping individual m1 & m3 + exclude m2
    val sel = DiyahParticipantSelection(
      selectAllActive = false,
      selectedBranchIds = setOf("b1"),
      selectedFamilyIds = setOf("f3"),
      selectedIndividualIds = setOf("m1", "m3"),
      manuallyExcludedIds = setOf("m2"),
    )
    val resolved = sel.resolveIncludedMembers(members)
    assertEquals(listOf("m1", "m3"), resolved.map { it.id })

    // Select all active with exclusion of m4 -> m1, m2, m3 (m5 archived is excluded automatically)
    val allSel = DiyahParticipantSelection(
      selectAllActive = true,
      manuallyExcludedIds = setOf("m4"),
    )
    assertEquals(listOf("m1", "m2", "m3"), allSel.resolveIncludedMembers(members).map { it.id })
  }

  @Test
  fun `diyah math counts classifications accurately and excludes not included from totals`() {
    val diyahCase = DiyahCase(id = "c1", targetAmount = 1_500_000L)
    val rows = listOf(
      // Legacy UNPAID member (no new fields)
      CaseMember(id = "cm1", caseId = "c1", shareAmount = 300_000L, paidAmount = 0L, remainingAmount = 300_000L, paymentStatus = PaymentStatus.UNPAID.name),
      // COMPLETED
      CaseMember(id = "cm2", caseId = "c1", shareAmount = 300_000L, paidAmount = 300_000L, remainingAmount = 0L, paymentStatus = PaymentStatus.COMPLETED.name),
      // PARTIAL
      CaseMember(id = "cm3", caseId = "c1", shareAmount = 300_000L, paidAmount = 100_000L, remainingAmount = 200_000L, paymentStatus = PaymentStatus.PARTIAL.name),
      // REFUSED — still counts in remaining & included
      CaseMember(id = "cm4", caseId = "c1", shareAmount = 300_000L, paidAmount = 50_000L, remainingAmount = 250_000L, paymentStatus = PaymentStatus.REFUSED.name, refusalReason = "ممتنع"),
      // EXEMPTED — counts in included/exempted, 0 remaining
      CaseMember(id = "cm5", caseId = "c1", shareAmount = 300_000L, paidAmount = 0L, remainingAmount = 0L, paymentStatus = PaymentStatus.EXEMPTED.name, exemptionReason = "إعفاء"),
      // NOT_INCLUDED — excluded from includedCount, shares, and remaining, while preserving prior paidAmount!
      CaseMember(id = "cm6", caseId = "c1", shareAmount = 100_000L, paidAmount = 100_000L, remainingAmount = 0L, paymentStatus = PaymentStatus.NOT_INCLUDED.name),
    )

    val summary = DiyahMath.summarizeCase(diyahCase, rows)
    assertEquals(5, summary.includedCount)
    assertEquals(1, summary.completedCount)
    assertEquals(2, summary.lateCount) // UNPAID + PARTIAL (never conflated with REFUSED!)
    assertEquals(1, summary.refusedCount)
    assertEquals(1, summary.exemptedCount)
    assertEquals(1, summary.notIncludedCount)
    assertEquals(1_500_000L, summary.totalSharesAmount)
    assertEquals(550_000L, summary.totalCollectedAmount)
    assertEquals(750_000L, summary.totalRemainingAmount) // 300k + 200k + 250k
    assertFalse(summary.hasTargetMismatch)

    // Verify mismatch alert flag
    val mismatchSummary = DiyahMath.summarizeCase(diyahCase.copy(targetAmount = 2_000_000L), rows)
    assertTrue(mismatchSummary.hasTargetMismatch)
    assertEquals(-500_000L, mismatchSummary.sharesTargetDelta)
  }

  @Test
  fun `participant selector panel toggles select-all and shows final count`() {
    val branches = listOf(Branch(id = "b1", name = "فخذ البو سالم"))
    val families = listOf(Family(id = "f1", branchId = "b1", name = "عائلة جاسم"))
    val members = listOf(
      Member(id = "m1", branchId = "b1", familyId = "f1", fullName = "علي", fatherName = "حسن", grandFatherName = "جاسم", status = MemberStatus.ACTIVE.name),
      Member(id = "m2", branchId = "b1", familyId = "f1", fullName = "محمد", fatherName = "علي", grandFatherName = "جاسم", status = MemberStatus.ACTIVE.name),
    )

    composeRule.setContent {
      AlSheikhTheme(darkTheme = false) {
        var selection = DiyahParticipantSelection(selectedBranchIds = setOf("b1"))
        ParticipantSelectorPanel(
          eligibleMembers = members,
          branches = branches,
          families = families,
          branchesById = branches.associateBy { it.id },
          familiesById = families.associateBy { it.id },
          selection = selection,
          onSelectionChange = { selection = it },
        )
      }
    }

    composeRule.onNodeWithText("المشمولون: 2 فرد").assertIsDisplayed()
    composeRule.onNodeWithTag("selector_tab_final_list").performClick()
    composeRule.onNodeWithText("علي حسن جاسم").assertIsDisplayed()
  }

  @Test
  fun `platform sheikhs screen is locked for non-owner sheikhs`() {
    val nonOwnerData = DiwanWorkspaceData(
      profile = UserProfile(
        id = "uid-2",
        uid = "uid-2",
        email = "other.sheikh@gmail.com",
        displayName = "الشيخ أحمد",
        role = UserRole.SHEIKH.name,
        status = UserStatus.ACTIVE.name,
      ),
      isPlatformOwner = false,
    )

    composeRule.setContent {
      AlSheikhTheme(darkTheme = false) {
        com.example.ui.screens.PlatformSheikhsScreen(
          data = nonOwnerData,
          isBusy = false,
          onCreateSheikhInvite = { _, _, _ -> },
          onRevokeInvite = {},
          onToggleSheikhStatus = { _, _ -> },
          onBack = {},
        )
      }
    }

    composeRule.onNodeWithText("نافذة حصرية لمالك التطبيق").assertIsDisplayed()
  }

  @Test
  fun `platform sheikhs screen shows exclusive controls and invite dialog for owner`() {
    val ownerData = DiwanWorkspaceData(
      profile = UserProfile(
        id = "uid-1",
        uid = "uid-1",
        email = "khalafkdp@gmail.com",
        displayName = "الشيخ خلف",
        role = UserRole.SHEIKH.name,
        status = UserStatus.ACTIVE.name,
      ),
      isPlatformOwner = true,
      teamInvites = listOf(
        com.example.model.StaffInvite(
          id = "inv_1",
          tribeId = "tribe_1",
          tribeName = "ديوان عشيرة البو ناصر",
          email = "nasir@gmail.com",
          staffName = "الشيخ خالد",
          role = UserRole.SHEIKH.name,
        )
      ),
    )

    composeRule.setContent {
      AlSheikhTheme(darkTheme = false) {
        com.example.ui.screens.PlatformSheikhsScreen(
          data = ownerData,
          isBusy = false,
          onCreateSheikhInvite = { _, _, _ -> },
          onRevokeInvite = {},
          onToggleSheikhStatus = { _, _ -> },
          onBack = {},
        )
      }
    }

    composeRule.onNodeWithText("بوابة تأسيس دواوين الشيوخ").assertIsDisplayed()
    composeRule.onNodeWithTag("invite_sheikh_primary_button").assertIsDisplayed()
    composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("ديوان عشيرة البو ناصر"))
    composeRule.onNodeWithText("ديوان عشيرة البو ناصر").assertIsDisplayed()
  }
}
