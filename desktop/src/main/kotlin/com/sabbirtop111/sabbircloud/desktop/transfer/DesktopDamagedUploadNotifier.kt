package com.sabbirtop111.sabbircloud.desktop.transfer

import com.sabbirtop111.sabbircloud.core.transfer.DamagedUploadNotifier
import com.sabbirtop111.sabbircloud.core.transfer.DamagedUploads

class DesktopDamagedUploadNotifier(
    private val damagedUploads: DamagedUploads
) : DamagedUploadNotifier {

    override suspend fun report(fileName: String, chatId: Long?) = damagedUploads.add(fileName)
}
