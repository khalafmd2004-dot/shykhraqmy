package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.model.AppRelease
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
import com.example.ui.components.MinimalPill
import com.example.ui.components.SectionHeader
import com.example.ui.components.staggeredEntrance
import com.example.ui.theme.GoldDeepText
import com.example.ui.theme.GoldSoftBg
import com.example.ui.theme.StatusPaidBg
import com.example.ui.theme.StatusPaidText
import com.example.ui.theme.StatusUnpaidBg
import com.example.ui.theme.StatusUnpaidText
import com.example.update.ApkIntegrityVerifier
import com.example.util.ClanFormatters
import com.example.viewmodel.DiwanWorkspaceData

private val SHA256_HEX_REGEX = Regex("^[a-fA-F0-9]{64}$")

@Composable
fun AppReleaseAdminScreen(
  data: DiwanWorkspaceData,
  latestRemoteRelease: AppRelease?,
  releaseHistory: List<AppRelease>,
  isPublishing: Boolean,
  isChecking: Boolean,
  onPublishRelease: (
    latestVersionCode: Long,
    latestVersionName: String,
    minSupportedVersionCode: Long,
    apkUrl: String,
    sha256: String,
    expectedSigningSha256: String?,
    fileSizeBytes: Long,
    releaseNotes: String,
    mandatory: Boolean,
    onDone: (Result<Unit>) -> Unit,
  ) -> Unit,
  onCheckNow: () -> Unit,
  onBack: () -> Unit,
  onShowMessage: (String) -> Unit,
) {
  val context = LocalContext.current
  @Suppress("DEPRECATION")
  val clipboard = LocalClipboardManager.current
  val isPlatformOwner = data.isPlatformOwner

  val installedSigningHex = remember(context) {
    ApkIntegrityVerifier.getInstalledSigningSha256s(context).firstOrNull().orEmpty()
  }

  val suggestedNextCode = remember(latestRemoteRelease?.latestVersionCode) {
    maxOf(BuildConfig.VERSION_CODE.toLong(), latestRemoteRelease?.latestVersionCode ?: 0L) + 1L
  }

  var versionCodeText by remember(suggestedNextCode) { mutableStateOf(suggestedNextCode.toString()) }
  var versionNameText by remember(suggestedNextCode) { mutableStateOf("1.${suggestedNextCode}.0") }
  var minSupportedText by remember(latestRemoteRelease?.minSupportedVersionCode) {
    mutableStateOf((latestRemoteRelease?.minSupportedVersionCode ?: 1L).toString())
  }
  var mandatory by remember { mutableStateOf(false) }
  var apkUrlText by remember { mutableStateOf("") }
  var sha256Text by remember { mutableStateOf("") }
  var signingSha256Text by remember(installedSigningHex) { mutableStateOf(installedSigningHex) }
  var fileSizeBytesText by remember { mutableStateOf("") }
  var releaseNotesText by remember { mutableStateOf("") }
  var validationError by remember { mutableStateOf<String?>(null) }

  LiquidGlassAmbientBackground {
    Scaffold(
      containerColor = Color.Transparent,
      contentWindowInsets = WindowInsets(0, 0, 0, 0),
      topBar = {
        GlassToolbar(
          title = "تحديثات وإصدارات التطبيق",
          subtitle = "نافذة خاصة بمالك التطبيق فقط",
          onBack = onBack,
          backTestTag = "app_updates_back",
        )
      },
    ) { innerPadding ->
      if (!isPlatformOwner) {
        Column(
          modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
            .padding(16.dp),
        ) {
          EmptyStateView(
            icon = Icons.Outlined.Lock,
            title = "نافذة حصرية لمالك التطبيق",
            subtitle = "نشر التحديثات المركزية وإدارة إصدارات التطبيق متاح لحساب مالك التطبيق فقط لحماية الأجهزة.",
          )
        }
        return@Scaffold
      }

      LazyColumn(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
        contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
      item {
        DiwanCard(modifier = Modifier.staggeredEntrance(0)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
              Icon(
                imageVector = Icons.Outlined.VerifiedUser,
                contentDescription = null,
                tint = GoldDeepText,
                modifier = Modifier.size(22.dp),
              )
              Spacer(Modifier.width(8.dp))
              Text(
                text = "هوية البناء والتوقيع الحالية",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
            }
            MinimalPill(
              text = "v${BuildConfig.VERSION_NAME}",
              containerColor = GoldSoftBg,
              contentColor = GoldDeepText,
            )
          }
          Spacer(Modifier.height(10.dp))
          DiwanTonalWell(contentPadding = 12.dp) {
            KeyValueRow(label = "معرّف الحزمة", value = BuildConfig.APPLICATION_ID)
            KeyValueRow(label = "الإصدار المثبت", value = "${BuildConfig.VERSION_NAME} (رقم ${BuildConfig.VERSION_CODE})")
            KeyValueRow(
              label = "بصمة شهادة التوقيع",
              value = if (installedSigningHex.isNotBlank()) {
                ApkIntegrityVerifier.formatFingerprint(installedSigningHex)
              } else {
                "غير متوفرة"
              },
              showDivider = false,
            )
          }
          if (installedSigningHex.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            GlassButton(
              onClick = {
                clipboard.setText(AnnotatedString(installedSigningHex))
                onShowMessage("تم نسخ بصمة شهادة التوقيع SHA-256")
              },
              tone = GlassButtonTone.TONAL,
              modifier = Modifier.fillMaxWidth().testTag("copy_signing_sha_button"),
            ) {
              Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(6.dp))
              Text("نسخ بصمة التوقيع (64 حرفاً)")
            }
          }
        }
      }

      item {
        DiwanCard(modifier = Modifier.staggeredEntrance(1)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
              Icon(
                imageVector = Icons.Outlined.SystemUpdate,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
              )
              Spacer(Modifier.width(8.dp))
              Text(
                text = "الإصدار المركزي المنشور حالياً",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
            }
            if (latestRemoteRelease != null) {
              MinimalPill(
                text = if (latestRemoteRelease.mandatory) "إجباري" else "اختياري",
                containerColor = if (latestRemoteRelease.mandatory) StatusUnpaidBg else StatusPaidBg,
                contentColor = if (latestRemoteRelease.mandatory) StatusUnpaidText else StatusPaidText,
              )
            }
          }
          Spacer(Modifier.height(10.dp))
          if (latestRemoteRelease == null) {
            DiwanTonalWell(contentPadding = 12.dp) {
              Text(
                text = "لم يُنشر أي إصدار مركزي في السحابة بعد. استخدم النموذج أدناه لنشر أول إصدار بعد بناء APK على GitHub.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          } else {
            DiwanTonalWell(contentPadding = 12.dp) {
              KeyValueRow(
                label = "الإصدار المنشور",
                value = "v${latestRemoteRelease.latestVersionName} (رقم ${latestRemoteRelease.latestVersionCode})",
              )
              KeyValueRow(
                label = "أقل إصدار مدعوم",
                value = latestRemoteRelease.minSupportedVersionCode.toString(),
              )
              KeyValueRow(
                label = "بصمة SHA-256",
                value = "${latestRemoteRelease.sha256.take(16)}...",
              )
              KeyValueRow(
                label = "رابط الحزمة",
                value = latestRemoteRelease.apkUrl,
                showDivider = false,
              )
            }
          }
          Spacer(Modifier.height(10.dp))
          GlassButton(
            onClick = onCheckNow,
            enabled = !isChecking && !isPublishing,
            tone = GlassButtonTone.TONAL,
            modifier = Modifier.fillMaxWidth().testTag("admin_check_updates_button"),
          ) {
            Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(if (isChecking) "جاري الفحص..." else "التحقق من التحديث الآن")
          }
        }
      }

      item {
        DiwanCard(modifier = Modifier.staggeredEntrance(2)) {
          Text(
            text = "نشر تحديث جديد لجميع الأجهزة",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          Spacer(Modifier.height(4.dp))
          Text(
            text = "ارفع ملف app-debug.apk (أو Release الموقّع بنفس المفتاح) على GitHub Releases ثم أدخل الرابط وبصمة SHA-256 هنا لإرساله لجميع الأجهزة.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(Modifier.height(12.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            GlassInputField(
              value = versionCodeText,
              onValueChange = { versionCodeText = it.filter(Char::isDigit); validationError = null },
              label = "رقم الإصدار (versionCode)",
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              modifier = Modifier.weight(1f).testTag("release_version_code_input"),
            )
            GlassInputField(
              value = versionNameText,
              onValueChange = { versionNameText = it; validationError = null },
              label = "اسم الإصدار (versionName)",
              singleLine = true,
              modifier = Modifier.weight(1f).testTag("release_version_name_input"),
            )
          }

          Spacer(Modifier.height(10.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            GlassInputField(
              value = minSupportedText,
              onValueChange = { minSupportedText = it.filter(Char::isDigit); validationError = null },
              label = "أقل إصدار مدعوم",
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              modifier = Modifier.weight(1f).testTag("release_min_supported_input"),
            )
            GlassInputField(
              value = fileSizeBytesText,
              onValueChange = { fileSizeBytesText = it.filter(Char::isDigit); validationError = null },
              label = "الحجم بالبايت (اختياري)",
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              modifier = Modifier.weight(1f).testTag("release_size_bytes_input"),
            )
          }

          Spacer(Modifier.height(10.dp))
          DiwanTonalWell(contentPadding = 12.dp) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "تحديث إجباري (يمنع زر لاحقاً)",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.SemiBold,
                )
                Text(
                  text = "يُفعّل عند وجود إصلاح أمني أو خلل مهم لمنع استخدام الإصدارات القديمة.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Switch(
                checked = mandatory,
                onCheckedChange = { mandatory = it },
                modifier = Modifier.testTag("release_mandatory_switch"),
              )
            }
          }

          Spacer(Modifier.height(10.dp))
          GlassInputField(
            value = apkUrlText,
            onValueChange = { apkUrlText = it; validationError = null },
            label = "رابط APK المباشر (HTTPS)",
            placeholder = "https://github.com/.../releases/download/v1.2.0/app-debug.apk",
            singleLine = true,
            modifier = Modifier.testTag("release_apk_url_input"),
          )

          Spacer(Modifier.height(10.dp))
          GlassInputField(
            value = sha256Text,
            onValueChange = { sha256Text = it.trim(); validationError = null },
            label = "بصمة الملف SHA-256 (64 حرفاً)",
            placeholder = "a1b2c3... (64 hex chars)",
            singleLine = true,
            modifier = Modifier.testTag("release_sha256_input"),
          )

          Spacer(Modifier.height(10.dp))
          GlassInputField(
            value = signingSha256Text,
            onValueChange = { signingSha256Text = it.trim(); validationError = null },
            label = "بصمة شهادة التوقيع المتوقعة (SHA-256)",
            singleLine = true,
            modifier = Modifier.testTag("release_signing_sha256_input"),
          )

          Spacer(Modifier.height(10.dp))
          GlassInputField(
            value = releaseNotesText,
            onValueChange = { releaseNotesText = it; validationError = null },
            label = "ملاحظات الإصدار (تظهر للمستخدمين)",
            placeholder = "تحسينات في الأداء وإصلاحات مهمة...",
            singleLine = false,
            minLines = 3,
            modifier = Modifier.testTag("release_notes_input"),
          )

          AnimatedVisibility(
            visible = validationError != null,
            enter = expandVertically(tween(AlSheikhMotion.FAST_MS)) + fadeIn(tween(AlSheikhMotion.FAST_MS)),
            exit = shrinkVertically(tween(AlSheikhMotion.FAST_MS)) + fadeOut(tween(120)),
          ) {
            if (validationError != null) {
              Column {
                Spacer(Modifier.height(8.dp))
                Text(
                  text = validationError!!,
                  color = StatusUnpaidText,
                  style = MaterialTheme.typography.bodySmall,
                )
              }
            }
          }

          Spacer(Modifier.height(14.dp))
          GlassButton(
            onClick = {
              val vCode = versionCodeText.toLongOrNull()
              val minSup = minSupportedText.toLongOrNull()
              val sizeBytes = fileSizeBytesText.toLongOrNull() ?: 0L
              val vName = versionNameText.trim()
              val url = apkUrlText.trim()
              val sha = sha256Text.trim().lowercase()
              val signSha = signingSha256Text.trim().lowercase().takeIf { it.isNotEmpty() }
              val notes = releaseNotesText.trim()

              validationError = when {
                vCode == null || vCode < 1L -> "رقم الإصدار (versionCode) يجب أن يكون 1 أو أكبر."
                vName.isBlank() -> "يرجى إدخال اسم الإصدار (مثل 1.2.0)."
                minSup == null || minSup < 1L || minSup > vCode ->
                  "أقل إصدار مدعوم يجب أن يكون بين 1 و $vCode."
                !url.startsWith("https://") -> "رابط تنزيل APK يجب أن يبدأ بـ https:// لضمان الأمان."
                !SHA256_HEX_REGEX.matches(sha) -> "بصمة SHA-256 يجب أن تتكون من 64 حرفاً ست عشرياً (0-9 و a-f)."
                signSha != null && !SHA256_HEX_REGEX.matches(signSha) ->
                  "بصمة شهادة التوقيع يجب أن تكون 64 حرفاً أو تُترك فارغة."
                notes.isBlank() -> "يرجى كتابة ملاحظات الإصدار التي ستظهر للمستخدمين."
                else -> null
              }

              if (validationError == null && vCode != null && minSup != null) {
                onPublishRelease(
                  vCode,
                  vName,
                  minSup,
                  url,
                  sha,
                  signSha,
                  sizeBytes,
                  notes,
                  mandatory,
                ) { res ->
                  res.onSuccess {
                    onShowMessage("تم نشر الإصدار v$vName بنجاح وسيصل تنبيه التحديث لجميع الأجهزة.")
                    apkUrlText = ""
                    sha256Text = ""
                    fileSizeBytesText = ""
                    releaseNotesText = ""
                  }.onFailure { err ->
                    validationError = err.message ?: "تعذر نشر الإصدار."
                  }
                }
              }
            },
            enabled = !isPublishing,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("publish_release_button"),
          ) {
            Icon(Icons.Outlined.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(if (isPublishing) "جاري النشر..." else "نشر التحديث الآن")
          }
        }
      }

      item {
        SectionHeader(title = "سجل الإصدارات المنشورة (${releaseHistory.size})")
      }
      if (releaseHistory.isEmpty()) {
        item {
          DiwanTonalWell {
            Text(
              text = "لا توجد إصدارات سابقة مسجلة بعد.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      } else {
        itemsIndexed(releaseHistory, key = { _, rel -> rel.id.ifBlank { "rel_${rel.latestVersionCode}" } }) { idx, rel ->
          DiwanCard(contentPadding = 14.dp, modifier = Modifier.staggeredEntrance(idx)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "الإصدار v${rel.latestVersionName} (رقم ${rel.latestVersionCode})",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = "تاريخ النشر: ${ClanFormatters.formatTimestamp(rel.updatedAt ?: rel.createdAt)}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              MinimalPill(
                text = if (rel.mandatory) "إجباري" else "اختياري",
                containerColor = if (rel.mandatory) StatusUnpaidBg else GoldSoftBg,
                contentColor = if (rel.mandatory) StatusUnpaidText else GoldDeepText,
              )
            }
            if (rel.releaseNotes.isNotBlank()) {
              Spacer(Modifier.height(6.dp))
              Text(
                text = rel.releaseNotes,
                style = MaterialTheme.typography.bodySmall,
              )
            }
          }
        }
      }
    }
    }
  }
}
