package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.ContentCopy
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.MemberStatus
import com.example.ui.components.DiwanCard
import com.example.ui.components.EmptyStateView
import com.example.ui.components.MinimalSearchField
import com.example.util.ClanFormatters
import com.example.viewmodel.DiwanWorkspaceData

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DirectoryScreen(
  data: DiwanWorkspaceData,
  onBack: () -> Unit,
  onOpenMemberDetail: (String) -> Unit,
  onShowCopied: (String) -> Unit,
) {
  val context = LocalContext.current
  val clipboard = LocalClipboardManager.current
  var query by remember { mutableStateOf("") }
  var selectedBranchId by remember { mutableStateOf<String?>(null) }
  var selectedFamilyId by remember { mutableStateOf<String?>(null) }
  var pageLimit by remember { mutableIntStateOf(30) }

  val normQ = ClanFormatters.normalizeArabic(query)
  val contacts = remember(data.members, normQ, selectedBranchId, selectedFamilyId) {
    data.members.filter { m ->
      m.status == MemberStatus.ACTIVE.name &&
        (m.primaryPhone.isNotBlank() || !m.secondaryPhone.isNullOrBlank()) &&
        (selectedBranchId == null || m.branchId == selectedBranchId) &&
        (selectedFamilyId == null || m.familyId == selectedFamilyId) &&
        (normQ.isBlank() ||
          ClanFormatters.normalizeArabic(m.fullLineageName).contains(normQ) ||
          m.primaryPhone.contains(query.trim()) ||
          (m.secondaryPhone?.contains(query.trim()) == true) ||
          m.membershipNumber.lowercase().contains(query.trim().lowercase()))
    }.sortedBy { it.fullLineageName }
  }
  val visibleContacts = contacts.take(pageLimit)

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    topBar = {
      Column(modifier = Modifier.background(MaterialTheme.colorScheme.surface)) {
        TopAppBar(
          title = { Text("دليل أرقام التواصل", fontWeight = FontWeight.Bold) },
          navigationIcon = {
            IconButton(onClick = onBack, modifier = Modifier.testTag("directory_back")) {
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
          .padding(horizontal = 16.dp, vertical = 12.dp),
      ) {
        MinimalSearchField(
          value = query,
          onValueChange = { query = it },
          placeholder = "ابحث بالاسم أو رقم الهاتف أو العضوية...",
          modifier = Modifier.testTag("directory_search_input"),
        )
      }
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      val visibleBranches = data.branches.filter { !it.archived || it.id == selectedBranchId }
      if (visibleBranches.isNotEmpty()) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          MinimalFilterChip(
            selected = selectedBranchId == null,
            onClick = {
              selectedBranchId = null
              selectedFamilyId = null
            },
            label = "الكل (${contacts.size})",
          )
          visibleBranches.forEach { br ->
            MinimalFilterChip(
              selected = selectedBranchId == br.id,
              onClick = {
                selectedBranchId = if (selectedBranchId == br.id) null else br.id
                selectedFamilyId = null
              },
              label = br.name,
            )
          }
          if (selectedBranchId != null) {
            data.families
              .filter { it.branchId == selectedBranchId && (!it.archived || it.id == selectedFamilyId) }
              .forEach { fam ->
                MinimalFilterChip(
                  selected = selectedFamilyId == fam.id,
                  onClick = {
                    selectedFamilyId = if (selectedFamilyId == fam.id) null else fam.id
                  },
                  label = fam.name,
                )
              }
          }
        }
      }

      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (visibleContacts.isEmpty()) {
          item {
            EmptyStateView(
              icon = Icons.Outlined.Contacts,
              title = "لا توجد أرقام تواصل مطابقة",
              subtitle = "أضف أفراد العشيرة لعرض أرقام الهواتف هنا للمستخدمين المخوّلين فقط.",
            )
          }
        } else {
          items(visibleContacts, key = { it.id }) { m ->
            val brName = data.branchesById[m.branchId]?.name ?: "-"
            val famName = data.familiesById[m.familyId]?.name ?: "-"
            val contactPhone = m.primaryPhone.ifBlank { m.secondaryPhone.orEmpty() }
            DiwanCard(onClick = { onOpenMemberDetail(m.id) }, contentPadding = 14.dp) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(m.fullLineageName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                  Text(
                    "$brName • $famName • ${m.membershipNumber}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Spacer(Modifier.height(4.dp))
                  Text(
                    contactPhone,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                  )
                }
                Row {
                  IconButton(
                    onClick = {
                      clipboard.setText(AnnotatedString(contactPhone))
                      onShowCopied("تم نسخ رقم ${m.fullLineageName}")
                    },
                    modifier = Modifier.minimumInteractiveComponentSize(),
                  ) {
                    Icon(
                      Icons.Outlined.ContentCopy,
                      contentDescription = "نسخ الرقم",
                      tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  IconButton(
                    onClick = {
                      val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$contactPhone"))
                      context.startActivity(intent)
                    },
                    modifier = Modifier.minimumInteractiveComponentSize(),
                  ) {
                    Icon(
                      Icons.Outlined.Call,
                      contentDescription = "اتصال مباشر",
                      tint = MaterialTheme.colorScheme.primary,
                    )
                  }
                }
              }
            }
          }
          if (contacts.size > visibleContacts.size) {
            item {
              OutlinedButton(
                onClick = { pageLimit += 30 },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text("عرض المزيد (${contacts.size - visibleContacts.size} متبقي)")
              }
            }
          }
        }
      }
    }
  }
}
