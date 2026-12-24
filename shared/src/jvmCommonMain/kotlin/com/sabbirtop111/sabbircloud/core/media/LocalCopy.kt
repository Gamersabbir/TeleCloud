package com.sabbirtop111.sabbircloud.core.media

import com.sabbirtop111.sabbircloud.core.telegram.TelegramFileInfo
import java.io.File

internal val TelegramFileInfo.hasLocalCopy: Boolean
    get() = isDownloadingCompleted && localPath?.let { File(it).isFile } == true
