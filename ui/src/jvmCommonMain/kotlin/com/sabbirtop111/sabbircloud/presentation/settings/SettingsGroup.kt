package com.sabbirtop111.sabbircloud.presentation.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.sabbirtop111.sabbircloud.presentation.components.GroupedList
import com.sabbirtop111.sabbircloud.presentation.components.GroupedListScope

@Composable
fun SettingsGroup(content: GroupedListScope.() -> Unit) {
    GroupedList(horizontalPadding = 16.dp, content = content)
}

@Composable
fun SettingsGroup(title: String, content: GroupedListScope.() -> Unit) {
    if (GroupedListScope().apply(content).items.any { it.visible }) {
        SettingsSectionTitle(title)
    }

    SettingsGroup(content)
}
