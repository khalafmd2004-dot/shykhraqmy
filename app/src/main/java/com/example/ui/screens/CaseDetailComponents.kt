package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PersonRemove
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.CaseMember
import com.example.model.DiyahCase
import com.example.model.PaymentStatus
import com.example.ui.components.AnimatedMetricText
import com.example.ui.components.DiwanCard
import com.example.ui.components.DiwanTonalWell
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonTone
import com.example.ui.components.PaymentStatusBadge
import com.example.ui.theme.LocalLiquidGlassPalette
import com.example.ui.theme.StatusExemptText
import com.example.ui.theme.StatusPaidText
import com.example.ui.theme.StatusPartialText
import com.example.ui.theme.StatusUnpaidText
import com.example.util.ClanFormatters
import com.example.util.DiyahMath
import com.example.util.ExportUtils

@Composable
internal fun CaseMemberRowCard(
  cm: CaseMember,
  linkedMember: com.example.model.Member? = null,
  adultThreshold: Int = ClanFormatters.DEFAULT_ADULT_AGE_THRESHOLD,
  isCaseClosed: Boolean,
  canRecordPayments: Boolean,
  canManageCases: Boolean,
  onOpenProfile: () -> Unit,
  onRecordPayment: () -> Unit,
  onViewHistory: () -> Unit,
  onEditShare: () -> Unit,
  onMarkRefused: () -> Unit,
  onExempt: () -> Unit,
  onExclude: () -> Unit,
  onRestore: () -> Unit,
) {
  val glass = LocalLiquidGlassPalette.current
  var menuExpanded by remember { mutableStateOf(false) }
  val canPayStatus = cm.statusEnum == PaymentStatus.UNPAID ||
    cm.statusEnum == PaymentStatus.PARTIAL ||
    cm.statusEnum == PaymentStatus.REFUSED
  val ageLabel = linkedMember?.let { ClanFormatters.formatAgeLabel(it.birthDateMillis, adultThreshold) }

  DiwanCard(
    onClick = onOpenProfile,
    contentPadding = 14.dp,
    modifier = Modifier.testTag("case_member_card_${cm.id}"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.Top,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(cm.memberName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(2.dp))
        Text(
          if (ageLabel != null) "${cm.branchName} • ${cm.familyName} • $ageLabel" else "${cm.branchName} • ${cm.familyName}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Spacer(Modifier.width(8.dp))
      PaymentStatusBadge(cm.statusEnum)
    }

    when (cm.statusEnum) {
      PaymentStatus.REFUSED -> {
        Spacer(Modifier.height(8.dp))
        val reason = cm.refusalReason?.ifBlank { null } ?: "مسجل كممتنع عن الدفع"
        Text(
          "سبب الامتناع: $reason",
          style = MaterialTheme.typography.bodySmall,
          color = StatusUnpaidText,
          fontWeight = FontWeight.Medium,
        )
        if (!cm.refusalNotes.isNullOrBlank()) {
          Text(
            "ملاحظات: ${cm.refusalNotes}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      PaymentStatus.EXEMPTED -> {
        if (!cm.exemptionReason.isNullOrBlank() || !cm.exemptionApprovedBy.isNullOrBlank()) {
          Spacer(Modifier.height(8.dp))
          val reasonPart = cm.exemptionReason?.let { "سبب الإعفاء: $it" } ?: ""
          val approverPart = cm.exemptionApprovedBy?.let { "الجهة المعتمدة: $it" } ?: ""
          Text(
            listOf(reasonPart, approverPart).filter { it.isNotEmpty() }.joinToString(" • "),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      PaymentStatus.NOT_INCLUDED -> {
        Spacer(Modifier.height(8.dp))
        Text(
          text = cm.exclusionReason?.let { "غير مشمول بالدية • السبب: $it" } ?: "غير مشمول في هذه الدية ولا تُحتسب عليه حصة.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      else -> Unit
    }

    Spacer(Modifier.height(10.dp))
    if (cm.statusEnum == PaymentStatus.NOT_INCLUDED) {
      DiwanTonalWell(contentPadding = 10.dp) {
        Text(
          "لا يُحسب ضمن عدد الرؤوس ولا في إجمالي الدية",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (cm.paidAmount > 0L) {
          Spacer(Modifier.height(2.dp))
          Text(
            "مدفوع سابق محفوظ: ${ClanFormatters.formatIqd(cm.paidAmount)}",
            style = MaterialTheme.typography.bodySmall,
            color = StatusPaidText,
          )
        }
      }
    } else if (cm.statusEnum == PaymentStatus.EXEMPTED) {
      DiwanTonalWell(contentPadding = 10.dp) {
        Text(
          "معفى ومستبعد من عدد الرؤوس ومن حسبة الدية",
          style = MaterialTheme.typography.bodySmall,
          color = StatusExemptText,
        )
        if (cm.paidAmount > 0L) {
          Spacer(Modifier.height(2.dp))
          Text(
            "مدفوع سابق قبل الإعفاء: ${ClanFormatters.formatIqd(cm.paidAmount)}",
            style = MaterialTheme.typography.bodySmall,
            color = StatusPaidText,
          )
        }
      }
    } else {
      DiwanTonalWell(contentPadding = 10.dp) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("الحصة", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
              ClanFormatters.formatIqd(cm.shareAmount),
              style = MaterialTheme.typography.bodySmall,
              fontWeight = FontWeight.SemiBold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Column(modifier = Modifier.weight(1f)) {
            Text("المدفوع", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
              ClanFormatters.formatIqd(cm.paidAmount),
              style = MaterialTheme.typography.bodySmall,
              fontWeight = FontWeight.SemiBold,
              color = StatusPaidText,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Column(modifier = Modifier.weight(1f)) {
            Text("المتبقي", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
              ClanFormatters.formatIqd(cm.remainingAmount),
              style = MaterialTheme.typography.bodySmall,
              fontWeight = FontWeight.SemiBold,
              color = StatusPartialText,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }

    Spacer(Modifier.height(10.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      if (canRecordPayments && !isCaseClosed && canPayStatus && cm.remainingAmount > 0L) {
        GlassButton(
          onClick = onRecordPayment,
          tone = GlassButtonTone.PRIMARY,
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
          modifier = Modifier.testTag("record_payment_${cm.id}"),
        ) {
          Icon(Icons.Outlined.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text("تسجيل دفعة")
        }
      }
      GlassButton(
        onClick = onViewHistory,
        tone = GlassButtonTone.OUTLINED,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
      ) {
        Icon(Icons.Outlined.History, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text("الدفعات")
      }
      Spacer(Modifier.weight(1f))
      if (canManageCases && !isCaseClosed) {
        Box {
          GlassButton(
            onClick = { menuExpanded = true },
            tone = GlassButtonTone.TONAL,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            modifier = Modifier.testTag("case_member_manage_${cm.id}"),
          ) {
            Icon(Icons.Outlined.MoreHoriz, contentDescription = "خيارات الحالة والحصة", modifier = Modifier.size(18.dp))
          }
          DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
            containerColor = glass.glassElevated,
          ) {
            if (cm.isIncludedInDiyah) {
              DropdownMenuItem(
                text = { Text("تعديل الحصة") },
                leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                onClick = {
                  menuExpanded = false
                  onEditShare()
                },
              )
            }
            if (cm.statusEnum == PaymentStatus.UNPAID || cm.statusEnum == PaymentStatus.PARTIAL) {
              DropdownMenuItem(
                text = { Text("تسجيل امتناع عن الدفع", color = StatusUnpaidText) },
                leadingIcon = { Icon(Icons.Outlined.Block, contentDescription = null, tint = StatusUnpaidText) },
                onClick = {
                  menuExpanded = false
                  onMarkRefused()
                },
              )
            }
            if (cm.statusEnum in setOf(PaymentStatus.UNPAID, PaymentStatus.PARTIAL, PaymentStatus.REFUSED) && cm.remainingAmount > 0L) {
              DropdownMenuItem(
                text = { Text("إعفاء من الدفع") },
                leadingIcon = { Icon(Icons.Outlined.VerifiedUser, contentDescription = null) },
                onClick = {
                  menuExpanded = false
                  onExempt()
                },
              )
            }
            if (cm.statusEnum in setOf(PaymentStatus.REFUSED, PaymentStatus.EXEMPTED, PaymentStatus.NOT_INCLUDED)) {
              DropdownMenuItem(
                text = { Text("إعادة شمول بالدية") },
                leadingIcon = { Icon(Icons.Outlined.Restore, contentDescription = null) },
                onClick = {
                  menuExpanded = false
                  onRestore()
                },
              )
            }
            if (!cm.isExcluded) {
              HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
              DropdownMenuItem(
                text = { Text("استبعاد إلى غير مشمول بالدية", color = StatusUnpaidText) },
                leadingIcon = { Icon(Icons.Outlined.PersonRemove, contentDescription = null, tint = StatusUnpaidText) },
                onClick = {
                  menuExpanded = false
                  onExclude()
                },
              )
            }
          }
        }
      }
    }
  }
}

@Composable
internal fun SummaryMetricCol(
  label: String,
  value: String,
  color: Color = MaterialTheme.colorScheme.onSurface,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier) {
    Text(
      label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    AnimatedMetricText(
      text = value,
      style = MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.Bold,
      color = color,
    )
  }
}

internal fun buildCasePdfBytes(diyahCase: DiyahCase, caseMembers: List<CaseMember>): ByteArray {
  val summary = DiyahMath.summarizeCase(diyahCase, caseMembers)
  return ExportUtils.generatePdfReportBytes(
    title = "كشف دية: ${diyahCase.title}",
    subtitle = "المرجع: ${diyahCase.referenceNumber} | الحالة: ${diyahCase.statusEnum.arabicLabel} | عدد الرؤوس المشمولة: ${summary.includedCount}",
    summaryLines = listOf(
      "المبلغ الإجمالي: ${ClanFormatters.formatIqd(diyahCase.targetAmount)} | حصة الفرد: ${summary.formattedPerHeadShare()} | الموزع: ${ClanFormatters.formatIqd(summary.totalSharesAmount)}",
      "المحصل: ${ClanFormatters.formatIqd(summary.totalCollectedAmount)} | المتبقي الفعلي: ${ClanFormatters.formatIqd(summary.totalRemainingAmount)} | المعفى: ${ClanFormatters.formatIqd(summary.totalExemptedAmount)}",
      "الممتنعون: ${summary.refusedCount} | المعفيون: ${summary.exemptedCount} | غير الداخلين: ${summary.notIncludedCount}",
    ),
    headers = listOf("الاسم", "الفخذ", "الحصة", "المدفوع", "المتبقي", "الحالة"),
    rows = caseMembers.map { cm ->
      listOf(
        cm.memberName,
        cm.branchName,
        ClanFormatters.formatNumber(cm.effectiveShareForTotals),
        ClanFormatters.formatNumber(cm.paidAmount),
        ClanFormatters.formatNumber(cm.effectiveRemainingForTotals),
        cm.statusEnum.arabicLabel,
      )
    },
  )
}
