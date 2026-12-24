package com.sabbirtop111.sabbircloud.presentation.settings

import com.sabbirtop111.sabbircloud.core.telegram.TelegramConnectionState
import com.sabbirtop111.sabbircloud.core.telegram.TelegramUser
import com.sabbirtop111.sabbircloud.domain.model.UserPreferences
import com.sabbirtop111.sabbircloud.domain.repository.CacheStats

data class SettingsUiState(
    val preferences: UserPreferences = UserPreferences(),
    val user: TelegramUser? = null,
    val connection: TelegramConnectionState = TelegramConnectionState.CONNECTING,
    val cacheStats: CacheStats = CacheStats(0, 0, 0, 0, 0),
    val syncing: Boolean = false,
    val loading: Boolean = true
)
