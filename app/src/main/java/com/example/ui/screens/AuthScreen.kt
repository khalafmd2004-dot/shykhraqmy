package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Login
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.DiwanRepository
import com.example.data.onGoogleSignInClicked
import com.example.model.StaffInvite
import com.example.ui.components.DiwanCard
import com.example.ui.theme.GoldDeepText
import com.example.ui.theme.GoldSoftBg
import com.example.ui.theme.MutedGold
import com.example.ui.theme.StatusUnpaidBg
import com.example.ui.theme.StatusUnpaidText

@Composable
fun AuthScreen(
  onAuthSuccess: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }
  var isLoading by remember { mutableStateOf(false) }
  var errorMsg by remember { mutableStateOf<String?>(null) }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .statusBarsPadding()
      .navigationBarsPadding()
      .imePadding()
      .padding(24.dp),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier = Modifier
        .widthIn(max = 440.dp)
        .verticalScroll(rememberScrollState()),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Surface(
        modifier = Modifier.size(104.dp),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.5.dp, MutedGold),
        color = MaterialTheme.colorScheme.primary,
      ) {
        Image(
          painter = painterResource(R.drawable.alsheikh_emblem_v2),
          contentDescription = "شعار تطبيق الشيخ",
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
      }
      Spacer(Modifier.height(20.dp))
      Text(
        text = "الشيخ",
        style = MaterialTheme.typography.displaySmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onBackground,
      )
      Spacer(Modifier.height(4.dp))
      Text(
        text = "الديوان العشائري الرقمي",
        style = MaterialTheme.typography.titleMedium,
        color = GoldDeepText,
      )
      Spacer(Modifier.height(28.dp))

      DiwanCard(contentPadding = 20.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Box(
            modifier = Modifier
              .size(36.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Outlined.VerifiedUser,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(20.dp),
            )
          }
          Spacer(Modifier.width(12.dp))
          Column {
            Text(
              text = "بوابة الشيخ والإدارة المخوّلة",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "نظام إداري خاص ومحمي الصلاحيات",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        Spacer(Modifier.height(14.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(Modifier.height(14.dp))
        Text(
          text = "منصة منظمة لإدارة الأفخاذ والعوائل والأفراد وقضايا الديات والمساهمات المالية. الدخول مقتصر على الحسابات المعتمدة بدعوة من الشيخ.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(18.dp))

        if (errorMsg != null) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(10.dp))
              .background(StatusUnpaidBg)
              .padding(12.dp),
          ) {
            Text(
              text = errorMsg ?: "",
              style = MaterialTheme.typography.bodySmall,
              color = StatusUnpaidText,
            )
          }
          Spacer(Modifier.height(14.dp))
        }

        Button(
          onClick = {
            errorMsg = null
            isLoading = true
            onGoogleSignInClicked(
              context = context,
              credentialManager = credentialManager,
              onAuthSuccess = {
                isLoading = false
                onAuthSuccess()
              },
              onAuthError = { msg ->
                isLoading = false
                errorMsg = msg
              },
              scope = scope,
              onAuthCancelled = { isLoading = false },
            )
          },
          enabled = !isLoading,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .testTag("google_sign_in_button"),
          colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
          ),
        ) {
          if (isLoading) {
            CircularProgressIndicator(
              modifier = Modifier.size(20.dp),
              color = MaterialTheme.colorScheme.onPrimary,
              strokeWidth = 2.dp,
            )
          } else {
            Icon(Icons.AutoMirrored.Outlined.Login, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Text(
              text = "تسجيل الدخول بحساب Google",
              style = MaterialTheme.typography.labelLarge,
            )
          }
        }
      }

      Spacer(Modifier.height(18.dp))
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
      ) {
        Icon(
          imageVector = Icons.Outlined.Lock,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(15.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
          text = "التسجيل العام مغلق لحماية خصوصية بيانات العشيرة",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )
      }
    }
  }
}

@Composable
fun AccessPendingScreen(
  uid: String,
  email: String,
  displayName: String = "",
  emailVerified: Boolean = true,
  isBootstrappedSheikh: Boolean,
  pendingInvites: List<StaffInvite>,
  isBusy: Boolean,
  bootstrapError: String? = null,
  onRetrySheikhSetup: () -> Unit,
  onAcceptInvite: (StaffInvite) -> Unit,
  onSignOut: () -> Unit,
) {
  val clipboard = LocalClipboardManager.current
  var copied by remember { mutableStateOf(false) }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .statusBarsPadding()
      .navigationBarsPadding()
      .imePadding()
      .padding(20.dp),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier = Modifier
        .widthIn(max = 460.dp)
        .verticalScroll(rememberScrollState()),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      DiwanCard(contentPadding = 20.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Box(
            modifier = Modifier
              .size(44.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(if (pendingInvites.isNotEmpty()) GoldSoftBg else MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = if (pendingInvites.isNotEmpty()) Icons.Outlined.CheckCircle else Icons.Outlined.AdminPanelSettings,
              contentDescription = null,
              tint = if (pendingInvites.isNotEmpty()) GoldDeepText else MaterialTheme.colorScheme.primary,
            )
          }
          Spacer(Modifier.width(12.dp))
          Column {
            val firstPending = pendingInvites.firstOrNull()
            val isSheikhInvite = firstPending?.roleEnum == com.example.model.UserRole.SHEIKH
            Text(
              text = when {
                isBootstrappedSheikh -> "تهيئة حساب الشيخ"
                isSheikhInvite -> "دعوة شيخ لتأسيس ديوان"
                pendingInvites.isNotEmpty() -> "لديك دعوة إدارة معتمدة"
                else -> "الحساب غير مخوّل للدخول"
              },
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = email.ifBlank { "حساب Google" },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        Spacer(Modifier.height(14.dp))

        if (!bootstrapError.isNullOrBlank()) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(10.dp))
              .background(StatusUnpaidBg)
              .padding(12.dp),
          ) {
            Text(
              text = bootstrapError,
              style = MaterialTheme.typography.bodySmall,
              color = StatusUnpaidText,
            )
          }
          Spacer(Modifier.height(12.dp))
        }

        when {
          isBootstrappedSheikh && !emailVerified -> {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(StatusUnpaidBg)
                .padding(12.dp),
            ) {
              Text(
                text = "البريد الإلكتروني ($email) غير موثق في Google/Firebase بعد. يرجى توثيق البريد ثم إعادة تسجيل الدخول.",
                style = MaterialTheme.typography.bodySmall,
                color = StatusUnpaidText,
              )
            }
          }

          isBootstrappedSheikh -> {
            Text(
              text = "يرجى إتمام تهيئة ملف الشيخ والديوان العشائري في قاعدة البيانات للحساب: $email",
              style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(14.dp))
            Button(
              onClick = onRetrySheikhSetup,
              enabled = !isBusy,
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("retry_sheikh_setup_button"),
            ) {
              Text(if (isBusy) "جاري التهيئة..." else "إتمام تهيئة الديوان")
            }
          }

          pendingInvites.isNotEmpty() -> {
            val invite = pendingInvites.first()
            val isSheikhInvite = invite.roleEnum == com.example.model.UserRole.SHEIKH
            Text(
              text = if (isSheikhInvite) {
                "تمت دعوتك بصفتك الشيخ المسؤول لتأسيس وإدارة «${invite.tribeName.ifBlank { "ديوان ${invite.staffName}" }}» (${invite.staffName}). اضغط على الزر أدناه لإنشاء ديوانك المستقل والبدء بالعمل."
              } else {
                "تمت دعوتك بصفة «موظف إدارة» باسم: ${invite.staffName}. اضغط على الزر أدناه لتفعيل حسابك."
              },
              style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(14.dp))
            Button(
              onClick = { onAcceptInvite(invite) },
              enabled = !isBusy,
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("accept_invite_button"),
            ) {
              Text(
                when {
                  isBusy -> "جاري التفعيل..."
                  isSheikhInvite -> "قبول الدعوة وتأسيس الديوان"
                  else -> "قبول الدعوة وتفعيل الحساب"
                }
              )
            }
          }

          else -> {
            Text(
              text = "الحساب المسجّل دخوله حالياً هو (${email.ifBlank { "غير متوفر" }}) ولا يحمل دعوة أو صلاحية الشيخ الرئيسي المعتمد (${DiwanRepository.BOOTSTRAPPED_SHEIKH_EMAIL}). إذا أردت الدخول بحساب الشيخ، اضغط «تبديل الحساب / تسجيل الخروج» واختر khalafkdp@gmail.com.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(10.dp))
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.primaryContainer)
                .padding(12.dp),
            ) {
              Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                  text = "اسم العرض: ${displayName.ifBlank { "غير متوفر" }}",
                  style = MaterialTheme.typography.bodySmall,
                )
                Text(
                  text = "البريد الإلكتروني: ${email.ifBlank { "غير متوفر" }}",
                  style = MaterialTheme.typography.bodySmall,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = "حالة توثيق البريد: ${if (emailVerified) "موثق" else "غير موثق"}",
                  style = MaterialTheme.typography.bodySmall,
                )
                Text(
                  text = "معرّف الحساب (UID): $uid",
                  style = MaterialTheme.typography.bodySmall,
                )
              }
            }
            Spacer(Modifier.height(12.dp))
            OutlinedButton(
              onClick = {
                clipboard.setText(AnnotatedString("Name: $displayName\nEmail: $email\nVerified: $emailVerified\nUID: $uid"))
                copied = true
              },
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("copy_account_identity_button"),
            ) {
              Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(8.dp))
              Text(if (copied) "تم نسخ بيانات الحساب بنجاح" else "نسخ البريد الإلكتروني وUID")
            }
          }
        }

        Spacer(Modifier.height(12.dp))
        OutlinedButton(
          onClick = onSignOut,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("pending_sign_out_button"),
        ) {
          Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text(if (isBootstrappedSheikh) "تسجيل الخروج" else "تبديل الحساب / تسجيل الخروج")
        }
      }
    }
  }
}
