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

  const val MIN_VALID_BIRTH_DATE_MILLIS = -2_524_521_600_000L // 1890-01-01T00:00:00Z
  const val DEFAULT_ADULT_AGE_THRESHOLD = 17

  fun effectiveAdultAgeThreshold(configuredThreshold: Long = DEFAULT_ADULT_AGE_THRESHOLD.toLong()): Int =
    configuredThreshold.toInt().coerceIn(10, DEFAULT_ADULT_AGE_THRESHOLD)

  fun formatNumber(value: Long): String = numberFormat.format(value)

  fun formatIqd(amount: Long): String = "${numberFormat.format(amount)} د.ع"

  fun formatDate(millis: Long): String {
    if (millis == 0L) return "غير محدد"
    val cal = Calendar.getInstance().apply { timeInMillis = millis }
    val year = cal.get(Calendar.YEAR)
    if (year in 1890..2100) return year.toString()
    return dateFormat.format(Date(millis))
  }

  fun formatTimestamp(ts: Timestamp?): String {
    val date = ts?.toDate() ?: return "الآن"
    return dateTimeFormat.format(date)
  }

  fun hasKnownBirthDate(
    birthDateMillis: Long,
    referenceMillis: Long = System.currentTimeMillis(),
  ): Boolean {
    if (birthDateMillis == 0L || birthDateMillis < MIN_VALID_BIRTH_DATE_MILLIS) return false
    val cal = Calendar.getInstance().apply { timeInMillis = birthDateMillis }
    val year = cal.get(Calendar.YEAR)
    val currentYear = Calendar.getInstance().apply { timeInMillis = referenceMillis }.get(Calendar.YEAR)
    return year in 1890..currentYear
  }

  fun calculateAgeYears(
    birthDateMillis: Long,
    referenceMillis: Long = System.currentTimeMillis(),
  ): Int {
    if (!hasKnownBirthDate(birthDateMillis, referenceMillis)) return 0
    val birthCal = Calendar.getInstance().apply { timeInMillis = birthDateMillis }
    val refCal = Calendar.getInstance().apply { timeInMillis = referenceMillis }
    val birthYear = birthCal.get(Calendar.YEAR)
    val refYear = refCal.get(Calendar.YEAR)
    if (birthYear > refYear) return 0
    return (refYear - birthYear).coerceAtLeast(0)
  }

  fun isAdult(
    birthDateMillis: Long,
    adultThreshold: Int = DEFAULT_ADULT_AGE_THRESHOLD,
    referenceMillis: Long = System.currentTimeMillis(),
  ): Boolean {
    if (!hasKnownBirthDate(birthDateMillis, referenceMillis)) return false
    return calculateAgeYears(birthDateMillis, referenceMillis) >= adultThreshold
  }

  fun formatAgeLabel(
    birthDateMillis: Long,
    adultThreshold: Int = DEFAULT_ADULT_AGE_THRESHOLD,
    referenceMillis: Long = System.currentTimeMillis(),
  ): String {
    if (!hasKnownBirthDate(birthDateMillis, referenceMillis)) return "غير محدد"
    val age = calculateAgeYears(birthDateMillis, referenceMillis)
    val cls = if (age >= adultThreshold) "بالغ" else "غير بالغ"
    return "$age سنة ($cls)"
  }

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
      .replace(Regex("[\\u064B-\\u065F\\u0670\\u0640]"), "")
      .replace(Regex("\\s+"), " ")
      .replace("أ", "ا")
      .replace("إ", "ا")
      .replace("آ", "ا")
      .replace("ة", "ه")
      .replace("ى", "ي")
      .lowercase(Locale.ROOT)

  fun findDuplicateMembersByName(
    fullName: String,
    existingMembers: List<Member>,
    excludeMemberId: String? = null,
  ): List<Member> {
    val normName = normalizeArabic(fullName)
    if (normName.isBlank()) return emptyList()
    return existingMembers.filter { m ->
      m.id != excludeMemberId && normalizeArabic(m.fullLineageName) == normName
    }
  }

  fun parseBirthYearInput(yearStr: String): Long? {
    val clean = yearStr.trim()
    val year = clean.toIntOrNull() ?: return null
    val currentYear = Calendar.getInstance().get(Calendar.YEAR)
    if (year !in 1890..currentYear) return null
    return try {
      Calendar.getInstance().apply {
        isLenient = false
        clear()
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, 0)
        set(Calendar.DAY_OF_MONTH, 1)
        set(Calendar.HOUR_OF_DAY, 12)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
      }.timeInMillis
    } catch (_: Exception) {
      null
    }
  }

  fun parseBirthDateInput(yyyyMmDd: String): Long? {
    val clean = yyyyMmDd.trim()
    if (clean.length == 4 && clean.all { it.isDigit() }) {
      return parseBirthYearInput(clean)
    }
    val parts = clean.split("-", "/", ".")
    if (parts.size == 1) {
      return parseBirthYearInput(parts[0])
    }
    if (parts.size != 3) return null
    val year = parts[0].toIntOrNull() ?: return null
    val month = parts[1].toIntOrNull() ?: return null
    val day = parts[2].toIntOrNull() ?: return null
    val currentYear = Calendar.getInstance().get(Calendar.YEAR)
    if (year !in 1890..currentYear || month !in 1..12 || day !in 1..31) return null
    return try {
      Calendar.getInstance().apply {
        isLenient = false
        clear()
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, month - 1)
        set(Calendar.DAY_OF_MONTH, day)
        set(Calendar.HOUR_OF_DAY, 12)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
      }.timeInMillis
    } catch (_: Exception) {
      null
    }
  }
}
