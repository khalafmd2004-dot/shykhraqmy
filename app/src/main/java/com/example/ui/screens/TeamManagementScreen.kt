package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.InviteStatus
import com.example.model.StaffInvite
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.model.UserStatus
import com.example.ui.components.ConfirmSensitiveDialog
import com.example.ui.components.DiwanCard
import com.example.ui.components.EmptyStateView
import com.example.ui.components.MinimalPill
import com.example.ui.components.SectionHeader
import com.example.ui.theme.GoldDeepText
import com.example.ui.theme.GoldSoftBg
import com.example.ui.theme.StatusPaidBg
import com.example.ui.theme.StatusPaidText
import com.example.ui.theme.StatusUnpaidBg
import com.example.ui.theme.StatusUnpaidText
import com.example.viewmodel.DiwanViewModel
import com.example.viewmodel.DiwanWorkspaceData

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeamManagementScreen(
  data: DiwanWorkspaceData,
  viewModel: DiwanViewModel,
  isBusy: Boolean,
  onBack: () -> Unit,
) {
  val isSheikh = data.profile?.isSheikhRole == true
  var showInviteDialog by remember { mutableStateOf(false) }
  var editingStaff by remember { mutableStateOf<UserProfile?>(null) }
  var revokeTarget by remember { mutableStateOf<StaffInvite?>(null) }

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    topBar = {
      Column(modifier = Modifier.background(MaterialTheme.colorScheme.surface)) {
        TopAppBar(
          title = { Text("إدارة فريق العمل والصلاحيات", fontWeight = FontWeight.Bold) },
          navigationIcon = {
            IconButton(onClick = onBack, modifier = Modifier.testTag("team_back")) {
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
    floatingActionButton = {
      if (isSheikh) {
        FloatingActionButton(
          onClick = { showInviteDialog = true },
          containerColor = MaterialTheme.colorScheme.primary,
          contentColor = MaterialTheme.colorScheme.onPrimary,
          modifier = Modifier.testTag("invite_staff_fab"),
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
        .background(MaterialTheme.colorScheme.background)
        .padding(innerPadding),
      contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 88.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        DiwanCard {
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
          Spacer(Modifier.height(10.dp))
          OutlinedButton(
            onClick = { viewModel.syncWorkspaceStaff(data) },
            enabled = !isBusy,
            shape = RoundedCornerShape(10.dp),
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
        items(data.teamProfiles, key = { it.id }) { prof ->
          val isSelfSheikh = prof.roleEnum == UserRole.SHEIKH
          val isActive = prof.statusEnum == UserStatus.ACTIVE
          DiwanCard(contentPadding = 14.dp) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(prof.displayName.ifBlank { prof.email }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(prof.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
              MinimalPill(
                text = if (isSelfSheikh) "الشيخ" else prof.statusEnum.arabicLabel,
                containerColor = if (isSelfSheikh) GoldSoftBg else if (isActive) StatusPaidBg else StatusUnpaidBg,
                contentColor = if (isSelfSheikh) GoldDeepText else if (isActive) StatusPaidText else StatusUnpaidText,
              )
            }
            Spacer(Modifier.height(8.dp))
            if (isSelfSheikh) {
              Text("صلاحية كاملة على جميع أقسام الديوان وإدارة المستخدمين", style = MaterialTheme.typography.bodySmall)
            } else {
              val perms = buildList {
                if (prof.canManageMembers) add("إدارة الأفراد")
                if (prof.canManageCases) add("إدارة الديات")
                if (prof.canRecordPayments) add("تسجيل المدفوعات")
                if (prof.canViewReports) add("عرض التقارير")
              }
              Text(
                text = if (perms.isEmpty()) "بدون صلاحيات نشطة" else "الصلاحيات: ${perms.joinToString(" • ")}",
                style = MaterialTheme.typography.bodySmall,
              )
              Spacer(Modifier.height(8.dp))
              OutlinedButton(
                onClick = { editingStaff = prof },
                shape = RoundedCornerShape(10.dp),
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
        items(pendingInvites, key = { "inv_${it.id}" }) { inv ->
          DiwanCard(contentPadding = 14.dp) {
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

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = MaterialTheme.colorScheme.surface,
    title = { Text("دعوة موظف إدارة", fontWeight = FontWeight.Bold) },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it; err = null },
          label = { Text("الاسم الكامل للموظف") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("invite_name_input"),
        )
        OutlinedTextField(
          value = email,
          onValueChange = { email = it; err = null },
          label = { Text("البريد الإلكتروني (Google)") },
          placeholder = { Text("example@gmail.com") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("invite_email_input"),
        )
        Text("الصلاحيات الممنوحة:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        PermissionCheckboxRow("إدارة الأفراد والعوائل والأفخاذ", canMem) { canMem = it }
        PermissionCheckboxRow("إنشاء وإدارة قضايا الديات", canCases) { canCases = it }
        PermissionCheckboxRow("تسجيل المدفوعات", canPay) { canPay = it }
        PermissionCheckboxRow("عرض وتصدير التقارير", canRep) { canRep = it }
        if (err != null) {
          Text(err!!, color = StatusUnpaidText, style = MaterialTheme.typography.bodySmall)
        }
      }
    },
    confirmButton = {
      Button(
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
    dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } },
  )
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

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = MaterialTheme.colorScheme.surface,
    title = { Text("تعديل صلاحيات ${staff.displayName}", fontWeight = FontWeight.Bold) },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("حالة الحساب (نشط)", fontWeight = FontWeight.Medium)
          Switch(checked = active, onCheckedChange = { active = it })
        }
        PermissionCheckboxRow("إدارة الأفراد والعوائل والأفخاذ", canMem) { canMem = it }
        PermissionCheckboxRow("إنشاء وإدارة قضايا الديات", canCases) { canCases = it }
        PermissionCheckboxRow("تسجيل المدفوعات", canPay) { canPay = it }
        PermissionCheckboxRow("عرض وتصدير التقارير", canRep) { canRep = it }
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirm(active, canMem, canCases, canPay, canRep) },
        enabled = !isBusy,
        modifier = Modifier.testTag("edit_staff_save_button"),
      ) {
        Text("حفظ التغييرات")
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } },
  )
}

@Composable
private fun PermissionCheckboxRow(
  label: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Checkbox(checked = checked, onCheckedChange = onCheckedChange)
    Text(label, style = MaterialTheme.typography.bodyMedium)
  }
}
