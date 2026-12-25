package com.sabbirtop111.sabbircloud.presentation.onboarding.steps

import androidx.compose.runtime.Composable
import com.sabbirtop111.sabbircloud.resources.Res
import com.sabbirtop111.sabbircloud.resources.app_name
import com.sabbirtop111.sabbircloud.resources.ic_launcher_monochrome
import com.sabbirtop111.sabbircloud.resources.onboarding_files_live_own_private
import com.sabbirtop111.sabbircloud.resources.onboarding_get_started
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import com.sabbirtop111.sabbircloud.presentation.onboarding.components.OnboardingPage
import com.sabbirtop111.sabbircloud.presentation.onboarding.components.BigButton

@Composable
internal fun WelcomeStep(onContinue: () -> Unit) {
    OnboardingPage(
        iconPainter = painterResource(Res.drawable.ic_launcher_monochrome),
        title = stringResource(Res.string.app_name),
        description = stringResource(Res.string.onboarding_files_live_own_private),
        brandTitle = true
    ) {
        BigButton(label = stringResource(Res.string.onboarding_get_started), onClick = onContinue)
    }
}
