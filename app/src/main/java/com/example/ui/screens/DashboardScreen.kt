package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Diversity3
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.components.CaseStatusBadge
import com.example.ui.components.DiwanCard
import com.example.ui.components.EmptyStateView
import com.example.ui.components.MinimalDiyahSummaryChart
import com.example.ui.components.MinimalPill
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatTile
import com.example.ui.theme.GoldDeepText
import com.example.ui.theme.GoldSoftBg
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
  onOpenCaseDetail: (String) -> Unit,
  onOpenMemberDetail: (String) -> Unit,
  onOpenAuditLogs: () -> Unit,
  onSeedDemoData: () -> Unit,
  onOpenBranchesTab: () -> Unit,
  onOpenMembersTab: () -> Unit,
  onOpenCasesTab: () -> Unit,
) {
  val m = data.metrics
  val profile = data.profile
  val totalTargetAmount = remember(data.cases) {
    data.cases.sumOf { it.targetAmount }
  }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // Minimal Header & Quick Search
    item {
      DiwanCard(contentPadding = 16.dp) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "مرحباً، ${profile?.displayName?.ifBlank { "الشيخ" } ?: "الشيخ"}",
              style = MaterialTheme.typography.headlineSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(2.dp))
            Text(
              text = data.tribe?.name ?: "الديوان العشائري الرقمي",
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

        Spacer(Modifier.height(14.dp))

        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onOpenGlobalSearch)
            .testTag("dashboard_quick_search"),
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.background,
          border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              Icons.Outlined.Search,
              contentDescription = "بحث سريع",
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(10.dp))
            Text(
              text = "ابحث عن فرد، فخذ، عائلة، أو دية...",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        if (profile?.effectiveCanManageMembers == true || profile?.effectiveCanManageCases == true) {
          Spacer(Modifier.height(12.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            if (profile.effectiveCanManageMembers) {
              Button(
                onClick = onOpenAddMember,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                  containerColor = MaterialTheme.colorScheme.primary,
                  contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                modifier = Modifier
                  .weight(1f)
                  .testTag("quick_add_member"),
              ) {
                Icon(Icons.Outlined.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("إضافة فرد", maxLines = 1)
              }
            }
            if (profile.effectiveCanManageCases) {
              OutlinedButton(
                onClick = onOpenCreateCase,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                  .weight(1f)
                  .testTag("quick_create_case"),
              ) {
                Icon(Icons.Outlined.AddCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("إنشاء دية", maxLines = 1)
              }
            }
          }
        }
      }
    }

    // Demo Data Prompt if workspace is completely empty and user is Sheikh
    if (m.totalActiveMembers == 0 && m.totalBranches == 0 && profile?.isSheikhRole == true) {
      item {
        EmptyStateView(
          icon = Icons.Outlined.Groups,
          title = "الديوان جاهز للعمل",
          subtitle = "ابدأ بإضافة الأفخاذ والعوائل والأفراد يدوياً، أو حمّل بيانات تجريبية لاختبار النظام وحذفها لاحقاً.",
          actionLabel = "تحميل بيانات تجريبية للاختبار",
          onAction = onSeedDemoData,
        )
      }
    }

    // Clan Overview KPI Cards
    item {
      SectionHeader(title = "إحصائيات العشيرة")
      Spacer(Modifier.height(6.dp))
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          StatTile(
            title = "الأفخاذ",
            value = ClanFormatters.formatNumber(m.totalBranches.toLong()),
            icon = Icons.Outlined.AccountTree,
            modifier = Modifier.weight(1f),
            onClick = onOpenBranchesTab,
          )
          StatTile(
            title = "العوائل",
            value = ClanFormatters.formatNumber(m.totalFamilies.toLong()),
            icon = Icons.Outlined.Diversity3,
            modifier = Modifier.weight(1f),
            onClick = onOpenBranchesTab,
          )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          StatTile(
            title = "الأفراد النشطون",
            value = ClanFormatters.formatNumber(m.totalActiveMembers.toLong()),
            subtitle = "بالغون: ${ClanFormatters.formatNumber(m.adultsCount.toLong())} • قاصرون: ${ClanFormatters.formatNumber(m.minorsCount.toLong())}",
            icon = Icons.Outlined.Groups,
            modifier = Modifier.weight(1f),
            onClick = onOpenMembersTab,
          )
          StatTile(
            title = "الديات المفتوحة",
            value = ClanFormatters.formatNumber(m.openCasesCount.toLong()),
            subtitle = "إجمالي القضايا: ${ClanFormatters.formatNumber(data.cases.size.toLong())}",
            icon = Icons.Outlined.Gavel,
            modifier = Modifier.weight(1f),
            accentBg = GoldSoftBg,
            accentTint = GoldDeepText,
            onClick = onOpenCasesTab,
          )
        }
      }
    }

    // Diyah Financial Summary Card + Lightweight Bar Chart
    item {
      SectionHeader(title = "ملخص الديات والتحصيل", actionLabel = "الديات", onAction = onOpenCasesTab)
      Spacer(Modifier.height(6.dp))
      DiwanCard(contentPadding = 16.dp) {
        MinimalDiyahSummaryChart(
          targetAmount = totalTargetAmount,
          collectedAmount = m.totalCollectedAmount,
          remainingAmount = m.totalRemainingAmount,
        )
      }
    }

    // Recent Cases
    if (data.cases.isNotEmpty()) {
      item {
        SectionHeader(
          title = "آخر الديات",
          actionLabel = "عرض الكل",
          onAction = onOpenCasesTab,
        )
      }
      items(data.cases.take(3), key = { "dash_case_${it.id}" }) { c ->
        DiwanCard(onClick = { onOpenCaseDetail(c.id) }, contentPadding = 14.dp) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(c.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
              Spacer(Modifier.height(2.dp))
              Text(
                "${c.referenceNumber} • ${c.includedCount} فرد",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            CaseStatusBadge(c.statusEnum)
          }
          Spacer(Modifier.height(10.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              "المحصل: ${ClanFormatters.formatIqd(c.totalCollectedAmount)}",
              style = MaterialTheme.typography.labelMedium,
              color = StatusPaidText,
            )
            Text(
              "المستهدف: ${ClanFormatters.formatIqd(c.targetAmount)}",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }

    // Recent Payments
    if (data.payments.isNotEmpty()) {
      item {
        SectionHeader(title = "آخر المدفوعات")
      }
      items(data.payments.take(3), key = { "dash_pay_${it.id}" }) { p ->
        DiwanCard(contentPadding = 14.dp) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
              Box(
                modifier = Modifier
                  .size(34.dp)
                  .clip(RoundedCornerShape(8.dp))
                  .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  Icons.Outlined.Payments,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(18.dp),
                )
              }
              Spacer(Modifier.width(10.dp))
              Column {
                Text(p.memberName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                  "${p.caseTitle} • ${ClanFormatters.formatDate(p.paymentDateMillis)}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            Text(
              text = ClanFormatters.formatIqd(p.amount),
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = if (p.amount >= 0) StatusPaidText else StatusPartialText,
            )
          }
        }
      }
    }

    // Recent Audit Logs
    if (data.auditLogs.isNotEmpty()) {
      item {
        SectionHeader(title = "آخر العمليات والتعديلات", actionLabel = "السجل الكامل", onAction = onOpenAuditLogs)
      }
      items(data.auditLogs.take(4), key = { "dash_log_${it.id}" }) { log ->
        DiwanCard(contentPadding = 14.dp) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              Icons.Outlined.History,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(log.summary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
              Text(
                "${log.actorName} • ${ClanFormatters.formatTimestamp(log.createdAt)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }
  }
}
