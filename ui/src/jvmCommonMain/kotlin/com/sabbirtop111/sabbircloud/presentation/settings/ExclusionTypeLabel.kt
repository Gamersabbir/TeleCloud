package com.sabbirtop111.sabbircloud.presentation.settings

import androidx.compose.runtime.Composable
import com.sabbirtop111.sabbircloud.domain.model.ExclusionType
import com.sabbirtop111.sabbircloud.resources.Res
import com.sabbirtop111.sabbircloud.resources.exclusions_type_extension
import com.sabbirtop111.sabbircloud.resources.exclusions_type_file
import com.sabbirtop111.sabbircloud.resources.exclusions_type_folder
import com.sabbirtop111.sabbircloud.resources.exclusions_type_hidden
import com.sabbirtop111.sabbircloud.resources.exclusions_type_max_size
import com.sabbirtop111.sabbircloud.resources.exclusions_type_mime
import com.sabbirtop111.sabbircloud.resources.exclusions_type_pattern
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun labelFor(type: ExclusionType): String = when (type) {
    ExclusionType.FILE_PATH -> stringResource(Res.string.exclusions_type_file)
    ExclusionType.FOLDER_PATH -> stringResource(Res.string.exclusions_type_folder)
    ExclusionType.EXTENSION -> stringResource(Res.string.exclusions_type_extension)
    ExclusionType.MIME_TYPE -> stringResource(Res.string.exclusions_type_mime)
    ExclusionType.PATH_PATTERN -> stringResource(Res.string.exclusions_type_pattern)
    ExclusionType.MAX_SIZE -> stringResource(Res.string.exclusions_type_max_size)
    ExclusionType.HIDDEN -> stringResource(Res.string.exclusions_type_hidden)
}
