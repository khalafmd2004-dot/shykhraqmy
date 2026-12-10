package com.example.util

import com.example.model.Member
import com.google.firebase.Timestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object ClanFormatters {
  private val numberFormat = NumberFormat.getNumberInstance(Locale.US)
  private val dateFormat = SimpleDateFormat("yyyy/MM/dd", Locale.US)
  private val dateTimeFormat = SimpleDateFormat("yyyy/MM/dd - HH:mm", Locale.US)

  fun formatNumber(value: Long): String = numberFormat.format(value)

  fun formatIqd(amount: Long): String = "${numberFormat.format(amount)} د.ع"

  fun formatDate(millis: Long): String {
    if (millis == 0L) return "غير محدد"
    return dateFormat.format(Date(millis))
  }

  fun formatTimestamp(ts: Timestamp?): String {
    val date = ts?.toDate() ?: return "الآن"
    return dateTimeFormat.format(date)
  }

  fun calculateAgeYears(
    birthDateMillis: Long,
    referenceMillis: Long = System.currentTimeMillis(),
  ): Int {
    if (birthDateMillis <= 0L && birthDateMillis > referenceMillis) return 0
    val birth = Calendar.getInstance().apply { timeInMillis = birthDateMillis }
    val ref = Calendar.getInstance().apply { timeInMillis = referenceMillis }
    if (birth.after(ref)) return 0
    var age = ref.get(Calendar.YEAR) - birth.get(Calendar.YEAR)
    val refMonth = ref.get(Calendar.MONTH)
    val birthMonth = birth.get(Calendar.MONTH)
    if (refMonth < birthMonth ||
      (refMonth == birthMonth && ref.get(Calendar.DAY_OF_MONTH) < birth.get(Calendar.DAY_OF_MONTH))
    ) {
      age--
    }
    return age.coerceAtLeast(0)
  }

  fun isAdult(
    birthDateMillis: Long,
    adultThreshold: Int,
    referenceMillis: Long = System.currentTimeMillis(),
  ): Boolean = calculateAgeYears(birthDateMillis, referenceMillis) >= adultThreshold

  fun generateMembershipNumber(existingNumbers: Set<String>): String {
    var seq = 1001
    while (existingNumbers.contains("SH-$seq")) {
      seq++
    }
    return "SH-$seq"
  }

  fun generateCaseReference(existingRefs: Set<String>, year: Int = Calendar.getInstance().get(Calendar.YEAR)): String {
    var seq = 1
    while (true) {
      val candidate = "DY-$year-${seq.toString().padStart(3, '0')}"
      if (!existingRefs.contains(candidate)) return candidate
      seq++
    }
  }

  fun inviteDocIdForEmail(email: String): String =
    email.trim().lowercase(Locale.ROOT).replace(Regex("[^a-z0-9_\\-]"), "_")

  fun normalizeArabic(text: String): String =
    text.trim()
      .replace("أ", "ا")
      .replace("إ", "ا")
      .replace("آ", "ا")
      .replace("ة", "ه")
      .replace("ى", "ي")
      .lowercase(Locale.ROOT)

  fun findPotentialDuplicates(
    fullName: String,
    fatherName: String,
    birthDateMillis: Long,
    existingMembers: List<Member>,
    excludeMemberId: String? = null,
  ): List<Member> {
    val normName = normalizeArabic(fullName)
    val normFather = normalizeArabic(fatherName)
    if (normName.isBlank()) return emptyList()
    val targetDateStr = formatDate(birthDateMillis)
    return existingMembers.filter { m ->
      m.id != excludeMemberId &&
        normalizeArabic(m.fullName) == normName &&
        (normFather.isBlank() || normalizeArabic(m.fatherName) == normFather) &&
        formatDate(m.birthDateMillis) == targetDateStr
    }
  }

  fun parseBirthDateInput(yyyyMmDd: String): Long? {
    val parts = yyyyMmDd.trim().split("-", "/", ".")
    if (parts.size != 3) return null
    val year = parts[0].toIntOrNull() ?: return null
    val month = parts[1].toIntOrNull() ?: return null
    val day = parts[2].toIntOrNull() ?: return null
    if (year !in 1900..2035 || month !in 1..12 || day !in 1..31) return null
    return Calendar.getInstance().apply {
      set(Calendar.YEAR, year)
      set(Calendar.MONTH, month - 1)
      set(Calendar.DAY_OF_MONTH, day)
      set(Calendar.HOUR_OF_DAY, 12)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis
  }
}
