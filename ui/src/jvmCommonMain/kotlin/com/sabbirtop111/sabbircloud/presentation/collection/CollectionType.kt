package com.sabbirtop111.sabbircloud.presentation.collection

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.sabbirtop111.sabbircloud.resources.Res
import com.sabbirtop111.sabbircloud.resources.collection_archived_empty
import com.sabbirtop111.sabbircloud.resources.collection_archived_subtitle
import com.sabbirtop111.sabbircloud.resources.collection_archived_title
import com.sabbirtop111.sabbircloud.resources.collection_favorites_empty
import com.sabbirtop111.sabbircloud.resources.collection_favorites_subtitle
import com.sabbirtop111.sabbircloud.resources.collection_favorites_title
import com.sabbirtop111.sabbircloud.resources.collection_hidden_empty
import com.sabbirtop111.sabbircloud.resources.collection_hidden_subtitle
import com.sabbirtop111.sabbircloud.resources.collection_hidden_title
import com.sabbirtop111.sabbircloud.resources.collection_offline_empty
import com.sabbirtop111.sabbircloud.resources.collection_offline_subtitle
import com.sabbirtop111.sabbircloud.resources.collection_offline_title
import org.jetbrains.compose.resources.StringResource

enum class CollectionType(
    val titleRes: StringResource,
    val subtitleRes: StringResource,
    val icon: ImageVector,
    val emptyMessageRes: StringResource,
    /** Modern gradient tile color for this collection's row icon. */
    val tileColor: Color
) {
    FAVORITES(
        titleRes = Res.string.collection_favorites_title,
        subtitleRes = Res.string.collection_favorites_subtitle,
        icon = Icons.Filled.Star,
        emptyMessageRes = Res.string.collection_favorites_empty,
        tileColor = Color(0xFFF59E0B)
    ),
    AVAILABLE_OFFLINE(
        titleRes = Res.string.collection_offline_title,
        subtitleRes = Res.string.collection_offline_subtitle,
        icon = Icons.Filled.OfflinePin,
        emptyMessageRes = Res.string.collection_offline_empty,
        tileColor = Color(0xFF10B981)
    ),
    ARCHIVED(
        titleRes = Res.string.collection_archived_title,
        subtitleRes = Res.string.collection_archived_subtitle,
        icon = Icons.Filled.Archive,
        emptyMessageRes = Res.string.collection_archived_empty,
        tileColor = Color(0xFF8B5CF6)
    ),
    HIDDEN(
        titleRes = Res.string.collection_hidden_title,
        subtitleRes = Res.string.collection_hidden_subtitle,
        icon = Icons.Filled.VisibilityOff,
        emptyMessageRes = Res.string.collection_hidden_empty,
        tileColor = Color(0xFF64748B)
    )
}
