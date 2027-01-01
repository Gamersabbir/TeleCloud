package com.sabbirtop111.sabbircloud.presentation.collection

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.lifecycle.SavedStateHandle
import androidx.paging.PagingData
import com.sabbirtop111.sabbircloud.domain.model.BackupState
import com.sabbirtop111.sabbircloud.domain.model.DriveFile
import com.sabbirtop111.sabbircloud.domain.model.DriveFolder
import com.sabbirtop111.sabbircloud.domain.model.FileCategory
import com.sabbirtop111.sabbircloud.domain.model.FileQuerySpec
import com.sabbirtop111.sabbircloud.domain.model.UserPreferences
import com.sabbirtop111.sabbircloud.domain.repository.FileRepository
import com.sabbirtop111.sabbircloud.domain.repository.SettingsRepository
import com.sabbirtop111.sabbircloud.domain.usecase.MakeAvailableOfflineUseCase
import com.sabbirtop111.sabbircloud.presentation.platform.LocalPlatformCapabilities
import com.sabbirtop111.sabbircloud.presentation.platform.PlatformCapabilities
import com.sabbirtop111.sabbircloud.resources.Res
import com.sabbirtop111.sabbircloud.resources.files_unhide
import com.sabbirtop111.sabbircloud.testing.unused
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.jetbrains.compose.resources.getString
import org.junit.AfterClass
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.BeforeClass
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class UnhideActionTest {
    companion object {
        @JvmStatic
        @BeforeClass
        fun setupDispatcher() = Dispatchers.setMain(Dispatchers.Unconfined)

        @JvmStatic
        @AfterClass
        fun resetDispatcher() = Dispatchers.resetMain()
    }

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun `selecting two items and pressing Unhide removes them from Hidden without deleting`() {
        val file = DriveFile(
            id = "a",
            folderId = null,
            name = "a.txt",
            sizeBytes = 12,
            mimeType = "text/plain",
            category = FileCategory.DOCUMENT,
            localPath = null,
            contentHash = null,
            chatId = 1,
            messageId = null,
            remoteFileId = null,
            remoteUniqueId = null,
            backupState = BackupState.NONE,
            isHidden = true,
            isArchived = false,
            isFavorite = true,
            isEncrypted = false,
            width = null,
            height = null,
            durationMs = null,
            trashedAt = null,
            createdAt = 1,
            modifiedAt = 1,
            addedAt = 1
        )

        val rows = MutableStateFlow(listOf(file, file.copy(id = "b", name = "b.txt")))
        val files = object : FileRepository by unused() {
            override fun observeHiddenFolders() = flowOf(emptyList<DriveFolder>())
            override fun pagedFiles(spec: FileQuerySpec) = rows.map { list ->
                PagingData.from(list.filter { it.isHidden == spec.hiddenOnly })
            }
            override suspend fun setFilesHidden(ids: List<String>, hidden: Boolean) {
                assertFalse(hidden)
                rows.value = rows.value.map { if (it.id in ids) it.copy(isHidden = hidden) else it }
            }
        }

        val model = CollectionViewModel(
            savedStateHandle = SavedStateHandle(mapOf("type" to CollectionType.HIDDEN.name)),
            fileRepository = files,
            trashRepository = unused(),
            transferRepository = unused(),
            makeAvailableOffline = MakeAvailableOfflineUseCase(files, unused()),
            settingsRepository = object : SettingsRepository by unused() {
                override val preferences = flowOf(UserPreferences())
            }
        )

        val label = runBlocking { getString(Res.string.files_unhide) }

        rule.setContent {
            CompositionLocalProvider(LocalPlatformCapabilities provides FakeCapabilities) {
                CollectionScreen({}, { _, _ -> }, {}, model)
            }
        }

        rule.waitUntil(5000) { rule.onAllNodes(hasText("b.txt")).fetchSemanticsNodes().isNotEmpty() }

        rule.onNodeWithText("a.txt").performSemanticsAction(SemanticsActions.OnLongClick)
        rule.onNodeWithText("b.txt").performClick()
        rule.onNodeWithContentDescription(label).performClick()

        rule.waitUntil(5000) { rule.onAllNodes(hasText("a.txt")).fetchSemanticsNodes().isEmpty() }
        rule.onNodeWithText("b.txt").assertDoesNotExist()
        assertEquals(listOf("a", "b"), rows.value.filterNot { it.isHidden }.map { it.id })
    }

    private object FakeCapabilities : PlatformCapabilities {
        override val supportsAutoBackup = false
        override val supportsInstalledApps = false
        override val supportsDocumentScanner = false
        override val supportsSecretVault = false
        override val supportsBackupConditions = false
        override val supportsNotificationSettings = false
        override val detectsMeteredNetworks = false
        override val supportsBackgroundPlayback = false
        override val supportsStartWithComputer = false
        override val requiresPermissions = false
        override val supportsPullToRefresh = false
        override val supportsAppLock = false
        override val usesRemoteControl = false
        override val supportsScreenCaptureBlocking = false
        override val supportsDynamicColor = false
        override val usesPointerSelection = false
    }
}
