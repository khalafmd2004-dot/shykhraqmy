package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.PersonRemove
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.CaseMember
import com.example.model.CaseStatus
import com.example.model.DiyahCase
import com.example.model.PaymentStatus
import com.example.ui.components.CaseStatusBadge
import com.example.ui.components.ConfirmSensitiveDialog
import com.example.ui.components.DiwanCard
import com.example.ui.components.EmptyStateView
import com.example.ui.components.MinimalPill
import com.example.ui.components.MinimalProgressBar
import com.example.ui.components.MinimalSearchField
import com.example.ui.components.PaymentStatusBadge
import com.example.ui.components.SectionHeader
import com.example.ui.theme.GoldDeepText
import com.example.ui.theme.GoldSoftBg
import com.example.ui.theme.MutedGold
import com.example.ui.theme.StatusExemptBg
import com.example.ui.theme.StatusExemptText
import com.example.ui.theme.StatusPaidBg
import com.example.ui.theme.StatusPaidText
import com.example.ui.theme.StatusPartialBg
import com.example.ui.theme.StatusPartialText
import com.example.ui.theme.StatusUnpaidBg
import com.example.ui.theme.StatusUnpaidText
import com.example.util.ClanFormatters
import com.example.util.DiyahCaseSafety
import com.example.util.DiyahMath
import com.example.util.ExportUtils
import com.example.viewmodel.DiwanViewModel
import com.example.viewmodel.DiwanWorkspaceData

private enum class CaseMemberFilter(val label: String) {
  ALL("الكل"),
  INCLUDED("المشمولون"),
  LATE("المتأخرون"),
  COMPLETED("المدفوعون"),
  REFUSED("الممتنعون"),
  EXEMPTED("المعفيون"),
  NOT_INCLUDED("غير مشمولين"),
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CaseDetailScreen(
  caseId: String,
  data: DiwanWorkspaceData,
  viewModel: DiwanViewModel,
  isBusy: Boolean = false,
  onShowMessage: (String) -> Unit = {},
  onBack: () -> Unit,
  onOpenMemberDetail: (String) -> Unit,
) {
  val context = LocalContext.current
  val diyahCase = data.casesById[caseId]
  var searchQuery by remember { mutableStateOf("") }
  var memberFilter by remember { mutableStateOf(CaseMemberFilter.ALL) }
  var branchFilterId by remember { mutableStateOf<String?>(null) }
  var familyFilterId by remember { mutableStateOf<String?>(null) }
  var pageLimit by remember { mutableIntStateOf(25) }

  var payTargetMember by remember { mutableStateOf<CaseMember?>(null) }
  var historyTargetMember by remember { mutableStateOf<CaseMember?>(null) }
  var editShareTarget by remember { mutableStateOf<CaseMember?>(null) }
  var refuseTarget by remember { mutableStateOf<CaseMember?>(null) }
  var exemptTarget by remember { mutableStateOf<CaseMember?>(null) }
  var excludeTarget by remember { mutableStateOf<CaseMember?>(null) }
  var restoreTarget by remember { mutableStateOf<CaseMember?>(null) }
  var showAddMembersDialog by remember { mutableStateOf(false) }
  var statusConfirmTarget by remember { mutableStateOf<CaseStatus?>(null) }
  var showEditCaseDialog by remember { mutableStateOf(false) }
  var showCancelCaseDialog by remember { mutableStateOf(false) }
  var showRecalculateConfirm by remember { mutableStateOf(false) }
  var cancelBlockedReason by remember { mutableStateOf<String?>(null) }

  val csvSaver = rememberLauncherForActivityResult(
    ActivityResultContracts.CreateDocument("text/csv")
  ) { uri ->
    if (uri != null && diyahCase != null) {
      val cmList = data.caseMembers.filter { it.caseId == diyahCase.id }
      val csv = ExportUtils.buildCaseStatementCsv(diyahCase, cmList)
      runCatching {
        context.contentResolver.openOutputStream(uri)?.use { it.write(csv.toByteArray(Charsets.UTF_8)) }
          ?: error("تعذر فتح مسار الحفظ")
      }.onSuccess {
        onShowMessage("تم حفظ كشف الدية (CSV) بنجاح")
      }.onFailure {
        onShowMessage("تعذر حفظ ملف CSV للدية.")
      }
    }
  }

  val pdfSaver = rememberLauncherForActivityResult(
    ActivityResultContracts.CreateDocument("application/pdf")
  ) { uri ->
    if (uri != null && diyahCase != null) {
      val cmList = data.caseMembers.filter { it.caseId == diyahCase.id }
      runCatching {
        val bytes = buildCasePdfBytes(diyahCase, cmList)
        context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
          ?: error("تعذر فتح مسار الحفظ")
      }.onSuccess {
        onShowMessage("تم حفظ كشف الدية (PDF) بنجاح")
      }.onFailure {
        onShowMessage("تعذر إنشاء أو حفظ ملف PDF.")
      }
    }
  }

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    topBar = {
      Column(modifier = Modifier.background(MaterialTheme.colorScheme.surface)) {
        TopAppBar(
          title = { Text("تفاصيل الدية", fontWeight = FontWeight.Bold) },
          navigationIcon = {
            IconButton(onClick = onBack, modifier = Modifier.testTag("case_detail_back")) {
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
    if (diyahCase == null) {
      Column(modifier = Modifier.fillMaxSize().padding(innerPadding).padding(16.dp)) {
        EmptyStateView(
          icon = Icons.Outlined.Gavel,
          title = "القضية غير موجودة",
          subtitle = "ربما تم حذف هذه القضية أو أرشفتها.",
          actionLabel = "عودة",
          onAction = onBack,
        )
      }
      return@Scaffold
    }

    val allCaseMembers = remember(data.caseMembers, diyahCase.id) {
      data.caseMembers.filter { it.caseId == diyahCase.id }.sortedBy { it.memberName }
    }
    val summary = remember(diyahCase, allCaseMembers) {
      DiyahMath.summarizeCase(diyahCase, allCaseMembers)
    }

    val denominator = if (summary.netCollectibleAmount > 0L) summary.netCollectibleAmount else diyahCase.targetAmount
    val pct = if (denominator > 0L) ((summary.totalCollectedAmount * 100.0) / denominator).coerceIn(0.0, 100.0) else 0.0

    val normQ = ClanFormatters.normalizeArabic(searchQuery)
    val filteredMembers = remember(allCaseMembers, normQ, memberFilter, branchFilterId, familyFilterId) {
      allCaseMembers.filter { cm ->
        val matchesStatus = when (memberFilter) {
          CaseMemberFilter.ALL -> true
          CaseMemberFilter.INCLUDED -> cm.statusEnum.isIncludedInDiyah
          CaseMemberFilter.LATE -> cm.statusEnum.isLateUnpaid
          CaseMemberFilter.COMPLETED -> cm.statusEnum == PaymentStatus.COMPLETED
          CaseMemberFilter.REFUSED -> cm.statusEnum == PaymentStatus.REFUSED
          CaseMemberFilter.EXEMPTED -> cm.statusEnum == PaymentStatus.EXEMPTED
          CaseMemberFilter.NOT_INCLUDED -> cm.statusEnum == PaymentStatus.NOT_INCLUDED
        }
        matchesStatus &&
          (branchFilterId == null || cm.branchId == branchFilterId) &&
          (familyFilterId == null || cm.familyId == familyFilterId) &&
          (normQ.isBlank() ||
            ClanFormatters.normalizeArabic(cm.memberName).contains(normQ) ||
            ClanFormatters.normalizeArabic(cm.branchName).contains(normQ) ||
            ClanFormatters.normalizeArabic(cm.familyName).contains(normQ))
      }
    }
    val visibleMembers = filteredMembers.take(pageLimit)

    val canRecordPayments = data.profile?.effectiveCanRecordPayments == true
    val canManageCases = data.profile?.effectiveCanManageCases == true
    val canExport = data.profile?.effectiveCanViewReports == true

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
              Text(diyahCase.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
              Spacer(Modifier.height(2.dp))
              Text(
                "${diyahCase.referenceNumber} • ${ClanFormatters.formatTimestamp(diyahCase.createdAt)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            CaseStatusBadge(diyahCase.statusEnum)
          }
          if (!diyahCase.description.isNullOrBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(diyahCase.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }

          if (summary.hasTargetMismatch) {
            Spacer(Modifier.height(10.dp))
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(StatusPartialBg)
                .padding(10.dp)
                .testTag("case_target_mismatch_alert"),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = StatusPartialText)
              Spacer(Modifier.width(8.dp))
              val delta = summary.sharesTargetDelta
              Text(
                text = if (delta < 0) {
                  "تنبيه: مجموع حصص المشمولين (${ClanFormatters.formatIqd(summary.totalSharesAmount)}) أقل من المبلغ المستهدف بمقدار ${ClanFormatters.formatIqd(-delta)}."
                } else {
                  "تنبيه: مجموع حصص المشمولين (${ClanFormatters.formatIqd(summary.totalSharesAmount)}) يتجاوز المبلغ المستهدف بمقدار ${ClanFormatters.formatIqd(delta)}."
                },
                style = MaterialTheme.typography.bodySmall,
                color = StatusPartialText,
                fontWeight = FontWeight.SemiBold,
              )
            }
          }

          Spacer(Modifier.height(14.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("نسبة التحصيل", style = MaterialTheme.typography.labelMedium)
            Text(
              "${String.format(java.util.Locale.US, "%.1f", pct)}%",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
            )
          }
          Spacer(Modifier.height(6.dp))
          MinimalProgressBar(
            progress = (pct / 100.0).toFloat(),
            fillColor = if (diyahCase.statusEnum == CaseStatus.OPEN) MutedGold else MaterialTheme.colorScheme.primary,
          )

          Spacer(Modifier.height(14.dp))
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SummaryMetricCol("المبلغ الإجمالي", ClanFormatters.formatIqd(diyahCase.targetAmount), modifier = Modifier.weight(1f))
            SummaryMetricCol("عدد الرؤوس المشمولة", "${summary.includedCount} رأس", modifier = Modifier.weight(1f))
          }
          Spacer(Modifier.height(10.dp))
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SummaryMetricCol("حصة الفرد", summary.formattedPerHeadShare(), color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
            SummaryMetricCol("الموزع في الحصص", ClanFormatters.formatIqd(summary.totalSharesAmount), modifier = Modifier.weight(1f))
          }
          Spacer(Modifier.height(10.dp))
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SummaryMetricCol("إجمالي المحصل", ClanFormatters.formatIqd(summary.totalCollectedAmount), StatusPaidText, modifier = Modifier.weight(1f))
            SummaryMetricCol("المتبقي الفعلي", ClanFormatters.formatIqd(summary.totalRemainingAmount), StatusPartialText, modifier = Modifier.weight(1f))
          }
          if (summary.totalExemptedAmount > 0L || summary.excludedPaidAmount > 0L || summary.exemptedPaidAmount > 0L) {
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
              SummaryMetricCol("المعفى", ClanFormatters.formatIqd(summary.totalExemptedAmount), StatusExemptText, modifier = Modifier.weight(1f))
              val savedExcluded = summary.excludedPaidAmount + summary.exemptedPaidAmount
              if (savedExcluded > 0L) {
                SummaryMetricCol(
                  "مدفوع سابق محفوظ",
                  ClanFormatters.formatIqd(savedExcluded),
                  MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.weight(1f),
                )
              } else {
                Spacer(Modifier.weight(1f))
              }
            }
          }

          Spacer(Modifier.height(12.dp))
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
          Spacer(Modifier.height(10.dp))

          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            MinimalPill("المدفوعون: ${summary.completedCount}", containerColor = StatusPaidBg, contentColor = StatusPaidText)
            MinimalPill("المتأخرون: ${summary.lateCount}", containerColor = GoldSoftBg, contentColor = GoldDeepText)
            MinimalPill("الممتنعون: ${summary.refusedCount}", containerColor = StatusUnpaidBg, contentColor = StatusUnpaidText)
            MinimalPill("المعفيون: ${summary.exemptedCount}", containerColor = StatusExemptBg, contentColor = StatusExemptText)
            MinimalPill(
              "غير الداخلين: ${summary.notIncludedCount}",
              containerColor = MaterialTheme.colorScheme.surfaceVariant,
              contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          if (canManageCases) {
            Spacer(Modifier.height(12.dp))
            Row(
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              if (diyahCase.statusEnum != CaseStatus.CLOSED) {
                Button(
                  onClick = { showAddMembersDialog = true },
                  enabled = !isBusy,
                  shape = RoundedCornerShape(10.dp),
                  modifier = Modifier.testTag("case_add_members_button"),
                ) {
                  Icon(Icons.Outlined.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("إضافة مشمولين")
                }
                if (diyahCase.statusEnum == CaseStatus.OPEN && summary.includedCount > 0) {
                  OutlinedButton(
                    onClick = { showRecalculateConfirm = true },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("case_recalculate_per_head_button"),
                  ) {
                    Text("إعادة التوزيع على الرؤوس")
                  }
                }
                OutlinedButton(
                  onClick = { showEditCaseDialog = true },
                  enabled = !isBusy,
                  shape = RoundedCornerShape(10.dp),
                  modifier = Modifier.testTag("case_edit_button"),
                ) {
                  Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("تعديل الدية")
                }
              }
              if (diyahCase.statusEnum != CaseStatus.COMPLETED) {
                OutlinedButton(
                  onClick = { statusConfirmTarget = CaseStatus.COMPLETED },
                  enabled = !isBusy,
                  shape = RoundedCornerShape(10.dp),
                ) {
                  Text("تعيين كمكتملة")
                }
              }
              if (diyahCase.statusEnum != CaseStatus.CLOSED) {
                OutlinedButton(
                  onClick = { statusConfirmTarget = CaseStatus.CLOSED },
                  enabled = !isBusy,
                  shape = RoundedCornerShape(10.dp),
                ) {
                  Text("إغلاق الدية")
                }
              }
              if (data.profile?.isSheikhRole == true && diyahCase.statusEnum != CaseStatus.CLOSED) {
                val cancelCheck = DiyahCaseSafety.evaluateCancelEligibility(
                  diyahCase = diyahCase,
                  caseMembers = allCaseMembers,
                  payments = data.payments,
                  isSheikhOwner = true,
                )
                OutlinedButton(
                  onClick = {
                    if (cancelCheck.canCancel) showCancelCaseDialog = true
                    else cancelBlockedReason = cancelCheck.blockingReason
                  },
                  enabled = !isBusy,
                  shape = RoundedCornerShape(10.dp),
                  colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusUnpaidText),
                  modifier = Modifier.testTag("case_cancel_button"),
                ) {
                  Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("إلغاء الدية")
                }
              }
              if (diyahCase.statusEnum == CaseStatus.CLOSED && data.profile?.isSheikhRole == true) {
                OutlinedButton(
                  onClick = { statusConfirmTarget = CaseStatus.OPEN },
                  enabled = !isBusy,
                  shape = RoundedCornerShape(10.dp),
                ) {
                  Text("إعادة فتح الدية")
                }
              }
            }
          }

          if (canExport) {
            Spacer(Modifier.height(10.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              OutlinedButton(
                onClick = { csvSaver.launch("${diyahCase.referenceNumber}.csv") },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f),
              ) {
                Icon(Icons.Outlined.TableChart, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Excel")
              }
              OutlinedButton(
                onClick = { pdfSaver.launch("${diyahCase.referenceNumber}.pdf") },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f),
              ) {
                Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("PDF")
              }
              OutlinedButton(
                onClick = {
                  runCatching {
                    val bytes = buildCasePdfBytes(diyahCase, allCaseMembers)
                    ExportUtils.printPdfBytes(context, "كشف_${diyahCase.referenceNumber}", bytes)
                  }.onFailure {
                    onShowMessage("تعذر تجهيز كشف الدية للطباعة.")
                  }
                },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f),
              ) {
                Icon(Icons.Outlined.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("طباعة")
              }
            }
          }
        }
      }

      item {
        SectionHeader("كشف الأشخاص (${filteredMembers.size})")
        Spacer(Modifier.height(6.dp))
        MinimalSearchField(
          value = searchQuery,
          onValueChange = { searchQuery = it },
          placeholder = "ابحث بالاسم أو الفخذ أو العائلة...",
          modifier = Modifier.testTag("case_member_search"),
        )
        Spacer(Modifier.height(8.dp))
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          CaseMemberFilter.entries.forEach { f ->
            val cnt = when (f) {
              CaseMemberFilter.ALL -> allCaseMembers.size
              CaseMemberFilter.INCLUDED -> summary.includedCount
              CaseMemberFilter.LATE -> summary.lateCount
              CaseMemberFilter.COMPLETED -> summary.completedCount
              CaseMemberFilter.REFUSED -> summary.refusedCount
              CaseMemberFilter.EXEMPTED -> summary.exemptedCount
              CaseMemberFilter.NOT_INCLUDED -> summary.notIncludedCount
            }
            MinimalFilterChip(
              selected = memberFilter == f,
              onClick = { memberFilter = f },
              label = "${f.label} ($cnt)",
            )
          }
        }
        Spacer(Modifier.height(4.dp))
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          MinimalFilterChip(
            selected = branchFilterId == null,
            onClick = {
              branchFilterId = null
              familyFilterId = null
            },
            label = "كل الأفخاذ",
          )
          val caseBranches = allCaseMembers.map { it.branchId to it.branchName }.distinctBy { it.first }
          caseBranches.forEach { (bId, bName) ->
            MinimalFilterChip(
              selected = branchFilterId == bId,
              onClick = {
                branchFilterId = if (branchFilterId == bId) null else bId
                familyFilterId = null
              },
              label = bName,
            )
          }
          if (branchFilterId != null) {
            allCaseMembers.filter { it.branchId == branchFilterId }
              .map { it.familyId to it.familyName }.distinctBy { it.first }
              .forEach { (fId, fName) ->
                MinimalFilterChip(
                  selected = familyFilterId == fId,
                  onClick = { familyFilterId = if (familyFilterId == fId) null else fId },
                  label = fName,
                )
              }
          }
        }
      }

      if (visibleMembers.isEmpty()) {
        item {
          EmptyStateView(
            icon = Icons.Outlined.Search,
            title = "لا توجد أسماء مطابقة",
            subtitle = "جرّب تغيير التصنيف أو شروط البحث.",
          )
        }
      } else {
        items(visibleMembers, key = { it.id }) { cm ->
          CaseMemberRowCard(
            cm = cm,
            isCaseClosed = diyahCase.statusEnum == CaseStatus.CLOSED,
            canRecordPayments = canRecordPayments,
            canManageCases = canManageCases,
            onOpenProfile = { onOpenMemberDetail(cm.memberId) },
            onRecordPayment = { payTargetMember = cm },
            onViewHistory = { historyTargetMember = cm },
            onEditShare = { editShareTarget = cm },
            onMarkRefused = { refuseTarget = cm },
            onExempt = { exemptTarget = cm },
            onExclude = { excludeTarget = cm },
            onRestore = { restoreTarget = cm },
          )
        }
        if (filteredMembers.size > visibleMembers.size) {
          item {
            OutlinedButton(
              onClick = { pageLimit += 25 },
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text("عرض المزيد (${filteredMembers.size - visibleMembers.size} متبقي)")
            }
          }
        }
      }
    }
  }

  if (showAddMembersDialog && diyahCase != null) {
    val allCaseMembers = data.caseMembers.filter { it.caseId == diyahCase.id }
    val currentCountedHeads = allCaseMembers.count { it.statusEnum.isIncludedInDiyah }
    AddCaseMembersDialog(
      data = data,
      diyahCase = diyahCase,
      currentCountedHeads = currentCountedHeads,
      existingCaseMembers = allCaseMembers,
      isBusy = isBusy,
      onDismiss = { showAddMembersDialog = false },
      onConfirmAdd = { drafts, selectionSummary ->
        viewModel.addMembersToCase(
          data = data,
          diyahCase = diyahCase,
          existingCaseMembers = allCaseMembers,
          newDrafts = drafts,
          selectionSummary = selectionSummary,
        )
        showAddMembersDialog = false
      },
    )
  }

  payTargetMember?.let { cm ->
    if (diyahCase != null) {
      RecordPaymentDialog(
        caseMember = cm,
        defaultReceiver = data.profile?.displayName ?: "الإدارة",
        isBusy = isBusy,
        onDismiss = { payTargetMember = null },
        onSave = { amount, receiver, receipt, notes ->
          viewModel.recordPayment(
            data = data,
            diyahCase = diyahCase,
            caseMember = cm,
            amount = amount,
            paymentDateMillis = System.currentTimeMillis(),
            receiverName = receiver,
            receiptNumber = receipt,
            notes = notes,
          )
          payTargetMember = null
        },
      )
    }
  }

  historyTargetMember?.let { cm ->
    if (diyahCase != null) {
      val cmPayments = data.payments.filter { it.caseMemberId == cm.id }
      val reversedIds = cmPayments.mapNotNull { it.reversedPaymentId }.toSet()
      PaymentHistorySheet(
        caseMember = cm,
        payments = cmPayments,
        reversedIds = reversedIds,
        canReverse = data.profile?.effectiveCanRecordPayments == true && diyahCase.statusEnum != CaseStatus.CLOSED,
        onDismiss = { historyTargetMember = null },
        onReversePayment = { payment, reason ->
          viewModel.reversePayment(data, diyahCase, cm, payment, reason)
        },
      )
    }
  }

  editShareTarget?.let { cm ->
    if (diyahCase != null) {
      var shareText by remember { mutableStateOf(cm.shareAmount.toString()) }
      val parsed = shareText.toLongOrNull() ?: -1L
      AlertDialog(
        onDismissRequest = { editShareTarget = null },
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("تعديل حصة ${cm.memberName}") },
        text = {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("المدفوع حالياً: ${ClanFormatters.formatIqd(cm.paidAmount)}", style = MaterialTheme.typography.bodySmall)
            OutlinedTextField(
              value = shareText,
              onValueChange = { shareText = it.filter { ch -> ch.isDigit() } },
              label = { Text("الحصة الجديدة (د.ع)") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
          }
        },
        confirmButton = {
          Button(
            onClick = {
              viewModel.updateCaseMemberShare(data, diyahCase, cm, parsed)
              editShareTarget = null
            },
            enabled = !isBusy && parsed >= cm.paidAmount,
          ) {
            Text("حفظ")
          }
        },
        dismissButton = {
          TextButton(onClick = { editShareTarget = null }) { Text("إلغاء") }
        },
      )
    }
  }

  refuseTarget?.let { cm ->
    if (diyahCase != null) {
      RefuseMemberDialog(
        caseMember = cm,
        isBusy = isBusy,
        onDismiss = { refuseTarget = null },
        onConfirm = { reason, notes ->
          viewModel.markMemberRefused(data, diyahCase, cm, reason, notes)
          refuseTarget = null
        },
      )
    }
  }

  exemptTarget?.let { cm ->
    if (diyahCase != null) {
      ExemptMemberDialog(
        caseMember = cm,
        defaultApprover = data.profile?.displayName?.ifBlank { "الشيخ والإدارة" } ?: "الشيخ والإدارة",
        isBusy = isBusy,
        onDismiss = { exemptTarget = null },
        onConfirm = { reason, approvedBy ->
          viewModel.exemptCaseMember(data, diyahCase, cm, reason, approvedBy)
          exemptTarget = null
        },
      )
    }
  }

  excludeTarget?.let { cm ->
    if (diyahCase != null) {
      ExcludeMemberDialog(
        caseMember = cm,
        isBusy = isBusy,
        onDismiss = { excludeTarget = null },
        onConfirm = { reason ->
          viewModel.excludeMemberFromCase(data, diyahCase, cm, reason)
          excludeTarget = null
        },
      )
    }
  }

  restoreTarget?.let { cm ->
    if (diyahCase != null) {
      RestoreMemberDialog(
        caseMember = cm,
        isBusy = isBusy,
        onDismiss = { restoreTarget = null },
        onConfirm = { share ->
          viewModel.restoreCaseMember(data, diyahCase, cm, share)
          restoreTarget = null
        },
      )
    }
  }

  statusConfirmTarget?.let { targetStatus ->
    if (diyahCase != null) {
      ConfirmSensitiveDialog(
        title = "تغيير حالة الدية",
        message = "هل تريد تغيير حالة القضية «${diyahCase.title}» إلى «${targetStatus.arabicLabel}»؟",
        confirmLabel = "تأكيد",
        onConfirm = { viewModel.updateCaseStatus(data, diyahCase, targetStatus) },
        onDismiss = { statusConfirmTarget = null },
      )
    }
  }

  if (showRecalculateConfirm && diyahCase != null) {
    val allCaseMembers = data.caseMembers.filter { it.caseId == diyahCase.id }
    val countedCount = allCaseMembers.count { it.statusEnum.isIncludedInDiyah }
    val expectedPerHead = if (countedCount > 0) diyahCase.targetAmount / countedCount else 0L
    ConfirmSensitiveDialog(
      title = "إعادة التوزيع على رأس الفرد",
      message = "سيتم تقسيم المبلغ الإجمالي (${ClanFormatters.formatIqd(diyahCase.targetAmount)}) بالتساوي على $countedCount رأس مشمول فقط (باستثناء المعفيين وغير الداخلين) لتصبح حصة الفرد نحو ${ClanFormatters.formatIqd(expectedPerHead)}. هل تريد المتابعة؟",
      confirmLabel = "إعادة التوزيع",
      onConfirm = {
        viewModel.recalculateCasePerHeadShares(data, diyahCase, allCaseMembers)
      },
      onDismiss = { showRecalculateConfirm = false },
    )
  }

  if (showEditCaseDialog && diyahCase != null) {
    EditCaseDialog(
      diyahCase = diyahCase,
      isBusy = isBusy,
      onDismiss = { showEditCaseDialog = false },
      onSave = { newTitle, newDesc, newTarget ->
        viewModel.updateDiyahCase(data, diyahCase, newTitle, newDesc, newTarget)
        showEditCaseDialog = false
      },
    )
  }

  if (showCancelCaseDialog && diyahCase != null) {
    val caseMembersCount = data.caseMembers.count { it.caseId == diyahCase.id }
    CancelCaseDialog(
      diyahCase = diyahCase,
      includedCount = caseMembersCount,
      isBusy = isBusy,
      onDismiss = { showCancelCaseDialog = false },
      onConfirmCancel = { reason ->
        showCancelCaseDialog = false
        viewModel.cancelUncollectedCase(data, diyahCase, reason, onCancelled = onBack)
      },
    )
  }

  cancelBlockedReason?.let { reason ->
    AlertDialog(
      onDismissRequest = { cancelBlockedReason = null },
      containerColor = MaterialTheme.colorScheme.surface,
      title = { Text("الدية محمية من الإلغاء") },
      text = { Text(reason) },
      confirmButton = {
        Button(onClick = { cancelBlockedReason = null }) { Text("حسناً") }
      },
    )
  }
}

@Composable
private fun CaseMemberRowCard(
  cm: CaseMember,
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
  var menuExpanded by remember { mutableStateOf(false) }
  val canPayStatus = cm.statusEnum == PaymentStatus.UNPAID ||
    cm.statusEnum == PaymentStatus.PARTIAL ||
    cm.statusEnum == PaymentStatus.REFUSED

  DiwanCard(onClick = onOpenProfile, contentPadding = 14.dp, modifier = Modifier.testTag("case_member_card_${cm.id}")) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.Top,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(cm.memberName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Text(
          "${cm.branchName} • ${cm.familyName}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      PaymentStatusBadge(cm.statusEnum)
    }

    when (cm.statusEnum) {
      PaymentStatus.REFUSED -> {
        Spacer(Modifier.height(6.dp))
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
          Spacer(Modifier.height(6.dp))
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
        Spacer(Modifier.height(6.dp))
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
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          "لا يُحسب ضمن عدد الرؤوس ولا في إجمالي الدية",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (cm.paidAmount > 0L) {
          Text(
            "مدفوع سابق محفوظ: ${ClanFormatters.formatIqd(cm.paidAmount)}",
            style = MaterialTheme.typography.bodySmall,
            color = StatusPaidText,
          )
        }
      }
    } else if (cm.statusEnum == PaymentStatus.EXEMPTED) {
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          "معفى ومستبعد من عدد الرؤوس ومن حسبة الدية",
          style = MaterialTheme.typography.bodySmall,
          color = StatusExemptText,
        )
        if (cm.paidAmount > 0L) {
          Text(
            "مدفوع سابق قبل الإعفاء: ${ClanFormatters.formatIqd(cm.paidAmount)}",
            style = MaterialTheme.typography.bodySmall,
            color = StatusPaidText,
          )
        }
      }
    } else {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text("الحصة", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          Text(ClanFormatters.formatIqd(cm.shareAmount), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
        }
        Column(modifier = Modifier.weight(1f)) {
          Text("المدفوع", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          Text(ClanFormatters.formatIqd(cm.paidAmount), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = StatusPaidText)
        }
        Column(modifier = Modifier.weight(1f)) {
          Text("المتبقي", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          Text(ClanFormatters.formatIqd(cm.remainingAmount), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = StatusPartialText)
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
        Button(
          onClick = onRecordPayment,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.testTag("record_payment_${cm.id}"),
        ) {
          Icon(Icons.Outlined.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text("تسجيل دفعة")
        }
      }
      OutlinedButton(
        onClick = onViewHistory,
        shape = RoundedCornerShape(10.dp),
      ) {
        Icon(Icons.Outlined.History, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text("الدفعات")
      }
      Spacer(Modifier.weight(1f))
      if (canManageCases && !isCaseClosed) {
        Box {
          OutlinedButton(
            onClick = { menuExpanded = true },
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.testTag("case_member_manage_${cm.id}"),
          ) {
            Icon(Icons.Outlined.MoreHoriz, contentDescription = "خيارات الحالة والحصة", modifier = Modifier.size(18.dp))
          }
          DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
            containerColor = MaterialTheme.colorScheme.surface,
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
private fun SummaryMetricCol(
  label: String,
  value: String,
  color: Color = MaterialTheme.colorScheme.onSurface,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier) {
    Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color)
  }
}

private fun buildCasePdfBytes(diyahCase: DiyahCase, caseMembers: List<CaseMember>): ByteArray {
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
