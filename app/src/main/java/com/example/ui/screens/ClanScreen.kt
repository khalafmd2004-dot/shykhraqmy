package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Diversity3
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.Branch
import com.example.model.Family
import com.example.model.Member
import com.example.model.MemberStatus
import com.example.ui.components.ConfirmSensitiveDialog
import com.example.ui.components.DiwanCard
import com.example.ui.components.EmptyStateView
import com.example.ui.components.MinimalPill
import com.example.ui.components.MinimalSearchField
import com.example.ui.theme.GoldDeepText
import com.example.ui.theme.GoldSoftBg
import com.example.ui.theme.StatusExemptBg
import com.example.ui.theme.StatusExemptText
import com.example.ui.theme.StatusPaidBg
import com.example.ui.theme.StatusPaidText
import com.example.ui.theme.StatusPartialBg
import com.example.ui.theme.StatusPartialText
import com.example.util.ClanFormatters
import com.example.viewmodel.DiwanViewModel
import com.example.viewmodel.DiwanWorkspaceData

enum class ClanTabMode(val label: String) {
  BRANCHES("الأفخاذ"),
  FAMILIES("العوائل"),
  MEMBERS("الأفراد"),
}

@Composable
fun ClanScreen(
  data: DiwanWorkspaceData,
  viewModel: DiwanViewModel,
  isBusy: Boolean = false,
  initialBranchFilterId: String? = null,
  initialFamilyFilterId: String? = null,
  initialTab: ClanTabMode = ClanTabMode.MEMBERS,
  lockedStructureOnly: Boolean = false,
  lockedMembersOnly: Boolean = false,
  openAddMemberOnLaunch: Boolean = false,
  onConsumedLaunchAction: () -> Unit = {},
  onOpenMemberDetail: (String) -> Unit,
  onJumpToFamilyMembers: ((String, String) -> Unit)? = null,
) {
  var selectedTab by remember(initialTab, lockedStructureOnly, lockedMembersOnly) {
    mutableStateOf(
      when {
        lockedMembersOnly -> ClanTabMode.MEMBERS
        lockedStructureOnly && initialTab == ClanTabMode.MEMBERS -> ClanTabMode.BRANCHES
        else -> initialTab
      }
    )
  }
  var selectedBranchId by remember(initialBranchFilterId) { mutableStateOf(initialBranchFilterId) }
  var selectedFamilyId by remember(initialFamilyFilterId) { mutableStateOf(initialFamilyFilterId) }
  var searchQuery by remember { mutableStateOf("") }
  var ageFilter by remember { mutableStateOf("ALL") } // ALL, ADULT, MINOR, UNKNOWN
  var statusFilter by remember { mutableStateOf("ACTIVE") } // ACTIVE, ARCHIVED, ALL
  var showArchivedBranches by remember { mutableStateOf(false) }
  var showArchivedFamilies by remember { mutableStateOf(false) }
  var sortOrder by remember { mutableStateOf("RECENT") } // RECENT, NAME, AGE
  var pageLimit by remember { mutableIntStateOf(25) }

  var showAddBranchDialog by remember { mutableStateOf(false) }
  var editingBranch by remember { mutableStateOf<Branch?>(null) }
  var archiveBranchTarget by remember { mutableStateOf<Branch?>(null) }
  var showAddFamilyDialog by remember { mutableStateOf(false) }
  var editingFamily by remember { mutableStateOf<Family?>(null) }
  var archiveFamilyTarget by remember { mutableStateOf<Family?>(null) }
  var showMemberDialog by remember(openAddMemberOnLaunch) { mutableStateOf(openAddMemberOnLaunch) }
  var editingMember by remember { mutableStateOf<Member?>(null) }

  val canManage = data.profile?.effectiveCanManageMembers == true
  val adultThreshold = data.settings.adultAgeThreshold.toInt().coerceIn(10, 30)

  val structureTabs = remember(lockedStructureOnly) {
    if (lockedStructureOnly) listOf(ClanTabMode.BRANCHES, ClanTabMode.FAMILIES)
    else ClanTabMode.entries.toList()
  }

  Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
    Column(modifier = Modifier.fillMaxSize()) {
      // Minimal Filter & Search Header
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .background(MaterialTheme.colorScheme.surface)
          .padding(horizontal = 16.dp, vertical = 12.dp),
      ) {
        if (!lockedMembersOnly) {
          SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            structureTabs.forEachIndexed { index, tab ->
              SegmentedButton(
                selected = selectedTab == tab,
                onClick = { selectedTab = tab },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = structureTabs.size),
                colors = SegmentedButtonDefaults.colors(
                  activeContainerColor = MaterialTheme.colorScheme.primary,
                  activeContentColor = MaterialTheme.colorScheme.onPrimary,
                  inactiveContainerColor = MaterialTheme.colorScheme.surface,
                  inactiveContentColor = MaterialTheme.colorScheme.onSurface,
                ),
                modifier = Modifier.testTag("clan_tab_${tab.name.lowercase()}"),
              ) {
                Text(tab.label, style = MaterialTheme.typography.labelLarge)
              }
            }
          }
          Spacer(Modifier.height(10.dp))
        }
        MinimalSearchField(
          value = searchQuery,
          onValueChange = { searchQuery = it },
          placeholder = when (selectedTab) {
            ClanTabMode.BRANCHES -> "ابحث في الأفخاذ..."
            ClanTabMode.FAMILIES -> "ابحث في العوائل..."
            ClanTabMode.MEMBERS -> "ابحث بالاسم، الأب، الجد، الهاتف، العضوية..."
          },
          modifier = Modifier.testTag("clan_search_input"),
        )
      }
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      when (selectedTab) {
        ClanTabMode.BRANCHES -> {
          val normQ = ClanFormatters.normalizeArabic(searchQuery)
          val archivedBranchesCount = remember(data.branches) { data.branches.count { it.archived } }
          val filteredBranches = remember(data.branches, showArchivedBranches, normQ) {
            data.branches.filter { br ->
              (showArchivedBranches || !br.archived) &&
                (normQ.isBlank() || ClanFormatters.normalizeArabic(br.name).contains(normQ))
            }
          }
          Column(modifier = Modifier.fillMaxSize()) {
            if (archivedBranchesCount > 0 || showArchivedBranches) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .horizontalScroll(rememberScrollState())
                  .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                MinimalFilterChip(
                  selected = !showArchivedBranches,
                  onClick = { showArchivedBranches = false },
                  label = "النشطة (${data.branches.size - archivedBranchesCount})",
                )
                MinimalFilterChip(
                  selected = showArchivedBranches,
                  onClick = { showArchivedBranches = !showArchivedBranches },
                  label = "عرض المؤرشفة ($archivedBranchesCount)",
                )
              }
            }
            LazyColumn(
              modifier = Modifier.fillMaxSize(),
              contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 88.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              if (filteredBranches.isEmpty()) {
                item {
                  EmptyStateView(
                    icon = Icons.Outlined.AccountTree,
                    title = "لا توجد أفخاذ مضافة",
                    subtitle = "ابدأ بإضافة أفخاذ العشيرة لربط العوائل والأفراد بها.",
                    actionLabel = if (canManage) "إضافة فخذ جديد" else null,
                    onAction = if (canManage) { { showAddBranchDialog = true } } else null,
                  )
                }
              } else {
                items(filteredBranches, key = { it.id }) { branch ->
                  val famCount = data.families.count { it.branchId == branch.id && !it.archived }
                  val branchMembers = data.members.filter { it.branchId == branch.id && it.status == MemberStatus.ACTIVE.name }
                  val adultCount = branchMembers.count { ClanFormatters.isAdult(it.birthDateMillis, adultThreshold) }
                  DiwanCard(
                    onClick = {
                      selectedBranchId = branch.id
                      selectedFamilyId = null
                      selectedTab = ClanTabMode.FAMILIES
                    },
                  ) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Column(modifier = Modifier.weight(1f)) {
                        Text(branch.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        if (!branch.notes.isNullOrBlank()) {
                          Spacer(Modifier.height(2.dp))
                          Text(
                            branch.notes,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                          )
                        }
                      }
                      if (canManage) {
                        Row {
                          IconButton(
                            onClick = { editingBranch = branch },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                          ) {
                            Icon(
                              Icons.Outlined.Edit,
                              contentDescription = "تعديل الفخذ",
                              tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                          }
                          IconButton(
                            onClick = { archiveBranchTarget = branch },
                            modifier = Modifier
                              .minimumInteractiveComponentSize()
                              .testTag("branch_archive_${branch.id}"),
                          ) {
                            Icon(
                              if (branch.archived) Icons.Outlined.Restore else Icons.Outlined.Archive,
                              contentDescription = if (branch.archived) "استعادة الفخذ" else "أرشفة الفخذ",
                              tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                          }
                        }
                      }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                      if (branch.archived) {
                        MinimalPill("مؤرشف", containerColor = StatusExemptBg, contentColor = StatusExemptText)
                      }
                      MinimalPill("العوائل: $famCount")
                      MinimalPill("الأفراد: ${branchMembers.size}")
                      MinimalPill("البالغون: $adultCount")
                    }
                  }
                }
              }
            }
          }
        }

        ClanTabMode.FAMILIES -> {
          val normQ = ClanFormatters.normalizeArabic(searchQuery)
          val archivedFamiliesCount = remember(data.families) { data.families.count { it.archived } }
          val visibleBranchFilters = remember(data.branches, selectedBranchId) {
            data.branches.filter { !it.archived || it.id == selectedBranchId }
          }
          val filteredFamilies = remember(data.families, selectedBranchId, showArchivedFamilies, normQ) {
            data.families.filter { fam ->
              (showArchivedFamilies || !fam.archived) &&
                (selectedBranchId == null || fam.branchId == selectedBranchId) &&
                (normQ.isBlank() || ClanFormatters.normalizeArabic(fam.name).contains(normQ))
            }
          }
          val hasActiveBranches = data.branches.any { !it.archived }
          Column(modifier = Modifier.fillMaxSize()) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              MinimalFilterChip(
                selected = selectedBranchId == null,
                onClick = { selectedBranchId = null },
                label = "كل الأفخاذ",
              )
              if (archivedFamiliesCount > 0 || showArchivedFamilies) {
                MinimalFilterChip(
                  selected = showArchivedFamilies,
                  onClick = { showArchivedFamilies = !showArchivedFamilies },
                  label = "عرض المؤرشفة ($archivedFamiliesCount)",
                )
              }
              visibleBranchFilters.forEach { br ->
                MinimalFilterChip(
                  selected = selectedBranchId == br.id,
                  onClick = { selectedBranchId = if (selectedBranchId == br.id) null else br.id },
                  label = br.name,
                )
              }
            }
            LazyColumn(
              modifier = Modifier.fillMaxSize(),
              contentPadding = PaddingValues(16.dp, 4.dp, 16.dp, 88.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              if (filteredFamilies.isEmpty()) {
                item {
                  EmptyStateView(
                    icon = Icons.Outlined.Diversity3,
                    title = "لا توجد عوائل مطابقة",
                    subtitle = if (!hasActiveBranches) {
                      "يرجى إضافة فخذ نشط واحد على الأقل قبل إضافة العوائل."
                    } else {
                      "أضف عائلة واربطها بأحد الأفخاذ المعتمدة."
                    },
                    actionLabel = if (canManage && hasActiveBranches) "إضافة عائلة جديدة" else null,
                    onAction = if (canManage && hasActiveBranches) { { showAddFamilyDialog = true } } else null,
                  )
                }
              } else {
                items(filteredFamilies, key = { it.id }) { family ->
                  val brName = data.branchesById[family.branchId]?.name ?: "غير محدد"
                  val famMembers = data.members.filter { it.familyId == family.id && it.status == MemberStatus.ACTIVE.name }
                  val adultCount = famMembers.count { ClanFormatters.isAdult(it.birthDateMillis, adultThreshold) }
                  DiwanCard(
                    onClick = {
                      if (onJumpToFamilyMembers != null) {
                        onJumpToFamilyMembers(family.branchId, family.id)
                      } else {
                        selectedBranchId = family.branchId
                        selectedFamilyId = family.id
                        selectedTab = ClanTabMode.MEMBERS
                      }
                    },
                  ) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Column(modifier = Modifier.weight(1f)) {
                        Text(family.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                          "الفخذ: $brName",
                          style = MaterialTheme.typography.bodySmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                      }
                      if (canManage) {
                        Row {
                          IconButton(
                            onClick = { editingFamily = family },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                          ) {
                            Icon(
                              Icons.Outlined.Edit,
                              contentDescription = "تعديل العائلة",
                              tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                          }
                          IconButton(
                            onClick = { archiveFamilyTarget = family },
                            modifier = Modifier
                              .minimumInteractiveComponentSize()
                              .testTag("family_archive_${family.id}"),
                          ) {
                            Icon(
                              if (family.archived) Icons.Outlined.Restore else Icons.Outlined.Archive,
                              contentDescription = if (family.archived) "استعادة العائلة" else "أرشفة العائلة",
                              tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                          }
                        }
                      }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                      if (family.archived) {
                        MinimalPill("مؤرشفة", containerColor = StatusExemptBg, contentColor = StatusExemptText)
                      }
                      MinimalPill("الأفراد: ${famMembers.size}")
                      MinimalPill("البالغون: $adultCount")
                      if (!family.headPhone.isNullOrBlank()) {
                        MinimalPill(family.headPhone)
                      }
                    }
                  }
                }
              }
            }
          }
        }

        ClanTabMode.MEMBERS -> {
          val normQ = ClanFormatters.normalizeArabic(searchQuery)
          val filteredMembers = remember(
            data.members, normQ, selectedBranchId, selectedFamilyId, ageFilter, statusFilter, sortOrder, adultThreshold
          ) {
            data.members.filter { m ->
              val matchesBranch = selectedBranchId == null || m.branchId == selectedBranchId
              val matchesFamily = selectedFamilyId == null || m.familyId == selectedFamilyId
              val matchesStatus = when (statusFilter) {
                "ACTIVE" -> m.status == MemberStatus.ACTIVE.name
                "ARCHIVED" -> m.status == MemberStatus.ARCHIVED.name
                else -> true
              }
              val hasKnownBirth = ClanFormatters.hasKnownBirthDate(m.birthDateMillis)
              val isAd = ClanFormatters.isAdult(m.birthDateMillis, adultThreshold)
              val matchesAge = when (ageFilter) {
                "ADULT" -> isAd
                "MINOR" -> hasKnownBirth && !isAd
                "UNKNOWN" -> !hasKnownBirth
                else -> true
              }
              val matchesQuery = normQ.isBlank() ||
                ClanFormatters.normalizeArabic(m.fullLineageName).contains(normQ) ||
                m.primaryPhone.contains(searchQuery.trim()) ||
                (m.secondaryPhone?.contains(searchQuery.trim()) == true) ||
                m.membershipNumber.lowercase().contains(searchQuery.trim().lowercase())
              matchesBranch && matchesFamily && matchesStatus && matchesAge && matchesQuery
            }.let { list ->
              when (sortOrder) {
                "NAME" -> list.sortedBy { it.fullLineageName }
                "AGE" -> list.sortedWith(
                  compareBy<Member> { !ClanFormatters.hasKnownBirthDate(it.birthDateMillis) }
                    .thenBy { it.birthDateMillis }
                )
                else -> list
              }
            }
          }

          val visibleMembers = filteredMembers.take(pageLimit)

          Column(modifier = Modifier.fillMaxSize()) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              MinimalFilterChip(
                selected = ageFilter == "ALL",
                onClick = { ageFilter = "ALL" },
                label = "الكل (${filteredMembers.size})",
              )
              MinimalFilterChip(
                selected = ageFilter == "ADULT",
                onClick = { ageFilter = if (ageFilter == "ADULT") "ALL" else "ADULT" },
                label = "البالغون",
              )
              MinimalFilterChip(
                selected = ageFilter == "MINOR",
                onClick = { ageFilter = if (ageFilter == "MINOR") "ALL" else "MINOR" },
                label = "غير البالغين",
              )
              MinimalFilterChip(
                selected = ageFilter == "UNKNOWN",
                onClick = { ageFilter = if (ageFilter == "UNKNOWN") "ALL" else "UNKNOWN" },
                label = "غير محدد التاريخ",
              )
              MinimalFilterChip(
                selected = statusFilter == "ARCHIVED",
                onClick = { statusFilter = if (statusFilter == "ARCHIVED") "ACTIVE" else "ARCHIVED" },
                label = if (statusFilter == "ARCHIVED") "المؤرشفون" else "عرض المؤرشفين",
              )
              MinimalFilterChip(
                selected = sortOrder == "NAME",
                onClick = { sortOrder = if (sortOrder == "NAME") "RECENT" else "NAME" },
                label = "ترتيب أبجدي",
              )
            }

            val visibleBranchChips = data.branches.filter { !it.archived || it.id == selectedBranchId }
            if (visibleBranchChips.isNotEmpty()) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .horizontalScroll(rememberScrollState())
                  .padding(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                MinimalFilterChip(
                  selected = selectedBranchId == null && selectedFamilyId == null,
                  onClick = {
                    selectedBranchId = null
                    selectedFamilyId = null
                  },
                  label = "كل الأفخاذ والعوائل",
                )
                visibleBranchChips.forEach { br ->
                  MinimalFilterChip(
                    selected = selectedBranchId == br.id,
                    onClick = {
                      if (selectedBranchId == br.id) {
                        selectedBranchId = null
                        selectedFamilyId = null
                      } else {
                        selectedBranchId = br.id
                        selectedFamilyId = null
                      }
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
              contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 88.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              if (visibleMembers.isEmpty()) {
                item {
                  EmptyStateView(
                    icon = Icons.Outlined.Groups,
                    title = "لا توجد سجلات أفراد مطابقة",
                    subtitle = if (data.families.isEmpty()) {
                      "أضف فخذاً وعائلة أولاً، ثم أضف أفراد العشيرة."
                    } else {
                      "جرّب تعديل كلمات البحث أو الفلاتر، أو أضف فرداً جديداً."
                    },
                    actionLabel = if (canManage && data.families.isNotEmpty()) "إضافة فرد جديد" else null,
                    onAction = if (canManage && data.families.isNotEmpty()) { { showMemberDialog = true } } else null,
                  )
                }
              } else {
                items(visibleMembers, key = { it.id }) { member ->
                  val brName = data.branchesById[member.branchId]?.name ?: "-"
                  val famName = data.familiesById[member.familyId]?.name ?: "-"
                  val hasKnownBirth = ClanFormatters.hasKnownBirthDate(member.birthDateMillis)
                  val isAdult = ClanFormatters.isAdult(member.birthDateMillis, adultThreshold)
                  val ageLabel = if (hasKnownBirth) {
                    ClanFormatters.formatAgeLabel(member.birthDateMillis, adultThreshold)
                  } else {
                    "غير محدد التاريخ"
                  }
                  DiwanCard(onClick = { onOpenMemberDetail(member.id) }, contentPadding = 14.dp) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.Top,
                    ) {
                      Column(modifier = Modifier.weight(1f)) {
                        Text(
                          text = member.fullLineageName,
                          style = MaterialTheme.typography.titleMedium,
                          fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                          text = "$brName • $famName",
                          style = MaterialTheme.typography.bodySmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                      }
                      MinimalPill(
                        text = member.membershipNumber,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.primary,
                      )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MinimalPill(
                          text = ageLabel,
                          containerColor = when {
                            !hasKnownBirth -> MaterialTheme.colorScheme.surfaceVariant
                            isAdult -> StatusPaidBg
                            else -> GoldSoftBg
                          },
                          contentColor = when {
                            !hasKnownBirth -> MaterialTheme.colorScheme.onSurfaceVariant
                            isAdult -> StatusPaidText
                            else -> GoldDeepText
                          },
                        )
                        if (member.status == MemberStatus.ARCHIVED.name) {
                          MinimalPill(
                            text = "مؤرشف",
                            containerColor = StatusExemptBg,
                            contentColor = StatusExemptText,
                          )
                        }
                      }
                      if (member.primaryPhone.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                          Icon(
                            Icons.Outlined.Phone,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                          )
                          Spacer(Modifier.width(4.dp))
                          Text(
                            text = member.primaryPhone,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                          )
                        }
                      }
                    }
                  }
                }
                if (filteredMembers.size > visibleMembers.size) {
                  item {
                    OutlinedButton(
                      onClick = { pageLimit += 25 },
                      shape = RoundedCornerShape(10.dp),
                      modifier = Modifier.fillMaxWidth(),
                    ) {
                      Text("عرض المزيد (${filteredMembers.size - visibleMembers.size} متبقي)")
                    }
                  }
                }
              }
            }
          }
        }
      }
    }

    if (canManage) {
      FloatingActionButton(
        onClick = {
          when (selectedTab) {
            ClanTabMode.BRANCHES -> showAddBranchDialog = true
            ClanTabMode.FAMILIES -> showAddFamilyDialog = true
            ClanTabMode.MEMBERS -> {
              editingMember = null
              showMemberDialog = true
            }
          }
        },
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        modifier = Modifier
          .align(Alignment.BottomStart)
          .padding(16.dp)
          .testTag("clan_fab"),
      ) {
        Icon(
          imageVector = if (selectedTab == ClanTabMode.MEMBERS) Icons.Outlined.PersonAdd else Icons.Outlined.Add,
          contentDescription = "إضافة",
        )
      }
    }
  }

  if (showAddBranchDialog || editingBranch != null) {
    BranchFormDialog(
      initial = editingBranch,
      isBusy = isBusy,
      onDismiss = {
        showAddBranchDialog = false
        editingBranch = null
      },
      onSave = { name, notes ->
        val existing = editingBranch
        if (existing == null) {
          viewModel.addBranch(data, name, notes)
        } else {
          viewModel.updateBranch(data, existing, name, notes)
        }
        showAddBranchDialog = false
        editingBranch = null
      },
    )
  }

  if (showAddFamilyDialog || editingFamily != null) {
    FamilyFormDialog(
      branches = data.branches,
      initial = editingFamily,
      defaultBranchId = selectedBranchId,
      isBusy = isBusy,
      onDismiss = {
        showAddFamilyDialog = false
        editingFamily = null
      },
      onSave = { branch, name, phone, notes ->
        val existing = editingFamily
        if (existing == null) {
          viewModel.addFamily(data, branch, name, phone, notes)
        } else {
          viewModel.updateFamily(data, existing, branch.id, name, phone, notes)
        }
        showAddFamilyDialog = false
        editingFamily = null
      },
    )
  }

  if (showMemberDialog || editingMember != null) {
    MemberFormDialog(
      data = data,
      initial = editingMember,
      defaultBranchId = selectedBranchId,
      defaultFamilyId = selectedFamilyId,
      isBusy = isBusy,
      onDismiss = {
        showMemberDialog = false
        editingMember = null
        onConsumedLaunchAction()
      },
      onSave = { full, birthMillis, phone1, phone2, branchId, familyId, notes, consent ->
        val existing = editingMember
        if (existing == null) {
          viewModel.addMember(
            data, full, birthMillis, phone1, phone2, branchId, familyId, notes, consent
          )
        } else {
          viewModel.updateMember(
            data, existing, full, birthMillis, phone1, phone2, branchId, familyId, notes
          )
        }
        showMemberDialog = false
        editingMember = null
        onConsumedLaunchAction()
      },
    )
  }

  archiveBranchTarget?.let { branch ->
    val targetArchived = !branch.archived
    val activeFamsCount = data.families.count { it.branchId == branch.id && !it.archived }
    val activeMembersCount = data.members.count { it.branchId == branch.id && it.status == MemberStatus.ACTIVE.name }
    ConfirmSensitiveDialog(
      title = if (targetArchived) "تأكيد أرشفة الفخذ" else "تأكيد استعادة الفخذ",
      message = if (targetArchived) {
        "سيتم نقل فخذ «${branch.name}» إلى الأرشيف وإخفاؤه من قوائم الإدخال الجديدة دون حذف أي بيانات (العوائل النشطة المرتبطة: $activeFamsCount، الأفراد النشطون: $activeMembersCount)."
      } else {
        "سيتم استعادة فخذ «${branch.name}» إلى القائمة النشطة."
      },
      confirmLabel = if (targetArchived) "أرشفة الفخذ" else "استعادة الفخذ",
      isDestructive = targetArchived,
      onConfirm = { viewModel.setBranchArchived(data, branch, targetArchived) },
      onDismiss = { archiveBranchTarget = null },
    )
  }

  archiveFamilyTarget?.let { family ->
    val targetArchived = !family.archived
    val parentBranch = data.branchesById[family.branchId]
    val activeMembersCount = data.members.count { it.familyId == family.id && it.status == MemberStatus.ACTIVE.name }
    val blockedByParent = !targetArchived && parentBranch?.archived == true
    ConfirmSensitiveDialog(
      title = if (blockedByParent) {
        "الفخذ التابع مؤرشف"
      } else if (targetArchived) {
        "تأكيد أرشفة العائلة"
      } else {
        "تأكيد استعادة العائلة"
      },
      message = when {
        blockedByParent -> "لا يمكن استعادة عائلة «${family.name}» لأن الفخذ التابع لها (${parentBranch?.name}) مؤرشف حالياً. قم باستعادة الفخذ أولاً."
        targetArchived -> "سيتم نقل عائلة «${family.name}» إلى الأرشيف وإخفاؤها من قوائم الإدخال الجديدة دون حذف أي بيانات (الأفراد النشطون المرتبطون: $activeMembersCount)."
        else -> "سيتم استعادة عائلة «${family.name}» إلى القائمة النشطة."
      },
      confirmLabel = if (blockedByParent) "حسناً" else if (targetArchived) "أرشفة العائلة" else "استعادة العائلة",
      isDestructive = targetArchived,
      onConfirm = {
        if (!blockedByParent) {
          viewModel.setFamilyArchived(data, family, targetArchived)
        }
      },
      onDismiss = { archiveFamilyTarget = null },
    )
  }
}

@Composable
fun MinimalFilterChip(
  selected: Boolean,
  onClick: () -> Unit,
  label: String,
) {
  FilterChip(
    selected = selected,
    onClick = onClick,
    label = { Text(label, style = MaterialTheme.typography.labelMedium) },
    colors = FilterChipDefaults.filterChipColors(
      selectedContainerColor = MaterialTheme.colorScheme.primary,
      selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
      containerColor = MaterialTheme.colorScheme.surface,
      labelColor = MaterialTheme.colorScheme.onSurface,
    ),
    border = FilterChipDefaults.filterChipBorder(
      enabled = true,
      selected = selected,
      borderColor = MaterialTheme.colorScheme.outlineVariant,
      selectedBorderColor = MaterialTheme.colorScheme.primary,
    ),
  )
}

@Composable
fun BranchFormDialog(
  initial: Branch?,
  isBusy: Boolean = false,
  onDismiss: () -> Unit,
  onSave: (String, String?) -> Unit,
) {
  var name by remember { mutableStateOf(initial?.name ?: "") }
  var notes by remember { mutableStateOf(initial?.notes ?: "") }
  var showExtras by remember { mutableStateOf(!initial?.notes.isNullOrBlank()) }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = MaterialTheme.colorScheme.surface,
    title = { Text(if (initial == null) "إضافة فخذ جديد" else "تعديل بيانات الفخذ") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text("اسم الفخذ *") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("branch_name_input"),
        )
        if (!showExtras) {
          TextButton(onClick = { showExtras = true }) {
            Text("+ إضافة ملاحظات (اختياري)")
          }
        } else {
          OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            label = { Text("ملاحظات (اختياري)") },
            modifier = Modifier.fillMaxWidth(),
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onSave(name, notes.ifBlank { null }) },
        enabled = !isBusy && name.trim().isNotEmpty(),
        modifier = Modifier.testTag("branch_save_button"),
      ) {
        Text("حفظ")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("إلغاء") }
    },
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FamilyFormDialog(
  branches: List<Branch>,
  initial: Family?,
  defaultBranchId: String?,
  isBusy: Boolean = false,
  onDismiss: () -> Unit,
  onSave: (Branch, String, String?, String?) -> Unit,
) {
  val selectableBranches = remember(branches, initial) {
    branches.filter { !it.archived || it.id == initial?.branchId }
  }
  var selectedBranch by remember(selectableBranches) {
    mutableStateOf(
      selectableBranches.firstOrNull { it.id == (initial?.branchId ?: defaultBranchId) }
        ?: selectableBranches.firstOrNull()
    )
  }
  var branchExpanded by remember { mutableStateOf(false) }
  var name by remember { mutableStateOf(initial?.name ?: "") }
  var phone by remember { mutableStateOf(initial?.headPhone ?: "") }
  var notes by remember { mutableStateOf(initial?.notes ?: "") }
  var showExtras by remember {
    mutableStateOf(!initial?.headPhone.isNullOrBlank() || !initial?.notes.isNullOrBlank())
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = MaterialTheme.colorScheme.surface,
    title = { Text(if (initial == null) "إضافة عائلة جديدة" else "تعديل بيانات العائلة") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ExposedDropdownMenuBox(
          expanded = branchExpanded,
          onExpandedChange = { branchExpanded = !branchExpanded },
        ) {
          OutlinedTextField(
            value = selectedBranch?.name ?: "اختر الفخذ *",
            onValueChange = {},
            readOnly = true,
            label = { Text("الفخذ التابع *") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = branchExpanded) },
            modifier = Modifier
              .menuAnchor()
              .fillMaxWidth(),
          )
          ExposedDropdownMenu(
            expanded = branchExpanded,
            onDismissRequest = { branchExpanded = false },
          ) {
            selectableBranches.forEach { b ->
              DropdownMenuItem(
                text = { Text(if (b.archived) "${b.name} (مؤرشف)" else b.name) },
                onClick = {
                  selectedBranch = b
                  branchExpanded = false
                },
              )
            }
          }
        }
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text("اسم العائلة *") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("family_name_input"),
        )
        if (!showExtras) {
          TextButton(onClick = { showExtras = true }) {
            Text("+ تفاصيل إضافية (الهاتف والملاحظات)")
          }
        } else {
          OutlinedTextField(
            value = phone,
            onValueChange = { phone = it },
            label = { Text("هاتف رب العائلة (اختياري)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            label = { Text("ملاحظات (اختياري)") },
            modifier = Modifier.fillMaxWidth(),
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          selectedBranch?.let { b ->
            onSave(b, name, phone.ifBlank { null }, notes.ifBlank { null })
          }
        },
        enabled = !isBusy && selectedBranch != null && name.trim().isNotEmpty(),
        modifier = Modifier.testTag("family_save_button"),
      ) {
        Text("حفظ")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("إلغاء") }
    },
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemberFormDialog(
  data: DiwanWorkspaceData,
  initial: Member?,
  defaultBranchId: String?,
  defaultFamilyId: String?,
  isBusy: Boolean = false,
  onDismiss: () -> Unit,
  onSave: (String, Long, String, String?, String, String, String?, Boolean) -> Unit,
) {
  var fullName by remember(initial?.id) { mutableStateOf(initial?.fullLineageName ?: "") }
  var birthDateUnknown by remember(initial?.id) {
    mutableStateOf(initial != null && !ClanFormatters.hasKnownBirthDate(initial.birthDateMillis))
  }
  var birthText by remember(initial?.id) {
    mutableStateOf(
      if (initial != null && ClanFormatters.hasKnownBirthDate(initial.birthDateMillis)) {
        val cal = java.util.Calendar.getInstance().apply { timeInMillis = initial.birthDateMillis }
        cal.get(java.util.Calendar.YEAR).toString()
      } else {
        ""
      }
    )
  }
  var phone1 by remember(initial?.id) { mutableStateOf(initial?.primaryPhone ?: "") }
  var phone2 by remember(initial?.id) { mutableStateOf(initial?.secondaryPhone ?: "") }
  var notes by remember(initial?.id) { mutableStateOf(initial?.notes ?: "") }
  var consent by remember(initial?.id) { mutableStateOf(initial?.consentRecorded ?: true) }
  var showExtras by remember(initial?.id) {
    mutableStateOf(!initial?.secondaryPhone.isNullOrBlank() || !initial?.notes.isNullOrBlank())
  }

  val selectableBranches = remember(data.branches, initial?.branchId) {
    data.branches.filter { !it.archived || it.id == initial?.branchId }
  }
  var selectedBranch by remember(selectableBranches) {
    mutableStateOf(
      selectableBranches.firstOrNull { it.id == (initial?.branchId ?: defaultBranchId) }
        ?: selectableBranches.firstOrNull()
    )
  }
  val branchFamilies = remember(selectedBranch, data.families, initial?.familyId) {
    data.families.filter { fam ->
      fam.branchId == selectedBranch?.id && (!fam.archived || fam.id == initial?.familyId)
    }
  }
  var selectedFamily by remember(branchFamilies) {
    mutableStateOf(
      branchFamilies.firstOrNull { it.id == (initial?.familyId ?: defaultFamilyId) }
        ?: branchFamilies.firstOrNull()
    )
  }

  var branchExpanded by remember { mutableStateOf(false) }
  var familyExpanded by remember { mutableStateOf(false) }
  var showBirthDatePicker by remember { mutableStateOf(false) }

  val parsedBirthMillis = if (birthDateUnknown || birthText.isBlank()) {
    null
  } else {
    ClanFormatters.parseBirthYearInput(birthText)
  }
  val computedAge = parsedBirthMillis?.let { ClanFormatters.calculateAgeYears(it) }
  val threshold = data.settings.adultAgeThreshold.toInt().coerceIn(10, 30)

  val cleanFullName = remember(fullName) {
    fullName.trim().replace(Regex("\\s+"), " ")
  }
  val duplicateNameMatches = remember(cleanFullName, data.members, initial?.id) {
    if (cleanFullName.length < 2) emptyList()
    else ClanFormatters.findDuplicateMembersByName(cleanFullName, data.members, initial?.id)
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = MaterialTheme.colorScheme.surface,
    title = { Text(if (initial == null) "إضافة فرد جديد" else "تعديل بيانات الفرد") },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        if (selectableBranches.isEmpty() || (branchFamilies.isEmpty() && selectedBranch == null)) {
          Text(
            text = "يجب وجود فخذ وعائلة نشطة واحدة على الأقل قبل إضافة فرد.",
            color = MaterialTheme.colorScheme.error,
          )
        } else {
          if (duplicateNameMatches.isNotEmpty()) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.errorContainer)
                .padding(10.dp)
                .testTag("member_duplicate_name_error"),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                Icons.Outlined.WarningAmber,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onErrorContainer,
              )
              Spacer(Modifier.width(8.dp))
              Text(
                text = "لا يمكن الحفظ: هذا الاسم مسجل مسبقاً (${duplicateNameMatches.first().fullLineageName} - ${duplicateNameMatches.first().membershipNumber}).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
              )
            }
          }

          ExposedDropdownMenuBox(
            expanded = branchExpanded,
            onExpandedChange = { branchExpanded = !branchExpanded },
          ) {
            OutlinedTextField(
              value = selectedBranch?.name ?: "",
              onValueChange = {},
              readOnly = true,
              label = { Text("الفخذ") },
              trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = branchExpanded) },
              modifier = Modifier.menuAnchor().fillMaxWidth(),
            )
            ExposedDropdownMenu(expanded = branchExpanded, onDismissRequest = { branchExpanded = false }) {
              selectableBranches.forEach { br ->
                DropdownMenuItem(
                  text = { Text(if (br.archived) "${br.name} (مؤرشف)" else br.name) },
                  onClick = {
                    selectedBranch = br
                    branchExpanded = false
                  },
                )
              }
            }
          }

          ExposedDropdownMenuBox(
            expanded = familyExpanded,
            onExpandedChange = { familyExpanded = !familyExpanded },
          ) {
            OutlinedTextField(
              value = selectedFamily?.name ?: "اختر العائلة",
              onValueChange = {},
              readOnly = true,
              label = { Text("العائلة") },
              trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = familyExpanded) },
              modifier = Modifier.menuAnchor().fillMaxWidth(),
            )
            ExposedDropdownMenu(expanded = familyExpanded, onDismissRequest = { familyExpanded = false }) {
              branchFamilies.forEach { fam ->
                DropdownMenuItem(
                  text = { Text(if (fam.archived) "${fam.name} (مؤرشفة)" else fam.name) },
                  onClick = {
                    selectedFamily = fam
                    familyExpanded = false
                  },
                )
              }
            }
          }

          OutlinedTextField(
            value = fullName,
            onValueChange = { fullName = it },
            label = { Text("الاسم الكامل *") },
            placeholder = { Text("مثال: أحمد جاسم محمد") },
            isError = duplicateNameMatches.isNotEmpty(),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("member_fullname_input"),
          )
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
              .fillMaxWidth()
              .clickable { birthDateUnknown = !birthDateUnknown }
              .testTag("member_birthdate_unknown_checkbox"),
          ) {
            Checkbox(checked = birthDateUnknown, onCheckedChange = { birthDateUnknown = it })
            Text(
              text = "سنة الميلاد غير متوفرة (غير محدد)",
              style = MaterialTheme.typography.bodySmall,
            )
          }
          if (!birthDateUnknown) {
            val currentYear = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
            OutlinedTextField(
              value = birthText,
              onValueChange = { birthText = it },
              label = { Text("سنة الميلاد (اختياري)") },
              placeholder = { Text("مثال: 1990") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              trailingIcon = {
                IconButton(
                  onClick = { showBirthDatePicker = true },
                  modifier = Modifier.testTag("member_birthdate_picker_button"),
                ) {
                  Icon(Icons.Outlined.CalendarMonth, contentDescription = "اختيار سنة الميلاد")
                }
              },
              supportingText = {
                when {
                  computedAge != null -> {
                    val cls = if (computedAge >= threshold) "بالغ" else "غير بالغ"
                    Text("العمر: $computedAge سنة ($cls)")
                  }
                  birthText.isNotBlank() -> {
                    Text("سنة غير صحيحة (أدخل بين 1890 و $currentYear)", color = MaterialTheme.colorScheme.error)
                  }
                  else -> {
                    Text(
                      "اختياري: أدخل سنة الميلاد (مثال: 1990) أو اختر من القائمة",
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("member_birthdate_input"),
            )
          } else {
            Text(
              text = "سيُحفظ الفرد بتصنيف «غير محدد» ولن يُحسب كبالغ تلقائياً.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          OutlinedTextField(
            value = phone1,
            onValueChange = { phone1 = it },
            label = { Text("رقم الهاتف الأساسي (اختياري)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("member_phone_input"),
          )

          if (!showExtras) {
            TextButton(onClick = { showExtras = true }) {
              Text("+ تفاصيل إضافية (هاتف بديل وملاحظات)")
            }
          } else {
            OutlinedTextField(
              value = phone2,
              onValueChange = { phone2 = it },
              label = { Text("رقم هاتف بديل (اختياري)") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
              value = notes,
              onValueChange = { notes = it },
              label = { Text("ملاحظات إدارية (اختياري)") },
              modifier = Modifier.fillMaxWidth(),
            )
          }
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
              .fillMaxWidth()
              .clickable { consent = !consent },
          ) {
            Checkbox(checked = consent, onCheckedChange = { consent = it })
            Text(
              text = "توثيق الموافقة على حفظ البيانات وفق سياسة الخصوصية",
              style = MaterialTheme.typography.bodySmall,
            )
          }
        }
      }
    },
    confirmButton = {
      val birthValid = birthDateUnknown || birthText.isBlank() || parsedBirthMillis != null
      val valid = selectedBranch != null &&
        selectedFamily != null &&
        cleanFullName.length in 2..120 &&
        duplicateNameMatches.isEmpty() &&
        birthValid &&
        phone1.trim().length <= 30 &&
        consent
      Button(
        onClick = {
          onSave(
            cleanFullName,
            if (birthDateUnknown || birthText.isBlank()) 0L else parsedBirthMillis ?: 0L,
            phone1.trim(),
            phone2.ifBlank { null },
            selectedBranch!!.id,
            selectedFamily!!.id,
            notes.ifBlank { null },
            consent,
          )
        },
        enabled = !isBusy && valid,
        modifier = Modifier.testTag("member_save_button"),
      ) {
        Text("حفظ")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("إلغاء") }
    },
  )

  if (showBirthDatePicker) {
    val currentYear = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
    val years = (currentYear downTo 1890).toList()
    AlertDialog(
      onDismissRequest = { showBirthDatePicker = false },
      title = { Text("اختر سنة الميلاد") },
      text = {
        LazyColumn(
          modifier = Modifier.height(300.dp).fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          items(years) { year ->
            TextButton(
              onClick = {
                birthText = year.toString()
                birthDateUnknown = false
                showBirthDatePicker = false
              },
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(year.toString(), style = MaterialTheme.typography.titleMedium)
            }
          }
        }
      },
      confirmButton = {},
      dismissButton = {
        TextButton(onClick = { showBirthDatePicker = false }) { Text("إلغاء") }
      },
    )
  }
}
