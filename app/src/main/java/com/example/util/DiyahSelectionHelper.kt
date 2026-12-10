package com.example.util

import com.example.model.CaseMember
import com.example.model.DiyahCase
import com.example.model.Member
import com.example.model.MemberStatus
import com.example.model.PaymentStatus

data class DiyahParticipantSelection(
  val selectAllActive: Boolean = false,
  val selectedBranchIds: Set<String> = emptySet(),
  val selectedFamilyIds: Set<String> = emptySet(),
  val selectedIndividualIds: Set<String> = emptySet(),
  val manuallyExcludedIds: Set<String> = emptySet(),
) {
  fun resolveIncludedMembers(allMembers: List<Member>): List<Member> {
    val active = allMembers.filter { it.status == MemberStatus.ACTIVE.name }
    val pickedIds = LinkedHashSet<String>()
    for (m in active) {
      val matched = selectAllActive ||
        m.branchId in selectedBranchIds ||
        m.familyId in selectedFamilyIds ||
        m.id in selectedIndividualIds
      if (matched && m.id !in manuallyExcludedIds) {
        pickedIds.add(m.id)
      }
    }
    return active.filter { it.id in pickedIds }.sortedBy { it.fullName }
  }

  fun activeMethodsSummary(
    branchNamesById: Map<String, String> = emptyMap(),
    familyNamesById: Map<String, String> = emptyMap(),
  ): String {
    val parts = mutableListOf<String>()
    if (selectAllActive) parts.add("جميع أفراد العشيرة")
    if (selectedBranchIds.isNotEmpty()) {
      val names = selectedBranchIds.mapNotNull { branchNamesById[it] }.take(3).joinToString("، ")
      parts.add(if (names.isNotEmpty()) "أفخاذ ($names)" else "${selectedBranchIds.size} فخذ")
    }
    if (selectedFamilyIds.isNotEmpty()) {
      val names = selectedFamilyIds.mapNotNull { familyNamesById[it] }.take(3).joinToString("، ")
      parts.add(if (names.isNotEmpty()) "عوائل ($names)" else "${selectedFamilyIds.size} عائلة")
    }
    if (selectedIndividualIds.isNotEmpty()) parts.add("${selectedIndividualIds.size} فرد محدد بالاسم")
    if (manuallyExcludedIds.isNotEmpty()) parts.add("مع استبعاد ${manuallyExcludedIds.size} شخص")
    return if (parts.isEmpty()) "تحديد مخصص" else parts.joinToString(" + ")
  }
}

data class DiyahFinancialSummary(
  val includedCount: Int = 0,
  val completedCount: Int = 0,
  val lateCount: Int = 0,
  val refusedCount: Int = 0,
  val exemptedCount: Int = 0,
  val notIncludedCount: Int = 0,
  val totalSharesAmount: Long = 0L,
  val totalCollectedAmount: Long = 0L,
  val totalRemainingAmount: Long = 0L,
  val targetAmount: Long = 0L,
) {
  val sharesTargetDelta: Long get() = totalSharesAmount - targetAmount
  val hasTargetMismatch: Boolean get() = targetAmount > 0L && totalSharesAmount != targetAmount
}

object DiyahMath {
  fun summarizeCase(
    diyahCase: DiyahCase?,
    members: List<CaseMember>,
  ): DiyahFinancialSummary {
    var includedCount = 0
    var completed = 0
    var late = 0
    var refused = 0
    var exempted = 0
    var notIncluded = 0
    var totalShares = 0L
    var totalCollected = 0L
    var totalRemaining = 0L

    for (cm in members) {
      totalCollected += cm.paidAmount
      when (cm.statusEnum) {
        PaymentStatus.NOT_INCLUDED -> {
          notIncluded++
        }
        PaymentStatus.COMPLETED -> {
          includedCount++
          completed++
          totalShares += cm.shareAmount
        }
        PaymentStatus.UNPAID, PaymentStatus.PARTIAL -> {
          includedCount++
          late++
          totalShares += cm.shareAmount
          totalRemaining += cm.remainingAmount
        }
        PaymentStatus.REFUSED -> {
          includedCount++
          refused++
          totalShares += cm.shareAmount
          totalRemaining += cm.remainingAmount
        }
        PaymentStatus.EXEMPTED -> {
          includedCount++
          exempted++
          totalShares += cm.shareAmount
        }
      }
    }

    return DiyahFinancialSummary(
      includedCount = includedCount,
      completedCount = completed,
      lateCount = late,
      refusedCount = refused,
      exemptedCount = exempted,
      notIncludedCount = notIncluded,
      totalSharesAmount = totalShares,
      totalCollectedAmount = totalCollected,
      totalRemainingAmount = totalRemaining,
      targetAmount = diyahCase?.targetAmount ?: 0L,
    )
  }
}
