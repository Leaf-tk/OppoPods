package moe.chenxy.oppopods.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.theme.MiuixTheme

val LocalPageBackdrop = compositionLocalOf<LayerBackdrop?> { null }
val LocalBlurEnabled = compositionLocalOf { true }
val LocalRailTitleAlpha = compositionLocalOf<() -> Float> { { 1f } }
val LocalRailCenterObstructionStart = compositionLocalOf<() -> Dp> { { Dp.Unspecified } }
val LocalRailStartInset = compositionLocalOf<() -> Dp> { { 0.dp } }

@Composable
fun rememberBlurBackdrop(enableBlur: Boolean): LayerBackdrop? {
    if (!enableBlur || !isRuntimeShaderSupported()) return null
    val surface = MiuixTheme.colorScheme.surface
    return rememberLayerBackdrop(backgroundColor = surface)
}

/**
 * Applies the dynamic expanded GlassNavigationRail start inset during the layout phase,
 * so rail animations never recompose or clip the underlying backdrop capture.
 */
@Composable
fun Modifier.railStartInset(): Modifier {
    val startInsetProvider = LocalRailStartInset.current
    return this.layout { measurable, constraints ->
        val insetPx = startInsetProvider().roundToPx().coerceAtLeast(0)
        val innerConstraints = if (constraints.hasBoundedWidth) {
            constraints.copy(
                minWidth = (constraints.minWidth - insetPx).coerceAtLeast(0),
                maxWidth = (constraints.maxWidth - insetPx).coerceAtLeast(0),
            )
        } else {
            constraints
        }
        val placeable = measurable.measure(innerConstraints)
        val totalWidth = (placeable.width + insetPx).coerceIn(constraints.minWidth, constraints.maxWidth)
        layout(totalWidth, placeable.height) {
            placeable.placeRelative(insetPx, 0)
        }
    }
}
