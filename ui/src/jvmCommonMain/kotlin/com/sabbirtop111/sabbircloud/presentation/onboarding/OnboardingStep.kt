package com.sabbirtop111.sabbircloud.presentation.onboarding

enum class OnboardingStep {
    WELCOME,
    API_CREDENTIALS,
    PHONE,
    EMAIL_ADDRESS,
    EMAIL_CODE,
    CODE,
    PASSWORD,
    PERMISSIONS,
    CHANNEL_SELECT,
    BACKUP_SETUP,
    DONE;

    fun displayNumber(counted: List<OnboardingStep>): Int {
        // The credentials step is optional (reached via "Use My API"), so it
        // counts as part of the login step instead of its own numbered step.
        val shown = if (this == API_CREDENTIALS) PHONE else this
        return counted.indexOfLast { it.ordinal <= shown.ordinal }.coerceAtLeast(0) + 1
    }

    companion object {
        fun counted(
            includePermissions: Boolean,
            includeBackup: Boolean
        ): List<OnboardingStep> = buildList {
            add(WELCOME)
            add(PHONE)
            add(CODE)
            if (includePermissions) add(PERMISSIONS)
            add(CHANNEL_SELECT)
            if (includeBackup) add(BACKUP_SETUP)
        }
    }
}
