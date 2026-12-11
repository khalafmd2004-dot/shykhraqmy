package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.ConfirmSensitiveDialog
import com.example.ui.components.DiwanCard
import com.example.ui.components.MinimalPill
import com.example.ui.components.SectionHeader
import com.example.ui.theme.GoldDeepText
import com.example.ui.theme.GoldSoftBg
import com.example.ui.theme.StatusUnpaidText
import com.example.viewmodel.DiwanWorkspaceData

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoreScreen(
  data: DiwanWorkspaceData,
  showTopBar: Boolean = false,
  onBack: () -> Unit,
  onOpenDirectory: () -> Unit,
  onOpenReports: () -> Unit,
  onOpenAuditLogs: () -> Unit,
  onOpenTeamManagement: () -> Unit,
  onOpenPlatformSheikhs: () -> Unit,
  onOpenAppUpdates: () -> Unit = {},
  onOpenSettingsBackup: () -> Unit,
  onSignOut: () -> Unit,
) {
  val profile = data.profile
  var showSignOutConfirm by remember { mutableStateOf(false) }
  var advancedExpanded by remember { mutableStateOf(true) }

  val listBody: @Composable (Modifier) -> Unit = { bodyModifier ->
    LazyColumn(
      modifier = bodyModifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        DiwanCard {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = profile?.displayName?.ifBlank { profile.email } ?: "الإدارة",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = profile?.email ?: "",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            MinimalPill(
              text = profile?.roleEnum?.arabicLabel ?: "",
              containerColor = if (profile?.isSheikhRole == true) GoldSoftBg else MaterialTheme.colorScheme.primaryContainer,
              contentColor = if (profile?.isSheikhRole == true) GoldDeepText else MaterialTheme.colorScheme.primary,
            )
          }
        }
      }

      item {
        SectionHeader(title = "التقارير والتواصل")
        Spacer(Modifier.height(6.dp))
        DiwanCard(contentPadding = 0.dp) {
          if (profile?.effectiveCanViewReports == true) {
            MoreActionRow(
              icon = Icons.Outlined.Assessment,
              title = "مركز التقارير والكشوفات",
              subtitle = "كشوفات الأفراد والديات، التصفية، التصدير PDF وExcel، والطباعة",
              testTag = "more_reports_tile",
              onClick = onOpenReports,
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
          }
          MoreActionRow(
            icon = Icons.Outlined.Contacts,
            title = "دليل أرقام التواصل",
            subtitle = "الوصول السريع لهواتف أفراد العشيرة والاتصال المباشر",
            testTag = "more_directory_tile",
            onClick = onOpenDirectory,
          )
        }
      }

      item {
        Spacer(Modifier.height(4.dp))
        Surface(
          onClick = { advancedExpanded = !advancedExpanded },
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surface,
          border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth().testTag("more_advanced_toggle"),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "القسم المتقدم والإدارة",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Icon(
              imageVector = if (advancedExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
              contentDescription = if (advancedExpanded) "إخفاء" else "عرض",
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      if (advancedExpanded) {
        item {
          DiwanCard(contentPadding = 0.dp) {
            MoreActionRow(
              icon = Icons.Outlined.History,
              title = "سجل العمليات والتدقيق",
              subtitle = "تتبع الإضافات والاستبعادات والمدفوعات وعكس العمليات",
              testTag = "more_audit_tile",
              onClick = onOpenAuditLogs,
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            if (profile?.isSheikhRole == true) {
              MoreActionRow(
                icon = Icons.Outlined.AdminPanelSettings,
                title = "فريق الإدارة والصلاحيات",
                subtitle = "دعوة موظفي الإدارة وتخصيص صلاحياتهم",
                testTag = "more_team_tile",
                onClick = onOpenTeamManagement,
              )
              HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
            if (data.isPlatformOwner) {
              MoreActionRow(
                icon = Icons.Outlined.WorkspacePremium,
                title = "إدارة الشيوخ والعشائر (خاص بك)",
                subtitle = "نافذة حصرية لدعوة شيوخ جدد وإنشاء دواوين مستقلة",
                testTag = "more_platform_sheikhs_tile",
                onClick = onOpenPlatformSheikhs,
              )
              HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
              MoreActionRow(
                icon = Icons.Outlined.SystemUpdate,
                title = "تحديثات وإصدارات التطبيق (خاص بك)",
                subtitle = "نشر التحديثات المركزية والإجبارية وإدارة إصدارات APK",
                testTag = "more_app_updates_tile",
                onClick = onOpenAppUpdates,
              )
              HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
            MoreActionRow(
              icon = Icons.Outlined.Settings,
              title = "الإعدادات والنسخ الاحتياطي",
              subtitle = "سن البلوغ، الخصوصية، التصدير والاستعادة اليدوية، والبيانات التجريبية",
              testTag = "more_settings_tile",
              onClick = onOpenSettingsBackup,
            )
          }
        }
      }

      item {
        Spacer(Modifier.height(6.dp))
        OutlinedButton(
          onClick = { showSignOutConfirm = true },
          shape = RoundedCornerShape(10.dp),
          colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusUnpaidText),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("more_sign_out_button"),
        ) {
          Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text("تسجيل الخروج من الحساب")
        }
      }
    }
  }

  if (showTopBar) {
    Scaffold(
      containerColor = MaterialTheme.colorScheme.background,
      contentWindowInsets = WindowInsets(0, 0, 0, 0),
      topBar = {
        Column(modifier = Modifier.background(MaterialTheme.colorScheme.surface)) {
          TopAppBar(
            title = { Text("الإدارة والحساب", fontWeight = FontWeight.Bold) },
            navigationIcon = {
              IconButton(onClick = onBack, modifier = Modifier.testTag("more_back")) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "رجوع")
              }
            },
            colors = TopAppBarDefaults.topAppBarColors(
              containerColor = MaterialTheme.colorScheme.surface,
              titleContentColor = MaterialTheme.colorScheme.onSurface,
              navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
            ),
          )
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
      },
    ) { innerPadding ->
      listBody(Modifier.padding(innerPadding))
    }
  } else {
    listBody(Modifier)
  }

  if (showSignOutConfirm) {
    ConfirmSensitiveDialog(
      title = "تسجيل الخروج",
      message = "هل تريد تسجيل الخروج من تطبيق الشيخ؟",
      confirmLabel = "خروج",
      isDestructive = true,
      onConfirm = onSignOut,
      onDismiss = { showSignOutConfirm = false },
    )
  }
}

@Composable
private fun MoreActionRow(
  icon: ImageVector,
  title: String,
  subtitle: String,
  testTag: String,
  onClick: () -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onClick)
      .padding(horizontal = 14.dp, vertical = 14.dp)
      .testTag(testTag),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(
      modifier = Modifier.weight(1f),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.size(40.dp),
      ) {
        Icon(
          imageVector = icon,
          contentDescription = title,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.padding(9.dp),
        )
      }
      Spacer(Modifier.width(12.dp))
      Column {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(
          subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
    Icon(
      Icons.AutoMirrored.Outlined.ArrowForward,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.size(18.dp),
    )
  }
}
