package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.CaseMember
import com.example.model.CaseStatus
import com.example.model.DiyahCase
import com.example.model.Payment
import com.example.model.PaymentStatus
import com.example.model.PaymentType
import com.example.ui.components.CaseStatusBadge
import com.example.ui.components.ConfirmSensitiveDialog
import com.example.ui.components.DiwanCard
import com.example.ui.components.EmptyStateView
import com.example.ui.components.MinimalProgressBar
import com.example.ui.components.MinimalSearchField
import com.example.ui.components.PaymentStatusBadge
import com.example.ui.components.SectionHeader
import com.example.ui.theme.MutedGold
import com.example.ui.theme.StatusPaidText
import com.example.ui.theme.StatusPartialText
import com.example.ui.theme.StatusUnpaidText
import com.example.util.ClanFormatters
import com.example.util.ExportUtils
import com.example.viewmodel.DiwanViewModel
import com.example.viewmodel.DiwanWorkspaceData

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CaseDetailScreen(
  caseId: String,
  data: DiwanWorkspaceData,
  viewModel: DiwanViewModel,
  onBack: () -> Unit,
  onOpenMemberDetail: (String) -> Unit,
) {
  val context = LocalContext.current
  val diyahCase = data.casesById[caseId]
  var searchQuery by remember { mutableStateOf("") }
  var statusFilter by remember { mutableStateOf<PaymentStatus?>(null) }
  var branchFilterId by remember { mutableStateOf<String?>(null) }
  var familyFilterId by remember { mutableStateOf<String?>(null) }
  var pageLimit by remember { mutableIntStateOf(25) }

  var payTargetMember by remember { mutableStateOf<CaseMember?>(null) }
  var historyTargetMember by remember { mutableStateOf<CaseMember?>(null) }
  var editShareTarget by remember { mutableStateOf<CaseMember?>(null) }
  var exemptTarget by remember { mutableStateOf<CaseMember?>(null) }
  var statusConfirmTarget by remember { mutableStateOf<CaseStatus?>(null) }

  val csvSaver = rememberLauncherForActivityResult(
    ActivityResultContracts.CreateDocument("text/csv")
  ) { uri ->
    if (uri != null && diyahCase != null) {
      val cmList = data.caseMembers.filter { it.caseId == diyahCase.id }
      val csv = ExportUtils.buildCaseStatementCsv(diyahCase, cmList)
      context.contentResolver.openOutputStream(uri)?.use { it.write(csv.toByteArray(Charsets.UTF_8)) }
    }
  }

  val pdfSaver = rememberLauncherForActivityResult(
    ActivityResultContracts.CreateDocument("application/pdf")
  ) { uri ->
    if (uri != null && diyahCase != null) {
      val cmList = data.caseMembers.filter { it.caseId == diyahCase.id }
      val bytes = buildCasePdfBytes(diyahCase, cmList)
      context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
    }
  }

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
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
    val totalShares = allCaseMembers.sumOf { it.shareAmount }
    val totalPaid = allCaseMembers.sumOf { it.paidAmount }
    val totalRemaining = allCaseMembers.sumOf {
      if (it.statusEnum == PaymentStatus.EXEMPTED) 0L else it.remainingAmount
    }
    val denominator = if (totalShares > 0L) totalShares else diyahCase.targetAmount
    val pct = if (denominator > 0L) ((totalPaid * 100.0) / denominator).coerceIn(0.0, 100.0) else 0.0

    val countCompleted = allCaseMembers.count { it.statusEnum == PaymentStatus.COMPLETED }
    val countPartial = allCaseMembers.count { it.statusEnum == PaymentStatus.PARTIAL }
    val countUnpaid = allCaseMembers.count { it.statusEnum == PaymentStatus.UNPAID }
    val countExempt = allCaseMembers.count { it.statusEnum == PaymentStatus.EXEMPTED }

    val normQ = ClanFormatters.normalizeArabic(searchQuery)
    val filteredMembers = remember(allCaseMembers, normQ, statusFilter, branchFilterId, familyFilterId) {
      allCaseMembers.filter { cm ->
        (statusFilter == null || cm.statusEnum == statusFilter) &&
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
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            SummaryMetricCol("المطلوب المستهدف", ClanFormatters.formatIqd(diyahCase.targetAmount))
            SummaryMetricCol("إجمالي الحصص", ClanFormatters.formatIqd(totalShares))
          }
          Spacer(Modifier.height(10.dp))
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            SummaryMetricCol("إجمالي المدفوع", ClanFormatters.formatIqd(totalPaid), StatusPaidText)
            SummaryMetricCol("إجمالي المتبقي", ClanFormatters.formatIqd(totalRemaining), StatusPartialText)
          }

          Spacer(Modifier.height(12.dp))
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
          Spacer(Modifier.height(10.dp))

          Text(
            "المشمولون: ${allCaseMembers.size} | مكتمل: $countCompleted | جزئي: $countPartial | غير مدفوع: $countUnpaid | معفى: $countExempt",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Medium,
          )

          if (canManageCases) {
            Spacer(Modifier.height(12.dp))
            Row(
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              if (diyahCase.statusEnum != CaseStatus.COMPLETED) {
                OutlinedButton(
                  onClick = { statusConfirmTarget = CaseStatus.COMPLETED },
                  shape = RoundedCornerShape(10.dp),
                ) {
                  Text("تعيين كمكتملة")
                }
              }
              if (diyahCase.statusEnum != CaseStatus.CLOSED) {
                OutlinedButton(
                  onClick = { statusConfirmTarget = CaseStatus.CLOSED },
                  shape = RoundedCornerShape(10.dp),
                ) {
                  Text("إغلاق القضية")
                }
              }
              if (diyahCase.statusEnum == CaseStatus.CLOSED && data.profile?.isSheikhRole == true) {
                OutlinedButton(
                  onClick = { statusConfirmTarget = CaseStatus.OPEN },
                  shape = RoundedCornerShape(10.dp),
                ) {
                  Text("إعادة فتح القضية")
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
                  val bytes = buildCasePdfBytes(diyahCase, allCaseMembers)
                  ExportUtils.printPdfBytes(context, "كشف_${diyahCase.referenceNumber}", bytes)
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
        SectionHeader("كشف حصص المشمولين (${filteredMembers.size})")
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
          MinimalFilterChip(
            selected = statusFilter == null,
            onClick = { statusFilter = null },
            label = "الكل",
          )
          PaymentStatus.entries.forEach { ps ->
            MinimalFilterChip(
              selected = statusFilter == ps,
              onClick = { statusFilter = if (statusFilter == ps) null else ps },
              label = ps.arabicLabel,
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
            subtitle = "جرّب تغيير شروط التصفية لعرض بقية المشمولين.",
          )
        }
      } else {
        items(visibleMembers, key = { it.id }) { cm ->
          DiwanCard(onClick = { onOpenMemberDetail(cm.memberId) }, contentPadding = 14.dp) {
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
            if (cm.statusEnum == PaymentStatus.EXEMPTED && !cm.exemptionReason.isNullOrBlank()) {
              Spacer(Modifier.height(4.dp))
              Text(
                "سبب الإعفاء: ${cm.exemptionReason}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Text("الحصة: ${ClanFormatters.formatIqd(cm.shareAmount)}", style = MaterialTheme.typography.bodySmall)
              Text("المدفوع: ${ClanFormatters.formatIqd(cm.paidAmount)}", style = MaterialTheme.typography.bodySmall, color = StatusPaidText)
              Text("المتبقي: ${ClanFormatters.formatIqd(cm.remainingAmount)}", style = MaterialTheme.typography.bodySmall, color = StatusPartialText)
            }
            Spacer(Modifier.height(10.dp))
            Row(
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              if (canRecordPayments && diyahCase.statusEnum != CaseStatus.CLOSED &&
                cm.statusEnum != PaymentStatus.EXEMPTED && cm.remainingAmount > 0L
              ) {
                Button(
                  onClick = { payTargetMember = cm },
                  shape = RoundedCornerShape(10.dp),
                  modifier = Modifier.testTag("record_payment_${cm.id}"),
                ) {
                  Icon(Icons.Outlined.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("تسجيل دفعة")
                }
              }
              OutlinedButton(
                onClick = { historyTargetMember = cm },
                shape = RoundedCornerShape(10.dp),
              ) {
                Icon(Icons.Outlined.History, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("الدفعات")
              }
              if (canManageCases && diyahCase.statusEnum != CaseStatus.CLOSED) {
                OutlinedButton(
                  onClick = { editShareTarget = cm },
                  shape = RoundedCornerShape(10.dp),
                ) {
                  Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("الحصة")
                }
                if (cm.statusEnum != PaymentStatus.EXEMPTED && cm.remainingAmount > 0L) {
                  OutlinedButton(
                    onClick = { exemptTarget = cm },
                    shape = RoundedCornerShape(10.dp),
                  ) {
                    Text("إعفاء")
                  }
                }
              }
            }
          }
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

  payTargetMember?.let { cm ->
    if (diyahCase != null) {
      RecordPaymentDialog(
        caseMember = cm,
        defaultReceiver = data.profile?.displayName ?: "الإدارة",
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
            enabled = parsed >= cm.paidAmount,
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

  exemptTarget?.let { cm ->
    if (diyahCase != null) {
      var reason by remember { mutableStateOf("") }
      AlertDialog(
        onDismissRequest = { exemptTarget = null },
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("إعفاء إداري — ${cm.memberName}") },
        text = {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              "سيتم تصفير المبلغ المتبقي (${ClanFormatters.formatIqd(cm.remainingAmount)}) وتوثيق الإعفاء في سجل التدقيق.",
              style = MaterialTheme.typography.bodySmall,
            )
            OutlinedTextField(
              value = reason,
              onValueChange = { reason = it },
              label = { Text("سبب الإعفاء الموثق *") },
              modifier = Modifier.fillMaxWidth(),
            )
          }
        },
        confirmButton = {
          Button(
            onClick = {
              viewModel.exemptCaseMember(data, diyahCase, cm, reason)
              exemptTarget = null
            },
            enabled = reason.trim().length >= 2,
          ) {
            Text("اعتماد الإعفاء")
          }
        },
        dismissButton = {
          TextButton(onClick = { exemptTarget = null }) { Text("إلغاء") }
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
}

@Composable
private fun SummaryMetricCol(
  label: String,
  value: String,
  color: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
) {
  Column {
    Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color)
  }
}

@Composable
private fun RecordPaymentDialog(
  caseMember: CaseMember,
  defaultReceiver: String,
  onDismiss: () -> Unit,
  onSave: (Long, String, String?, String?) -> Unit,
) {
  var amountText by remember { mutableStateOf(caseMember.remainingAmount.toString()) }
  var receiver by remember { mutableStateOf(defaultReceiver) }
  var receipt by remember { mutableStateOf("") }
  var notes by remember { mutableStateOf("") }

  val amount = amountText.toLongOrNull() ?: 0L
  val valid = amount > 0L && amount <= caseMember.remainingAmount && receiver.trim().isNotEmpty()

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = MaterialTheme.colorScheme.surface,
    title = { Text("تسجيل دفعة — ${caseMember.memberName}") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          "المتبقي المستحق: ${ClanFormatters.formatIqd(caseMember.remainingAmount)}",
          style = MaterialTheme.typography.labelLarge,
          color = StatusPartialText,
        )
        OutlinedTextField(
          value = amountText,
          onValueChange = { amountText = it.filter { ch -> ch.isDigit() } },
          label = { Text("المبلغ المدفوع (د.ع) *") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          supportingText = {
            if (amount > caseMember.remainingAmount) {
              Text("المبلغ يتجاوز المتبقي المستحق!", color = StatusUnpaidText)
            } else if (amount > 0L) {
              Text(ClanFormatters.formatIqd(amount))
            }
          },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("payment_amount_input"),
        )
        OutlinedTextField(
          value = receiver,
          onValueChange = { receiver = it },
          label = { Text("اسم مستلم المبلغ *") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = receipt,
          onValueChange = { receipt = it },
          label = { Text("رقم الإيصال (اختياري)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = notes,
          onValueChange = { notes = it },
          label = { Text("ملاحظات (اختياري)") },
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onSave(amount, receiver, receipt.ifBlank { null }, notes.ifBlank { null }) },
        enabled = valid,
        modifier = Modifier.testTag("payment_save_button"),
      ) {
        Text("تسجيل الدفعة")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("إلغاء") }
    },
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PaymentHistorySheet(
  caseMember: CaseMember,
  payments: List<Payment>,
  reversedIds: Set<String>,
  canReverse: Boolean,
  onDismiss: () -> Unit,
  onReversePayment: (Payment, String) -> Unit,
) {
  var reversingTarget by remember { mutableStateOf<Payment?>(null) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp)
        .padding(bottom = 24.dp),
    ) {
      Text(
        "سجل دفعات: ${caseMember.memberName}",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
      )
      Text(
        "الحصة: ${ClanFormatters.formatIqd(caseMember.shareAmount)} • المدفوع: ${ClanFormatters.formatIqd(caseMember.paidAmount)}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(Modifier.height(12.dp))
      if (payments.isEmpty()) {
        EmptyStateView(
          icon = Icons.Outlined.Payments,
          title = "لا توجد دفعات مسجلة",
          subtitle = "لم يتم تسجيل أي دفعة لهذا الفرد في هذه القضية بعد.",
        )
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxWidth().height(340.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(payments, key = { it.id }) { p ->
            val isAlreadyReversed = reversedIds.contains(p.id)
            DiwanCard(contentPadding = 12.dp) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    "${p.typeEnum.arabicLabel}: ${ClanFormatters.formatIqd(p.amount)}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (p.amount >= 0) StatusPaidText else StatusUnpaidText,
                  )
                  Text(
                    "${ClanFormatters.formatDate(p.paymentDateMillis)} • المستلم: ${p.receiverName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  if (!p.receiptNumber.isNullOrBlank()) {
                    Text("إيصال: ${p.receiptNumber}", style = MaterialTheme.typography.bodySmall)
                  }
                  if (!p.notes.isNullOrBlank()) {
                    Text("ملاحظات: ${p.notes}", style = MaterialTheme.typography.bodySmall)
                  }
                  Text(
                    "بواسطة: ${p.recordedByName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                if (canReverse && p.typeEnum == PaymentType.PAYMENT && !isAlreadyReversed) {
                  TextButton(
                    onClick = { reversingTarget = p },
                    colors = ButtonDefaults.textButtonColors(contentColor = StatusUnpaidText),
                  ) {
                    Text("عكس")
                  }
                } else if (isAlreadyReversed) {
                  Text("معكوسة", style = MaterialTheme.typography.labelSmall, color = StatusUnpaidText)
                }
              }
            }
          }
        }
      }
    }
  }

  reversingTarget?.let { p ->
    var reason by remember { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { reversingTarget = null },
      containerColor = MaterialTheme.colorScheme.surface,
      title = { Text("تأكيد عكس الدفعة") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("سيتم إنشاء قيد عكسي موثق بمبلغ ${ClanFormatters.formatIqd(-p.amount)} وتحديث الرصيد تلقائياً دون حذف السجل الأصلي.")
          OutlinedTextField(
            value = reason,
            onValueChange = { reason = it },
            label = { Text("سبب العكس / التصحيح *") },
            modifier = Modifier.fillMaxWidth(),
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onReversePayment(p, reason)
            reversingTarget = null
          },
          enabled = reason.trim().isNotEmpty(),
          colors = ButtonDefaults.buttonColors(containerColor = StatusUnpaidText),
        ) {
          Text("تأكيد العكس")
        }
      },
      dismissButton = {
        TextButton(onClick = { reversingTarget = null }) { Text("إلغاء") }
      },
    )
  }
}

private fun buildCasePdfBytes(diyahCase: DiyahCase, caseMembers: List<CaseMember>): ByteArray {
  val totalPaid = caseMembers.sumOf { it.paidAmount }
  val totalRemaining = caseMembers.sumOf {
    if (it.statusEnum == PaymentStatus.EXEMPTED) 0L else it.remainingAmount
  }
  return ExportUtils.generatePdfReportBytes(
    title = "كشف دية: ${diyahCase.title}",
    subtitle = "المرجع: ${diyahCase.referenceNumber} | الحالة: ${diyahCase.statusEnum.arabicLabel}",
    summaryLines = listOf(
      "المبلغ المستهدف: ${ClanFormatters.formatIqd(diyahCase.targetAmount)} | إجمالي الحصص: ${ClanFormatters.formatIqd(diyahCase.totalSharesAmount)}",
      "إجمالي المحصل: ${ClanFormatters.formatIqd(totalPaid)} | إجمالي المتبقي: ${ClanFormatters.formatIqd(totalRemaining)}",
    ),
    headers = listOf("الاسم", "الفخذ", "الحصة", "المدفوع", "المتبقي", "الحالة"),
    rows = caseMembers.map { cm ->
      listOf(
        cm.memberName,
        cm.branchName,
        ClanFormatters.formatNumber(cm.shareAmount),
        ClanFormatters.formatNumber(cm.paidAmount),
        ClanFormatters.formatNumber(cm.remainingAmount),
        cm.statusEnum.arabicLabel,
      )
    },
  )
}
