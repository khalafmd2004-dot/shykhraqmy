package com.example.util

import com.example.model.Branch
import com.example.model.CaseMember
import com.example.model.CaseStatus
import com.example.model.DiyahCase
import com.example.model.Family
import com.example.model.Member
import com.example.model.MemberStatus
import com.example.model.Payment
import com.example.model.PaymentStatus

data class DiyahParticipantSelection(
  val selectAllActive: Boolean = false,
  val selectedBranchIds: Set<String> = emptySet(),
  val selectedFamilyIds: Set<String> = emptySet(),
  val selectedIndividualIds: Set<String> = emptySet(),
  val manuallyExcludedIds: Set<String> = emptySet(),
) {
  fun resolveIncludedMembers(
    allMembers: List<Member>,
    adultThreshold: Int = ClanFormatters.DEFAULT_ADULT_AGE_THRESHOLD,
    referenceMillis: Long = System.currentTimeMillis(),
  ): List<Member> {
    val active = allMembers.filter { it.status == MemberStatus.ACTIVE.name }
    val pickedIds = LinkedHashSet<String>()
    for (m in active) {
      val matchesGroup = selectAllActive ||
        m.branchId in selectedBranchIds ||
        m.familyId in selectedFamilyIds

      val autoInclude = matchesGroup &&
        ClanFormatters.isAdult(m.birthDateMillis, adultThreshold, referenceMillis)
      val manualInclude = m.id in selectedIndividualIds

      val shouldInclude = (autoInclude || manualInclude) && m.id !in manuallyExcludedIds
      if (shouldInclude) {
        pickedIds.add(m.id)
      }
    }
    return active.filter { it.id in pickedIds }.distinctBy { it.id }.sortedBy { it.fullLineageName }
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

  companion object {
    fun filterActiveEligibleMembers(
      members: List<Member>,
      branchesById: Map<String, Branch>,
      familiesById: Map<String, Family>,
    ): List<Member> = members
      .filter { m ->
        m.status == MemberStatus.ACTIVE.name &&
          branchesById[m.branchId]?.archived != true &&
          familiesById[m.familyId]?.archived != true
      }
      .sortedBy { it.fullLineageName }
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
  val totalExemptedAmount: Long = 0L,
  val totalRemainingAmount: Long = 0L,
  val refusedRemainingAmount: Long = 0L,
  val excludedPaidAmount: Long = 0L,
  val exemptedPaidAmount: Long = 0L,
  val minPerHeadShare: Long = 0L,
  val maxPerHeadShare: Long = 0L,
  val targetAmount: Long = 0L,
) {
  val netCollectibleAmount: Long get() = totalCollectedAmount + totalRemainingAmount
  val sharesTargetDelta: Long get() = totalSharesAmount - targetAmount
  val hasTargetMismatch: Boolean get() = targetAmount > 0L && totalSharesAmount != targetAmount
  val averagePerHeadShare: Long get() = if (includedCount > 0) totalSharesAmount / includedCount else 0L
  val targetPerHeadShare: Long get() = if (includedCount > 0 && targetAmount > 0L) targetAmount / includedCount else 0L

  fun formattedPerHeadShare(): String = when {
    includedCount <= 0 -> ClanFormatters.formatIqd(0L)
    minPerHeadShare == maxPerHeadShare -> ClanFormatters.formatIqd(minPerHeadShare)
    else -> "${ClanFormatters.formatIqd(minPerHeadShare)} – ${ClanFormatters.formatIqd(maxPerHeadShare)}"
  }
}

data class DiyahWorkspaceFinancialSummary(
  val totalTargetAmount: Long = 0L,
  val totalDistributedSharesAmount: Long = 0L,
  val totalExemptedAmount: Long = 0L,
  val totalCollectedAmount: Long = 0L,
  val totalRemainingAmount: Long = 0L,
  val excludedPaidAmount: Long = 0L,
) {
  val netCollectibleAmount: Long get() = totalCollectedAmount + totalRemainingAmount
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
    var totalExempted = 0L
    var totalRemaining = 0L
    var refusedRemaining = 0L
    var excludedPaid = 0L
    var exemptedPaid = 0L
    var minShare = Long.MAX_VALUE
    var maxShare = 0L

    for (cm in members) {
      when (cm.statusEnum) {
        PaymentStatus.NOT_INCLUDED -> {
          notIncluded++
          excludedPaid += cm.paidAmount.coerceAtLeast(0L)
        }
        PaymentStatus.EXEMPTED -> {
          exempted++
          val share = cm.shareAmount.coerceAtLeast(0L)
          val paid = cm.paidAmount.coerceAtLeast(0L)
          totalExempted += (share - paid).coerceAtLeast(0L)
          exemptedPaid += paid
        }
        PaymentStatus.COMPLETED -> {
          includedCount++
          completed++
          val share = cm.shareAmount.coerceAtLeast(0L)
          totalShares += share
          totalCollected += cm.paidAmount.coerceAtLeast(0L)
          minShare = minOf(minShare, share)
          maxShare = maxOf(maxShare, share)
        }
        PaymentStatus.UNPAID, PaymentStatus.PARTIAL -> {
          includedCount++
          late++
          val share = cm.shareAmount.coerceAtLeast(0L)
          val paid = cm.paidAmount.coerceAtLeast(0L)
          totalShares += share
          totalCollected += paid
          totalRemaining += (share - paid).coerceAtLeast(0L)
          minShare = minOf(minShare, share)
          maxShare = maxOf(maxShare, share)
        }
        PaymentStatus.REFUSED -> {
          includedCount++
          refused++
          val share = cm.shareAmount.coerceAtLeast(0L)
          val paid = cm.paidAmount.coerceAtLeast(0L)
          val rem = (share - paid).coerceAtLeast(0L)
          totalShares += share
          totalCollected += paid
          totalRemaining += rem
          refusedRemaining += rem
          minShare = minOf(minShare, share)
          maxShare = maxOf(maxShare, share)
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
      totalExemptedAmount = totalExempted,
      totalRemainingAmount = totalRemaining,
      refusedRemainingAmount = refusedRemaining,
      excludedPaidAmount = excludedPaid,
      exemptedPaidAmount = exemptedPaid,
      minPerHeadShare = if (includedCount > 0 && minShare != Long.MAX_VALUE) minShare else 0L,
      maxPerHeadShare = if (includedCount > 0) maxShare else 0L,
      targetAmount = diyahCase?.targetAmount ?: 0L,
    )
  }

  fun summarizeWorkspace(
    cases: List<DiyahCase>,
    allCaseMembers: List<CaseMember>,
  ): DiyahWorkspaceFinancialSummary {
    val membersByCaseId = allCaseMembers.groupBy { it.caseId }
    var targetTotal = 0L
    var distributedSharesTotal = 0L
    var exemptedTotal = 0L
    var collectedTotal = 0L
    var remainingTotal = 0L
    var excludedPaidTotal = 0L

    for (c in cases) {
      val s = summarizeCase(c, membersByCaseId[c.id].orEmpty())
      targetTotal += c.targetAmount.coerceAtLeast(0L)
      distributedSharesTotal += s.totalSharesAmount
      exemptedTotal += s.totalExemptedAmount
      collectedTotal += s.totalCollectedAmount
      remainingTotal += s.totalRemainingAmount
      excludedPaidTotal += s.excludedPaidAmount + s.exemptedPaidAmount
    }

    return DiyahWorkspaceFinancialSummary(
      totalTargetAmount = targetTotal,
      totalDistributedSharesAmount = distributedSharesTotal,
      totalExemptedAmount = exemptedTotal,
      totalCollectedAmount = collectedTotal,
      totalRemainingAmount = remainingTotal,
      excludedPaidAmount = excludedPaidTotal,
    )
  }

  fun distributeEqually(targetAmount: Long, memberIds: List<String>): Map<String, Long> {
    if (memberIds.isEmpty()) return emptyMap()
    if (targetAmount <= 0L) return memberIds.associateWith { 0L }
    val count = memberIds.size.toLong()
    val base = targetAmount / count
    val remainder = (targetAmount % count).toInt()
    val result = LinkedHashMap<String, Long>(memberIds.size)
    memberIds.forEachIndexed { idx, id ->
      result[id] = if (idx < remainder) base + 1L else base
    }
    return result
  }

  fun distributePerHead(targetAmount: Long, members: List<Member>): Map<String, Long> {
    val sortedIds = members
      .distinctBy { it.id }
      .sortedWith(compareBy<Member> { it.fullLineageName }.thenBy { it.id })
      .map { it.id }
    return distributeEqually(targetAmount, sortedIds)
  }
}

data class CaseCancelEligibility(
  val canCancel: Boolean,
  val blockingReason: String? = null,
)

object DiyahCaseSafety {
  fun evaluateCancelEligibility(
    diyahCase: DiyahCase,
    caseMembers: List<CaseMember>,
    payments: List<Payment>,
    isSheikhOwner: Boolean,
  ): CaseCancelEligibility {
    if (!isSheikhOwner) {
      return CaseCancelEligibility(
        canCancel = false,
        blockingReason = "إلغاء وحذف الدية متاح للشيخ مالك الديوان فقط.",
      )
    }
    if (diyahCase.statusEnum == CaseStatus.CLOSED) {
      return CaseCancelEligibility(
        canCancel = false,
        blockingReason = "لا يمكن إلغاء دية مغلقة؛ يمكنك إعادة فتحها أولاً إذا لزم الأمر.",
      )
    }
    val relatedPayments = payments.filter { it.caseId == diyahCase.id }
    if (relatedPayments.isNotEmpty()) {
      return CaseCancelEligibility(
        canCancel = false,
        blockingReason = "هذه الدية محمية لوجود ${relatedPayments.size} حركة مالية موثقة في سجل المدفوعات. لا يُسمح بإلغائها حفاظاً على السجل المالي.",
      )
    }
    val membersForCase = caseMembers.filter { it.caseId == diyahCase.id }
    val paidMembersCount = membersForCase.count { it.paidAmount > 0L }
    if (paidMembersCount > 0 || diyahCase.totalCollectedAmount > 0L) {
      return CaseCancelEligibility(
        canCancel = false,
        blockingReason = "تحتوي هذه الدية على مبالغ محصلة مسبقاً؛ الحماية تمنع إلغاءها غير الآمن.",
      )
    }
    return CaseCancelEligibility(canCancel = true, blockingReason = null)
  }
}
