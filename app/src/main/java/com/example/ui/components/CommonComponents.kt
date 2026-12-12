package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.Diversity3
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.CaseStatus
import com.example.model.PaymentStatus
import com.example.ui.theme.GoldDeepText
import com.example.ui.theme.GoldSoftBg
import com.example.ui.theme.LocalLiquidGlassPalette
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
  containerColor: Color = Color.Unspecified,
  borderColor: Color = Color.Unspecified,
  contentPadding: Dp = 16.dp,
  showBorder: Boolean = true,
  content: @Composable ColumnScope.() -> Unit,
) {
  GlassCard(
    modifier = modifier,
    depth = GlassDepth.REGULAR,
    contentPadding = contentPadding,
    containerTint = if (containerColor != Color.Unspecified) containerColor else null,
    borderTint = when {
      !showBorder -> Color.Transparent
      borderColor != Color.Unspecified -> borderColor
      else -> null
    },
    onClick = onClick,
    content = content,
  )
}

@Composable
fun DiwanTonalWell(
  modifier: Modifier = Modifier,
  onClick: (() -> Unit)? = null,
  containerColor: Color = Color.Unspecified,
  contentPadding: Dp = 14.dp,
  content: @Composable ColumnScope.() -> Unit,
) {
  GlassCard(
    modifier = modifier,
    depth = GlassDepth.SUBTLE,
    shape = RoundedCornerShape(16.dp),
    cornerRadiusDp = 16.dp,
    contentPadding = contentPadding,
    containerTint = if (containerColor != Color.Unspecified) containerColor else null,
    onClick = onClick,
    content = content,
  )
}

@Composable
fun StatTile(
  title: String,
  value: String,
  icon: ImageVector,
  modifier: Modifier = Modifier,
  subtitle: String? = null,
  accentBg: Color = LocalLiquidGlassPalette.current.accentSoftBg,
  accentTint: Color = LocalLiquidGlassPalette.current.accentTint,
  onClick: (() -> Unit)? = null,
) {
  GlassStatCard(
    title = title,
    value = value,
    icon = icon,
    modifier = modifier,
    subtitle = subtitle,
    accentBg = accentBg,
    accentTint = accentTint,
    onClick = onClick,
  )
}

@Composable
fun MinimalProgressBar(
  progress: Float,
  modifier: Modifier = Modifier,
  fillColor: Color = MaterialTheme.colorScheme.primary,
  trackColor: Color = LocalLiquidGlassPalette.current.glassSubtle,
) {
  val reduceMotion = rememberReduceMotion()
  val clamped = progress.coerceIn(0f, 1f)
  val animatedProgress by animateFloatAsState(
    targetValue = clamped,
    animationSpec = if (reduceMotion) snap() else tween(
      durationMillis = AlSheikhMotion.EMPHASIZED_MS,
      easing = FastOutSlowInEasing,
    ),
    label = "minimal_progress",
  )
  Canvas(
    modifier = modifier
      .fillMaxWidth()
      .height(9.dp),
  ) {
    val radius = CornerRadius(size.height / 2f, size.height / 2f)
    drawRoundRect(
      color = trackColor,
      topLeft = Offset.Zero,
      size = size,
      cornerRadius = radius,
    )
    if (animatedProgress > 0f) {
      drawRoundRect(
        color = fillColor,
        topLeft = Offset.Zero,
        size = Size(width = size.width * animatedProgress, height = size.height),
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
  val glass = LocalLiquidGlassPalette.current
  val reduceMotion = rememberReduceMotion()
  val denominator = (collectedAmount + remainingAmount).coerceAtLeast(targetAmount).coerceAtLeast(1L)
  val targetCollectedRatio = (collectedAmount.toFloat() / denominator.toFloat()).coerceIn(0f, 1f)
  val targetRemainingRatio = (remainingAmount.toFloat() / denominator.toFloat()).coerceIn(0f, 1f - targetCollectedRatio)

  val animatedCollectedRatio by animateFloatAsState(
    targetValue = targetCollectedRatio,
    animationSpec = if (reduceMotion) snap() else tween(durationMillis = AlSheikhMotion.EMPHASIZED_MS, easing = FastOutSlowInEasing),
    label = "chart_collected_ratio",
  )
  val animatedRemainingRatio by animateFloatAsState(
    targetValue = targetRemainingRatio,
    animationSpec = if (reduceMotion) snap() else tween(durationMillis = AlSheikhMotion.EMPHASIZED_MS, easing = FastOutSlowInEasing),
    label = "chart_remaining_ratio",
  )
  val pctText = String.format(java.util.Locale.US, "%.1f%%", targetCollectedRatio * 100f)

  val collectedColor = StatusPaidText
  val remainingColor = MutedGold
  val trackColor = glass.glassSubtle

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
      AnimatedMetricText(
        text = pctText,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = glass.accentTint,
      )
    }
    Spacer(Modifier.height(10.dp))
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
      val collectedWidth = size.width * animatedCollectedRatio
      val remainingWidth = size.width * animatedRemainingRatio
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
    Spacer(Modifier.height(12.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      ChartLegendItem(
        color = collectedColor,
        label = "المحصل",
        value = ClanFormatters.formatIqd(collectedAmount),
        modifier = Modifier.weight(1f),
      )
      ChartLegendItem(
        color = remainingColor,
        label = "المتبقي",
        value = ClanFormatters.formatIqd(remainingAmount),
        modifier = Modifier.weight(1f),
      )
      ChartLegendItem(
        color = MaterialTheme.colorScheme.outline,
        label = "المستهدف",
        value = ClanFormatters.formatIqd(targetAmount),
        modifier = Modifier.weight(1f),
      )
    }
  }
}

@Composable
private fun ChartLegendItem(
  color: Color,
  label: String,
  value: String,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier) {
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
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
    Spacer(Modifier.height(2.dp))
    Text(
      text = value,
      style = MaterialTheme.typography.labelMedium,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.onSurface,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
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
  val glass = LocalLiquidGlassPalette.current
  Column(modifier = Modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 10.dp),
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
        textAlign = TextAlign.End,
      )
    }
    if (showDivider) {
      HorizontalDivider(
        thickness = 0.75.dp,
        color = glass.glassBorder.copy(alpha = 0.45f),
      )
    }
  }
}

@Composable
fun MinimalPill(
  text: String,
  modifier: Modifier = Modifier,
  containerColor: Color = LocalLiquidGlassPalette.current.glassSubtle,
  contentColor: Color = MaterialTheme.colorScheme.onSurface,
) {
  val glass = LocalLiquidGlassPalette.current
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(999.dp),
    color = containerColor,
    border = BorderStroke(0.7.dp, glass.specularTopRim.copy(alpha = 0.55f)),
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
    PaymentStatus.NOT_INCLUDED -> MaterialTheme.colorScheme.surfaceContainerHigh to MaterialTheme.colorScheme.onSurfaceVariant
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
  val glass = LocalLiquidGlassPalette.current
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
          color = glass.accentTint,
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
  GlassSearchBar(
    value = value,
    onValueChange = onValueChange,
    placeholder = placeholder,
    modifier = modifier,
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
  val glass = LocalLiquidGlassPalette.current
  GlassCard(modifier = modifier, depth = GlassDepth.REGULAR, contentPadding = 24.dp) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 10.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Surface(
        modifier = Modifier.size(68.dp),
        shape = CircleShape,
        color = glass.accentSoftBg,
        border = BorderStroke(1.dp, glass.specularTopRim),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Surface(
            modifier = Modifier.size(46.dp),
            shape = CircleShape,
            color = glass.glassElevated,
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = icon,
                contentDescription = title,
                tint = glass.accentTint,
                modifier = Modifier.size(24.dp),
              )
            }
          }
        }
      }
      Spacer(Modifier.height(14.dp))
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
        Spacer(Modifier.height(18.dp))
        GlassButton(
          onClick = onAction,
          tone = GlassButtonTone.PRIMARY,
          modifier = Modifier.testTag("empty_state_action"),
        ) {
          Text(actionLabel)
        }
      }
    }
  }
}

@Composable
fun SkeletonLoadingList(count: Int = 4) {
  val shimmer = rememberWarmShimmerBrush()
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    repeat(count) { idx ->
      GlassCard(modifier = Modifier.staggeredEntrance(idx), depth = GlassDepth.REGULAR) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(
            modifier = Modifier
              .fillMaxWidth(0.48f)
              .height(15.dp)
              .clip(RoundedCornerShape(8.dp))
              .background(shimmer),
          )
          Box(
            modifier = Modifier
              .width(56.dp)
              .height(22.dp)
              .clip(RoundedCornerShape(999.dp))
              .background(shimmer),
          )
        }
        Spacer(Modifier.height(12.dp))
        Box(
          modifier = Modifier
            .fillMaxWidth(0.82f)
            .height(11.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(shimmer),
        )
        Spacer(Modifier.height(8.dp))
        Box(
          modifier = Modifier
            .fillMaxWidth(0.62f)
            .height(10.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(shimmer),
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
  val glass = LocalLiquidGlassPalette.current
  GlassDialog(
    onDismissRequest = onDismiss,
    title = title,
    icon = {
      Surface(
        modifier = Modifier.size(48.dp),
        shape = CircleShape,
        color = if (isDestructive) StatusUnpaidBg else glass.accentSoftBg,
        border = BorderStroke(0.9.dp, glass.specularTopRim),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Outlined.WarningAmber,
            contentDescription = title,
            tint = if (isDestructive) StatusUnpaidText else glass.accentTint,
            modifier = Modifier.size(23.dp),
          )
        }
      }
    },
    confirmButton = {
      GlassButton(
        onClick = {
          onConfirm()
          onDismiss()
        },
        tone = if (isDestructive) GlassButtonTone.DESTRUCTIVE else GlassButtonTone.PRIMARY,
        modifier = Modifier.testTag("confirm_dialog_ok"),
      ) {
        Text(confirmLabel)
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .testTag("confirm_dialog_cancel"),
      ) {
        Text("إلغاء")
      }
    },
  ) {
    Text(
      message,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.Center,
      modifier = Modifier.fillMaxWidth(),
    )
  }
}

@Composable
fun GlobalSearchSheet(
  data: DiwanWorkspaceData,
  onDismiss: () -> Unit,
  onOpenMember: (String) -> Unit,
  onOpenBranch: (String) -> Unit,
  onOpenFamily: (String) -> Unit,
  onOpenCase: (String) -> Unit,
) {
  val glass = LocalLiquidGlassPalette.current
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

  GlassBottomSheet(onDismissRequest = onDismiss) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 18.dp)
        .padding(bottom = 24.dp),
    ) {
      Text(
        text = "البحث الشامل في الديوان",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
      )
      Spacer(Modifier.height(10.dp))
      GlassSearchBar(
        value = query,
        onValueChange = { query = it },
        placeholder = "ابحث بالاسم، الهاتف، العضوية، الفخذ أو الدية...",
        modifier = Modifier.testTag("global_search_input"),
      )
      Spacer(Modifier.height(14.dp))
      if (q.isBlank()) {
        DiwanTonalWell {
          Text(
            text = "اكتب كلمة البحث للانتقال السريع إلى ملف الفرد أو الفخذ أو العائلة أو الدية.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      } else if (matchedMembers.isEmpty() && matchedBranches.isEmpty() && matchedFamilies.isEmpty() && matchedCases.isEmpty()) {
        EmptyStateView(
          icon = Icons.Outlined.Search,
          title = "لا توجد نتائج مطابقة",
          subtitle = "جرّب البحث بالاسم الكامل أو رقم الهاتف أو رقم العضوية.",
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
                color = glass.accentTint,
              )
            }
            itemsIndexed(matchedMembers, key = { _, m -> "m_${m.id}" }) { idx, m ->
              val fam = data.familiesById[m.familyId]?.name ?: ""
              val br = data.branchesById[m.branchId]?.name ?: ""
              val phonePart = if (m.primaryPhone.isNotBlank()) " • ${m.primaryPhone}" else ""
              SearchResultRow(
                icon = Icons.Outlined.Person,
                title = m.fullLineageName,
                subtitle = "${m.membershipNumber} • $br - $fam$phonePart",
                modifier = Modifier.staggeredEntrance(idx),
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
                color = glass.accentTint,
              )
            }
            itemsIndexed(matchedBranches, key = { _, b -> "b_${b.id}" }) { idx, b ->
              SearchResultRow(
                icon = Icons.Outlined.AccountTree,
                title = b.name,
                subtitle = "فخذ عشائري",
                modifier = Modifier.staggeredEntrance(idx),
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
                color = glass.accentTint,
              )
            }
            itemsIndexed(matchedFamilies, key = { _, f -> "f_${f.id}" }) { idx, f ->
              val br = data.branchesById[f.branchId]?.name ?: ""
              SearchResultRow(
                icon = Icons.Outlined.Diversity3,
                title = f.name,
                subtitle = br,
                modifier = Modifier.staggeredEntrance(idx),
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
                color = glass.accentTint,
              )
            }
            itemsIndexed(matchedCases, key = { _, c -> "c_${c.id}" }) { idx, c ->
              SearchResultRow(
                icon = Icons.Outlined.Gavel,
                title = c.title,
                subtitle = "${c.referenceNumber} • ${ClanFormatters.formatIqd(c.targetAmount)}",
                modifier = Modifier.staggeredEntrance(idx),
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
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
) {
  val glass = LocalLiquidGlassPalette.current
  GlassCard(onClick = onClick, depth = GlassDepth.REGULAR, contentPadding = 12.dp, modifier = modifier) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
        Surface(
          modifier = Modifier.size(36.dp),
          shape = RoundedCornerShape(11.dp),
          color = glass.accentSoftBg,
          border = BorderStroke(0.7.dp, glass.specularTopRim),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              icon,
              contentDescription = null,
              tint = glass.accentTint,
              modifier = Modifier.size(18.dp),
            )
          }
        }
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
