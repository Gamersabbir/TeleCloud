package com.sabbirtop111.sabbircloud.core.media

import android.os.Build
import androidx.media3.common.util.UnstableApi
import coil3.ImageLoader
import coil3.gif.AnimatedImageDecoder
import coil3.gif.GifDecoder
import coil3.key.Keyer
import coil3.request.Options
import coil3.disk.DiskCache
import coil3.memory.MemoryCache
import coil3.request.crossfade
import okio.Path.Companion.toOkioPath
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.factoryOf
import com.sabbirtop111.sabbircloud.presentation.platform.AndroidInstalledApps
import com.sabbirtop111.sabbircloud.presentation.platform.InstalledAppsLoader
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

@UnstableApi
val mediaModule = module {
    single {
        ImageLoader.Builder(androidContext())
            .components {
                add(ThumbnailFetcherFactory(get<ThumbnailStore>()))
                add(Keyer<ThumbnailModel> { data, _: Options -> thumbnailCacheKey(data.fileId) })
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    add(AnimatedImageDecoder.Factory())
                } else {
                    add(GifDecoder.Factory())
                }
            }
            .crossfade(false)
            // Cap caches for low-RAM phones: Coil defaults (25% of heap,
            // 2% of storage) plus TDLib got flagged as high resource use.
            .memoryCache(
                MemoryCache.Builder(androidContext())
                    .maxSizePercent(0.15)
                    .build()
            )
            .diskCache(
                DiskCache.Builder()
                    .directory(androidContext().cacheDir.resolve("coil_cache").toOkioPath())
                    .maxSizeBytes(256L * 1024 * 1024)
                    .build()
            )
            .build()
    }

    singleOf(::AndroidThumbnailStore) bind ThumbnailStore::class
    single<InstalledAppsLoader> { AndroidInstalledApps(androidContext()) }
    singleOf(::AndroidChannelPhotoPreparer) bind ChannelPhotoPreparer::class
    singleOf(::AndroidMediaMetadataExtractor) bind MediaMetadataExtractor::class
    factoryOf(::TelegramDataSourceFactory)
    single<ThumbnailMemoryCache> { CoilThumbnailMemoryCache(get()) }
    single { PipController(androidContext()) }
}
