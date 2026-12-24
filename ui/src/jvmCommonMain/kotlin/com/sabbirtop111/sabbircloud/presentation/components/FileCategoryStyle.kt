package com.sabbirtop111.sabbircloud.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import org.jetbrains.compose.resources.stringResource
import com.sabbirtop111.sabbircloud.resources.Res
import com.sabbirtop111.sabbircloud.resources.common_category_apps
import com.sabbirtop111.sabbircloud.resources.common_category_archives
import com.sabbirtop111.sabbircloud.resources.common_category_audio
import com.sabbirtop111.sabbircloud.resources.common_category_books
import com.sabbirtop111.sabbircloud.resources.common_category_documents
import com.sabbirtop111.sabbircloud.resources.common_category_other
import com.sabbirtop111.sabbircloud.resources.common_category_photos
import com.sabbirtop111.sabbircloud.resources.common_category_videos
import com.sabbirtop111.sabbircloud.domain.model.FileCategory
import com.sabbirtop111.sabbircloud.presentation.theme.ChartPalette
import com.sabbirtop111.sabbircloud.presentation.theme.harmonizedWithPrimary

@Composable
fun FileCategory.label(): String = stringResource(
    when (this) {
        FileCategory.IMAGE -> Res.string.common_category_photos
        FileCategory.VIDEO -> Res.string.common_category_videos
        FileCategory.AUDIO -> Res.string.common_category_audio
        FileCategory.DOCUMENT -> Res.string.common_category_documents
        FileCategory.BOOK -> Res.string.common_category_books
        FileCategory.ARCHIVE -> Res.string.common_category_archives
        FileCategory.APP -> Res.string.common_category_apps
        FileCategory.OTHER -> Res.string.common_category_other
    }
)

@Composable
fun FileCategory.chartColor(): Color = when (this) {
    FileCategory.IMAGE -> ChartPalette.Blue
    FileCategory.VIDEO -> ChartPalette.Violet
    FileCategory.AUDIO -> ChartPalette.Teal
    FileCategory.DOCUMENT -> ChartPalette.Amber
    FileCategory.BOOK -> ChartPalette.Brown
    FileCategory.ARCHIVE -> ChartPalette.Rose
    FileCategory.APP -> ChartPalette.Green
    FileCategory.OTHER -> ChartPalette.Slate
}.harmonizedWithPrimary()
