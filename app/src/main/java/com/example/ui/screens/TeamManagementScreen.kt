package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.InviteStatus
import com.example.model.StaffInvite
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.model.UserStatus
import com.example.ui.components.AlSheikhMotion
import com.example.ui.components.ConfirmSensitiveDialog
import com.example.ui.components.DiwanCard
import com.example.ui.components.DiwanTonalWell
import com.example.ui.components.EmptyStateView
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonTone
import com.example.ui.components.GlassDialog
import com.example.ui.components.GlassInputField
import com.example.ui.components.GlassToolbar
import com.example.ui.components.LiquidGlassAmbientBackground
import com.example.ui.components.MinimalPill
import com.example.ui.components.SectionHeader
import com.example.ui.components.staggeredEntrance
import com.example.ui.theme.GoldDeepText
import com.example.ui.theme.GoldSoftBg
import com.example.ui.theme.LocalLiquidGlassPalette
import com.example.ui.theme.StatusPaidBg
import com.example.ui.theme.StatusPaidText
import com.example.ui.theme.StatusUnpaidBg
import com.example.ui.theme.StatusUnpaidText
import com.example.viewmodel.DiwanViewModel
import com.example.viewmodel.DiwanWorkspaceData

@Composable
fun TeamManagementScreen(
  data: DiwanWorkspaceData,
  viewModel: DiwanViewModel,
  isBusy: Boolean,
  onBack: () -> Unit,
) {
  val glass = LocalLiquidGlassPalette.current
  val isSheikh = data.profile?.isSheikhRole == true
  var showInviteDialog by remember { mutableStateOf(false) }
  var editingStaff by remember { mutableStateOf<UserProfile?>(null) }
  var revokeTarget by remember { mutableStateOf<StaffInvite?>(null) }

  LiquidGlassAmbientBackground {
    Scaffold(
      containerColor = Color.Transparent,
      contentWindowInsets = WindowInsets(0, 0, 0, 0),
      topBar = {
        GlassToolbar(
          title = "إدارة فريق العمل والصلاحيات",
          onBack = onBack,
          backTestTag = "team_back",
        )
      },
      floatingActionButton = {
        if (isSheikh) {
          FloatingActionButton(
            onClick = { showInviteDialog = true },
            shape = RoundedCornerShape(18.dp),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 8.dp),
            modifier = Modifier
              .border(1.dp, glass.specularTopRim, RoundedCornerShape(18.dp))
              .testTag("invite_staff_fab"),
          ) {
            Icon(Icons.Outlined.PersonAdd, contentDescription = "دعوة موظف إدارة")
          }
        }
      },
    ) { innerPadding ->
    if (!isSheikh) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding)
          .padding(16.dp),
      ) {
        EmptyStateView(
          icon = Icons.Outlined.Lock,
          title = "صلاحية حصرية للشيخ",
          subtitle = "إدارة الموظفين وتعديل الصلاحيات متاحة لحساب الشيخ فقط.",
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
        DiwanTonalWell(contentPadding = 16.dp, modifier = Modifier.staggeredEntrance(0)) {
          Text(
            "نظام الصلاحيات المخصص للشيخ والإدارة",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )
          Spacer(Modifier.height(4.dp))
          Text(
            "التسجيل العام مغلق. لدخول موظف إدارة جديد، أضف بريده الإلكتروني (Google) وحدد صلاحياته بدقة.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(Modifier.height(12.dp))
          GlassButton(
            onClick = { viewModel.syncWorkspaceStaff(data) },
            enabled = !isBusy,
            tone = GlassButtonTone.TONAL,
            modifier = Modifier.fillMaxWidth().testTag("sync_staff_button"),
          ) {
            Icon(Icons.Outlined.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("مزامنة صلاحيات الفريق على كافة السجلات")
          }
        }
      }

      item {
        SectionHeader(title = "أعضاء الإدارة الحاليون (${data.teamProfiles.size})")
      }
      if (data.teamProfiles.isEmpty()) {
        item {
          EmptyStateView(
            icon = Icons.Outlined.AdminPanelSettings,
            title = "لا يوجد موظفو إدارة حالياً",
            subtitle = "اضغط على زر الإضافة لدعوة موظف إدارة وتحديد صلاحياته.",
          )
        }
      } else {
        itemsIndexed(data.teamProfiles, key = { _, p -> p.id }) { idx, prof ->
          val isSelfSheikh = prof.roleEnum == UserRole.SHEIKH
          val isActive = prof.statusEnum == UserStatus.ACTIVE
          val labelName = prof.displayName.ifBlank { prof.email }
          val initialChar = labelName.firstOrNull()?.toString() ?: "م"
          DiwanCard(contentPadding = 14.dp, modifier = Modifier.staggeredEntrance(idx)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                Surface(
                  shape = CircleShape,
                  color = if (isSelfSheikh) glass.accentSoftBg else glass.glassSubtle,
                  border = BorderStroke(
                    0.8.dp,
                    if (isSelfSheikh) glass.accentTint.copy(alpha = 0.28f) else glass.glassBorder,
                  ),
                  modifier = Modifier.size(40.dp),
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Text(
                      text = initialChar,
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Bold,
                      color = if (isSelfSheikh) glass.accentTint else MaterialTheme.colorScheme.primary,
                    )
                  }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(labelName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                  Text(prof.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
              }
              Spacer(Modifier.width(8.dp))
              MinimalPill(
                text = if (isSelfSheikh) "الشيخ" else prof.statusEnum.arabicLabel,
                containerColor = if (isSelfSheikh) GoldSoftBg else if (isActive) StatusPaidBg else StatusUnpaidBg,
                contentColor = if (isSelfSheikh) GoldDeepText else if (isActive) StatusPaidText else StatusUnpaidText,
              )
            }
            Spacer(Modifier.height(10.dp))
            if (isSelfSheikh) {
              DiwanTonalWell(contentPadding = 10.dp) {
                Text("صلاحية كاملة على جميع أقسام الديوان وإدارة المستخدمين", style = MaterialTheme.typography.bodySmall)
              }
            } else {
              val perms = buildList {
                if (prof.canManageMembers) add("إدارة الأفراد")
                if (prof.canManageCases) add("إدارة الديات")
                if (prof.canRecordPayments) add("تسجيل المدفوعات")
                if (prof.canViewReports) add("عرض التقارير")
              }
              DiwanTonalWell(contentPadding = 10.dp) {
                Text(
                  text = if (perms.isEmpty()) "بدون صلاحيات نشطة" else "الصلاحيات: ${perms.joinToString(" • ")}",
                  style = MaterialTheme.typography.bodySmall,
                )
              }
              Spacer(Modifier.height(10.dp))
              GlassButton(
                onClick = { editingStaff = prof },
                tone = GlassButtonTone.TONAL,
                modifier = Modifier.testTag("edit_staff_${prof.id}"),
              ) {
                Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("تعديل الصلاحيات والحالة")
              }
            }
          }
        }
      }

      val pendingInvites = data.staffInvites.filter { it.status == InviteStatus.PENDING.name }
      if (pendingInvites.isNotEmpty()) {
        item {
          SectionHeader(title = "الدعوات المعلقة (${pendingInvites.size})")
        }
        itemsIndexed(pendingInvites, key = { _, inv -> "inv_${inv.id}" }) { idx, inv ->
          DiwanCard(contentPadding = 14.dp, modifier = Modifier.staggeredEntrance(idx)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(inv.staffName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(inv.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
              IconButton(
                onClick = { revokeTarget = inv },
                modifier = Modifier.testTag("revoke_invite_${inv.id}"),
              ) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = "إلغاء الدعوة", tint = StatusUnpaidText)
              }
            }
          }
        }
      }
    }
    }
  }

  if (showInviteDialog) {
    InviteStaffDialog(
      isBusy = isBusy,
      onDismiss = { showInviteDialog = false },
      onConfirm = { email, name, m, c, p, r ->
        viewModel.createStaffInvite(data, email, name, m, c, p, r)
        showInviteDialog = false
      },
    )
  }

  editingStaff?.let { target ->
    EditStaffPermissionsDialog(
      staff = target,
      isBusy = isBusy,
      onDismiss = { editingStaff = null },
      onConfirm = { active, m, c, p, r ->
        viewModel.updateStaffPermissions(data, target, active, m, c, p, r)
        editingStaff = null
      },
    )
  }

  revokeTarget?.let { inv ->
    ConfirmSensitiveDialog(
      title = "إلغاء الدعوة",
      message = "هل تريد إلغاء دعوة «${inv.staffName}» (${inv.email})؟ لن يتمكن من الدخول ما لم ترسل دعوة جديدة.",
      confirmLabel = "إلغاء الدعوة",
      isDestructive = true,
      onConfirm = { viewModel.revokeInvite(data, inv) },
      onDismiss = { revokeTarget = null },
    )
  }
}

@Composable
private fun InviteStaffDialog(
  isBusy: Boolean = false,
  onDismiss: () -> Unit,
  onConfirm: (email: String, name: String, canMem: Boolean, canCases: Boolean, canPay: Boolean, canRep: Boolean) -> Unit,
) {
  var email by remember { mutableStateOf("") }
  var name by remember { mutableStateOf("") }
  var canMem by remember { mutableStateOf(true) }
  var canCases by remember { mutableStateOf(false) }
  var canPay by remember { mutableStateOf(true) }
  var canRep by remember { mutableStateOf(true) }
  var err by remember { mutableStateOf<String?>(null) }

  GlassDialog(
    onDismissRequest = onDismiss,
    title = "دعوة موظف إدارة",
    confirmButton = {
      GlassButton(
        onClick = {
          if (name.trim().isBlank() || !email.contains("@")) {
            err = "يرجى إدخال اسم وبريد إلكتروني صحيح."
          } else {
            onConfirm(email.trim(), name.trim(), canMem, canCases, canPay, canRep)
          }
        },
        modifier = Modifier.testTag("invite_confirm_button"),
        enabled = !isBusy,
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
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      GlassInputField(
        value = name,
        onValueChange = { name = it; err = null },
        label = "الاسم الكامل للموظف",
        singleLine = true,
        modifier = Modifier.testTag("invite_name_input"),
      )
      GlassInputField(
        value = email,
        onValueChange = { email = it; err = null },
        label = "البريد الإلكتروني (Google)",
        placeholder = "example@gmail.com",
        singleLine = true,
        modifier = Modifier.testTag("invite_email_input"),
      )
      Text("الصلاحيات الممنوحة:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
      PermissionCheckboxRow("إدارة الأفراد والعوائل والأفخاذ", canMem) { canMem = it }
      PermissionCheckboxRow("إنشاء وإدارة قضايا الديات", canCases) { canCases = it }
      PermissionCheckboxRow("تسجيل المدفوعات", canPay) { canPay = it }
      PermissionCheckboxRow("عرض وتصدير التقارير", canRep) { canRep = it }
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

@Composable
private fun EditStaffPermissionsDialog(
  staff: UserProfile,
  isBusy: Boolean = false,
  onDismiss: () -> Unit,
  onConfirm: (active: Boolean, canMem: Boolean, canCases: Boolean, canPay: Boolean, canRep: Boolean) -> Unit,
) {
  var active by remember { mutableStateOf(staff.statusEnum == UserStatus.ACTIVE) }
  var canMem by remember { mutableStateOf(staff.canManageMembers) }
  var canCases by remember { mutableStateOf(staff.canManageCases) }
  var canPay by remember { mutableStateOf(staff.canRecordPayments) }
  var canRep by remember { mutableStateOf(staff.canViewReports) }

  GlassDialog(
    onDismissRequest = onDismiss,
    title = "تعديل صلاحيات ${staff.displayName}",
    confirmButton = {
      GlassButton(
        onClick = { onConfirm(active, canMem, canCases, canPay, canRep) },
        enabled = !isBusy,
        modifier = Modifier.testTag("edit_staff_save_button"),
      ) {
        Text("حفظ التغييرات")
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
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      DiwanTonalWell(contentPadding = 10.dp) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("حالة الحساب (نشط)", fontWeight = FontWeight.Medium)
          Switch(checked = active, onCheckedChange = { active = it })
        }
      }
      PermissionCheckboxRow("إدارة الأفراد والعوائل والأفخاذ", canMem) { canMem = it }
      PermissionCheckboxRow("إنشاء وإدارة قضايا الديات", canCases) { canCases = it }
      PermissionCheckboxRow("تسجيل المدفوعات", canPay) { canPay = it }
      PermissionCheckboxRow("عرض وتصدير التقارير", canRep) { canRep = it }
    }
  }
}

@Composable
private fun PermissionCheckboxRow(
  label: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(10.dp))
      .clickable { onCheckedChange(!checked) },
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Checkbox(checked = checked, onCheckedChange = onCheckedChange)
    Text(label, style = MaterialTheme.typography.bodyMedium)
  }
}
