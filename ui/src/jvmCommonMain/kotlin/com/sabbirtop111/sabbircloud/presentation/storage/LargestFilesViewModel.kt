package com.sabbirtop111.sabbircloud.presentation.storage

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sabbirtop111.sabbircloud.core.telegram.ActiveChannel
import com.sabbirtop111.sabbircloud.data.local.dao.FileDao
import com.sabbirtop111.sabbircloud.data.mapper.toDomain
import com.sabbirtop111.sabbircloud.domain.model.DriveFile
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

internal class LargestFilesViewModel(
    private val fileDao: FileDao,
    private val activeChannel: ActiveChannel
) : ViewModel() {

    @OptIn(ExperimentalCoroutinesApi::class)
    val files: StateFlow<List<DriveFile>> = activeChannel.observe()
        .flatMapLatest { chatId ->
            fileDao.observeLargest(chatId, LIMIT).map { entities ->
                entities.map { it.toDomain() }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private companion object {
        const val LIMIT = 100
    }
}
