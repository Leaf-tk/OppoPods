package moe.chenxy.oppopods.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import moe.chenxy.oppopods.R
import moe.chenxy.oppopods.ui.components.LocalPageBackdrop
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.glass.GlassDropdownPreference
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

@Composable
fun ThemePage(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    config: AppThemeConfig,
    onConfigChange: (AppThemeConfig) -> Unit,
) {
    val pageBackdrop = LocalPageBackdrop.current
    val modeLabels = listOf(
        stringResource(R.string.theme_follow_system),
        stringResource(R.string.theme_light),
        stringResource(R.string.theme_dark),
        stringResource(R.string.theme_monet_system),
        stringResource(R.string.theme_monet_light),
        stringResource(R.string.theme_monet_dark),
    )
    val bottomBarLabels = listOf(
        stringResource(R.string.theme_bottom_bar_default),
        stringResource(R.string.theme_bottom_bar_ios),
    )

    LazyColumn(
        modifier = modifier.fillMaxSize().scrollEndHaptic(),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 12.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp,
        ),
        overscrollEffect = null,
    ) {
        item {
            SmallTitle(text = stringResource(R.string.theme_title))
        }
        item {
            Card(
                modifier = Modifier
                    .padding(horizontal = 12.dp)
                    .padding(bottom = 12.dp)
            ) {
                GlassDropdownPreference(
                    title = stringResource(R.string.theme_title),
                    items = modeLabels,
                    selectedIndex = config.mode.coerceIn(0, modeLabels.lastIndex),
                    backdrop = pageBackdrop,
                    onSelectedIndexChange = {
                        onConfigChange(config.copy(mode = it))
                    },
                )
            }
        }

        item {
            SmallTitle(text = stringResource(R.string.theme_section_navigation))
        }
        item {
            Card(
                modifier = Modifier
                    .padding(horizontal = 12.dp)
                    .padding(bottom = 12.dp)
            ) {
                Column {
                    GlassDropdownPreference(
                        title = stringResource(R.string.theme_bottom_bar_style),
                        items = bottomBarLabels,
                        selectedIndex = if (config.floatingNavbar) 1 else 0,
                        backdrop = pageBackdrop,
                        onSelectedIndexChange = { index ->
                            onConfigChange(
                                config.copy(
                                    floatingNavbar = index == 1,
                                    liquidGlass = index == 1,
                                )
                            )
                        },
                    )
                    if (isRuntimeShaderSupported()) {
                        SwitchPreference(
                            title = stringResource(R.string.theme_background_blur),
                            summary = stringResource(R.string.theme_background_blur_summary),
                            checked = config.blurEnabled,
                            onCheckedChange = {
                                onConfigChange(config.copy(blurEnabled = it))
                            },
                        )
                    }
                }
            }
        }
    }
}
