package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.DiwanCard
import com.example.ui.components.EmptyStateView
import com.example.ui.components.MinimalPill
import com.example.ui.components.MinimalSearchField
import com.example.ui.theme.GoldDeepText
import com.example.ui.theme.GoldSoftBg
import com.example.util.ClanFormatters
import com.example.viewmodel.DiwanWorkspaceData

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuditLogScreen(
  data: DiwanWorkspaceData,
  onBack: () -> Unit,
) {
  var searchQuery by remember { mutableStateOf("") }
  var entityFilter by remember { mutableStateOf<String?>(null) }
  var pageLimit by remember { mutableIntStateOf(30) }

  val normQ = ClanFormatters.normalizeArabic(searchQuery)
  val filteredLogs = remember(data.auditLogs, normQ, entityFilter) {
    data.auditLogs.filter { log ->
      (entityFilter == null || log.entityType == entityFilter) &&
        (normQ.isBlank() ||
          ClanFormatters.normalizeArabic(log.summary).contains(normQ) ||
          ClanFormatters.normalizeArabic(log.actorName).contains(normQ) ||
          log.actionType.lowercase().contains(searchQuery.trim().lowercase()))
    }
  }
  val visibleLogs = filteredLogs.take(pageLimit)

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    topBar = {
      Column(modifier = Modifier.background(MaterialTheme.colorScheme.surface)) {
        TopAppBar(
          title = { Text("سجل العمليات والتدقيق", fontWeight = FontWeight.Bold) },
          navigationIcon = {
            IconButton(onClick = onBack, modifier = Modifier.testTag("audit_back")) {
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
    Column(
      modifier = Modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .padding(innerPadding),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .background(MaterialTheme.colorScheme.surface)
          .padding(16.dp),
      ) {
        MinimalSearchField(
          value = searchQuery,
          onValueChange = { searchQuery = it },
          placeholder = "ابحث في السجل بالاسم أو الوصف أو العملية...",
          modifier = Modifier.testTag("audit_search_input"),
        )
        Spacer(Modifier.height(8.dp))
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          val categories = listOf(
            null to "الكل",
            "TRIBE" to "العشيرة",
            "MEMBER" to "الأفراد",
            "BRANCH" to "الأفخاذ",
            "FAMILY" to "العوائل",
            "CASE" to "الديات",
            "CASE_MEMBER" to "الحصص",
            "PAYMENT" to "المدفوعات",
            "USER" to "الفريق",
            "INVITE" to "الدعوات",
            "SYSTEM" to "النظام",
          )
          categories.forEach { (key, label) ->
            MinimalFilterChip(
              selected = entityFilter == key,
              onClick = { entityFilter = key },
              label = label,
            )
          }
        }
      }
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      if (visibleLogs.isEmpty()) {
        Column(modifier = Modifier.padding(16.dp)) {
          EmptyStateView(
            icon = Icons.Outlined.History,
            title = "سجل التدقيق فارغ",
            subtitle = "ستظهر هنا جميع العمليات الحساسة والتعديلات المالية تلقائياً وبشكل غير قابل للتعديل.",
          )
        }
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          items(visibleLogs, key = { it.id }) { log ->
            val isSensitive = log.actionType.contains("REVERSAL") ||
              log.actionType.contains("EXEMPT") ||
              log.actionType.contains("REFUSE") ||
              log.actionType.contains("EXCLUDE")
            DiwanCard(contentPadding = 14.dp) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                MinimalPill(
                  text = translateActionType(log.actionType),
                  containerColor = if (isSensitive) GoldSoftBg else MaterialTheme.colorScheme.primaryContainer,
                  contentColor = if (isSensitive) GoldDeepText else MaterialTheme.colorScheme.primary,
                )
                Text(
                  text = ClanFormatters.formatTimestamp(log.createdAt),
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Spacer(Modifier.height(8.dp))
              Text(
                text = log.summary,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
              )
              Spacer(Modifier.height(4.dp))
              Text(
                text = "بواسطة: ${log.actorName}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              if (!log.oldValue.isNullOrBlank() || !log.newValue.isNullOrBlank()) {
                Spacer(Modifier.height(6.dp))
                if (!log.oldValue.isNullOrBlank()) {
                  Text(
                    text = "السابق: ${log.oldValue}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                if (!log.newValue.isNullOrBlank()) {
                  Text(
                    text = "الجديد: ${log.newValue}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                  )
                }
              }
            }
          }
          if (filteredLogs.size > visibleLogs.size) {
            item {
              OutlinedButton(
                onClick = { pageLimit += 30 },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text("عرض المزيد (${filteredLogs.size - visibleLogs.size} متبقي)")
              }
            }
          }
        }
      }
    }
  }
}

private fun translateActionType(raw: String): String = when (raw) {
  "TRIBE_UPDATE" -> "تعديل هوية العشيرة"
  "BRANCH_ADD", "CREATE_BRANCH" -> "إضافة فخذ"
  "BRANCH_UPDATE", "UPDATE_BRANCH" -> "تعديل فخذ"
  "BRANCH_ARCHIVE" -> "أرشفة فخذ"
  "BRANCH_RESTORE" -> "استعادة فخذ"
  "FAMILY_ADD", "CREATE_FAMILY" -> "إضافة عائلة"
  "FAMILY_UPDATE", "UPDATE_FAMILY" -> "تعديل عائلة"
  "FAMILY_ARCHIVE" -> "أرشفة عائلة"
  "FAMILY_RESTORE" -> "استعادة عائلة"
  "MEMBER_ADD", "CREATE_MEMBER" -> "إضافة فرد"
  "MEMBER_UPDATE", "UPDATE_MEMBER" -> "تعديل فرد"
  "MEMBER_ARCHIVE", "ARCHIVE_MEMBER" -> "أرشفة فرد"
  "MEMBER_RESTORE", "RESTORE_MEMBER" -> "استعادة فرد"
  "CASE_CREATE", "CREATE_CASE" -> "إنشاء دية"
  "CASE_UPDATE" -> "تعديل بيانات دية"
  "CASE_CANCEL" -> "إلغاء دية غير محصّلة"
  "CASE_STATUS", "UPDATE_CASE_STATUS" -> "تغيير حالة دية"
  "CASE_MEMBER_INCLUDE" -> "إضافة مشمولين للدية"
  "CASE_MEMBER_EXCLUDE" -> "استبعاد من الدية"
  "MEMBER_REFUSE" -> "تسجيل امتناع عن الدفع"
  "MEMBER_STATUS_RESTORE" -> "إعادة شمول بالدية"
  "SHARE_UPDATE", "UPDATE_SHARE" -> "تعديل حصة"
  "PAYMENT_RECORD", "RECORD_PAYMENT" -> "تسجيل دفعة"
  "PAYMENT_REVERSE", "PAYMENT_REVERSAL" -> "عكس دفعة"
  "MEMBER_EXEMPT", "EXEMPT_MEMBER" -> "إعفاء إداري"
  "INVITE_CREATE", "INVITE_STAFF" -> "دعوة موظف"
  "INVITE_ACCEPT" -> "قبول دعوة وانضمام"
  "PERMISSION_UPDATE", "UPDATE_STAFF_PERMS" -> "تحديث صلاحيات"
  "INVITE_REVOKE", "REVOKE_INVITE" -> "إلغاء دعوة"
  "SETTINGS_UPDATE", "UPDATE_SETTINGS" -> "تحديث الإعدادات"
  "DEMO_SEED", "SEED_DEMO" -> "تحميل بيانات تجريبية"
  "DEMO_CLEAR", "CLEAR_DEMO" -> "حذف بيانات تجريبية"
  "BACKUP_RESTORE" -> "استعادة نسخة احتياطية"
  "SHEIKH_TRANSFER" -> "نقل صلاحيات الشيخ والملكية"
  "SHEIKH_INVITE_CREATE" -> "دعوة شيخ وتأسيس ديوان"
  "SHEIKH_STATUS_UPDATE" -> "تعديل حالة حساب شيخ"
  else -> raw
}
