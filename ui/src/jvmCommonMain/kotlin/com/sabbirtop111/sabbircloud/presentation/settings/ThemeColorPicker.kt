package com.sabbirtop111.sabbircloud.presentation.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sabbirtop111.sabbircloud.domain.model.ThemeColor
import com.sabbirtop111.sabbircloud.domain.model.ThemeStyle
import com.sabbirtop111.sabbircloud.presentation.components.HorizontalScrollbar
import com.sabbirtop111.sabbircloud.presentation.components.horizontalFadingEdges
import com.sabbirtop111.sabbircloud.presentation.components.wheelToHorizontalScroll
import com.sabbirtop111.sabbircloud.presentation.settings.components.ThemeColorTile
import com.sabbirtop111.sabbircloud.presentation.theme.paletteStyle
import com.sabbirtop111.sabbircloud.presentation.theme.platformColorScheme
import com.sabbirtop111.sabbircloud.presentation.theme.seedColor
import com.materialkolor.rememberDynamicColorScheme

@Composable
fun ThemeColorPicker(
    colors: List<ThemeColor>,
    labels: Map<ThemeColor, String>,
    selected: ThemeColor,
    style: ThemeStyle,
    onSelect: (ThemeColor) -> Unit
) {
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = colors.indexOf(selected).coerceAtLeast(0)
    )

    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        LazyRow(
            state = listState,
            contentPadding = PaddingValues(horizontal = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalFadingEdges(listState)
                .wheelToHorizontalScroll(listState)
        ) {
            items(colors, key = { it.name }) { color ->
                ThemeColorTile(
                    scheme = previewScheme(color, style),
                    label = labels[color].orEmpty(),
                    selected = color == selected,
                    onClick = { onSelect(color) }
                )
            }
        }

        HorizontalScrollbar(listState)
    }
}

@Composable
private fun previewScheme(color: ThemeColor, style: ThemeStyle): ColorScheme =
    (if (color == ThemeColor.AUTO) platformColorScheme(true) else null)
        ?: rememberDynamicColorScheme(
            seedColor = color.seedColor,
            isDark = true,
            style = style.paletteStyle
        )
