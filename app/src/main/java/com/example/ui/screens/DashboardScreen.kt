package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Diversity3
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.components.AnimatedMetricText
import com.example.ui.components.EmptyStateView
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonTone
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassDepth
import com.example.ui.components.GlassStatCard
import com.example.ui.components.KeyValueRow
import com.example.ui.components.LiquidGlassAmbientBackground
import com.example.ui.components.MinimalDiyahSummaryChart
import com.example.ui.components.MinimalPill
import com.example.ui.components.SectionHeader
import com.example.ui.components.pressableScale
import com.example.ui.components.staggeredEntrance
import com.example.ui.theme.DarkGoldAccent
import com.example.ui.theme.DarkText
import com.example.ui.theme.GoldSoftBg
import com.example.ui.theme.LocalLiquidGlassPalette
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
  onOpenAuditLogs: () -> Unit = {},
) {
  val glass = LocalLiquidGlassPalette.current
  val m = data.metrics
  val profile = data.profile
  val recentLogs = remember(data.auditLogs) { data.auditLogs.take(3) }

  val netCollectible = m.totalCollectedAmount + m.totalRemainingAmount
  val denominator = (if (netCollectible > 0L) netCollectible else m.totalRequiredAmount)
    .coerceAtLeast(1L)
  val collectionProgress = (m.totalCollectedAmount.toFloat() / denominator.toFloat()).coerceIn(0f, 1f)

  LiquidGlassAmbientBackground {
    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
      // 1. Floating Executive Hero Glass Panel
      item {
        GlassCard(
          depth = GlassDepth.HERO,
          shape = RoundedCornerShape(26.dp),
          cornerRadiusDp = 26.dp,
          contentPadding = 20.dp,
          modifier = Modifier.staggeredEntrance(0),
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
                color = DarkText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Spacer(Modifier.height(4.dp))
              Text(
                text = data.tribe?.name ?: "الديوان العشائري الرقمي",
                style = MaterialTheme.typography.bodyMedium,
                color = DarkText.copy(alpha = 0.74f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            Spacer(Modifier.width(8.dp))
            MinimalPill(
              text = profile?.roleEnum?.arabicLabel ?: "",
              containerColor = DarkGoldAccent.copy(alpha = 0.18f),
              contentColor = DarkGoldAccent,
            )
          }

          Spacer(Modifier.height(16.dp))

          // Translucent Capsule Search Trigger
          val searchInteraction = remember { MutableInteractionSource() }
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .pressableScale(searchInteraction)
              .clip(RoundedCornerShape(16.dp))
              .clickable(interactionSource = searchInteraction, indication = null, onClick = onOpenGlobalSearch)
              .testTag("dashboard_quick_search"),
            shape = RoundedCornerShape(16.dp),
            color = Color.White.copy(alpha = 0.10f),
            border = BorderStroke(0.85.dp, Color.White.copy(alpha = 0.22f)),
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
                tint = DarkGoldAccent,
                modifier = Modifier.size(19.dp),
              )
              Spacer(Modifier.width(10.dp))
              Text(
                text = "البحث السريع في الأفراد، الأفخاذ والديات...",
                style = MaterialTheme.typography.bodyMedium,
                color = DarkText.copy(alpha = 0.76f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }

          if (profile?.effectiveCanManageMembers == true || profile?.effectiveCanManageCases == true) {
            Spacer(Modifier.height(14.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              if (profile.effectiveCanManageMembers) {
                GlassButton(
                  onClick = onOpenAddMember,
                  tone = GlassButtonTone.GOLD,
                  shape = RoundedCornerShape(14.dp),
                  contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                  modifier = Modifier
                    .weight(1f)
                    .testTag("quick_add_member"),
                ) {
                  Icon(Icons.Outlined.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("إضافة فرد", style = MaterialTheme.typography.titleSmall, maxLines = 1)
                }
              }
              if (profile.effectiveCanManageCases) {
                GlassButton(
                  onClick = onOpenCreateCase,
                  tone = GlassButtonTone.OUTLINED,
                  shape = RoundedCornerShape(14.dp),
                  contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                  modifier = Modifier
                    .weight(1f)
                    .testTag("quick_create_case"),
                ) {
                  Icon(
                    Icons.Outlined.AddCircleOutline,
                    contentDescription = null,
                    tint = DarkText,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(Modifier.width(6.dp))
                  Text("إنشاء دية", style = MaterialTheme.typography.titleSmall, color = DarkText, maxLines = 1)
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
            modifier = Modifier.staggeredEntrance(1),
          )
        }
      }

      // 2. Glass Financial Overview & Chart Panel
      item {
        Column(modifier = Modifier.staggeredEntrance(1)) {
          SectionHeader(
            title = "الملخص المالي والتحصيل",
            actionLabel = "عرض كافة الديات",
            onAction = onOpenCasesTab,
          )
          Spacer(Modifier.height(8.dp))
          GlassCard(depth = GlassDepth.REGULAR, contentPadding = 18.dp) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                  modifier = Modifier.size(36.dp),
                  shape = RoundedCornerShape(11.dp),
                  color = glass.accentSoftBg,
                  border = BorderStroke(0.75.dp, glass.specularTopRim),
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(
                      Icons.Outlined.AccountBalanceWallet,
                      contentDescription = null,
                      tint = glass.accentTint,
                      modifier = Modifier.size(18.dp),
                    )
                  }
                }
                Spacer(Modifier.width(10.dp))
                Text(
                  "حالة التحصيل العام",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
              }
              MinimalPill(
                text = String.format(java.util.Locale.US, "%.0f%%", collectionProgress * 100f),
                containerColor = glass.accentSoftBg,
                contentColor = glass.accentTint,
              )
            }

            Spacer(Modifier.height(16.dp))

            // Prominent Translucent Glass Wells for Collected & Remaining
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              GlassCard(
                modifier = Modifier.weight(1f),
                depth = GlassDepth.SUBTLE,
                shape = RoundedCornerShape(16.dp),
                cornerRadiusDp = 16.dp,
                contentPadding = 14.dp,
              ) {
                Text(
                  text = "المبالغ المحصلة",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(6.dp))
                AnimatedMetricText(
                  text = ClanFormatters.formatIqd(m.totalCollectedAmount),
                  style = MaterialTheme.typography.titleLarge,
                  fontWeight = FontWeight.Bold,
                  color = StatusPaidText,
                )
              }

              GlassCard(
                modifier = Modifier.weight(1f),
                depth = GlassDepth.SUBTLE,
                shape = RoundedCornerShape(16.dp),
                cornerRadiusDp = 16.dp,
                contentPadding = 14.dp,
              ) {
                Text(
                  text = "المبالغ المتبقية",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(6.dp))
                AnimatedMetricText(
                  text = ClanFormatters.formatIqd(m.totalRemainingAmount),
                  style = MaterialTheme.typography.titleLarge,
                  fontWeight = FontWeight.Bold,
                  color = StatusPartialText,
                )
              }
            }

            Spacer(Modifier.height(16.dp))
            MinimalDiyahSummaryChart(
              targetAmount = m.totalRequiredAmount,
              collectedAmount = m.totalCollectedAmount,
              remainingAmount = m.totalRemainingAmount,
            )
            Spacer(Modifier.height(10.dp))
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
              valueColor = glass.accentTint,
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
      }

      // 3. Clan Structural Glass Statistics
      item {
        Column(modifier = Modifier.staggeredEntrance(2)) {
          SectionHeader(title = "هيكل العشيرة والأفراد")
          Spacer(Modifier.height(8.dp))
          Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
              GlassStatCard(
                title = "عدد الأفخاذ",
                value = ClanFormatters.formatNumber(m.totalBranches.toLong()),
                icon = Icons.Outlined.AccountTree,
                modifier = Modifier.weight(1f),
                onClick = onOpenBranchesTab,
              )
              GlassStatCard(
                title = "عدد العوائل",
                value = ClanFormatters.formatNumber(m.totalFamilies.toLong()),
                icon = Icons.Outlined.Diversity3,
                modifier = Modifier.weight(1f),
                onClick = onOpenFamiliesTab,
              )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
              GlassStatCard(
                title = "عدد الأفراد",
                value = ClanFormatters.formatNumber(m.totalActiveMembers.toLong()),
                icon = Icons.Outlined.Groups,
                modifier = Modifier.weight(1f),
                onClick = onOpenMembersTab,
              )
              GlassStatCard(
                title = "الديات النشطة",
                value = ClanFormatters.formatNumber(m.openCasesCount.toLong()),
                icon = Icons.Outlined.Gavel,
                modifier = Modifier.weight(1f),
                accentBg = GoldSoftBg.copy(alpha = if (glass.isDark) 0.20f else 0.9f),
                accentTint = glass.accentTint,
                onClick = onOpenCasesTab,
              )
            }
            if (m.unknownBirthDateCount > 0) {
              GlassCard(
                depth = GlassDepth.SUBTLE,
                containerTint = glass.accentSoftBg,
                contentPadding = 12.dp,
              ) {
                Row(verticalAlignment = Alignment.Top) {
                  Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    tint = glass.accentTint,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(Modifier.width(8.dp))
                  Text(
                    text = "تنبيه التصنيف العمري: يوجد ${m.unknownBirthDateCount} فرد بدون سنة ميلاد محددة، ولا يُشملون تلقائياً في الديات (يُترك قرار شمولهم للمستخدم يدوياً).",
                    style = MaterialTheme.typography.bodySmall,
                    color = glass.accentTint,
                  )
                }
              }
            }
          }
        }
      }

      // 4. Recent Activities Glass Panel
      item {
        Column(modifier = Modifier.staggeredEntrance(3)) {
          SectionHeader(
            title = "أحدث النشاطات",
            actionLabel = "السجل الكامل",
            onAction = onOpenAuditLogs,
          )
          Spacer(Modifier.height(8.dp))
          GlassCard(
            depth = GlassDepth.REGULAR,
            contentPadding = 16.dp,
            modifier = Modifier.testTag("dashboard_recent_activity_panel"),
          ) {
            if (recentLogs.isEmpty()) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Surface(
                  modifier = Modifier.size(36.dp),
                  shape = CircleShape,
                  color = glass.glassSubtle,
                  border = BorderStroke(0.7.dp, glass.specularTopRim),
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(
                      imageVector = Icons.Outlined.History,
                      contentDescription = null,
                      tint = glass.accentTint,
                      modifier = Modifier.size(18.dp),
                    )
                  }
                }
                Spacer(Modifier.width(12.dp))
                Text(
                  text = "ستظهر هنا أحدث الإضافات والمدفوعات والتعديلات في الديوان.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            } else {
              recentLogs.forEachIndexed { index, log ->
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Surface(
                    modifier = Modifier.size(34.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = glass.accentSoftBg,
                    border = BorderStroke(0.7.dp, glass.specularTopRim),
                  ) {
                    Box(contentAlignment = Alignment.Center) {
                      Icon(
                        imageVector = Icons.Outlined.History,
                        contentDescription = null,
                        tint = glass.accentTint,
                        modifier = Modifier.size(17.dp),
                      )
                    }
                  }
                  Spacer(Modifier.width(10.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = log.summary.ifBlank { log.actionType },
                      style = MaterialTheme.typography.bodyMedium,
                      fontWeight = FontWeight.SemiBold,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = "${log.actorName.ifBlank { "الإدارة" }} • ${ClanFormatters.formatTimestamp(log.createdAt)}",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
                if (index < recentLogs.lastIndex) {
                  HorizontalDivider(
                    thickness = 0.7.dp,
                    color = glass.glassBorder.copy(alpha = 0.45f),
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}
