package com.sabbirtop111.sabbircloud.presentation.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import coil3.compose.AsyncImage
import com.sabbirtop111.sabbircloud.R
import com.sabbirtop111.sabbircloud.domain.model.LauncherIcon
import com.sabbirtop111.sabbircloud.resources.Res
import com.sabbirtop111.sabbircloud.resources.settings_app_icon_note_android
import org.jetbrains.compose.resources.StringResource

object AndroidLauncherIconOptions : LauncherIconOptions {

    override val icons: List<LauncherIcon> = LauncherIconSwitcher.supportedIcons

    override val note: StringResource = Res.string.settings_app_icon_note_android

    @Composable
    override fun Preview(icon: LauncherIcon, modifier: Modifier) {
        AsyncImage(
            model = icon.mipmap,
            contentDescription = null,
            modifier = modifier
        )
    }

    private val LauncherIcon.mipmap: Int
        get() = when (this) {
            LauncherIcon.CLASSIC -> R.mipmap.ic_launcher
            LauncherIcon.LIGHT -> R.mipmap.ic_launcher_light
            LauncherIcon.MIDNIGHT -> R.mipmap.ic_launcher_midnight
            LauncherIcon.GLASS -> R.mipmap.ic_launcher_glass
            LauncherIcon.CLAY -> R.mipmap.ic_launcher_clay
            LauncherIcon.NEON -> R.mipmap.ic_launcher_neon
            LauncherIcon.BLUEPRINT -> R.mipmap.ic_launcher_blueprint
            LauncherIcon.PAPER -> R.mipmap.ic_launcher_paper
            LauncherIcon.PIXEL -> R.mipmap.ic_launcher_pixel
            LauncherIcon.SUNSET -> R.mipmap.ic_launcher_sunset
            LauncherIcon.AURORA -> R.mipmap.ic_launcher_aurora
            LauncherIcon.GOLD -> R.mipmap.ic_launcher_gold
            LauncherIcon.MONET -> R.mipmap.ic_launcher_monet
            LauncherIcon.ORIGINAL -> R.mipmap.ic_launcher_original
            LauncherIcon.GOLDEN -> R.mipmap.ic_launcher_golden
            LauncherIcon.CYBERPUNK -> R.mipmap.ic_launcher_cyberpunk
            LauncherIcon.FROST -> R.mipmap.ic_launcher_frost
            LauncherIcon.COSMIC -> R.mipmap.ic_launcher_cosmic
            LauncherIcon.CHROME -> R.mipmap.ic_launcher_chrome
            LauncherIcon.VERDANT -> R.mipmap.ic_launcher_verdant
            LauncherIcon.PLASMA -> R.mipmap.ic_launcher_plasma
            LauncherIcon.PRISMATIC -> R.mipmap.ic_launcher_prismatic
        }
}
