package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Diversity3
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.CaseStatus
import com.example.model.PaymentStatus
import com.example.ui.theme.GoldDeepText
import com.example.ui.theme.GoldSoftBg
import com.example.ui.theme.MutedGold
import com.example.ui.theme.StatusExemptBg
import com.example.ui.theme.StatusExemptText
import com.example.ui.theme.StatusPaidBg
import com.example.ui.theme.StatusPaidText
import com.example.ui.theme.StatusPartialBg
import com.example.ui.theme.StatusPartialText
import com.example.ui.theme.StatusUnpaidBg
import com.example.ui.theme.StatusUnpaidText
import com.example.util.ClanFormatters
import com.example.viewmodel.DiwanWorkspaceData

@Composable
fun DiwanCard(
  modifier: Modifier = Modifier,
  onClick: (() -> Unit)? = null,
  containerColor: Color = MaterialTheme.colorScheme.surface,
  borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
  contentPadding: androidx.compose.ui.unit.Dp = 16.dp,
  content: @Composable ColumnScope.() -> Unit,
) {
  val shape = MaterialTheme.shapes.medium
  Card(
    modifier = modifier
      .fillMaxWidth()
      .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    shape = shape,
    colors = CardDefaults.cardColors(containerColor = containerColor),
    border = BorderStroke(1.dp, borderColor),
    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
  ) {
    Column(modifier = Modifier.padding(contentPadding), content = content)
  }
}

@Composable
fun StatTile(
  title: String,
  value: String,
  icon: ImageVector,
  modifier: Modifier = Modifier,
  subtitle: String? = null,
  accentBg: Color = MaterialTheme.colorScheme.primaryContainer,
  accentTint: Color = MaterialTheme.colorScheme.primary,
  onClick: (() -> Unit)? = null,
) {
  DiwanCard(modifier = modifier, onClick = onClick, contentPadding = 14.dp) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
      )
      Spacer(Modifier.width(8.dp))
      Box(
        modifier = Modifier
          .size(32.dp)
          .clip(RoundedCornerShape(8.dp))
          .background(accentBg),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = title,
          tint = accentTint,
          modifier = Modifier.size(18.dp),
        )
      }
    }
    Spacer(Modifier.height(10.dp))
    Text(
      text = value,
      style = MaterialTheme.typography.titleLarge,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.onSurface,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    if (!subtitle.isNullOrBlank()) {
      Spacer(Modifier.height(2.dp))
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun MinimalProgressBar(
  progress: Float,
  modifier: Modifier = Modifier,
  fillColor: Color = MaterialTheme.colorScheme.primary,
  trackColor: Color = MaterialTheme.colorScheme.surfaceVariant,
) {
  val clamped = progress.coerceIn(0f, 1f)
  Canvas(
    modifier = modifier
      .fillMaxWidth()
      .height(8.dp),
  ) {
    val radius = CornerRadius(size.height / 2f, size.height / 2f)
    drawRoundRect(
      color = trackColor,
      topLeft = Offset.Zero,
      size = size,
      cornerRadius = radius,
    )
    if (clamped > 0f) {
      drawRoundRect(
        color = fillColor,
        topLeft = Offset.Zero,
        size = Size(width = size.width * clamped, height = size.height),
        cornerRadius = radius,
      )
    }
  }
}

@Composable
fun MinimalDiyahSummaryChart(
  targetAmount: Long,
  collectedAmount: Long,
  remainingAmount: Long,
  modifier: Modifier = Modifier,
) {
  val denominator = (collectedAmount + remainingAmount).coerceAtLeast(targetAmount).coerceAtLeast(1L)
  val collectedRatio = (collectedAmount.toFloat() / denominator.toFloat()).coerceIn(0f, 1f)
  val remainingRatio = (remainingAmount.toFloat() / denominator.toFloat()).coerceIn(0f, 1f - collectedRatio)
  val pctText = String.format(java.util.Locale.US, "%.1f%%", collectedRatio * 100f)

  val collectedColor = MaterialTheme.colorScheme.primary
  val remainingColor = MutedGold
  val trackColor = MaterialTheme.colorScheme.surfaceVariant

  Column(modifier = modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "نسبة التحصيل الإجمالية",
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = pctText,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
      )
    }
    Spacer(Modifier.height(8.dp))
    Canvas(
      modifier = Modifier
        .fillMaxWidth()
        .height(10.dp),
    ) {
      val corner = CornerRadius(size.height / 2f, size.height / 2f)
      drawRoundRect(
        color = trackColor,
        topLeft = Offset.Zero,
        size = size,
        cornerRadius = corner,
      )
      val collectedWidth = size.width * collectedRatio
      val remainingWidth = size.width * remainingRatio
      if (collectedWidth > 0f) {
        drawRoundRect(
          color = collectedColor,
          topLeft = Offset.Zero,
          size = Size(width = collectedWidth, height = size.height),
          cornerRadius = corner,
        )
      }
      if (remainingWidth > 0f) {
        drawRoundRect(
          color = remainingColor,
          topLeft = Offset(x = collectedWidth, y = 0f),
          size = Size(width = remainingWidth, height = size.height),
          cornerRadius = corner,
        )
      }
    }
    Spacer(Modifier.height(10.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      ChartLegendItem(color = collectedColor, label = "المحصل", value = ClanFormatters.formatIqd(collectedAmount))
      ChartLegendItem(color = remainingColor, label = "المتبقي", value = ClanFormatters.formatIqd(remainingAmount))
      ChartLegendItem(color = trackColor, label = "المستهدف", value = ClanFormatters.formatIqd(targetAmount))
    }
  }
}

@Composable
private fun ChartLegendItem(
  color: Color,
  label: String,
  value: String,
) {
  Column {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Box(
        modifier = Modifier
          .size(8.dp)
          .clip(CircleShape)
          .background(color),
      )
      Spacer(Modifier.width(5.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Spacer(Modifier.height(2.dp))
    Text(
      text = value,
      style = MaterialTheme.typography.labelMedium,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.onSurface,
    )
  }
}

@Composable
fun KeyValueRow(
  label: String,
  value: String,
  valueColor: Color = MaterialTheme.colorScheme.onSurface,
  showDivider: Boolean = true,
) {
  Column(modifier = Modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 8.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(Modifier.width(12.dp))
      Text(
        text = value,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.SemiBold,
        color = valueColor,
      )
    }
    if (showDivider) {
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
  }
}

@Composable
fun MinimalPill(
  text: String,
  modifier: Modifier = Modifier,
  containerColor: Color = MaterialTheme.colorScheme.surfaceVariant,
  contentColor: Color = MaterialTheme.colorScheme.onSurface,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(999.dp),
    color = containerColor,
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.SemiBold,
      color = contentColor,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
    )
  }
}

@Composable
fun PaymentStatusBadge(status: PaymentStatus, modifier: Modifier = Modifier) {
  val (bg, fg) = when (status) {
    PaymentStatus.COMPLETED -> StatusPaidBg to StatusPaidText
    PaymentStatus.PARTIAL -> StatusPartialBg to StatusPartialText
    PaymentStatus.UNPAID -> GoldSoftBg to GoldDeepText
    PaymentStatus.REFUSED -> StatusUnpaidBg to StatusUnpaidText
    PaymentStatus.EXEMPTED -> StatusExemptBg to StatusExemptText
    PaymentStatus.NOT_INCLUDED -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
  }
  MinimalPill(text = status.arabicLabel, modifier = modifier, containerColor = bg, contentColor = fg)
}

@Composable
fun CaseStatusBadge(status: CaseStatus, modifier: Modifier = Modifier) {
  val (bg, fg) = when (status) {
    CaseStatus.OPEN -> GoldSoftBg to GoldDeepText
    CaseStatus.COMPLETED -> StatusPaidBg to StatusPaidText
    CaseStatus.CLOSED -> StatusExemptBg to StatusExemptText
  }
  MinimalPill(text = status.arabicLabel, modifier = modifier, containerColor = bg, contentColor = fg)
}

@Composable
fun SectionHeader(
  title: String,
  actionLabel: String? = null,
  onAction: (() -> Unit)? = null,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 2.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = title,
      style = MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.onBackground,
    )
    if (actionLabel != null && onAction != null) {
      TextButton(onClick = onAction, modifier = Modifier.minimumInteractiveComponentSize()) {
        Text(
          text = actionLabel,
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.primary,
        )
      }
    }
  }
}

@Composable
fun MinimalSearchField(
  value: String,
  onValueChange: (String) -> Unit,
  placeholder: String,
  modifier: Modifier = Modifier,
) {
  OutlinedTextField(
    value = value,
    onValueChange = onValueChange,
    modifier = modifier.fillMaxWidth(),
    placeholder = {
      Text(
        text = placeholder,
        style = MaterialTheme.typography.bodyMedium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    },
    leadingIcon = {
      Icon(
        Icons.Outlined.Search,
        contentDescription = "بحث",
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    },
    trailingIcon = {
      if (value.isNotEmpty()) {
        IconButton(onClick = { onValueChange("") }) {
          Icon(Icons.Outlined.Close, contentDescription = "مسح")
        }
      }
    },
    singleLine = true,
    shape = RoundedCornerShape(12.dp),
    colors = OutlinedTextFieldDefaults.colors(
      focusedBorderColor = MaterialTheme.colorScheme.primary,
      unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
      focusedContainerColor = MaterialTheme.colorScheme.surface,
      unfocusedContainerColor = MaterialTheme.colorScheme.surface,
    ),
  )
}

@Composable
fun EmptyStateView(
  icon: ImageVector,
  title: String,
  subtitle: String,
  actionLabel: String? = null,
  onAction: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  DiwanCard(modifier = modifier) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 20.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Box(
        modifier = Modifier
          .size(52.dp)
          .clip(CircleShape)
          .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = title,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(26.dp),
        )
      }
      Spacer(Modifier.height(12.dp))
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
      )
      Spacer(Modifier.height(6.dp))
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
      if (actionLabel != null && onAction != null) {
        Spacer(Modifier.height(16.dp))
        Button(
          onClick = onAction,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("empty_state_action"),
        ) {
          Text(actionLabel)
        }
      }
    }
  }
}

@Composable
fun SkeletonLoadingList(count: Int = 4) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    repeat(count) {
      DiwanCard {
        Box(
          modifier = Modifier
            .fillMaxWidth(0.5f)
            .height(14.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant),
        )
        Spacer(Modifier.height(10.dp))
        Box(
          modifier = Modifier
            .fillMaxWidth(0.82f)
            .height(11.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(MaterialTheme.colorScheme.outlineVariant),
        )
      }
    }
  }
}

@Composable
fun ConfirmSensitiveDialog(
  title: String,
  message: String,
  confirmLabel: String = "تأكيد",
  isDestructive: Boolean = false,
  onConfirm: () -> Unit,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = MaterialTheme.colorScheme.surface,
    icon = {
      Icon(
        imageVector = Icons.Outlined.WarningAmber,
        contentDescription = title,
        tint = if (isDestructive) StatusUnpaidText else MaterialTheme.colorScheme.primary,
      )
    },
    title = { Text(title, style = MaterialTheme.typography.titleLarge) },
    text = { Text(message, style = MaterialTheme.typography.bodyMedium) },
    confirmButton = {
      Button(
        onClick = {
          onConfirm()
          onDismiss()
        },
        shape = RoundedCornerShape(10.dp),
        colors = if (isDestructive) {
          ButtonDefaults.buttonColors(containerColor = StatusUnpaidText, contentColor = Color.White)
        } else {
          ButtonDefaults.buttonColors()
        },
        modifier = Modifier.testTag("confirm_dialog_ok"),
      ) {
        Text(confirmLabel)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, modifier = Modifier.testTag("confirm_dialog_cancel")) {
        Text("إلغاء")
      }
    },
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlobalSearchSheet(
  data: DiwanWorkspaceData,
  onDismiss: () -> Unit,
  onOpenMember: (String) -> Unit,
  onOpenBranch: (String) -> Unit,
  onOpenFamily: (String) -> Unit,
  onOpenCase: (String) -> Unit,
) {
  var query by remember { mutableStateOf("") }
  val q = ClanFormatters.normalizeArabic(query)

  val matchedMembers = remember(q, data.members) {
    if (q.isBlank()) emptyList()
    else data.members.filter {
      ClanFormatters.normalizeArabic(it.fullLineageName).contains(q) ||
        it.primaryPhone.contains(query.trim()) ||
        (it.secondaryPhone?.contains(query.trim()) == true) ||
        it.membershipNumber.lowercase().contains(query.trim().lowercase())
    }.take(15)
  }
  val matchedBranches = remember(q, data.branches) {
    if (q.isBlank()) emptyList()
    else data.branches.filter { ClanFormatters.normalizeArabic(it.name).contains(q) }.take(8)
  }
  val matchedFamilies = remember(q, data.families) {
    if (q.isBlank()) emptyList()
    else data.families.filter { ClanFormatters.normalizeArabic(it.name).contains(q) }.take(8)
  }
  val matchedCases = remember(q, data.cases) {
    if (q.isBlank()) emptyList()
    else data.cases.filter {
      ClanFormatters.normalizeArabic(it.title).contains(q) ||
        it.referenceNumber.lowercase().contains(query.trim().lowercase())
    }.take(8)
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp)
        .padding(bottom = 24.dp),
    ) {
      Text(
        text = "البحث في الديوان",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
      )
      Spacer(Modifier.height(10.dp))
      MinimalSearchField(
        value = query,
        onValueChange = { query = it },
        placeholder = "ابحث بالاسم، الهاتف، العضوية، الفخذ أو الدية...",
        modifier = Modifier.testTag("global_search_input"),
      )
      Spacer(Modifier.height(12.dp))
      if (q.isBlank()) {
        Text(
          text = "اكتب كلمة البحث للانتقال السريع إلى ملف الفرد أو الفخذ أو العائلة أو الدية.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      } else if (matchedMembers.isEmpty() && matchedBranches.isEmpty() && matchedFamilies.isEmpty() && matchedCases.isEmpty()) {
        EmptyStateView(
          icon = Icons.Outlined.Search,
          title = "لا توجد نتائج مطابقة",
          subtitle = "جرّب البحث بالاسم الأول أو رقم الهاتف أو رقم العضوية.",
        )
      } else {
        LazyColumn(
          modifier = Modifier
            .fillMaxWidth()
            .height(380.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          if (matchedMembers.isNotEmpty()) {
            item {
              Text(
                "الأفراد (${matchedMembers.size})",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
              )
            }
            items(matchedMembers, key = { "m_${it.id}" }) { m ->
              val fam = data.familiesById[m.familyId]?.name ?: ""
              val br = data.branchesById[m.branchId]?.name ?: ""
              val phonePart = if (m.primaryPhone.isNotBlank()) " • ${m.primaryPhone}" else ""
              SearchResultRow(
                icon = Icons.Outlined.Person,
                title = m.fullLineageName,
                subtitle = "${m.membershipNumber} • $br - $fam$phonePart",
                onClick = {
                  onDismiss()
                  onOpenMember(m.id)
                },
              )
            }
          }
          if (matchedBranches.isNotEmpty()) {
            item {
              Text(
                "الأفخاذ (${matchedBranches.size})",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
              )
            }
            items(matchedBranches, key = { "b_${it.id}" }) { b ->
              SearchResultRow(
                icon = Icons.Outlined.AccountTree,
                title = b.name,
                subtitle = "فخذ عشائري",
                onClick = {
                  onDismiss()
                  onOpenBranch(b.id)
                },
              )
            }
          }
          if (matchedFamilies.isNotEmpty()) {
            item {
              Text(
                "العوائل (${matchedFamilies.size})",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
              )
            }
            items(matchedFamilies, key = { "f_${it.id}" }) { f ->
              val br = data.branchesById[f.branchId]?.name ?: ""
              SearchResultRow(
                icon = Icons.Outlined.Diversity3,
                title = f.name,
                subtitle = br,
                onClick = {
                  onDismiss()
                  onOpenFamily(f.id)
                },
              )
            }
          }
          if (matchedCases.isNotEmpty()) {
            item {
              Text(
                "الديات (${matchedCases.size})",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
              )
            }
            items(matchedCases, key = { "c_${it.id}" }) { c ->
              SearchResultRow(
                icon = Icons.Outlined.Gavel,
                title = c.title,
                subtitle = "${c.referenceNumber} • ${ClanFormatters.formatIqd(c.targetAmount)}",
                onClick = {
                  onDismiss()
                  onOpenCase(c.id)
                },
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun SearchResultRow(
  icon: ImageVector,
  title: String,
  subtitle: String,
  onClick: () -> Unit,
) {
  DiwanCard(onClick = onClick, contentPadding = 12.dp) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Column {
          Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
          Text(
            subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      Icon(
        Icons.AutoMirrored.Outlined.ArrowForward,
        contentDescription = "فتح",
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(18.dp),
      )
    }
  }
}
