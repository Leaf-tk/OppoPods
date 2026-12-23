package moe.chenxy.oppopods.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import moe.chenxy.oppopods.R
import moe.chenxy.oppopods.ui.util.WideContentBox
import moe.chenxy.oppopods.ui.util.rememberIsWideScreen
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.rememberTopAppBarState
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ChevronBackward
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 二级页统一 Glass 外壳。
 *
 * `popupHost = {}` 使页面内的 `GlassDialog`、`GlassBottomSheet`、`GlassDropdownPreference`
 * 统一挂载到根 Scaffold，避免在 `pageBackdrop` 内自采样。
 */
@Composable
fun SecondaryPageScaffold(
    title: String,
    onBack: (() -> Unit)? = null,
    blurEnabled: Boolean = LocalBlurEnabled.current,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable (PaddingValues, ScrollBehavior) -> Unit,
) {
    val wide = rememberIsWideScreen()
    val scrollBehavior = MiuixScrollBehavior(rememberTopAppBarState())
    val barBackdrop = rememberBlurBackdrop(blurEnabled)

    Scaffold(
        popupHost = { },
        topBar = {
            GlassTopAppBar(
                title = title,
                backdrop = barBackdrop,
                progressiveBlur = barBackdrop != null,
                expandable = !wide,
                scrollBehavior = scrollBehavior,
                navigationIcon = {
                    if (onBack != null) {
                        val layoutDirection = LocalLayoutDirection.current
                        GlassIconButton(onClick = onBack) {
                            Icon(
                                painter = rememberSymbolPainter(MiuixIcons.Symbol.ChevronBackward),
                                contentDescription = stringResource(R.string.calibration_back),
                                tint = MiuixTheme.colorScheme.onBackground,
                                modifier = Modifier
                                    .size(28.dp)
                                    .graphicsLayer {
                                        if (layoutDirection == LayoutDirection.Rtl) scaleX = -1f
                                    },
                            )
                        }
                    }
                },
                actions = actions,
            )
        },
        contentWindowInsets = WindowInsets.systemBars.add(WindowInsets.displayCutout)
            .only(WindowInsetsSides.Horizontal),
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (barBackdrop != null) Modifier.layerBackdrop(barBackdrop) else Modifier)
        ) {
            WideContentBox { sidePadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = sidePadding)
                ) {
                    content(padding, scrollBehavior)
                }
            }
        }
    }
}
