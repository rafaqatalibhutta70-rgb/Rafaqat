package com.rafaqat.tok.data.repository

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Copies temporary Android Photo Picker `content://` URIs into app-private storage
 * so read permissions never expire across preview, draft save, or async Cloudinary upload.
 * Requires zero broad storage permissions (Google Play compliant).
 */
object PickerMediaCopyHelper {
    private const val STUDIO_PENDING_DIR = "studio_pending"
    private const val STALE_MAX_AGE_MS = 24L * 60L * 60L * 1000L

    suspend fun copyVideoUriToAppFile(
        context: Context,
        sourceUri: Uri
    ): Result<Uri> = withContext(Dispatchers.IO) {
        if (sourceUri == Uri.EMPTY) {
            return@withContext Result.failure(IllegalArgumentException("No video selected."))
        }
        var destFile: File? = null
        try {
            if (sourceUri.scheme == "file") {
                val existingPath = sourceUri.path.orEmpty()
                val existingFile = File(existingPath)
                if (existingPath.isNotBlank() && existingFile.exists() && existingFile.length() > 0L) {
                    return@withContext Result.success(sourceUri)
                }
                return@withContext Result.failure(IllegalStateException("Selected video file does not exist."))
            }

            val appCtx = context.applicationContext
            val pendingDir = File(appCtx.filesDir, STUDIO_PENDING_DIR).apply {
                if (!exists()) mkdirs()
            }
            pruneOldFiles(pendingDir)

            destFile = File(pendingDir, "picked_vid_${System.currentTimeMillis()}.mp4")
            val opened = appCtx.contentResolver.openInputStream(sourceUri)
                ?: return@withContext Result.failure(IllegalStateException("Cannot read selected video file."))

            opened.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            }

            if (!destFile.exists() || destFile.length() <= 0L) {
                runCatching { destFile.delete() }
                return@withContext Result.failure(IllegalStateException("Selected video file is empty."))
            }
            Result.success(Uri.fromFile(destFile))
        } catch (c: CancellationException) {
            runCatching { destFile?.delete() }
            throw c
        } catch (e: SecurityException) {
            runCatching { destFile?.delete() }
            Result.failure(Exception("Permission to access this video expired. Please pick it again.", e))
        } catch (t: Throwable) {
            runCatching { destFile?.delete() }
            Result.failure(Exception(t.localizedMessage ?: "Failed to prepare selected video.", t))
        }
    }

    suspend fun copyImageUriToAppCache(
        context: Context,
        sourceUri: Uri,
        prefix: String = "picked_img"
    ): Result<Uri> = withContext(Dispatchers.IO) {
        if (sourceUri == Uri.EMPTY) {
            return@withContext Result.failure(IllegalArgumentException("No image selected."))
        }
        var destFile: File? = null
        try {
            if (sourceUri.scheme == "file") {
                val existingPath = sourceUri.path.orEmpty()
                val existingFile = File(existingPath)
                if (existingPath.isNotBlank() && existingFile.exists() && existingFile.length() > 0L) {
                    return@withContext Result.success(sourceUri)
                }
                return@withContext Result.failure(IllegalStateException("Selected image file does not exist."))
            }

            val appCtx = context.applicationContext
            if (!appCtx.cacheDir.exists()) appCtx.cacheDir.mkdirs()
            destFile = File(appCtx.cacheDir, "${prefix}_${System.currentTimeMillis()}.jpg")
            val opened = appCtx.contentResolver.openInputStream(sourceUri)
                ?: return@withContext Result.failure(IllegalStateException("Cannot read selected image."))

            opened.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            }

            if (!destFile.exists() || destFile.length() <= 0L) {
                runCatching { destFile.delete() }
                return@withContext Result.failure(IllegalStateException("Selected image is empty."))
            }
            Result.success(Uri.fromFile(destFile))
        } catch (c: CancellationException) {
            runCatching { destFile?.delete() }
            throw c
        } catch (e: SecurityException) {
            runCatching { destFile?.delete() }
            Result.failure(Exception("Permission to access this image expired. Please pick it again.", e))
        } catch (t: Throwable) {
            runCatching { destFile?.delete() }
            Result.failure(Exception(t.localizedMessage ?: "Failed to prepare selected image.", t))
        }
    }

    private fun pruneOldFiles(dir: File) {
        val cutoff = System.currentTimeMillis() - STALE_MAX_AGE_MS
        runCatching {
            dir.listFiles()?.forEach { file ->
                if (file.isFile && file.lastModified() < cutoff) {
                    file.delete()
                }
            }
        }
    }
}
