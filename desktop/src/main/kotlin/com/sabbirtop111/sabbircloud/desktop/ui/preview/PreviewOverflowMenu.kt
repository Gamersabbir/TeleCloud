package com.sabbirtop111.sabbircloud.desktop.ui.preview

import com.sabbirtop111.sabbircloud.presentation.components.glass.GlassDropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.sabbirtop111.sabbircloud.desktop.resources.Res as DesktopRes
import com.sabbirtop111.sabbircloud.desktop.resources.preview_open_externally
import com.sabbirtop111.sabbircloud.domain.model.DriveFile
import com.sabbirtop111.sabbircloud.domain.model.FileCategory
import com.sabbirtop111.sabbircloud.presentation.platform.LocalFileRevealer
import com.sabbirtop111.sabbircloud.presentation.preview.PreviewViewModel
import com.sabbirtop111.sabbircloud.resources.Res
import com.sabbirtop111.sabbircloud.resources.common_download
import com.sabbirtop111.sabbircloud.resources.common_free_space
import com.sabbirtop111.sabbircloud.resources.common_move_trash
import com.sabbirtop111.sabbircloud.resources.common_rename
import com.sabbirtop111.sabbircloud.resources.common_upload
import com.sabbirtop111.sabbircloud.resources.files_hide
import com.sabbirtop111.sabbircloud.resources.files_show_in_file_manager
import com.sabbirtop111.sabbircloud.resources.files_unhide
import com.sabbirtop111.sabbircloud.resources.preview_add_favorites
import com.sabbirtop111.sabbircloud.resources.preview_archive
import com.sabbirtop111.sabbircloud.resources.preview_copy_image
import com.sabbirtop111.sabbircloud.resources.preview_play_in_another_app
import com.sabbirtop111.sabbircloud.resources.preview_remove_favorites
import com.sabbirtop111.sabbircloud.resources.preview_unarchive
import java.io.File
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun PreviewOverflowMenu(
    expanded: Boolean,
    file: DriveFile,
    viewModel: PreviewViewModel,
    onDismiss: () -> Unit,
    onRename: (DriveFile) -> Unit,
    onTrash: (DriveFile) -> Unit,
    onPlayInAnotherApp: (DriveFile) -> Unit,
    onOpenExternally: (String) -> Unit,
    onCopyImage: (String, String) -> Unit
) {
    val fileRevealer = LocalFileRevealer.current

    GlassDropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        DropdownMenuItem(
            text = {
                Text(
                    if (file.isFavorite) stringResource(Res.string.preview_remove_favorites)
                    else stringResource(Res.string.preview_add_favorites)
                )
            },
            onClick = {
                onDismiss()
                viewModel.setFavorite(file, !file.isFavorite)
            }
        )

        if (file.category == FileCategory.VIDEO || file.category == FileCategory.AUDIO) {
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.preview_play_in_another_app)) },
                onClick = {
                    onDismiss()
                    onPlayInAnotherApp(file)
                }
            )
        }

        val openablePath = viewModel.openablePath(file)
        if (openablePath != null &&
            file.category != FileCategory.VIDEO &&
            file.category != FileCategory.AUDIO
        ) {
            DropdownMenuItem(
                text = { Text(stringResource(DesktopRes.string.preview_open_externally)) },
                onClick = {
                    onDismiss()
                    onOpenExternally(openablePath)
                }
            )
        }

        val imagePath = viewModel.copyableImagePath(file)
        if (imagePath != null) {
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.preview_copy_image)) },
                onClick = {
                    onDismiss()
                    onCopyImage(imagePath, file.mimeType)
                }
            )
        }

        val localPath = file.localPath
        if (fileRevealer != null && localPath != null) {
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.files_show_in_file_manager)) },
                enabled = remember(localPath) { File(localPath).exists() },
                onClick = {
                    onDismiss()
                    fileRevealer.reveal(localPath)
                }
            )
        }

        if (file.hasRemoteCopy && !file.hasLocalCopy) {
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.common_download)) },
                onClick = {
                    onDismiss()
                    viewModel.download(file)
                }
            )
        }

        if (!file.hasRemoteCopy) {
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.common_upload)) },
                onClick = {
                    onDismiss()
                    viewModel.upload(file)
                }
            )
        }

        if (file.hasRemoteCopy && file.hasLocalCopy) {
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.common_free_space)) },
                onClick = {
                    onDismiss()
                    viewModel.freeUpSpace(file)
                }
            )
        }

        DropdownMenuItem(
            text = {
                Text(
                    if (file.isHidden) stringResource(Res.string.files_unhide)
                    else stringResource(Res.string.files_hide)
                )
            },
            onClick = {
                onDismiss()
                viewModel.setHidden(file, !file.isHidden)
            }
        )

        DropdownMenuItem(
            text = {
                Text(
                    if (file.isArchived) stringResource(Res.string.preview_unarchive)
                    else stringResource(Res.string.preview_archive)
                )
            },
            onClick = {
                onDismiss()
                viewModel.setArchived(file, !file.isArchived)
            }
        )

        DropdownMenuItem(
            text = { Text(stringResource(Res.string.common_rename)) },
            onClick = {
                onDismiss()
                onRename(file)
            }
        )

        DropdownMenuItem(
            text = { Text(stringResource(Res.string.common_move_trash)) },
            onClick = {
                onDismiss()
                onTrash(file)
            }
        )
    }
}
