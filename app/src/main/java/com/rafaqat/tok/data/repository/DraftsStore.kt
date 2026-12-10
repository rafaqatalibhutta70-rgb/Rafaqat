package com.rafaqat.tok.data.repository

import android.content.Context
import android.net.Uri
import com.rafaqat.tok.data.model.VideoDraft
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

object DraftsStore {
    private const val PREFS_NAME = "rafaqat_tok_drafts"
    private const val DRAFTS_DIR_NAME = "rafaqat_drafts"

    private fun keyForUser(uid: String): String = "drafts_${uid.ifBlank { "guest" }}"

    private fun draftsDir(context: Context): File {
        return File(context.filesDir, DRAFTS_DIR_NAME).apply {
            if (!exists()) mkdirs()
        }
    }

    private fun copyUriToPersistentDraftFile(
        context: Context,
        rawUri: String,
        targetName: String
    ): String {
        if (rawUri.isBlank()) return ""
        return try {
            val dir = draftsDir(context)
            val parsed = Uri.parse(rawUri)
            // Already stored inside our persistent drafts directory
            if (parsed.scheme == "file") {
                val existingPath = parsed.path.orEmpty()
                if (existingPath.startsWith(dir.absolutePath) && File(existingPath).exists()) {
                    return rawUri
                }
            }
            val destFile = File(dir, targetName)
            context.contentResolver.openInputStream(parsed)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            }
            if (destFile.exists() && destFile.length() > 0L) {
                Uri.fromFile(destFile).toString()
            } else {
                try { destFile.delete() } catch (_: Exception) {}
                rawUri
            }
        } catch (_: Exception) {
            rawUri
        }
    }

    private fun deleteManagedFileIfUnused(
        context: Context,
        uriString: String,
        remainingDrafts: List<VideoDraft>
    ) {
        if (uriString.isBlank()) return
        val stillReferenced = remainingDrafts.any {
            it.videoUriString == uriString || it.coverUriString == uriString
        }
        if (stillReferenced) return
        try {
            val parsed = Uri.parse(uriString)
            if (parsed.scheme == "file") {
                val path = parsed.path.orEmpty()
                val dirPath = draftsDir(context).absolutePath
                if (path.startsWith(dirPath)) {
                    File(path).delete()
                }
            }
        } catch (_: Exception) {}
    }

    fun getDrafts(context: Context, uid: String): List<VideoDraft> {
        return try {
            val appCtx = context.applicationContext ?: context
            val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val key = keyForUser(uid)
            val raw = prefs.getString(key, null) ?: return emptyList()
            val arr = JSONArray(raw)
            val list = mutableListOf<VideoDraft>()
            var prunedStale = false
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val uri = obj.optString("videoUriString").trim()
                if (uri.isBlank()) continue
                val parsed = runCatching { Uri.parse(uri) }.getOrNull()
                if (parsed?.scheme == "file") {
                    val f = File(parsed.path.orEmpty())
                    if (!f.exists() || f.length() <= 0L) {
                        prunedStale = true
                        continue
                    }
                }
                list.add(
                    VideoDraft(
                        id = obj.optString("id"),
                        videoUriString = uri,
                        caption = obj.optString("caption"),
                        category = obj.optString("category"),
                        locationTag = obj.optString("locationTag"),
                        soundName = obj.optString("soundName"),
                        filterName = obj.optString("filterName"),
                        coverUriString = obj.optString("coverUriString"),
                        savedAtMillis = obj.optLong("savedAtMillis", System.currentTimeMillis())
                    )
                )
            }
            val sorted = list.sortedByDescending { it.savedAtMillis }
            if (prunedStale) {
                persist(appCtx, uid, sorted)
            }
            sorted
        } catch (_: Throwable) {
            runCatching {
                (context.applicationContext ?: context)
                    .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .remove(keyForUser(uid))
                    .apply()
            }
            emptyList()
        }
    }

    fun saveDraft(context: Context, uid: String, draft: VideoDraft): List<VideoDraft> {
        val appCtx = context.applicationContext ?: context
        val persistedVideoUri = copyUriToPersistentDraftFile(
            context = appCtx,
            rawUri = draft.videoUriString,
            targetName = "${draft.id}_video.mp4"
        )
        val persistedCoverUri = if (draft.coverUriString.isNotBlank()) {
            copyUriToPersistentDraftFile(
                context = appCtx,
                rawUri = draft.coverUriString,
                targetName = "${draft.id}_cover.jpg"
            )
        } else {
            ""
        }
        val storedDraft = draft.copy(
            videoUriString = persistedVideoUri,
            coverUriString = persistedCoverUri
        )
        val existing = getDrafts(appCtx, uid)
        val updated = (listOf(storedDraft) + existing.filter { it.id != storedDraft.id }).take(20)
        persist(appCtx, uid, updated)
        return updated
    }

    fun deleteDraft(context: Context, uid: String, draftId: String): List<VideoDraft> {
        val appCtx = context.applicationContext ?: context
        val current = getDrafts(appCtx, uid)
        val removed = current.filter { it.id == draftId }
        val updated = current.filter { it.id != draftId }
        persist(appCtx, uid, updated)
        removed.forEach { d ->
            deleteManagedFileIfUnused(appCtx, d.videoUriString, updated)
            deleteManagedFileIfUnused(appCtx, d.coverUriString, updated)
        }
        return updated
    }

    private fun persist(context: Context, uid: String, drafts: List<VideoDraft>) {
        runCatching {
            val arr = JSONArray()
            drafts.forEach { d ->
                arr.put(
                    JSONObject().apply {
                        put("id", d.id)
                        put("videoUriString", d.videoUriString)
                        put("caption", d.caption)
                        put("category", d.category)
                        put("locationTag", d.locationTag)
                        put("soundName", d.soundName)
                        put("filterName", d.filterName)
                        put("coverUriString", d.coverUriString)
                        put("savedAtMillis", d.savedAtMillis)
                    }
                )
            }
            (context.applicationContext ?: context)
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(keyForUser(uid), arr.toString())
                .apply()
        }
    }
}
