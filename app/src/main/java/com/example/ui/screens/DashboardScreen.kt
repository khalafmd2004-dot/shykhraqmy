package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Diversity3
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.components.DiwanCard
import com.example.ui.components.EmptyStateView
import com.example.ui.components.KeyValueRow
import com.example.ui.components.MinimalPill
import com.example.ui.components.MinimalProgressBar
import com.example.ui.components.SectionHeader
import com.example.ui.theme.GoldDeepText
import com.example.ui.theme.GoldSoftBg
import com.example.ui.theme.MutedGold
import com.example.ui.theme.StatusPaidText
import com.example.ui.theme.StatusPartialText
import com.example.util.ClanFormatters
import com.example.viewmodel.DiwanWorkspaceData

@Composable
fun DashboardScreen(
  data: DiwanWorkspaceData,
  onOpenGlobalSearch: () -> Unit,
  onOpenAddMember: () -> Unit,
  onOpenCreateCase: () -> Unit,
  onSeedDemoData: () -> Unit,
  onOpenBranchesTab: () -> Unit,
  onOpenFamiliesTab: () -> Unit,
  onOpenMembersTab: () -> Unit,
  onOpenCasesTab: () -> Unit,
) {
  val m = data.metrics
  val profile = data.profile

  val netCollectible = m.totalCollectedAmount + m.totalRemainingAmount
  val denominator = (if (netCollectible > 0L) netCollectible else m.totalRequiredAmount)
    .coerceAtLeast(1L)
  val collectionProgress = (m.totalCollectedAmount.toFloat() / denominator.toFloat()).coerceIn(0f, 1f)

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(20.dp),
  ) {
    // 1. Welcome & Quick Search Header (Natural, spacious, integrated)
    item {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(16.dp))
          .padding(20.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "مرحباً، ${profile?.displayName?.ifBlank { "الشيخ" } ?: "الشيخ"}",
              style = MaterialTheme.typography.headlineMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(4.dp))
            Text(
              text = data.tribe?.name ?: "الديوان العشائري الرقمي",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          MinimalPill(
            text = profile?.roleEnum?.arabicLabel ?: "",
            containerColor = if (profile?.isSheikhRole == true) GoldSoftBg else MaterialTheme.colorScheme.primaryContainer,
            contentColor = if (profile?.isSheikhRole == true) GoldDeepText else MaterialTheme.colorScheme.primary,
          )
        }

        Spacer(Modifier.height(16.dp))

        // Quick Search Bar
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onOpenGlobalSearch)
            .testTag("dashboard_quick_search"),
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.background,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              Icons.Outlined.Search,
              contentDescription = "البحث",
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(12.dp))
            Text(
              text = "البحث السريع في الأفراد، الأفخاذ والديات...",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        if (profile?.effectiveCanManageMembers == true || profile?.effectiveCanManageCases == true) {
          Spacer(Modifier.height(14.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            if (profile.effectiveCanManageMembers) {
              Button(
                onClick = onOpenAddMember,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                  containerColor = MaterialTheme.colorScheme.primary,
                  contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                modifier = Modifier
                  .weight(1f)
                  .testTag("quick_add_member"),
              ) {
                Icon(Icons.Outlined.PersonAdd, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("إضافة فرد", style = MaterialTheme.typography.titleSmall, maxLines = 1)
              }
            }
            if (profile.effectiveCanManageCases) {
              OutlinedButton(
                onClick = onOpenCreateCase,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                  .weight(1f)
                  .testTag("quick_create_case"),
              ) {
                Icon(Icons.Outlined.AddCircleOutline, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("إنشاء دية", style = MaterialTheme.typography.titleSmall, maxLines = 1)
              }
            }
          }
        }
      }
    }

    // Empty workspace helper for Sheikh
    if (m.totalActiveMembers == 0 && m.totalBranches == 0 && profile?.isSheikhRole == true) {
      item {
        EmptyStateView(
          icon = Icons.Outlined.Groups,
          title = "الديوان جاهز للعمل",
          subtitle = "ابدأ بإضافة الأفخاذ والعوائل والأفراد يدوياً، أو حمّل بيانات تجريبية للاختبار.",
          actionLabel = "تحميل بيانات تجريبية للاختبار",
          onAction = onSeedDemoData,
        )
      }
    }

    // 2. Financial Summary (Highlighted Collected & Remaining as most prominent elements)
    item {
      SectionHeader(title = "الملخص المالي والتحصيل", actionLabel = "عرض كافة الديات", onAction = onOpenCasesTab)
      Spacer(Modifier.height(8.dp))
      DiwanCard(contentPadding = 20.dp) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              Icons.Outlined.AccountBalanceWallet,
              contentDescription = null,
              tint = GoldDeepText,
              modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(10.dp))
            Text(
              "حالة التحصيل العام",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
          }
          MinimalPill(
            text = "${String.format(java.util.Locale.US, "%.0f%%", collectionProgress * 100f)}",
            containerColor = GoldSoftBg,
            contentColor = GoldDeepText,
          )
        }

        Spacer(Modifier.height(16.dp))

        // Prominent Display of Collected & Remaining Amounts
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          Column(
            modifier = Modifier
              .weight(1f)
              .background(MaterialTheme.colorScheme.background, RoundedCornerShape(12.dp))
              .padding(14.dp),
          ) {
            Text(
              text = "المبالغ المحصلة",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
            Text(
              text = ClanFormatters.formatIqd(m.totalCollectedAmount),
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
              color = StatusPaidText,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }

          Column(
            modifier = Modifier
              .weight(1f)
              .background(MaterialTheme.colorScheme.background, RoundedCornerShape(12.dp))
              .padding(14.dp),
          ) {
            Text(
              text = "المبالغ المتبقية",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
            Text(
              text = ClanFormatters.formatIqd(m.totalRemainingAmount),
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
              color = StatusPartialText,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        Spacer(Modifier.height(16.dp))
        MinimalProgressBar(
          progress = collectionProgress,
          fillColor = MutedGold,
        )
        Spacer(Modifier.height(16.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        KeyValueRow(
          label = "إجمالي المبالغ المطلوبة",
          value = ClanFormatters.formatIqd(m.totalRequiredAmount),
        )
        KeyValueRow(
          label = "الموزع في الحصص",
          value = ClanFormatters.formatIqd(m.totalDistributedSharesAmount),
        )
        KeyValueRow(
          label = "المبالغ المعفاة",
          value = ClanFormatters.formatIqd(m.totalExemptedAmount),
          valueColor = GoldDeepText,
          showDivider = m.excludedPaidAmount > 0L,
        )
        if (m.excludedPaidAmount > 0L) {
          KeyValueRow(
            label = "مدفوعات مستبعدين محفوظة",
            value = ClanFormatters.formatIqd(m.excludedPaidAmount),
            valueColor = MaterialTheme.colorScheme.onSurfaceVariant,
            showDivider = false,
          )
        }
      }
    }

    // 3. Clan Structural Statistics (Clean, uncluttered, distinctive cards)
    item {
      SectionHeader(title = "هيكل العشيرة والأفراد")
      Spacer(Modifier.height(8.dp))
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
          DashboardStatCard(
            title = "عدد الأفخاذ",
            value = ClanFormatters.formatNumber(m.totalBranches.toLong()),
            icon = Icons.Outlined.AccountTree,
            modifier = Modifier.weight(1f),
            onClick = onOpenBranchesTab,
          )
          DashboardStatCard(
            title = "عدد العوائل",
            value = ClanFormatters.formatNumber(m.totalFamilies.toLong()),
            icon = Icons.Outlined.Diversity3,
            modifier = Modifier.weight(1f),
            onClick = onOpenFamiliesTab,
          )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
          DashboardStatCard(
            title = "عدد الأفراد",
            value = ClanFormatters.formatNumber(m.totalActiveMembers.toLong()),
            icon = Icons.Outlined.Groups,
            modifier = Modifier.weight(1f),
            onClick = onOpenMembersTab,
          )
          DashboardStatCard(
            title = "الديات النشطة",
            value = ClanFormatters.formatNumber(m.openCasesCount.toLong()),
            icon = Icons.Outlined.Gavel,
            modifier = Modifier.weight(1f),
            accentBg = GoldSoftBg,
            accentTint = GoldDeepText,
            onClick = onOpenCasesTab,
          )
        }
        if (m.unknownBirthDateCount > 0) {
          Text(
            text = "تنبيه التصنيف العمري: يوجد ${m.unknownBirthDateCount} فرد بدون تاريخ ميلاد محدد ولا يُصنّفون كبالغين تلقائياً.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun DashboardStatCard(
  title: String,
  value: String,
  icon: ImageVector,
  modifier: Modifier = Modifier,
  accentBg: Color = MaterialTheme.colorScheme.primaryContainer,
  accentTint: Color = MaterialTheme.colorScheme.primary,
  onClick: (() -> Unit)? = null,
) {
  DiwanCard(modifier = modifier, onClick = onClick, contentPadding = 16.dp) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
      )
      Spacer(Modifier.width(8.dp))
      Box(
        modifier = Modifier
          .size(36.dp)
          .clip(RoundedCornerShape(10.dp))
          .background(accentBg),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = title,
          tint = accentTint,
          modifier = Modifier.size(20.dp),
        )
      }
    }
    Spacer(Modifier.height(12.dp))
    Text(
      text = value,
      style = MaterialTheme.typography.headlineMedium,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.onSurface,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}
