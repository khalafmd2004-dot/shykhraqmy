package com.example

import android.content.Context
import android.content.Intent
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
import com.example.model.AppRelease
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
import com.example.ui.components.AppUpdatePromptDialog
import com.example.ui.components.ParticipantSelectorPanel
import com.example.ui.screens.AppReleaseAdminScreen
import com.example.ui.screens.CaseDetailScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.theme.AlSheikhTheme
import com.example.update.ApkInstaller
import com.example.update.ApkIntegrityVerifier
import com.example.update.UpdateAvailability
import com.example.update.VersionUpdateEvaluator
import com.example.util.DiyahMath
import com.example.util.DiyahParticipantSelection
import com.example.viewmodel.AppUpdateUiState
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
import java.io.File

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
    val adultBirth = 631152000000L // 1990
    val members = listOf(
      Member(id = "m1", branchId = "b1", familyId = "f1", fullName = "أحمد", birthDateMillis = adultBirth, status = MemberStatus.ACTIVE.name),
      Member(id = "m2", branchId = "b1", familyId = "f2", fullName = "باسم", birthDateMillis = adultBirth, status = MemberStatus.ACTIVE.name),
      Member(id = "m3", branchId = "b2", familyId = "f3", fullName = "جاسم", birthDateMillis = adultBirth, status = MemberStatus.ACTIVE.name),
      Member(id = "m4", branchId = "b2", familyId = "f4", fullName = "حيدر", birthDateMillis = adultBirth, status = MemberStatus.ACTIVE.name),
      Member(id = "m5", branchId = "b2", familyId = "f4", fullName = "خالد", birthDateMillis = adultBirth, status = MemberStatus.ARCHIVED.name),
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
    val diyahCase = DiyahCase(id = "c1", targetAmount = 1_200_000L)
    val rows = listOf(
      // Legacy UNPAID member (no new fields)
      CaseMember(id = "cm1", caseId = "c1", shareAmount = 300_000L, paidAmount = 0L, remainingAmount = 300_000L, paymentStatus = PaymentStatus.UNPAID.name),
      // COMPLETED
      CaseMember(id = "cm2", caseId = "c1", shareAmount = 300_000L, paidAmount = 300_000L, remainingAmount = 0L, paymentStatus = PaymentStatus.COMPLETED.name),
      // PARTIAL
      CaseMember(id = "cm3", caseId = "c1", shareAmount = 300_000L, paidAmount = 100_000L, remainingAmount = 200_000L, paymentStatus = PaymentStatus.PARTIAL.name),
      // REFUSED — still counts in remaining & included heads
      CaseMember(id = "cm4", caseId = "c1", shareAmount = 300_000L, paidAmount = 50_000L, remainingAmount = 250_000L, paymentStatus = PaymentStatus.REFUSED.name, refusalReason = "ممتنع"),
      // EXEMPTED — excluded from included head count and totalSharesAmount, tracked in totalExemptedAmount
      CaseMember(id = "cm5", caseId = "c1", shareAmount = 300_000L, paidAmount = 0L, remainingAmount = 0L, paymentStatus = PaymentStatus.EXEMPTED.name, exemptionReason = "إعفاء"),
      // NOT_INCLUDED — excluded from includedCount, shares, and remaining, while preserving prior paidAmount!
      CaseMember(id = "cm6", caseId = "c1", shareAmount = 100_000L, paidAmount = 100_000L, remainingAmount = 0L, paymentStatus = PaymentStatus.NOT_INCLUDED.name),
    )

    val summary = DiyahMath.summarizeCase(diyahCase, rows)
    assertEquals(4, summary.includedCount)
    assertEquals(1, summary.completedCount)
    assertEquals(2, summary.lateCount) // UNPAID + PARTIAL (never conflated with REFUSED!)
    assertEquals(1, summary.refusedCount)
    assertEquals(1, summary.exemptedCount)
    assertEquals(1, summary.notIncludedCount)
    assertEquals(1_200_000L, summary.totalSharesAmount)
    assertEquals(450_000L, summary.totalCollectedAmount)
    assertEquals(300_000L, summary.totalExemptedAmount)
    assertEquals(100_000L, summary.excludedPaidAmount)
    assertEquals(750_000L, summary.totalRemainingAmount) // 300k + 200k + 250k
    assertFalse(summary.hasTargetMismatch)

    // Verify mismatch alert flag
    val mismatchSummary = DiyahMath.summarizeCase(diyahCase.copy(targetAmount = 2_000_000L), rows)
    assertTrue(mismatchSummary.hasTargetMismatch)
    assertEquals(-800_000L, mismatchSummary.sharesTargetDelta)
  }

  @Test
  fun `participant selector panel toggles select-all and shows final count`() {
    val branches = listOf(Branch(id = "b1", name = "فخذ البو سالم"))
    val families = listOf(Family(id = "f1", branchId = "b1", name = "عائلة جاسم"))
    val adultBirth = 631152000000L // 1990
    val members = listOf(
      Member(id = "m1", branchId = "b1", familyId = "f1", fullName = "علي", fatherName = "حسن", grandFatherName = "جاسم", birthDateMillis = adultBirth, status = MemberStatus.ACTIVE.name),
      Member(id = "m2", branchId = "b1", familyId = "f1", fullName = "محمد", fatherName = "علي", grandFatherName = "جاسم", birthDateMillis = adultBirth, status = MemberStatus.ACTIVE.name),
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

  @Test
  fun `version evaluator detects optional mandatory and rejects invalid urls or hashes`() {
    val validSha = "a".repeat(64)
    val baseRelease = AppRelease(
      id = "latest",
      latestVersionCode = 5L,
      latestVersionName = "1.5.0",
      minSupportedVersionCode = 3L,
      apkUrl = "https://github.com/example/alsheikh/releases/download/v1.5.0/app-debug.apk",
      sha256 = validSha,
      mandatory = false,
      releaseNotes = "إصلاحات مهمة",
    )

    // Same or older version -> UpToDate
    assertEquals(UpdateAvailability.UpToDate, VersionUpdateEvaluator.evaluate(null, 2L))
    assertEquals(UpdateAvailability.UpToDate, VersionUpdateEvaluator.evaluate(baseRelease, 5L))
    assertEquals(UpdateAvailability.UpToDate, VersionUpdateEvaluator.evaluate(baseRelease, 6L))

    // Insecure http or invalid sha256 -> UpToDate (ignored for safety)
    assertEquals(
      UpdateAvailability.UpToDate,
      VersionUpdateEvaluator.evaluate(baseRelease.copy(apkUrl = "http://insecure.example/app.apk"), 2L),
    )
    assertEquals(
      UpdateAvailability.UpToDate,
      VersionUpdateEvaluator.evaluate(baseRelease.copy(sha256 = "short_hash"), 2L),
    )

    // Version 3 meets minSupportedVersionCode (3) and mandatory=false -> Optional
    val optionalEval = VersionUpdateEvaluator.evaluate(baseRelease, 3L)
    assertTrue(optionalEval is UpdateAvailability.Optional)

    // Version 2 is below minSupportedVersionCode (3) -> Mandatory even if mandatory=false
    val minForcedEval = VersionUpdateEvaluator.evaluate(baseRelease, 2L)
    assertTrue(minForcedEval is UpdateAvailability.Mandatory)

    // mandatory=true -> Mandatory even when current >= minSupported
    val flagForcedEval = VersionUpdateEvaluator.evaluate(baseRelease.copy(mandatory = true), 4L)
    assertTrue(flagForcedEval is UpdateAvailability.Mandatory)
  }

  @Test
  fun `apk integrity verifier validates sha256 package version and signing certificate`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
    val fakeApk = File(updatesDir, "test_sample.apk")
    fakeApk.writeText("sample-apk-bytes-for-sha256-test")

    val computedSha = ApkIntegrityVerifier.computeFileSha256(fakeApk)
    assertEquals(64, computedSha.length)

    // Tampered SHA-256 must fail verifyApkFile
    val tamperedRes = ApkIntegrityVerifier.verifyApkFile(
      context = context,
      apkFile = fakeApk,
      expectedSha256 = "0".repeat(64),
      expectedSigningSha256 = null,
      currentVersionCode = 1L,
    )
    assertTrue(tamperedRes.isFailure)
    fakeApk.delete()

    val validCert = "8d69fa025eda47f4ccfc2e0d612d3f364c7889e05833828869515bb6bb1fc4cb"
    val wrongCert = "1111111111111111111111111111111111111111111111111111111111111111"

    // Matching package, higher versionCode, matching signing cert -> Success
    val okMeta = ApkIntegrityVerifier.verifyArchiveMetadata(
      expectedPackageName = "com.aistudio.alsheikh.krmzpq",
      currentVersionCode = 2L,
      installedSigningSha256s = setOf(validCert),
      expectedSigningSha256 = validCert,
      archivePackageName = "com.aistudio.alsheikh.krmzpq",
      archiveVersionCode = 3L,
      archiveSigningSha256s = setOf(validCert),
    )
    assertTrue(okMeta.isSuccess)

    // Wrong applicationId -> Failure
    assertTrue(
      ApkIntegrityVerifier.verifyArchiveMetadata(
        expectedPackageName = "com.aistudio.alsheikh.krmzpq",
        currentVersionCode = 2L,
        installedSigningSha256s = setOf(validCert),
        expectedSigningSha256 = validCert,
        archivePackageName = "com.other.app",
        archiveVersionCode = 3L,
        archiveSigningSha256s = setOf(validCert),
      ).isFailure
    )

    // Downgrade / same versionCode -> Failure
    assertTrue(
      ApkIntegrityVerifier.verifyArchiveMetadata(
        expectedPackageName = "com.aistudio.alsheikh.krmzpq",
        currentVersionCode = 2L,
        installedSigningSha256s = setOf(validCert),
        expectedSigningSha256 = validCert,
        archivePackageName = "com.aistudio.alsheikh.krmzpq",
        archiveVersionCode = 2L,
        archiveSigningSha256s = setOf(validCert),
      ).isFailure
    )

    // Mismatched signing cert -> Failure (preserves user session/data)
    assertTrue(
      ApkIntegrityVerifier.verifyArchiveMetadata(
        expectedPackageName = "com.aistudio.alsheikh.krmzpq",
        currentVersionCode = 2L,
        installedSigningSha256s = setOf(validCert),
        expectedSigningSha256 = validCert,
        archivePackageName = "com.aistudio.alsheikh.krmzpq",
        archiveVersionCode = 3L,
        archiveSigningSha256s = setOf(wrongCert),
      ).isFailure
    )
  }

  @Test
  fun `apk installer builds FileProvider archive intent with read grant`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
    val apkFile = File(updatesDir, "alsheikh_v2.apk").apply { writeText("apk") }

    val intent = ApkInstaller.buildInstallApkIntent(context, apkFile)
    assertEquals(Intent.ACTION_VIEW, intent.action)
    assertEquals("application/vnd.android.package-archive", intent.type)
    assertEquals("content", intent.data?.scheme)
    assertEquals("${context.packageName}.fileprovider", intent.data?.authority)
    assertTrue((intent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION) != 0)
    apkFile.delete()
  }

  @Test
  fun `app update prompt dialog handles optional mandatory and permission states`() {
    val release = AppRelease(
      id = "latest",
      latestVersionCode = 10L,
      latestVersionName = "2.0.0",
      minSupportedVersionCode = 1L,
      apkUrl = "https://github.com/example/alsheikh/releases/download/v2.0.0/app-debug.apk",
      sha256 = "b".repeat(64),
      fileSizeBytes = 26_000_000L,
      releaseNotes = "إضافة نظام التحديث المركزي وإصلاحات أمنية.",
      mandatory = false,
    )

    // Optional update: shows both Update Now and Later
    composeRule.setContent {
      AlSheikhTheme(darkTheme = false) {
        AppUpdatePromptDialog(
          state = AppUpdateUiState.Prompt(release = release, mandatory = false),
          onUpdateNow = {},
          onDismissLater = {},
          onOpenInstallPermissionSettings = {},
        )
      }
    }
    composeRule.onNodeWithText("تحديث موصى به").assertIsDisplayed()
    composeRule.onNodeWithTag("update_now_button").assertIsDisplayed()
    composeRule.onNodeWithTag("update_later_button").assertIsDisplayed()
  }

  @Test
  fun `mandatory update dialog hides later button and permission prompt offers settings action`() {
    val release = AppRelease(
      id = "latest",
      latestVersionCode = 12L,
      latestVersionName = "2.1.0",
      minSupportedVersionCode = 10L,
      apkUrl = "https://github.com/example/alsheikh/releases/download/v2.1.0/app-debug.apk",
      sha256 = "c".repeat(64),
      releaseNotes = "تحديث أمني حرج.",
      mandatory = true,
    )

    composeRule.setContent {
      AlSheikhTheme(darkTheme = false) {
        AppUpdatePromptDialog(
          state = AppUpdateUiState.Prompt(
            release = release,
            mandatory = true,
            needsInstallPermission = true,
          ),
          onUpdateNow = {},
          onDismissLater = {},
          onOpenInstallPermissionSettings = {},
        )
      }
    }

    composeRule.onNodeWithText("تحديث إجباري للأمان والاستقرار").assertIsDisplayed()
    composeRule.onNodeWithTag("update_later_button").assertDoesNotExist()
    composeRule.onNodeWithTag("update_permission_button").assertIsDisplayed()
  }

  @Test
  fun `app release admin screen restricts non-owner and renders publish form for owner`() {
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
    )

    composeRule.setContent {
      AlSheikhTheme(darkTheme = false) {
        AppReleaseAdminScreen(
          data = ownerData,
          latestRemoteRelease = null,
          releaseHistory = emptyList(),
          isPublishing = false,
          isChecking = false,
          onPublishRelease = { _, _, _, _, _, _, _, _, _, _ -> },
          onCheckNow = {},
          onBack = {},
          onShowMessage = {},
        )
      }
    }

    composeRule.onNodeWithText("هوية البناء والتوقيع الحالية").assertIsDisplayed()
    composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("نشر تحديث جديد لجميع الأجهزة"))
    composeRule.onNodeWithTag("release_apk_url_input").assertIsDisplayed()
    composeRule.onNode(hasScrollAction()).performScrollToNode(androidx.compose.ui.test.hasTestTag("publish_release_button"))
    composeRule.onNodeWithTag("publish_release_button").assertExists()
  }

  @Test
  fun `app release admin screen locks publish controls for non-owner`() {
    val nonOwnerData = DiwanWorkspaceData(
      profile = UserProfile(
        id = "uid-2",
        uid = "uid-2",
        email = "staff@gmail.com",
        displayName = "موظف الديوان",
        role = UserRole.ADMIN_STAFF.name,
        status = UserStatus.ACTIVE.name,
      ),
      isPlatformOwner = false,
    )

    composeRule.setContent {
      AlSheikhTheme(darkTheme = false) {
        AppReleaseAdminScreen(
          data = nonOwnerData,
          latestRemoteRelease = null,
          releaseHistory = emptyList(),
          isPublishing = false,
          isChecking = false,
          onPublishRelease = { _, _, _, _, _, _, _, _, _, _ -> },
          onCheckNow = {},
          onBack = {},
          onShowMessage = {},
        )
      }
    }

    composeRule.onNodeWithText("نافذة حصرية لمالك التطبيق").assertIsDisplayed()
    composeRule.onNodeWithTag("publish_release_button").assertDoesNotExist()
  }

  @Test
  fun `diyah inclusion age boundaries 16 17 18 and unknown`() {
    val currentYear = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
    fun yearToMillis(y: Int): Long {
      return java.util.Calendar.getInstance().apply {
        clear()
        set(java.util.Calendar.YEAR, y)
        set(java.util.Calendar.MONTH, 0)
        set(java.util.Calendar.DAY_OF_MONTH, 1)
        set(java.util.Calendar.HOUR_OF_DAY, 12)
      }.timeInMillis
    }

    val m16 = Member(id = "m16", branchId = "b1", familyId = "f1", fullName = "عمر 16", birthDateMillis = yearToMillis(currentYear - 16), status = MemberStatus.ACTIVE.name)
    val m17 = Member(id = "m17", branchId = "b1", familyId = "f1", fullName = "عمر 17", birthDateMillis = yearToMillis(currentYear - 17), status = MemberStatus.ACTIVE.name)
    val m18 = Member(id = "m18", branchId = "b1", familyId = "f1", fullName = "عمر 18", birthDateMillis = yearToMillis(currentYear - 18), status = MemberStatus.ACTIVE.name)
    val mUnknown = Member(id = "mUnknown", branchId = "b1", familyId = "f1", fullName = "مجهول الميلاد", birthDateMillis = 0L, status = MemberStatus.ACTIVE.name)

    val members = listOf(m16, m17, m18, mUnknown)

    // 1. Selecting all active auto-includes 17 and 18 ONLY; excludes 16 (minor) and unknown birth year
    val selAll = DiyahParticipantSelection(selectAllActive = true)
    val resolvedAllIds = selAll.resolveIncludedMembers(members).map { it.id }
    assertTrue("m18 should be auto-included", "m18" in resolvedAllIds)
    assertTrue("m17 should be auto-included", "m17" in resolvedAllIds)
    assertFalse("m16 should NOT be auto-included", "m16" in resolvedAllIds)
    assertFalse("unknown birth year should NOT be auto-included", "mUnknown" in resolvedAllIds)

    // 2. Selecting branch/family also auto-includes 17 & 18 ONLY, leaving 16 & unknown manual
    val selBranch = DiyahParticipantSelection(selectedBranchIds = setOf("b1"))
    val resolvedBranchIds = selBranch.resolveIncludedMembers(members).map { it.id }
    assertEquals(setOf("m17", "m18"), resolvedBranchIds.toSet())

    // 3. Manual inclusion of minor (16) and unknown-birth-year member works alongside selectAllActive
    val selManual = DiyahParticipantSelection(
      selectAllActive = true,
      selectedIndividualIds = setOf("m16", "mUnknown"),
    )
    val resolvedManualIds = selManual.resolveIncludedMembers(members).map { it.id }
    assertTrue("m16 included manually", "m16" in resolvedManualIds)
    assertTrue("mUnknown included manually", "mUnknown" in resolvedManualIds)
    assertTrue("m17 auto-included", "m17" in resolvedManualIds)
    assertTrue("m18 auto-included", "m18" in resolvedManualIds)

    // 4. Manual exclusion of an auto-included 17-year-old works
    val selExclude17 = DiyahParticipantSelection(
      selectAllActive = true,
      manuallyExcludedIds = setOf("m17"),
    )
    assertEquals(listOf("m18"), selExclude17.resolveIncludedMembers(members).map { it.id })
  }
}
