package com.sabbirtop111.sabbircloud.presentation

import com.sabbirtop111.sabbircloud.domain.model.AppTheme
import com.sabbirtop111.sabbircloud.domain.model.AppLanguage
import com.sabbirtop111.sabbircloud.domain.model.ThemeColor
import com.sabbirtop111.sabbircloud.domain.model.ThemeStyle

data class AppUiState(
    val loading: Boolean = true,
    val onboardingComplete: Boolean = false,
    val theme: AppTheme = AppTheme.SYSTEM,
    val language: AppLanguage = AppLanguage.SYSTEM,
    val themeColor: ThemeColor? = null,
    val themeStyle: ThemeStyle = ThemeStyle.VIBRANT,
    val pureBlack: Boolean = false,
    val liquidGlass: Boolean = false,
    val compactLayout: Boolean = false,
    val locked: Boolean = false
)
