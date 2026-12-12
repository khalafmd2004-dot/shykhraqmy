package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Diversity3
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.Branch
import com.example.model.Family
import com.example.model.Member
import com.example.model.MemberStatus
import com.example.ui.components.AlSheikhMotion
import com.example.ui.components.ConfirmSensitiveDialog
import com.example.ui.components.DiwanCard
import com.example.ui.components.DiwanTonalWell
import com.example.ui.components.EmptyStateView
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonTone
import com.example.ui.components.LiquidGlassAmbientBackground
import com.example.ui.components.MinimalPill
import com.example.ui.components.MinimalSearchField
import com.example.ui.components.staggeredEntrance
import com.example.ui.theme.GoldDeepText
import com.example.ui.theme.GoldSoftBg
import com.example.ui.theme.LocalLiquidGlassPalette
import com.example.ui.theme.StatusExemptBg
import com.example.ui.theme.StatusExemptText
import com.example.ui.theme.StatusPaidBg
import com.example.ui.theme.StatusPaidText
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
  val adultThreshold = ClanFormatters.effectiveAdultAgeThreshold(data.settings.adultAgeThreshold)

  val structureTabs = remember(lockedStructureOnly) {
    if (lockedStructureOnly) listOf(ClanTabMode.BRANCHES, ClanTabMode.FAMILIES)
    else ClanTabMode.entries.toList()
  }

  val glass = LocalLiquidGlassPalette.current

  LiquidGlassAmbientBackground {
    Box(modifier = Modifier.fillMaxSize()) {
      Column(modifier = Modifier.fillMaxSize()) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .background(glass.glassElevated)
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
                    inactiveContainerColor = glass.glassSubtle,
                    inactiveContentColor = MaterialTheme.colorScheme.onSurface,
                  ),
                  modifier = Modifier.testTag("clan_tab_${tab.name.lowercase()}"),
                ) {
                  Text(tab.label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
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
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(0.8.dp)
            .background(glass.specularBottomRim),
        )

      AnimatedContent(
        targetState = selectedTab,
        transitionSpec = {
          fadeIn(tween(AlSheikhMotion.FAST_MS)).togetherWith(fadeOut(tween(130)))
        },
        label = "clan_tab_transition",
        modifier = Modifier.fillMaxSize(),
      ) { tabMode ->
        when (tabMode) {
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
                contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 88.dp),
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
                  itemsIndexed(filteredBranches, key = { _, b -> b.id }) { idx, branch ->
                    val famCount = data.families.count { it.branchId == branch.id && !it.archived }
                    val branchMembers = data.members.filter { it.branchId == branch.id && it.status == MemberStatus.ACTIVE.name }
                    val adultCount = branchMembers.count { ClanFormatters.isAdult(it.birthDateMillis, adultThreshold) }
                    DiwanCard(
                      modifier = Modifier.staggeredEntrance(idx),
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
                        Row(
                          modifier = Modifier.weight(1f),
                          verticalAlignment = Alignment.CenterVertically,
                        ) {
                          Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = glass.accentSoftBg,
                            border = BorderStroke(0.75.dp, glass.accentTint.copy(alpha = 0.25f)),
                            modifier = Modifier.size(40.dp),
                          ) {
                            Box(contentAlignment = Alignment.Center) {
                              Icon(
                                Icons.Outlined.AccountTree,
                                contentDescription = null,
                                tint = glass.accentTint,
                                modifier = Modifier.size(20.dp),
                              )
                            }
                          }
                          Spacer(Modifier.width(12.dp))
                          Column(modifier = Modifier.weight(1f)) {
                            Text(branch.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            if (!branch.notes.isNullOrBlank()) {
                              Spacer(Modifier.height(2.dp))
                              Text(
                                branch.notes,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                              )
                            }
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
                      DiwanTonalWell(contentPadding = 10.dp) {
                        Row(
                          modifier = Modifier.fillMaxWidth(),
                          horizontalArrangement = Arrangement.spacedBy(8.dp),
                          verticalAlignment = Alignment.CenterVertically,
                        ) {
                          if (branch.archived) {
                            MinimalPill("مؤرشف", containerColor = StatusExemptBg, contentColor = StatusExemptText)
                          }
                          MinimalPill("العوائل: $famCount", containerColor = glass.glassElevated)
                          MinimalPill("الأفراد: ${branchMembers.size}", containerColor = glass.glassElevated)
                          MinimalPill("البالغون: $adultCount", containerColor = StatusPaidBg, contentColor = StatusPaidText)
                        }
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
                contentPadding = PaddingValues(16.dp, 6.dp, 16.dp, 88.dp),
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
                  itemsIndexed(filteredFamilies, key = { _, f -> f.id }) { idx, family ->
                    val brName = data.branchesById[family.branchId]?.name ?: "غير محدد"
                    val famMembers = data.members.filter { it.familyId == family.id && it.status == MemberStatus.ACTIVE.name }
                    val adultCount = famMembers.count { ClanFormatters.isAdult(it.birthDateMillis, adultThreshold) }
                    DiwanCard(
                      modifier = Modifier.staggeredEntrance(idx),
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
                        Row(
                          modifier = Modifier.weight(1f),
                          verticalAlignment = Alignment.CenterVertically,
                        ) {
                          Box(
                            modifier = Modifier
                              .size(40.dp)
                              .clip(RoundedCornerShape(12.dp))
                              .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                          ) {
                            Icon(
                              Icons.Outlined.Diversity3,
                              contentDescription = null,
                              tint = MaterialTheme.colorScheme.primary,
                              modifier = Modifier.size(20.dp),
                            )
                          }
                          Spacer(Modifier.width(12.dp))
                          Column(modifier = Modifier.weight(1f)) {
                            Text(family.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                              "الفخذ: $brName",
                              style = MaterialTheme.typography.bodySmall,
                              color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                          }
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
                      Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                      ) {
                        if (family.archived) {
                          MinimalPill("مؤرشفة", containerColor = StatusExemptBg, contentColor = StatusExemptText)
                        }
                        MinimalPill("الأفراد: ${famMembers.size}")
                        MinimalPill("البالغون: $adultCount", containerColor = StatusPaidBg, contentColor = StatusPaidText)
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
                  label = "البالغون (+$adultThreshold)",
                )
                MinimalFilterChip(
                  selected = ageFilter == "MINOR",
                  onClick = { ageFilter = if (ageFilter == "MINOR") "ALL" else "MINOR" },
                  label = "دون البلوغ (<$adultThreshold)",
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
                contentPadding = PaddingValues(16.dp, 10.dp, 16.dp, 88.dp),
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
                  itemsIndexed(visibleMembers, key = { _, m -> m.id }) { idx, member ->
                    val brName = data.branchesById[member.branchId]?.name ?: "-"
                    val famName = data.familiesById[member.familyId]?.name ?: "-"
                    val hasKnownBirth = ClanFormatters.hasKnownBirthDate(member.birthDateMillis)
                    val isAdult = ClanFormatters.isAdult(member.birthDateMillis, adultThreshold)
                    val ageLabel = if (hasKnownBirth) {
                      ClanFormatters.formatAgeLabel(member.birthDateMillis, adultThreshold)
                    } else {
                      "غير محدد التاريخ"
                    }
                    val initialChar = member.fullLineageName.firstOrNull()?.toString() ?: "ف"
                    DiwanCard(
                      modifier = Modifier.staggeredEntrance(idx),
                      onClick = { onOpenMemberDetail(member.id) },
                      contentPadding = 14.dp,
                    ) {
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top,
                      ) {
                        Row(
                          modifier = Modifier.weight(1f),
                          verticalAlignment = Alignment.CenterVertically,
                        ) {
                          Box(
                            modifier = Modifier
                              .size(40.dp)
                              .clip(CircleShape)
                              .background(GoldSoftBg),
                            contentAlignment = Alignment.Center,
                          ) {
                            Text(
                              text = initialChar,
                              style = MaterialTheme.typography.titleSmall,
                              fontWeight = FontWeight.Bold,
                              color = GoldDeepText,
                            )
                          }
                          Spacer(Modifier.width(12.dp))
                          Column(modifier = Modifier.weight(1f)) {
                            Text(
                              text = member.fullLineageName,
                              style = MaterialTheme.typography.titleMedium,
                              fontWeight = FontWeight.Bold,
                              maxLines = 1,
                              overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                              text = "$brName • $famName",
                              style = MaterialTheme.typography.bodySmall,
                              color = MaterialTheme.colorScheme.onSurfaceVariant,
                              maxLines = 1,
                              overflow = TextOverflow.Ellipsis,
                            )
                          }
                        }
                        Spacer(Modifier.width(8.dp))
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
                      GlassButton(
                        onClick = { pageLimit += 25 },
                        tone = GlassButtonTone.TONAL,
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
          shape = RoundedCornerShape(18.dp),
          containerColor = MaterialTheme.colorScheme.primary,
          contentColor = MaterialTheme.colorScheme.onPrimary,
          elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 8.dp),
          modifier = Modifier
            .align(Alignment.BottomStart)
            .padding(16.dp)
            .border(1.dp, glass.specularTopRim, RoundedCornerShape(18.dp))
            .testTag("clan_fab"),
        ) {
          Icon(
            imageVector = if (selectedTab == ClanTabMode.MEMBERS) Icons.Outlined.PersonAdd else Icons.Outlined.Add,
            contentDescription = "إضافة",
          )
        }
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
  val glass = LocalLiquidGlassPalette.current
  val containerColor by animateColorAsState(
    targetValue = if (selected) MaterialTheme.colorScheme.primary else glass.glassElevated,
    animationSpec = tween(AlSheikhMotion.FAST_MS),
    label = "chip_bg",
  )
  val labelColor by animateColorAsState(
    targetValue = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
    animationSpec = tween(AlSheikhMotion.FAST_MS),
    label = "chip_fg",
  )
  FilterChip(
    selected = selected,
    onClick = onClick,
    shape = RoundedCornerShape(999.dp),
    label = { Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1) },
    colors = FilterChipDefaults.filterChipColors(
      selectedContainerColor = containerColor,
      selectedLabelColor = labelColor,
      containerColor = containerColor,
      labelColor = labelColor,
    ),
    border = FilterChipDefaults.filterChipBorder(
      enabled = true,
      selected = selected,
      borderColor = glass.glassBorder,
      selectedBorderColor = Color.White.copy(alpha = 0.28f),
      borderWidth = 0.85.dp,
    ),
  )
}
