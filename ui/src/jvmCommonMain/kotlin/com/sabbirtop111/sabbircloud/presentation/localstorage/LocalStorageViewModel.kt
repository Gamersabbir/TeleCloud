package com.sabbirtop111.sabbircloud.presentation.localstorage

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sabbirtop111.sabbircloud.presentation.platform.LocalMediaItem
import com.sabbirtop111.sabbircloud.presentation.platform.LocalMediaScanner
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class LocalStorageViewModel(
    private val scanner: LocalMediaScanner
) : ViewModel() {

    private val allItems = MutableStateFlow<List<LocalMediaItem>>(emptyList())
    private val filter = MutableStateFlow(LocalMediaFilter.ALL)
    private val loading = MutableStateFlow(true)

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

    fun open(item: LocalMediaItem) = scanner.open(item)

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

class LocalStorageViewModelFactory(
    private val scanner: LocalMediaScanner
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(
        modelClass: Class<T>,
        extras: androidx.lifecycle.viewmodel.CreationExtras
    ): T = LocalStorageViewModel(scanner) as T
}
