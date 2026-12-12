package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Diversity3
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.Branch
import com.example.model.Family
import com.example.model.Member
import com.example.ui.theme.GoldDeepText
import com.example.ui.theme.GoldSoftBg
import com.example.ui.theme.LocalLiquidGlassPalette
import com.example.ui.theme.StatusPaidBg
import com.example.ui.theme.StatusPaidText
import com.example.ui.theme.StatusUnpaidText
import com.example.util.ClanFormatters
import com.example.util.DiyahParticipantSelection

private enum class SelectorTab(val label: String) {
  ALL("الجميع"),
  BRANCHES("الأفخاذ"),
  FAMILIES("العوائل"),
  INDIVIDUALS("الأفراد"),
  FINAL_LIST("القائمة النهائية"),
}

@Composable
fun ParticipantSelectorPanel(
  eligibleMembers: List<Member>,
  branches: List<Branch>,
  families: List<Family>,
  branchesById: Map<String, Branch>,
  familiesById: Map<String, Family>,
  selection: DiyahParticipantSelection,
  onSelectionChange: (DiyahParticipantSelection) -> Unit,
  adultThreshold: Int = ClanFormatters.DEFAULT_ADULT_AGE_THRESHOLD,
  modifier: Modifier = Modifier,
) {
  var activeTab by remember { mutableStateOf(SelectorTab.BRANCHES) }
  var searchQuery by remember { mutableStateOf("") }
  var familyBranchFilterId by remember { mutableStateOf<String?>(null) }
  var individualAgeFilter by remember { mutableStateOf("ALL") } // ALL, ADULT, MINOR, UNKNOWN

  val branchNames = remember(branches) { branches.associate { it.id to it.name } }
  val familyNames = remember(families) { families.associate { it.id to it.name } }

  val resolvedMembers = remember(eligibleMembers, selection, adultThreshold) {
    selection.resolveIncludedMembers(eligibleMembers, adultThreshold)
  }
  val resolvedIds = remember(resolvedMembers) { resolvedMembers.map { it.id }.toSet() }
  val excludedMembers = remember(eligibleMembers, selection) {
    eligibleMembers.filter { it.id in selection.manuallyExcludedIds }.sortedBy { it.fullLineageName }
  }

  val autoAdultsCount = remember(eligibleMembers, adultThreshold) {
    eligibleMembers.count { ClanFormatters.isAdult(it.birthDateMillis, adultThreshold) }
  }
  val minorsCount = remember(eligibleMembers, adultThreshold) {
    eligibleMembers.count {
      ClanFormatters.hasKnownBirthDate(it.birthDateMillis) &&
        !ClanFormatters.isAdult(it.birthDateMillis, adultThreshold)
    }
  }
  val unknownCount = remember(eligibleMembers) {
    eligibleMembers.count { !ClanFormatters.hasKnownBirthDate(it.birthDateMillis) }
  }

  val eligibleCountByBranch = remember(eligibleMembers) {
    eligibleMembers.groupingBy { it.branchId }.eachCount()
  }
  val autoAdultsCountByBranch = remember(eligibleMembers, adultThreshold) {
    eligibleMembers
      .filter { ClanFormatters.isAdult(it.birthDateMillis, adultThreshold) }
      .groupingBy { it.branchId }
      .eachCount()
  }
  val eligibleCountByFamily = remember(eligibleMembers) {
    eligibleMembers.groupingBy { it.familyId }.eachCount()
  }
  val autoAdultsCountByFamily = remember(eligibleMembers, adultThreshold) {
    eligibleMembers
      .filter { ClanFormatters.isAdult(it.birthDateMillis, adultThreshold) }
      .groupingBy { it.familyId }
      .eachCount()
  }

  fun isCoveredByAutoGroup(member: Member): Boolean {
    val matchesGroup = selection.selectAllActive ||
      member.branchId in selection.selectedBranchIds ||
      member.familyId in selection.selectedFamilyIds
    return matchesGroup && ClanFormatters.isAdult(member.birthDateMillis, adultThreshold)
  }

  fun includeMember(member: Member) {
    val autoCovered = isCoveredByAutoGroup(member)
    onSelectionChange(
      selection.copy(
        manuallyExcludedIds = selection.manuallyExcludedIds - member.id,
        selectedIndividualIds = if (autoCovered) selection.selectedIndividualIds else selection.selectedIndividualIds + member.id,
      )
    )
  }

  fun excludeMember(member: Member) {
    val autoCovered = isCoveredByAutoGroup(member)
    onSelectionChange(
      selection.copy(
        selectedIndividualIds = selection.selectedIndividualIds - member.id,
        manuallyExcludedIds = if (autoCovered) selection.manuallyExcludedIds + member.id else selection.manuallyExcludedIds,
      )
    )
  }

  val glass = LocalLiquidGlassPalette.current
  Column(modifier = modifier.fillMaxWidth()) {
    Surface(
      color = glass.glassElevated,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              MinimalPill(
                text = "المشمولون: ${resolvedMembers.size} فرد",
                containerColor = if (resolvedMembers.isNotEmpty()) StatusPaidBg else GoldSoftBg,
                contentColor = if (resolvedMembers.isNotEmpty()) StatusPaidText else GoldDeepText,
                modifier = Modifier.testTag("selector_selected_count"),
              )
              if (selection.manuallyExcludedIds.isNotEmpty()) {
                Spacer(Modifier.width(6.dp))
                MinimalPill(
                  text = "مستبعد: ${selection.manuallyExcludedIds.size}",
                  containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                  contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            Spacer(Modifier.height(4.dp))
            Text(
              text = if (resolvedMembers.isEmpty()) {
                "يُشمل تلقائياً من بلغ $adultThreshold سنة فأكثر، ويمكن إدخال القاصرين أو غير محددي الميلاد يدوياً."
              } else {
                "${selection.activeMethodsSummary(branchNames, familyNames)} • ${resolvedMembers.size} رأس مشمول"
              },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
          if (resolvedMembers.isNotEmpty() || selection.manuallyExcludedIds.isNotEmpty()) {
            TextButton(
              onClick = { onSelectionChange(DiyahParticipantSelection()) },
              modifier = Modifier.testTag("selector_reset_button"),
            ) {
              Text("مسح", color = StatusUnpaidText)
            }
          }
        }

        Spacer(Modifier.height(8.dp))

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          SelectorTab.entries.forEach { tab ->
            val label = when (tab) {
              SelectorTab.ALL -> if (selection.selectAllActive) "الجميع ✓" else "الجميع"
              SelectorTab.BRANCHES -> if (selection.selectedBranchIds.isNotEmpty()) "الأفخاذ (${selection.selectedBranchIds.size})" else "الأفخاذ"
              SelectorTab.FAMILIES -> if (selection.selectedFamilyIds.isNotEmpty()) "العوائل (${selection.selectedFamilyIds.size})" else "العوائل"
              SelectorTab.INDIVIDUALS -> if (selection.selectedIndividualIds.isNotEmpty()) "الأفراد (${selection.selectedIndividualIds.size})" else "الأفراد"
              SelectorTab.FINAL_LIST -> "القائمة النهائية (${resolvedMembers.size})"
            }
            val selected = activeTab == tab
            FilterChip(
              selected = selected,
              onClick = {
                activeTab = tab
                searchQuery = ""
              },
              shape = RoundedCornerShape(999.dp),
              label = { Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.primary,
                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                containerColor = glass.glassSubtle,
                labelColor = MaterialTheme.colorScheme.onSurface,
              ),
              border = FilterChipDefaults.filterChipBorder(
                enabled = true,
                selected = selected,
                borderColor = glass.glassBorder,
                selectedBorderColor = MaterialTheme.colorScheme.primary,
              ),
              modifier = Modifier.testTag("selector_tab_${tab.name.lowercase()}"),
            )
          }
        }

        AnimatedVisibility(
          visible = activeTab != SelectorTab.ALL,
          enter = expandVertically() + fadeIn(),
          exit = shrinkVertically() + fadeOut(),
        ) {
          Column {
            Spacer(Modifier.height(8.dp))
            MinimalSearchField(
              value = searchQuery,
              onValueChange = { searchQuery = it },
              placeholder = when (activeTab) {
                SelectorTab.BRANCHES -> "ابحث باسم الفخذ..."
                SelectorTab.FAMILIES -> "ابحث باسم العائلة..."
                SelectorTab.INDIVIDUALS -> "ابحث بالاسم أو رقم العضوية أو الهاتف..."
                SelectorTab.FINAL_LIST -> "ابحث في القائمة النهائية..."
                SelectorTab.ALL -> ""
              },
              modifier = Modifier.testTag("selector_search_input"),
            )
          }
        }
      }
    }
    HorizontalDivider(
      thickness = 0.75.dp,
      color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
    )

    val normQ = ClanFormatters.normalizeArabic(searchQuery)

    when (activeTab) {
      SelectorTab.ALL -> {
        LazyColumn(
          modifier = Modifier.weight(1f),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          item {
            DiwanCard(
              onClick = {
                onSelectionChange(selection.copy(selectAllActive = !selection.selectAllActive))
              },
              borderColor = if (selection.selectAllActive) glass.accentTint else glass.glassBorder,
              containerColor = if (selection.selectAllActive) glass.accentSoftBg else glass.glassRegular,
              modifier = Modifier.testTag("selector_all_members_card"),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                  Icon(
                    Icons.Outlined.Groups,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp),
                  )
                  Spacer(Modifier.width(12.dp))
                  Column {
                    Text(
                      "تحديد جميع البالغين ($adultThreshold سنة فأكثر)",
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.Bold,
                    )
                    Text(
                      "يشمل تلقائياً $autoAdultsCount بالغاً. دون سن البلوغ ($minorsCount) وغير محدد الميلاد ($unknownCount) لا يُشملون تلقائياً ويمكن إضافتهم يدوياً.",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
                Spacer(Modifier.width(10.dp))
                Switch(
                  checked = selection.selectAllActive,
                  onCheckedChange = { checked ->
                    onSelectionChange(selection.copy(selectAllActive = checked))
                  },
                  modifier = Modifier.testTag("selector_all_switch"),
                )
              }
            }
          }
          if (unknownCount > 0 || minorsCount > 0) {
            item {
              OutlinedButton(
                onClick = {
                  individualAgeFilter = if (unknownCount > 0) "UNKNOWN" else "MINOR"
                  activeTab = SelectorTab.INDIVIDUALS
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("selector_manual_age_review_button"),
              ) {
                Icon(Icons.Outlined.Person, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("تحديد يدوي للقاصرين ($minorsCount) وغير محددي الميلاد ($unknownCount)")
              }
            }
          }
          if (resolvedMembers.isNotEmpty()) {
            item {
              OutlinedButton(
                onClick = { activeTab = SelectorTab.FINAL_LIST },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("مراجعة القائمة النهائية واستبعاد غير المشمولين (${resolvedMembers.size})")
              }
            }
          }
        }
      }

      SelectorTab.BRANCHES -> {
        val visibleBranches = remember(branches, normQ) {
          branches.filter { !it.archived && (normQ.isBlank() || ClanFormatters.normalizeArabic(it.name).contains(normQ)) }
        }
        LazyColumn(
          modifier = Modifier.weight(1f),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          if (visibleBranches.isEmpty()) {
            item {
              EmptyStateView(
                icon = Icons.Outlined.AccountTree,
                title = "لا توجد أفخاذ مطابقة",
                subtitle = "جرّب تغيير كلمة البحث أو التبديل لطريقة اختيار أخرى.",
              )
            }
          } else {
            items(visibleBranches, key = { it.id }) { branch ->
              val checked = branch.id in selection.selectedBranchIds
              val totalCount = eligibleCountByBranch[branch.id] ?: 0
              val adultCount = autoAdultsCountByBranch[branch.id] ?: 0
              DiwanCard(
                onClick = {
                  val next = if (checked) selection.selectedBranchIds - branch.id else selection.selectedBranchIds + branch.id
                  onSelectionChange(selection.copy(selectedBranchIds = next))
                },
                containerColor = if (checked) glass.accentSoftBg else glass.glassRegular,
                borderColor = if (checked) glass.accentTint else glass.glassBorder,
                contentPadding = 12.dp,
                modifier = Modifier.testTag("selector_branch_${branch.id}"),
              ) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                  Checkbox(
                    checked = checked,
                    onCheckedChange = { isChecked ->
                      val next = if (isChecked) selection.selectedBranchIds + branch.id else selection.selectedBranchIds - branch.id
                      onSelectionChange(selection.copy(selectedBranchIds = next))
                    },
                  )
                  Spacer(Modifier.width(8.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(branch.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                      "بالغون (+$adultThreshold): $adultCount • الإجمالي: $totalCount فرد",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }
            }
          }
        }
      }

      SelectorTab.FAMILIES -> {
        val visibleFamilies = remember(families, familyBranchFilterId, normQ) {
          families.filter { fam ->
            !fam.archived &&
              (familyBranchFilterId == null || fam.branchId == familyBranchFilterId) &&
              (normQ.isBlank() || ClanFormatters.normalizeArabic(fam.name).contains(normQ))
          }
        }
        Column(modifier = Modifier.weight(1f)) {
          if (branches.isNotEmpty()) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              FilterChip(
                selected = familyBranchFilterId == null,
                onClick = { familyBranchFilterId = null },
                shape = RoundedCornerShape(999.dp),
                label = { Text("كل الأفخاذ") },
              )
              branches.filter { !it.archived }.forEach { br ->
                FilterChip(
                  selected = familyBranchFilterId == br.id,
                  onClick = { familyBranchFilterId = if (familyBranchFilterId == br.id) null else br.id },
                  shape = RoundedCornerShape(999.dp),
                  label = { Text(br.name) },
                )
              }
            }
          }
          LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            if (visibleFamilies.isEmpty()) {
              item {
                EmptyStateView(
                  icon = Icons.Outlined.Diversity3,
                  title = "لا توجد عوائل مطابقة",
                  subtitle = "اختر فخذاً آخر أو عدّل كلمة البحث.",
                )
              }
            } else {
              items(visibleFamilies, key = { it.id }) { fam ->
                val checked = fam.id in selection.selectedFamilyIds
                val brName = branchesById[fam.branchId]?.name ?: "-"
                val totalCount = eligibleCountByFamily[fam.id] ?: 0
                val adultCount = autoAdultsCountByFamily[fam.id] ?: 0
                DiwanCard(
                  onClick = {
                    val next = if (checked) selection.selectedFamilyIds - fam.id else selection.selectedFamilyIds + fam.id
                    onSelectionChange(selection.copy(selectedFamilyIds = next))
                  },
                  containerColor = if (checked) glass.accentSoftBg else glass.glassRegular,
                  borderColor = if (checked) glass.accentTint else glass.glassBorder,
                  contentPadding = 12.dp,
                  modifier = Modifier.testTag("selector_family_${fam.id}"),
                ) {
                  Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                      checked = checked,
                      onCheckedChange = { isChecked ->
                        val next = if (isChecked) selection.selectedFamilyIds + fam.id else selection.selectedFamilyIds - fam.id
                        onSelectionChange(selection.copy(selectedFamilyIds = next))
                      },
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                      Text(fam.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                      Text(
                        "$brName • بالغون (+$adultThreshold): $adultCount من $totalCount فرد",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }

      SelectorTab.INDIVIDUALS -> {
        val visibleMembers = remember(eligibleMembers, normQ, searchQuery, individualAgeFilter, adultThreshold) {
          eligibleMembers.filter { m ->
            val hasKnown = ClanFormatters.hasKnownBirthDate(m.birthDateMillis)
            val isAdult = ClanFormatters.isAdult(m.birthDateMillis, adultThreshold)
            val matchesAge = when (individualAgeFilter) {
              "ADULT" -> isAdult
              "MINOR" -> hasKnown && !isAdult
              "UNKNOWN" -> !hasKnown
              else -> true
            }
            val matchesSearch = normQ.isBlank() ||
              ClanFormatters.normalizeArabic(m.fullLineageName).contains(normQ) ||
              m.primaryPhone.contains(searchQuery.trim()) ||
              m.membershipNumber.lowercase().contains(searchQuery.trim().lowercase())
            matchesAge && matchesSearch
          }
        }
        Column(modifier = Modifier.weight(1f)) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState())
              .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            listOf(
              "ALL" to "الكل (${eligibleMembers.size})",
              "ADULT" to "بالغون +$adultThreshold ($autoAdultsCount)",
              "MINOR" to "دون البلوغ ($minorsCount)",
              "UNKNOWN" to "غير محدد الميلاد ($unknownCount)",
            ).forEach { (key, label) ->
              val selected = individualAgeFilter == key
              FilterChip(
                selected = selected,
                onClick = { individualAgeFilter = key },
                shape = RoundedCornerShape(999.dp),
                label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                modifier = Modifier.testTag("selector_age_filter_$key"),
              )
            }
          }
          LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            if (visibleMembers.isEmpty()) {
              item {
                EmptyStateView(
                  icon = Icons.Outlined.Person,
                  title = "لا توجد أسماء مطابقة",
                  subtitle = "جرّب البحث بالاسم الكامل أو رقم الهاتف أو تغيير فلتر العمر.",
                )
              }
            } else {
              items(visibleMembers, key = { it.id }) { m ->
                val isIncluded = m.id in resolvedIds
                val brName = branchesById[m.branchId]?.name ?: ""
                val famName = familiesById[m.familyId]?.name ?: ""
                DiwanCard(
                  onClick = { if (isIncluded) excludeMember(m) else includeMember(m) },
                  containerColor = if (isIncluded) glass.accentSoftBg else glass.glassRegular,
                  borderColor = if (isIncluded) glass.accentTint else glass.glassBorder,
                  contentPadding = 12.dp,
                  modifier = Modifier.testTag("selector_member_${m.id}"),
                ) {
                  Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                      checked = isIncluded,
                      onCheckedChange = { wantInclude ->
                        if (wantInclude) includeMember(m) else excludeMember(m)
                      },
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                      Text(m.fullLineageName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                      Text(
                        "$brName • $famName • ${m.membershipNumber}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                      Spacer(Modifier.height(4.dp))
                      SelectorMemberAgePill(member = m, adultThreshold = adultThreshold)
                    }
                  }
                }
              }
            }
          }
        }
      }

      SelectorTab.FINAL_LIST -> {
        val visibleFinal = remember(resolvedMembers, normQ) {
          resolvedMembers.filter { m ->
            normQ.isBlank() || ClanFormatters.normalizeArabic(m.fullLineageName).contains(normQ)
          }
        }
        LazyColumn(
          modifier = Modifier.weight(1f),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          if (visibleFinal.isEmpty() && excludedMembers.isEmpty()) {
            item {
              EmptyStateView(
                icon = Icons.Outlined.Groups,
                title = "القائمة النهائية فارغة",
                subtitle = "اختر فخذًا أو عائلة أو أفراداً أو حدد البالغين لتكوين القائمة النهائية للمشمولين.",
              )
            }
          } else {
            items(visibleFinal, key = { "final_${it.id}" }) { m ->
              val brName = branchesById[m.branchId]?.name ?: ""
              val famName = familiesById[m.familyId]?.name ?: ""
              DiwanCard(contentPadding = 12.dp) {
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
                    SelectorMemberAgePill(member = m, adultThreshold = adultThreshold)
                  }
                  IconButton(
                    onClick = { excludeMember(m) },
                    modifier = Modifier.testTag("selector_exclude_${m.id}"),
                  ) {
                    Icon(
                      Icons.Outlined.Close,
                      contentDescription = "استبعاد من القائمة",
                      tint = StatusUnpaidText,
                    )
                  }
                }
              }
            }

            if (excludedMembers.isNotEmpty()) {
              item {
                Spacer(Modifier.height(6.dp))
                Text(
                  "المستبعدون يدوياً (${excludedMembers.size})",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              items(excludedMembers, key = { "excl_${it.id}" }) { m ->
                Surface(
                  shape = RoundedCornerShape(14.dp),
                  color = glass.glassSubtle,
                  border = BorderStroke(0.75.dp, glass.glassBorder),
                ) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .clickable { includeMember(m) }
                      .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(
                      m.fullLineageName,
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.weight(1f),
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                      Icon(
                        Icons.Outlined.Restore,
                        contentDescription = "إرجاع",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                      )
                      Spacer(Modifier.width(4.dp))
                      Text(
                        "إرجاع",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                      )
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
}

@Composable
private fun SelectorMemberAgePill(
  member: Member,
  adultThreshold: Int,
) {
  val hasKnown = ClanFormatters.hasKnownBirthDate(member.birthDateMillis)
  val isAdult = ClanFormatters.isAdult(member.birthDateMillis, adultThreshold)
  val age = ClanFormatters.calculateAgeYears(member.birthDateMillis)
  val label = when {
    !hasKnown -> "سنة الميلاد غير محددة (يدوي)"
    isAdult -> "$age سنة (بالغ)"
    else -> "$age سنة (دون البلوغ - يدوي)"
  }
  MinimalPill(
    text = label,
    containerColor = when {
      !hasKnown -> MaterialTheme.colorScheme.surfaceContainerLow
      isAdult -> StatusPaidBg
      else -> GoldSoftBg
    },
    contentColor = when {
      !hasKnown -> MaterialTheme.colorScheme.onSurfaceVariant
      isAdult -> StatusPaidText
      else -> GoldDeepText
    },
  )
}
