package com.rafaqat.tok.ui.feed

import android.content.Context
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import coil.annotation.ExperimentalCoilApi
import coil.imageLoader
import java.io.File
import java.util.Locale

@OptIn(UnstableApi::class)
object VideoPlayerSupport {
    @Volatile
    private var simpleCache: SimpleCache? = null

    private fun getOrCreateCache(context: Context): SimpleCache? {
        simpleCache?.let { return it }
        return synchronized(this) {
            simpleCache?.let { return it }
            val appCtx = context.applicationContext
            val cacheDir = File(appCtx.cacheDir, "vibza_video_cache")
            fun createFreshCache(): SimpleCache {
                if (!cacheDir.exists()) cacheDir.mkdirs()
                val evictor = LeastRecentlyUsedCacheEvictor(100L * 1024L * 1024L) // 100 MB
                val databaseProvider = StandaloneDatabaseProvider(appCtx)
                return SimpleCache(cacheDir, evictor, databaseProvider)
            }
            try {
                createFreshCache().also { simpleCache = it }
            } catch (t: Throwable) {
                Log.w("VideoPlayerSupport", "Video cache corrupted, auto-repairing...", t)
                runCatching { cacheDir.deleteRecursively() }
                runCatching { appCtx.deleteDatabase("exoplayer_internal.db") }
                try {
                    createFreshCache().also { simpleCache = it }
                } catch (retryErr: Throwable) {
                    Log.w("VideoPlayerSupport", "Could not initialize disk video cache after repair", retryErr)
                    null
                }
            }
        }
    }

    fun buildFastDataSourceFactory(context: Context): DataSource.Factory {
        val appCtx = context.applicationContext
        val httpFactory = DefaultHttpDataSource.Factory()
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(15000)
            .setReadTimeoutMs(15000)
            .setUserAgent("Mozilla/5.0 (Linux; Android 10) Vibza/1.0")

        val cache = getOrCreateCache(appCtx)
        val remoteFactory: DataSource.Factory = if (cache != null) {
            CacheDataSource.Factory()
                .setCache(cache)
                .setUpstreamDataSourceFactory(httpFactory)
                .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
        } else {
            httpFactory
        }
        return DefaultDataSource.Factory(appCtx, remoteFactory)
    }

    fun buildFastExoPlayer(context: Context, repeatOne: Boolean = true): ExoPlayer {
        val appCtx = context.applicationContext
        val renderersFactory = DefaultRenderersFactory(appCtx)
            .setEnableDecoderFallback(true)

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                1500, // minBufferMs
                8000, // maxBufferMs (kept conservative to prevent OOM on mid-range phones)
                400,  // bufferForPlaybackMs (fast start)
                1000  // bufferForPlaybackAfterRebufferMs
            )
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()

        val mediaSourceFactory = DefaultMediaSourceFactory(appCtx)
            .setDataSourceFactory(buildFastDataSourceFactory(appCtx))

        return ExoPlayer.Builder(appCtx, renderersFactory)
            .setMediaSourceFactory(mediaSourceFactory)
            .setLoadControl(loadControl)
            .build().apply {
                repeatMode = if (repeatOne) ExoPlayer.REPEAT_MODE_ONE else ExoPlayer.REPEAT_MODE_ALL
                videoScalingMode = C.VIDEO_SCALING_MODE_SCALE_TO_FIT_WITH_CROPPING
            }
    }

    fun tryBuildFastExoPlayer(context: Context, repeatOne: Boolean = true): ExoPlayer? {
        return try {
            buildFastExoPlayer(context, repeatOne)
        } catch (t: Throwable) {
            Log.e("VideoPlayerSupport", "Failed creating ExoPlayer", t)
            null
        }
    }

    fun releaseSafely(player: ExoPlayer?) {
        if (player == null) return
        try {
            player.playWhenReady = false
            player.stop()
            player.clearMediaItems()
        } catch (_: Throwable) {}
        try {
            player.release()
        } catch (_: Throwable) {}
    }

    fun calculateCacheSizeBytes(context: Context): Long {
        return try {
            folderSize(context.cacheDir)
        } catch (_: Throwable) {
            0L
        }
    }

    @kotlin.OptIn(ExperimentalCoilApi::class)
    fun clearAppCaches(context: Context): Long {
        runCatching {
            val loader = context.applicationContext.imageLoader
            loader.memoryCache?.clear()
            loader.diskCache?.clear()
        }

        runCatching {
            simpleCache?.let { cache ->
                for (key in cache.keys.toList()) {
                    runCatching { cache.removeResource(key) }
                }
            }
        }

        runCatching {
            context.cacheDir.listFiles()?.forEach { child ->
                if (child.name != "vibza_video_cache") {
                    child.deleteRecursively()
                }
            }
        }

        return calculateCacheSizeBytes(context)
    }

    fun formatBytes(bytes: Long): String {
        val safeBytes = bytes.coerceAtLeast(0L)
        val mb = safeBytes / (1024.0 * 1024.0)
        return if (mb >= 1.0) {
            String.format(Locale.US, "%.1f MB", mb)
        } else {
            val kb = (safeBytes / 1024L).coerceAtLeast(0L)
            "$kb KB"
        }
    }

    private fun folderSize(file: File?): Long {
        if (file == null || !file.exists()) return 0L
        if (file.isFile) return file.length()
        var total = 0L
        runCatching {
            file.listFiles()?.forEach { child ->
                total += folderSize(child)
            }
        }
        return total
    }
}
