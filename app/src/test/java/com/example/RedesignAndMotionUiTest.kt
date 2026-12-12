package com.example

import android.content.Context
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import com.example.data.DiwanRepository
import com.example.model.AuditLog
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
import com.example.ui.components.SkeletonLoadingList
import com.example.ui.components.SuccessFeedbackBanner
import com.example.ui.screens.AuditLogScreen
import com.example.ui.screens.CasesScreen
import com.example.ui.screens.ClanScreen
import com.example.ui.screens.ClanTabMode
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.MoreScreen
import com.example.ui.screens.TeamManagementScreen
import com.example.ui.theme.AlSheikhTheme
import com.example.update.AppReleaseRepository
import com.example.viewmodel.AppUpdateViewModel
import com.example.viewmodel.DiwanViewModel
import com.example.viewmodel.DiwanWorkspaceData
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RedesignAndMotionUiTest {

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

  private fun sampleData(): DiwanWorkspaceData {
    val branches = listOf(
      Branch(id = "b1", name = "فخذ البو سالم"),
      Branch(id = "b2", name = "فخذ البو ناصر"),
    )
    val families = listOf(
      Family(id = "f1", branchId = "b1", name = "عائلة جاسم"),
      Family(id = "f2", branchId = "b2", name = "عائلة كريم"),
    )
    val members = listOf(
      Member(id = "m1", branchId = "b1", familyId = "f1", membershipNumber = "SH-1001", fullName = "أحمد جاسم سالم", birthDateMillis = 631152000000L, primaryPhone = "07701111111", status = MemberStatus.ACTIVE.name),
      Member(id = "m2", branchId = "b2", familyId = "f2", membershipNumber = "SH-1002", fullName = "حيدر كريم ناصر", birthDateMillis = 662688000000L, primaryPhone = "07702222222", status = MemberStatus.ACTIVE.name),
    )
    val cases = listOf(
      DiyahCase(id = "c1", referenceNumber = "DY-2026-001", title = "دية صلح عشائري", targetAmount = 200_000L, status = CaseStatus.OPEN.name),
      DiyahCase(id = "c2", referenceNumber = "DY-2026-002", title = "دية منتهية", targetAmount = 100_000L, status = CaseStatus.COMPLETED.name),
    )
    val caseMembers = listOf(
      CaseMember(id = "cm1", caseId = "c1", memberId = "m1", branchId = "b1", familyId = "f1", memberName = "أحمد جاسم سالم", shareAmount = 100_000L, paidAmount = 50_000L, remainingAmount = 50_000L, paymentStatus = PaymentStatus.PARTIAL.name),
      CaseMember(id = "cm2", caseId = "c1", memberId = "m2", branchId = "b2", familyId = "f2", memberName = "حيدر كريم ناصر", shareAmount = 100_000L, paidAmount = 100_000L, remainingAmount = 0L, paymentStatus = PaymentStatus.COMPLETED.name),
      CaseMember(id = "cm3", caseId = "c2", memberId = "m1", branchId = "b1", familyId = "f1", memberName = "أحمد جاسم سالم", shareAmount = 100_000L, paidAmount = 100_000L, remainingAmount = 0L, paymentStatus = PaymentStatus.COMPLETED.name),
    )
    val staff = listOf(
      UserProfile(id = "u1", uid = "uid-1", email = "khalafkdp@gmail.com", displayName = "الشيخ خلف", role = UserRole.SHEIKH.name, status = UserStatus.ACTIVE.name),
      UserProfile(id = "u2", uid = "uid-2", email = "staff@example.com", displayName = "علي الإداري", role = UserRole.ADMIN_STAFF.name, status = UserStatus.ACTIVE.name, canManageMembers = true, canRecordPayments = true),
    )
    val logs = listOf(
      AuditLog(id = "a1", actionType = "PAYMENT_RECORD", entityType = "PAYMENT", actorName = "الشيخ خلف", summary = "تسجيل دفعة 50,000 د.ع", oldValue = "المتبقي 100,000", newValue = "المتبقي 50,000"),
    )
    return DiwanWorkspaceData(
      profile = staff.first(),
      tribe = Tribe(id = "main_diwan", name = "ديوان عشيرة البو سالم"),
      branches = branches,
      families = families,
      members = members,
      cases = cases,
      caseMembers = caseMembers,
      teamProfiles = staff,
      auditLogs = logs,
    )
  }

  @Test
  @Config(qualifiers = "w360dp-h640dp")
  fun themeProvidesRtl_andDashboardRendersCompactPhoneCleanly() {
    val data = sampleData()
    var detectedDirection: LayoutDirection? = null
    composeRule.setContent {
      AlSheikhTheme(darkTheme = false) {
        detectedDirection = LocalLayoutDirection.current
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

    assertEquals(LayoutDirection.Rtl, detectedDirection)
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("dashboard_quick_search").assertIsDisplayed()
    composeRule.onNodeWithTag("quick_add_member").assertIsDisplayed()
    composeRule.onNodeWithTag("quick_create_case").assertIsDisplayed()
    composeRule.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("المبالغ المحصلة"))
    composeRule.onNodeWithText("المبالغ المحصلة").assertIsDisplayed()
    composeRule.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("المبالغ المتبقية"))
    composeRule.onNodeWithText("المبالغ المتبقية").assertIsDisplayed()
  }

  @Test
  @Config(qualifiers = "w840dp-h1000dp")
  fun tabletViewport_showsNavigationRail_andAdaptsCleanly() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    ensureFirebase(context)
    val data = sampleData()
    val vm = DiwanViewModel(DiwanRepository(context), "uid-1", "khalafkdp@gmail.com", "الشيخ خلف")
    val updateVm = AppUpdateViewModel(AppReleaseRepository(context), "uid-1", "khalafkdp@gmail.com", "الشيخ خلف")
    val snackbarHostState = SnackbarHostState()

    composeRule.setContent {
      AlSheikhTheme(darkTheme = true) {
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

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("nav_rail").assertIsDisplayed()
    composeRule.onNodeWithTag("nav_cases").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("case_card_c1").assertIsDisplayed()
  }

  @Test
  fun moreScreen_expandableAdvancedSection_togglesSmoothly() {
    val data = sampleData()
    composeRule.setContent {
      AlSheikhTheme(darkTheme = false) {
        MoreScreen(
          data = data,
          onBack = {},
          onOpenDirectory = {},
          onOpenReports = {},
          onOpenAuditLogs = {},
          onOpenTeamManagement = {},
          onOpenPlatformSheikhs = {},
          onOpenSettingsBackup = {},
          onSignOut = {},
        )
      }
    }

    composeRule.waitForIdle()
    composeRule.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasTestTag("more_audit_tile"))
    composeRule.onNodeWithTag("more_audit_tile").assertIsDisplayed()

    // Collapse advanced section
    composeRule.onNodeWithTag("more_advanced_toggle").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("more_audit_tile").assertDoesNotExist()

    // Re-expand advanced section
    composeRule.onNodeWithTag("more_advanced_toggle").performClick()
    composeRule.waitForIdle()
    composeRule.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasTestTag("more_settings_tile"))
    composeRule.onNodeWithTag("more_settings_tile").assertIsDisplayed()
  }

  @Test
  fun casesAndClanScreens_filterAndAnimateTabTransitionsCleanly() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    ensureFirebase(context)
    val data = sampleData()
    val vm = DiwanViewModel(DiwanRepository(context), "uid-1", "khalafkdp@gmail.com", "الشيخ خلف")

    composeRule.setContent {
      AlSheikhTheme(darkTheme = false) {
        ClanScreen(
          data = data,
          viewModel = vm,
          initialTab = ClanTabMode.BRANCHES,
          onOpenMemberDetail = {},
        )
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithText("فخذ البو سالم").assertIsDisplayed()

    composeRule.onNodeWithTag("clan_tab_families").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithText("عائلة جاسم").assertIsDisplayed()

    composeRule.onNodeWithTag("clan_tab_members").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithText("أحمد جاسم سالم").assertIsDisplayed()
  }

  @Test
  fun casesScreen_filtersByCaseStatus() {
    val data = sampleData()
    composeRule.setContent {
      AlSheikhTheme(darkTheme = false) {
        CasesScreen(
          data = data,
          onOpenCreateCase = {},
          onOpenCaseDetail = {},
        )
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("case_card_c1").assertIsDisplayed()
    composeRule.onNodeWithTag("case_card_c2").assertIsDisplayed()

    composeRule.onNodeWithText("مفتوحة (1)").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("case_card_c1").assertIsDisplayed()
    composeRule.onNodeWithTag("case_card_c2").assertDoesNotExist()
  }

  @Test
  fun motionPrimitives_bannerAndSkeletonRenderDeterministically() {
    var bannerVisible by mutableStateOf(true)

    composeRule.setContent {
      AlSheikhTheme(darkTheme = false) {
        SuccessFeedbackBanner(visible = bannerVisible, message = "تم حفظ البيانات بنجاح")
        SkeletonLoadingList(count = 2)
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithText("تم حفظ البيانات بنجاح").assertIsDisplayed()
    bannerVisible = false
    composeRule.waitForIdle()
    composeRule.onNodeWithText("تم حفظ البيانات بنجاح").assertDoesNotExist()
  }

  @Test
  fun auditLogScreen_rendersTonalDiffsCleanly() {
    val data = sampleData()
    composeRule.setContent {
      AlSheikhTheme(darkTheme = false) {
        AuditLogScreen(data = data, onBack = {})
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithText("تسجيل دفعة 50,000 د.ع").assertIsDisplayed()
    composeRule.onNodeWithText("السابق: المتبقي 100,000").assertIsDisplayed()
  }

  @Test
  fun teamManagementScreen_rendersSheikhAndStaff() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    ensureFirebase(context)
    val data = sampleData()
    val vm = DiwanViewModel(DiwanRepository(context), "uid-1", "khalafkdp@gmail.com", "الشيخ خلف")

    composeRule.setContent {
      AlSheikhTheme(darkTheme = false) {
        TeamManagementScreen(data = data, viewModel = vm, isBusy = false, onBack = {})
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("sync_staff_button").assertIsDisplayed()
    composeRule.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasTestTag("edit_staff_u2"))
    composeRule.onNodeWithTag("edit_staff_u2").assertIsDisplayed()
  }
}
