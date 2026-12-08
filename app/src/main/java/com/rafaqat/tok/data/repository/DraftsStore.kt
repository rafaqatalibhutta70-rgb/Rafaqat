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
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(keyForUser(uid), null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            val list = mutableListOf<VideoDraft>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val uri = obj.optString("videoUriString")
                if (uri.isBlank()) continue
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
            list.sortedByDescending { it.savedAtMillis }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveDraft(context: Context, uid: String, draft: VideoDraft): List<VideoDraft> {
        val persistedVideoUri = copyUriToPersistentDraftFile(
            context = context,
            rawUri = draft.videoUriString,
            targetName = "${draft.id}_video.mp4"
        )
        val persistedCoverUri = if (draft.coverUriString.isNotBlank()) {
            copyUriToPersistentDraftFile(
                context = context,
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
        val existing = getDrafts(context, uid)
        val updated = (listOf(storedDraft) + existing.filter { it.id != storedDraft.id }).take(20)
        persist(context, uid, updated)
        return updated
    }

    fun deleteDraft(context: Context, uid: String, draftId: String): List<VideoDraft> {
        val current = getDrafts(context, uid)
        val removed = current.filter { it.id == draftId }
        val updated = current.filter { it.id != draftId }
        persist(context, uid, updated)
        removed.forEach { d ->
            deleteManagedFileIfUnused(context, d.videoUriString, updated)
            deleteManagedFileIfUnused(context, d.coverUriString, updated)
        }
        return updated
    }

    private fun persist(context: Context, uid: String, drafts: List<VideoDraft>) {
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
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(keyForUser(uid), arr.toString())
            .apply()
    }
}
