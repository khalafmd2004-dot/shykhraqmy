package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.DiwanRepository
import com.example.model.MemberStatus
import com.example.ui.components.ConfirmSensitiveDialog
import com.example.ui.components.DiwanCard
import com.example.ui.components.KeyValueRow
import com.example.ui.components.MinimalProgressBar
import com.example.ui.components.ParticipantSelectorPanel
import com.example.ui.theme.StatusPaidBg
import com.example.ui.theme.StatusPaidText
import com.example.ui.theme.StatusPartialBg
import com.example.ui.theme.StatusPartialText
import com.example.util.ClanFormatters
import com.example.util.DiyahMath
import com.example.util.DiyahParticipantSelection
import com.example.viewmodel.DiwanViewModel
import com.example.viewmodel.DiwanWorkspaceData

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateCaseScreen(
  data: DiwanWorkspaceData,
  viewModel: DiwanViewModel,
  isBusy: Boolean,
  onBack: () -> Unit,
  onCaseCreated: (String) -> Unit,
) {
  var step by remember { mutableIntStateOf(1) }
  var title by remember { mutableStateOf("") }
  var description by remember { mutableStateOf("") }
  var targetAmountText by remember { mutableStateOf("") }
  var selection by remember { mutableStateOf(DiyahParticipantSelection()) }
  var autoPerHeadMode by remember { mutableStateOf(true) }
  var uniformAmountText by remember { mutableStateOf("") }
  var splitRemainderNote by remember { mutableStateOf<String?>(null) }
  var showMismatchConfirm by remember { mutableStateOf(false) }

  val shareInputs = remember { mutableStateMapOf<String, String>() }

  val activeMembers = remember(data.members, data.branchesById, data.familiesById) {
    DiyahParticipantSelection.filterActiveEligibleMembers(data.members, data.branchesById, data.familiesById)
  }
  val activeBranches = remember(data.branches) { data.branches.filter { !it.archived } }
  val activeFamilies = remember(data.families) { data.families.filter { !it.archived } }
  val branchNamesById = remember(data.branches) { data.branches.associate { it.id to it.name } }
  val familyNamesById = remember(data.families) { data.families.associate { it.id to it.name } }

  val resolvedMembers = remember(activeMembers, selection) {
    selection.resolveIncludedMembers(activeMembers)
  }

  val targetAmount = targetAmountText.filter { it.isDigit() }.toLongOrNull() ?: 0L
  val totalSharesAmount = resolvedMembers.sumOf { m ->
    (shareInputs[m.id] ?: "0").filter { ch -> ch.isDigit() }.toLongOrNull() ?: 0L
  }
  val sharesMatchTarget = targetAmount > 0L && totalSharesAmount == targetAmount

  fun applyPerHeadCalculation(membersList: List<com.example.model.Member> = resolvedMembers) {
    if (membersList.isEmpty() || targetAmount <= 0L) {
      splitRemainderNote = null
      return
    }
    val dist = DiyahMath.distributePerHead(targetAmount, membersList)
    val baseEach = targetAmount / membersList.size.toLong()
    val remCount = (targetAmount % membersList.size.toLong()).toInt()
    uniformAmountText = baseEach.toString()
    membersList.forEach { m ->
      shareInputs[m.id] = (dist[m.id] ?: baseEach).toString()
    }
    splitRemainderNote = if (remCount > 0) {
      "تم جبر باقي القسمة بإضافة (+1 د.ع) لأول $remCount مشمول لمطابقة المبلغ الإجمالي بدقة."
    } else null
  }

  BackHandler(enabled = step > 1) {
    step--
  }

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    topBar = {
      Column(modifier = Modifier.background(MaterialTheme.colorScheme.surface)) {
        TopAppBar(
          title = {
            Text(
              text = when (step) {
                1 -> "إنشاء دية — البيانات (1/3)"
                2 -> "تحديد المشمولين (2/3)"
                else -> "توزيع الحصص والاعتماد (3/3)"
              },
              fontWeight = FontWeight.Bold,
            )
          },
          navigationIcon = {
            IconButton(
              onClick = { if (step > 1) step-- else onBack() },
              modifier = Modifier.testTag("create_case_back"),
            ) {
              Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "رجوع")
            }
          },
          colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
          ),
        )
        MinimalProgressBar(
          progress = step / 3f,
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        )
        Spacer(Modifier.height(6.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
      }
    },
  ) { innerPadding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .padding(innerPadding),
    ) {
      when (step) {
        1 -> {
          LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            item {
              DiwanCard {
                Text(
                  "بيانات الدية الأساسية",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                  "أدخل اسم الدية والمبلغ المستهدف، ثم ستنتقل إلى مرحلة تحديد المشمولين ومراجعتهم قبل الاعتماد.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                  value = title,
                  onValueChange = { title = it },
                  label = { Text("اسم الدية أو القضية *") },
                  modifier = Modifier.fillMaxWidth().testTag("case_title_input"),
                  singleLine = true,
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                  value = targetAmountText,
                  onValueChange = { targetAmountText = it.filter { ch -> ch.isDigit() } },
                  label = { Text("المبلغ الإجمالي المستهدف (د.ع) *") },
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                  supportingText = {
                    if (targetAmount > 0L) Text(ClanFormatters.formatIqd(targetAmount))
                  },
                  modifier = Modifier.fillMaxWidth().testTag("case_target_input"),
                  singleLine = true,
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                  value = description,
                  onValueChange = { description = it },
                  label = { Text("وصف القضية (اختياري)") },
                  modifier = Modifier.fillMaxWidth(),
                  minLines = 3,
                )
              }
            }
          }
          Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
          ) {
            Button(
              onClick = { step = 2 },
              enabled = title.trim().length >= 2 && targetAmount > 0L,
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.fillMaxWidth().height(50.dp).testTag("case_step1_next"),
            ) {
              Text("التالي: تحديد المشمولين")
            }
          }
        }

        2 -> {
          ParticipantSelectorPanel(
            eligibleMembers = activeMembers,
            branches = activeBranches,
            families = activeFamilies,
            branchesById = data.branchesById,
            familiesById = data.familiesById,
            selection = selection,
            onSelectionChange = { selection = it },
            modifier = Modifier.weight(1f),
          )

          Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            OutlinedButton(
              onClick = { step = 1 },
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.weight(1f).height(50.dp),
            ) {
              Text("رجوع")
            }
            Button(
              onClick = {
                if (autoPerHeadMode) {
                  applyPerHeadCalculation(resolvedMembers)
                } else {
                  resolvedMembers.forEach { m ->
                    if (!shareInputs.containsKey(m.id)) shareInputs[m.id] = "0"
                  }
                }
                step = 3
              },
              enabled = resolvedMembers.isNotEmpty(),
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.weight(2f).height(50.dp).testTag("case_step2_next"),
            ) {
              Text("التالي: الحاسبة (${resolvedMembers.size})")
            }
          }
        }

        3 -> {
          val selectionSummaryText = remember(selection, branchNamesById, familyNamesById) {
            selection.activeMethodsSummary(branchNamesById, familyNamesById)
          }

          Column(modifier = Modifier.weight(1f)) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(16.dp),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(12.dp))
                  .background(if (sharesMatchTarget) StatusPaidBg else StatusPartialBg)
                  .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  imageVector = if (sharesMatchTarget) Icons.Outlined.CheckCircle else Icons.Outlined.WarningAmber,
                  contentDescription = null,
                  tint = if (sharesMatchTarget) StatusPaidText else StatusPartialText,
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    "المستهدف: ${ClanFormatters.formatIqd(targetAmount)} | مجموع الحصص: ${ClanFormatters.formatIqd(totalSharesAmount)}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (sharesMatchTarget) StatusPaidText else StatusPartialText,
                  )
                  if (!sharesMatchTarget) {
                    val diff = targetAmount - totalSharesAmount
                    Text(
                      text = if (diff > 0) {
                        "تنبيه: مجموع الحصص أقل من المستهدف بمقدار ${ClanFormatters.formatIqd(diff)}."
                      } else {
                        "تنبيه: مجموع الحصص يتجاوز المستهدف بمقدار ${ClanFormatters.formatIqd(-diff)}."
                      },
                      style = MaterialTheme.typography.bodySmall,
                      color = StatusPartialText,
                    )
                  }
                }
              }

              Spacer(Modifier.height(10.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                OutlinedTextField(
                  value = uniformAmountText,
                  onValueChange = { uniformAmountText = it.filter { ch -> ch.isDigit() } },
                  label = { Text("تعديل يدوي موحد (د.ع)") },
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                  singleLine = true,
                  modifier = Modifier.weight(1f).testTag("uniform_share_input"),
                )
                OutlinedButton(
                  onClick = {
                    val amt = uniformAmountText.toLongOrNull() ?: 0L
                    autoPerHeadMode = false
                    splitRemainderNote = null
                    resolvedMembers.forEach { m -> shareInputs[m.id] = amt.toString() }
                  },
                  shape = RoundedCornerShape(10.dp),
                  modifier = Modifier.testTag("apply_uniform_share_button"),
                ) {
                  Text("تطبيق")
                }
                if (resolvedMembers.isNotEmpty() && targetAmount > 0L) {
                  OutlinedButton(
                    onClick = {
                      autoPerHeadMode = true
                      applyPerHeadCalculation(resolvedMembers)
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("split_equal_share_button"),
                  ) {
                    Text("على الرؤوس")
                  }
                }
              }
              if (splitRemainderNote != null) {
                Spacer(Modifier.height(6.dp))
                Text(
                  text = splitRemainderNote!!,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            LazyColumn(
              modifier = Modifier.weight(1f),
              contentPadding = PaddingValues(16.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              item {
                val basePerHead = if (resolvedMembers.isNotEmpty()) targetAmount / resolvedMembers.size.toLong() else 0L
                val familyCountCovered = resolvedMembers.map { it.familyId }.distinct().size
                DiwanCard(contentPadding = 12.dp, modifier = Modifier.testTag("per_head_summary_card")) {
                  KeyValueRow("القضية", title)
                  KeyValueRow("المبلغ الإجمالي", ClanFormatters.formatIqd(targetAmount))
                  KeyValueRow("عدد الرؤوس المشمولة", "${resolvedMembers.size} رأس")
                  KeyValueRow(
                    "حصة الفرد (على رأس الفرد)",
                    ClanFormatters.formatIqd(basePerHead),
                    valueColor = StatusPaidText,
                  )
                  KeyValueRow("نطاق التحديد", "$selectionSummaryText ($familyCountCovered عائلة)", showDivider = false)
                  Spacer(Modifier.height(4.dp))
                  Text(
                    "الاحتساب يتم على عدد الأفراد المشمولين فقط دون تأثر بعدد العوائل أو الأفخاذ.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
              items(resolvedMembers, key = { it.id }) { m ->
                val br = branchNamesById[m.branchId] ?: ""
                val fam = familyNamesById[m.familyId] ?: ""
                val shareVal = shareInputs[m.id] ?: "0"
                DiwanCard(contentPadding = 14.dp) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(m.fullLineageName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                      Text("$br • $fam", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(
                      onClick = {
                        val updatedSelection = selection.copy(
                          selectedIndividualIds = selection.selectedIndividualIds - m.id,
                          manuallyExcludedIds = selection.manuallyExcludedIds + m.id,
                        )
                        selection = updatedSelection
                        shareInputs.remove(m.id)
                        if (autoPerHeadMode) {
                          applyPerHeadCalculation(updatedSelection.resolveIncludedMembers(activeMembers))
                        }
                      },
                    ) {
                      Icon(Icons.Outlined.DeleteOutline, contentDescription = "استبعاد من الدية")
                    }
                  }
                  Spacer(Modifier.height(8.dp))
                  OutlinedTextField(
                    value = shareVal,
                    onValueChange = {
                      autoPerHeadMode = false
                      splitRemainderNote = null
                      shareInputs[m.id] = it.filter { ch -> ch.isDigit() }
                    },
                    label = { Text("حصة الفرد (د.ع)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("share_input_${m.id}"),
                  )
                }
              }
            }
          }

          fun submitCase() {
            val drafts = resolvedMembers.map { m ->
              val share = (shareInputs[m.id] ?: "0").filter { it.isDigit() }.toLongOrNull() ?: 0L
              DiwanRepository.MemberShareDraft(
                member = m,
                branchName = branchNamesById[m.branchId] ?: "فخذ",
                familyName = familyNamesById[m.familyId] ?: "عائلة",
                shareAmount = share,
              )
            }
            val excludedNames = selection.manuallyExcludedIds.mapNotNull { id ->
              activeMembers.firstOrNull { it.id == id }?.fullLineageName
            }
            val excludedSummaryText = if (selection.manuallyExcludedIds.isEmpty()) null else {
              val preview = excludedNames.take(3).joinToString("، ")
              if (preview.isNotEmpty()) "${selection.manuallyExcludedIds.size} مستبعد ($preview)"
              else "${selection.manuallyExcludedIds.size} مستبعد"
            }
            viewModel.createDiyahCase(
              data = data,
              title = title,
              description = description.ifBlank { null },
              targetAmount = targetAmount,
              shares = drafts,
              selectionSummary = selectionSummaryText,
              excludedSummary = excludedSummaryText,
              onCreated = onCaseCreated,
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            OutlinedButton(
              onClick = { step = 2 },
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.weight(1f).height(50.dp),
            ) {
              Text("رجوع")
            }
            Button(
              onClick = {
                if (sharesMatchTarget) submitCase() else showMismatchConfirm = true
              },
              enabled = !isBusy && resolvedMembers.isNotEmpty(),
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.weight(2f).height(50.dp).testTag("case_submit_button"),
            ) {
              Text(if (isBusy) "جاري الاعتماد..." else "اعتماد الدية وحفظها")
            }
          }

          if (showMismatchConfirm) {
            ConfirmSensitiveDialog(
              title = "اختلاف إجمالي الحصص عن المستهدف",
              message = "المبلغ المستهدف هو ${ClanFormatters.formatIqd(targetAmount)} بينما مجموع الحصص المدخلة هو ${ClanFormatters.formatIqd(totalSharesAmount)}. لن يغيّر النظام أي مبلغ تلقائياً؛ هل تريد اعتماد الدية بهذه القيم؟",
              confirmLabel = "اعتماد كما هي",
              onConfirm = { submitCase() },
              onDismiss = { showMismatchConfirm = false },
            )
          }
        }
      }
    }
  }
}
