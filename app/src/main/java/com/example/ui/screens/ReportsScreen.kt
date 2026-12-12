package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.MemberStatus
import com.example.model.PaymentStatus
import com.example.model.PaymentType
import com.example.ui.components.AlSheikhMotion
import com.example.ui.components.DiwanCard
import com.example.ui.components.DiwanTonalWell
import com.example.ui.components.EmptyStateView
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonTone
import com.example.ui.components.GlassInputField
import com.example.ui.components.GlassToolbar
import com.example.ui.components.KeyValueRow
import com.example.ui.components.LiquidGlassAmbientBackground
import com.example.ui.components.MinimalDiyahSummaryChart
import com.example.ui.components.PaymentStatusBadge
import com.example.ui.components.StatTile
import com.example.ui.components.staggeredEntrance
import com.example.ui.theme.LocalLiquidGlassPalette
import com.example.ui.theme.StatusPaidBg
import com.example.ui.theme.StatusPaidText
import com.example.ui.theme.StatusPartialBg
import com.example.ui.theme.StatusPartialText
import com.example.ui.theme.StatusUnpaidText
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
  var pickingFromDate by remember { mutableStateOf<Boolean?>(null) }
  var pageLimit by remember { mutableIntStateOf(30) }

  val glass = LocalLiquidGlassPalette.current
  val adultThreshold = ClanFormatters.effectiveAdultAgeThreshold(data.settings.adultAgeThreshold)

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
          "MINOR" -> ClanFormatters.hasKnownBirthDate(m.birthDateMillis) && !ClanFormatters.isAdult(m.birthDateMillis, adultThreshold)
          "UNKNOWN" -> !ClanFormatters.hasKnownBirthDate(m.birthDateMillis)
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
      list.sumOf { it.effectiveCollectedForTotals }
    }
  }

  val hasExportData = when (activeTab) {
    ReportTab.MEMBERS -> filteredMembers.isNotEmpty()
    ReportTab.DIYAH -> activeCase != null && filteredCaseMembers.isNotEmpty()
    ReportTab.PAYMENTS -> filteredPayments.isNotEmpty()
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
      if (csv.isBlank()) {
        onShowMessage("لا توجد بيانات مطابقة للتصدير في العرض الحالي.")
      } else {
        runCatching {
          context.contentResolver.openOutputStream(uri)?.use { it.write(csv.toByteArray(Charsets.UTF_8)) }
            ?: error("تعذر فتح مسار الحفظ")
        }.onSuccess {
          onShowMessage("تم حفظ ملف التقرير (CSV) بنجاح")
        }.onFailure {
          onShowMessage("تعذر حفظ ملف التقرير (CSV).")
        }
      }
    }
  }

  fun buildCurrentPdf(): ByteArray {
    return when (activeTab) {
      ReportTab.MEMBERS -> {
        val unknownCount = filteredMembers.count { !ClanFormatters.hasKnownBirthDate(it.birthDateMillis) }
        val adultsCount = filteredMembers.count { ClanFormatters.isAdult(it.birthDateMillis, adultThreshold) }
        val minorsCount = (filteredMembers.size - adultsCount - unknownCount).coerceAtLeast(0)
        ExportUtils.generatePdfReportBytes(
          title = "كشف أفراد العشيرة",
          subtitle = "العدد الكلي: ${filteredMembers.size} | البالغون (+$adultThreshold): $adultsCount | دون البلوغ: $minorsCount | غير محدد التاريخ: $unknownCount",
          summaryLines = listOf(
            "سن البلوغ والشمول المعتمد: $adultThreshold سنة فأكثر",
            "تصنيف التقرير: ${when (memberCategoryFilter) { "ADULT" -> "البالغون فقط (+$adultThreshold)"; "MINOR" -> "دون البلوغ (<$adultThreshold)"; "UNKNOWN" -> "غير محدد التاريخ"; else -> "الجميع" }}",
          ),
          headers = listOf("العضوية", "الاسم الكامل", "الفخذ والعائلة", "العمر", "الهاتف"),
          rows = filteredMembers.map { m ->
            val br = data.branchesById[m.branchId]?.name ?: "-"
            val fam = data.familiesById[m.familyId]?.name ?: "-"
            listOf(
              m.membershipNumber,
              m.fullLineageName,
              "$br - $fam",
              ClanFormatters.formatAgeLabel(m.birthDateMillis, adultThreshold),
              m.primaryPhone,
            )
          },
        )
      }
      ReportTab.DIYAH -> {
        val c = activeCase
        val summary = com.example.util.DiyahMath.summarizeCase(c, filteredCaseMembers)
        ExportUtils.generatePdfReportBytes(
          title = c?.title ?: "تقرير الدية",
          subtitle = "المرجع: ${c?.referenceNumber ?: "-"} | عدد الرؤوس المشمولة: ${summary.includedCount}",
          summaryLines = listOf(
            "المبلغ الإجمالي: ${ClanFormatters.formatIqd(c?.targetAmount ?: 0L)} | حصة الفرد: ${summary.formattedPerHeadShare()} | الموزع: ${ClanFormatters.formatIqd(summary.totalSharesAmount)}",
            "المحصل: ${ClanFormatters.formatIqd(summary.totalCollectedAmount)} | المتبقي الفعلي: ${ClanFormatters.formatIqd(summary.totalRemainingAmount)} | المعفى: ${ClanFormatters.formatIqd(summary.totalExemptedAmount)}",
            "الممتنعون: ${summary.refusedCount} | المعفيون: ${summary.exemptedCount} | غير الداخلين: ${summary.notIncludedCount}",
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
        modifier = contentModifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        item {
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile(
              title = "إجمالي المحصل",
              value = ClanFormatters.formatIqd(data.metrics.totalCollectedAmount),
              icon = Icons.Outlined.AccountBalanceWallet,
              modifier = Modifier.weight(1f).staggeredEntrance(0),
              accentBg = StatusPaidBg,
              accentTint = StatusPaidText,
            )
            StatTile(
              title = "إجمالي المتبقي",
              value = ClanFormatters.formatIqd(data.metrics.totalRemainingAmount),
              icon = Icons.Outlined.Assessment,
              modifier = Modifier.weight(1f).staggeredEntrance(1),
              accentBg = StatusPartialBg,
              accentTint = StatusPartialText,
            )
          }
        }

        if (data.cases.isNotEmpty()) {
          item {
            DiwanCard(contentPadding = 16.dp, modifier = Modifier.staggeredEntrance(2)) {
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
                  inactiveContainerColor = glass.glassElevated,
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
          DiwanTonalWell(contentPadding = 14.dp) {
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
            GlassButton(
              onClick = {
                if (!hasExportData) {
                  onShowMessage("لا توجد بيانات مطابقة للتصدير في العرض الحالي.")
                } else {
                  csvSaver.launch("diwan_report_${activeTab.name.lowercase()}.csv")
                }
              },
              tone = GlassButtonTone.TONAL,
              modifier = Modifier
                .weight(1f)
                .testTag("report_export_csv"),
            ) {
              Icon(Icons.Outlined.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(4.dp))
              Text("Excel / CSV")
            }
            GlassButton(
              onClick = {
                if (!hasExportData) {
                  onShowMessage("لا توجد بيانات مطابقة للتصدير في العرض الحالي.")
                } else {
                  runCatching {
                    val bytes = buildCurrentPdf()
                    ExportUtils.shareBytes(
                      context,
                      "diwan_report_${activeTab.name.lowercase()}.pdf",
                      "application/pdf",
                      bytes,
                    )
                  }.onFailure {
                    onShowMessage("تعذر إنشاء أو مشاركة ملف PDF.")
                  }
                }
              },
              modifier = Modifier
                .weight(1f)
                .testTag("report_export_pdf"),
            ) {
              Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(4.dp))
              Text("PDF")
            }
            GlassButton(
              onClick = {
                if (!hasExportData) {
                  onShowMessage("لا توجد بيانات مطابقة للطباعة في العرض الحالي.")
                } else {
                  runCatching {
                    val bytes = buildCurrentPdf()
                    ExportUtils.printPdfBytes(context, "تقرير الديوان", bytes)
                  }.onFailure {
                    onShowMessage("تعذر بدء طباعة التقرير.")
                  }
                }
              },
              tone = GlassButtonTone.OUTLINED,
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
                  label = "دون البلوغ (<$adultThreshold)",
                )
                MinimalFilterChip(
                  selected = memberCategoryFilter == "UNKNOWN",
                  onClick = { memberCategoryFilter = "UNKNOWN" },
                  label = "غير محدد التاريخ",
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
              itemsIndexed(visibleMembers, key = { _, m -> "rep_m_${m.id}" }) { idx, m ->
                val ageLabel = ClanFormatters.formatAgeLabel(m.birthDateMillis, adultThreshold)
                val totalPaid = memberContributions[m.id] ?: 0L
                val br = data.branchesById[m.branchId]?.name ?: "-"
                val fam = data.familiesById[m.familyId]?.name ?: "-"
                DiwanCard(contentPadding = 14.dp, modifier = Modifier.staggeredEntrance(idx)) {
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
                        if (m.primaryPhone.isNotBlank()) "$ageLabel • ${m.primaryPhone}" else ageLabel,
                        style = MaterialTheme.typography.bodySmall,
                      )
                    }
                    Column(horizontalAlignment = Alignment.End) {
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
                  GlassButton(
                    onClick = { pageLimit += 30 },
                    tone = GlassButtonTone.TONAL,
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
                  GlassInputField(
                    value = activeCase?.let { "${it.title} (${it.referenceNumber})" } ?: "اختر القضية",
                    onValueChange = {},
                    readOnly = true,
                    label = "قضية الدية",
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = caseDropdownExpanded) },
                    modifier = Modifier.menuAnchor(),
                  )
                  ExposedDropdownMenu(
                    expanded = caseDropdownExpanded,
                    onDismissRequest = { caseDropdownExpanded = false },
                    modifier = Modifier.background(glass.glassElevated),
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
                DiwanCard(contentPadding = 16.dp) {
                  Text(
                    "ملخص ${activeCase.title} (${activeCase.statusEnum.arabicLabel})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                  )
                  Spacer(Modifier.height(10.dp))
                  DiwanTonalWell(contentPadding = 12.dp) {
                    KeyValueRow("المبلغ الإجمالي", ClanFormatters.formatIqd(activeCase.targetAmount))
                    KeyValueRow("عدد الرؤوس المشمولة", "${allActiveSummary.includedCount} رأس")
                    KeyValueRow("حصة الفرد", allActiveSummary.formattedPerHeadShare())
                    KeyValueRow("الموزع في الحصص", ClanFormatters.formatIqd(allActiveSummary.totalSharesAmount))
                    KeyValueRow("إجمالي المحصل", ClanFormatters.formatIqd(allActiveSummary.totalCollectedAmount), valueColor = StatusPaidText)
                    KeyValueRow("المتبقي الفعلي", ClanFormatters.formatIqd(allActiveSummary.totalRemainingAmount), valueColor = StatusPartialText)
                    KeyValueRow("الممتنعون", "${allActiveSummary.refusedCount} فرد (${ClanFormatters.formatIqd(allActiveSummary.refusedRemainingAmount)})")
                    KeyValueRow("المعفيون", "${allActiveSummary.exemptedCount} فرد (${ClanFormatters.formatIqd(allActiveSummary.totalExemptedAmount)})")
                    val savedExcludedTotal = allActiveSummary.excludedPaidAmount + allActiveSummary.exemptedPaidAmount
                    KeyValueRow(
                      label = "غير الداخلين في الدية",
                      value = "${allActiveSummary.notIncludedCount} فرد",
                      showDivider = savedExcludedTotal > 0L,
                    )
                    if (savedExcludedTotal > 0L) {
                      KeyValueRow(
                        label = "مدفوعات سابقة محفوظة (غير مشمولين/معفيين)",
                        value = ClanFormatters.formatIqd(savedExcludedTotal),
                        valueColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        showDivider = false,
                      )
                    }
                  }
                }
              }
              itemsIndexed(visibleCaseMembers, key = { _, cm -> "rep_cm_${cm.id}" }) { idx, cm ->
                DiwanCard(contentPadding = 14.dp, modifier = Modifier.staggeredEntrance(idx)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(cm.memberName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                      Text("${cm.branchName} • ${cm.familyName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                      Spacer(Modifier.height(4.dp))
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
                  GlassButton(
                    onClick = { pageLimit += 30 },
                    tone = GlassButtonTone.TONAL,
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
              val fromInvalid = fromDateInput.isNotBlank() && fromMillis == null
              val toInvalid = toDateInput.isNotBlank() && toMillis == null
              val reversedRange = fromMillis != null && toMillis != null && fromMillis > toMillis
              DiwanCard(contentPadding = 14.dp) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text("تصفية حسب التاريخ (YYYY-MM-DD)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                  if (fromDateInput.isNotBlank() || toDateInput.isNotBlank()) {
                    TextButton(
                      onClick = {
                        fromDateInput = ""
                        toDateInput = ""
                      },
                      modifier = Modifier.testTag("report_clear_dates"),
                    ) {
                      Text("مسح")
                    }
                  }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  GlassInputField(
                    value = fromDateInput,
                    onValueChange = { fromDateInput = it },
                    label = "من تاريخ",
                    placeholder = "2025-01-01",
                    isError = fromInvalid || reversedRange,
                    trailingIcon = {
                      IconButton(onClick = { pickingFromDate = true }) {
                        Icon(Icons.Outlined.CalendarMonth, contentDescription = "اختيار تاريخ البداية")
                      }
                    },
                    modifier = Modifier.weight(1f).testTag("report_from_date_input"),
                    singleLine = true,
                  )
                  GlassInputField(
                    value = toDateInput,
                    onValueChange = { toDateInput = it },
                    label = "إلى تاريخ",
                    placeholder = "2026-12-31",
                    isError = toInvalid || reversedRange,
                    trailingIcon = {
                      IconButton(onClick = { pickingFromDate = false }) {
                        Icon(Icons.Outlined.CalendarMonth, contentDescription = "اختيار تاريخ النهاية")
                      }
                    },
                    modifier = Modifier.weight(1f).testTag("report_to_date_input"),
                    singleLine = true,
                  )
                }
                AnimatedVisibility(
                  visible = fromInvalid || toInvalid || reversedRange,
                  enter = expandVertically(tween(AlSheikhMotion.FAST_MS)) + fadeIn(tween(AlSheikhMotion.FAST_MS)),
                  exit = shrinkVertically(tween(AlSheikhMotion.FAST_MS)) + fadeOut(tween(120)),
                ) {
                  Column {
                    Spacer(Modifier.height(6.dp))
                    Text(
                      text = if (fromInvalid || toInvalid) {
                        "صيغة التاريخ غير صحيحة. استخدم YYYY-MM-DD (مثال: 2026-01-15)."
                      } else {
                        "تنبيه: تاريخ البداية أحدث من تاريخ النهاية."
                      },
                      style = MaterialTheme.typography.bodySmall,
                      color = StatusUnpaidText,
                      modifier = Modifier.testTag("report_date_error"),
                    )
                  }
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
              itemsIndexed(visiblePayments, key = { _, p -> "rep_pay_${p.id}" }) { idx, p ->
                DiwanCard(contentPadding = 14.dp, modifier = Modifier.staggeredEntrance(idx)) {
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
                  GlassButton(
                    onClick = { pageLimit += 30 },
                    tone = GlassButtonTone.TONAL,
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

  pickingFromDate?.let { isFrom ->
    val initialSelected = if (isFrom) fromMillis else toMillis
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialSelected)
    DatePickerDialog(
      onDismissRequest = { pickingFromDate = null },
      confirmButton = {
        TextButton(
          onClick = {
            datePickerState.selectedDateMillis?.let { pickedMillis ->
              val formatted = ClanFormatters.formatDate(pickedMillis).replace("/", "-")
              if (isFrom) fromDateInput = formatted else toDateInput = formatted
            }
            pickingFromDate = null
          },
        ) {
          Text("اختيار")
        }
      },
      dismissButton = {
        TextButton(onClick = { pickingFromDate = null }) { Text("إلغاء") }
      },
    ) {
      DatePicker(state = datePickerState)
    }
  }

  if (showTopBar) {
    LiquidGlassAmbientBackground {
      Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
          GlassToolbar(
            title = "مركز التقارير والكشوفات",
            onBack = onBack,
            backTestTag = "reports_back",
          )
        },
      ) { innerPadding ->
        bodyContent(Modifier.padding(innerPadding))
      }
    }
  } else {
    bodyContent(Modifier)
  }
}
