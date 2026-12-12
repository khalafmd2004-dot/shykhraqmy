package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.components.AlSheikhMotion
import com.example.ui.components.ConfirmSensitiveDialog
import com.example.ui.components.DiwanCard
import com.example.ui.components.ExpandableSection
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonTone
import com.example.ui.components.GlassToolbar
import com.example.ui.components.LiquidGlassAmbientBackground
import com.example.ui.components.MinimalPill
import com.example.ui.components.SectionHeader
import com.example.ui.components.staggeredEntrance
import com.example.ui.theme.GoldDeepText
import com.example.ui.theme.GoldSoftBg
import com.example.ui.theme.LocalLiquidGlassPalette
import com.example.ui.theme.StatusUnpaidText
import com.example.viewmodel.DiwanWorkspaceData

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
  val glass = LocalLiquidGlassPalette.current
  val profile = data.profile
  var showSignOutConfirm by remember { mutableStateOf(false) }
  var advancedExpanded by remember { mutableStateOf(true) }
  val displayName = profile?.displayName?.ifBlank { profile.email } ?: "الإدارة"
  val initialChar = displayName.firstOrNull()?.toString() ?: "أ"
  val chevronRotation by animateFloatAsState(
    targetValue = if (advancedExpanded) 180f else 0f,
    animationSpec = tween(AlSheikhMotion.FAST_MS, easing = FastOutSlowInEasing),
    label = "more_advanced_chevron",
  )

  val listBody: @Composable (Modifier) -> Unit = { bodyModifier ->
    LazyColumn(
      modifier = bodyModifier.fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        DiwanCard(modifier = Modifier.staggeredEntrance(0)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              modifier = Modifier.weight(1f),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Surface(
                shape = CircleShape,
                color = glass.accentSoftBg,
                border = BorderStroke(0.9.dp, glass.accentTint.copy(alpha = 0.28f)),
                modifier = Modifier.size(46.dp),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Text(
                    text = initialChar,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = glass.accentTint,
                  )
                }
              }
              Spacer(Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = displayName,
                  style = MaterialTheme.typography.titleLarge,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = profile?.email ?: "",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
            Spacer(Modifier.width(8.dp))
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
        DiwanCard(contentPadding = 0.dp, modifier = Modifier.staggeredEntrance(1)) {
          if (profile?.effectiveCanViewReports == true) {
            MoreActionRow(
              icon = Icons.Outlined.Assessment,
              title = "مركز التقارير والكشوفات",
              subtitle = "كشوفات الأفراد والديات، التصفية، التصدير PDF وExcel، والطباعة",
              testTag = "more_reports_tile",
              onClick = onOpenReports,
            )
            HorizontalDivider(
              thickness = 0.75.dp,
              color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
            )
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
        Spacer(Modifier.height(2.dp))
        Surface(
          onClick = { advancedExpanded = !advancedExpanded },
          shape = RoundedCornerShape(16.dp),
          color = glass.glassElevated,
          border = BorderStroke(0.85.dp, glass.specularTopRim),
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
              imageVector = Icons.Outlined.ExpandMore,
              contentDescription = if (advancedExpanded) "إخفاء" else "عرض",
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.rotate(chevronRotation),
            )
          }
        }
      }

      item {
        ExpandableSection(expanded = advancedExpanded) {
          DiwanCard(contentPadding = 0.dp) {
            MoreActionRow(
              icon = Icons.Outlined.History,
              title = "سجل العمليات والتدقيق",
              subtitle = "تتبع الإضافات والاستبعادات والمدفوعات وعكس العمليات",
              testTag = "more_audit_tile",
              onClick = onOpenAuditLogs,
            )
            HorizontalDivider(
              thickness = 0.75.dp,
              color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
            )
            if (profile?.isSheikhRole == true) {
              MoreActionRow(
                icon = Icons.Outlined.AdminPanelSettings,
                title = "فريق الإدارة والصلاحيات",
                subtitle = "دعوة موظفي الإدارة وتخصيص صلاحياتهم",
                testTag = "more_team_tile",
                onClick = onOpenTeamManagement,
              )
              HorizontalDivider(
                thickness = 0.75.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
              )
            }
            if (data.isPlatformOwner) {
              MoreActionRow(
                icon = Icons.Outlined.WorkspacePremium,
                title = "إدارة الشيوخ والعشائر (خاص بك)",
                subtitle = "نافذة حصرية لدعوة شيوخ جدد وإنشاء دواوين مستقلة",
                testTag = "more_platform_sheikhs_tile",
                onClick = onOpenPlatformSheikhs,
              )
              HorizontalDivider(
                thickness = 0.75.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
              )
              MoreActionRow(
                icon = Icons.Outlined.SystemUpdate,
                title = "تحديثات وإصدارات التطبيق (خاص بك)",
                subtitle = "نشر التحديثات المركزية والإجبارية وإدارة إصدارات APK",
                testTag = "more_app_updates_tile",
                onClick = onOpenAppUpdates,
              )
              HorizontalDivider(
                thickness = 0.75.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
              )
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
        GlassButton(
          onClick = { showSignOutConfirm = true },
          tone = GlassButtonTone.DESTRUCTIVE,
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
    LiquidGlassAmbientBackground {
      Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
          GlassToolbar(
            title = "الإدارة والحساب",
            onBack = onBack,
            backTestTag = "more_back",
          )
        },
      ) { innerPadding ->
        listBody(Modifier.padding(innerPadding))
      }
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
      val glass = LocalLiquidGlassPalette.current
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = glass.accentSoftBg,
        border = BorderStroke(0.75.dp, glass.accentTint.copy(alpha = 0.22f)),
        modifier = Modifier.size(40.dp),
      ) {
        Icon(
          imageVector = icon,
          contentDescription = title,
          tint = glass.accentTint,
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
