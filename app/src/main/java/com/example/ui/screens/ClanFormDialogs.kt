package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.model.Branch
import com.example.model.Family
import com.example.model.Member
import com.example.ui.components.AlSheikhMotion
import com.example.ui.components.DiwanTonalWell
import com.example.ui.components.ExpandableSection
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonTone
import com.example.ui.components.GlassDialog
import com.example.ui.components.GlassInputField
import com.example.ui.theme.LocalLiquidGlassPalette
import com.example.util.ClanFormatters
import com.example.viewmodel.DiwanWorkspaceData

@Composable
fun BranchFormDialog(
  initial: Branch?,
  isBusy: Boolean = false,
  onDismiss: () -> Unit,
  onSave: (String, String?) -> Unit,
) {
  var name by remember { mutableStateOf(initial?.name ?: "") }
  var notes by remember { mutableStateOf(initial?.notes ?: "") }
  var showExtras by remember { mutableStateOf(!initial?.notes.isNullOrBlank()) }

  GlassDialog(
    onDismissRequest = onDismiss,
    title = if (initial == null) "إضافة فخذ جديد" else "تعديل بيانات الفخذ",
    confirmButton = {
      GlassButton(
        onClick = { onSave(name, notes.ifBlank { null }) },
        enabled = !isBusy && name.trim().isNotEmpty(),
        modifier = Modifier.testTag("branch_save_button"),
      ) {
        Text("حفظ")
      }
    },
    dismissButton = {
      GlassButton(onClick = onDismiss, tone = GlassButtonTone.TONAL) {
        Text("إلغاء")
      }
    },
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
      GlassInputField(
        value = name,
        onValueChange = { name = it },
        label = "اسم الفخذ *",
        singleLine = true,
        modifier = Modifier.testTag("branch_name_input"),
      )
      if (!showExtras) {
        TextButton(onClick = { showExtras = true }) {
          Text("+ إضافة ملاحظات (اختياري)")
        }
      }
      ExpandableSection(expanded = showExtras) {
        GlassInputField(
          value = notes,
          onValueChange = { notes = it },
          label = "ملاحظات (اختياري)",
          singleLine = false,
          maxLines = 4,
        )
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FamilyFormDialog(
  branches: List<Branch>,
  initial: Family?,
  defaultBranchId: String?,
  isBusy: Boolean = false,
  onDismiss: () -> Unit,
  onSave: (Branch, String, String?, String?) -> Unit,
) {
  val glass = LocalLiquidGlassPalette.current
  val selectableBranches = remember(branches, initial) {
    branches.filter { !it.archived || it.id == initial?.branchId }
  }
  var selectedBranch by remember(selectableBranches) {
    mutableStateOf(
      selectableBranches.firstOrNull { it.id == (initial?.branchId ?: defaultBranchId) }
        ?: selectableBranches.firstOrNull()
    )
  }
  var branchExpanded by remember { mutableStateOf(false) }
  var name by remember { mutableStateOf(initial?.name ?: "") }
  var phone by remember { mutableStateOf(initial?.headPhone ?: "") }
  var notes by remember { mutableStateOf(initial?.notes ?: "") }
  var showExtras by remember {
    mutableStateOf(!initial?.headPhone.isNullOrBlank() || !initial?.notes.isNullOrBlank())
  }

  GlassDialog(
    onDismissRequest = onDismiss,
    title = if (initial == null) "إضافة عائلة جديدة" else "تعديل بيانات العائلة",
    confirmButton = {
      GlassButton(
        onClick = {
          selectedBranch?.let { b ->
            onSave(b, name, phone.ifBlank { null }, notes.ifBlank { null })
          }
        },
        enabled = !isBusy && selectedBranch != null && name.trim().isNotEmpty(),
        modifier = Modifier.testTag("family_save_button"),
      ) {
        Text("حفظ")
      }
    },
    dismissButton = {
      GlassButton(onClick = onDismiss, tone = GlassButtonTone.TONAL) {
        Text("إلغاء")
      }
    },
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
      ExposedDropdownMenuBox(
        expanded = branchExpanded,
        onExpandedChange = { branchExpanded = !branchExpanded },
      ) {
        GlassInputField(
          value = selectedBranch?.name ?: "اختر الفخذ *",
          onValueChange = {},
          readOnly = true,
          label = "الفخذ التابع *",
          trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = branchExpanded) },
          modifier = Modifier.menuAnchor(),
        )
        ExposedDropdownMenu(
          expanded = branchExpanded,
          onDismissRequest = { branchExpanded = false },
          modifier = Modifier.background(glass.glassElevated),
        ) {
          selectableBranches.forEach { b ->
            DropdownMenuItem(
              text = { Text(if (b.archived) "${b.name} (مؤرشف)" else b.name) },
              onClick = {
                selectedBranch = b
                branchExpanded = false
              },
            )
          }
        }
      }
      GlassInputField(
        value = name,
        onValueChange = { name = it },
        label = "اسم العائلة *",
        singleLine = true,
        modifier = Modifier.testTag("family_name_input"),
      )
      if (!showExtras) {
        TextButton(onClick = { showExtras = true }) {
          Text("+ تفاصيل إضافية (الهاتف والملاحظات)")
        }
      }
      ExpandableSection(expanded = showExtras) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          GlassInputField(
            value = phone,
            onValueChange = { phone = it },
            label = "هاتف رب العائلة (اختياري)",
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
          )
          GlassInputField(
            value = notes,
            onValueChange = { notes = it },
            label = "ملاحظات (اختياري)",
            singleLine = false,
            maxLines = 4,
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemberFormDialog(
  data: DiwanWorkspaceData,
  initial: Member?,
  defaultBranchId: String?,
  defaultFamilyId: String?,
  isBusy: Boolean = false,
  onDismiss: () -> Unit,
  onSave: (String, Long, String, String?, String, String, String?, Boolean) -> Unit,
) {
  val glass = LocalLiquidGlassPalette.current
  var fullName by remember(initial?.id) { mutableStateOf(initial?.fullLineageName ?: "") }
  var birthDateUnknown by remember(initial?.id) {
    mutableStateOf(initial != null && !ClanFormatters.hasKnownBirthDate(initial.birthDateMillis))
  }
  var birthText by remember(initial?.id) {
    mutableStateOf(
      if (initial != null && ClanFormatters.hasKnownBirthDate(initial.birthDateMillis)) {
        val cal = java.util.Calendar.getInstance().apply { timeInMillis = initial.birthDateMillis }
        cal.get(java.util.Calendar.YEAR).toString()
      } else {
        ""
      }
    )
  }
  var phone1 by remember(initial?.id) { mutableStateOf(initial?.primaryPhone ?: "") }
  var phone2 by remember(initial?.id) { mutableStateOf(initial?.secondaryPhone ?: "") }
  var notes by remember(initial?.id) { mutableStateOf(initial?.notes ?: "") }
  var consent by remember(initial?.id) { mutableStateOf(initial?.consentRecorded ?: true) }
  var showExtras by remember(initial?.id) {
    mutableStateOf(!initial?.secondaryPhone.isNullOrBlank() || !initial?.notes.isNullOrBlank())
  }

  val selectableBranches = remember(data.branches, initial?.branchId) {
    data.branches.filter { !it.archived || it.id == initial?.branchId }
  }
  var selectedBranch by remember(selectableBranches) {
    mutableStateOf(
      selectableBranches.firstOrNull { it.id == (initial?.branchId ?: defaultBranchId) }
        ?: selectableBranches.firstOrNull()
    )
  }
  val branchFamilies = remember(selectedBranch, data.families, initial?.familyId) {
    data.families.filter { fam ->
      fam.branchId == selectedBranch?.id && (!fam.archived || fam.id == initial?.familyId)
    }
  }
  var selectedFamily by remember(branchFamilies) {
    mutableStateOf(
      branchFamilies.firstOrNull { it.id == (initial?.familyId ?: defaultFamilyId) }
        ?: branchFamilies.firstOrNull()
    )
  }

  var branchExpanded by remember { mutableStateOf(false) }
  var familyExpanded by remember { mutableStateOf(false) }
  var showBirthDatePicker by remember { mutableStateOf(false) }

  val parsedBirthMillis = if (birthDateUnknown || birthText.isBlank()) {
    null
  } else {
    ClanFormatters.parseBirthYearInput(birthText)
  }
  val computedAge = parsedBirthMillis?.let { ClanFormatters.calculateAgeYears(it) }
  val threshold = ClanFormatters.effectiveAdultAgeThreshold(data.settings.adultAgeThreshold)

  val cleanFullName = remember(fullName) {
    fullName.trim().replace(Regex("\\s+"), " ")
  }
  val duplicateNameMatches = remember(cleanFullName, data.members, initial?.id) {
    if (cleanFullName.length < 2) emptyList()
    else ClanFormatters.findDuplicateMembersByName(cleanFullName, data.members, initial?.id)
  }

  val birthValid = birthDateUnknown || birthText.isBlank() || parsedBirthMillis != null
  val valid = selectedBranch != null &&
    selectedFamily != null &&
    cleanFullName.length in 2..120 &&
    duplicateNameMatches.isEmpty() &&
    birthValid &&
    phone1.trim().length <= 30 &&
    consent

  GlassDialog(
    onDismissRequest = onDismiss,
    title = if (initial == null) "إضافة فرد جديد" else "تعديل بيانات الفرد",
    confirmButton = {
      GlassButton(
        onClick = {
          onSave(
            cleanFullName,
            if (birthDateUnknown || birthText.isBlank()) 0L else parsedBirthMillis ?: 0L,
            phone1.trim(),
            phone2.ifBlank { null },
            selectedBranch!!.id,
            selectedFamily!!.id,
            notes.ifBlank { null },
            consent,
          )
        },
        enabled = !isBusy && valid,
        modifier = Modifier.testTag("member_save_button"),
      ) {
        Text("حفظ")
      }
    },
    dismissButton = {
      GlassButton(onClick = onDismiss, tone = GlassButtonTone.TONAL) {
        Text("إلغاء")
      }
    },
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .weight(1f, fill = false)
        .verticalScroll(rememberScrollState()),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      if (selectableBranches.isEmpty() || (branchFamilies.isEmpty() && selectedBranch == null)) {
        Text(
          text = "يجب وجود فخذ وعائلة نشطة واحدة على الأقل قبل إضافة فرد.",
          color = MaterialTheme.colorScheme.error,
        )
      } else {
        AnimatedVisibility(
          visible = duplicateNameMatches.isNotEmpty(),
          enter = expandVertically(tween(AlSheikhMotion.FAST_MS)) + fadeIn(tween(AlSheikhMotion.FAST_MS)),
          exit = shrinkVertically(tween(AlSheikhMotion.FAST_MS)) + fadeOut(tween(120)),
        ) {
          if (duplicateNameMatches.isNotEmpty()) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.errorContainer)
                .padding(12.dp)
                .testTag("member_duplicate_name_error"),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                Icons.Outlined.WarningAmber,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onErrorContainer,
              )
              Spacer(Modifier.width(8.dp))
              Text(
                text = "لا يمكن الحفظ: هذا الاسم مسجل مسبقاً (${duplicateNameMatches.first().fullLineageName} - ${duplicateNameMatches.first().membershipNumber}).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
              )
            }
          }
        }

        ExposedDropdownMenuBox(
          expanded = branchExpanded,
          onExpandedChange = { branchExpanded = !branchExpanded },
        ) {
          GlassInputField(
            value = selectedBranch?.name ?: "",
            onValueChange = {},
            readOnly = true,
            label = "الفخذ",
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = branchExpanded) },
            modifier = Modifier.menuAnchor(),
          )
          ExposedDropdownMenu(
            expanded = branchExpanded,
            onDismissRequest = { branchExpanded = false },
            modifier = Modifier.background(glass.glassElevated),
          ) {
            selectableBranches.forEach { br ->
              DropdownMenuItem(
                text = { Text(if (br.archived) "${br.name} (مؤرشف)" else br.name) },
                onClick = {
                  selectedBranch = br
                  branchExpanded = false
                },
              )
            }
          }
        }

        ExposedDropdownMenuBox(
          expanded = familyExpanded,
          onExpandedChange = { familyExpanded = !familyExpanded },
        ) {
          GlassInputField(
            value = selectedFamily?.name ?: "اختر العائلة",
            onValueChange = {},
            readOnly = true,
            label = "العائلة",
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = familyExpanded) },
            modifier = Modifier.menuAnchor(),
          )
          ExposedDropdownMenu(
            expanded = familyExpanded,
            onDismissRequest = { familyExpanded = false },
            modifier = Modifier.background(glass.glassElevated),
          ) {
            branchFamilies.forEach { fam ->
              DropdownMenuItem(
                text = { Text(if (fam.archived) "${fam.name} (مؤرشفة)" else fam.name) },
                onClick = {
                  selectedFamily = fam
                  familyExpanded = false
                },
              )
            }
          }
        }

        GlassInputField(
          value = fullName,
          onValueChange = { fullName = it },
          label = "الاسم الكامل *",
          placeholder = "مثال: أحمد جاسم محمد",
          isError = duplicateNameMatches.isNotEmpty(),
          singleLine = true,
          modifier = Modifier.testTag("member_fullname_input"),
        )
        DiwanTonalWell(
          onClick = { birthDateUnknown = !birthDateUnknown },
          contentPadding = 10.dp,
          modifier = Modifier.testTag("member_birthdate_unknown_checkbox"),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Checkbox(checked = birthDateUnknown, onCheckedChange = { birthDateUnknown = it })
            Spacer(Modifier.width(4.dp))
            Text(
              text = "سنة الميلاد غير متوفرة (غير محدد)",
              style = MaterialTheme.typography.bodySmall,
              fontWeight = FontWeight.Medium,
            )
          }
        }
        if (!birthDateUnknown) {
          val currentYear = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
          GlassInputField(
            value = birthText,
            onValueChange = { birthText = it },
            label = "سنة الميلاد (اختياري)",
            placeholder = "مثال: 1990",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            trailingIcon = {
              IconButton(
                onClick = { showBirthDatePicker = true },
                modifier = Modifier.testTag("member_birthdate_picker_button"),
              ) {
                Icon(Icons.Outlined.CalendarMonth, contentDescription = "اختيار سنة الميلاد")
              }
            },
            supportingText = {
              when {
                computedAge != null -> {
                  val cls = if (computedAge >= threshold) "بالغ — مشمول تلقائياً" else "غير بالغ — دون سن البلوغ"
                  Text("العمر: $computedAge سنة ($cls)")
                }
                birthText.isNotBlank() -> {
                  Text("سنة غير صحيحة (أدخل بين 1890 و $currentYear)", color = MaterialTheme.colorScheme.error)
                }
                else -> {
                  Text(
                    "اختياري: أدخل سنة الميلاد (مثال: 1990) أو اختر من القائمة",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            },
            singleLine = true,
            modifier = Modifier.testTag("member_birthdate_input"),
          )
        } else {
          Text(
            text = "سيُحفظ الفرد بتصنيف «غير محدد» ولن يُحسب كبالغ تلقائياً.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        GlassInputField(
          value = phone1,
          onValueChange = { phone1 = it },
          label = "رقم الهاتف الأساسي (اختياري)",
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
          singleLine = true,
          modifier = Modifier.testTag("member_phone_input"),
        )

        if (!showExtras) {
          TextButton(onClick = { showExtras = true }) {
            Text("+ تفاصيل إضافية (هاتف بديل وملاحظات)")
          }
        }
        ExpandableSection(expanded = showExtras) {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            GlassInputField(
              value = phone2,
              onValueChange = { phone2 = it },
              label = "رقم هاتف بديل (اختياري)",
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
              singleLine = true,
            )
            GlassInputField(
              value = notes,
              onValueChange = { notes = it },
              label = "ملاحظات إدارية (اختياري)",
              singleLine = false,
              maxLines = 4,
            )
          }
        }
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable { consent = !consent }
            .padding(vertical = 2.dp),
        ) {
          Checkbox(checked = consent, onCheckedChange = { consent = it })
          Text(
            text = "توثيق الموافقة على حفظ البيانات وفق سياسة الخصوصية",
            style = MaterialTheme.typography.bodySmall,
          )
        }
      }
    }
  }

  if (showBirthDatePicker) {
    val currentYear = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
    val years = (currentYear downTo 1890).toList()
    val currentInputYear = birthText.trim().toIntOrNull()
    GlassDialog(
      onDismissRequest = { showBirthDatePicker = false },
      title = "اختر سنة الميلاد",
      dismissButton = {
        GlassButton(onClick = { showBirthDatePicker = false }, tone = GlassButtonTone.TONAL) {
          Text("إلغاء")
        }
      },
    ) {
      LazyColumn(
        modifier = Modifier
          .heightIn(max = 300.dp)
          .fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        items(years) { year ->
          val isSelected = year == currentInputYear
          val rowBg by animateColorAsState(
            targetValue = if (isSelected) glass.accentSoftBg else glass.glassSubtle,
            animationSpec = tween(AlSheikhMotion.FAST_MS),
            label = "year_bg",
          )
          Surface(
            onClick = {
              birthText = year.toString()
              birthDateUnknown = false
              showBirthDatePicker = false
            },
            shape = RoundedCornerShape(12.dp),
            color = rowBg,
            border = BorderStroke(
              0.75.dp,
              if (isSelected) glass.accentTint.copy(alpha = 0.45f) else glass.glassBorder,
            ),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = year.toString(),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
              color = if (isSelected) glass.accentTint else MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            )
          }
        }
      }
    }
  }
}
