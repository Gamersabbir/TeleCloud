package com.sabbirtop111.sabbircloud.presentation.gallery

import org.jetbrains.compose.resources.StringResource
import com.sabbirtop111.sabbircloud.resources.Res
import com.sabbirtop111.sabbircloud.resources.gallery_tab_albums
import com.sabbirtop111.sabbircloud.resources.gallery_tab_all
import com.sabbirtop111.sabbircloud.resources.gallery_tab_photos
import com.sabbirtop111.sabbircloud.resources.gallery_tab_videos

enum class GalleryTab(val labelRes: StringResource) {
    ALL(Res.string.gallery_tab_all),
    PHOTOS(Res.string.gallery_tab_photos),
    VIDEOS(Res.string.gallery_tab_videos),
    ALBUMS(Res.string.gallery_tab_albums)
}
