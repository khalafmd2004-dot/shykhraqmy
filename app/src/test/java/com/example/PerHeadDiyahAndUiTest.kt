package com.example

import android.content.Context
import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.BackupExistingState
import com.example.data.BackupValidator
import com.example.data.DiwanRepository
import com.example.data.RestoreWriteOp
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
import com.example.ui.AuthenticatedShell
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CaseDetailScreen
import com.example.ui.screens.ClanScreen
import com.example.ui.screens.ClanTabMode
import com.example.ui.screens.CreateCaseScreen
import com.example.ui.screens.DirectoryScreen
import com.example.ui.screens.MemberFormDialog
import com.example.ui.screens.MemberProfileScreen
import com.example.ui.screens.RecordPaymentDialog
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsBackupScreen
import com.example.ui.theme.AlSheikhTheme
import com.example.update.AppReleaseRepository
import com.example.util.DiyahMath
import com.example.util.DiyahParticipantSelection
import com.example.util.ExportUtils
import com.example.viewmodel.AppUpdateViewModel
import com.example.viewmodel.DiwanViewModel
import com.example.viewmodel.DiwanWorkspaceData
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PerHeadDiyahAndUiTest {

  @get:Rule
  val composeRule = createComposeRule()

  private fun ensureFirebase(context: Context) {
    if (FirebaseApp.getApps(context).isEmpty()) {
      FirebaseApp.initializeApp(
        context,
        FirebaseOptions.Builder()
          .setApplicationId("1:1234567890:android:abcdef123456")
          .setProjectId("alsheikh-test-project")
          .setApiKey("AIzaSyDummyKeyForUnitTestsOnly123456")
          .build(),
      )
    }
  }

  private fun buildSampleWorkspace(): DiwanWorkspaceData {
    val branches = listOf(Branch(id = "b1", name = "فخذ البو سالم"))
    val families = listOf(
      Family(id = "f1", branchId = "b1", name = "عائلة جاسم"),
      Family(id = "f2", branchId = "b1", name = "عائلة كريم"),
    )
    val members = listOf(
      Member(id = "m1", branchId = "b1", familyId = "f1", membershipNumber = "SH-1001", fullName = "أحمد", fatherName = "جاسم", grandFatherName = "سالم", birthDateMillis = 631152000000L, primaryPhone = "07701111111", status = MemberStatus.ACTIVE.name),
      Member(id = "m2", branchId = "b1", familyId = "f1", membershipNumber = "SH-1002", fullName = "باسم", fatherName = "جاسم", grandFatherName = "سالم", birthDateMillis = 662688000000L, primaryPhone = "07702222222", status = MemberStatus.ACTIVE.name),
      Member(id = "m3", branchId = "b1", familyId = "f2", membershipNumber = "SH-1003", fullName = "حيدر", fatherName = "كريم", grandFatherName = "سالم", birthDateMillis = 694224000000L, primaryPhone = "07703333333", status = MemberStatus.ACTIVE.name),
      Member(id = "m4", branchId = "b1", familyId = "f2", membershipNumber = "SH-1004", fullName = "زيد", fatherName = "كريم", grandFatherName = "سالم", birthDateMillis = 725846400000L, primaryPhone = "07704444444", status = MemberStatus.ACTIVE.name),
    )
    val caseObj = DiyahCase(
      id = "c1",
      referenceNumber = "DY-2026-001",
      title = "دية صلح عشائري",
      targetAmount = 400_000L,
      totalSharesAmount = 300_000L,
      totalCollectedAmount = 100_000L,
      includedCount = 3L,
      status = CaseStatus.OPEN.name,
    )
    val caseMembers = listOf(
      CaseMember(id = "cm1", caseId = "c1", memberId = "m1", branchId = "b1", familyId = "f1", memberName = "أحمد جاسم سالم", branchName = "فخذ البو سالم", familyName = "عائلة جاسم", shareAmount = 100_000L, paidAmount = 100_000L, remainingAmount = 0L, paymentStatus = PaymentStatus.COMPLETED.name),
      CaseMember(id = "cm2", caseId = "c1", memberId = "m2", branchId = "b1", familyId = "f1", memberName = "باسم جاسم سالم", branchName = "فخذ البو سالم", familyName = "عائلة جاسم", shareAmount = 100_000L, paidAmount = 0L, remainingAmount = 100_000L, paymentStatus = PaymentStatus.REFUSED.name, refusalReason = "ممتنع"),
      CaseMember(id = "cm3", caseId = "c1", memberId = "m3", branchId = "b1", familyId = "f2", memberName = "حيدر كريم سالم", branchName = "فخذ البو سالم", familyName = "عائلة كريم", shareAmount = 100_000L, paidAmount = 0L, remainingAmount = 100_000L, paymentStatus = PaymentStatus.UNPAID.name),
      CaseMember(id = "cm4", caseId = "c1", memberId = "m4", branchId = "b1", familyId = "f2", memberName = "زيد كريم سالم", branchName = "فخذ البو سالم", familyName = "عائلة كريم", shareAmount = 100_000L, paidAmount = 0L, remainingAmount = 0L, paymentStatus = PaymentStatus.EXEMPTED.name, exemptionReason = "معفي"),
    )
    return DiwanWorkspaceData(
      profile = UserProfile(
        id = "uid-1",
        uid = "uid-1",
        email = "khalafkdp@gmail.com",
        displayName = "الشيخ خلف",
        role = UserRole.SHEIKH.name,
        status = UserStatus.ACTIVE.name,
      ),
      tribe = Tribe(id = "main_diwan", name = "ديوان العشيرة", description = "الديوان الرسمي"),
      branches = branches,
      families = families,
      members = members,
      cases = listOf(caseObj),
      caseMembers = caseMembers,
    )
  }

  @Test
  fun perHeadCalculator_tenMillionAcross100Members_ignoresFamilyCount() {
    val members25Families = (1..100).map { i ->
      Member(
        id = "m_$i",
        branchId = "b_${((i - 1) / 25) + 1}",
        familyId = "f_${((i - 1) / 4) + 1}", // 25 families of 4 members each
        fullName = "فرد $i",
        status = MemberStatus.ACTIVE.name,
      )
    }
    val dist25 = DiyahMath.distributePerHead(10_000_000L, members25Families)
    assertEquals(100, dist25.size)
    assertTrue(dist25.values.all { it == 100_000L })
    assertEquals(10_000_000L, dist25.values.sum())

    // Same 100 individuals across 5 families (uneven family sizes) -> strictly identical 100,000 IQD per head!
    val members5Families = (1..100).map { i ->
      Member(
        id = "m_$i",
        branchId = "b_1",
        familyId = when {
          i <= 60 -> "f_large"
          i <= 80 -> "f_med"
          i <= 90 -> "f_small1"
          i <= 95 -> "f_small2"
          else -> "f_small3"
        },
        fullName = "فرد $i",
        status = MemberStatus.ACTIVE.name,
      )
    }
    val dist5 = DiyahMath.distributePerHead(10_000_000L, members5Families)
    assertEquals(100, dist5.size)
    assertTrue(dist5.values.all { it == 100_000L })
    assertEquals(10_000_000L, dist5.values.sum())
  }

  @Test
  fun perHeadCalculator_remainderDistributedDeterministicallyAndDeduplicates() {
    val adultBirth = 631152000000L // 1990
    val members = listOf(
      Member(id = "m1", branchId = "b1", familyId = "f1", fullName = "أحمد", birthDateMillis = adultBirth, status = MemberStatus.ACTIVE.name),
      Member(id = "m2", branchId = "b1", familyId = "f1", fullName = "باسم", birthDateMillis = adultBirth, status = MemberStatus.ACTIVE.name),
      Member(id = "m3", branchId = "b1", familyId = "f1", fullName = "جاسم", birthDateMillis = adultBirth, status = MemberStatus.ACTIVE.name),
      Member(id = "m1", branchId = "b1", familyId = "f1", fullName = "أحمد", birthDateMillis = adultBirth, status = MemberStatus.ACTIVE.name), // duplicate
    )
    val dist = DiyahMath.distributePerHead(10_000_000L, members)
    assertEquals(3, dist.size)
    assertEquals(10_000_000L, dist.values.sum())
    assertEquals(3_333_334L, dist.values.max())
    assertEquals(3_333_333L, dist.values.min())

    val selection = DiyahParticipantSelection(
      selectedBranchIds = setOf("b1"),
      selectedFamilyIds = setOf("f1"),
      selectedIndividualIds = setOf("m1", "m2"),
    )
    val resolved = selection.resolveIncludedMembers(members)
    assertEquals(3, resolved.size)
  }

  @Test
  fun perHeadCalculator_refusedStaysCounted_exemptedAndNotIncludedExcluded_preservesPriorPayments() {
    val diyahCase = DiyahCase(id = "c1", targetAmount = 400_000L)
    val rows = listOf(
      CaseMember(id = "cm1", caseId = "c1", shareAmount = 100_000L, paidAmount = 100_000L, remainingAmount = 0L, paymentStatus = PaymentStatus.COMPLETED.name),
      CaseMember(id = "cm2", caseId = "c1", shareAmount = 100_000L, paidAmount = 20_000L, remainingAmount = 80_000L, paymentStatus = PaymentStatus.REFUSED.name),
      CaseMember(id = "cm3", caseId = "c1", shareAmount = 100_000L, paidAmount = 30_000L, remainingAmount = 0L, paymentStatus = PaymentStatus.EXEMPTED.name),
      CaseMember(id = "cm4", caseId = "c1", shareAmount = 100_000L, paidAmount = 40_000L, remainingAmount = 0L, paymentStatus = PaymentStatus.NOT_INCLUDED.name),
    )

    val summary = DiyahMath.summarizeCase(diyahCase, rows)
    assertEquals(2, summary.includedCount) // cm1 + cm2 (REFUSED stays counted)
    assertEquals(1, summary.refusedCount)
    assertEquals(1, summary.exemptedCount)
    assertEquals(1, summary.notIncludedCount)
    assertEquals(200_000L, summary.totalSharesAmount)
    assertEquals(120_000L, summary.totalCollectedAmount) // 100k + 20k
    assertEquals(80_000L, summary.totalRemainingAmount) // REFUSED remaining stays active
    assertEquals(80_000L, summary.refusedRemainingAmount)
    assertEquals(70_000L, summary.totalExemptedAmount) // 100k - 30k paid before exemption
    assertEquals(30_000L, summary.exemptedPaidAmount)
    assertEquals(40_000L, summary.excludedPaidAmount)
    assertEquals(100_000L, summary.averagePerHeadShare)

    val ws = DiyahMath.summarizeWorkspace(listOf(diyahCase), rows)
    assertEquals(70_000L, ws.excludedPaidAmount) // exemptedPaidAmount + excludedPaidAmount
    assertEquals(120_000L, ws.totalCollectedAmount)
    assertEquals(80_000L, ws.totalRemainingAmount)

    val csv = ExportUtils.buildCaseStatementCsv(diyahCase, rows)
    assertTrue(csv.contains("عدد الرؤوس المشمولة"))
    assertTrue(csv.contains("حصة الفرد"))
    assertTrue(csv.contains("عدد الممتنعين"))
    assertTrue(csv.contains("عدد المعفيين"))
    assertTrue(csv.contains("عدد غير الداخلين"))
    assertTrue(csv.contains("إجمالي المحصل"))
    assertTrue(csv.contains("المتبقي الفعلي"))
  }

  @Test
  fun createCaseScreen_threeStepPerHeadDistribution_displaysPerHeadCard() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    ensureFirebase(context)
    val data = buildSampleWorkspace()
    val vm = DiwanViewModel(DiwanRepository(context), "uid-1", "khalafkdp@gmail.com", "الشيخ خلف")

    composeRule.setContent {
      AlSheikhTheme(darkTheme = false) {
        CreateCaseScreen(
          data = data,
          viewModel = vm,
          isBusy = false,
          onBack = {},
          onCaseCreated = {},
        )
      }
    }

    composeRule.onNodeWithTag("case_title_input").performTextInput("دية صلح")
    composeRule.onNodeWithTag("case_target_input").performTextInput("400000")
    composeRule.onNodeWithTag("case_step1_next").performClick()

    // Step 2: Select branch "فخذ البو سالم" (resolves to 4 active individual heads)
    composeRule.onNodeWithText("فخذ البو سالم").performClick()
    composeRule.onNodeWithTag("case_step2_next").performClick()

    // Step 3: Per-head card shows 4 heads & 100,000 IQD per head
    composeRule.onNodeWithTag("per_head_summary_card").assertIsDisplayed()
    composeRule.onNodeWithTag("split_equal_share_button").assertIsDisplayed()
    composeRule.onNodeWithText("4 رأس").performScrollTo().assertIsDisplayed()
  }

  @Test
  @Config(qualifiers = "w411dp-h891dp")
  fun caseDetailScreen_displaysAllRequiredPerHeadMetricsAndRecalculateAction() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    ensureFirebase(context)
    val data = buildSampleWorkspace()
    val vm = DiwanViewModel(DiwanRepository(context), "uid-1", "khalafkdp@gmail.com", "الشيخ خلف")

    composeRule.setContent {
      AlSheikhTheme(darkTheme = false) {
        CaseDetailScreen(
          caseId = "c1",
          data = data,
          viewModel = vm,
          isBusy = false,
          onBack = {},
          onOpenMemberDetail = {},
          onShowMessage = {},
        )
      }
    }

    composeRule.onNodeWithText("المبلغ الإجمالي").assertIsDisplayed()
    composeRule.onNodeWithText("عدد الرؤوس المشمولة").assertIsDisplayed()
    composeRule.onNodeWithText("حصة الفرد").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithText("إجمالي المحصل").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithText("المتبقي الفعلي").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithText("الممتنعون: 1").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithText("المعفيون: 1").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithText("غير الداخلين: 0").performScrollTo().assertIsDisplayed()
    composeRule.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasTestTag("case_recalculate_per_head_button"))
    composeRule.onNodeWithTag("case_recalculate_per_head_button").performScrollTo().assertIsDisplayed()
  }

  @Test
  fun reportsScreen_showsPerHeadDiyahSummaryAndDateValidationError() {
    val data = buildSampleWorkspace()
    composeRule.setContent {
      AlSheikhTheme(darkTheme = false) {
        ReportsScreen(
          data = data,
          showTopBar = true,
          onBack = {},
          onShowMessage = {},
        )
      }
    }

    composeRule.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasTestTag("report_tab_DIYAH"))
    composeRule.onNodeWithTag("report_tab_DIYAH").performClick()
    composeRule.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("عدد الرؤوس المشمولة"))
    composeRule.onNodeWithText("عدد الرؤوس المشمولة").assertIsDisplayed()
    composeRule.onNodeWithText("حصة الفرد").assertIsDisplayed()

    composeRule.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasTestTag("report_tab_PAYMENTS"))
    composeRule.onNodeWithTag("report_tab_PAYMENTS").performClick()
    composeRule.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasTestTag("report_from_date_input"))
    composeRule.onNodeWithTag("report_from_date_input").performTextInput("bad-date")
    composeRule.onNodeWithTag("report_date_error").performScrollTo().assertIsDisplayed()
  }

  @Test
  fun clanScreen_memberFormIncludesBirthDatePickerAndUnknownCheckbox() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    ensureFirebase(context)
    val data = buildSampleWorkspace()
    val vm = DiwanViewModel(DiwanRepository(context), "uid-1", "khalafkdp@gmail.com", "الشيخ خلف")

    composeRule.setContent {
      AlSheikhTheme(darkTheme = false) {
        ClanScreen(
          data = data,
          viewModel = vm,
          initialTab = ClanTabMode.MEMBERS,
          openAddMemberOnLaunch = true,
          onOpenMemberDetail = {},
        )
      }
    }

    composeRule.onNodeWithTag("member_birthdate_picker_button").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("member_birthdate_unknown_checkbox").performScrollTo().performClick()
    assertTrue(composeRule.onAllNodesWithText("غير محدد التاريخ").fetchSemanticsNodes().isNotEmpty())
  }

  @Test
  fun settingsAndAuthScreens_renderKeyControlsCleanly() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    ensureFirebase(context)
    val data = buildSampleWorkspace()
    val vm = DiwanViewModel(DiwanRepository(context), "uid-1", "khalafkdp@gmail.com", "الشيخ خلف")

    composeRule.setContent {
      AlSheikhTheme(darkTheme = false) {
        SettingsBackupScreen(
          data = data,
          viewModel = vm,
          isBusy = false,
          onBack = {},
          onShowMessage = {},
        )
      }
    }

    composeRule.onNodeWithTag("settings_tribe_name").assertIsDisplayed()
    composeRule.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasTestTag("export_backup_button"))
    composeRule.onNodeWithTag("export_backup_button").assertIsDisplayed()
    composeRule.onNodeWithTag("restore_backup_button").assertIsDisplayed()
    assertFalse(data.branches.isEmpty())
  }

  @Test
  fun authScreen_rendersGoogleSignInButton() {
    composeRule.setContent {
      AlSheikhTheme(darkTheme = false) {
        AuthScreen(onAuthSuccess = {})
      }
    }
    composeRule.onNodeWithTag("google_sign_in_button").assertIsDisplayed()
  }

  @Test
  fun navigationShell_switchesAcrossAllFourSectionsAndSubScreens() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    ensureFirebase(context)
    val data = buildSampleWorkspace()
    val vm = DiwanViewModel(DiwanRepository(context), "uid-1", "khalafkdp@gmail.com", "الشيخ خلف")
    val updateVm = AppUpdateViewModel(AppReleaseRepository(context), "uid-1", "khalafkdp@gmail.com", "الشيخ خلف")
    val snackbarHostState = SnackbarHostState()

    composeRule.setContent {
      AlSheikhTheme(darkTheme = false) {
        AuthenticatedShell(
          data = data,
          viewModel = vm,
          appUpdateViewModel = updateVm,
          isBusy = false,
          snackbarHostState = snackbarHostState,
          currentSnackbarIsError = false,
          onResetSnackbarStyle = {},
          onSignOut = {},
        )
      }
    }

    // 1. Dashboard starts visible
    composeRule.onNodeWithTag("nav_dashboard").assertIsDisplayed()
    composeRule.onNodeWithTag("topbar_search_button").assertIsDisplayed()

    // 2. Navigate to Clan tab
    composeRule.onNodeWithTag("nav_clan").performClick()
    composeRule.onNodeWithTag("clan_search_input").assertIsDisplayed()

    // 3. Navigate to Cases tab
    composeRule.onNodeWithTag("nav_cases").performClick()
    composeRule.onNodeWithTag("case_card_c1").assertIsDisplayed()

    // 4. Navigate to More tab and open Reports sub-screen
    composeRule.onNodeWithTag("nav_more").performClick()
    composeRule.onNodeWithTag("more_reports_tile").assertIsDisplayed().performClick()
    composeRule.onNodeWithTag("report_tab_DIYAH").assertIsDisplayed()
  }

  @Test
  fun recordPaymentDialog_supportsPartialPaymentAndBlocksOverpayment() {
    val cm = CaseMember(
      id = "cm1",
      caseId = "c1",
      memberId = "m1",
      memberName = "أحمد علي",
      shareAmount = 100_000L,
      paidAmount = 0L,
      remainingAmount = 100_000L,
      paymentStatus = PaymentStatus.UNPAID.name,
    )
    var savedAmount: Long? = null

    composeRule.setContent {
      AlSheikhTheme(darkTheme = false) {
        RecordPaymentDialog(
          caseMember = cm,
          defaultReceiver = "الشيخ خلف",
          isBusy = false,
          onDismiss = {},
          onSave = { amount, _, _, _ -> savedAmount = amount },
        )
      }
    }

    // Overpayment > remainingAmount must warn & disable save
    composeRule.onNodeWithTag("payment_amount_input").performTextClearance()
    composeRule.onNodeWithTag("payment_amount_input").performTextInput("150000")
    composeRule.onNodeWithText("المبلغ يتجاوز المتبقي المستحق!").assertIsDisplayed()
    composeRule.onNodeWithTag("payment_save_button").assertIsNotEnabled()

    // Valid partial payment 40,000 IQD enables save and submits exact amount
    composeRule.onNodeWithTag("payment_amount_input").performTextClearance()
    composeRule.onNodeWithTag("payment_amount_input").performTextInput("40000")
    composeRule.onNodeWithTag("payment_save_button").assertIsEnabled().performClick()
    assertEquals(40_000L, savedAmount)

    // Verify resulting remaining & PARTIAL status calculation
    val afterPartial = cm.copy(
      paidAmount = 40_000L,
      remainingAmount = cm.shareAmount - 40_000L,
      paymentStatus = PaymentStatus.PARTIAL.name,
    )
    val summary = DiyahMath.summarizeCase(DiyahCase(id = "c1", targetAmount = 100_000L), listOf(afterPartial))
    assertEquals(40_000L, summary.totalCollectedAmount)
    assertEquals(60_000L, summary.totalRemainingAmount)
  }

  @Test
  fun archiveAndRestore_filtersAndRestoresBranchesFamiliesAndMembers() {
    val branchActive = Branch(id = "b1", name = "فخذ نشط", archived = false)
    val branchArchived = Branch(id = "b2", name = "فخذ مؤرشف", archived = true)
    val familyActive = Family(id = "f1", branchId = "b1", name = "عائلة نشطة", archived = false)
    val familyArchived = Family(id = "f2", branchId = "b1", name = "عائلة مؤرشفة", archived = true)
    val mActive = Member(id = "m1", branchId = "b1", familyId = "f1", fullName = "عضو نشط", status = MemberStatus.ACTIVE.name)
    val mArchivedMember = Member(id = "m2", branchId = "b1", familyId = "f1", fullName = "عضو مؤرشف", status = MemberStatus.ARCHIVED.name)
    val mInArchivedFamily = Member(id = "m3", branchId = "b1", familyId = "f2", fullName = "عضو عائلة مؤرشفة", status = MemberStatus.ACTIVE.name)
    val mInArchivedBranch = Member(id = "m4", branchId = "b2", familyId = "f2", fullName = "عضو فخذ مؤرشف", status = MemberStatus.ACTIVE.name)

    val allMembers = listOf(mActive, mArchivedMember, mInArchivedFamily, mInArchivedBranch)
    val branches = listOf(branchActive, branchArchived)
    val families = listOf(familyActive, familyArchived)

    val activeCandidates = DiyahParticipantSelection.filterActiveEligibleMembers(
      members = allMembers,
      branchesById = branches.associateBy { it.id },
      familiesById = families.associateBy { it.id },
    )
    assertEquals(listOf("m1"), activeCandidates.map { it.id })

    // Restoring archived branch, family & member includes them again
    val restoredBranches = branches.map { it.copy(archived = false) }.associateBy { it.id }
    val restoredFamilies = families.map { it.copy(archived = false) }.associateBy { it.id }
    val restoredMembers = allMembers.map { it.copy(status = MemberStatus.ACTIVE.name) }
    val restoredCandidates = DiyahParticipantSelection.filterActiveEligibleMembers(
      members = restoredMembers,
      branchesById = restoredBranches,
      familiesById = restoredFamilies,
    )
    assertEquals(4, restoredCandidates.size)
  }

  @Test
  fun rbacPermissions_enforceRoleAndStaffCapabilitiesInUiAndDomain() {
    val owner = UserProfile(uid = "u1", role = UserRole.SHEIKH.name, status = UserStatus.ACTIVE.name)
    assertTrue(owner.effectiveCanManageMembers)
    assertTrue(owner.effectiveCanManageCases)
    assertTrue(owner.effectiveCanRecordPayments)
    assertTrue(owner.effectiveCanViewReports)

    val restrictedStaff = UserProfile(
      uid = "u2",
      role = UserRole.ADMIN_STAFF.name,
      status = UserStatus.ACTIVE.name,
      canManageMembers = false,
      canManageCases = false,
      canRecordPayments = false,
      canViewReports = false,
    )
    assertFalse(restrictedStaff.effectiveCanManageMembers)
    assertFalse(restrictedStaff.effectiveCanManageCases)
    assertFalse(restrictedStaff.effectiveCanRecordPayments)
    assertFalse(restrictedStaff.effectiveCanViewReports)

    val suspendedOwner = owner.copy(status = UserStatus.SUSPENDED.name)
    assertEquals(UserStatus.SUSPENDED, suspendedOwner.statusEnum)
    assertFalse(suspendedOwner.isSheikhRole)
    assertFalse(suspendedOwner.effectiveCanManageCases)

    // Verify CaseDetailScreen hides case management actions for restricted staff
    val context = ApplicationProvider.getApplicationContext<Context>()
    ensureFirebase(context)
    val data = buildSampleWorkspace().copy(profile = restrictedStaff, isPlatformOwner = false)
    val vm = DiwanViewModel(DiwanRepository(context), "u2", "staff@example.com", "موظف")

    composeRule.setContent {
      AlSheikhTheme(darkTheme = false) {
        CaseDetailScreen(
          caseId = "c1",
          data = data,
          viewModel = vm,
          isBusy = false,
          onBack = {},
          onOpenMemberDetail = {},
          onShowMessage = {},
        )
      }
    }

    composeRule.onNodeWithTag("case_add_members_button").assertDoesNotExist()
    composeRule.onNodeWithTag("case_recalculate_per_head_button").assertDoesNotExist()
    composeRule.onNodeWithTag("case_edit_button").assertDoesNotExist()
  }

  @Test
  fun backupValidatorAndReportCsvExport_rejectCorruptOrEmptyAndPreservePerHeadColumns() {
    assertTrue(BackupValidator.parsePreview("{not valid json").isFailure)
    assertTrue(BackupValidator.parsePreview("{\"version\":99}").isFailure)
    assertTrue(
      BackupValidator.validateAndBuildPlan(
        jsonText = "{\"branches\":[],\"families\":[],\"members\":[],\"cases\":[]}",
        tribe = Tribe(id = "t1", ownerUid = "uid-1", name = "عشيرة"),
        actingUid = "uid-1",
        actingName = "الشيخ",
        existing = BackupExistingState(),
      ).isFailure
    )

    val data = buildSampleWorkspace()
    val csv = ExportUtils.buildCaseStatementCsv(
      diyahCase = data.cases.first(),
      caseMembers = data.caseMembers,
    )
    assertTrue(csv.contains("حصة الفرد"))
    assertTrue(csv.contains("100000"))
    assertTrue(csv.contains("ممتنع عن الدفع"))
  }

  @Test
  fun memberFormDialog_allowsSavingWithFullNameOnly_withoutFatherGrandfatherBirthdateOrPhone() {
    val data = buildSampleWorkspace()
    var savedFullName: String? = null
    var savedBirthMillis: Long? = null
    var savedPhone: String? = null

    composeRule.setContent {
      AlSheikhTheme(darkTheme = false) {
        MemberFormDialog(
          data = data,
          initial = null,
          defaultBranchId = "b1",
          defaultFamilyId = "f1",
          onDismiss = {},
          onSave = { full, birth, p1, _, _, _, _, _ ->
            savedFullName = full
            savedBirthMillis = birth
            savedPhone = p1
          },
        )
      }
    }

    composeRule.onNodeWithTag("member_father_input").assertDoesNotExist()
    composeRule.onNodeWithTag("member_grandfather_input").assertDoesNotExist()
    composeRule.onNodeWithText("رقم الهاتف الأساسي (اختياري)").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithText("رقم الهاتف الأساسي *").assertDoesNotExist()
    composeRule.onNodeWithText("سنة الميلاد (اختياري)").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithText("تاريخ الميلاد (YYYY-MM-DD) *").assertDoesNotExist()

    // Save disabled before entering mandatory full name
    composeRule.onNodeWithTag("member_save_button").assertIsNotEnabled()

    // Enter ONLY full name -> save becomes enabled without phone or birthdate
    composeRule.onNodeWithTag("member_fullname_input").performScrollTo().performTextInput("مصطفى جاسم سالم")
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("member_save_button").assertIsEnabled().performClick()
    assertEquals("مصطفى جاسم سالم", savedFullName)
    assertEquals(0L, savedBirthMillis)
    assertEquals("", savedPhone)
  }

  @Test
  fun memberFormDialog_allowsSavingWithPhone() {
    val data = buildSampleWorkspace()
    var savedFullName: String? = null
    var savedPhone: String? = null

    composeRule.setContent {
      AlSheikhTheme(darkTheme = false) {
        MemberFormDialog(
          data = data,
          initial = null,
          defaultBranchId = "b1",
          defaultFamilyId = "f1",
          onDismiss = {},
          onSave = { full, _, p1, _, _, _, _, _ ->
            savedFullName = full
            savedPhone = p1
          },
        )
      }
    }

    composeRule.onNodeWithTag("member_fullname_input").performScrollTo().performTextInput("علي كريم سالم")
    composeRule.onNodeWithTag("member_phone_input").performScrollTo().performTextInput("07701234567")
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("member_save_button").assertIsEnabled().performClick()
    assertEquals("علي كريم سالم", savedFullName)
    assertEquals("07701234567", savedPhone)
  }

  @Test
  fun memberFormDialog_editLegacyMemberCombinesFullNameAndAllowsClearingPhone() {
    val data = buildSampleWorkspace()
    val legacyMember = data.members.first() // fullName="أحمد", fatherName="جاسم", grandFatherName="سالم"
    var editedFullName: String? = null
    var editedPhone: String? = null

    composeRule.setContent {
      AlSheikhTheme(darkTheme = false) {
        MemberFormDialog(
          data = data,
          initial = legacyMember,
          defaultBranchId = legacyMember.branchId,
          defaultFamilyId = legacyMember.familyId,
          onDismiss = {},
          onSave = { full, _, p1, _, _, _, _, _ ->
            editedFullName = full
            editedPhone = p1
          },
        )
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithText("أحمد جاسم سالم").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("member_fullname_input").performScrollTo().performTextClearance()
    composeRule.onNodeWithTag("member_fullname_input").performScrollTo().performTextInput("أحمد جاسم سالم الخفاجي")
    composeRule.onNodeWithTag("member_phone_input").performScrollTo().performTextClearance()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("member_save_button").assertIsEnabled().performClick()
    assertEquals("أحمد جاسم سالم الخفاجي", editedFullName)
    assertEquals("", editedPhone)
  }

  @Test
  fun memberFormDialog_andViewModel_preventDuplicateMemberNames() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    ensureFirebase(context)
    val data = buildSampleWorkspace()
    val vm = DiwanViewModel(DiwanRepository(context), "uid-1", "khalafkdp@gmail.com", "الشيخ خلف")

    // ViewModel duplicate check rejects normalized duplicate on add & edit
    val emittedEvents = mutableListOf<com.example.viewmodel.UserEvent>()
    runBlocking<Unit> {
      val job = launch(Dispatchers.Unconfined) {
        vm.events.collect { emittedEvents.add(it) }
      }
      vm.addMember(
        data = data,
        fullName = "احمد  جاسم سالم",
        birthDateMillis = 0L,
        primaryPhone = "",
        secondaryPhone = null,
        branchId = "b1",
        familyId = "f1",
        notes = null,
        consentRecorded = true,
      )
      job.cancel()
    }
    assertTrue(
      emittedEvents.filterIsInstance<com.example.viewmodel.UserEvent.Message>()
        .any { it.isError && it.text.contains("مسجل") }
    )

    composeRule.setContent {
      AlSheikhTheme(darkTheme = false) {
        MemberFormDialog(
          data = data,
          initial = null,
          defaultBranchId = "b1",
          defaultFamilyId = "f1",
          onDismiss = {},
          onSave = { _, _, _, _, _, _, _, _ -> },
        )
      }
    }

    composeRule.onNodeWithTag("member_fullname_input").performScrollTo().performTextInput("احمد جاسم سالم")
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("member_duplicate_name_error").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("member_save_button").assertIsNotEnabled()
  }

  @Test
  fun memberProfileScreen_hidesCallActionWhenPhoneMissing() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    ensureFirebase(context)
    val base = buildSampleWorkspace()
    val noPhoneMember = Member(
      id = "m_no_phone",
      branchId = "b1",
      familyId = "f1",
      membershipNumber = "SH-1099",
      fullName = "سعد جاسم سالم",
      fatherName = "-",
      grandFatherName = "-",
      birthDateMillis = 0L,
      primaryPhone = "",
      secondaryPhone = null,
      status = MemberStatus.ACTIVE.name,
    )
    val data = base.copy(members = base.members + noPhoneMember)
    val vm = DiwanViewModel(DiwanRepository(context), "uid-1", "khalafkdp@gmail.com", "الشيخ خلف")

    composeRule.setContent {
      AlSheikhTheme(darkTheme = false) {
        MemberProfileScreen(
          memberId = "m_no_phone",
          data = data,
          viewModel = vm,
          onBack = {},
          onOpenCaseDetail = {},
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithText("سعد جاسم سالم").assertIsDisplayed()
    composeRule.onNodeWithText("غير مسجل").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("member_call_button").assertDoesNotExist()
  }

  @Test
  fun memberProfileScreen_showsCallActionWhenPhonePresent() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    ensureFirebase(context)
    val data = buildSampleWorkspace()
    val vm = DiwanViewModel(DiwanRepository(context), "uid-1", "khalafkdp@gmail.com", "الشيخ خلف")

    composeRule.setContent {
      AlSheikhTheme(darkTheme = false) {
        MemberProfileScreen(
          memberId = "m1",
          data = data,
          viewModel = vm,
          onBack = {},
          onOpenCaseDetail = {},
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("member_call_button").performScrollTo().assertIsDisplayed()
  }

  @Test
  fun directoryScreen_omitsMembersWithoutPhoneAndShowsMembersWithPhone() {
    val base = buildSampleWorkspace()
    val noPhoneMember = Member(
      id = "m_no_phone",
      branchId = "b1",
      familyId = "f1",
      membershipNumber = "SH-1099",
      fullName = "سعد جاسم سالم",
      fatherName = "-",
      grandFatherName = "-",
      birthDateMillis = 0L,
      primaryPhone = "",
      secondaryPhone = null,
      status = MemberStatus.ACTIVE.name,
    )
    val data = base.copy(members = base.members + noPhoneMember)

    composeRule.setContent {
      AlSheikhTheme(darkTheme = false) {
        DirectoryScreen(
          data = data,
          onBack = {},
          onOpenMemberDetail = {},
          onShowCopied = {},
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithText("أحمد جاسم سالم").assertIsDisplayed()
    composeRule.onNodeWithText("سعد جاسم سالم").assertDoesNotExist()
  }

  @Test
  fun exportCsvAndBackupValidator_useCombinedFullNameAndAcceptOptionalPhone() {
    val data = buildSampleWorkspace()
    val csv = ExportUtils.buildMembersCsv(
      members = data.members,
      branchesById = data.branchesById,
      familiesById = data.familiesById,
      adultAgeThreshold = 17,
    )
    assertFalse(csv.contains("اسم الأب"))
    assertFalse(csv.contains("اسم الجد"))
    assertTrue(csv.contains("أحمد جاسم سالم"))

    val backupJson = """
      {
        "version": 1,
        "branches": [{"id":"b1","name":"فخذ البو سالم"}],
        "families": [{"id":"f1","branchId":"b1","name":"عائلة جاسم"}],
        "members": [
          {
            "id":"m_legacy_no_phone",
            "branchId":"b1",
            "familyId":"f1",
            "membershipNumber":"SH-1098",
            "fullName":"سعد",
            "fatherName":"جاسم",
            "grandFatherName":"سالم",
            "birthDateMillis":0,
            "primaryPhone":"",
            "status":"ACTIVE"
          },
          {
            "id":"m_single_omitted_phone",
            "branchId":"b1",
            "familyId":"f1",
            "membershipNumber":"SH-1099",
            "fullName":"حسن جاسم سالم",
            "birthDateMillis":0,
            "status":"ACTIVE"
          },
          {
            "id":"m_with_phone",
            "branchId":"b1",
            "familyId":"f1",
            "membershipNumber":"SH-1001",
            "fullName":"أحمد جاسم سالم",
            "fatherName":"-",
            "grandFatherName":"-",
            "birthDateMillis":631152000000,
            "primaryPhone":"07701111111",
            "status":"ACTIVE"
          }
        ],
        "cases": []
      }
    """.trimIndent()

    val result = BackupValidator.validateAndBuildPlan(
      jsonText = backupJson,
      tribe = Tribe(id = "t1", ownerUid = "uid-1", name = "عشيرة"),
      actingUid = "uid-1",
      actingName = "الشيخ",
      existing = BackupExistingState(),
    )
    assertTrue(result.exceptionOrNull()?.message ?: "unexpected failure", result.isSuccess)
    val plan = result.getOrThrow()
    val memberOps = plan.ops
      .filterIsInstance<RestoreWriteOp.SetDoc>()
      .filter { it.collection == "members" }
    assertEquals(3, memberOps.size)
    val legacyOp = memberOps.first { it.docId == "m_legacy_no_phone" }
    assertEquals("سعد جاسم سالم", legacyOp.fields["fullName"])
    assertEquals("-", legacyOp.fields["fatherName"])
    assertEquals("-", legacyOp.fields["grandFatherName"])
    assertEquals("", legacyOp.fields["primaryPhone"])

    val singleOp = memberOps.first { it.docId == "m_single_omitted_phone" }
    assertEquals("حسن جاسم سالم", singleOp.fields["fullName"])
    assertEquals("", singleOp.fields["primaryPhone"])

    val withPhoneOp = memberOps.first { it.docId == "m_with_phone" }
    assertEquals("أحمد جاسم سالم", withPhoneOp.fields["fullName"])
    assertEquals("07701111111", withPhoneOp.fields["primaryPhone"])
  }

  @Test
  fun age17IsClassifiedAsAdultInClanAndReportsEvenWithLegacy18Setting_and16IsMinor() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    ensureFirebase(context)
    val currentYear = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
    fun yearMillis(y: Int): Long = java.util.Calendar.getInstance().apply {
      clear()
      set(java.util.Calendar.YEAR, y)
      set(java.util.Calendar.MONTH, 0)
      set(java.util.Calendar.DAY_OF_MONTH, 1)
      set(java.util.Calendar.HOUR_OF_DAY, 12)
    }.timeInMillis

    val base = buildSampleWorkspace()
    val m16 = Member(
      id = "m_16", branchId = "b1", familyId = "f1", membershipNumber = "SH-2016",
      fullName = "سيف جاسم سالم", birthDateMillis = yearMillis(currentYear - 16), status = MemberStatus.ACTIVE.name,
    )
    val m17 = Member(
      id = "m_17", branchId = "b1", familyId = "f1", membershipNumber = "SH-2017",
      fullName = "عمر جاسم سالم", birthDateMillis = yearMillis(currentYear - 17), status = MemberStatus.ACTIVE.name,
    )
    val m18 = Member(
      id = "m_18", branchId = "b1", familyId = "f1", membershipNumber = "SH-2018",
      fullName = "طارق جاسم سالم", birthDateMillis = yearMillis(currentYear - 18), status = MemberStatus.ACTIVE.name,
    )
    val mUnknown = Member(
      id = "m_unk", branchId = "b1", familyId = "f1", membershipNumber = "SH-2099",
      fullName = "ماجد جاسم سالم", birthDateMillis = 0L, status = MemberStatus.ACTIVE.name,
    )
    // Simulate legacy Firestore setting having adultAgeThreshold = 18L
    val data = base.copy(
      settings = base.settings.copy(adultAgeThreshold = 18L),
      members = listOf(m16, m17, m18, mUnknown),
    )
    val vm = DiwanViewModel(DiwanRepository(context), "uid-1", "khalafkdp@gmail.com", "الشيخ خلف")

    composeRule.setContent {
      AlSheikhTheme(darkTheme = false) {
        ClanScreen(
          data = data,
          viewModel = vm,
          initialTab = ClanTabMode.MEMBERS,
          onOpenMemberDetail = {},
        )
      }
    }
    composeRule.waitForIdle()

    // Filter to Adults (+17): 17 and 18 appear, 16 and unknown do NOT
    composeRule.onNodeWithText("البالغون (+17)").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithText("عمر جاسم سالم").assertIsDisplayed()
    composeRule.onNodeWithText("طارق جاسم سالم").assertIsDisplayed()
    composeRule.onNodeWithText("سيف جاسم سالم").assertDoesNotExist()
    composeRule.onNodeWithText("ماجد جاسم سالم").assertDoesNotExist()

    // Filter to Minors (<17): 16 appears, 17 does NOT
    composeRule.onNodeWithText("دون البلوغ (<17)").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithText("سيف جاسم سالم").assertIsDisplayed()
    composeRule.onNodeWithText("عمر جاسم سالم").assertDoesNotExist()
  }

  @Test
  @Config(qualifiers = "w411dp-h891dp")
  fun participantSelectorAndCalculator_allowManualAdditionOf16YearMinorAndUnknownMember() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    ensureFirebase(context)
    val currentYear = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
    fun yearMillis(y: Int): Long = java.util.Calendar.getInstance().apply {
      clear()
      set(java.util.Calendar.YEAR, y)
      set(java.util.Calendar.MONTH, 0)
      set(java.util.Calendar.DAY_OF_MONTH, 1)
      set(java.util.Calendar.HOUR_OF_DAY, 12)
    }.timeInMillis

    val base = buildSampleWorkspace()
    val m16 = Member(
      id = "m_16", branchId = "b1", familyId = "f1", membershipNumber = "SH-2016",
      fullName = "سيف قاصر", birthDateMillis = yearMillis(currentYear - 16), status = MemberStatus.ACTIVE.name,
    )
    val m17 = Member(
      id = "m_17", branchId = "b1", familyId = "f1", membershipNumber = "SH-2017",
      fullName = "عمر بالغ", birthDateMillis = yearMillis(currentYear - 17), status = MemberStatus.ACTIVE.name,
    )
    val m18 = Member(
      id = "m_18", branchId = "b1", familyId = "f2", membershipNumber = "SH-2018",
      fullName = "طارق بالغ", birthDateMillis = yearMillis(currentYear - 18), status = MemberStatus.ACTIVE.name,
    )
    val mUnknown = Member(
      id = "m_unk", branchId = "b1", familyId = "f2", membershipNumber = "SH-2099",
      fullName = "ماجد مجهول", birthDateMillis = 0L, status = MemberStatus.ACTIVE.name,
    )
    val data = base.copy(members = listOf(m16, m17, m18, mUnknown))
    val vm = DiwanViewModel(DiwanRepository(context), "uid-1", "khalafkdp@gmail.com", "الشيخ خلف")

    composeRule.setContent {
      AlSheikhTheme(darkTheme = false) {
        CreateCaseScreen(
          data = data,
          viewModel = vm,
          isBusy = false,
          onBack = {},
          onCaseCreated = {},
        )
      }
    }

    composeRule.onNodeWithTag("case_title_input").performTextInput("دية اختبار العمر")
    composeRule.onNodeWithTag("case_target_input").performTextInput("300000")
    composeRule.onNodeWithTag("case_step1_next").performClick()
    composeRule.waitForIdle()

    // Select ALL -> only m17 and m18 are auto-included (2 heads)
    composeRule.onNodeWithTag("selector_tab_all").performClick()
    composeRule.onNodeWithTag("selector_all_switch").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithText("المشمولون: 2 فرد").assertIsDisplayed()

    // Switch to Individuals tab, manually include the 16-year-old minor -> becomes 3 heads
    composeRule.onNodeWithTag("selector_tab_individuals").performClick()
    composeRule.onNodeWithTag("selector_age_filter_MINOR").performClick()
    composeRule.onNodeWithTag("selector_member_m_16").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithText("المشمولون: 3 فرد").assertIsDisplayed()

    // Proceed to calculator step 3 -> 300,000 / 3 heads = 100,000 IQD per head
    composeRule.onNodeWithTag("case_step2_next").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithText("3 رأس").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithText("100,000 د.ع").performScrollTo().assertIsDisplayed()
  }
}
