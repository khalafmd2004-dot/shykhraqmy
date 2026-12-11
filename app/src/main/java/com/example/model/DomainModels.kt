package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}

enum class UserRole(val arabicLabel: String) {
  SHEIKH("الشيخ"),
  ADMIN_STAFF("موظف إدارة");

  companion object {
    fun fromRaw(raw: String?): UserRole =
      entries.firstOrNull { it.name == raw } ?: ADMIN_STAFF
  }
}

enum class UserStatus(val arabicLabel: String) {
  ACTIVE("نشط"),
  SUSPENDED("موقوف");

  companion object {
    fun fromRaw(raw: String?): UserStatus =
      entries.firstOrNull { it.name == raw } ?: SUSPENDED
  }
}

enum class InviteStatus(val arabicLabel: String) {
  PENDING("بانتظار القبول"),
  ACCEPTED("مقبولة"),
  REVOKED("ملغاة");

  companion object {
    fun fromRaw(raw: String?): InviteStatus =
      entries.firstOrNull { it.name == raw } ?: PENDING
  }
}

enum class MemberStatus(val arabicLabel: String) {
  ACTIVE("نشط"),
  ARCHIVED("مؤرشف");

  companion object {
    fun fromRaw(raw: String?): MemberStatus =
      entries.firstOrNull { it.name == raw } ?: ACTIVE
  }
}

enum class CaseStatus(val arabicLabel: String) {
  OPEN("مفتوحة"),
  COMPLETED("مكتملة"),
  CLOSED("مغلقة");

  companion object {
    fun fromRaw(raw: String?): CaseStatus =
      entries.firstOrNull { it.name == raw } ?: OPEN
  }
}

enum class PaymentStatus(val arabicLabel: String) {
  UNPAID("غير مدفوع"),
  PARTIAL("جزئي"),
  COMPLETED("مكتمل"),
  REFUSED("ممتنع عن الدفع"),
  EXEMPTED("معفى"),
  NOT_INCLUDED("غير مشمول بالدية");

  val isIncludedInDiyah: Boolean
    get() = this != NOT_INCLUDED && this != EXEMPTED

  val isCountedAsHead: Boolean
    get() = isIncludedInDiyah

  val isLateUnpaid: Boolean
    get() = this == UNPAID || this == PARTIAL

  companion object {
    fun fromRaw(raw: String?): PaymentStatus =
      entries.firstOrNull { it.name == raw } ?: UNPAID
  }
}

enum class PaymentType(val arabicLabel: String) {
  PAYMENT("دفعة"),
  REVERSAL("عكس / تصحيح");

  companion object {
    fun fromRaw(raw: String?): PaymentType =
      entries.firstOrNull { it.name == raw } ?: PAYMENT
  }
}

@Keep
@IgnoreExtraProperties
data class Tribe(
  @DocumentId val id: String = "",
  val name: String = "الديوان العشائري",
  val description: String = "",
  val ownerUid: String = "",
  val staffUids: List<String> = emptyList(),
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AppSettings(
  @DocumentId val id: String = "",
  val tribeId: String = "",
  val ownerUid: String = "",
  val staffUids: List<String> = emptyList(),
  val adultAgeThreshold: Long = 18L,
  val currencyCode: String = "IQD",
  val privacyPolicyText: String =
    "تُجمع بيانات أبناء العشيرة لغرض التنظيم الإداري وتنسيق شؤون الديات فقط بموافقة موثقة، وتُحفظ وفق سياسة الخصوصية والاحتفاظ المعتمدة من الشيخ والإدارة.",
  val retentionPolicyDays: Long = 1825L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
  @DocumentId val id: String = "",
  val uid: String = "",
  val ownerUid: String = "",
  val tribeId: String = "",
  val email: String = "",
  val displayName: String = "",
  val role: String = UserRole.ADMIN_STAFF.name,
  val status: String = UserStatus.ACTIVE.name,
  val canManageMembers: Boolean = false,
  val canManageCases: Boolean = false,
  val canRecordPayments: Boolean = false,
  val canViewReports: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val roleEnum: UserRole get() = UserRole.fromRaw(role)
  val statusEnum: UserStatus get() = UserStatus.fromRaw(status)
  val isSheikhRole: Boolean get() = roleEnum == UserRole.SHEIKH && statusEnum == UserStatus.ACTIVE
  val effectiveCanManageMembers: Boolean get() = isSheikhRole || (statusEnum == UserStatus.ACTIVE && canManageMembers)
  val effectiveCanManageCases: Boolean get() = isSheikhRole || (statusEnum == UserStatus.ACTIVE && canManageCases)
  val effectiveCanRecordPayments: Boolean get() = isSheikhRole || (statusEnum == UserStatus.ACTIVE && canRecordPayments)
  val effectiveCanViewReports: Boolean get() = isSheikhRole || (statusEnum == UserStatus.ACTIVE && canViewReports)
}

@Keep
@IgnoreExtraProperties
data class StaffInvite(
  @DocumentId val id: String = "",
  val ownerUid: String = "",
  val tribeId: String = "",
  val tribeName: String = "",
  val email: String = "",
  val staffName: String = "",
  val role: String = UserRole.ADMIN_STAFF.name,
  val status: String = InviteStatus.PENDING.name,
  val canManageMembers: Boolean = false,
  val canManageCases: Boolean = false,
  val canRecordPayments: Boolean = false,
  val canViewReports: Boolean = false,
  val acceptedByUid: String? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val roleEnum: UserRole get() = UserRole.fromRaw(role)
  val statusEnum: InviteStatus get() = InviteStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class Branch(
  @DocumentId val id: String = "",
  val tribeId: String = "",
  val ownerUid: String = "",
  val staffUids: List<String> = emptyList(),
  val name: String = "",
  val notes: String? = null,
  val demoData: Boolean = false,
  val archived: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Family(
  @DocumentId val id: String = "",
  val tribeId: String = "",
  val branchId: String = "",
  val ownerUid: String = "",
  val staffUids: List<String> = emptyList(),
  val name: String = "",
  val headPhone: String? = null,
  val notes: String? = null,
  val demoData: Boolean = false,
  val archived: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Member(
  @DocumentId val id: String = "",
  val tribeId: String = "",
  val branchId: String = "",
  val familyId: String = "",
  val ownerUid: String = "",
  val staffUids: List<String> = emptyList(),
  val membershipNumber: String = "",
  val fullName: String = "",
  val fatherName: String = "",
  val grandFatherName: String = "",
  val birthDateMillis: Long = 0L,
  val primaryPhone: String = "",
  val secondaryPhone: String? = null,
  val notes: String? = null,
  val consentRecorded: Boolean = true,
  val status: String = MemberStatus.ACTIVE.name,
  val demoData: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val statusEnum: MemberStatus get() = MemberStatus.fromRaw(status)
  val fullLineageName: String
    get() = listOf(fullName, fatherName, grandFatherName)
      .map { it.trim() }
      .filter { it.isNotBlank() && it != "-" }
      .joinToString(" ")
      .replace(Regex("\\s+"), " ")
      .ifBlank { fullName }
}

@Keep
@IgnoreExtraProperties
data class DiyahCase(
  @DocumentId val id: String = "",
  val tribeId: String = "",
  val ownerUid: String = "",
  val staffUids: List<String> = emptyList(),
  val referenceNumber: String = "",
  val title: String = "",
  val description: String? = null,
  val targetAmount: Long = 0L,
  val totalSharesAmount: Long = 0L,
  val totalCollectedAmount: Long = 0L,
  val includedCount: Long = 0L,
  val status: String = CaseStatus.OPEN.name,
  val demoData: Boolean = false,
  val createdByUid: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val statusEnum: CaseStatus get() = CaseStatus.fromRaw(status)
  val remainingFromTarget: Long get() = (targetAmount - totalCollectedAmount).coerceAtLeast(0L)
  val remainingFromShares: Long get() = (totalSharesAmount - totalCollectedAmount).coerceAtLeast(0L)
}

@Keep
@IgnoreExtraProperties
data class CaseMember(
  @DocumentId val id: String = "",
  val tribeId: String = "",
  val caseId: String = "",
  val memberId: String = "",
  val branchId: String = "",
  val familyId: String = "",
  val ownerUid: String = "",
  val staffUids: List<String> = emptyList(),
  val memberName: String = "",
  val branchName: String = "",
  val familyName: String = "",
  val shareAmount: Long = 0L,
  val paidAmount: Long = 0L,
  val remainingAmount: Long = 0L,
  val paymentStatus: String = PaymentStatus.UNPAID.name,
  val exemptionReason: String? = null,
  val exemptionApprovedBy: String? = null,
  val refusalReason: String? = null,
  val refusalNotes: String? = null,
  val exclusionReason: String? = null,
  val addedByUid: String? = null,
  val addedByName: String? = null,
  val excludedByUid: String? = null,
  val excludedByName: String? = null,
  val demoData: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val statusEnum: PaymentStatus get() = PaymentStatus.fromRaw(paymentStatus)
  val isExcluded: Boolean get() = statusEnum == PaymentStatus.NOT_INCLUDED
  val isExempted: Boolean get() = statusEnum == PaymentStatus.EXEMPTED
  val isIncludedInDiyah: Boolean get() = statusEnum.isIncludedInDiyah
  val effectiveShareForTotals: Long get() = if (isIncludedInDiyah) shareAmount else 0L
  val effectiveCollectedForTotals: Long get() = if (isIncludedInDiyah) paidAmount else 0L
  val effectiveExcludedPaidAmount: Long get() = if (isExcluded) paidAmount else 0L
  val effectiveExemptedPaidAmount: Long get() = if (isExempted) paidAmount else 0L
  val effectiveExemptedForTotals: Long
    get() = if (isExempted) (shareAmount - paidAmount).coerceAtLeast(0L) else 0L
  val effectiveRemainingForTotals: Long
    get() = if (!isIncludedInDiyah) 0L else (shareAmount - paidAmount).coerceAtLeast(0L)
}

@Keep
@IgnoreExtraProperties
data class Payment(
  @DocumentId val id: String = "",
  val tribeId: String = "",
  val caseId: String = "",
  val caseMemberId: String = "",
  val memberId: String = "",
  val ownerUid: String = "",
  val staffUids: List<String> = emptyList(),
  val memberName: String = "",
  val caseTitle: String = "",
  val amount: Long = 0L,
  val paymentType: String = PaymentType.PAYMENT.name,
  val reversedPaymentId: String? = null,
  val paymentDateMillis: Long = 0L,
  val receiverName: String = "",
  val receiptNumber: String? = null,
  val notes: String? = null,
  val recordedByUid: String = "",
  val recordedByName: String = "",
  val demoData: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val typeEnum: PaymentType get() = PaymentType.fromRaw(paymentType)
}

@Keep
@IgnoreExtraProperties
data class AuditLog(
  @DocumentId val id: String = "",
  val tribeId: String = "",
  val ownerUid: String = "",
  val staffUids: List<String> = emptyList(),
  val actorUid: String = "",
  val actorName: String = "",
  val actionType: String = "",
  val entityType: String = "",
  val entityId: String = "",
  val summary: String = "",
  val oldValue: String? = null,
  val newValue: String? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AppRelease(
  @DocumentId val id: String = "",
  val latestVersionCode: Long = 0L,
  val latestVersionName: String = "",
  val minSupportedVersionCode: Long = 1L,
  val apkUrl: String = "",
  val sha256: String = "",
  val expectedSigningSha256: String? = null,
  val fileSizeBytes: Long = 0L,
  val releaseNotes: String = "",
  val mandatory: Boolean = false,
  val publishedByUid: String = "",
  val publishedByEmail: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun isNewerThan(currentVersionCode: Long): Boolean =
    latestVersionCode > currentVersionCode && apkUrl.isNotBlank() && sha256.length == 64

  fun isForcedFor(currentVersionCode: Long): Boolean =
    mandatory || currentVersionCode < minSupportedVersionCode
}
