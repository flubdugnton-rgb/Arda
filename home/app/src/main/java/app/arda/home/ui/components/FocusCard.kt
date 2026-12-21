package app.arda.home.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import app.arda.home.ui.theme.ArdaMotion
import app.arda.home.ui.theme.ArdaShapes
import app.arda.home.ui.theme.FocusKind

/**
 * A focusable card that lifts like tvOS: springs up in size, casts a growing shadow and shows a soft specular sheen in
 * its top-left corner while focused. Center/Enter clicks it.
 */
@Composable
fun FocusCard(
    kind: FocusKind,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onFocus: () -> Unit = {},
    onLongClick: (() -> Unit)? = null,
    shape: Shape = if (kind == FocusKind.TILE) ArdaShapes.Tile else ArdaShapes.Card,
    content: @Composable BoxScope.(focused: Boolean) -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    var longPressed by remember { mutableStateOf(false) }
    val focused by interaction.collectIsFocusedAsState()
    val spring = spring<Float>(dampingRatio = ArdaMotion.SPRING_DAMPING, stiffness = ArdaMotion.SPRING_STIFFNESS)
    val scale by animateFloatAsState(ArdaMotion.focusScale(kind, focused), spring, label = "focusScale")
    val lift by animateFloatAsState(if (focused) 1f else 0f, spring, label = "focusLift")

    LaunchedEffect(focused) { if (focused) onFocus() }

    Box(
        modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .shadow(elevation = (24 * lift).dp, shape = shape, clip = false)
            .clip(shape)
            .onKeyEvent { e ->
                val select = e.key == Key.DirectionCenter || e.key == Key.Enter || e.key == Key.NumPadEnter
                if (!select) return@onKeyEvent false
                when (e.type) {
                    KeyEventType.KeyDown -> {
                        if (e.nativeKeyEvent.repeatCount > 0 && onLongClick != null && !longPressed) {
                            longPressed = true
                            onLongClick()
                        }
                        true
                    }
                    KeyEventType.KeyUp -> {
                        if (longPressed) longPressed = false else onClick()
                        true
                    }
                    else -> false
                }
            }
            .focusable(interactionSource = interaction),
    ) {
        content(focused)
        if (lift > 0.01f) {
            Box(
                Modifier
                    .matchParentSize()
                    .graphicsLayer { alpha = lift }
                    .background(
                        Brush.linearGradient(
                            0f to Color.White.copy(alpha = 0.22f),
                            0.45f to Color.Transparent,
                            start = Offset.Zero,
                            end = Offset(600f, 400f),
                        ),
                    ),
            )
        }
    }
}
