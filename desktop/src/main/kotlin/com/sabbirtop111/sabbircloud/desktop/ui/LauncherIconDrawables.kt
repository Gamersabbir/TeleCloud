package com.sabbirtop111.sabbircloud.desktop.ui

import com.sabbirtop111.sabbircloud.desktop.resources.Res
import com.sabbirtop111.sabbircloud.desktop.resources.app_icon
import com.sabbirtop111.sabbircloud.desktop.resources.launcher_icon_aurora
import com.sabbirtop111.sabbircloud.desktop.resources.launcher_icon_blueprint
import com.sabbirtop111.sabbircloud.desktop.resources.launcher_icon_clay
import com.sabbirtop111.sabbircloud.desktop.resources.launcher_icon_glass
import com.sabbirtop111.sabbircloud.desktop.resources.launcher_icon_gold
import com.sabbirtop111.sabbircloud.desktop.resources.launcher_icon_light
import com.sabbirtop111.sabbircloud.desktop.resources.launcher_icon_midnight
import com.sabbirtop111.sabbircloud.desktop.resources.launcher_icon_neon
import com.sabbirtop111.sabbircloud.desktop.resources.launcher_icon_paper
import com.sabbirtop111.sabbircloud.desktop.resources.launcher_icon_pixel
import com.sabbirtop111.sabbircloud.desktop.resources.launcher_icon_sunset
import com.sabbirtop111.sabbircloud.domain.model.LauncherIcon
import org.jetbrains.compose.resources.DrawableResource

val DesktopLauncherIcons: List<LauncherIcon> = LauncherIcon.entries.filter { it != LauncherIcon.MONET }

val LauncherIcon.drawable: DrawableResource
    get() = when (this) {
        LauncherIcon.CLASSIC, LauncherIcon.MONET -> Res.drawable.app_icon
        LauncherIcon.LIGHT -> Res.drawable.launcher_icon_light
        LauncherIcon.MIDNIGHT -> Res.drawable.launcher_icon_midnight
        LauncherIcon.GLASS -> Res.drawable.launcher_icon_glass
        LauncherIcon.CLAY -> Res.drawable.launcher_icon_clay
        LauncherIcon.NEON -> Res.drawable.launcher_icon_neon
        LauncherIcon.BLUEPRINT -> Res.drawable.launcher_icon_blueprint
        LauncherIcon.PAPER -> Res.drawable.launcher_icon_paper
        LauncherIcon.PIXEL -> Res.drawable.launcher_icon_pixel
        LauncherIcon.SUNSET -> Res.drawable.launcher_icon_sunset
        LauncherIcon.AURORA -> Res.drawable.launcher_icon_aurora
        LauncherIcon.GOLD -> Res.drawable.launcher_icon_gold
    }
