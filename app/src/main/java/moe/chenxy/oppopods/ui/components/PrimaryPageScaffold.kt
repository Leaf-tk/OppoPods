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
import androidx.compose.foundation.layout.systemBars
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import moe.chenxy.oppopods.ui.util.WideContentBox
import moe.chenxy.oppopods.ui.util.rememberIsWideScreen
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.rememberTopAppBarState
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.glass.GlassTopAppBar

/**
 * 一级页（分页 Tab）外壳：顶栏归页面自身持有，左右滑动分页时顶栏与内容同步移动。
 *
 * `layerBackdrop` 放在内层容器（padding/inset 之前），仅包正文；`popupHost = {}`
 * 确保所有玻璃弹窗/菜单提升到根 Scaffold，避免自采样闪退。
 */
@Composable
fun PrimaryPageScaffold(
    title: String,
    blurEnabled: Boolean,
    extraBottomPadding: Dp = 0.dp,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable (PaddingValues, ScrollBehavior) -> Unit,
) {
    val wide = rememberIsWideScreen()
    val scrollBehavior = MiuixScrollBehavior(rememberTopAppBarState())
    val barBackdrop = rememberBlurBackdrop(blurEnabled)
    val railTitleAlpha = LocalRailTitleAlpha.current
    val railCenterObstructionStart = LocalRailCenterObstructionStart.current

    Scaffold(
        popupHost = { },
        topBar = {
            GlassTopAppBar(
                title = title,
                backdrop = barBackdrop,
                progressiveBlur = barBackdrop != null,
                expandable = !wide,
                scrollBehavior = scrollBehavior,
                contentModifier = Modifier.railStartInset(),
                titleAlpha = railTitleAlpha,
                centerObstructionStart = railCenterObstructionStart(),
                navigationIcon = navigationIcon,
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
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .railStartInset()
            ) {
                WideContentBox { sidePadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = sidePadding)
                    ) {
                        content(
                            PaddingValues(
                                top = padding.calculateTopPadding(),
                                bottom = padding.calculateBottomPadding() + extraBottomPadding,
                            ),
                            scrollBehavior,
                        )
                    }
                }
            }
        }
    }
}
