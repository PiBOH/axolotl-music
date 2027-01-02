/*
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

@file:OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
)
@file:Suppress("FunctionName", "ktlint:standard:no-wildcard-imports")

package com.metrolist.shared.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.metrolist.shared.generated.resources.*
import com.metrolist.shared.settings.AnimatedCoverResolution
import com.metrolist.shared.settings.ConvxPlayerBackgroundStyle
import com.metrolist.shared.settings.ConvxPlayerLook
import com.metrolist.shared.settings.ConvxSliderStyle
import com.metrolist.shared.settings.CanvasSource
import com.metrolist.shared.settings.AppLayout
import com.metrolist.shared.settings.DensityScale
import com.metrolist.shared.settings.LibraryGridColumnsRange
import com.metrolist.shared.settings.MiniPlayerType
import com.metrolist.shared.settings.MusicVideoQuality
import com.metrolist.shared.settings.PlayerBackgroundStyle
import com.metrolist.shared.settings.PlayerThumbnailStyle
import com.metrolist.shared.settings.PlayerType
import com.metrolist.shared.settings.QualityBadgeStyle
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.settings.WrappedStyle
import com.metrolist.shared.settings.AppleSliderStyle
import com.metrolist.shared.settings.SliderStyle
import com.metrolist.shared.settings.ThemeMode
import com.metrolist.shared.settings.ThemePaletteStyle
import com.metrolist.shared.settings.desktopDefaultOpenTab
import com.metrolist.shared.settings.desktopDefaultOpenTabs
import com.metrolist.shared.settings.isDesktopMac
import com.metrolist.shared.settings.normalizeDefaultOpenTab
import com.metrolist.shared.settings.updateDefaultOpenTab
import com.metrolist.shared.ui.icons.MetrolistIcons
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

@Composable
internal fun SettingsUiRegistryBuilder.registerAppearanceSettings(host: SharedSettingsHost) {
    val settings = Settings.shared
    val themeChoices =
        listOf(
            SettingsChoice(
                ThemeMode.AUTO.name,
                stringResource(Res.string.audio_quality_auto),
                preview = { ThemeModePreview(ThemeMode.AUTO) },
            ),
            SettingsChoice(
                ThemeMode.LIGHT.name,
                stringResource(Res.string.theme_mode_light),
                preview = { ThemeModePreview(ThemeMode.LIGHT) },
            ),
            SettingsChoice(
                ThemeMode.DARK.name,
                stringResource(Res.string.theme_mode_dark),
                preview = { ThemeModePreview(ThemeMode.DARK) },
            ),
            SettingsChoice(
                ThemeMode.PURE_BLACK.name,
                stringResource(Res.string.pure_black),
                preview = { ThemeModePreview(ThemeMode.PURE_BLACK) },
            ),
        )
    val selectedThemeMode = settings.themeMode
    val paletteChoices =
        listOf(
            SettingsChoice(ThemePaletteStyle.DYNAMIC.name, stringResource(Res.string.theme_palette_dynamic)),
            SettingsChoice(ThemePaletteStyle.TONAL_SPOT.name, stringResource(Res.string.theme_palette_tonal_spot)),
            SettingsChoice(ThemePaletteStyle.VIBRANT.name, stringResource(Res.string.theme_palette_vibrant)),
            SettingsChoice(ThemePaletteStyle.EXPRESSIVE.name, stringResource(Res.string.expressive_style)),
            SettingsChoice(ThemePaletteStyle.RAINBOW.name, stringResource(Res.string.theme_palette_rainbow)),
            SettingsChoice(ThemePaletteStyle.FRUIT_SALAD.name, stringResource(Res.string.theme_palette_fruit_salad)),
            SettingsChoice(ThemePaletteStyle.MONOCHROME.name, stringResource(Res.string.theme_palette_monochrome)),
            SettingsChoice(ThemePaletteStyle.NEUTRAL.name, stringResource(Res.string.theme_palette_neutral)),
            SettingsChoice(ThemePaletteStyle.CONTENT.name, stringResource(Res.string.theme_palette_content)),
        )
    val selectedPalette = paletteChoices.first { it.id == settings.themePaletteStyle.name }.label
    page(
        id = SettingsPageId.THEME_COLORS,
        title = stringResource(Res.string.appearance_theme_colors),
        subtitle = stringResource(Res.string.appearance_theme_colors_description),
        icon = MetrolistIcons.Outlined.Palette,
        tone = SettingsTone.ORANGE,
    ) {
        group("theme", stringResource(Res.string.appearance_theme)) {
            choice(
                id = "themeMode",
                title = stringResource(Res.string.theme_mode),
                valueLabel = themeChoices.first { it.id == selectedThemeMode.name }.label,
                choices = themeChoices,
                selectedChoiceId = selectedThemeMode.name,
            ) { id ->
                settings.themeMode = ThemeMode.valueOf(id)
            }
            val wrappedStyleChoices =
                listOf(
                    SettingsChoice(WrappedStyle.METROLIST.name, stringResource(Res.string.wrapped_style_metrolist)),
                    SettingsChoice(WrappedStyle.APPLE.name, stringResource(Res.string.wrapped_style_apple)),
                )
            choice(
                id = "wrappedStyle",
                title = stringResource(Res.string.wrapped_style),
                valueLabel = wrappedStyleChoices.first { it.id == settings.wrappedStyle.name }.label,
                choices = wrappedStyleChoices,
                selectedChoiceId = settings.wrappedStyle.name,
            ) { settings.wrappedStyle = WrappedStyle.valueOf(it) }
            if (host.platform == SettingsPlatform.DESKTOP) {
                switch(
                    id = "matugen",
                    title = stringResource(Res.string.matugen_colors),
                    description = stringResource(Res.string.matugen_colors_description),
                    checked = settings.matugenTheme,
                ) { settings.matugenTheme = it }
            }
            val matugenActive = host.platform == SettingsPlatform.DESKTOP && settings.matugenTheme
            switch(
                id = "materialYou",
                title = stringResource(Res.string.material_you),
                description = stringResource(Res.string.material_you_description),
                checked = settings.materialYouEnabled,
                enabled = !matugenActive,
            ) { settings.materialYouEnabled = it }
            switch(
                id = "uiEnhancements",
                title = stringResource(Res.string.ui_enhancements),
                description = stringResource(Res.string.ui_enhancements_description),
                checked = settings.uiEnhancements,
            ) { settings.uiEnhancements = it }
            if (!settings.materialYouEnabled && !matugenActive) {
                custom(
                    id = "themeColor",
                    title = stringResource(Res.string.settings_theme_color),
                    description = stringResource(Res.string.settings_theme_color_description),
                ) {
                    ThemeSeedColorSetting(
                        title = stringResource(Res.string.settings_theme_color),
                        description = stringResource(Res.string.settings_theme_color_description),
                        selectedValue = settings.selectedThemeColor,
                        onColorSelected = { color ->
                            settings.selectedThemeColor = color
                            host.onSeedColorSelected(color)
                        },
                    )
                }
            }
            switch(
                id = "dynamicTheme",
                title = stringResource(Res.string.song_artwork_colors),
                description = stringResource(Res.string.song_artwork_colors_description),
                checked = settings.dynamicTheme,
                enabled = settings.materialYouEnabled && !matugenActive,
            ) { settings.dynamicTheme = it }
            choice(
                id = "paletteStyle",
                title = stringResource(Res.string.theme_palette_style),
                valueLabel = selectedPalette,
                choices = paletteChoices,
                selectedChoiceId = settings.themePaletteStyle.name,
                description = stringResource(Res.string.settings_palette_style_summary),
                enabled = !matugenActive,
            ) { settings.themePaletteStyle = ThemePaletteStyle.valueOf(it) }
        }
        val appIconChoices = host.hostChoices[SettingsHostChoice.APP_ICON].orEmpty()
        if (appIconChoices.isNotEmpty()) {
            group("appIcon", stringResource(Res.string.appearance_app_icon)) {
                choice(
                    id = "appIcon",
                    title = stringResource(Res.string.appearance_app_icon),
                    description = stringResource(Res.string.appearance_app_icon_credit),
                    valueLabel = appIconChoices.firstOrNull { it.id == settings.appIcon }?.label ?: appIconChoices.first().label,
                    choices = appIconChoices,
                    selectedChoiceId = settings.appIcon,
                ) { selected ->
                    settings.appIcon = selected
                    host.onHostChoiceSelected(SettingsHostChoice.APP_ICON, selected)
                }
            }
        }
    }

    page(
        id = SettingsPageId.APPEARANCE,
        title = stringResource(Res.string.appearance_title),
        icon = MetrolistIcons.Outlined.Palette,
        tone = SettingsTone.ORANGE,
        subtitle = stringResource(Res.string.settings_appearance_overview),
    ) {
        group("theme", stringResource(Res.string.appearance_theme)) {
            navigation(
                id = "themeColors",
                title = stringResource(Res.string.appearance_theme_colors),
                destination = SettingsPageId.THEME_COLORS,
                description = stringResource(Res.string.appearance_theme_colors_description),
            )
            if (SettingsPageId.FONTS in host.availablePages) {
                navigation(
                    id = "fonts",
                    title = stringResource(Res.string.fonts),
                    destination = SettingsPageId.FONTS,
                    description = stringResource(Res.string.settings_fonts_overview),
                )
            }
        }
        group("listAppearance", stringResource(Res.string.appearance_misc)) {
            switch(
                id = "multilineSongTitles",
                title = stringResource(Res.string.multiline_song_titles),
                description = stringResource(Res.string.multiline_song_titles_description),
                checked = settings.multilineSongTitles,
            ) { settings.multilineSongTitles = it }
        }
        if (host.platform == SettingsPlatform.DESKTOP) {
            group("libraryGrid", stringResource(Res.string.library)) {
                choice(
                    id = "libraryGridColumns",
                    title = stringResource(Res.string.settings_library_grid_columns),
                    valueLabel = settings.libraryGridColumns.toString(),
                    choices = LibraryGridColumnsRange.map { SettingsChoice(it.toString(), it.toString()) },
                    selectedChoiceId = settings.libraryGridColumns.toString(),
                    description = stringResource(Res.string.settings_library_density_summary),
                ) { settings.libraryGridColumns = it.toInt() }
            }
        }
        if (host.platform == SettingsPlatform.ANDROID || host.platform == SettingsPlatform.DESKTOP) {
            val densityChoices =
                DensityScale.entries.map { scale ->
                    SettingsChoice(
                        scale.name,
                        stringResource(
                            when (scale) {
                                DensityScale.MASSIVE -> Res.string.density_massive
                                DensityScale.HUGE -> Res.string.density_huge
                                DensityScale.EXTRA_LARGE -> Res.string.density_extra_large
                                DensityScale.LARGE -> Res.string.density_large
                                DensityScale.SLIGHTLY_LARGE -> Res.string.density_slightly_large
                                DensityScale.NATIVE -> Res.string.density_native
                                DensityScale.SLIGHTLY_COMPACT -> Res.string.density_slightly_compact
                                DensityScale.COMPACT -> Res.string.density_compact
                                DensityScale.VERY_COMPACT -> Res.string.density_very_compact
                                DensityScale.ULTRA_COMPACT -> Res.string.density_ultra_compact
                            },
                        ),
                    )
                }
            val selectedDensity = DensityScale.fromValue(settings.densityScaleFactor)
            group("displayDensity", stringResource(Res.string.display_density)) {
                choice(
                    id = "densityScaleFactor",
                    title = stringResource(Res.string.display_density),
                    valueLabel = densityChoices.first { it.id == selectedDensity.name }.label,
                    choices = densityChoices,
                    selectedChoiceId = selectedDensity.name,
                    description = stringResource(Res.string.settings_interface_density_summary),
                ) { settings.densityScaleFactor = DensityScale.valueOf(it).value }
                if (host.platform == SettingsPlatform.ANDROID) {
                    switch(
                        id = "enableLandscapeScaling",
                        title = stringResource(Res.string.enable_landscape_scaling),
                        description = stringResource(Res.string.enable_landscape_scaling_desc),
                        checked = settings.enableLandscapeScaling,
                    ) { settings.enableLandscapeScaling = it }
                }
            }
        }
        if (host.platform == SettingsPlatform.DESKTOP) {
            group("tabs", stringResource(Res.string.appearance_navigation_tabs)) {
                val tabChoices =
                    settings.desktopDefaultOpenTabs().map { tab ->
                        SettingsChoice(
                            tab,
                            stringResource(
                                when (tab) {
                                    "HOME" -> Res.string.home
                                    "SEARCH" -> Res.string.search
                                    "TRACKS" -> Res.string.tracks
                                    "FAVORITES" -> Res.string.favorites
                                    "DOWNLOADS" -> Res.string.downloads
                                    "ARTISTS" -> Res.string.artists
                                    "ALBUMS" -> Res.string.albums
                                    "PLAYLISTS" -> Res.string.playlists
                                    "PODCASTS" -> Res.string.podcasts
                                    else -> Res.string.library
                                },
                            ),
                        )
                    }
                val selectedTab = settings.desktopDefaultOpenTab()
                choice(
                    id = "defaultOpenTab",
                    title = stringResource(Res.string.appearance_default_open_tab),
                    valueLabel = tabChoices.first { it.id == selectedTab }.label,
                    choices = tabChoices,
                    selectedChoiceId = selectedTab,
                    description = stringResource(Res.string.settings_initial_tab_summary),
                ) { settings.updateDefaultOpenTab(it) }

                switch(
                    id = "forceBottomNavBar",
                    title = stringResource(Res.string.force_bottom_navbar),
                    checked = settings.forceBottomNavBar,
                    description = stringResource(Res.string.settings_bottom_navigation_summary),
                ) { settings.forceBottomNavBar = it }
            }
        }
        if (host.platform == SettingsPlatform.DESKTOP) {
            val appLayoutChoices =
                listOf(
                    SettingsChoice(AppLayout.EXPRESS.name, stringResource(Res.string.settings_layout_canvas)),
                    SettingsChoice(AppLayout.FOCUSED.name, stringResource(Res.string.settings_layout_stage)),
                )
            val selectedAppLayout =
                when (settings.appLayout) {
                    AppLayout.COMFORTABLE -> AppLayout.EXPRESS
                    AppLayout.DYNAMIC -> AppLayout.FOCUSED
                    else -> settings.appLayout
                }
            group("desktopLayouts", stringResource(Res.string.settings_layouts)) {
                choice(
                    id = "appLayout",
                    title = stringResource(Res.string.settings_app_layout),
                    valueLabel = appLayoutChoices.first { it.id == selectedAppLayout.name }.label,
                    choices = appLayoutChoices,
                    selectedChoiceId = selectedAppLayout.name,
                    description = stringResource(Res.string.settings_app_layout_summary),
                ) { settings.appLayout = AppLayout.valueOf(it) }
                switch(
                    id = "floatingSearch",
                    title = stringResource(Res.string.settings_floating_search),
                    description = stringResource(Res.string.settings_floating_search_description),
                    checked = settings.floatingSearch,
                ) { settings.floatingSearch = it }
                switch(
                    id = "systemWindowFrame",
                    title = stringResource(Res.string.settings_system_window_frame),
                    description = stringResource(Res.string.settings_system_window_frame_description),
                    checked = settings.enableSystemWindowFrame,
                ) {
                    settings.enableSystemWindowFrame = it
                    host.onSettingChanged(SettingsChangeEffect.RESTART, null)
                }
                switch(
                    id = "disableWaylandScaleFix",
                    title = stringResource(Res.string.settings_disable_wayland_fix),
                    description = stringResource(Res.string.settings_disable_wayland_fix_description),
                    checked = settings.disableWaylandScaleFix,
                ) {
                    settings.disableWaylandScaleFix = it
                    host.onSettingChanged(SettingsChangeEffect.RESTART, null)
                }
                switch(
                    id = "minimizeToTrayOnClose",
                    title = stringResource(Res.string.desktop_minimize_to_tray),
                    description = stringResource(Res.string.desktop_minimize_to_tray_desc),
                    checked = settings.minimizeToTrayOnClose,
                ) { settings.minimizeToTrayOnClose = it }
                switch(
                    id = "desktopTrayToggleOnClick",
                    title = stringResource(Res.string.desktop_tray_toggle_on_click),
                    description =
                        stringResource(
                            if (isDesktopMac()) {
                                Res.string.desktop_tray_toggle_on_click_desc_mac
                            } else {
                                Res.string.desktop_tray_toggle_on_click_desc
                            },
                        ),
                    checked = settings.desktopTrayToggleOnClick,
                ) { settings.desktopTrayToggleOnClick = it }
            }
        }
        if (host.platform != SettingsPlatform.DESKTOP) {
            group("playerAppearance", stringResource(Res.string.appearance_player)) {
                if (SettingsPageId.PLAYER_STYLE in host.availablePages) {
                    navigation(
                        id = "playerStyle",
                        title = stringResource(Res.string.appearance_player_style),
                        destination = SettingsPageId.PLAYER_STYLE,
                        description = stringResource(Res.string.appearance_player_style_description),
                    )
                }
                if (SettingsPageId.PLAYER_ARTWORK in host.availablePages) {
                    navigation(
                        id = "playerArtwork",
                        title = stringResource(Res.string.artwork),
                        destination = SettingsPageId.PLAYER_ARTWORK,
                        description = stringResource(Res.string.settings_artwork_overview),
                    )
                }
                if (SettingsPageId.MINI_PLAYER_STYLE in host.availablePages) {
                    navigation(
                        id = "miniPlayerStyle",
                        title = stringResource(Res.string.appearance_mini_player),
                        destination = SettingsPageId.MINI_PLAYER_STYLE,
                        description = stringResource(Res.string.settings_mini_player_overview),
                    )
                }
                switch(
                    id = "playVideosInMiniPlayer",
                    title = stringResource(Res.string.appearance_play_videos_in_mini_player),
                    description =
                        stringResource(
                            if (settings.musicVideoPlaybackEnabled) {
                                Res.string.appearance_play_videos_in_mini_player_desc
                            } else {
                                Res.string.mini_player_video_prerequisite
                            },
                        ),
                    enabled = settings.musicVideoPlaybackEnabled,
                    checked = settings.playVideosInMiniPlayer,
                ) { settings.playVideosInMiniPlayer = it }
                // The reference opens the sensitivity in a dialog with its own
                // slider, so this row is a dialog too, not an inline slider.
                slider(
                    id = "swipeSensitivity",
                    title = stringResource(Res.string.appearance_mini_player_swipe_sensitivity),
                    valueLabel = "${settings.swipeSensitivity.roundToInt()}${stringResource(Res.string.percent_symbol)}",
                    value = settings.swipeSensitivity,
                    range = 0f..100f,
                    steps = 99,
                    description = stringResource(Res.string.settings_swipe_sensitivity_summary),
                ) { settings.swipeSensitivity = it }
            }
            group("tabs", stringResource(Res.string.appearance_navigation_tabs)) {
                switch(
                    id = "showHomeTab",
                    title = stringResource(Res.string.appearance_show_home_tab),
                    checked = settings.showBottomNavHome,
                ) {
                    settings.showBottomNavHome = it
                    settings.defaultOpenTab =
                        normalizeDefaultOpenTab(settings.defaultOpenTab, it, settings.showBottomNavSearch, settings.showBottomNavLibrary)
                }
                switch(
                    id = "showSearchTab",
                    title = stringResource(Res.string.appearance_show_search_tab),
                    checked = settings.showBottomNavSearch,
                ) {
                    settings.showBottomNavSearch = it
                    settings.defaultOpenTab =
                        normalizeDefaultOpenTab(settings.defaultOpenTab, settings.showBottomNavHome, it, settings.showBottomNavLibrary)
                }
                switch(
                    id = "showLibraryTab",
                    title = stringResource(Res.string.appearance_show_library_tab),
                    checked = settings.showBottomNavLibrary,
                ) {
                    settings.showBottomNavLibrary = it
                    settings.defaultOpenTab =
                        normalizeDefaultOpenTab(settings.defaultOpenTab, settings.showBottomNavHome, settings.showBottomNavSearch, it)
                }
                val tabChoices =
                    buildList {
                        if (settings.showBottomNavHome) add(SettingsChoice("HOME", stringResource(Res.string.home)))
                        if (settings.showBottomNavSearch) add(SettingsChoice("SEARCH", stringResource(Res.string.search)))
                        if (settings.showBottomNavLibrary) {
                            add(SettingsChoice("LIBRARY", stringResource(Res.string.library)))
                            if (host.platform == SettingsPlatform.ANDROID) {
                                add(SettingsChoice("TRACKS", stringResource(Res.string.tracks)))
                                add(SettingsChoice("FAVORITES", stringResource(Res.string.favorites)))
                            }
                            add(SettingsChoice("DOWNLOADS", stringResource(Res.string.downloads)))
                            add(SettingsChoice("ARTISTS", stringResource(Res.string.artists)))
                            add(SettingsChoice("ALBUMS", stringResource(Res.string.albums)))
                            add(SettingsChoice("PLAYLISTS", stringResource(Res.string.playlists)))
                            if (!settings.hidePodcasts) {
                                add(SettingsChoice("PODCASTS", stringResource(Res.string.podcasts)))
                            }
                        }
                        if (isEmpty()) add(SettingsChoice("MYSTERIOUS", stringResource(Res.string.mysterious_fourth_tab)))
                    }
                val normalized =
                    normalizeDefaultOpenTab(
                        settings.defaultOpenTab,
                        settings.showBottomNavHome,
                        settings.showBottomNavSearch,
                        settings.showBottomNavLibrary,
                        settings.hidePodcasts,
                    )
                choice(
                    id = "defaultOpenTab",
                    title = stringResource(Res.string.appearance_default_open_tab),
                    valueLabel = tabChoices.firstOrNull { it.id == normalized }?.label,
                    choices = tabChoices,
                    selectedChoiceId = normalized,
                    description = stringResource(Res.string.settings_initial_tab_summary),
                ) { settings.updateDefaultOpenTab(it) }
                switch(
                    id = "slimNavigation",
                    title = stringResource(Res.string.appearance_slim_bottom_nav),
                    description = stringResource(Res.string.appearance_slim_bottom_nav_description),
                    checked = settings.slimNavBar,
                    enabled = !settings.floatingNavBar,
                ) { settings.slimNavBar = it }
                switch(
                    id = "floatingNavigation",
                    title = stringResource(Res.string.appearance_floating_bottom_nav),
                    description = stringResource(Res.string.appearance_floating_bottom_nav_description),
                    checked = settings.floatingNavBar,
                ) { settings.floatingNavBar = it }
                if (host.platform == SettingsPlatform.ANDROID) {
                    switch(
                        id = "floatingTopBar",
                        title = stringResource(Res.string.appearance_floating_top_bar),
                        description = stringResource(Res.string.appearance_floating_top_bar_description),
                        checked = settings.floatingTopBar,
                    ) { settings.floatingTopBar = it }
                }
                if (host.platform == SettingsPlatform.ANDROID) {
                    switch(
                        id = "forceBottomNavBar",
                        title = stringResource(Res.string.force_bottom_navbar),
                        checked = settings.forceBottomNavBar,
                        description = stringResource(Res.string.settings_bottom_navigation_summary),
                    ) { settings.forceBottomNavBar = it }
                    switch(
                        id = "voiceSearch",
                        title = stringResource(Res.string.voice_search),
                        description = stringResource(Res.string.voice_search_setting_desc),
                        checked = settings.voiceSearchEnabled,
                    ) { settings.voiceSearchEnabled = it }
                }
            }
        }
        if (host.platform == SettingsPlatform.DESKTOP) {
            group("playerAppearance", stringResource(Res.string.appearance_player)) {
                if (SettingsPageId.PLAYER_STYLE in host.availablePages) {
                    navigation(
                        id = "playerStyle",
                        title = stringResource(Res.string.appearance_player_style),
                        destination = SettingsPageId.PLAYER_STYLE,
                        description = stringResource(Res.string.appearance_player_style_description),
                    )
                }
                if (SettingsPageId.PLAYER_ARTWORK in host.availablePages) {
                    navigation(
                        id = "playerArtwork",
                        title = stringResource(Res.string.artwork),
                        destination = SettingsPageId.PLAYER_ARTWORK,
                        description = stringResource(Res.string.settings_artwork_overview),
                    )
                }
            }
        }
        if (host.platform != SettingsPlatform.DESKTOP) {
            group("gestures", stringResource(Res.string.song_gestures)) {
                switch(
                    id = "swipeThumbnail",
                    title = stringResource(Res.string.appearance_enable_swipe_to_change_track),
                    checked = settings.swipeThumbnail,
                ) { settings.swipeThumbnail = it }
                switch(
                    id = "swipeToSong",
                    title = stringResource(Res.string.appearance_swipe_song_gesture),
                    description = stringResource(Res.string.appearance_swipe_song_gesture_description),
                    checked = settings.swipeToSong,
                ) { settings.swipeToSong = it }
                if (host.platform == SettingsPlatform.ANDROID) {
                    switch(
                        id = "swipeToRemoveSong",
                        title = stringResource(Res.string.appearance_swipe_song_gesture_playlists),
                        description = stringResource(Res.string.appearance_swipe_song_gesture_playlists_description),
                        checked = settings.swipeToRemoveSong,
                    ) { settings.swipeToRemoveSong = it }
                }
                switch(
                    id = "swipeToRemoveFromQueue",
                    title = stringResource(Res.string.appearance_swipe_song_gesture_queue),
                    description = stringResource(Res.string.appearance_swipe_song_gesture_queue_description),
                    checked = settings.swipeToRemoveFromQueue,
                ) { settings.swipeToRemoveFromQueue = it }
            }
        }
        if (host.platform != SettingsPlatform.DESKTOP) {
            group("misc", stringResource(Res.string.appearance_misc)) {
                switch(
                    id = "haptics",
                    title = stringResource(Res.string.appearance_enable_haptic_feedback),
                    description = stringResource(Res.string.appearance_enable_haptic_feedback_description),
                    checked = settings.enableHapticFeedback,
                ) { settings.enableHapticFeedback = it }
            }
        }
    }

    if (SettingsPageId.FONTS in host.availablePages && (host.fontPrimaryActions.isNotEmpty() || host.fontDownloadActions.isNotEmpty())) {
        page(
            id = SettingsPageId.FONTS,
            title = stringResource(Res.string.fonts),
            subtitle = stringResource(Res.string.settings_fonts_overview),
            icon = MetrolistIcons.Outlined.Tune,
            tone = SettingsTone.ORANGE,
        ) {
            if (host.fontPrimaryActions.isNotEmpty()) {
                group("fonts", stringResource(Res.string.fonts)) {
                    host.fontPrimaryActions.forEach { item ->
                        action(
                            item.id,
                            item.title,
                            item.description,
                            confirmationMessage = item.confirmationMessage,
                            enabled = item.enabled,
                            onClick = item.onClick,
                        )
                    }
                }
            }
            if (host.fontDownloadActions.isNotEmpty()) {
                group("downloads", stringResource(Res.string.app_font_downloads)) {
                    host.fontDownloadActions.forEach { item ->
                        action(
                            item.id,
                            item.title,
                            item.description,
                            confirmationMessage = item.confirmationMessage,
                            enabled = item.enabled,
                            onClick = item.onClick,
                        )
                    }
                }
            }
        }
    }

    if (SettingsPageId.PLAYER_STYLE in host.availablePages) {
        val thumbnailChoices =
            listOf(
                SettingsChoice(PlayerThumbnailStyle.COMPACT.name, stringResource(Res.string.compact_rounded)),
                SettingsChoice(PlayerThumbnailStyle.FULLSCREEN.name, stringResource(Res.string.full_screen)),
            )
        val selectedThumbnailStyle =
            settings.playerThumbnailStyle.takeIf { style -> thumbnailChoices.any { it.id == style.name } }
                ?: PlayerThumbnailStyle.COMPACT
        val playerTypeChoices =
            if (host.platform == SettingsPlatform.DESKTOP) {
                listOf(
                    SettingsChoice(PlayerType.MODERN.name, stringResource(Res.string.player_type_modern)),
                    SettingsChoice(PlayerType.VINTAGE.name, stringResource(Res.string.player_type_vintage)),
                )
            } else {
                listOf(
                    SettingsChoice(PlayerType.MODERN.name, stringResource(Res.string.player_type_modern)),
                    SettingsChoice(PlayerType.VINTAGE.name, stringResource(Res.string.player_type_vintage)),
                    SettingsChoice(PlayerType.CLASSIC.name, stringResource(Res.string.player_type_classic)),
                    SettingsChoice(PlayerType.APPLE.name, stringResource(Res.string.player_type_apple_v17)),
                )
            }
        val selectedPlayerType =
            if (host.platform == SettingsPlatform.DESKTOP && settings.playerType == PlayerType.CLASSIC) {
                PlayerType.VINTAGE
            } else {
                settings.playerType
            }
        // The v17 player is drawn on its own measured ruler: it has no video, no
        // thumbnail switch and no rounded play button to offer, so those rows fold
        // away while it is the chosen player, and its seek bar offers the two slim
        // picks, stored apart so every player keeps the one chosen while it was open.
        val isV17Player = selectedPlayerType == PlayerType.APPLE
        val v17SliderChoices =
            listOf(
                SettingsChoice(ConvxSliderStyle.DEFAULT.name, stringResource(Res.string.v17_slider_default)),
                SettingsChoice(ConvxSliderStyle.WAVY.name, stringResource(Res.string.v17_slider_wavy)),
                SettingsChoice(ConvxSliderStyle.SLIM.name, stringResource(Res.string.slim)),
                SettingsChoice(ConvxSliderStyle.WAVEFORM.name, stringResource(Res.string.v17_slider_waveform)),
            )
        val selectedV17SliderStyle =
            settings.v17SliderStyle.takeIf { style -> v17SliderChoices.any { it.id == style.name } }
                ?: ConvxSliderStyle.DEFAULT
        val playerBackgroundChoices =
            buildList {
                add(SettingsChoice(PlayerBackgroundStyle.BLURRED_ARTWORK.name, stringResource(Res.string.blurred_artwork)))
                add(SettingsChoice(PlayerBackgroundStyle.SOLID.name, stringResource(Res.string.settings_solid)))
                add(SettingsChoice(PlayerBackgroundStyle.GRADIENT.name, stringResource(Res.string.gradient)))
                add(SettingsChoice(PlayerBackgroundStyle.ANIMATED_GRADIENT.name, stringResource(Res.string.animated_gradient)))
                add(SettingsChoice(PlayerBackgroundStyle.LIQUID.name, stringResource(Res.string.liquid)))
            }
        val selectedBackground = settings.playerBackgroundStyle
        val selectedSliderStyle =
            when (settings.sliderStyle) {
                SliderStyle.LINEAR -> SliderStyle.SLIM
                SliderStyle.LINEAR_WAVY -> SliderStyle.WAVY
                else -> settings.sliderStyle
            }
        val sliderChoices = sliderStyleChoices()
        page(
            id = SettingsPageId.PLAYER_STYLE,
            title = stringResource(Res.string.appearance_player_style),
            subtitle = stringResource(Res.string.appearance_player_style_description),
            icon = MetrolistIcons.Outlined.Tune,
            tone = SettingsTone.ROSE,
        ) {
            group("layout", stringResource(Res.string.layout)) {
                if (host.platform != SettingsPlatform.IOS) {
                    switch(
                        id = "showPlayerCastButton",
                        title = stringResource(Res.string.show_player_cast_button),
                        checked = settings.showPlayerCastButton,
                        enabled = settings.castEnabled,
                        description = stringResource(Res.string.settings_player_control_summary),
                    ) { settings.showPlayerCastButton = it }
                    videoPlaybackSettings(host, visible = !isV17Player)
                }
                switch(
                    id = "showPlayerVideoButton",
                    title = stringResource(Res.string.show_player_video_button),
                    checked = settings.showPlayerVideoButton,
                    visible = !isV17Player,
                    enabled = settings.musicVideoPlaybackEnabled,
                    description = stringResource(Res.string.settings_player_control_summary),
                ) { settings.showPlayerVideoButton = it }

                if (host.platform != SettingsPlatform.DESKTOP) {
                    choice(
                        id = "playerThumbnailStyle",
                        title = stringResource(Res.string.player_thumbnail_style),
                        valueLabel = thumbnailChoices.first { it.id == selectedThumbnailStyle.name }.label,
                        choices = thumbnailChoices,
                        selectedChoiceId = selectedThumbnailStyle.name,
                        visible = !isV17Player,
                        description = stringResource(Res.string.settings_thumbnail_shape_summary),
                    ) { selected ->
                        val style = PlayerThumbnailStyle.valueOf(selected)
                        settings.playerThumbnailStyle = style
                    }
                }
                choice(
                    id = "playerType",
                    title = stringResource(Res.string.player_type),
                    description = stringResource(Res.string.settings_player_layout_summary),
                    valueLabel =
                        playerTypeChoices.firstOrNull { it.id == selectedPlayerType.name }?.label ?: playerTypeChoices.first().label,
                    choices = playerTypeChoices,
                    selectedChoiceId = selectedPlayerType.name,
                ) { settings.playerType = PlayerType.valueOf(it) }
                // The desktop player has its own layout.
                if (host.platform != SettingsPlatform.DESKTOP) {
                    switch(
                        id = "playerActionsAtBottom",
                        title = stringResource(Res.string.player_actions_at_bottom),
                        description = stringResource(Res.string.player_actions_at_bottom_description),
                        checked = settings.playerActionsAtBottom,
                        visible = !isV17Player,
                        enabled = selectedPlayerType != PlayerType.CLASSIC,
                    ) { settings.playerActionsAtBottom = it }
                }
                if (host.platform != SettingsPlatform.DESKTOP) {
                    switch(
                        id = "immersivePlayer",
                        title = stringResource(Res.string.immersive_player),
                        description = stringResource(Res.string.immersive_player_description),
                        checked = settings.immersivePlayer,
                        visible = !isV17Player,
                    ) { settings.immersivePlayer = it }
                }
                switch(
                    id = "roundedPlayButton",
                    title = stringResource(Res.string.use_rounded_rect_play_button),
                    checked = settings.useRoundedRectPlayButton,
                    visible = !isV17Player,
                ) { settings.useRoundedRectPlayButton = it }
                if (host.platform == SettingsPlatform.DESKTOP) {
                    switch(
                        id = "cropAlbumArt",
                        title = stringResource(Res.string.settings_crop_album_art),
                        description = stringResource(Res.string.settings_crop_album_art_description),
                        checked = settings.cropAlbumArt,
                    ) { settings.cropAlbumArt = it }
                    switch(
                        id = "swapPlayerControls",
                        title = stringResource(Res.string.settings_swap_player_controls),
                        description = stringResource(Res.string.settings_swap_player_controls_description),
                        checked = settings.swapPlayerControls,
                    ) { settings.swapPlayerControls = it }
                }
            }
            // The v17 player draws its own artwork backdrop, so it has no
            // background to pick: the section folds away while it is chosen.
            if (!isV17Player) {
                group("background", stringResource(Res.string.background)) {
                    choice(
                        id = "playerBackground",
                        title = stringResource(Res.string.player_background_style),
                        valueLabel = playerBackgroundChoices.first { it.id == selectedBackground.name }.label,
                        choices = playerBackgroundChoices,
                        selectedChoiceId = selectedBackground.name,
                    ) { settings.playerBackgroundStyle = PlayerBackgroundStyle.valueOf(it) }
                }
            }
            group("progress", stringResource(Res.string.progress_bar)) {
                choice(
                    id = "sliderStyle",
                    title = stringResource(Res.string.slider_style),
                    valueLabel =
                        if (isV17Player) {
                            v17SliderChoices.first { it.id == selectedV17SliderStyle.name }.label
                        } else {
                            sliderChoices.first { it.id == selectedSliderStyle.name }.label
                        },
                    choices = if (isV17Player) v17SliderChoices else sliderChoices,
                    selectedChoiceId = if (isV17Player) selectedV17SliderStyle.name else selectedSliderStyle.name,
                ) { selected ->
                    if (isV17Player) {
                        settings.v17SliderStyle = ConvxSliderStyle.valueOf(selected)
                    } else {
                        val newStyle =
                            when (SliderStyle.valueOf(selected)) {
                                SliderStyle.WAVY -> SliderStyle.LINEAR_WAVY
                                SliderStyle.SLIM -> SliderStyle.LINEAR
                                else -> SliderStyle.valueOf(selected)
                            }
                        settings.sliderStyle = newStyle
                    }
                }
                // The v17 bar is the measured 7 dp line, so the thickness slider
                // has nothing to move while that player is the chosen one.
                inlineSlider(
                    id = "sliderThickness",
                    enabled = !selectedSliderStyle.isStock,
                    visible = !isV17Player,
                    title = stringResource(Res.string.slider_track_thickness),
                    valueLabel = settings.sliderTrackThicknessDp.roundToInt().toString(),
                    value = settings.sliderTrackThicknessDp.coerceIn(2f, 10f),
                    defaultValue = settings.defaultValue(settings::sliderTrackThicknessDp),
                    range = 2f..10f,
                    steps = 7,
                ) { settings.sliderTrackThicknessDp = it.roundToInt().toFloat() }
            }
            if (isV17Player) {
                val v17LookChoices =
                    listOf(
                        SettingsChoice(ConvxPlayerLook.SQUARED.name, stringResource(Res.string.v17_player_look_squared)),
                        SettingsChoice(ConvxPlayerLook.HERO.name, stringResource(Res.string.v17_player_look_hero)),
                    )
                val qualityBadgeChoices =
                    listOf(
                        SettingsChoice(QualityBadgeStyle.TIER.name, stringResource(Res.string.v17_quality_badge_tier)),
                        SettingsChoice(QualityBadgeStyle.DETAILS.name, stringResource(Res.string.v17_quality_badge_details)),
                    )
                val selectedV17Look =
                    settings.v17PlayerLook.takeIf { look -> v17LookChoices.any { it.id == look.name } }
                        ?: ConvxPlayerLook.SQUARED
                val v17BackgroundChoices =
                    ConvxPlayerBackgroundStyle.entries.map { style ->
                        SettingsChoice(
                            style.name,
                            stringResource(
                                when (style) {
                                    ConvxPlayerBackgroundStyle.DEFAULT -> Res.string.v17_bg_default
                                    ConvxPlayerBackgroundStyle.GRADIENT -> Res.string.v17_bg_gradient
                                    ConvxPlayerBackgroundStyle.BLUR -> Res.string.v17_bg_blur
                                    ConvxPlayerBackgroundStyle.GLOW_ANIMATED -> Res.string.v17_bg_glow_animated
                                    ConvxPlayerBackgroundStyle.APPLE_MUSIC -> Res.string.v17_bg_apple_music
                                    ConvxPlayerBackgroundStyle.LIVE_MESH -> Res.string.v17_bg_live_mesh
                                    ConvxPlayerBackgroundStyle.FLUID_MESH -> Res.string.v17_bg_fluid_mesh
                                    ConvxPlayerBackgroundStyle.GLASS -> Res.string.v17_bg_glass
                                    ConvxPlayerBackgroundStyle.STATIC -> Res.string.v17_bg_static
                                    ConvxPlayerBackgroundStyle.CUSTOM_GRADIENT -> Res.string.v17_bg_custom_gradient
                                },
                            ),
                        )
                    }
                val selectedV17Background =
                    settings.v17PlayerBackgroundStyle.takeIf { style -> v17BackgroundChoices.any { it.id == style.name } }
                        ?: ConvxPlayerBackgroundStyle.GRADIENT
                val v17StaticColorChoices =
                    listOf(
                        SettingsChoice("CHARCOAL", stringResource(Res.string.v17_color_charcoal)),
                        SettingsChoice("NAVY", stringResource(Res.string.v17_color_navy)),
                        SettingsChoice("PLUM", stringResource(Res.string.v17_color_plum)),
                        SettingsChoice("FOREST", stringResource(Res.string.v17_color_forest)),
                        SettingsChoice("SAND", stringResource(Res.string.v17_color_sand)),
                        SettingsChoice("SLATE", stringResource(Res.string.v17_color_slate)),
                    )
                val selectedV17StaticColor =
                    when (settings.v17StaticColor) {
                        0xFF0F1B2D.toInt() -> "NAVY"
                        0xFF23132E.toInt() -> "PLUM"
                        0xFF10241B.toInt() -> "FOREST"
                        0xFF2A2118.toInt() -> "SAND"
                        0xFF24272C.toInt() -> "SLATE"
                        else -> "CHARCOAL"
                    }
                val v17GradientChoices =
                    listOf(
                        SettingsChoice("DEFAULT", stringResource(Res.string.v17_bg_default)),
                        SettingsChoice("SUNSET", stringResource(Res.string.v17_gradient_sunset)),
                        SettingsChoice("OCEAN", stringResource(Res.string.v17_gradient_ocean)),
                        SettingsChoice("FOREST", stringResource(Res.string.v17_gradient_forest)),
                        SettingsChoice("TWILIGHT", stringResource(Res.string.v17_gradient_twilight)),
                    )
                val selectedV17Gradient =
                    settings.v17GradientPreset.takeIf { preset -> v17GradientChoices.any { it.id == preset } }
                        ?: "DEFAULT"
                group("v17Player", stringResource(Res.string.v17_player_group)) {
                    choice(
                        id = "v17PlayerLook",
                        title = stringResource(Res.string.v17_player_look),
                        valueLabel = v17LookChoices.first { it.id == selectedV17Look.name }.label,
                        choices = v17LookChoices,
                        selectedChoiceId = selectedV17Look.name,
                    ) { settings.v17PlayerLook = ConvxPlayerLook.valueOf(it) }
                    switch(
                        id = "cropAlbumArt",
                        title = stringResource(Res.string.settings_crop_album_art),
                        description = stringResource(Res.string.settings_crop_album_art_description),
                        checked = settings.cropAlbumArt,
                        visible = selectedV17Look == ConvxPlayerLook.SQUARED,
                    ) { settings.cropAlbumArt = it }
                    switch(
                        id = "showQualityBadge",
                        title = stringResource(Res.string.v17_quality_badge),
                        description = stringResource(Res.string.v17_quality_badge_description),
                        checked = settings.showQualityBadge,
                    ) { settings.showQualityBadge = it }
                    choice(
                        id = "qualityBadgeStyle",
                        title = stringResource(Res.string.v17_quality_badge_style),
                        visible = settings.showQualityBadge,
                        valueLabel =
                            qualityBadgeChoices.firstOrNull { it.id == settings.qualityBadgeStyle.name }?.label
                                ?: qualityBadgeChoices.first().label,
                        choices = qualityBadgeChoices,
                        selectedChoiceId = settings.qualityBadgeStyle.name,
                    ) { settings.qualityBadgeStyle = QualityBadgeStyle.valueOf(it) }
                    choice(
                        id = "v17PlayerBackground",
                        title = stringResource(Res.string.v17_player_background),
                        valueLabel = v17BackgroundChoices.first { it.id == selectedV17Background.name }.label,
                        choices = v17BackgroundChoices,
                        selectedChoiceId = selectedV17Background.name,
                    ) { settings.v17PlayerBackgroundStyle = ConvxPlayerBackgroundStyle.valueOf(it) }
                    choice(
                        id = "v17StaticColor",
                        title = stringResource(Res.string.v17_static_color),
                        visible = selectedV17Background == ConvxPlayerBackgroundStyle.STATIC,
                        valueLabel = v17StaticColorChoices.first { it.id == selectedV17StaticColor }.label,
                        choices = v17StaticColorChoices,
                        selectedChoiceId = selectedV17StaticColor,
                    ) {
                        settings.v17StaticColor =
                            when (it) {
                                "NAVY" -> 0xFF0F1B2D.toInt()
                                "PLUM" -> 0xFF23132E.toInt()
                                "FOREST" -> 0xFF10241B.toInt()
                                "SAND" -> 0xFF2A2118.toInt()
                                "SLATE" -> 0xFF24272C.toInt()
                                else -> 0xFF1A1A1A.toInt()
                            }
                    }
                    choice(
                        id = "v17GradientPreset",
                        title = stringResource(Res.string.v17_gradient_preset),
                        visible = selectedV17Background == ConvxPlayerBackgroundStyle.CUSTOM_GRADIENT,
                        valueLabel = v17GradientChoices.first { it.id == selectedV17Gradient }.label,
                        choices = v17GradientChoices,
                        selectedChoiceId = selectedV17Gradient,
                    ) { settings.v17GradientPreset = it }
                    inlineSlider(
                        id = "v17GradientAngle",
                        visible = selectedV17Background == ConvxPlayerBackgroundStyle.CUSTOM_GRADIENT,
                        title = stringResource(Res.string.v17_gradient_angle),
                        valueLabel = "${settings.v17GradientAngle.roundToInt()}°",
                        value = settings.v17GradientAngle.coerceIn(0f, 360f),
                        defaultValue = settings.defaultValue(settings::v17GradientAngle),
                        range = 0f..360f,
                        steps = 7,
                    ) { settings.v17GradientAngle = it }
                    switch(
                        id = "v17ThumbnailShadow",
                        title = stringResource(Res.string.v17_player_thumbnail_shadow),
                        checked = settings.v17ShowThumbnailShadow,
                        visible = selectedV17Look == ConvxPlayerLook.SQUARED,
                    ) { settings.v17ShowThumbnailShadow = it }
                    inlineSlider(
                        id = "v17ThumbnailShadowElevation",
                        visible = selectedV17Look == ConvxPlayerLook.SQUARED && settings.v17ShowThumbnailShadow,
                        title = stringResource(Res.string.v17_player_thumbnail_shadow_elevation),
                        valueLabel = settings.v17ThumbnailShadowElevation.roundToInt().toString(),
                        value = settings.v17ThumbnailShadowElevation.coerceIn(0f, 24f),
                        defaultValue = settings.defaultValue(settings::v17ThumbnailShadowElevation),
                        range = 0f..24f,
                        steps = 23,
                    ) { settings.v17ThumbnailShadowElevation = it }
                    switch(
                        id = "v17ShowUpNext",
                        title = stringResource(Res.string.v17_show_up_next),
                        checked = settings.v17ShowUpNext,
                    ) { settings.v17ShowUpNext = it }
                    switch(
                        id = "v17HideVolumeBar",
                        title = stringResource(Res.string.v17_hide_volume_bar),
                        checked = settings.v17HideVolumeBar,
                    ) { settings.v17HideVolumeBar = it }
                    switch(
                        id = "v17ShowVideoSwitch",
                        title = stringResource(Res.string.v17_show_video_switch),
                        checked = settings.v17ShowVideoSwitch,
                    ) { settings.v17ShowVideoSwitch = it }
                }
            }
        }
    }

    if (SettingsPageId.PLAYER_ARTWORK in host.availablePages) {
        val resolutionChoices =
            AnimatedCoverResolution.entries.map { resolution ->
                SettingsChoice(
                    resolution.name,
                    stringResource(
                        when (resolution) {
                            AnimatedCoverResolution.LOW_360 -> Res.string.animated_cover_resolution_low
                            AnimatedCoverResolution.MEDIUM_720 -> Res.string.animated_cover_resolution_medium
                            AnimatedCoverResolution.HIGH_1080 -> Res.string.animated_cover_resolution_high
                            AnimatedCoverResolution.ORIGINAL -> Res.string.animated_cover_resolution_original
                        },
                    ),
                )
            }
        page(
            id = SettingsPageId.PLAYER_ARTWORK,
            title = stringResource(Res.string.artwork),
            subtitle = stringResource(Res.string.settings_artwork_overview),
            icon = MetrolistIcons.Outlined.Palette,
            tone = SettingsTone.ROSE,
        ) {
            val canvasEnabled = settings.isCanvasEnabled
            val canvasSourceChoices =
                listOf(
                    SettingsChoice(
                        CanvasSource.AUTO.name,
                        stringResource(Res.string.canvas_source_auto),
                    ),
                    SettingsChoice(
                        CanvasSource.APPLE_MUSIC.name,
                        stringResource(Res.string.canvas_source_apple_music),
                    ),
                    SettingsChoice(
                        CanvasSource.VIVIMUSIC.name,
                        stringResource(Res.string.canvas_source_vivimusic),
                    ),
                    SettingsChoice(
                        CanvasSource.TIDAL.name,
                        stringResource(Res.string.canvas_source_tidal),
                    ),
                    SettingsChoice(
                        CanvasSource.CONVX.name,
                        stringResource(Res.string.canvas_source_convx),
                    ),
                )
            group("animatedCovers", stringResource(Res.string.settings_playback)) {
                switch(
                    id = "playerCanvasEnabled",
                    title = stringResource(Res.string.use_canvas),
                    description = stringResource(Res.string.player_canvas_desc),
                    checked = settings.playerCanvasEnabled,
                ) { settings.playerCanvasEnabled = it }
            }
            group("sources", stringResource(Res.string.canvas_source)) {
                choice(
                    id = "canvasSource",
                    title = stringResource(Res.string.canvas_source),
                    valueLabel = canvasSourceChoices.first { it.id == settings.canvasSource.name }.label,
                    choices = canvasSourceChoices,
                    selectedChoiceId = settings.canvasSource.name,
                    enabled = canvasEnabled,
                ) { settings.canvasSource = CanvasSource.valueOf(it) }
            }
            group(
                "canvasNetwork",
                stringResource(Res.string.canvas_network),
                enabled = canvasEnabled,
            ) {
                switch(
                    id = "canvasLoadOnlyWifi",
                    title = stringResource(Res.string.canvas_load_only_wifi),
                    description = stringResource(Res.string.canvas_load_only_wifi_desc),
                    checked = settings.canvasLoadOnlyWifi,
                    enabled = canvasEnabled,
                ) { settings.canvasLoadOnlyWifi = it }
            }
            if (host.platform != SettingsPlatform.IOS) {
                group("artistArtwork", stringResource(Res.string.settings_artist_sources)) {
                    switch(
                        id = "appleMusicArtistImages",
                        title = stringResource(Res.string.apple_music_artist_images_title),
                        description = stringResource(Res.string.apple_music_artist_images_description),
                        checked = settings.enableAppleMusicArtistImages,
                    ) { settings.enableAppleMusicArtistImages = it }
                    switch(
                        id = "appleMusicArtistVideos",
                        title = stringResource(Res.string.apple_music_artist_videos_title),
                        description = stringResource(Res.string.apple_music_artist_videos_description),
                        checked = settings.enableAppleMusicArtistVideos,
                    ) { settings.enableAppleMusicArtistVideos = it }
                    choice(
                        id = "appleMusicArtistVideoResolution",
                        title = stringResource(Res.string.apple_music_artist_video_quality_title),
                        description = stringResource(Res.string.apple_music_artist_video_quality_description),
                        valueLabel = resolutionChoices.first { it.id == settings.appleMusicArtistVideoResolution.name }.label,
                        choices = resolutionChoices,
                        selectedChoiceId = settings.appleMusicArtistVideoResolution.name,
                    ) { settings.appleMusicArtistVideoResolution = AnimatedCoverResolution.valueOf(it) }
                }
            }
        }
    }

    if (SettingsPageId.MINI_PLAYER_STYLE in host.availablePages) {
        val miniPlayerTypeChoices =
            listOf(
                SettingsChoice(MiniPlayerType.EXPRESSIVE.name, stringResource(Res.string.player_type_expressive)),
                SettingsChoice(MiniPlayerType.MODERN.name, stringResource(Res.string.player_type_modern)),
                SettingsChoice(MiniPlayerType.VINTAGE.name, stringResource(Res.string.player_type_vintage)),
                SettingsChoice(MiniPlayerType.APPLE.name, stringResource(Res.string.player_type_apple)),
            )
        val miniPlayerBackgroundChoices =
            listOf(
                SettingsChoice("DEFAULT", stringResource(Res.string.themed)),
                SettingsChoice("BLURRED_ARTWORK", stringResource(Res.string.blurred_artwork)),
                SettingsChoice("GRADIENT", stringResource(Res.string.gradient)),
                SettingsChoice("SOLID_BLACK", stringResource(Res.string.solid_black)),
            )
        val selectedMiniPlayerBackground =
            settings.miniPlayerBackgroundStyle.takeIf { selected -> miniPlayerBackgroundChoices.any { it.id == selected } } ?: "DEFAULT"
        page(
            id = SettingsPageId.MINI_PLAYER_STYLE,
            title = stringResource(Res.string.appearance_mini_player),
            subtitle = stringResource(Res.string.settings_mini_player_overview),
            icon = MetrolistIcons.Outlined.PlayArrow,
            tone = SettingsTone.ROSE,
        ) {
            group("style", stringResource(Res.string.appearance_style)) {
                choice(
                    id = "miniPlayerType",
                    title = stringResource(Res.string.appearance_mini_player_type),
                    description = stringResource(Res.string.settings_player_layout_summary),
                    valueLabel = miniPlayerTypeChoices.first { it.id == settings.miniPlayerType.name }.label,
                    choices = miniPlayerTypeChoices,
                    selectedChoiceId = settings.miniPlayerType.name,
                ) { settings.miniPlayerType = MiniPlayerType.valueOf(it) }
                if (settings.miniPlayerType != MiniPlayerType.EXPRESSIVE) {
                    choice(
                        id = "miniPlayerBackground",
                        title = stringResource(Res.string.player_background_style),
                        valueLabel = miniPlayerBackgroundChoices.first { it.id == selectedMiniPlayerBackground }.label,
                        choices = miniPlayerBackgroundChoices,
                        selectedChoiceId = selectedMiniPlayerBackground,
                    ) { settings.miniPlayerBackgroundStyle = it }
                }
            }
            if (settings.miniPlayerType == MiniPlayerType.EXPRESSIVE) {
                group("expressiveControls", stringResource(Res.string.menu_controls)) {
                    switch(
                        id = "expressiveMiniPlayerCookieArtwork",
                        title = stringResource(Res.string.mini_player_cookie_artwork),
                        checked = settings.expressiveMiniPlayerCookieArtwork,
                    ) { settings.expressiveMiniPlayerCookieArtwork = it }
                    if (settings.expressiveMiniPlayerCookieArtwork) {
                        switch(
                            id = "expressiveMiniPlayerShapeMotion",
                            title = stringResource(Res.string.mini_player_shape_motion),
                            checked = settings.expressiveMiniPlayerShapeMotion,
                        ) { settings.expressiveMiniPlayerShapeMotion = it }
                    }
                    switch(
                        id = "showExpressiveMiniPlayerProgress",
                        title = stringResource(Res.string.mini_player_progress_overlay),
                        checked = settings.showExpressiveMiniPlayerProgress,
                        description = stringResource(Res.string.settings_mini_player_progress_summary),
                    ) { settings.showExpressiveMiniPlayerProgress = it }
                    switch(
                        id = "expressiveMiniPlayerArtworkPlayback",
                        title = stringResource(Res.string.mini_player_artwork_playback),
                        checked = settings.expressiveMiniPlayerArtworkPlayback,
                    ) { settings.expressiveMiniPlayerArtworkPlayback = it }
                    switch(
                        id = "showExpressiveMiniPlayerPreviousButton",
                        title = stringResource(Res.string.previous),
                        checked = settings.showExpressiveMiniPlayerPreviousButton,
                        description = stringResource(Res.string.settings_mini_player_control_summary),
                    ) { settings.showExpressiveMiniPlayerPreviousButton = it }
                    switch(
                        id = "showExpressiveMiniPlayerPlayPauseButton",
                        title = stringResource(Res.string.mini_player_play_pause_button),
                        checked = settings.showExpressiveMiniPlayerPlayPauseButton,
                        description = stringResource(Res.string.settings_mini_player_control_summary),
                    ) { settings.showExpressiveMiniPlayerPlayPauseButton = it }
                    switch(
                        id = "showExpressiveMiniPlayerNextButton",
                        title = stringResource(Res.string.next),
                        checked = settings.showExpressiveMiniPlayerNextButton,
                        description = stringResource(Res.string.settings_mini_player_control_summary),
                    ) { settings.showExpressiveMiniPlayerNextButton = it }
                    switch(
                        id = "showExpressiveMiniPlayerPlaylistButton",
                        title = stringResource(Res.string.add_to_playlist),
                        checked = settings.showExpressiveMiniPlayerPlaylistButton,
                        description = stringResource(Res.string.settings_mini_player_control_summary),
                    ) { settings.showExpressiveMiniPlayerPlaylistButton = it }
                    switch(
                        id = "showExpressiveMiniPlayerSubscribeButton",
                        title = stringResource(Res.string.subscribe),
                        checked = settings.showExpressiveMiniPlayerSubscribeButton,
                        description = stringResource(Res.string.settings_mini_player_control_summary),
                    ) { settings.showExpressiveMiniPlayerSubscribeButton = it }
                    switch(
                        id = "showExpressiveMiniPlayerLikeButton",
                        title = stringResource(Res.string.action_like),
                        checked = settings.showExpressiveMiniPlayerLikeButton,
                        description = stringResource(Res.string.settings_mini_player_control_summary),
                    ) { settings.showExpressiveMiniPlayerLikeButton = it }
                }
            }
            if (settings.miniPlayerType == MiniPlayerType.MODERN) {
                group("controls", stringResource(Res.string.menu_controls)) {
                    switch(
                        id = "showMiniPlayerPlaylistButton",
                        title = stringResource(Res.string.add_to_playlist),
                        checked = settings.showMiniPlayerPlaylistButton,
                        description = stringResource(Res.string.settings_mini_player_control_summary),
                    ) { settings.showMiniPlayerPlaylistButton = it }
                    switch(
                        id = "showMiniPlayerLikeButton",
                        title = stringResource(Res.string.action_like),
                        checked = settings.showMiniPlayerLikeButton,
                        description = stringResource(Res.string.settings_mini_player_control_summary),
                    ) { settings.showMiniPlayerLikeButton = it }
                    switch(
                        id = "showMiniPlayerSubscribeButton",
                        title = stringResource(Res.string.subscribe),
                        checked = settings.showMiniPlayerSubscribeButton,
                        description = stringResource(Res.string.settings_mini_player_control_summary),
                    ) { settings.showMiniPlayerSubscribeButton = it }
                }
            }
        }
    }
}

@Composable
private fun SettingsGroupRegistryBuilder.videoPlaybackSettings(
    host: SharedSettingsHost,
    visible: Boolean = true,
) {
    val settings = Settings.shared
    val musicVideoQualityChoices =
        MusicVideoQuality.entries.map { quality ->
            SettingsChoice(
                quality.name,
                if (quality == MusicVideoQuality.AUTO) {
                    stringResource(Res.string.music_video_quality_auto)
                } else {
                    stringResource(Res.string.music_video_quality_resolution, quality.name.drop(1))
                },
            )
        }
    switch(
        id = "musicVideoPlaybackEnabled",
        title = stringResource(Res.string.play_music_videos),
        description = stringResource(Res.string.play_music_videos_description),
        checked = settings.musicVideoPlaybackEnabled,
        visible = visible,
    ) { enabled ->
        settings.musicVideoPlaybackEnabled = enabled
        host.onSettingChanged(SettingsChangeEffect.VIDEO_PLAYBACK, enabled)
    }
    choice(
        id = "musicVideoQuality",
        title = stringResource(Res.string.music_video_quality),
        description = stringResource(Res.string.music_video_quality_desc),
        valueLabel = musicVideoQualityChoices.firstOrNull { it.id == settings.musicVideoQuality.name }?.label,
        choices = musicVideoQualityChoices,
        selectedChoiceId = settings.musicVideoQuality.name,
        enabled = settings.musicVideoPlaybackEnabled,
        visible = visible,
    ) { choiceId ->
        runCatching { MusicVideoQuality.valueOf(choiceId) }.getOrNull()?.let {
            settings.musicVideoQuality = it
        }
    }
}
