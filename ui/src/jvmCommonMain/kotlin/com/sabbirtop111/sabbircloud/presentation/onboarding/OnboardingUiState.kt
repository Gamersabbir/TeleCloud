package com.sabbirtop111.sabbircloud.presentation.onboarding

import com.sabbirtop111.sabbircloud.presentation.common.UiText

import com.sabbirtop111.sabbircloud.core.telegram.CodeDeliveryChannel
import com.sabbirtop111.sabbircloud.domain.model.Country
import com.sabbirtop111.sabbircloud.domain.model.DriveChannel

data class OnboardingUiState(
    val step: OnboardingStep = OnboardingStep.WELCOME,
    val working: Boolean = false,
    val error: UiText? = null,
    val codePhoneNumber: String = "",
    val codeChannel: CodeDeliveryChannel = CodeDeliveryChannel.TELEGRAM_APP,
    val codeLength: Int? = null,
    val passwordHint: String? = null,
    val registrationRequired: Boolean = false,
    val qrLink: String? = null,
    val qrMode: Boolean = false,
    val countries: List<Country> = emptyList(),
    val countryLoadState: CountryLoadState = CountryLoadState.LOADING,
    val selectedCountry: Country? = null,
    val channels: List<DriveChannel> = emptyList(),
    val selectedChatId: Long? = null,
    val channelCreated: Boolean = false,
    val backupDcim: Boolean = true,
    val cameraFolderAvailable: Boolean = true,
    val backupConditionsAvailable: Boolean = true,
    val backupPictures: Boolean = true,
    val backupMovies: Boolean = false,
    val autoBackupEnabled: Boolean = true,
    val wifiOnly: Boolean = false,
    val finishing: Boolean = false,
    val credentialsApiId: String = "",
    val credentialsApiHash: String = "",
    val credentialsFromLogin: Boolean = false
)
