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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.MemberStatus
import com.example.model.PaymentStatus
import com.example.model.PaymentType
import com.example.ui.components.DiwanCard
import com.example.ui.components.EmptyStateView
import com.example.ui.components.MinimalDiyahSummaryChart
import com.example.ui.components.PaymentStatusBadge
import com.example.ui.components.StatTile
import com.example.ui.theme.StatusPaidBg
import com.example.ui.theme.StatusPaidText
import com.example.ui.theme.StatusPartialBg
import com.example.ui.theme.StatusPartialText
import com.example.util.ClanFormatters
import com.example.util.ExportUtils
import com.example.viewmodel.DiwanWorkspaceData

private enum class ReportTab(val label: String) {
  MEMBERS("كشوفات الأفراد"),
  DIYAH("تقارير الديات"),
  PAYMENTS("سجل المدفوعات"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(
  data: DiwanWorkspaceData,
  showTopBar: Boolean = true,
  onBack: () -> Unit,
  onShowMessage: (String) -> Unit,
) {
  val context = LocalContext.current
  val canViewReports = data.profile?.effectiveCanViewReports == true

  var activeTab by remember { mutableStateOf(ReportTab.MEMBERS) }
  var selectedBranchId by remember { mutableStateOf<String?>(null) }
  var selectedFamilyId by remember { mutableStateOf<String?>(null) }
  var memberCategoryFilter by remember { mutableStateOf("ALL") } // ALL, ADULT, MINOR
  var selectedCaseId by remember { mutableStateOf<String?>(data.cases.firstOrNull()?.id) }
  var caseDropdownExpanded by remember { mutableStateOf(false) }
  var diyahPaymentFilter by remember { mutableStateOf<PaymentStatus?>(null) }
  var fromDateInput by remember { mutableStateOf("") }
  var toDateInput by remember { mutableStateOf("") }
  var pageLimit by remember { mutableIntStateOf(30) }

  val adultThreshold = data.settings.adultAgeThreshold.toInt().coerceIn(10, 30)

  val filteredMembers = remember(
    data.members,
    selectedBranchId,
    selectedFamilyId,
    memberCategoryFilter,
    adultThreshold,
  ) {
    data.members.filter { m ->
      m.status == MemberStatus.ACTIVE.name &&
        (selectedBranchId == null || m.branchId == selectedBranchId) &&
        (selectedFamilyId == null || m.familyId == selectedFamilyId) &&
        when (memberCategoryFilter) {
          "ADULT" -> ClanFormatters.isAdult(m.birthDateMillis, adultThreshold)
          "MINOR" -> !ClanFormatters.isAdult(m.birthDateMillis, adultThreshold)
          else -> true
        }
    }
  }

  val activeCase = data.casesById[selectedCaseId] ?: data.cases.firstOrNull()
  val filteredCaseMembers = remember(
    data.caseMembers,
    activeCase?.id,
    selectedBranchId,
    selectedFamilyId,
    diyahPaymentFilter,
  ) {
    val cId = activeCase?.id ?: return@remember emptyList()
    data.caseMembers.filter { cm ->
      cm.caseId == cId &&
        (selectedBranchId == null || cm.branchId == selectedBranchId) &&
        (selectedFamilyId == null || cm.familyId == selectedFamilyId) &&
        (diyahPaymentFilter == null || cm.statusEnum == diyahPaymentFilter)
    }
  }

  val fromMillis = remember(fromDateInput) { ClanFormatters.parseBirthDateInput(fromDateInput) }
  val toMillis = remember(toDateInput) {
    ClanFormatters.parseBirthDateInput(toDateInput)?.let { it + 86_399_000L }
  }

  val filteredPayments = remember(data.payments, data.membersById, selectedBranchId, selectedFamilyId, fromMillis, toMillis) {
    data.payments.filter { p ->
      val mem = data.membersById[p.memberId]
      val branchMatch = selectedBranchId == null || mem?.branchId == selectedBranchId
      val familyMatch = selectedFamilyId == null || mem?.familyId == selectedFamilyId
      val fromMatch = fromMillis == null || p.paymentDateMillis >= fromMillis
      val toMatch = toMillis == null || p.paymentDateMillis <= toMillis
      branchMatch && familyMatch && fromMatch && toMatch
    }
  }

  val memberContributions = remember(data.caseMembers) {
    data.caseMembers.groupBy { it.memberId }.mapValues { (_, list) ->
      list.sumOf { it.paidAmount }
    }
  }

  val csvSaver = rememberLauncherForActivityResult(
    ActivityResultContracts.CreateDocument("text/csv")
  ) { uri ->
    if (uri != null) {
      val csv = when (activeTab) {
        ReportTab.MEMBERS -> ExportUtils.buildMembersCsv(
          filteredMembers,
          data.branchesById,
          data.familiesById,
          adultThreshold,
        )
        ReportTab.DIYAH -> {
          val c = activeCase
          if (c != null) ExportUtils.buildCaseStatementCsv(c, filteredCaseMembers) else ""
        }
        ReportTab.PAYMENTS -> ExportUtils.buildPaymentsCsv(filteredPayments)
      }
      context.contentResolver.openOutputStream(uri)?.use { it.write(csv.toByteArray(Charsets.UTF_8)) }
      onShowMessage("تم حفظ ملف التقرير (CSV) بنجاح")
    }
  }

  fun buildCurrentPdf(): ByteArray {
    return when (activeTab) {
      ReportTab.MEMBERS -> {
        val adultsCount = filteredMembers.count { ClanFormatters.isAdult(it.birthDateMillis, adultThreshold) }
        ExportUtils.generatePdfReportBytes(
          title = "كشف أفراد العشيرة",
          subtitle = "العدد الكلي: ${filteredMembers.size} | البالغون: $adultsCount | غير البالغين: ${filteredMembers.size - adultsCount}",
          summaryLines = listOf(
            "سن البلوغ المعتمد: $adultThreshold سنة",
            "تصنيف التقرير: ${when (memberCategoryFilter) { "ADULT" -> "البالغون فقط"; "MINOR" -> "غير البالغين فقط"; else -> "الجميع" }}",
          ),
          headers = listOf("العضوية", "الاسم الكامل", "الفخذ والعائلة", "العمر", "الهاتف"),
          rows = filteredMembers.map { m ->
            val age = ClanFormatters.calculateAgeYears(m.birthDateMillis)
            val br = data.branchesById[m.branchId]?.name ?: "-"
            val fam = data.familiesById[m.familyId]?.name ?: "-"
            listOf(m.membershipNumber, m.fullLineageName, "$br - $fam", "$age سنة", m.primaryPhone)
          },
        )
      }
      ReportTab.DIYAH -> {
        val c = activeCase
        val summary = com.example.util.DiyahMath.summarizeCase(c, filteredCaseMembers)
        ExportUtils.generatePdfReportBytes(
          title = c?.title ?: "تقرير الدية",
          subtitle = "المرجع: ${c?.referenceNumber ?: "-"} | المشمولون: ${summary.includedCount}",
          summaryLines = listOf(
            "المبلغ المستهدف: ${ClanFormatters.formatIqd(c?.targetAmount ?: 0L)}",
            "إجمالي حصص المشمولين: ${ClanFormatters.formatIqd(summary.totalSharesAmount)}",
            "المحصل: ${ClanFormatters.formatIqd(summary.totalCollectedAmount)} | المتبقي: ${ClanFormatters.formatIqd(summary.totalRemainingAmount)}",
          ),
          headers = listOf("الاسم", "الفخذ", "الحصة", "المدفوع", "المتبقي", "الحالة"),
          rows = filteredCaseMembers.map { cm ->
            listOf(
              cm.memberName,
              cm.branchName,
              ClanFormatters.formatNumber(cm.shareAmount),
              ClanFormatters.formatNumber(cm.paidAmount),
              ClanFormatters.formatNumber(cm.effectiveRemainingForTotals),
              cm.statusEnum.arabicLabel,
            )
          },
        )
      }
      ReportTab.PAYMENTS -> {
        val totalSum = filteredPayments.sumOf { it.amount }
        ExportUtils.generatePdfReportBytes(
          title = "تقرير سجل المدفوعات",
          subtitle = "عدد الحركات: ${filteredPayments.size} | الصافي المجمع: ${ClanFormatters.formatIqd(totalSum)}",
          summaryLines = listOf(
            "الإجمالي العام المحصل في جميع الديات: ${ClanFormatters.formatIqd(data.metrics.totalCollectedAmount)}",
          ),
          headers = listOf("التاريخ", "الفرد", "القضية", "المبلغ", "المستلم"),
          rows = filteredPayments.map { p ->
            listOf(
              ClanFormatters.formatDate(p.paymentDateMillis),
              p.memberName,
              p.caseTitle,
              ClanFormatters.formatIqd(p.amount),
              p.receiverName,
            )
          },
        )
      }
    }
  }

  val bodyContent: @Composable (Modifier) -> Unit = { contentModifier ->
    if (!canViewReports) {
      Column(
        modifier = contentModifier
          .fillMaxSize()
          .padding(16.dp),
      ) {
        EmptyStateView(
          icon = Icons.Outlined.Lock,
          title = "صلاحية التقارير مقيدة",
          subtitle = "لم تُمنح صلاحية عرض التقارير والكشوفات لهذا الحساب. تواصل مع الشيخ لتفعيلها.",
        )
      }
    } else {
      val totalTargetAmount = remember(data.cases) { data.cases.sumOf { it.targetAmount } }

      LazyColumn(
        modifier = contentModifier
          .fillMaxSize()
          .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        item {
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile(
              title = "إجمالي المحصل",
              value = ClanFormatters.formatIqd(data.metrics.totalCollectedAmount),
              icon = Icons.Outlined.AccountBalanceWallet,
              modifier = Modifier.weight(1f),
              accentBg = StatusPaidBg,
              accentTint = StatusPaidText,
            )
            StatTile(
              title = "إجمالي المتبقي",
              value = ClanFormatters.formatIqd(data.metrics.totalRemainingAmount),
              icon = Icons.Outlined.Assessment,
              modifier = Modifier.weight(1f),
              accentBg = StatusPartialBg,
              accentTint = StatusPartialText,
            )
          }
        }

        if (data.cases.isNotEmpty()) {
          item {
            DiwanCard(contentPadding = 16.dp) {
              MinimalDiyahSummaryChart(
                targetAmount = totalTargetAmount,
                collectedAmount = data.metrics.totalCollectedAmount,
                remainingAmount = data.metrics.totalRemainingAmount,
              )
            }
          }
        }

        item {
          SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            ReportTab.entries.forEachIndexed { index, tab ->
              SegmentedButton(
                selected = activeTab == tab,
                onClick = {
                  activeTab = tab
                  pageLimit = 30
                },
                shape = SegmentedButtonDefaults.itemShape(index, ReportTab.entries.size),
                colors = SegmentedButtonDefaults.colors(
                  activeContainerColor = MaterialTheme.colorScheme.primary,
                  activeContentColor = MaterialTheme.colorScheme.onPrimary,
                  inactiveContainerColor = MaterialTheme.colorScheme.surface,
                  inactiveContentColor = MaterialTheme.colorScheme.onSurface,
                ),
                modifier = Modifier.testTag("report_tab_${tab.name}"),
              ) {
                Text(tab.label, maxLines = 1, style = MaterialTheme.typography.labelMedium)
              }
            }
          }
        }

        item {
          DiwanCard(contentPadding = 14.dp) {
            Text("تصفية حسب الفخذ والعائلة", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              MinimalFilterChip(
                selected = selectedBranchId == null,
                onClick = {
                  selectedBranchId = null
                  selectedFamilyId = null
                },
                label = "كل الأفخاذ",
              )
              data.branches.filter { !it.archived }.forEach { br ->
                MinimalFilterChip(
                  selected = selectedBranchId == br.id,
                  onClick = {
                    selectedBranchId = br.id
                    selectedFamilyId = null
                  },
                  label = br.name,
                )
              }
            }

            val visibleFamilies = data.families.filter {
              !it.archived && (selectedBranchId == null || it.branchId == selectedBranchId)
            }
            if (visibleFamilies.isNotEmpty()) {
              Spacer(Modifier.height(6.dp))
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                MinimalFilterChip(
                  selected = selectedFamilyId == null,
                  onClick = { selectedFamilyId = null },
                  label = "كل العوائل",
                )
                visibleFamilies.forEach { fam ->
                  MinimalFilterChip(
                    selected = selectedFamilyId == fam.id,
                    onClick = { selectedFamilyId = fam.id },
                    label = fam.name,
                  )
                }
              }
            }
          }
        }

        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedButton(
              onClick = { csvSaver.launch("diwan_report_${activeTab.name.lowercase()}.csv") },
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier
                .weight(1f)
                .testTag("report_export_csv"),
            ) {
              Icon(Icons.Outlined.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(4.dp))
              Text("Excel / CSV")
            }
            Button(
              onClick = {
                val bytes = buildCurrentPdf()
                ExportUtils.shareBytes(
                  context,
                  "diwan_report_${activeTab.name.lowercase()}.pdf",
                  "application/pdf",
                  bytes,
                )
              },
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier
                .weight(1f)
                .testTag("report_export_pdf"),
            ) {
              Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(4.dp))
              Text("PDF")
            }
            OutlinedButton(
              onClick = {
                val bytes = buildCurrentPdf()
                ExportUtils.printPdfBytes(context, "تقرير الديوان", bytes)
              },
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.testTag("report_print"),
            ) {
              Icon(Icons.Outlined.Print, contentDescription = "طباعة", modifier = Modifier.size(18.dp))
            }
          }
        }

        when (activeTab) {
          ReportTab.MEMBERS -> {
            item {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                MinimalFilterChip(
                  selected = memberCategoryFilter == "ALL",
                  onClick = { memberCategoryFilter = "ALL" },
                  label = "الجميع (${filteredMembers.size})",
                )
                MinimalFilterChip(
                  selected = memberCategoryFilter == "ADULT",
                  onClick = { memberCategoryFilter = "ADULT" },
                  label = "البالغون (+$adultThreshold)",
                )
                MinimalFilterChip(
                  selected = memberCategoryFilter == "MINOR",
                  onClick = { memberCategoryFilter = "MINOR" },
                  label = "غير البالغين",
                )
              }
            }
            val visibleMembers = filteredMembers.take(pageLimit)
            if (visibleMembers.isEmpty()) {
              item {
                EmptyStateView(
                  icon = Icons.Outlined.Groups,
                  title = "لا توجد سجلات مطابقة",
                  subtitle = "عدّل خيارات التصفية لعرض كشف الأفراد.",
                )
              }
            } else {
              items(visibleMembers, key = { "rep_m_${it.id}" }) { m ->
                val age = ClanFormatters.calculateAgeYears(m.birthDateMillis)
                val isAdult = age >= adultThreshold
                val totalPaid = memberContributions[m.id] ?: 0L
                val br = data.branchesById[m.branchId]?.name ?: "-"
                val fam = data.familiesById[m.familyId]?.name ?: "-"
                DiwanCard(contentPadding = 14.dp) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(m.fullLineageName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                      Text(
                        "${m.membershipNumber} • $br - $fam",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                      Text(
                        "$age سنة (${if (isAdult) "بالغ" else "غير بالغ"}) • ${m.primaryPhone}",
                        style = MaterialTheme.typography.bodySmall,
                      )
                    }
                    Column {
                      Text("مجموع مساهماته", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                      Text(
                        ClanFormatters.formatIqd(totalPaid),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = StatusPaidText,
                      )
                    }
                  }
                }
              }
              if (filteredMembers.size > visibleMembers.size) {
                item {
                  OutlinedButton(
                    onClick = { pageLimit += 30 },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Text("عرض المزيد (${filteredMembers.size - visibleMembers.size} متبقي)")
                  }
                }
              }
            }
          }

          ReportTab.DIYAH -> {
            item {
              if (data.cases.isNotEmpty()) {
                ExposedDropdownMenuBox(
                  expanded = caseDropdownExpanded,
                  onExpandedChange = { caseDropdownExpanded = !caseDropdownExpanded },
                ) {
                  OutlinedTextField(
                    value = activeCase?.let { "${it.title} (${it.referenceNumber})" } ?: "اختر القضية",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("قضية الدية") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = caseDropdownExpanded) },
                    modifier = Modifier
                      .fillMaxWidth()
                      .menuAnchor(),
                  )
                  ExposedDropdownMenu(
                    expanded = caseDropdownExpanded,
                    onDismissRequest = { caseDropdownExpanded = false },
                  ) {
                    data.cases.forEach { c ->
                      DropdownMenuItem(
                        text = { Text("${c.title} (${c.referenceNumber})") },
                        onClick = {
                          selectedCaseId = c.id
                          caseDropdownExpanded = false
                        },
                      )
                    }
                  }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  MinimalFilterChip(
                    selected = diyahPaymentFilter == null,
                    onClick = { diyahPaymentFilter = null },
                    label = "الكل",
                  )
                  PaymentStatus.entries.forEach { st ->
                    MinimalFilterChip(
                      selected = diyahPaymentFilter == st,
                      onClick = { diyahPaymentFilter = st },
                      label = st.arabicLabel,
                    )
                  }
                }
              }
            }
            val visibleCaseMembers = filteredCaseMembers.take(pageLimit)
            if (activeCase == null || visibleCaseMembers.isEmpty()) {
              item {
                EmptyStateView(
                  icon = Icons.Outlined.Assessment,
                  title = "لا توجد بيانات للقضية",
                  subtitle = "اختر قضية دية أو عدّل مرشحات الدفع والأفخاذ.",
                )
              }
            } else {
              val allActiveSummary = com.example.util.DiyahMath.summarizeCase(
                activeCase,
                data.caseMembers.filter { it.caseId == activeCase.id },
              )
              item {
                DiwanCard(contentPadding = 14.dp) {
                  Text(
                    "ملخص ${activeCase.title} (${activeCase.statusEnum.arabicLabel})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                  )
                  Spacer(Modifier.height(6.dp))
                  Text("المبلغ المستهدف: ${ClanFormatters.formatIqd(activeCase.targetAmount)}")
                  Text("إجمالي الحصص: ${ClanFormatters.formatIqd(allActiveSummary.totalSharesAmount)}")
                  Text(
                    "المحصل: ${ClanFormatters.formatIqd(allActiveSummary.totalCollectedAmount)}",
                    color = StatusPaidText,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    "المتبقي: ${ClanFormatters.formatIqd(allActiveSummary.totalRemainingAmount)}",
                    color = StatusPartialText,
                  )
                  Text(
                    "المدفوعون: ${allActiveSummary.completedCount} | المتأخرون: ${allActiveSummary.lateCount} | الممتنعون: ${allActiveSummary.refusedCount} | المعفيون: ${allActiveSummary.exemptedCount} | غير مشمولين: ${allActiveSummary.notIncludedCount}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
              items(visibleCaseMembers, key = { "rep_cm_${it.id}" }) { cm ->
                DiwanCard(contentPadding = 14.dp) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(cm.memberName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                      Text("${cm.branchName} • ${cm.familyName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                      Text(
                        "الحصة: ${ClanFormatters.formatIqd(cm.effectiveShareForTotals)} | المدفوع: ${ClanFormatters.formatIqd(cm.paidAmount)} | المتبقي: ${ClanFormatters.formatIqd(cm.effectiveRemainingForTotals)}",
                        style = MaterialTheme.typography.bodySmall,
                      )
                    }
                    PaymentStatusBadge(cm.statusEnum)
                  }
                }
              }
              if (filteredCaseMembers.size > visibleCaseMembers.size) {
                item {
                  OutlinedButton(
                    onClick = { pageLimit += 30 },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Text("عرض المزيد (${filteredCaseMembers.size - visibleCaseMembers.size} متبقي)")
                  }
                }
              }
            }
          }

          ReportTab.PAYMENTS -> {
            item {
              DiwanCard(contentPadding = 14.dp) {
                Text("تصفية حسب التاريخ (YYYY-MM-DD)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  OutlinedTextField(
                    value = fromDateInput,
                    onValueChange = { fromDateInput = it },
                    label = { Text("من تاريخ") },
                    placeholder = { Text("2025-01-01") },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                  )
                  OutlinedTextField(
                    value = toDateInput,
                    onValueChange = { toDateInput = it },
                    label = { Text("إلى تاريخ") },
                    placeholder = { Text("2026-12-31") },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                  )
                }
              }
            }
            val visiblePayments = filteredPayments.take(pageLimit)
            if (visiblePayments.isEmpty()) {
              item {
                EmptyStateView(
                  icon = Icons.Outlined.AccountBalanceWallet,
                  title = "لا توجد مدفوعات مطابقة",
                  subtitle = "عدّل نطاق التاريخ أو مرشح الفخذ والعائلة.",
                )
              }
            } else {
              items(visiblePayments, key = { "rep_pay_${it.id}" }) { p ->
                DiwanCard(contentPadding = 14.dp) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text("${p.memberName} (${p.typeEnum.arabicLabel})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                      Text("${p.caseTitle} • ${ClanFormatters.formatDate(p.paymentDateMillis)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                      Text("المستلم: ${p.receiverName} | المسجل: ${p.recordedByName}", style = MaterialTheme.typography.bodySmall)
                    }
                    Text(
                      ClanFormatters.formatIqd(p.amount),
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Bold,
                      color = if (p.typeEnum == PaymentType.REVERSAL) StatusPartialText else StatusPaidText,
                    )
                  }
                }
              }
              if (filteredPayments.size > visiblePayments.size) {
                item {
                  OutlinedButton(
                    onClick = { pageLimit += 30 },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Text("عرض المزيد (${filteredPayments.size - visiblePayments.size} متبقي)")
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  if (showTopBar) {
    Scaffold(
      containerColor = MaterialTheme.colorScheme.background,
      topBar = {
        Column(modifier = Modifier.background(MaterialTheme.colorScheme.surface)) {
          TopAppBar(
            title = { Text("مركز التقارير والكشوفات", fontWeight = FontWeight.Bold) },
            navigationIcon = {
              IconButton(onClick = onBack, modifier = Modifier.testTag("reports_back")) {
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
      bodyContent(Modifier.padding(innerPadding))
    }
  } else {
    bodyContent(Modifier)
  }
}
