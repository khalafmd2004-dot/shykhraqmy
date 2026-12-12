package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.CaseStatus
import com.example.ui.components.CaseStatusBadge
import com.example.ui.components.EmptyStateView
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassDepth
import com.example.ui.components.LiquidGlassAmbientBackground
import com.example.ui.components.MinimalProgressBar
import com.example.ui.components.staggeredEntrance
import com.example.ui.theme.LocalLiquidGlassPalette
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
  val glass = LocalLiquidGlassPalette.current
  var statusFilter by remember { mutableStateOf<CaseStatus?>(null) }
  val canManageCases = data.profile?.effectiveCanManageCases == true

  val filteredCases = remember(data.cases, statusFilter) {
    data.cases.filter { c -> statusFilter == null || c.statusEnum == statusFilter }
  }

  LiquidGlassAmbientBackground {
    Box(modifier = Modifier.fillMaxSize()) {
      Column(modifier = Modifier.fillMaxSize()) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .background(glass.glassElevated)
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
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(0.8.dp)
            .background(glass.specularBottomRim),
        )

        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(16.dp, 14.dp, 16.dp, 92.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          if (filteredCases.isEmpty()) {
            item {
              EmptyStateView(
                icon = Icons.Outlined.Gavel,
                title = "لا توجد قضايا ديات",
                subtitle = "أنشئ قضية دية جديدة، وحدد الأفراد المشمولين وحصة كل فرد بصورة مستقلة.",
                actionLabel = if (canManageCases) "إنشاء دية جديدة" else null,
                onAction = if (canManageCases) onOpenCreateCase else null,
                modifier = Modifier.staggeredEntrance(0),
              )
            }
          } else {
            itemsIndexed(filteredCases, key = { _, c -> c.id }) { idx, c ->
              val caseMembers = data.caseMembers.filter { it.caseId == c.id }
              val summary = com.example.util.DiyahMath.summarizeCase(c, caseMembers)
              val collected = summary.totalCollectedAmount
              val remaining = summary.totalRemainingAmount
              val denominator = if (summary.netCollectibleAmount > 0L) summary.netCollectibleAmount else c.targetAmount
              val progress = if (denominator > 0L) {
                (collected.toFloat() / denominator.toFloat()).coerceIn(0f, 1f)
              } else 0f

              GlassCard(
                onClick = { onOpenCaseDetail(c.id) },
                depth = GlassDepth.REGULAR,
                contentPadding = 16.dp,
                modifier = Modifier
                  .staggeredEntrance(idx)
                  .testTag("case_card_${c.id}"),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.Top,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      c.title,
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                      "${c.referenceNumber} • ${ClanFormatters.formatTimestamp(c.createdAt)} • ${summary.includedCount} رأس مشمول",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  Spacer(Modifier.width(8.dp))
                  CaseStatusBadge(c.statusEnum)
                }

                Spacer(Modifier.height(14.dp))
                MinimalProgressBar(
                  progress = progress,
                  fillColor = if (c.statusEnum == CaseStatus.OPEN) MutedGold else StatusPaidText,
                )
                Spacer(Modifier.height(12.dp))

                GlassCard(
                  depth = GlassDepth.SUBTLE,
                  shape = RoundedCornerShape(16.dp),
                  cornerRadiusDp = 16.dp,
                  contentPadding = 12.dp,
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text("المبلغ الإجمالي", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                      Text(
                        ClanFormatters.formatIqd(c.targetAmount),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                      Text("حصة الفرد", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                      Text(
                        summary.formattedPerHeadShare(),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = glass.accentTint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                  }
                  Spacer(Modifier.height(8.dp))
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text("المحصل", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                      Text(
                        ClanFormatters.formatIqd(collected),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = StatusPaidText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                      Text("المتبقي الفعلي", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                      Text(
                        ClanFormatters.formatIqd(remaining),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = StatusPartialText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                  }
                }

                Spacer(Modifier.height(8.dp))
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
          shape = RoundedCornerShape(18.dp),
          containerColor = MaterialTheme.colorScheme.primary,
          contentColor = MaterialTheme.colorScheme.onPrimary,
          elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp),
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
}
