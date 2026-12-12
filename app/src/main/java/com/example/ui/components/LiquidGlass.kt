package com.example.ui.components

import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.CharcoalHero
import com.example.ui.theme.CharcoalPrimary
import com.example.ui.theme.DarkGoldAccent
import com.example.ui.theme.DarkText
import com.example.ui.theme.LocalLiquidGlassPalette

enum class GlassDepth {
  SUBTLE,
  REGULAR,
  ELEVATED,
  HERO,
}

enum class GlassButtonTone {
  PRIMARY,
  GOLD,
  TONAL,
  OUTLINED,
  DESTRUCTIVE,
}

data class GlassNavDestination(
  val route: String,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
)

/**
 * Applies hardware-accelerated RenderEffect blur on Android 12+ (API 31+) for ambient backdrop layers,
 * with a clean zero-overhead fallback on older OS levels and Robolectric software renderers.
 */
fun Modifier.liquidGlassBackdropBlur(radiusDp: Dp = 28.dp): Modifier {
  if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return this
  return this.graphicsLayer {
    val px = radiusDp.toPx().coerceAtLeast(1f)
    renderEffect = AndroidRenderEffect
      .createBlurEffect(px, px, Shader.TileMode.CLAMP)
      .asComposeRenderEffect()
  }
}

/**
 * Calm layered atmospheric backdrop with subtle blurred light orbs so translucent glass cards show depth.
 * Blur is applied exclusively to the static ambient layer so scrolling lists maintain full frame rate.
 */
@Composable
fun LiquidGlassAmbientBackground(
  modifier: Modifier = Modifier,
  content: @Composable BoxScope.() -> Unit,
) {
  val glass = LocalLiquidGlassPalette.current
  Box(
    modifier = modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          colors = listOf(glass.ambientTop, MaterialTheme.colorScheme.background, glass.ambientBottom),
        ),
      ),
  ) {
    // Soft ambient illumination layer (blurred on API 31+, soft radial gradient fallback on <31)
    Canvas(
      modifier = Modifier
        .fillMaxSize()
        .liquidGlassBackdropBlur(42.dp),
    ) {
      val topOrbCenter = Offset(x = size.width * 0.82f, y = size.height * 0.10f)
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(glass.ambientOrbGold, Color.Transparent),
          center = topOrbCenter,
          radius = size.minDimension * 0.68f,
        ),
        radius = size.minDimension * 0.68f,
        center = topOrbCenter,
      )
      val lowerOrbCenter = Offset(x = size.width * 0.14f, y = size.height * 0.56f)
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(glass.ambientOrbCool, Color.Transparent),
          center = lowerOrbCenter,
          radius = size.minDimension * 0.62f,
        ),
        radius = size.minDimension * 0.62f,
        center = lowerOrbCenter,
      )
    }
    content()
  }
}

/**
 * Core translucent Liquid Glass container with depth-calibrated alpha, specular light rim,
 * subtle inner gradient sheen, and spring press feedback when clickable.
 */
@Composable
fun GlassCard(
  modifier: Modifier = Modifier,
  depth: GlassDepth = GlassDepth.REGULAR,
  shape: Shape = RoundedCornerShape(22.dp),
  cornerRadiusDp: Dp = 22.dp,
  contentPadding: Dp = 16.dp,
  containerTint: Color? = null,
  borderTint: Color? = null,
  onClick: (() -> Unit)? = null,
  content: @Composable ColumnScope.() -> Unit,
) {
  val glass = LocalLiquidGlassPalette.current
  val interactionSource = remember { MutableInteractionSource() }
  val baseColor = containerTint ?: when (depth) {
    GlassDepth.SUBTLE -> glass.glassSubtle
    GlassDepth.REGULAR -> glass.glassRegular
    GlassDepth.ELEVATED -> glass.glassElevated
    GlassDepth.HERO -> if (glass.isDark) Color(0xD91A1816) else Color(0xEB181715)
  }
  val topSheen = when (depth) {
    GlassDepth.HERO -> Color(0x24D5B675)
    else -> glass.innerSheenTop
  }
  val bottomSheen = when (depth) {
    GlassDepth.HERO -> CharcoalHero.copy(alpha = 0.94f)
    else -> glass.innerSheenBottom
  }
  val rimTopColor = borderTint ?: when (depth) {
    GlassDepth.HERO -> DarkGoldAccent.copy(alpha = 0.42f)
    GlassDepth.ELEVATED -> glass.specularTopRim
    GlassDepth.REGULAR -> glass.specularTopRim.copy(alpha = 0.85f)
    GlassDepth.SUBTLE -> glass.glassBorder.copy(alpha = 0.55f)
  }
  val rimBottomColor = borderTint ?: when (depth) {
    GlassDepth.HERO -> DarkGoldAccent.copy(alpha = 0.14f)
    else -> glass.specularBottomRim
  }
  val elevationShadow = when (depth) {
    GlassDepth.ELEVATED -> 10.dp
    GlassDepth.HERO -> 12.dp
    GlassDepth.REGULAR -> 3.dp
    GlassDepth.SUBTLE -> 0.dp
  }

  val clickableMod = if (onClick != null) {
    Modifier
      .pressableScale(interactionSource = interactionSource, enabled = true)
      .clip(shape)
      .clickable(
        interactionSource = interactionSource,
        indication = androidx.compose.material3.ripple(),
        onClick = onClick,
      )
  } else {
    Modifier.clip(shape)
  }

  Surface(
    modifier = modifier
      .fillMaxWidth()
      .then(
        if (elevationShadow > 0.dp) {
          Modifier.shadow(
            elevation = elevationShadow,
            shape = shape,
            ambientColor = glass.shadowColor,
            spotColor = glass.shadowColor,
          )
        } else {
          Modifier
        },
      )
      .then(clickableMod),
    shape = shape,
    color = baseColor,
    tonalElevation = 0.dp,
    shadowElevation = 0.dp,
  ) {
    Column(
      modifier = Modifier
        .background(
          Brush.verticalGradient(
            colors = listOf(topSheen, Color.Transparent, bottomSheen),
          ),
        )
        .drawBehind {
          val strokePx = if (depth == GlassDepth.SUBTLE) 0.75.dp.toPx() else 1.dp.toPx()
          val r = cornerRadiusDp.toPx()
          drawRoundRect(
            brush = Brush.verticalGradient(
              colors = listOf(rimTopColor, glass.glassBorder.copy(alpha = 0.35f), rimBottomColor),
            ),
            cornerRadius = CornerRadius(r, r),
            style = Stroke(width = strokePx),
          )
        }
        .padding(contentPadding),
      content = content,
    )
  }
}

/**
 * Tactile Liquid Glass button with calibrated sheen, specular border, and spring press physics.
 */
@Composable
fun GlassButton(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  tone: GlassButtonTone = GlassButtonTone.PRIMARY,
  shape: Shape = RoundedCornerShape(14.dp),
  contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
  content: @Composable RowScope.() -> Unit,
) {
  val glass = LocalLiquidGlassPalette.current
  val interactionSource = remember { MutableInteractionSource() }

  val containerColor = when (tone) {
    GlassButtonTone.PRIMARY -> MaterialTheme.colorScheme.primary
    GlassButtonTone.GOLD -> if (glass.isDark) DarkGoldAccent else Color(0xFFB58E44)
    GlassButtonTone.TONAL -> glass.glassElevated
    GlassButtonTone.OUTLINED -> glass.glassSubtle
    GlassButtonTone.DESTRUCTIVE -> com.example.ui.theme.StatusUnpaidText
  }
  val contentColor = when (tone) {
    GlassButtonTone.PRIMARY -> MaterialTheme.colorScheme.onPrimary
    GlassButtonTone.GOLD -> CharcoalPrimary
    GlassButtonTone.TONAL -> MaterialTheme.colorScheme.onSurface
    GlassButtonTone.OUTLINED -> MaterialTheme.colorScheme.onSurface
    GlassButtonTone.DESTRUCTIVE -> Color.White
  }
  val borderStroke = when (tone) {
    GlassButtonTone.TONAL -> BorderStroke(0.9.dp, glass.specularTopRim)
    GlassButtonTone.OUTLINED -> BorderStroke(0.9.dp, glass.glassBorder)
    GlassButtonTone.GOLD -> BorderStroke(0.8.dp, Color.White.copy(alpha = 0.42f))
    GlassButtonTone.PRIMARY -> BorderStroke(0.75.dp, Color.White.copy(alpha = 0.16f))
    GlassButtonTone.DESTRUCTIVE -> BorderStroke(0.75.dp, Color.White.copy(alpha = 0.22f))
  }

  Button(
    onClick = onClick,
    enabled = enabled,
    interactionSource = interactionSource,
    shape = shape,
    contentPadding = contentPadding,
    border = borderStroke,
    colors = ButtonDefaults.buttonColors(
      containerColor = containerColor,
      contentColor = contentColor,
      disabledContainerColor = containerColor.copy(alpha = 0.42f),
      disabledContentColor = contentColor.copy(alpha = 0.55f),
    ),
    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp),
    modifier = modifier
      .heightIn(min = 48.dp)
      .pressableScale(interactionSource = interactionSource, enabled = enabled),
    content = content,
  )
}

/**
 * Floating capsule Liquid Glass bottom navigation bar with RTL-safe spring sliding pill indicator
 * and explicit navigation bar safe area insets.
 */
@Composable
fun GlassNavigationBar(
  items: List<GlassNavDestination>,
  selectedRoute: String?,
  onSelect: (GlassNavDestination) -> Unit,
  modifier: Modifier = Modifier,
) {
  val glass = LocalLiquidGlassPalette.current
  val reduceMotion = rememberReduceMotion()
  val selectedIndex = items.indexOfFirst { it.route == selectedRoute }.coerceAtLeast(0)

  Box(
    modifier = modifier
      .fillMaxWidth()
      .navigationBarsPadding()
      .padding(horizontal = 16.dp, vertical = 10.dp),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      shape = RoundedCornerShape(30.dp),
      color = glass.glassElevated,
      border = BorderStroke(1.dp, glass.specularTopRim),
      modifier = Modifier
        .fillMaxWidth()
        .shadow(
          elevation = 16.dp,
          shape = RoundedCornerShape(30.dp),
          ambientColor = glass.shadowColor,
          spotColor = glass.shadowColor,
        )
        .testTag("floating_glass_nav_bar"),
    ) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .background(
            Brush.verticalGradient(
              colors = listOf(glass.innerSheenTop, Color.Transparent, glass.innerSheenBottom),
            ),
          )
          .padding(horizontal = 6.dp, vertical = 6.dp),
      ) {
        BoxWithConstraints(
          modifier = Modifier
            .fillMaxWidth()
            .height(58.dp),
        ) {
          val slotWidth = if (items.isNotEmpty()) maxWidth / items.size else maxWidth
          val indicatorOffset by animateDpAsState(
            targetValue = slotWidth * selectedIndex,
            animationSpec = if (reduceMotion) snap() else spring(
              dampingRatio = 0.80f,
              stiffness = Spring.StiffnessMediumLow,
            ),
            label = "glass_nav_indicator_offset",
          )

          // Animated gliding liquid glass selection pill
          if (items.isNotEmpty()) {
            Box(
              modifier = Modifier
                .offset(x = indicatorOffset)
                .width(slotWidth)
                .fillMaxHeight()
                .padding(horizontal = 2.dp),
            ) {
              Surface(
                shape = RoundedCornerShape(24.dp),
                color = glass.accentSoftBg,
                border = BorderStroke(0.85.dp, glass.accentTint.copy(alpha = 0.28f)),
                modifier = Modifier
                  .fillMaxSize()
                  .testTag("glass_nav_active_pill"),
              ) {}
            }
          }

          Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            items.forEach { item ->
              val isSelected = selectedRoute == item.route
              val interactionSource = remember { MutableInteractionSource() }
              val iconScale by animateFloatAsState(
                targetValue = if (isSelected) 1.08f else 1f,
                animationSpec = if (reduceMotion) snap() else AlSheikhMotion.snappySpring,
                label = "nav_icon_scale",
              )
              val itemTint by animateColorAsState(
                targetValue = if (isSelected) glass.accentTint else MaterialTheme.colorScheme.onSurfaceVariant,
                animationSpec = tween(AlSheikhMotion.FAST_MS),
                label = "nav_item_tint",
              )

              Column(
                modifier = Modifier
                  .weight(1f)
                  .fillMaxHeight()
                  .minimumInteractiveComponentSize()
                  .clip(RoundedCornerShape(24.dp))
                  .pressableScale(interactionSource)
                  .clickable(
                    interactionSource = interactionSource,
                    indication = androidx.compose.material3.ripple(bounded = true),
                    onClick = { onSelect(item) },
                  )
                  .testTag(item.testTag),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
              ) {
                Icon(
                  imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                  contentDescription = item.label,
                  tint = itemTint,
                  modifier = Modifier
                    .size(21.dp)
                    .graphicsLayer {
                      scaleX = iconScale
                      scaleY = iconScale
                    },
                )
                Spacer(Modifier.height(2.dp))
                Text(
                  text = item.label,
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                  color = if (isSelected) MaterialTheme.colorScheme.onSurface else itemTint,
                  maxLines = 1,
                  softWrap = false,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }
      }
    }
  }
}

/**
 * Translucent Liquid Glass Top Toolbar with specular bottom border and frosted action pills.
 */
@Composable
fun GlassToolbar(
  title: String,
  modifier: Modifier = Modifier,
  subtitle: String? = null,
  onBack: (() -> Unit)? = null,
  backTestTag: String? = null,
  leadingContent: (@Composable RowScope.() -> Unit)? = null,
  actions: @Composable RowScope.() -> Unit = {},
) {
  val glass = LocalLiquidGlassPalette.current
  Column(
    modifier = modifier
      .fillMaxWidth()
      .background(
        Brush.verticalGradient(
          colors = listOf(glass.glassElevated, glass.glassRegular),
        ),
      )
      .statusBarsPadding(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .heightIn(min = 60.dp)
        .padding(horizontal = 12.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.weight(1f),
      ) {
        if (onBack != null) {
          val backMod = if (backTestTag != null) Modifier.testTag(backTestTag) else Modifier
          Surface(
            onClick = onBack,
            shape = CircleShape,
            color = glass.glassSubtle,
            border = BorderStroke(0.75.dp, glass.specularTopRim),
            modifier = backMod.minimumInteractiveComponentSize().size(42.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = "رجوع",
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp),
              )
            }
          }
          Spacer(Modifier.width(10.dp))
        }
        if (leadingContent != null) {
          leadingContent()
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          if (!subtitle.isNullOrBlank()) {
            Text(
              text = subtitle,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        content = actions,
      )
    }
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(0.8.dp)
        .background(glass.specularBottomRim),
    )
  }
}

/**
 * Translucent Glass Stat Card with luminous icon container and animated spring metric value.
 */
@Composable
fun GlassStatCard(
  title: String,
  value: String,
  icon: ImageVector,
  modifier: Modifier = Modifier,
  subtitle: String? = null,
  accentBg: Color = LocalLiquidGlassPalette.current.accentSoftBg,
  accentTint: Color = LocalLiquidGlassPalette.current.accentTint,
  onClick: (() -> Unit)? = null,
) {
  GlassCard(
    modifier = modifier,
    depth = GlassDepth.REGULAR,
    contentPadding = 15.dp,
    onClick = onClick,
  ) {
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
      Surface(
        shape = RoundedCornerShape(11.dp),
        color = accentBg,
        border = BorderStroke(0.75.dp, accentTint.copy(alpha = 0.22f)),
        modifier = Modifier.size(34.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = icon,
            contentDescription = title,
            tint = accentTint,
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }
    Spacer(Modifier.height(10.dp))
    AnimatedMetricText(
      text = value,
      style = MaterialTheme.typography.titleLarge,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.onSurface,
    )
    if (!subtitle.isNullOrBlank()) {
      Spacer(Modifier.height(3.dp))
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

/**
 * Translucent capsule Glass Search Bar (input mode) or interactive search trigger button.
 */
@Composable
fun GlassSearchBar(
  value: String,
  onValueChange: (String) -> Unit,
  placeholder: String,
  modifier: Modifier = Modifier,
) {
  val glass = LocalLiquidGlassPalette.current
  OutlinedTextField(
    value = value,
    onValueChange = onValueChange,
    modifier = modifier.fillMaxWidth(),
    placeholder = {
      Text(
        text = placeholder,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    },
    leadingIcon = {
      Icon(
        Icons.Outlined.Search,
        contentDescription = "بحث",
        tint = glass.accentTint,
        modifier = Modifier.size(20.dp),
      )
    },
    trailingIcon = {
      AnimatedVisibility(
        visible = value.isNotEmpty(),
        enter = scaleIn(tween(150)) + fadeIn(tween(150)),
        exit = scaleOut(tween(120)) + fadeOut(tween(120)),
      ) {
        IconButton(onClick = { onValueChange("") }) {
          Icon(
            Icons.Outlined.Close,
            contentDescription = "مسح",
            modifier = Modifier.size(18.dp),
          )
        }
      }
    },
    singleLine = true,
    shape = RoundedCornerShape(18.dp),
    colors = OutlinedTextFieldDefaults.colors(
      focusedBorderColor = glass.accentTint,
      unfocusedBorderColor = glass.glassBorder,
      focusedContainerColor = glass.glassElevated,
      unfocusedContainerColor = glass.glassSubtle,
      focusedTextColor = MaterialTheme.colorScheme.onSurface,
      unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
    ),
  )
}

/**
 * Unified Glass Input Field with translucent background, frosted border, and adaptive Light/Dark contrast.
 */
@Composable
fun GlassInputField(
  value: String,
  onValueChange: (String) -> Unit,
  label: String,
  modifier: Modifier = Modifier,
  placeholder: String? = null,
  leadingIcon: ImageVector? = null,
  singleLine: Boolean = true,
  minLines: Int = 1,
  maxLines: Int = if (singleLine) 1 else 5,
  enabled: Boolean = true,
  readOnly: Boolean = false,
  isError: Boolean = false,
  supportingText: @Composable (() -> Unit)? = null,
  trailingIcon: @Composable (() -> Unit)? = null,
  keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
  keyboardActions: KeyboardActions = KeyboardActions.Default,
  visualTransformation: VisualTransformation = VisualTransformation.None,
) {
  val glass = LocalLiquidGlassPalette.current
  OutlinedTextField(
    value = value,
    onValueChange = onValueChange,
    modifier = modifier.fillMaxWidth(),
    label = { Text(label) },
    placeholder = if (placeholder != null) {
      { Text(placeholder, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    } else null,
    leadingIcon = if (leadingIcon != null) {
      { Icon(leadingIcon, contentDescription = null, tint = glass.accentTint) }
    } else null,
    trailingIcon = trailingIcon,
    supportingText = supportingText,
    singleLine = singleLine,
    minLines = minLines,
    maxLines = maxLines,
    enabled = enabled,
    readOnly = readOnly,
    isError = isError,
    keyboardOptions = keyboardOptions,
    keyboardActions = keyboardActions,
    visualTransformation = visualTransformation,
    shape = RoundedCornerShape(16.dp),
    colors = OutlinedTextFieldDefaults.colors(
      focusedBorderColor = glass.accentTint,
      unfocusedBorderColor = glass.glassBorder,
      focusedContainerColor = glass.glassElevated,
      unfocusedContainerColor = glass.glassSubtle,
      disabledContainerColor = glass.glassSubtle.copy(alpha = 0.5f),
    ),
  )
}

/**
 * Translucent Liquid Glass Modal Bottom Sheet with capsule drag handle and luminous top edge.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlassBottomSheet(
  onDismissRequest: () -> Unit,
  modifier: Modifier = Modifier,
  content: @Composable ColumnScope.() -> Unit,
) {
  val glass = LocalLiquidGlassPalette.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  ModalBottomSheet(
    onDismissRequest = onDismissRequest,
    sheetState = sheetState,
    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    containerColor = glass.glassElevated,
    scrimColor = glass.scrim,
    contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
    dragHandle = {
      Box(
        modifier = Modifier
          .padding(top = 10.dp, bottom = 6.dp)
          .width(42.dp)
          .height(4.dp)
          .clip(CircleShape)
          .background(glass.glassBorder),
      )
    },
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .navigationBarsPadding(),
      content = content,
    )
  }
}

/**
 * Translucent Liquid Glass Dialog container with layered specular rim, icon slot, and actions.
 */
@Composable
fun GlassDialog(
  onDismissRequest: () -> Unit,
  modifier: Modifier = Modifier,
  title: String? = null,
  icon: (@Composable () -> Unit)? = null,
  properties: DialogProperties = DialogProperties(usePlatformDefaultWidth = true),
  confirmButton: (@Composable () -> Unit)? = null,
  dismissButton: (@Composable () -> Unit)? = null,
  content: @Composable ColumnScope.() -> Unit,
) {
  val glass = LocalLiquidGlassPalette.current
  Dialog(
    onDismissRequest = onDismissRequest,
    properties = properties,
  ) {
    GlassCard(
      modifier = modifier,
      depth = GlassDepth.ELEVATED,
      shape = RoundedCornerShape(26.dp),
      cornerRadiusDp = 26.dp,
      contentPadding = 22.dp,
      borderTint = glass.specularTopRim,
    ) {
      if (icon != null) {
        Box(
          modifier = Modifier.fillMaxWidth(),
          contentAlignment = Alignment.Center,
        ) {
          icon()
        }
        Spacer(Modifier.height(12.dp))
      }
      if (!title.isNullOrBlank()) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
          textAlign = TextAlign.Center,
          modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(12.dp))
      }
      content()
      if (confirmButton != null || dismissButton != null) {
        Spacer(Modifier.height(18.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (dismissButton != null) dismissButton()
          if (confirmButton != null) confirmButton()
        }
      }
    }
  }
}
