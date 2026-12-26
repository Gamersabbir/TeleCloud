package com.sabbirtop111.sabbircloud.presentation.di

import com.sabbirtop111.sabbircloud.presentation.AppViewModel
import com.sabbirtop111.sabbircloud.presentation.channels.ChannelsViewModel
import com.sabbirtop111.sabbircloud.presentation.collection.CollectionViewModel
import com.sabbirtop111.sabbircloud.presentation.files.FileClipboard
import com.sabbirtop111.sabbircloud.presentation.files.FilesViewModel
import com.sabbirtop111.sabbircloud.presentation.gallery.GalleryViewModel
import com.sabbirtop111.sabbircloud.presentation.home.HomeViewModel
import com.sabbirtop111.sabbircloud.presentation.localstorage.LocalStorageViewModel
import com.sabbirtop111.sabbircloud.presentation.onboarding.OnboardingViewModel
import com.sabbirtop111.sabbircloud.presentation.note.NoteEditorViewModel
import com.sabbirtop111.sabbircloud.presentation.preview.PreviewContentResolver
import com.sabbirtop111.sabbircloud.presentation.preview.PreviewViewModel
import com.sabbirtop111.sabbircloud.presentation.proxy.ProxyViewModel
import com.sabbirtop111.sabbircloud.presentation.search.SearchViewModel
import com.sabbirtop111.sabbircloud.presentation.platform.LocalMediaScanner
import com.sabbirtop111.sabbircloud.presentation.settings.ExclusionsViewModel
import com.sabbirtop111.sabbircloud.presentation.settings.SettingsViewModel
import com.sabbirtop111.sabbircloud.presentation.transfers.TransfersViewModel
import com.sabbirtop111.sabbircloud.presentation.trash.TrashViewModel
import com.sabbirtop111.sabbircloud.presentation.storage.LargestFilesViewModel
import com.sabbirtop111.sabbircloud.presentation.storage.DuplicatesViewModel
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import com.sabbirtop111.sabbircloud.presentation.common.UserNotices

val sharedUiModule = module {
    singleOf(::PreviewContentResolver)
    singleOf(::FileClipboard)
    single { UserNotices() }

    viewModelOf(::AppViewModel)
    viewModelOf(::PreviewViewModel)
    viewModelOf(::ChannelsViewModel)
    viewModelOf(::CollectionViewModel)
    viewModelOf(::FilesViewModel)
    viewModelOf(::GalleryViewModel)
    viewModelOf(::HomeViewModel)
    viewModelOf(::OnboardingViewModel)
    viewModelOf(::NoteEditorViewModel)
    viewModelOf(::ProxyViewModel)
    viewModelOf(::SearchViewModel)
    viewModel { params -> LocalStorageViewModel(params.get()) }
    viewModelOf(::SettingsViewModel)
    viewModelOf(::ExclusionsViewModel)
    viewModelOf(::TransfersViewModel)
    viewModelOf(::TrashViewModel)
    viewModelOf(::LargestFilesViewModel)
    viewModelOf(::DuplicatesViewModel)
}
