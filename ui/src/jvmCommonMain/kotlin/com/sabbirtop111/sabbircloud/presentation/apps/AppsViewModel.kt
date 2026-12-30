package com.sabbirtop111.sabbircloud.presentation.apps

import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sabbirtop111.sabbircloud.presentation.platform.InstalledAppInfo
import com.sabbirtop111.sabbircloud.presentation.platform.InstalledAppsLoader
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppsFilter { ALL, USER, SYSTEM }

data class AppsUiState(
    val loading: Boolean = true,
    val apps: List<InstalledAppInfo> = emptyList(),
    val totalCount: Int = 0,
    val userCount: Int = 0,
    val systemCount: Int = 0,
    val query: String = "",
    val filter: AppsFilter = AppsFilter.ALL
)

class AppsViewModel(
    private val loader: InstalledAppsLoader
) : ViewModel() {

    private val allApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    private val query = MutableStateFlow("")
    private val filter = MutableStateFlow(AppsFilter.ALL)
    private val loading = MutableStateFlow(true)

    val uiState: StateFlow<AppsUiState> =
        combine(allApps, query, filter, loading) { apps, q, f, isLoading ->
            val needle = q.trim()
            val filtered = apps.filter { app ->
                val matchesFilter = when (f) {
                    AppsFilter.ALL -> true
                    AppsFilter.USER -> !app.isSystem
                    AppsFilter.SYSTEM -> app.isSystem
                }
                matchesFilter && (needle.isEmpty() ||
                    app.label.contains(needle, ignoreCase = true) ||
                    app.packageName.contains(needle, ignoreCase = true))
            }
            AppsUiState(
                loading = isLoading,
                apps = filtered,
                totalCount = apps.size,
                userCount = apps.count { !it.isSystem },
                systemCount = apps.count { it.isSystem },
                query = q,
                filter = f
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppsUiState())

    init {
        viewModelScope.launch {
            runCatching { loader.loadApps() }
                .onSuccess { allApps.value = it }
            loading.value = false
        }
    }

    fun setQuery(value: String) {
        query.value = value
    }

    fun setFilter(value: AppsFilter) {
        filter.value = value
    }

    fun openInfo(packageName: String) = loader.openAppInfo(packageName)

    fun shareApp(app: InstalledAppInfo) {
        viewModelScope.launch { runCatching { loader.shareAppApk(app) } }
    }

    suspend fun loadIcon(packageName: String): ImageBitmap? = loader.loadIcon(packageName)
}
