package com.rafaqat.tok.config

import android.net.Uri
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.Locale

object PlayStoreLinkHelper {
    const val APP_STORE_URL = "https://apkpure.com/p/com.vibza.clips"
    const val PLAY_STORE_APP_URL = APP_STORE_URL

    private val INVITE_CODE_REGEX = Regex("VBZ-[A-Z0-9]{4,12}")

    fun buildPlayStoreInviteUrl(inviteCode: String): String {
        val cleanCode = inviteCode.trim().uppercase(Locale.US)
        if (cleanCode.isBlank()) return APP_STORE_URL
        val encodedReferrer = try {
            URLEncoder.encode("invite_code=$cleanCode", "UTF-8")
        } catch (_: Exception) {
            "invite_code%3D$cleanCode"
        }
        return "$APP_STORE_URL?referrer=$encodedReferrer"
    }

    fun buildPlayStoreClipShareUrl(videoId: String): String {
        val cleanId = videoId.trim()
        if (cleanId.isBlank()) return APP_STORE_URL
        val encodedReferrer = try {
            URLEncoder.encode("video_id=$cleanId", "UTF-8")
        } catch (_: Exception) {
            "video_id%3D$cleanId"
        }
        return "$APP_STORE_URL?referrer=$encodedReferrer"
    }

    fun extractInviteCodeFromRaw(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val decodedOnce = try {
            URLDecoder.decode(raw, "UTF-8")
        } catch (_: Exception) {
            raw
        }
        val decodedTwice = try {
            URLDecoder.decode(decodedOnce, "UTF-8")
        } catch (_: Exception) {
            decodedOnce
        }
        val candidates = listOf(raw, decodedOnce, decodedTwice)
        for (candidate in candidates) {
            val match = INVITE_CODE_REGEX.find(candidate.uppercase(Locale.US))
            if (match != null) return match.value
        }
        return null
    }

    fun extractInviteCodeFromUri(uri: Uri?): String? {
        if (uri == null) return null
        val referrerParam = try {
            uri.getQueryParameter("referrer")
        } catch (_: Exception) {
            null
        }
        extractInviteCodeFromRaw(referrerParam)?.let { return it }
        val inviteParam = try {
            uri.getQueryParameter("invite") ?: uri.getQueryParameter("invite_code")
        } catch (_: Exception) {
            null
        }
        extractInviteCodeFromRaw(inviteParam)?.let { return it }
        return extractInviteCodeFromRaw(uri.toString())
    }
}
