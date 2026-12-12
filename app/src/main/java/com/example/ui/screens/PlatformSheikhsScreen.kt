package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.InviteStatus
import com.example.model.StaffInvite
import com.example.model.UserProfile
import com.example.model.UserStatus
import com.example.ui.components.AlSheikhMotion
import com.example.ui.components.ConfirmSensitiveDialog
import com.example.ui.components.DiwanCard
import com.example.ui.components.EmptyStateView
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonTone
import com.example.ui.components.GlassDialog
import com.example.ui.components.GlassInputField
import com.example.ui.components.GlassToolbar
import com.example.ui.components.LiquidGlassAmbientBackground
import com.example.ui.components.MinimalPill
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatTile
import com.example.ui.components.staggeredEntrance
import com.example.ui.theme.GoldDeepText
import com.example.ui.theme.GoldSoftBg
import com.example.ui.theme.LocalLiquidGlassPalette
import com.example.ui.theme.StatusPaidBg
import com.example.ui.theme.StatusPaidText
import com.example.ui.theme.StatusUnpaidBg
import com.example.ui.theme.StatusUnpaidText
import com.example.viewmodel.DiwanWorkspaceData

@Composable
fun PlatformSheikhsScreen(
  data: DiwanWorkspaceData,
  isBusy: Boolean,
  onCreateSheikhInvite: (email: String, sheikhName: String, tribeName: String) -> Unit,
  onRevokeInvite: (StaffInvite) -> Unit,
  onToggleSheikhStatus: (UserProfile, Boolean) -> Unit,
  onOpenAppUpdates: (() -> Unit)? = null,
  onBack: () -> Unit,
) {
  val glass = LocalLiquidGlassPalette.current
  val isPlatformOwner = data.isPlatformOwner
  var showInviteDialog by remember { mutableStateOf(false) }
  var revokeTarget by remember { mutableStateOf<StaffInvite?>(null) }
  var toggleStatusTarget by remember { mutableStateOf<UserProfile?>(null) }

  val pendingSheikhInvites = remember(data.sheikhInvites) {
    data.sheikhInvites.filter { it.status == InviteStatus.PENDING.name }
  }
  val acceptedInvitesByUid = remember(data.sheikhInvites) {
    data.sheikhInvites
      .filter { it.status == InviteStatus.ACCEPTED.name && !it.acceptedByUid.isNullOrBlank() }
      .associateBy { it.acceptedByUid!! }
  }
  val activeSheikhsCount = remember(data.platformSheikhs) {
    data.platformSheikhs.count { it.statusEnum == UserStatus.ACTIVE }
  }
  val suspendedSheikhsCount = remember(data.platformSheikhs) {
    data.platformSheikhs.count { it.statusEnum == UserStatus.SUSPENDED }
  }

  LiquidGlassAmbientBackground {
    Scaffold(
      containerColor = Color.Transparent,
      contentWindowInsets = WindowInsets(0, 0, 0, 0),
      topBar = {
        GlassToolbar(
          title = "إدارة الشيوخ والعشائر",
          subtitle = "نافذة خاصة بمالك التطبيق فقط",
          onBack = onBack,
          backTestTag = "platform_sheikhs_back",
        )
      },
      floatingActionButton = {
        if (isPlatformOwner) {
          FloatingActionButton(
            onClick = { showInviteDialog = true },
            shape = RoundedCornerShape(18.dp),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 8.dp),
            modifier = Modifier
              .border(1.dp, glass.specularTopRim, RoundedCornerShape(18.dp))
              .testTag("invite_sheikh_fab"),
          ) {
            Icon(Icons.Outlined.PersonAdd, contentDescription = "دعوة شيخ جديد")
          }
        }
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
            subtitle = "دعوة شيوخ جدد وإنشاء عشائر مستقلة متاح لحساب مالك التطبيق الرئيسي فقط.",
          )
        }
        return@Scaffold
      }

      LazyColumn(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
        contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 88.dp),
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
                text = "بوابة تأسيس دواوين الشيوخ",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
            }
            MinimalPill(
              text = "خاص بك فقط",
              containerColor = GoldSoftBg,
              contentColor = GoldDeepText,
            )
          }
          Spacer(Modifier.height(6.dp))
          Text(
            text = "هذه النافذة لا تظهر لأي شيخ أو موظف آخر. عند دعوة شيخ جديد، يُنشأ له ديوان مستقل تماماً عند تسجيل دخوله الأول بحساب Google ولا يطّلع على بيانات عشيرتك أو بقية العشائر.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(Modifier.height(12.dp))
          GlassButton(
            onClick = { showInviteDialog = true },
            enabled = !isBusy,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("invite_sheikh_primary_button"),
          ) {
            Icon(Icons.Outlined.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("دعوة شيخ وعشيرة جديدة")
          }
          if (onOpenAppUpdates != null) {
            Spacer(Modifier.height(8.dp))
            GlassButton(
              onClick = onOpenAppUpdates,
              enabled = !isBusy,
              tone = GlassButtonTone.TONAL,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("platform_open_app_updates_button"),
            ) {
              Icon(Icons.Outlined.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(8.dp))
              Text("إدارة تحديثات وإصدارات التطبيق")
            }
          }
        }
      }

      item {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth().staggeredEntrance(1)) {
          if (maxWidth < 380.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                StatTile(
                  title = "شيوخ نشطون",
                  value = activeSheikhsCount.toString(),
                  icon = Icons.Outlined.CheckCircle,
                  subtitle = "دواوين مفعّلة",
                  accentBg = StatusPaidBg,
                  accentTint = StatusPaidText,
                  modifier = Modifier.weight(1f),
                )
                StatTile(
                  title = "دعوات معلقة",
                  value = pendingSheikhInvites.size.toString(),
                  icon = Icons.Outlined.PersonAdd,
                  subtitle = "بانتظار الدخول",
                  accentBg = GoldSoftBg,
                  accentTint = GoldDeepText,
                  modifier = Modifier.weight(1f),
                )
              }
              StatTile(
                title = "حسابات موقوفة",
                value = suspendedSheikhsCount.toString(),
                icon = Icons.Outlined.Block,
                subtitle = "مقيّدة مؤقتاً",
                accentBg = StatusUnpaidBg,
                accentTint = StatusUnpaidText,
              )
            }
          } else {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              StatTile(
                title = "شيوخ نشطون",
                value = activeSheikhsCount.toString(),
                icon = Icons.Outlined.CheckCircle,
                subtitle = "دواوين مفعّلة",
                accentBg = StatusPaidBg,
                accentTint = StatusPaidText,
                modifier = Modifier.weight(1f),
              )
              StatTile(
                title = "دعوات معلقة",
                value = pendingSheikhInvites.size.toString(),
                icon = Icons.Outlined.PersonAdd,
                subtitle = "بانتظار الدخول",
                accentBg = GoldSoftBg,
                accentTint = GoldDeepText,
                modifier = Modifier.weight(1f),
              )
              StatTile(
                title = "حسابات موقوفة",
                value = suspendedSheikhsCount.toString(),
                icon = Icons.Outlined.Block,
                subtitle = "مقيّدة مؤقتاً",
                accentBg = StatusUnpaidBg,
                accentTint = StatusUnpaidText,
                modifier = Modifier.weight(1f),
              )
            }
          }
        }
      }

      if (pendingSheikhInvites.isNotEmpty()) {
        item {
          SectionHeader(title = "دعوات الشيوخ المعلقة (${pendingSheikhInvites.size})")
        }
        itemsIndexed(pendingSheikhInvites, key = { _, inv -> "sheikh_inv_${inv.id}" }) { idx, inv ->
          DiwanCard(contentPadding = 14.dp, modifier = Modifier.staggeredEntrance(idx)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = inv.tribeName.ifBlank { "ديوان ${inv.staffName}" },
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = "الشيخ: ${inv.staffName}",
                  style = MaterialTheme.typography.bodySmall,
                )
                Text(
                  text = inv.email,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Column(horizontalAlignment = Alignment.End) {
                MinimalPill(
                  text = "بانتظار القبول",
                  containerColor = GoldSoftBg,
                  contentColor = GoldDeepText,
                )
                IconButton(
                  onClick = { revokeTarget = inv },
                  modifier = Modifier.testTag("revoke_sheikh_invite_${inv.id}"),
                ) {
                  Icon(
                    Icons.Outlined.DeleteOutline,
                    contentDescription = "إلغاء الدعوة",
                    tint = StatusUnpaidText,
                  )
                }
              }
            }
          }
        }
      }

      item {
        SectionHeader(title = "الشيوخ والدواوين المسجّلة (${data.platformSheikhs.size})")
      }
      if (data.platformSheikhs.isEmpty()) {
        item {
          EmptyStateView(
            icon = Icons.Outlined.AccountBalance,
            title = "لا يوجد شيوخ مضافون بعد",
            subtitle = "اضغط «دعوة شيخ وعشيرة جديدة» لإضافة أول شيخ وتخصيص ديوان مستقل له.",
          )
        }
      } else {
        itemsIndexed(data.platformSheikhs, key = { _, s -> s.uid }) { idx, sheikh ->
          val matchedInvite = acceptedInvitesByUid[sheikh.uid]
          val isActive = sheikh.statusEnum == UserStatus.ACTIVE
          DiwanCard(contentPadding = 14.dp, modifier = Modifier.staggeredEntrance(idx)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = matchedInvite?.tribeName?.takeIf { it.isNotBlank() } ?: "ديوان ${sheikh.displayName}",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = "الشيخ: ${sheikh.displayName}",
                  style = MaterialTheme.typography.bodySmall,
                )
                Text(
                  text = sheikh.email,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              MinimalPill(
                text = sheikh.statusEnum.arabicLabel,
                containerColor = if (isActive) StatusPaidBg else StatusUnpaidBg,
                contentColor = if (isActive) StatusPaidText else StatusUnpaidText,
              )
            }
            Spacer(Modifier.height(10.dp))
            GlassButton(
              onClick = { toggleStatusTarget = sheikh },
              enabled = !isBusy,
              tone = GlassButtonTone.OUTLINED,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("toggle_sheikh_status_${sheikh.uid}"),
            ) {
              Icon(
                imageVector = if (isActive) Icons.Outlined.Block else Icons.Outlined.CheckCircle,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = if (isActive) StatusUnpaidText else StatusPaidText,
              )
              Spacer(Modifier.width(6.dp))
              Text(
                text = if (isActive) "إيقاف وصول هذا الشيخ مؤقتاً" else "إعادة تفعيل وصول الشيخ",
                color = if (isActive) StatusUnpaidText else StatusPaidText,
              )
            }
          }
        }
      }
    }
    }
  }

  if (showInviteDialog) {
    InviteSheikhDialog(
      isBusy = isBusy,
      onDismiss = { showInviteDialog = false },
      onConfirm = { email, sheikhName, tribeName ->
        onCreateSheikhInvite(email, sheikhName, tribeName)
        showInviteDialog = false
      },
    )
  }

  revokeTarget?.let { inv ->
    ConfirmSensitiveDialog(
      title = "إلغاء دعوة الشيخ",
      message = "هل تريد إلغاء دعوة «${inv.staffName}» لتأسيس «${inv.tribeName.ifBlank { inv.tribeId }}»؟",
      confirmLabel = "إلغاء الدعوة",
      isDestructive = true,
      onConfirm = { onRevokeInvite(inv) },
      onDismiss = { revokeTarget = null },
    )
  }

  toggleStatusTarget?.let { target ->
    val willActivate = target.statusEnum != UserStatus.ACTIVE
    ConfirmSensitiveDialog(
      title = if (willActivate) "تفعيل حساب الشيخ" else "إيقاف حساب الشيخ",
      message = if (willActivate) {
        "هل تريد إعادة تفعيل دخول «${target.displayName}» (${target.email}) إلى ديوانه؟"
      } else {
        "سيتم إيقاف دخول «${target.displayName}» (${target.email}) مؤقتاً دون حذف أي بيانات لعشيرته."
      },
      confirmLabel = if (willActivate) "تفعيل" else "إيقاف مؤقت",
      isDestructive = !willActivate,
      onConfirm = { onToggleSheikhStatus(target, willActivate) },
      onDismiss = { toggleStatusTarget = null },
    )
  }
}

@Composable
private fun InviteSheikhDialog(
  isBusy: Boolean = false,
  onDismiss: () -> Unit,
  onConfirm: (email: String, sheikhName: String, tribeName: String) -> Unit,
) {
  var tribeName by remember { mutableStateOf("") }
  var sheikhName by remember { mutableStateOf("") }
  var email by remember { mutableStateOf("") }
  var err by remember { mutableStateOf<String?>(null) }

  GlassDialog(
    onDismissRequest = onDismiss,
    title = "دعوة شيخ وعشيرة جديدة",
    confirmButton = {
      GlassButton(
        onClick = {
          when {
            tribeName.trim().length < 2 -> err = "يرجى إدخال اسم العشيرة أو الديوان."
            sheikhName.trim().length < 2 -> err = "يرجى إدخال اسم الشيخ الكامل."
            !email.trim().contains("@") -> err = "يرجى إدخال بريد Google صحيح."
            else -> onConfirm(email.trim(), sheikhName.trim(), tribeName.trim())
          }
        },
        enabled = !isBusy,
        modifier = Modifier.testTag("invite_sheikh_confirm_button"),
      ) {
        Text("إرسال الدعوة")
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
        .weight(1f, fill = false)
        .verticalScroll(rememberScrollState()),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text(
        text = "سيحصل الشيخ المدعو على ديوان مستقل تماماً وله كامل الصلاحيات داخل عشيرته فقط.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      GlassInputField(
        value = tribeName,
        onValueChange = { tribeName = it; err = null },
        label = "اسم العشيرة أو الديوان",
        placeholder = "مثال: ديوان عشيرة البو ناصر",
        singleLine = true,
        modifier = Modifier.testTag("invite_sheikh_tribe_input"),
      )
      GlassInputField(
        value = sheikhName,
        onValueChange = { sheikhName = it; err = null },
        label = "اسم الشيخ الكامل",
        placeholder = "مثال: الشيخ خالد محمد",
        singleLine = true,
        modifier = Modifier.testTag("invite_sheikh_name_input"),
      )
      GlassInputField(
        value = email,
        onValueChange = { email = it; err = null },
        label = "بريد Google الخاص بالشيخ",
        placeholder = "sheikh@gmail.com",
        singleLine = true,
        modifier = Modifier.testTag("invite_sheikh_email_input"),
      )
      AnimatedVisibility(
        visible = err != null,
        enter = expandVertically(tween(AlSheikhMotion.FAST_MS)) + fadeIn(tween(AlSheikhMotion.FAST_MS)),
        exit = shrinkVertically(tween(AlSheikhMotion.FAST_MS)) + fadeOut(tween(120)),
      ) {
        if (err != null) {
          Text(err!!, color = StatusUnpaidText, style = MaterialTheme.typography.bodySmall)
        }
      }
    }
  }
}
