package com.example.util

sealed interface OptionalFieldPatch {
  data class SetValue(val value: String) : OptionalFieldPatch
  data object DeleteField : OptionalFieldPatch
}

object FieldPatchHelper {
  fun normalizeOptional(raw: String?, maxLength: Int): String? =
    raw?.trim()?.takeIf { it.isNotEmpty() }?.take(maxLength)

  fun optionalPatch(raw: String?, maxLength: Int): OptionalFieldPatch {
    val clean = normalizeOptional(raw, maxLength)
    return if (clean == null) OptionalFieldPatch.DeleteField else OptionalFieldPatch.SetValue(clean)
  }

  fun sanitizeTribeDescription(raw: String?): String =
    raw?.trim()?.take(500).orEmpty()
}
