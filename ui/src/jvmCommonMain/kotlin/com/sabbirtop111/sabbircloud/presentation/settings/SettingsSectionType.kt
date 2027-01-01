package com.sabbirtop111.sabbircloud.presentation.settings

import com.sabbirtop111.sabbircloud.resources.home_apps_subtitle
import com.sabbirtop111.sabbircloud.resources.apps_title
import androidx.compose.material.icons.filled.Apps
import org.jetbrains.compose.resources.StringResource
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Tune
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.sabbirtop111.sabbircloud.resources.Res
import com.sabbirtop111.sabbircloud.resources.settings_section_about_subtitle
import com.sabbirtop111.sabbircloud.resources.settings_section_about_title
import com.sabbirtop111.sabbircloud.resources.settings_section_account_subtitle
import com.sabbirtop111.sabbircloud.resources.settings_section_account_title
import com.sabbirtop111.sabbircloud.resources.settings_section_advanced_subtitle
import com.sabbirtop111.sabbircloud.resources.settings_section_advanced_title
import com.sabbirtop111.sabbircloud.resources.settings_section_appearance_subtitle
import com.sabbirtop111.sabbircloud.resources.settings_section_appearance_title
import com.sabbirtop111.sabbircloud.resources.settings_section_backup_subtitle
import com.sabbirtop111.sabbircloud.resources.settings_section_backup_title
import com.sabbirtop111.sabbircloud.resources.settings_section_notifications_subtitle
import com.sabbirtop111.sabbircloud.resources.settings_section_notifications_title
import com.sabbirtop111.sabbircloud.resources.settings_section_permissions_subtitle
import com.sabbirtop111.sabbircloud.resources.settings_section_permissions_title
import com.sabbirtop111.sabbircloud.resources.settings_section_playback_subtitle
import com.sabbirtop111.sabbircloud.resources.settings_section_playback_title
import com.sabbirtop111.sabbircloud.resources.settings_section_security_subtitle
import com.sabbirtop111.sabbircloud.resources.settings_section_security_title
import com.sabbirtop111.sabbircloud.resources.settings_section_storage_subtitle
import com.sabbirtop111.sabbircloud.resources.settings_section_storage_title

enum class SettingsSectionType(
    val titleRes: StringResource,
    val subtitleRes: StringResource,
    val icon: ImageVector,
    /** Mockup "Fusion" tile color for this section's row icon. */
    val tileColor: Color
) {
    ACCOUNT(
        Res.string.settings_section_account_title,
        Res.string.settings_section_account_subtitle,
        Icons.Filled.AccountCircle,
        Color(0xFF2E7CF6)
    ),
    BACKUP(
        Res.string.settings_section_backup_title,
        Res.string.settings_section_backup_subtitle,
        Icons.Filled.CloudUpload,
        Color(0xFF0FB5A6)
    ),
    STORAGE(
        Res.string.settings_section_storage_title,
        Res.string.settings_section_storage_subtitle,
        Icons.Filled.Storage,
        Color(0xFF3B5BDB)
    ),
    APPS(
        Res.string.apps_title,
        Res.string.home_apps_subtitle,
        Icons.Filled.Apps,
        Color(0xFF0EA5E9)
    ),
    PERMISSIONS(
        Res.string.settings_section_permissions_title,
        Res.string.settings_section_permissions_subtitle,
        Icons.Filled.Shield,
        Color(0xFF6366F1)
    ),
    SECURITY(
        Res.string.settings_section_security_title,
        Res.string.settings_section_security_subtitle,
        Icons.Filled.Lock,
        Color(0xFF159947)
    ),
    APPEARANCE(
        Res.string.settings_section_appearance_title,
        Res.string.settings_section_appearance_subtitle,
        Icons.Filled.Palette,
        Color(0xFFF59E0B)
    ),
    PLAYBACK(
        Res.string.settings_section_playback_title,
        Res.string.settings_section_playback_subtitle,
        Icons.Filled.PlayCircle,
        Color(0xFF8B5CF6)
    ),
    NOTIFICATIONS(
        Res.string.settings_section_notifications_title,
        Res.string.settings_section_notifications_subtitle,
        Icons.Filled.Notifications,
        Color(0xFFF97316)
    ),
    ADVANCED(
        Res.string.settings_section_advanced_title,
        Res.string.settings_section_advanced_subtitle,
        Icons.Filled.Tune,
        Color(0xFF8A94A6)
    ),
    ABOUT(
        Res.string.settings_section_about_title,
        Res.string.settings_section_about_subtitle,
        Icons.Filled.Info,
        Color(0xFF7C3AED)
    )
}
