package com.sabbirtop111.sabbircloud.presentation.localstorage

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sabbirtop111.sabbircloud.core.common.AppResult
import com.sabbirtop111.sabbircloud.domain.repository.FileRepository
import com.sabbirtop111.sabbircloud.domain.repository.TransferRepository
import com.sabbirtop111.sabbircloud.presentation.platform.LocalMediaItem
import com.sabbirtop111.sabbircloud.presentation.platform.LocalMediaScanner
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

enum class LocalBackupStatus { WORKING, QUEUED, DONE, FAILED }

class LocalStorageViewModel(
    private val scanner: LocalMediaScanner,
    private val files: FileRepository,
    private val transfers: TransferRepository
) : ViewModel() {

    private val allItems = MutableStateFlow<List<LocalMediaItem>>(emptyList())
    private val filter = MutableStateFlow(LocalMediaFilter.ALL)
    private val loading = MutableStateFlow(true)

    private val opened = MutableStateFlow<String?>(null)
    val openedId: StateFlow<String?> = opened.asStateFlow()

    private val backups = MutableStateFlow<Map<String, LocalBackupStatus>>(emptyMap())
    val backupStatus: StateFlow<Map<String, LocalBackupStatus>> = backups.asStateFlow()

    init {
        viewModelScope.launch {
            loading.value = true
            allItems.value = runCatching { scanner.loadMedia() }.getOrElse { emptyList() }
            loading.value = false
        }
    }

    val uiState: StateFlow<LocalStorageUiState> = combine(
        allItems,
        filter,
        loading
    ) { items, currentFilter, isLoading ->
        val filtered = when (currentFilter) {
            LocalMediaFilter.ALL -> items
            LocalMediaFilter.PHOTOS -> items.filter { !it.isVideo }
            LocalMediaFilter.VIDEOS -> items.filter { it.isVideo }
        }
        LocalStorageUiState(
            loading = isLoading,
            filter = currentFilter,
            items = groupByDay(filtered),
            photoCount = items.count { !it.isVideo },
            videoCount = items.count { it.isVideo }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LocalStorageUiState())

    fun setFilter(value: LocalMediaFilter) {
        filter.value = value
    }

    fun open(item: LocalMediaItem) {
        opened.value = item.id
    }

    fun closeViewer() {
        opened.value = null
    }

    fun backUp(item: LocalMediaItem) {
        val current = backups.value[item.id]
        if (current != null && current != LocalBackupStatus.FAILED) return
        setStatus(item.id, LocalBackupStatus.WORKING)
        viewModelScope.launch {
            try {
                val file = files.findDuplicate(item.path)
                    ?: (files.importLocalFile(item.path, null, item.name) as? AppResult.Success)?.value
                if (file == null) {
                    setStatus(item.id, LocalBackupStatus.FAILED)
                    return@launch
                }
                if (!file.hasRemoteCopy) {
                    if (!transfers.enqueueUpload(file.id).isSuccess) {
                        setStatus(item.id, LocalBackupStatus.FAILED)
                        return@launch
                    }
                    setStatus(item.id, LocalBackupStatus.QUEUED)
                    files.observeFile(file.id).first { it?.hasRemoteCopy == true }
                }
                setStatus(item.id, LocalBackupStatus.DONE)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                setStatus(item.id, LocalBackupStatus.FAILED)
            }
        }
    }

    private fun setStatus(id: String, status: LocalBackupStatus) {
        backups.update { it + (id to status) }
    }

    private fun groupByDay(items: List<LocalMediaItem>): List<LocalListItem> {
        if (items.isEmpty()) return emptyList()
        val zone = ZoneId.systemDefault()
        val result = mutableListOf<LocalListItem>()
        var currentDay: LocalDate? = null
        for (item in items) {
            val day = Instant.ofEpochMilli(item.dateTakenMs).atZone(zone).toLocalDate()
            if (day != currentDay) {
                currentDay = day
                result += LocalListItem.DayHeader(
                    day.atStartOfDay(zone).toInstant().toEpochMilli()
                )
            }
            result += LocalListItem.Media(item)
        }
        return result
    }
}
