package com.sabbirtop111.sabbircloud.domain.model

/**
 * Per-backup-folder restriction, stored in preferences as one
 * `path|MODE|maxSizeMb` entry per folder.
 */
data class BackupFolderFilter(
    val mode: Mode = Mode.ALL,
    val maxSizeMb: Int = 0
) {
    enum class Mode {
        ALL,
        PHOTOS,
        VIDEOS
    }

    fun allows(category: FileCategory, sizeBytes: Long): Boolean {
        val modeOk = when (mode) {
            Mode.ALL -> true
            Mode.PHOTOS -> category == FileCategory.IMAGE
            Mode.VIDEOS -> category == FileCategory.VIDEO
        }
        if (!modeOk) return false
        if (maxSizeMb <= 0) return true
        return sizeBytes <= maxSizeMb.toLong() * 1024 * 1024
    }

    val isDefault: Boolean
        get() = mode == Mode.ALL && maxSizeMb <= 0

    companion object {
        fun encode(path: String, filter: BackupFolderFilter): String =
            "$path|${filter.mode.name}|${filter.maxSizeMb}"

        fun decode(entry: String): Pair<String, BackupFolderFilter>? {
            val sizeSep = entry.lastIndexOf('|')
            if (sizeSep < 0) return null
            val modeSep = entry.lastIndexOf('|', sizeSep - 1)
            if (modeSep < 0) return null
            val mode = runCatching { Mode.valueOf(entry.substring(modeSep + 1, sizeSep)) }
                .getOrNull() ?: return null
            val maxSize = entry.substring(sizeSep + 1).toIntOrNull() ?: return null
            val path = entry.substring(0, modeSep)
            if (path.isEmpty()) return null
            return path to BackupFolderFilter(mode, maxSize)
        }

        fun parse(entries: Set<String>): Map<String, BackupFolderFilter> =
            entries.mapNotNull { decode(it) }.toMap()
    }
}
