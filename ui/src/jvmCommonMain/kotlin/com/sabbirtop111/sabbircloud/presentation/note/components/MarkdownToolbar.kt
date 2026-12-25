package com.sabbirtop111.sabbircloud.presentation.note.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatItalic
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.StrikethroughS
import androidx.compose.material.icons.filled.Title
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sabbirtop111.sabbircloud.presentation.components.HorizontalScrollbar
import com.sabbirtop111.sabbircloud.presentation.note.MarkdownAction
import com.sabbirtop111.sabbircloud.resources.Res
import com.sabbirtop111.sabbircloud.resources.note_bold
import com.sabbirtop111.sabbircloud.resources.note_bullet
import com.sabbirtop111.sabbircloud.resources.note_code
import com.sabbirtop111.sabbircloud.resources.note_heading
import com.sabbirtop111.sabbircloud.resources.note_italic
import com.sabbirtop111.sabbircloud.resources.note_link
import com.sabbirtop111.sabbircloud.resources.note_quote
import com.sabbirtop111.sabbircloud.resources.note_strikethrough

@Composable
internal fun MarkdownToolbar(enabled: Boolean, onAction: (MarkdownAction) -> Unit) {
    Column {
        val toolbarScroll = rememberScrollState()

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(toolbarScroll)
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            ToolbarButton(Icons.Filled.FormatBold, Res.string.note_bold, enabled) {
                onAction(MarkdownAction.Wrap("**"))
            }
            ToolbarButton(Icons.Filled.FormatItalic, Res.string.note_italic, enabled) {
                onAction(MarkdownAction.Wrap("_"))
            }
            ToolbarButton(Icons.Filled.StrikethroughS, Res.string.note_strikethrough, enabled) {
                onAction(MarkdownAction.Wrap("~~"))
            }
            ToolbarButton(Icons.Filled.Code, Res.string.note_code, enabled) {
                onAction(MarkdownAction.Wrap("`"))
            }
            ToolbarButton(Icons.Filled.Link, Res.string.note_link, enabled) {
                onAction(MarkdownAction.Link)
            }
            ToolbarButton(Icons.Filled.Title, Res.string.note_heading, enabled) {
                onAction(MarkdownAction.LinePrefix("## "))
            }
            ToolbarButton(
                Icons.AutoMirrored.Filled.FormatListBulleted,
                Res.string.note_bullet,
                enabled
            ) {
                onAction(MarkdownAction.LinePrefix("- "))
            }
            ToolbarButton(Icons.Filled.FormatQuote, Res.string.note_quote, enabled) {
                onAction(MarkdownAction.LinePrefix("> "))
            }
        }

        HorizontalScrollbar(toolbarScroll)
    }
}
