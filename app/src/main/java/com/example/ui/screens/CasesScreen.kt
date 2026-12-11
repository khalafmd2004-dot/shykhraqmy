package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.CaseStatus
import com.example.ui.components.CaseStatusBadge
import com.example.ui.components.DiwanCard
import com.example.ui.components.EmptyStateView
import com.example.ui.components.MinimalProgressBar
import com.example.ui.theme.MutedGold
import com.example.ui.theme.StatusPaidText
import com.example.ui.theme.StatusPartialText
import com.example.util.ClanFormatters
import com.example.viewmodel.DiwanWorkspaceData

@Composable
fun CasesScreen(
  data: DiwanWorkspaceData,
  onOpenCreateCase: () -> Unit,
  onOpenCaseDetail: (String) -> Unit,
) {
  var statusFilter by remember { mutableStateOf<CaseStatus?>(null) }
  val canManageCases = data.profile?.effectiveCanManageCases == true

  val filteredCases = remember(data.cases, statusFilter) {
    data.cases.filter { c -> statusFilter == null || c.statusEnum == statusFilter }
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background),
  ) {
    Column(modifier = Modifier.fillMaxSize()) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .background(MaterialTheme.colorScheme.surface)
          .padding(horizontal = 16.dp, vertical = 10.dp),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          MinimalFilterChip(
            selected = statusFilter == null,
            onClick = { statusFilter = null },
            label = "الكل (${data.cases.size})",
          )
          CaseStatus.entries.forEach { st ->
            val cnt = data.cases.count { it.statusEnum == st }
            MinimalFilterChip(
              selected = statusFilter == st,
              onClick = { statusFilter = if (statusFilter == st) null else st },
              label = "${st.arabicLabel} ($cnt)",
            )
          }
        }
      }
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 88.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (filteredCases.isEmpty()) {
          item {
            EmptyStateView(
              icon = Icons.Outlined.Gavel,
              title = "لا توجد قضايا ديات",
              subtitle = "أنشئ قضية دية جديدة، وحدد الأفراد المشمولين وحصة كل فرد بصورة مستقلة.",
              actionLabel = if (canManageCases) "إنشاء دية جديدة" else null,
              onAction = if (canManageCases) onOpenCreateCase else null,
            )
          }
        } else {
          items(filteredCases, key = { it.id }) { c ->
            val caseMembers = data.caseMembers.filter { it.caseId == c.id }
            val summary = com.example.util.DiyahMath.summarizeCase(c, caseMembers)
            val collected = summary.totalCollectedAmount
            val remaining = summary.totalRemainingAmount
            val denominator = if (summary.netCollectibleAmount > 0L) summary.netCollectibleAmount else c.targetAmount
            val progress = if (denominator > 0L) {
              (collected.toFloat() / denominator.toFloat()).coerceIn(0f, 1f)
            } else 0f

            DiwanCard(
              onClick = { onOpenCaseDetail(c.id) },
              modifier = Modifier.testTag("case_card_${c.id}"),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(c.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                  Spacer(Modifier.height(2.dp))
                  Text(
                    "${c.referenceNumber} • ${ClanFormatters.formatTimestamp(c.createdAt)} • ${summary.includedCount} رأس مشمول",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Spacer(Modifier.width(8.dp))
                CaseStatusBadge(c.statusEnum)
              }
              Spacer(Modifier.height(12.dp))
              MinimalProgressBar(
                progress = progress,
                fillColor = if (c.statusEnum == CaseStatus.OPEN) MutedGold else MaterialTheme.colorScheme.primary,
              )
              Spacer(Modifier.height(10.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text("المبلغ الإجمالي", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  Text(ClanFormatters.formatIqd(c.targetAmount), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                }
                Column(modifier = Modifier.weight(1f)) {
                  Text("حصة الفرد", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  Text(summary.formattedPerHeadShare(), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
              }
              Spacer(Modifier.height(8.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text("المحصل", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  Text(ClanFormatters.formatIqd(collected), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = StatusPaidText)
                }
                Column(modifier = Modifier.weight(1f)) {
                  Text("المتبقي الفعلي", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  Text(ClanFormatters.formatIqd(remaining), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = StatusPartialText)
                }
              }
              Spacer(Modifier.height(6.dp))
              Text(
                text = "الموزع: ${ClanFormatters.formatIqd(summary.totalSharesAmount)} • الممتنعون: ${summary.refusedCount} • المعفيون: ${summary.exemptedCount} • غير الداخلين: ${summary.notIncludedCount}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }

    if (canManageCases) {
      FloatingActionButton(
        onClick = onOpenCreateCase,
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        modifier = Modifier
          .align(Alignment.BottomStart)
          .padding(16.dp)
          .testTag("cases_fab_create"),
      ) {
        Icon(Icons.Outlined.Add, contentDescription = "إنشاء دية جديدة")
      }
    }
  }
}
