package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.MemberStatus
import com.example.model.PaymentStatus
import com.example.ui.components.ConfirmSensitiveDialog
import com.example.ui.components.DiwanCard
import com.example.ui.components.EmptyStateView
import com.example.ui.components.KeyValueRow
import com.example.ui.components.MinimalPill
import com.example.ui.components.PaymentStatusBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatTile
import com.example.ui.theme.GoldDeepText
import com.example.ui.theme.GoldSoftBg
import com.example.ui.theme.StatusExemptBg
import com.example.ui.theme.StatusExemptText
import com.example.ui.theme.StatusPaidBg
import com.example.ui.theme.StatusPaidText
import com.example.ui.theme.StatusPartialBg
import com.example.ui.theme.StatusPartialText
import com.example.util.ClanFormatters
import com.example.viewmodel.DiwanViewModel
import com.example.viewmodel.DiwanWorkspaceData

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemberProfileScreen(
  memberId: String,
  data: DiwanWorkspaceData,
  viewModel: DiwanViewModel,
  isBusy: Boolean = false,
  onBack: () -> Unit,
  onOpenCaseDetail: (String) -> Unit,
) {
  val member = data.membersById[memberId]
  val context = LocalContext.current
  val clipboard = LocalClipboardManager.current
  var showEditDialog by remember { mutableStateOf(false) }
  var showArchiveConfirm by remember { mutableStateOf(false) }
  var copiedPhone by remember { mutableStateOf(false) }

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    topBar = {
      Column(modifier = Modifier.background(MaterialTheme.colorScheme.surface)) {
        TopAppBar(
          title = { Text("ملف الفرد", fontWeight = FontWeight.Bold) },
          navigationIcon = {
            IconButton(onClick = onBack, modifier = Modifier.testTag("member_profile_back")) {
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
    if (member == null) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding)
          .padding(16.dp),
      ) {
        EmptyStateView(
          icon = Icons.Outlined.Gavel,
          title = "السجل غير موجود",
          subtitle = "ربما تم حذف هذا السجل أو نقله.",
          actionLabel = "العودة",
          onAction = onBack,
        )
      }
      return@Scaffold
    }

    val branchName = data.branchesById[member.branchId]?.name ?: "-"
    val familyName = data.familiesById[member.familyId]?.name ?: "-"
    val adultThreshold = data.settings.adultAgeThreshold.toInt().coerceIn(10, 30)
    val ageLabel = ClanFormatters.formatAgeLabel(member.birthDateMillis, adultThreshold)

    val memberCaseShares = remember(data.caseMembers, member.id) {
      data.caseMembers.filter { it.memberId == member.id }
    }
    val totalRequired = memberCaseShares.sumOf { it.effectiveShareForTotals }
    val totalPaid = memberCaseShares.sumOf { it.effectiveCollectedForTotals }
    val totalExempted = memberCaseShares.sumOf { it.effectiveExemptedForTotals }
    val totalRemaining = memberCaseShares.sumOf { it.effectiveRemainingForTotals }
    val totalExcludedPaid = memberCaseShares.sumOf { it.effectiveExcludedPaidAmount }
    val canManage = data.profile?.effectiveCanManageMembers == true

    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .padding(innerPadding),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        DiwanCard {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                member.fullLineageName,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
              )
              Spacer(Modifier.height(4.dp))
              Text(
                "رقم العضوية: ${member.membershipNumber}",
                style = MaterialTheme.typography.labelLarge,
                color = GoldDeepText,
              )
            }
            MinimalPill(
              text = member.statusEnum.arabicLabel,
              containerColor = if (member.statusEnum == MemberStatus.ACTIVE) StatusPaidBg else StatusExemptBg,
              contentColor = if (member.statusEnum == MemberStatus.ACTIVE) StatusPaidText else StatusExemptText,
            )
          }
          Spacer(Modifier.height(12.dp))
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

          KeyValueRow("الفخذ", branchName)
          KeyValueRow("العائلة", familyName)
          KeyValueRow("تاريخ الميلاد", ClanFormatters.formatDate(member.birthDateMillis))
          KeyValueRow("العمر والتصنيف", ageLabel)
          KeyValueRow(
            label = "تاريخ الإضافة",
            value = ClanFormatters.formatTimestamp(member.createdAt),
            showDivider = !member.notes.isNullOrBlank() || (member.primaryPhone.isBlank() && member.secondaryPhone.isNullOrBlank()),
          )
          if (member.primaryPhone.isBlank() && member.secondaryPhone.isNullOrBlank()) {
            KeyValueRow(
              label = "رقم الهاتف",
              value = "غير مسجل",
              showDivider = !member.notes.isNullOrBlank(),
            )
          }
          if (!member.notes.isNullOrBlank()) {
            KeyValueRow("ملاحظات إدارية", member.notes, showDivider = false)
          }

          if (member.primaryPhone.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Button(
                onClick = {
                  val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${member.primaryPhone}"))
                  context.startActivity(intent)
                },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                  .weight(1f)
                  .testTag("member_call_button"),
              ) {
                Icon(Icons.Outlined.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(member.primaryPhone)
              }
              OutlinedButton(
                onClick = {
                  clipboard.setText(AnnotatedString(member.primaryPhone))
                  copiedPhone = true
                },
                shape = RoundedCornerShape(10.dp),
              ) {
                Icon(Icons.Outlined.ContentCopy, contentDescription = "نسخ الهاتف", modifier = Modifier.size(18.dp))
                if (copiedPhone) {
                  Spacer(Modifier.width(4.dp))
                  Text("نُسخ")
                }
              }
            }
          } else {
            Spacer(Modifier.height(8.dp))
          }
          if (!member.secondaryPhone.isNullOrBlank()) {
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
              onClick = {
                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${member.secondaryPhone}"))
                context.startActivity(intent)
              },
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Icon(Icons.Outlined.Call, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("هاتف بديل: ${member.secondaryPhone}")
            }
          }

          if (canManage) {
            Spacer(Modifier.height(10.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              OutlinedButton(
                onClick = { showEditDialog = true },
                enabled = !isBusy,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                  .weight(1f)
                  .testTag("member_edit_button"),
              ) {
                Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("تعديل البيانات", maxLines = 1, overflow = TextOverflow.Ellipsis)
              }
              OutlinedButton(
                onClick = { showArchiveConfirm = true },
                enabled = !isBusy,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                  .weight(1f)
                  .testTag("member_archive_button"),
              ) {
                Icon(
                  if (member.statusEnum == MemberStatus.ACTIVE) Icons.Outlined.Archive else Icons.Outlined.Restore,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(if (member.statusEnum == MemberStatus.ACTIVE) "أرشفة" else "استعادة", maxLines = 1)
              }
            }
          }
        }
      }

      item {
        SectionHeader("الملخص المالي في الديات")
        Spacer(Modifier.height(6.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          StatTile(
            title = "مجموع الحصص المشمول بها",
            value = ClanFormatters.formatIqd(totalRequired),
            icon = Icons.Outlined.Gavel,
            accentBg = GoldSoftBg,
            accentTint = GoldDeepText,
          )
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile(
              title = "المدفوع (المشمول)",
              value = ClanFormatters.formatIqd(totalPaid),
              icon = Icons.Outlined.Gavel,
              accentBg = StatusPaidBg,
              accentTint = StatusPaidText,
              modifier = Modifier.weight(1f),
            )
            StatTile(
              title = "المتبقي الفعلي",
              value = ClanFormatters.formatIqd(totalRemaining),
              icon = Icons.Outlined.Gavel,
              accentBg = StatusPartialBg,
              accentTint = StatusPartialText,
              modifier = Modifier.weight(1f),
            )
          }
          if (totalExempted > 0L) {
            StatTile(
              title = "المبالغ المعفاة",
              value = ClanFormatters.formatIqd(totalExempted),
              icon = Icons.Outlined.Gavel,
              accentBg = StatusExemptBg,
              accentTint = StatusExemptText,
            )
          }
          if (totalExcludedPaid > 0L) {
            Text(
              text = "مدفوعات سابقة في قضايا غير مشمول بها حالياً: ${ClanFormatters.formatIqd(totalExcludedPaid)}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      item {
        SectionHeader("الديات المشمول بها (${memberCaseShares.size})")
      }

      if (memberCaseShares.isEmpty()) {
        item {
          EmptyStateView(
            icon = Icons.Outlined.Gavel,
            title = "غير مشمول في ديات حالياً",
            subtitle = "لم يتم إدراج هذا الفرد في أي قضية دية بعد.",
          )
        }
      } else {
        items(memberCaseShares, key = { it.id }) { cm ->
          val diyahCase = data.casesById[cm.caseId]
          DiwanCard(onClick = { onOpenCaseDetail(cm.caseId) }, contentPadding = 14.dp) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  diyahCase?.title ?: "قضية دية",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  diyahCase?.referenceNumber ?: "",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              PaymentStatusBadge(cm.statusEnum)
            }
            Spacer(Modifier.height(10.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text("الحصة", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                  ClanFormatters.formatIqd(cm.effectiveShareForTotals),
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              Column(modifier = Modifier.weight(1f)) {
                Text("المدفوع", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                  ClanFormatters.formatIqd(cm.paidAmount),
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Bold,
                  color = StatusPaidText,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              Column(modifier = Modifier.weight(1f)) {
                Text("المتبقي", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                  ClanFormatters.formatIqd(cm.effectiveRemainingForTotals),
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Bold,
                  color = StatusPartialText,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }
      }
    }
  }

  if (showEditDialog && member != null) {
    MemberFormDialog(
      data = data,
      initial = member,
      defaultBranchId = member.branchId,
      defaultFamilyId = member.familyId,
      isBusy = isBusy,
      onDismiss = { showEditDialog = false },
      onSave = { full, birthMillis, phone1, phone2, branchId, familyId, notes, _ ->
        viewModel.updateMember(
          data, member, full, birthMillis, phone1, phone2, branchId, familyId, notes
        )
        showEditDialog = false
      },
    )
  }

  if (showArchiveConfirm && member != null) {
    val targetStatus = if (member.statusEnum == MemberStatus.ACTIVE) MemberStatus.ARCHIVED else MemberStatus.ACTIVE
    ConfirmSensitiveDialog(
      title = if (targetStatus == MemberStatus.ARCHIVED) "تأكيد الأرشفة" else "تأكيد الاستعادة",
      message = if (targetStatus == MemberStatus.ARCHIVED) {
        "سيتم نقل سجل «${member.fullLineageName}» إلى الأرشيف مع الحفاظ على جميع معاملاته المالية السابقة."
      } else {
        "سيتم استعادة سجل «${member.fullLineageName}» إلى القائمة النشطة."
      },
      confirmLabel = if (targetStatus == MemberStatus.ARCHIVED) "أرشفة" else "استعادة",
      isDestructive = targetStatus == MemberStatus.ARCHIVED,
      onConfirm = { viewModel.setMemberStatus(data, member, targetStatus) },
      onDismiss = { showArchiveConfirm = false },
    )
  }
}
