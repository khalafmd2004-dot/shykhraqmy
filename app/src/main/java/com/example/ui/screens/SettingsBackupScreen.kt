package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.RestorePage
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.BackupPreview
import com.example.model.AppRelease
import com.example.ui.components.ConfirmSensitiveDialog
import com.example.ui.components.DiwanCard
import com.example.ui.components.KeyValueRow
import com.example.ui.theme.StatusUnpaidText
import com.example.util.ExportUtils
import com.example.viewmodel.DiwanViewModel
import com.example.viewmodel.DiwanWorkspaceData

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsBackupScreen(
  data: DiwanWorkspaceData,
  viewModel: DiwanViewModel,
  isBusy: Boolean,
  latestRemoteRelease: AppRelease? = null,
  isCheckingUpdates: Boolean = false,
  onCheckForUpdates: (() -> Unit)? = null,
  onBack: () -> Unit,
  onShowMessage: (String) -> Unit,
) {
  val context = LocalContext.current
  val isSheikh = data.profile?.isSheikhRole == true

  var ageThresholdText by remember(data.settings.adultAgeThreshold) {
    mutableStateOf(data.settings.adultAgeThreshold.toString())
  }
  var retentionDaysText by remember(data.settings.retentionPolicyDays) {
    mutableStateOf(data.settings.retentionPolicyDays.toString())
  }
  var privacyText by remember(data.settings.privacyPolicyText) {
    mutableStateOf(data.settings.privacyPolicyText)
  }

  var tribeNameText by remember(data.tribe?.name) {
    mutableStateOf(data.tribe?.name.orEmpty())
  }
  var tribeDescriptionText by remember(data.tribe?.description) {
    mutableStateOf(data.tribe?.description.orEmpty())
  }

  var pendingBackupPreview by remember { mutableStateOf<BackupPreview?>(null) }
  var showClearDemoConfirm by remember { mutableStateOf(false) }
  var showSeedDemoConfirm by remember { mutableStateOf(false) }

  val backupCreator = rememberLauncherForActivityResult(
    ActivityResultContracts.CreateDocument("application/json")
  ) { uri ->
    if (uri != null) {
      runCatching {
        val json = ExportUtils.buildFullBackupJson(
          branches = data.branches,
          families = data.families,
          members = data.members,
          cases = data.cases,
          caseMembers = data.caseMembers,
          payments = data.payments,
          tribe = data.tribe,
          settings = data.settings,
          auditLogs = data.auditLogs,
        )
        val out = context.contentResolver.openOutputStream(uri)
          ?: error("تعذر فتح مسار الحفظ المختار")
        out.use { it.write(json.toByteArray(Charsets.UTF_8)) }
      }.onSuccess {
        onShowMessage("تم تصدير النسخة الاحتياطية الكاملة (v2) بنجاح")
      }.onFailure { err ->
        onShowMessage("تعذر تصدير النسخة الاحتياطية: ${err.localizedMessage ?: "خطأ غير متوقع"}")
      }
    }
  }

  val backupPicker = rememberLauncherForActivityResult(
    ActivityResultContracts.OpenDocument()
  ) { uri ->
    if (uri != null) {
      runCatching {
        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
      }.onSuccess { content ->
        if (content.isNullOrBlank()) {
          onShowMessage("الملف المختار فارغ.")
        } else {
          viewModel.parseBackupPreview(content)
            .onSuccess { pendingBackupPreview = it }
            .onFailure { onShowMessage(it.message ?: "ملف غير صالح.") }
        }
      }.onFailure { err ->
        onShowMessage("تعذر قراءة الملف المختار: ${err.localizedMessage ?: "خطأ غير متوقع"}")
      }
    }
  }

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    topBar = {
      Column(modifier = Modifier.background(MaterialTheme.colorScheme.surface)) {
        TopAppBar(
          title = { Text("الإعدادات والنسخ الاحتياطي", fontWeight = FontWeight.Bold) },
          navigationIcon = {
            IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back")) {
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
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .padding(innerPadding),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      if (isSheikh && data.tribe != null) {
        item {
          DiwanCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Outlined.AccountBalance, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
              Spacer(Modifier.width(8.dp))
              Text("هوية العشيرة والديوان", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
              value = tribeNameText,
              onValueChange = { tribeNameText = it },
              label = { Text("اسم العشيرة أو الديوان *") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("settings_tribe_name"),
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
              value = tribeDescriptionText,
              onValueChange = { tribeDescriptionText = it },
              label = { Text("وصف تعريفي (اختياري)") },
              minLines = 2,
              modifier = Modifier.fillMaxWidth().testTag("settings_tribe_description"),
            )
            Spacer(Modifier.height(12.dp))
            Button(
              onClick = {
                viewModel.updateTribeProfile(
                  data = data,
                  newName = tribeNameText,
                  newDescription = tribeDescriptionText.trim().ifBlank { null },
                )
              },
              enabled = !isBusy && tribeNameText.trim().length >= 2,
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.fillMaxWidth().testTag("settings_save_tribe_button"),
            ) {
              Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("حفظ اسم ووصف العشيرة")
            }
          }
        }
      }

      item {
        DiwanCard {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(8.dp))
            Text("إعدادات التصنيف العمري والخصوصية", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          }
          Spacer(Modifier.height(10.dp))
          OutlinedTextField(
            value = ageThresholdText,
            onValueChange = { if (it.length <= 2) ageThresholdText = it.filter(Char::isDigit) },
            label = { Text("سن البلوغ المعتمد (بين 10 و 30 سنة)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            enabled = isSheikh,
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("settings_age_threshold"),
          )
          Spacer(Modifier.height(6.dp))
          Text(
            "ملاحظة: يُستخدم سن البلوغ للتصنيف الإحصائي والفرز فقط، ولا يفرض التزاماً مالياً تلقائياً في الديات.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(Modifier.height(10.dp))
          OutlinedTextField(
            value = retentionDaysText,
            onValueChange = { if (it.length <= 5) retentionDaysText = it.filter(Char::isDigit) },
            label = { Text("مدة الاحتفاظ بالبيانات (بالأيام)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            enabled = isSheikh,
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          Spacer(Modifier.height(10.dp))
          OutlinedTextField(
            value = privacyText,
            onValueChange = { privacyText = it },
            label = { Text("سياسة الخصوصية وحماية البيانات") },
            enabled = isSheikh,
            minLines = 3,
            modifier = Modifier.fillMaxWidth(),
          )
          if (isSheikh) {
            Spacer(Modifier.height(12.dp))
            Button(
              onClick = {
                val threshold = ageThresholdText.toLongOrNull()?.coerceIn(10L, 30L) ?: 18L
                val retention = retentionDaysText.toLongOrNull()?.coerceIn(30L, 3650L) ?: 1825L
                viewModel.updateSettings(data, threshold, privacyText.trim(), retention)
              },
              enabled = !isBusy,
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.fillMaxWidth().testTag("settings_save_button"),
            ) {
              Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("حفظ الإعدادات")
            }
          }
        }
      }

      item {
        DiwanCard {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Backup, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(8.dp))
            Text("النسخ الاحتياطي اليدوي والاستعادة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          }
          Spacer(Modifier.height(6.dp))
          Text(
            "يمكنك تصدير نسخة احتياطية كاملة بصيغة JSON تشمل الأفخاذ والعوائل والأفراد والديات والمدفوعات وحفظها محلياً أو سحابياً مجاناً.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(Modifier.height(12.dp))
          Button(
            onClick = { backupCreator.launch("alsheikh_backup_${System.currentTimeMillis()}.json") },
            enabled = !isBusy,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth().testTag("export_backup_button"),
          ) {
            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("تصدير نسخة احتياطية كاملة (JSON)")
          }
          if (isSheikh) {
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
              onClick = { backupPicker.launch(arrayOf("application/json", "text/plain")) },
              enabled = !isBusy,
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.fillMaxWidth().testTag("restore_backup_button"),
            ) {
              Icon(Icons.Outlined.RestorePage, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("استعادة من ملف نسخة احتياطية")
            }
          }
        }
      }

      item {
        val currentCode = BuildConfig.VERSION_CODE.toLong()
        val hasNewer = latestRemoteRelease != null && latestRemoteRelease.isNewerThan(currentCode)
        DiwanCard {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.SystemUpdate, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(8.dp))
            Text("إصدار التطبيق والتحديثات", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          }
          Spacer(Modifier.height(8.dp))
          KeyValueRow(
            label = "الإصدار الحالي",
            value = "v${BuildConfig.VERSION_NAME} (رقم ${BuildConfig.VERSION_CODE})",
          )
          KeyValueRow(
            label = "حالة التحديث",
            value = if (hasNewer) {
              "يتوفر إصدار أحدث: v${latestRemoteRelease?.latestVersionName}"
            } else {
              "التطبيق محدّث"
            },
            showDivider = false,
          )
          if (onCheckForUpdates != null) {
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
              onClick = onCheckForUpdates,
              enabled = !isCheckingUpdates && !isBusy,
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_check_updates_button"),
            ) {
              Icon(Icons.Outlined.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text(if (isCheckingUpdates) "جاري التحقق من التحديثات..." else "التحقق من وجود تحديثات")
            }
          }
        }
      }

      if (isSheikh) {
        item {
          DiwanCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Outlined.Science, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
              Spacer(Modifier.width(8.dp))
              Text("بيانات الاختبار التجريبية", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(6.dp))
            Text(
              "تتيح تجربة النظام بـ 3 أفخاذ و5 عوائل و20 فرداً و3 ديات وهمية مع إمكانية حذفها بالكامل بنقرة واحدة.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            OutlinedButton(
              onClick = { showSeedDemoConfirm = true },
              enabled = !isBusy,
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.fillMaxWidth().testTag("seed_demo_button"),
            ) {
              Icon(Icons.Outlined.Science, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("تحميل بيانات تجريبية للاختبار")
            }
            if (data.hasDemoData) {
              Spacer(Modifier.height(8.dp))
              Button(
                onClick = { showClearDemoConfirm = true },
                enabled = !isBusy,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = StatusUnpaidText, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth().testTag("clear_demo_button"),
              ) {
                Icon(Icons.Outlined.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("حذف جميع البيانات التجريبية")
              }
            }
          }
        }
      }
    }
  }

  pendingBackupPreview?.let { preview ->
    val extraDetails = buildList {
      add("الإصدار: v${preview.schemaVersion}")
      add("${preview.branchesCount} فخذ، ${preview.familiesCount} عائلة، ${preview.membersCount} فرد")
      add("${preview.casesCount} دية، ${preview.caseMembersCount} حصة، ${preview.paymentsCount} دفعة")
      if (preview.auditLogsCount > 0) add("${preview.auditLogsCount} سجل تدقيق محفوظ في النسخة")
      if (preview.includesTribeProfile || preview.includesSettings) {
        add("تشمل بيانات العشيرة والإعدادات")
      }
      if (preview.integrityWarnings.isNotEmpty()) {
        add("تحذير سلامة: ${preview.integrityWarnings.joinToString(" | ")}")
      }
      add("ستبقى سجلات التدقيق والمدفوعات الحالية محفوظة دون حذف.")
    }.joinToString("\n")
    ConfirmSensitiveDialog(
      title = "تأكيد استعادة النسخة الاحتياطية",
      message = extraDetails,
      confirmLabel = "تحقق واستعادة",
      onConfirm = { viewModel.restoreBackup(data, preview.rawJson) },
      onDismiss = { pendingBackupPreview = null },
    )
  }

  if (showSeedDemoConfirm) {
    ConfirmSensitiveDialog(
      title = "تحميل بيانات تجريبية",
      message = "سيتم إضافة 3 أفخاذ، 5 عوائل، 20 فرداً، و3 قضايا دية تجريبية يمكن حذفها لاحقاً بسهولة.",
      confirmLabel = "تحميل",
      onConfirm = { viewModel.seedDemoData(data) },
      onDismiss = { showSeedDemoConfirm = false },
    )
  }

  if (showClearDemoConfirm) {
    ConfirmSensitiveDialog(
      title = "حذف البيانات التجريبية",
      message = "هل أنت متأكد من حذف جميع السجلات التجريبية؟ لن تتأثر السجلات الحقيقية المضافة يدوياً.",
      confirmLabel = "حذف التجريبية",
      isDestructive = true,
      onConfirm = { viewModel.clearDemoData(data) },
      onDismiss = { showClearDemoConfirm = false },
    )
  }
}
