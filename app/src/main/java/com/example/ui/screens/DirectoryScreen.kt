package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.MemberStatus
import com.example.ui.components.DiwanCard
import com.example.ui.components.EmptyStateView
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonTone
import com.example.ui.components.GlassToolbar
import com.example.ui.components.LiquidGlassAmbientBackground
import com.example.ui.components.MinimalPill
import com.example.ui.components.MinimalSearchField
import com.example.ui.components.staggeredEntrance
import com.example.ui.theme.GoldDeepText
import com.example.ui.theme.GoldSoftBg
import com.example.ui.theme.LocalLiquidGlassPalette
import com.example.ui.theme.StatusPaidBg
import com.example.ui.theme.StatusPaidText
import com.example.util.ClanFormatters
import com.example.viewmodel.DiwanWorkspaceData

@Composable
fun DirectoryScreen(
  data: DiwanWorkspaceData,
  onBack: () -> Unit,
  onOpenMemberDetail: (String) -> Unit,
  onShowCopied: (String) -> Unit,
) {
  val context = LocalContext.current
  val glass = LocalLiquidGlassPalette.current
  @Suppress("DEPRECATION")
  val clipboard = LocalClipboardManager.current
  var query by remember { mutableStateOf("") }
  var selectedBranchId by remember { mutableStateOf<String?>(null) }
  var selectedFamilyId by remember { mutableStateOf<String?>(null) }
  var pageLimit by remember { mutableIntStateOf(30) }
  val adultThreshold = ClanFormatters.effectiveAdultAgeThreshold(data.settings.adultAgeThreshold)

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

  LiquidGlassAmbientBackground {
    Scaffold(
      containerColor = Color.Transparent,
      contentWindowInsets = WindowInsets(0, 0, 0, 0),
      topBar = {
        GlassToolbar(
          title = "دليل أرقام التواصل",
          onBack = onBack,
          backTestTag = "directory_back",
        )
      },
    ) { innerPadding ->
      Column(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .background(glass.glassElevated)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
          MinimalSearchField(
            value = query,
            onValueChange = { query = it },
            placeholder = "ابحث بالاسم أو رقم الهاتف أو العضوية...",
            modifier = Modifier.testTag("directory_search_input"),
          )
        }
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(0.8.dp)
            .background(glass.specularBottomRim),
        )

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
          itemsIndexed(visibleContacts, key = { _, m -> m.id }) { idx, m ->
            val brName = data.branchesById[m.branchId]?.name ?: "-"
            val famName = data.familiesById[m.familyId]?.name ?: "-"
            val contactPhone = m.primaryPhone.ifBlank { m.secondaryPhone.orEmpty() }
            val hasKnownBirth = ClanFormatters.hasKnownBirthDate(m.birthDateMillis)
            val isAdult = ClanFormatters.isAdult(m.birthDateMillis, adultThreshold)
            val ageLabel = if (hasKnownBirth) {
              ClanFormatters.formatAgeLabel(m.birthDateMillis, adultThreshold)
            } else {
              "غير محدد التاريخ"
            }
            val initialChar = m.fullLineageName.firstOrNull()?.toString() ?: "ف"

            DiwanCard(
              modifier = Modifier.staggeredEntrance(idx),
              onClick = { onOpenMemberDetail(m.id) },
              contentPadding = 14.dp,
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(
                  modifier = Modifier.weight(1f),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Surface(
                    shape = CircleShape,
                    color = glass.accentSoftBg,
                    border = BorderStroke(0.85.dp, glass.accentTint.copy(alpha = 0.28f)),
                    modifier = Modifier.size(40.dp),
                  ) {
                    Box(contentAlignment = Alignment.Center) {
                      Text(
                        text = initialChar,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = glass.accentTint,
                      )
                    }
                  }
                  Spacer(Modifier.width(12.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      m.fullLineageName,
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Bold,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      "$brName • $famName • ${m.membershipNumber}",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                      horizontalArrangement = Arrangement.spacedBy(8.dp),
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Text(
                        contactPhone,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                      )
                      MinimalPill(
                        text = ageLabel,
                        containerColor = when {
                          !hasKnownBirth -> MaterialTheme.colorScheme.surfaceContainerLow
                          isAdult -> StatusPaidBg
                          else -> GoldSoftBg
                        },
                        contentColor = when {
                          !hasKnownBirth -> MaterialTheme.colorScheme.onSurfaceVariant
                          isAdult -> StatusPaidText
                          else -> GoldDeepText
                        },
                      )
                    }
                  }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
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
                      modifier = Modifier.size(18.dp),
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
                      modifier = Modifier.size(20.dp),
                    )
                  }
                }
              }
            }
          }
          if (contacts.size > visibleContacts.size) {
            item {
              GlassButton(
                onClick = { pageLimit += 30 },
                tone = GlassButtonTone.TONAL,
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
}
