package com.example.ui.components

import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalLiquidGlassPalette
import com.example.ui.theme.StatusPaidBg
import com.example.ui.theme.StatusPaidText

object AlSheikhMotion {
  const val FAST_MS = 180
  const val STANDARD_MS = 260
  const val EMPHASIZED_MS = 320

  val standardTween = tween<Float>(
    durationMillis = STANDARD_MS,
    easing = FastOutSlowInEasing,
  )

  val standardIntOffsetTween = tween<IntOffset>(
    durationMillis = STANDARD_MS,
    easing = FastOutSlowInEasing,
  )

  // Apple-inspired fluid Spring presets
  val fluidSpring = spring<Float>(
    dampingRatio = 0.82f,
    stiffness = Spring.StiffnessMediumLow,
  )

  val snappySpring = spring<Float>(
    dampingRatio = 0.78f,
    stiffness = Spring.StiffnessMedium,
  )

  val subtleSpring = spring<Float>(
    dampingRatio = 0.88f,
    stiffness = Spring.StiffnessMediumLow,
  )

  val fluidIntOffsetSpring = spring<IntOffset>(
    dampingRatio = 0.86f,
    stiffness = Spring.StiffnessMediumLow,
  )
}

/**
 * Checks Android's system Reduce Motion / Animator Duration Scale setting safely.
 */
@Composable
fun rememberReduceMotion(): Boolean {
  val context = LocalContext.current
  return remember(context) {
    runCatching {
      Settings.Global.getFloat(
        context.contentResolver,
        Settings.Global.ANIMATOR_DURATION_SCALE,
        1f,
      ) == 0f
    }.getOrDefault(false)
  }
}

/**
 * Tactile Apple-inspired spring press micro-interaction (0.976f on press) respecting Reduce Motion.
 */
fun Modifier.pressableScale(
  interactionSource: MutableInteractionSource,
  enabled: Boolean = true,
  pressedScale: Float = 0.976f,
): Modifier = composed {
  val reduceMotion = rememberReduceMotion()
  val isPressed by interactionSource.collectIsPressedAsState()
  val scale by animateFloatAsState(
    targetValue = if (enabled && isPressed && !reduceMotion) pressedScale else 1f,
    animationSpec = if (reduceMotion) snap() else AlSheikhMotion.snappySpring,
    label = "press_scale",
  )
  this.graphicsLayer {
    scaleX = scale
    scaleY = scale
  }
}

/**
 * Fluid entrance motion keeping nodes mounted in semantics tree and respecting Reduce Motion.
 */
fun Modifier.staggeredEntrance(
  index: Int = 0,
  initialOffsetYDp: Float = 10f,
): Modifier = composed {
  val reduceMotion = rememberReduceMotion()
  if (reduceMotion) return@composed this

  var revealed by remember { mutableStateOf(false) }
  LaunchedEffect(Unit) {
    revealed = true
  }
  val delayMs = (index.coerceIn(0, 6) * 24)
  val alpha by animateFloatAsState(
    targetValue = if (revealed) 1f else 0.01f,
    animationSpec = tween(
      durationMillis = AlSheikhMotion.STANDARD_MS,
      delayMillis = delayMs,
      easing = FastOutSlowInEasing,
    ),
    label = "entrance_alpha",
  )
  val offsetDp by animateFloatAsState(
    targetValue = if (revealed) 0f else initialOffsetYDp,
    animationSpec = tween(
      durationMillis = AlSheikhMotion.EMPHASIZED_MS,
      delayMillis = delayMs,
      easing = FastOutSlowInEasing,
    ),
    label = "entrance_y",
  )
  this.graphicsLayer {
    this.alpha = alpha
    translationY = offsetDp * density
  }
}

/**
 * Smooth vertical counter/metric transition using AnimatedContent.
 */
@Composable
fun AnimatedMetricText(
  text: String,
  modifier: Modifier = Modifier,
  style: TextStyle = LocalTextStyle.current,
  color: Color = Color.Unspecified,
  fontWeight: FontWeight? = null,
  maxLines: Int = 1,
  overflow: TextOverflow = TextOverflow.Ellipsis,
) {
  val reduceMotion = rememberReduceMotion()
  AnimatedContent(
    targetState = text,
    transitionSpec = {
      if (reduceMotion) {
        fadeIn(snap()).togetherWith(fadeOut(snap()))
      } else {
        (fadeIn(tween(AlSheikhMotion.FAST_MS)) +
          slideInVertically(tween(AlSheikhMotion.FAST_MS)) { height -> height / 4 })
          .togetherWith(
            fadeOut(tween(130)) +
              slideOutVertically(tween(130)) { height -> -height / 4 }
          )
      }
    },
    label = "animated_metric",
    modifier = modifier,
  ) { value ->
    Text(
      text = value,
      style = style,
      color = color,
      fontWeight = fontWeight,
      maxLines = maxLines,
      overflow = overflow,
    )
  }
}

/**
 * Smooth spring-inspired expand/collapse panel for secondary sections, menus, or inline filters.
 */
@Composable
fun ExpandableSection(
  expanded: Boolean,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  val reduceMotion = rememberReduceMotion()
  AnimatedVisibility(
    visible = expanded,
    modifier = modifier.animateContentSize(
      animationSpec = if (reduceMotion) snap() else spring(
        dampingRatio = 0.86f,
        stiffness = Spring.StiffnessMediumLow,
      ),
    ),
    enter = if (reduceMotion) fadeIn(snap()) else expandVertically(
      animationSpec = spring(dampingRatio = 0.88f, stiffness = Spring.StiffnessMediumLow),
    ) + fadeIn(tween(AlSheikhMotion.FAST_MS)),
    exit = if (reduceMotion) fadeOut(snap()) else shrinkVertically(
      animationSpec = tween(AlSheikhMotion.FAST_MS, easing = FastOutSlowInEasing),
    ) + fadeOut(tween(140)),
  ) {
    content()
  }
}

/**
 * Frosted glass success banner with animated checkmark badge.
 */
@Composable
fun SuccessFeedbackBanner(
  visible: Boolean,
  message: String,
  modifier: Modifier = Modifier,
) {
  val glass = LocalLiquidGlassPalette.current
  val reduceMotion = rememberReduceMotion()
  AnimatedVisibility(
    visible = visible,
    modifier = modifier,
    enter = if (reduceMotion) fadeIn(snap()) else expandVertically(tween(AlSheikhMotion.FAST_MS)) + fadeIn(tween(AlSheikhMotion.FAST_MS)),
    exit = if (reduceMotion) fadeOut(snap()) else shrinkVertically(tween(AlSheikhMotion.FAST_MS)) + fadeOut(tween(140)),
  ) {
    Surface(
      shape = RoundedCornerShape(16.dp),
      color = StatusPaidBg.copy(alpha = if (glass.isDark) 0.92f else 0.88f),
      border = BorderStroke(0.75.dp, StatusPaidText.copy(alpha = 0.25f)),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start,
      ) {
        Box(
          modifier = Modifier
            .size(26.dp)
            .clip(CircleShape)
            .background(StatusPaidText),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Outlined.Check,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(16.dp),
          )
        }
        Spacer(Modifier.width(10.dp))
        Text(
          text = message,
          style = MaterialTheme.typography.labelLarge,
          color = StatusPaidText,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

/**
 * Warm subtle shimmer brush for skeleton loading cards (pauses cleanly under Reduce Motion).
 */
@Composable
fun rememberWarmShimmerBrush(): Brush {
  val glass = LocalLiquidGlassPalette.current
  val baseColor = glass.glassSubtle
  val highlightColor = glass.glassElevated
  val reduceMotion = rememberReduceMotion()
  if (reduceMotion) {
    return Brush.linearGradient(colors = listOf(baseColor, baseColor))
  }
  val transition = rememberInfiniteTransition(label = "shimmer_transition")
  val shift by transition.animateFloat(
    initialValue = -300f,
    targetValue = 900f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 1250, easing = LinearEasing),
      repeatMode = RepeatMode.Restart,
    ),
    label = "shimmer_shift",
  )
  return Brush.linearGradient(
    colors = listOf(baseColor, highlightColor, baseColor),
    start = Offset(x = shift, y = 0f),
    end = Offset(x = shift + 280f, y = 120f),
  )
}
