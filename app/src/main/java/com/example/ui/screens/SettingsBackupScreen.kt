package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.RestorePage
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.ui.components.DiwanTonalWell
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonTone
import com.example.ui.components.GlassInputField
import com.example.ui.components.GlassToolbar
import com.example.ui.components.KeyValueRow
import com.example.ui.components.LiquidGlassAmbientBackground
import com.example.ui.components.staggeredEntrance
import com.example.ui.theme.LocalLiquidGlassPalette
import com.example.util.ExportUtils
import com.example.viewmodel.DiwanViewModel
import com.example.viewmodel.DiwanWorkspaceData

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
    mutableStateOf(
      com.example.util.ClanFormatters.effectiveAdultAgeThreshold(data.settings.adultAgeThreshold).toString()
    )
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

  LiquidGlassAmbientBackground {
    Scaffold(
      containerColor = Color.Transparent,
      contentWindowInsets = WindowInsets(0, 0, 0, 0),
      topBar = {
        GlassToolbar(
          title = "الإعدادات والنسخ الاحتياطي",
          onBack = onBack,
          backTestTag = "settings_back",
        )
      },
    ) { innerPadding ->
      LazyColumn(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        if (isSheikh && data.tribe != null) {
          item {
            DiwanCard(modifier = Modifier.staggeredEntrance(0)) {
              SettingsCardTitle(icon = Icons.Outlined.AccountBalance, title = "هوية العشيرة والديوان")
              Spacer(Modifier.height(12.dp))
              GlassInputField(
                value = tribeNameText,
                onValueChange = { tribeNameText = it },
                label = "اسم العشيرة أو الديوان *",
                singleLine = true,
                modifier = Modifier.testTag("settings_tribe_name"),
              )
              Spacer(Modifier.height(10.dp))
              GlassInputField(
                value = tribeDescriptionText,
                onValueChange = { tribeDescriptionText = it },
                label = "وصف تعريفي (اختياري)",
                singleLine = false,
                minLines = 2,
                modifier = Modifier.testTag("settings_tribe_description"),
              )
              Spacer(Modifier.height(12.dp))
              GlassButton(
                onClick = {
                  viewModel.updateTribeProfile(
                    data = data,
                    newName = tribeNameText,
                    newDescription = tribeDescriptionText.trim().ifBlank { null },
                  )
                },
                enabled = !isBusy && tribeNameText.trim().length >= 2,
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
          DiwanCard(modifier = Modifier.staggeredEntrance(1)) {
            SettingsCardTitle(icon = Icons.Outlined.Security, title = "إعدادات التصنيف العمري والخصوصية")
            Spacer(Modifier.height(12.dp))
            GlassInputField(
              value = ageThresholdText,
              onValueChange = { if (it.length <= 2) ageThresholdText = it.filter(Char::isDigit) },
              label = "سن البلوغ المعتمد (الافتراضي 17 سنة)",
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              enabled = isSheikh,
              singleLine = true,
              modifier = Modifier.testTag("settings_age_threshold"),
            )
            Spacer(Modifier.height(8.dp))
            DiwanTonalWell(contentPadding = 10.dp) {
              Text(
                "ملاحظة: كل فرد يبلغ 17 سنة فأكثر يُصنّف بالغاً ويُشمل تلقائياً عند تحديد الجميع، بينما من هو بعمر 16 سنة فأقل أو غير محدد الميلاد يُترك شموله يدوياً عند الحاجة.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Spacer(Modifier.height(10.dp))
            GlassInputField(
              value = retentionDaysText,
              onValueChange = { if (it.length <= 5) retentionDaysText = it.filter(Char::isDigit) },
              label = "مدة الاحتفاظ بالبيانات (بالأيام)",
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              enabled = isSheikh,
              singleLine = true,
            )
            Spacer(Modifier.height(10.dp))
            GlassInputField(
              value = privacyText,
              onValueChange = { privacyText = it },
              label = "سياسة الخصوصية وحماية البيانات",
              enabled = isSheikh,
              singleLine = false,
              minLines = 3,
            )
            if (isSheikh) {
              Spacer(Modifier.height(12.dp))
              GlassButton(
                onClick = {
                  val threshold = ageThresholdText.toLongOrNull()?.coerceIn(10L, 17L) ?: 17L
                  val retention = retentionDaysText.toLongOrNull()?.coerceIn(30L, 3650L) ?: 1825L
                  viewModel.updateSettings(data, threshold, privacyText.trim(), retention)
                },
                enabled = !isBusy,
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
          DiwanCard(modifier = Modifier.staggeredEntrance(2)) {
            SettingsCardTitle(icon = Icons.Outlined.Backup, title = "النسخ الاحتياطي اليدوي والاستعادة")
            Spacer(Modifier.height(6.dp))
            Text(
              "يمكنك تصدير نسخة احتياطية كاملة بصيغة JSON تشمل الأفخاذ والعوائل والأفراد والديات والمدفوعات وحفظها محلياً أو سحابياً مجاناً.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            GlassButton(
              onClick = { backupCreator.launch("alsheikh_backup_${System.currentTimeMillis()}.json") },
              enabled = !isBusy,
              modifier = Modifier.fillMaxWidth().testTag("export_backup_button"),
            ) {
              Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("تصدير نسخة احتياطية كاملة (JSON)")
            }
            if (isSheikh) {
              Spacer(Modifier.height(8.dp))
              GlassButton(
                onClick = { backupPicker.launch(arrayOf("application/json", "text/plain")) },
                enabled = !isBusy,
                tone = GlassButtonTone.TONAL,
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
          DiwanCard(modifier = Modifier.staggeredEntrance(3)) {
            SettingsCardTitle(icon = Icons.Outlined.SystemUpdate, title = "إصدار التطبيق والتحديثات")
            Spacer(Modifier.height(10.dp))
            DiwanTonalWell(contentPadding = 12.dp) {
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
            }
            if (onCheckForUpdates != null) {
              Spacer(Modifier.height(10.dp))
              GlassButton(
                onClick = onCheckForUpdates,
                enabled = !isCheckingUpdates && !isBusy,
                tone = GlassButtonTone.TONAL,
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
            DiwanCard(modifier = Modifier.staggeredEntrance(4)) {
              SettingsCardTitle(icon = Icons.Outlined.Science, title = "بيانات الاختبار التجريبية")
              Spacer(Modifier.height(6.dp))
              Text(
                "تتيح تجربة النظام بـ 3 أفخاذ و5 عوائل و20 فرداً و3 ديات وهمية مع إمكانية حذفها بالكامل بنقرة واحدة.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Spacer(Modifier.height(12.dp))
              GlassButton(
                onClick = { showSeedDemoConfirm = true },
                enabled = !isBusy,
                tone = GlassButtonTone.TONAL,
                modifier = Modifier.fillMaxWidth().testTag("seed_demo_button"),
              ) {
                Icon(Icons.Outlined.Science, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("تحميل بيانات تجريبية للاختبار")
              }
              if (data.hasDemoData) {
                Spacer(Modifier.height(8.dp))
                GlassButton(
                  onClick = { showClearDemoConfirm = true },
                  enabled = !isBusy,
                  tone = GlassButtonTone.DESTRUCTIVE,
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

@Composable
private fun SettingsCardTitle(icon: ImageVector, title: String) {
  val glass = LocalLiquidGlassPalette.current
  Row(verticalAlignment = Alignment.CenterVertically) {
    Surface(
      shape = RoundedCornerShape(10.dp),
      color = glass.accentSoftBg,
      border = BorderStroke(0.75.dp, glass.accentTint.copy(alpha = 0.25f)),
      modifier = Modifier.size(32.dp),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = glass.accentTint, modifier = Modifier.size(18.dp))
      }
    }
    Spacer(Modifier.width(10.dp))
    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
  }
}
