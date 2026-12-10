package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.model.CaseStatus
import com.example.model.DiyahCase
import com.example.model.Tribe
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.model.UserStatus
import com.example.ui.screens.DashboardScreen
import com.example.ui.theme.AlSheikhTheme
import com.example.viewmodel.DashboardMetrics
import com.example.viewmodel.DiwanWorkspaceData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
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
  fun `dashboard renders minimal clan stats and diyah summary`() {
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
          onOpenCaseDetail = {},
          onOpenMemberDetail = {},
          onOpenAuditLogs = {},
          onSeedDemoData = {},
          onOpenBranchesTab = {},
          onOpenMembersTab = {},
          onOpenCasesTab = {},
        )
      }
    }

    composeRule.onNodeWithText("مرحباً، الشيخ خلف").assertIsDisplayed()
    composeRule.onNodeWithTag("dashboard_quick_search").assertIsDisplayed()
    composeRule.onNodeWithTag("quick_add_member").assertIsDisplayed()
    composeRule.onNodeWithTag("quick_create_case").assertIsDisplayed()
    composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("الأفخاذ"))
    composeRule.onNodeWithText("الأفخاذ").assertIsDisplayed()
    composeRule.onNodeWithText("العوائل").assertIsDisplayed()
    composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("الأفراد النشطون"))
    composeRule.onNodeWithText("الأفراد النشطون").assertIsDisplayed()
    composeRule.onNodeWithText("الديات المفتوحة").assertIsDisplayed()
    composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("نسبة التحصيل الإجمالية"))
    composeRule.onNodeWithText("نسبة التحصيل الإجمالية").assertIsDisplayed()
    composeRule.onNodeWithText("60.0%").assertIsDisplayed()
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
