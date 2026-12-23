package moe.chenxy.oppopods.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.captionBar
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Job
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import moe.chenxy.oppopods.R
import moe.chenxy.oppopods.ui.components.DynamicGlassNavigationBar
import moe.chenxy.oppopods.ui.components.FloatingBottomBar
import moe.chenxy.oppopods.ui.components.FloatingBottomBarItem
import moe.chenxy.oppopods.ui.components.FloatingBottomBarMode
import moe.chenxy.oppopods.ui.components.LocalRailCenterObstructionStart
import moe.chenxy.oppopods.ui.components.LocalRailStartInset
import moe.chenxy.oppopods.ui.components.LocalRailTitleAlpha
import moe.chenxy.oppopods.ui.components.rememberBlurBackdrop
import moe.chenxy.oppopods.ui.util.rememberIsWideScreen
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
import top.yukonga.miuix.kmp.glass.GlassNavigationRail
import top.yukonga.miuix.kmp.glass.GlassNavigationRailDefaults
import top.yukonga.miuix.kmp.glass.rememberGlassNavigationRailState
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.AppSettings
import top.yukonga.miuix.kmp.icon.symbol.ControlCenter
import top.yukonga.miuix.kmp.icon.symbol.HomeScreen
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.utils.springAnimateToPage

/**
 * 三页外壳：主页 / 功能 / 设置。
 *
 * 与 HyperMusicCover / KernelSU 一致，外壳**不提供顶栏**。顶栏由每一页自己的
 * [moe.chenxy.oppopods.ui.components.PrimaryPageScaffold] 提供，所以左右滑动或
 * 切换分页时，顶栏和大标题会跟着页面一起移动、一起收起。
 *
 * 所有子 Scaffold 都传 `popupHost = {}`，确保玻璃浮层全部挂到根 Scaffold 上，
 * 避免落入任何 `layerBackdrop` 内造成自采样。
 */
@Composable
fun MainShell(
    floatingNavbar: Boolean,
    liquidGlass: Boolean,
    blurEnabled: Boolean,
    railExpanded: Boolean = false,
    onRailExpandedChange: (Boolean) -> Unit = {},
    homeContent: @Composable (extraBottomPadding: Dp, isActive: Boolean) -> Unit,
    featuresContent: @Composable (extraBottomPadding: Dp) -> Unit,
    settingsContent: @Composable (extraBottomPadding: Dp) -> Unit,
) {
    val pagerState = rememberPagerState(pageCount = { 3 })
    var selectedTab by remember { mutableIntStateOf(0) }
    var isNavigating by remember { mutableStateOf(false) }
    var navJob by remember { mutableStateOf<Job?>(null) }
    val scope = rememberCoroutineScope()
    val wide = rememberIsWideScreen()
    val useRail = wide && !floatingNavbar
    val shaderSupported = isRuntimeShaderSupported()
    val blurActive = blurEnabled && shaderSupported
    val pagerBackdrop = rememberBlurBackdrop(blurEnabled)

    val titles = listOf(
        stringResource(R.string.tab_home),
        stringResource(R.string.tab_features),
        stringResource(R.string.settings),
    )
    // 经轮廓面积占比校验的实心符号图标：HomeScreen(0.72) / ControlCenter(0.72) / AppSettings(0.63)
    val icons = remember {
        listOf(
            MiuixIcons.Symbol.HomeScreen.toImageVector(),
            MiuixIcons.Symbol.ControlCenter.toImageVector(),
            MiuixIcons.Symbol.AppSettings.toImageVector(),
        )
    }
    val glassItems = remember(titles, icons) {
        titles.mapIndexed { index, label ->
            GlassNavigationItem(
                icon = icons[index],
                label = label,
                contentDescription = label,
            )
        }
    }

    fun goToPage(index: Int) {
        if (index == selectedTab) return
        navJob?.cancel()
        selectedTab = index
        isNavigating = true
        navJob = scope.launch {
            val myJob = coroutineContext.job
            try {
                if (useRail) pagerState.scrollToPage(index) else pagerState.springAnimateToPage(index)
            } finally {
                if (navJob == myJob) {
                    isNavigating = false
                    if (pagerState.currentPage != index) {
                        selectedTab = pagerState.currentPage
                    }
                }
            }
        }
    }

    LaunchedEffect(pagerState.currentPage) {
        if (!isNavigating && selectedTab != pagerState.currentPage) {
            selectedTab = pagerState.currentPage
        }
    }
    BackHandler(enabled = selectedTab != 0) {
        goToPage(0)
    }

    val pagerContent: @Composable (Dp) -> Unit = { extraBottom ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (pagerBackdrop != null) Modifier.layerBackdrop(pagerBackdrop) else Modifier),
            contentAlignment = Alignment.TopCenter,
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                beyondViewportPageCount = 2,
                overscrollEffect = null,
                userScrollEnabled = true,
            ) { page ->
                when (page) {
                    0 -> homeContent(extraBottom, page == pagerState.currentPage)
                    1 -> featuresContent(extraBottom)
                    else -> settingsContent(extraBottom)
                }
            }
        }
    }

    if (useRail) {
        val railState = rememberGlassNavigationRailState(initialExpanded = railExpanded)
        LaunchedEffect(railState.expanded) {
            if (railState.expanded != railExpanded) {
                onRailExpandedChange(railState.expanded)
            }
        }
        val titleAlpha: () -> Float = remember(railState) { { railState.progress } }
        val centerObstructionStart: () -> Dp = remember(railState) {
            {
                if (!railState.expanded && railState.collapsedWidth > 0.dp) {
                    railState.collapsedStart
                } else {
                    Dp.Unspecified
                }
            }
        }
        val startInset: () -> Dp = remember(railState) {
            {
                (GlassNavigationRailDefaults.Margin + GlassNavigationRailDefaults.ExpandedWidth) *
                    railState.progress
            }
        }
        val safeInsets = WindowInsets.systemBars
            .union(WindowInsets.captionBar)
            .union(WindowInsets.displayCutout)
        val bottomInset = WindowInsets.navigationBars
            .union(WindowInsets.displayCutout)
            .asPaddingValues()
            .calculateBottomPadding()

        Box(Modifier.fillMaxSize()) {
            CompositionLocalProvider(
                LocalRailTitleAlpha provides titleAlpha,
                LocalRailCenterObstructionStart provides centerObstructionStart,
                LocalRailStartInset provides startInset,
            ) {
                pagerContent(bottomInset)
            }
            GlassNavigationRail(
                items = glassItems,
                selectedIndex = selectedTab,
                onSelect = { goToPage(it) },
                backdrop = pagerBackdrop,
                modifier = Modifier.windowInsetsPadding(safeInsets),
                defaultWindowInsetsPadding = false,
                state = railState,
                expandContentDescription = stringResource(R.string.nav_rail_expand),
                collapseContentDescription = stringResource(R.string.nav_rail_collapse),
            )
        }
    } else {
        Scaffold(
            popupHost = { },
            bottomBar = {
                if (floatingNavbar) {
                    val horizontalInsets = WindowInsets.displayCutout
                        .union(WindowInsets.navigationBars)
                        .only(WindowInsetsSides.Horizontal)
                    val navBarHeight = WindowInsets.navigationBars
                        .asPaddingValues()
                        .calculateBottomPadding()
                    val barBottomPadding = if (navBarHeight > 0.dp) 8.dp + navBarHeight else 24.dp
                    val barMode = when {
                        liquidGlass && blurActive && pagerBackdrop != null -> FloatingBottomBarMode.LiquidGlass
                        blurActive && pagerBackdrop != null -> FloatingBottomBarMode.Blur
                        else -> FloatingBottomBarMode.None
                    }
                    val fallbackBackdrop = rememberBlurBackdrop(enableBlur = true)
                    val activeBackdrop = pagerBackdrop ?: fallbackBackdrop
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(horizontalInsets),
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                        if (activeBackdrop != null) {
                            FloatingBottomBar(
                                modifier = Modifier
                                    .padding(horizontal = 24.dp)
                                    .padding(bottom = barBottomPadding),
                                selectedIndex = selectedTab,
                                onSelected = { goToPage(it) },
                                backdrop = activeBackdrop,
                                tabsCount = titles.size,
                                mode = barMode,
                                tabMinWidth = 76.dp,
                            ) { activateTab ->
                                titles.forEachIndexed { index, label ->
                                    FloatingBottomBarItem(
                                        selected = selectedTab == index,
                                        onClick = { activateTab(index) },
                                        modifier = Modifier.defaultMinSize(minWidth = 76.dp),
                                    ) {
                                        Icon(
                                            imageVector = icons[index],
                                            contentDescription = label,
                                        )
                                        Text(
                                            text = label,
                                            fontSize = 11.sp,
                                            lineHeight = 14.sp,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Visible,
                                        )
                                    }
                                }
                            }
                        } else {
                            DynamicGlassNavigationBar(
                                items = glassItems,
                                selectedIndex = selectedTab,
                                onSelect = { goToPage(it) },
                                backdrop = null,
                            )
                        }
                    }
                } else {
                    DynamicGlassNavigationBar(
                        items = glassItems,
                        selectedIndex = selectedTab,
                        onSelect = { goToPage(it) },
                        backdrop = pagerBackdrop,
                    )
                }
            },
        ) { innerPadding ->
            pagerContent(innerPadding.calculateBottomPadding())
        }
    }
}
