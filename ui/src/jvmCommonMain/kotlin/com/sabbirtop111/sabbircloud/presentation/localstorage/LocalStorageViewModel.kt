package com.sabbirtop111.sabbircloud.presentation.localstorage

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sabbirtop111.sabbircloud.core.common.AppResult
import com.sabbirtop111.sabbircloud.domain.model.TransferState
import com.sabbirtop111.sabbircloud.domain.repository.FileRepository
import com.sabbirtop111.sabbircloud.domain.repository.TransferRepository
import com.sabbirtop111.sabbircloud.presentation.platform.LocalMediaItem
import com.sabbirtop111.sabbircloud.presentation.platform.LocalMediaScanner
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class LocalStorageViewModel(
    private val scanner: LocalMediaScanner,
    private val fileRepository: FileRepository,
    private val transferRepository: TransferRepository
) : ViewModel() {

    private val allItems = MutableStateFlow<List<LocalMediaItem>>(emptyList())
    private val filter = MutableStateFlow(LocalMediaFilter.ALL)
    private val loading = MutableStateFlow(true)
    private val backupStates = MutableStateFlow<Map<String, LocalBackupState>>(emptyMap())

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
        loading,
        backupStates
    ) { items, currentFilter, isLoading, backups ->
        val filtered = when (currentFilter) {
            LocalMediaFilter.ALL -> items
            LocalMediaFilter.PHOTOS -> items.filter { !it.isVideo }
            LocalMediaFilter.VIDEOS -> items.filter { it.isVideo }
        }
        LocalStorageUiState(
            loading = isLoading,
            filter = currentFilter,
            items = groupByDay(filtered),
            media = filtered,
            photoCount = items.count { !it.isVideo },
            videoCount = items.count { it.isVideo },
            backupStates = backups
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LocalStorageUiState())

    fun setFilter(value: LocalMediaFilter) {
        filter.value = value
    }

    fun open(item: LocalMediaItem) = scanner.open(item)

    /**
     * Imports the device file into the cloud index (deduplicated: an
     * already-backed-up copy is reported as [LocalBackupState.Done]) and
     * queues its upload, tracking progress until the transfer settles.
     */
    fun backup(item: LocalMediaItem) {
        val existing = backupStates.value[item.id]
        if (existing is LocalBackupState.Uploading || existing is LocalBackupState.Done) return

        viewModelScope.launch {
            try {
                setBackupState(item.id, LocalBackupState.Uploading(0f))

                val imported = fileRepository.importLocalFile(item.path, null, item.name)
                if (imported is AppResult.Failure) {
                    setBackupState(item.id, LocalBackupState.Failed)
                    return@launch
                }
                val file = (imported as AppResult.Success).value

                if (file.hasRemoteCopy) {
                    setBackupState(item.id, LocalBackupState.Done)
                    return@launch
                }

                if (transferRepository.enqueueUpload(file.id) is AppResult.Failure) {
                    setBackupState(item.id, LocalBackupState.Failed)
                    return@launch
                }

                trackUpload(item.id, file.id)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                setBackupState(item.id, LocalBackupState.Failed)
            }
        }
    }

    private suspend fun CoroutineScope.trackUpload(itemId: String, fileId: String) {
        var sawTask = false
        transferRepository.observeActiveForFile(fileId).collect { task ->
            when {
                task != null && task.state.isTerminal -> {
                    val done = task.state == TransferState.COMPLETED ||
                        runCatching {
                            fileRepository.filesByIds(listOf(fileId)).firstOrNull()?.hasRemoteCopy == true
                        }.getOrDefault(false)
                    setBackupState(itemId, if (done) LocalBackupState.Done else LocalBackupState.Failed)
                    cancel()
                }

                task != null -> {
                    sawTask = true
                    setBackupState(itemId, LocalBackupState.Uploading(task.progress))
                }

                sawTask -> {
                    val done = runCatching {
                        fileRepository.filesByIds(listOf(fileId)).firstOrNull()?.hasRemoteCopy == true
                    }.getOrDefault(false)
                    setBackupState(itemId, if (done) LocalBackupState.Done else LocalBackupState.Failed)
                    cancel()
                }
            }
        }
    }

    private fun setBackupState(itemId: String, state: LocalBackupState) {
        backupStates.update { it + (itemId to state) }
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
