package com.sabbirtop111.sabbircloud.presentation.storage

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sabbirtop111.sabbircloud.core.telegram.ActiveChannel
import com.sabbirtop111.sabbircloud.data.local.dao.FileDao
import com.sabbirtop111.sabbircloud.data.mapper.toDomain
import com.sabbirtop111.sabbircloud.domain.model.DriveFile
import com.sabbirtop111.sabbircloud.presentation.common.UiText
import com.sabbirtop111.sabbircloud.resources.Res
import com.sabbirtop111.sabbircloud.resources.duplicates_removed
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

internal data class DuplicateGroup(
    val files: List<DriveFile>,
    val totalBytes: Long
)

internal class DuplicatesViewModel(
    private val fileDao: FileDao,
    private val activeChannel: ActiveChannel
) : ViewModel() {

    private val _messages = MutableSharedFlow<UiText>(extraBufferCapacity = 4)
    val messages: SharedFlow<UiText> = _messages.asSharedFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val groups: StateFlow<List<DuplicateGroup>> = activeChannel.observe()
        .flatMapLatest { chatId ->
            fileDao.observeDuplicateHashes(chatId).map { hashes ->
                hashes.map { summary ->
                    DuplicateGroup(
                        files = fileDao.filesByHash(chatId, summary.contentHash)
                            .map { it.toDomain() },
                        totalBytes = summary.totalBytes
                    )
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Keeps the oldest copy and trashes the rest of [group]. */
    fun removeExtras(group: DuplicateGroup) {
        if (group.files.size < 2) return
        val extras = group.files.drop(1)
        viewModelScope.launch {
            fileDao.moveToTrash(extras.map { it.id }, System.currentTimeMillis())
            _messages.tryEmit(UiText.Resource(Res.string.duplicates_removed, extras.size))
        }
    }
}
