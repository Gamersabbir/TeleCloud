package com.sabbirtop111.sabbircloud.core.common

data class NotificationTarget(
    val destination: String,
    val chatId: Long? = null
)
