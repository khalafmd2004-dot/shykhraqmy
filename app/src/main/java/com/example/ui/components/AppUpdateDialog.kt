package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.SecurityUpdateWarning
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.ui.theme.GoldDeepText
import com.example.ui.theme.GoldSoftBg
import com.example.ui.theme.StatusPaidBg
import com.example.ui.theme.StatusPaidText
import com.example.ui.theme.StatusUnpaidBg
import com.example.ui.theme.StatusUnpaidText
import com.example.viewmodel.AppUpdateUiState
import java.util.Locale

@Composable
fun AppUpdatePromptDialog(
  state: AppUpdateUiState.Prompt,
  onUpdateNow: () -> Unit,
  onDismissLater: () -> Unit,
  onOpenInstallPermissionSettings: () -> Unit,
) {
  val release = state.release
  val canDismiss = !state.mandatory && !state.isDownloading
  val sizeText = if (release.fileSizeBytes > 0L) {
    val mb = release.fileSizeBytes.toDouble() / (1024.0 * 1024.0)
    String.format(Locale.US, "%.1f MB", mb)
  } else {
    null
  }

  AlertDialog(
    onDismissRequest = {
      if (canDismiss) onDismissLater()
    },
    properties = DialogProperties(
      dismissOnBackPress = canDismiss,
      dismissOnClickOutside = canDismiss,
    ),
    containerColor = MaterialTheme.colorScheme.surface,
    icon = {
      Icon(
        imageVector = if (state.mandatory) Icons.Outlined.SecurityUpdateWarning else Icons.Outlined.SystemUpdate,
        contentDescription = "تحديث التطبيق",
        tint = if (state.mandatory) StatusUnpaidText else MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(30.dp),
      )
    },
    title = {
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
          text = "يتوفر إصدار جديد من تطبيق «الشيخ»",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(6.dp))
        MinimalPill(
          text = if (state.mandatory) "تحديث إجباري للأمان والاستقرار" else "تحديث موصى به",
          containerColor = if (state.mandatory) StatusUnpaidBg else GoldSoftBg,
          contentColor = if (state.mandatory) StatusUnpaidText else GoldDeepText,
          modifier = Modifier.testTag("update_type_badge"),
        )
      }
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(max = 400.dp)
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = "الإصدار الجديد:",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = "v${release.latestVersionName} (${release.latestVersionCode})",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
              )
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = "الإصدار المثبت حالياً:",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                style = MaterialTheme.typography.bodySmall,
              )
            }
            if (sizeText != null) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = "حجم ملف التحديث:",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  text = sizeText,
                  style = MaterialTheme.typography.bodySmall,
                  fontWeight = FontWeight.SemiBold,
                )
              }
            }
          }
        }

        if (release.releaseNotes.isNotBlank()) {
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
              text = "ما الجديد في هذا الإصدار:",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = release.releaseNotes,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
        }

        Surface(
          shape = RoundedCornerShape(10.dp),
          color = StatusPaidBg,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Outlined.VerifiedUser,
              contentDescription = null,
              tint = StatusPaidText,
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
              text = "سيتم التحقق تلقائياً من بصمة SHA-256 وشهادة التوقيع، مع الحفاظ الكامل على بياناتك وجلسة دخولك.",
              style = MaterialTheme.typography.bodySmall,
              color = StatusPaidText,
            )
          }
        }

        if (state.isDownloading) {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val total = state.totalBytes
            val downloadedMb = state.bytesDownloaded.toDouble() / (1024.0 * 1024.0)
            if (total > 0L) {
              val progress = (state.bytesDownloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f)
              val totalMb = total.toDouble() / (1024.0 * 1024.0)
              val pct = (progress * 100f).toInt()
              LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("update_progress_bar"),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
              )
              Text(
                text = String.format(
                  Locale.US,
                  "جاري التنزيل والتحقق الأمني... %.1f / %.1f MB (%d%%)",
                  downloadedMb,
                  totalMb,
                  pct,
                ),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            } else {
              LinearProgressIndicator(
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("update_progress_bar"),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
              )
              Text(
                text = String.format(
                  Locale.US,
                  "جاري التنزيل والتحقق الأمني... %.1f MB",
                  downloadedMb,
                ),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        if (state.needsInstallPermission) {
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = GoldSoftBg,
            border = BorderStroke(1.dp, GoldDeepText.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(10.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Outlined.AdminPanelSettings,
                contentDescription = null,
                tint = GoldDeepText,
                modifier = Modifier.size(20.dp),
              )
              Spacer(Modifier.width(8.dp))
              Text(
                text = "اكتمل تنزيل التحديث والتحقق منه بنجاح. يرجى تفعيل خيار «السماح بتثبيت التطبيقات من هذا المصدر» ثم العودة ليُستكمل التثبيت تلقائياً.",
                style = MaterialTheme.typography.bodySmall,
                color = GoldDeepText,
              )
            }
          }
        }

        if (!state.errorMessage.isNullOrBlank()) {
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = StatusUnpaidBg,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = state.errorMessage,
              style = MaterialTheme.typography.bodySmall,
              color = StatusUnpaidText,
              modifier = Modifier.padding(10.dp),
            )
          }
        }
      }
    },
    confirmButton = {
      if (state.needsInstallPermission) {
        Button(
          onClick = onOpenInstallPermissionSettings,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.testTag("update_permission_button"),
        ) {
          Text("فتح إعدادات السماح بالتثبيت")
        }
      } else {
        Button(
          onClick = onUpdateNow,
          enabled = !state.isDownloading,
          shape = RoundedCornerShape(10.dp),
          colors = if (state.mandatory) {
            ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = Color.White)
          } else {
            ButtonDefaults.buttonColors()
          },
          modifier = Modifier.testTag("update_now_button"),
        ) {
          Icon(
            imageVector = Icons.Outlined.Download,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(6.dp))
          Text(
            text = when {
              state.isDownloading -> "جاري التنزيل..."
              state.verifiedApkFile != null -> "متابعة التثبيت الآن"
              state.errorMessage != null -> "إعادة المحاولة"
              else -> "تحديث الآن"
            },
          )
        }
      }
    },
    dismissButton = {
      if (canDismiss) {
        TextButton(
          onClick = onDismissLater,
          modifier = Modifier.testTag("update_later_button"),
        ) {
          Text("لاحقاً")
        }
      }
    },
  )
}
