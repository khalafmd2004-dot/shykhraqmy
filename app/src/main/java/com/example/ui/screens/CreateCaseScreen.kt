package com.example.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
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
import com.example.ui.components.MinimalProgressBar
import com.example.ui.components.MinimalSearchField
import com.example.ui.theme.StatusPaidBg
import com.example.ui.theme.StatusPaidText
import com.example.ui.theme.StatusPartialBg
import com.example.ui.theme.StatusPartialText
import com.example.util.ClanFormatters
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
  var memberSearch by remember { mutableStateOf("") }
  var filterBranchId by remember { mutableStateOf<String?>(null) }
  var uniformAmountText by remember { mutableStateOf("") }
  var showMismatchConfirm by remember { mutableStateOf(false) }

  val selectedShares = remember { mutableStateMapOf<String, String>() }

  val activeMembers = remember(data.members) {
    data.members.filter { it.status == MemberStatus.ACTIVE.name }.sortedBy { it.fullName }
  }

  val targetAmount = targetAmountText.filter { it.isDigit() }.toLongOrNull() ?: 0L
  val totalSharesAmount = selectedShares.values.sumOf { it.filter { ch -> ch.isDigit() }.toLongOrNull() ?: 0L }
  val sharesMatchTarget = targetAmount > 0L && totalSharesAmount == targetAmount

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    topBar = {
      Column(modifier = Modifier.background(MaterialTheme.colorScheme.surface)) {
        TopAppBar(
          title = { Text("إنشاء قضية دية جديدة ($step/3)", fontWeight = FontWeight.Bold) },
          navigationIcon = {
            IconButton(onClick = { if (step > 1) step-- else onBack() }) {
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
                Text("الخطوة 1: بيانات القضية الأساسية", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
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
              Text("التالي: اختيار الأفراد المشمولين")
            }
          }
        }

        2 -> {
          val normQ = ClanFormatters.normalizeArabic(memberSearch)
          val filtered = remember(activeMembers, filterBranchId, normQ, memberSearch) {
            activeMembers.filter { m ->
              (filterBranchId == null || m.branchId == filterBranchId) &&
                (normQ.isBlank() ||
                  ClanFormatters.normalizeArabic(m.fullLineageName).contains(normQ) ||
                  m.membershipNumber.lowercase().contains(memberSearch.trim().lowercase()))
            }
          }

          Column(modifier = Modifier.weight(1f)) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(16.dp),
            ) {
              Text(
                "الخطوة 2: اختيار المشمولين (${selectedShares.size} محدد)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
              Spacer(Modifier.height(4.dp))
              Text(
                "حدد الأفراد يدوياً أو أضف فخذاً أو عائلة كاملة ثم راجع القائمة قبل الاعتماد.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Spacer(Modifier.height(10.dp))
              MinimalSearchField(
                value = memberSearch,
                onValueChange = { memberSearch = it },
                placeholder = "ابحث بالاسم أو رقم العضوية...",
              )
              Spacer(Modifier.height(8.dp))
              Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                MinimalFilterChip(
                  selected = filterBranchId == null,
                  onClick = { filterBranchId = null },
                  label = "كل الأفخاذ",
                )
                data.branches.forEach { br ->
                  MinimalFilterChip(
                    selected = filterBranchId == br.id,
                    onClick = { filterBranchId = if (filterBranchId == br.id) null else br.id },
                    label = br.name,
                  )
                }
              }
              Spacer(Modifier.height(8.dp))
              Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                if (filterBranchId != null) {
                  OutlinedButton(
                    onClick = {
                      activeMembers.filter { it.branchId == filterBranchId }.forEach { m ->
                        if (!selectedShares.containsKey(m.id)) selectedShares[m.id] = "0"
                      }
                    },
                    shape = RoundedCornerShape(10.dp),
                  ) {
                    Text("تحديد جميع أفراد هذا الفخذ")
                  }
                  data.families.filter { it.branchId == filterBranchId }.forEach { fam ->
                    OutlinedButton(
                      onClick = {
                        activeMembers.filter { it.familyId == fam.id }.forEach { m ->
                          if (!selectedShares.containsKey(m.id)) selectedShares[m.id] = "0"
                        }
                      },
                      shape = RoundedCornerShape(10.dp),
                    ) {
                      Text("+ ${fam.name}")
                    }
                  }
                }
                if (selectedShares.isNotEmpty()) {
                  OutlinedButton(
                    onClick = { selectedShares.clear() },
                    shape = RoundedCornerShape(10.dp),
                  ) {
                    Text("إلغاء تحديد الكل")
                  }
                }
              }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            LazyColumn(
              modifier = Modifier.weight(1f),
              contentPadding = PaddingValues(16.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              items(filtered, key = { it.id }) { m ->
                val checked = selectedShares.containsKey(m.id)
                val br = data.branchesById[m.branchId]?.name ?: ""
                val fam = data.familiesById[m.familyId]?.name ?: ""
                DiwanCard(
                  onClick = {
                    if (checked) selectedShares.remove(m.id) else selectedShares[m.id] = "0"
                  },
                  contentPadding = 12.dp,
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Checkbox(
                      checked = checked,
                      onCheckedChange = { isChecked ->
                        if (isChecked) selectedShares[m.id] = "0" else selectedShares.remove(m.id)
                      },
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                      Text(m.fullLineageName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                      Text("$br • $fam • ${m.membershipNumber}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                  }
                }
              }
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            OutlinedButton(
              onClick = { step = 1 },
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.weight(1f).height(50.dp),
            ) {
              Text("السابق")
            }
            Button(
              onClick = { step = 3 },
              enabled = selectedShares.isNotEmpty(),
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.weight(2f).height(50.dp).testTag("case_step2_next"),
            ) {
              Text("التالي: تحديد الحصص (${selectedShares.size})")
            }
          }
        }

        3 -> {
          val selectedMemberList = activeMembers.filter { selectedShares.containsKey(it.id) }

          Column(modifier = Modifier.weight(1f)) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(16.dp),
            ) {
              Text(
                "الخطوة 3: تحديد حصة كل فرد ومراجعة الإجمالي",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
              Spacer(Modifier.height(10.dp))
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
                        "تنبيه: مجموع الحصص أقل من المبلغ المستهدف بمقدار ${ClanFormatters.formatIqd(diff)}."
                      } else {
                        "تنبيه: مجموع الحصص يتجاوز المبلغ المستهدف بمقدار ${ClanFormatters.formatIqd(-diff)}."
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
                  label = { Text("تعيين حصة موحدة (اختياري)") },
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                  singleLine = true,
                  modifier = Modifier.weight(1f),
                )
                OutlinedButton(
                  onClick = {
                    val amt = uniformAmountText.toLongOrNull() ?: 0L
                    selectedShares.keys.toList().forEach { id ->
                      selectedShares[id] = amt.toString()
                    }
                  },
                  shape = RoundedCornerShape(10.dp),
                ) {
                  Text("تطبيق")
                }
              }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            LazyColumn(
              modifier = Modifier.weight(1f),
              contentPadding = PaddingValues(16.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              items(selectedMemberList, key = { it.id }) { m ->
                val br = data.branchesById[m.branchId]?.name ?: ""
                val fam = data.familiesById[m.familyId]?.name ?: ""
                val shareVal = selectedShares[m.id] ?: "0"
                DiwanCard(contentPadding = 14.dp) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(m.fullLineageName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                      Text("$br • $fam", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { selectedShares.remove(m.id) }) {
                      Icon(Icons.Outlined.DeleteOutline, contentDescription = "إزالة من القائمة")
                    }
                  }
                  Spacer(Modifier.height(8.dp))
                  OutlinedTextField(
                    value = shareVal,
                    onValueChange = { selectedShares[m.id] = it.filter { ch -> ch.isDigit() } },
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
            val drafts = selectedMemberList.map { m ->
              val share = (selectedShares[m.id] ?: "0").toLongOrNull() ?: 0L
              DiwanRepository.MemberShareDraft(
                member = m,
                branchName = data.branchesById[m.branchId]?.name ?: "فخذ",
                familyName = data.familiesById[m.familyId]?.name ?: "عائلة",
                shareAmount = share,
              )
            }
            viewModel.createDiyahCase(
              data = data,
              title = title,
              description = description.ifBlank { null },
              targetAmount = targetAmount,
              shares = drafts,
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
              Text("السابق")
            }
            Button(
              onClick = {
                if (sharesMatchTarget) submitCase() else showMismatchConfirm = true
              },
              enabled = !isBusy && selectedMemberList.isNotEmpty(),
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.weight(2f).height(50.dp).testTag("case_submit_button"),
            ) {
              Text(if (isBusy) "جاري الاعتماد..." else "اعتماد الدية وحفظها")
            }
          }

          if (showMismatchConfirm) {
            ConfirmSensitiveDialog(
              title = "مجموع الحصص يختلف عن المبلغ المستهدف",
              message = "المبلغ المستهدف هو ${ClanFormatters.formatIqd(targetAmount)} بينما مجموع الحصص المدخلة هو ${ClanFormatters.formatIqd(totalSharesAmount)}. لن يقوم النظام بتعديل أي قيمة تلقائياً؛ هل تريد اعتماد الدية كما هي؟",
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
