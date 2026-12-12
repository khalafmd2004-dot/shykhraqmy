package com.example

import android.content.Context
import android.provider.Settings
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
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
import com.example.model.Payment
import com.example.model.PaymentStatus
import com.example.model.PaymentType
import com.example.model.Tribe
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.model.UserStatus
import com.example.ui.AuthenticatedShell
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonTone
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassDepth
import com.example.ui.components.GlassDialog
import com.example.ui.components.GlassInputField
import com.example.ui.components.GlassNavDestination
import com.example.ui.components.GlassNavigationBar
import com.example.ui.components.GlassSearchBar
import com.example.ui.components.GlassStatCard
import com.example.ui.components.GlassToolbar
import com.example.ui.components.LiquidGlassAmbientBackground
import com.example.ui.components.rememberReduceMotion
import com.example.ui.screens.BranchFormDialog
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DirectoryScreen
import com.example.ui.screens.MemberProfileScreen
import com.example.ui.screens.PaymentHistorySheet
import com.example.ui.theme.AlSheikhTheme
import com.example.ui.theme.LocalLiquidGlassPalette
import com.example.update.AppReleaseRepository
import com.example.viewmodel.AppUpdateViewModel
import com.example.viewmodel.DashboardMetrics
import com.example.viewmodel.DiwanViewModel
import com.example.viewmodel.DiwanWorkspaceData
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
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
class LiquidGlassDesignUiTest {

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

  private fun sampleWorkspace(): DiwanWorkspaceData {
    val branches = listOf(Branch(id = "b1", name = "فخذ البو سالم"))
    val families = listOf(Family(id = "f1", branchId = "b1", name = "عائلة جاسم"))
    val members = listOf(
      Member(
        id = "m1",
        branchId = "b1",
        familyId = "f1",
        membershipNumber = "SH-1001",
        fullName = "أحمد جاسم سالم",
        birthDateMillis = 631152000000L,
        primaryPhone = "07701111111",
        status = MemberStatus.ACTIVE.name,
      ),
    )
    val cases = listOf(
      DiyahCase(
        id = "c1",
        referenceNumber = "DY-2026-001",
        title = "دية صلح عشائري",
        targetAmount = 500_000L,
        totalSharesAmount = 500_000L,
        totalCollectedAmount = 250_000L,
        includedCount = 1L,
        status = CaseStatus.OPEN.name,
      ),
    )
    val caseMembers = listOf(
      CaseMember(
        id = "cm1",
        caseId = "c1",
        memberId = "m1",
        branchId = "b1",
        familyId = "f1",
        memberName = "أحمد جاسم سالم",
        shareAmount = 500_000L,
        paidAmount = 250_000L,
        remainingAmount = 250_000L,
        paymentStatus = PaymentStatus.PARTIAL.name,
      ),
    )
    val logs = listOf(
      AuditLog(
        id = "log1",
        actionType = "PAYMENT_RECORD",
        entityType = "PAYMENT",
        actorName = "الشيخ خلف",
        summary = "تسجيل دفعة 250,000 د.ع",
      ),
    )
    val staff = UserProfile(
      id = "uid-1",
      uid = "uid-1",
      email = "khalafkdp@gmail.com",
      displayName = "الشيخ خلف",
      role = UserRole.SHEIKH.name,
      status = UserStatus.ACTIVE.name,
    )
    return DiwanWorkspaceData(
      profile = staff,
      tribe = Tribe(id = "main_diwan", name = "ديوان عشيرة البو سالم"),
      branches = branches,
      families = families,
      members = members,
      cases = cases,
      caseMembers = caseMembers,
      auditLogs = logs,
      metrics = DashboardMetrics(
        totalActiveMembers = 1,
        totalBranches = 1,
        totalFamilies = 1,
        adultsCount = 1,
        minorsCount = 0,
        openCasesCount = 1,
        totalRequiredAmount = 500_000L,
        totalCollectedAmount = 250_000L,
        totalRemainingAmount = 250_000L,
      ),
    )
  }

  @Test
  @Config(qualifiers = "w411dp-h891dp")
  fun glassPrimitives_renderAndRespondInLightMode() {
    var lastSearch = ""
    var lastInput = ""
    var buttonClicks = 0
    var isLightGlass = false

    composeRule.setContent {
      AlSheikhTheme(darkTheme = false) {
        isLightGlass = !LocalLiquidGlassPalette.current.isDark
        var searchValue by remember { mutableStateOf("") }
        var inputValue by remember { mutableStateOf("") }
        LiquidGlassAmbientBackground {
          Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
            GlassToolbar(title = "لوحة الزجاج", subtitle = "وضع فاتح", onBack = {})
            GlassStatCard(title = "الديات النشطة", value = "3", icon = Icons.Outlined.Gavel)
            GlassSearchBar(
              value = searchValue,
              onValueChange = {
                searchValue = it
                lastSearch = it
              },
              placeholder = "بحث زجاجي...",
              modifier = Modifier.testTag("test_glass_search"),
            )
            GlassInputField(
              value = inputValue,
              onValueChange = {
                inputValue = it
                lastInput = it
              },
              label = "اسم الفرد",
              modifier = Modifier.testTag("test_glass_input"),
            )
            GlassCard(depth = GlassDepth.ELEVATED) {
              Text("محتوى البطاقة الزجاجية")
            }
            GlassButton(
              onClick = { buttonClicks++ },
              tone = GlassButtonTone.GOLD,
              modifier = Modifier.testTag("test_glass_button"),
            ) {
              Text("حفظ")
            }
          }
        }
      }
    }

    assertTrue(isLightGlass)
    composeRule.onNodeWithText("لوحة الزجاج").assertIsDisplayed()
    composeRule.onNodeWithText("محتوى البطاقة الزجاجية").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("test_glass_search").performScrollTo().performTextInput("سالم")
    composeRule.onNodeWithTag("test_glass_input").performScrollTo().performTextInput("أحمد")
    composeRule.onNodeWithTag("test_glass_button").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertEquals("سالم", lastSearch)
    assertEquals("أحمد", lastInput)
    assertEquals(1, buttonClicks)
  }

  @Test
  fun glassDialog_rendersAndConfirmsInDarkMode() {
    var dialogConfirmed = false
    var isDarkGlass = false

    composeRule.setContent {
      AlSheikhTheme(darkTheme = true) {
        isDarkGlass = LocalLiquidGlassPalette.current.isDark
        GlassDialog(
          onDismissRequest = {},
          title = "حوار زجاجي داكن",
          confirmButton = {
            GlassButton(
              onClick = { dialogConfirmed = true },
              modifier = Modifier.testTag("dark_dialog_confirm"),
            ) {
              Text("موافق")
            }
          },
        ) {
          Text("تفاصيل الحوار في الوضع الداكن")
        }
      }
    }

    assertTrue(isDarkGlass)
    composeRule.onNodeWithText("حوار زجاجي داكن").assertIsDisplayed()
    composeRule.onNodeWithTag("dark_dialog_confirm").performClick()
    assertTrue(dialogConfirmed)
  }

  @Test
  @Config(qualifiers = "w390dp-h844dp")
  fun floatingGlassNavigationBar_rendersRtlWithActivePillAndSwitchesTabs() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    ensureFirebase(context)
    val data = sampleWorkspace()
    val vm = DiwanViewModel(DiwanRepository(context), "uid-1", "khalafkdp@gmail.com", "الشيخ خلف")
    val updateVm = AppUpdateViewModel(AppReleaseRepository(context), "uid-1", "khalafkdp@gmail.com", "الشيخ خلف")
    val snackbarHostState = SnackbarHostState()
    var layoutDirection: LayoutDirection? = null

    composeRule.setContent {
      AlSheikhTheme(darkTheme = false) {
        layoutDirection = LocalLayoutDirection.current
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

    assertEquals(LayoutDirection.Rtl, layoutDirection)
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("floating_glass_nav_bar").assertIsDisplayed()
    composeRule.onNodeWithTag("glass_nav_active_pill").assertIsDisplayed()
    composeRule.onNodeWithTag("nav_cases").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("case_card_c1").assertIsDisplayed()
    composeRule.onNodeWithTag("nav_more").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("more_reports_tile").assertIsDisplayed()
  }

  @Test
  @Config(qualifiers = "w411dp-h891dp")
  fun dashboardRecentActivities_andDarkModeRenderCleanly() {
    val data = sampleWorkspace()
    composeRule.setContent {
      AlSheikhTheme(darkTheme = true) {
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
          onOpenAuditLogs = {},
        )
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithText("مرحباً، الشيخ خلف").assertIsDisplayed()
    composeRule.onAllNodes(hasScrollAction()).onFirst()
      .performScrollToNode(hasTestTag("dashboard_recent_activity_panel"))
    composeRule.onNodeWithTag("dashboard_recent_activity_panel").assertIsDisplayed()
    composeRule.onNodeWithText("تسجيل دفعة 250,000 د.ع").assertIsDisplayed()
  }

  @Test
  fun paymentHistorySheet_rendersUnderDarkGlassSurface() {
    val cm = sampleWorkspace().caseMembers.first()
    val payments = listOf(
      Payment(
        id = "p1",
        caseId = "c1",
        caseMemberId = "cm1",
        memberId = "m1",
        amount = 250_000L,
        paymentDateMillis = 1710000000000L,
        receiverName = "الشيخ خلف",
        receiptNumber = "RC-901",
        paymentType = PaymentType.PAYMENT.name,
        recordedByName = "الشيخ خلف",
      ),
    )

    composeRule.setContent {
      AlSheikhTheme(darkTheme = true) {
        PaymentHistorySheet(
          caseMember = cm,
          payments = payments,
          reversedIds = emptySet(),
          canReverse = true,
          onDismiss = {},
          onReversePayment = { _, _ -> },
        )
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithText("سجل دفعات: أحمد جاسم سالم").assertIsDisplayed()
    composeRule.onNodeWithText("إيصال: RC-901").assertIsDisplayed()
  }

  @Test
  fun memberProfileScreen_rendersUnderDarkLiquidGlassMode() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    ensureFirebase(context)
    val data = sampleWorkspace()
    val vm = DiwanViewModel(DiwanRepository(context), "uid-1", "khalafkdp@gmail.com", "الشيخ خلف")

    composeRule.setContent {
      AlSheikhTheme(darkTheme = true) {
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
    composeRule.onNodeWithText("ملف الفرد").assertIsDisplayed()
    composeRule.onNodeWithText("أحمد جاسم سالم").assertIsDisplayed()
  }

  @Test
  fun directoryScreen_rendersUnderDarkLiquidGlassMode() {
    val data = sampleWorkspace()
    composeRule.setContent {
      AlSheikhTheme(darkTheme = true) {
        DirectoryScreen(
          data = data,
          onBack = {},
          onOpenMemberDetail = {},
          onShowCopied = {},
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithText("دليل أرقام التواصل").assertIsDisplayed()
    composeRule.onNodeWithText("07701111111").assertIsDisplayed()
  }

  @Test
  fun branchFormDialog_savesUnderLiquidGlass() {
    var createdBranch: String? = null
    composeRule.setContent {
      AlSheikhTheme(darkTheme = false) {
        BranchFormDialog(
          initial = null,
          onDismiss = {},
          onSave = { name, _ -> createdBranch = name },
        )
      }
    }
    composeRule.onNodeWithTag("branch_name_input").performTextInput("فخذ البو حسن")
    composeRule.onNodeWithTag("branch_save_button").performClick()
    assertEquals("فخذ البو حسن", createdBranch)
  }

  @Test
  fun reduceMotion_enabledWhenAnimatorScaleIsZero() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val originalScale = Settings.Global.getFloat(
      context.contentResolver,
      Settings.Global.ANIMATOR_DURATION_SCALE,
      1f,
    )
    Settings.Global.putFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
    var reduced = false
    try {
      composeRule.setContent {
        AlSheikhTheme(darkTheme = false) {
          reduced = rememberReduceMotion()
          GlassCard(depth = GlassDepth.REGULAR) {
            Text("وضع تقليل الحركة")
          }
        }
      }
      composeRule.waitForIdle()
      assertTrue(reduced)
      composeRule.onNodeWithText("وضع تقليل الحركة").assertIsDisplayed()
    } finally {
      Settings.Global.putFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, originalScale)
    }
  }

  @Test
  fun reduceMotion_disabledWhenAnimatorScaleIsNormal() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val originalScale = Settings.Global.getFloat(
      context.contentResolver,
      Settings.Global.ANIMATOR_DURATION_SCALE,
      1f,
    )
    Settings.Global.putFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
    var reduced = true
    try {
      composeRule.setContent {
        AlSheikhTheme(darkTheme = false) {
          reduced = rememberReduceMotion()
          GlassCard { Text("الحركة الطبيعية") }
        }
      }
      composeRule.waitForIdle()
      assertFalse(reduced)
      composeRule.onNodeWithText("الحركة الطبيعية").assertIsDisplayed()
    } finally {
      Settings.Global.putFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, originalScale)
    }
  }

  @Test
  fun glassNavigationBarStandalone_updatesSelectionAndPreservesLabels() {
    val navItems = listOf(
      GlassNavDestination("a", "الرئيسية", Icons.Outlined.Home, Icons.Outlined.Home, "tab_a"),
      GlassNavDestination("b", "العشيرة", Icons.Outlined.Groups, Icons.Outlined.Groups, "tab_b"),
      GlassNavDestination("c", "الديات", Icons.Outlined.Gavel, Icons.Outlined.Gavel, "tab_c"),
      GlassNavDestination("d", "المزيد", Icons.Outlined.Tune, Icons.Outlined.Tune, "tab_d"),
    )
    var selected by mutableStateOf("a")

    composeRule.setContent {
      AlSheikhTheme(darkTheme = false) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
          GlassNavigationBar(
            items = navItems,
            selectedRoute = selected,
            onSelect = { selected = it.route },
          )
        }
      }
    }

    composeRule.onNodeWithTag("tab_c").performClick()
    composeRule.waitForIdle()
    assertEquals("c", selected)
    composeRule.onNodeWithTag("glass_nav_active_pill").assertIsDisplayed()
  }
}
