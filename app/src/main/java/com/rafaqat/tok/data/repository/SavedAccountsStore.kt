package com.rafaqat.tok.data.repository

import android.content.Context
import com.rafaqat.tok.data.model.RafaqatUser
import com.rafaqat.tok.data.model.SavedAccountEntry
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

object SavedAccountsStore {
    private const val PREFS_NAME = "vibza_accounts_store"
    private const val KEY_ACCOUNTS_JSON = "saved_google_accounts_v1"
    private const val KEY_INSTALL_DEVICE_ID = "vibza_install_device_id_v1"
    private const val KEY_PENDING_INVITE_CODE = "vibza_pending_invite_code"

    fun getOrCreateInstallDeviceId(context: Context): String {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val existing = prefs.getString(KEY_INSTALL_DEVICE_ID, null)?.trim()
        if (!existing.isNullOrBlank()) return existing
        val created = "vbz_dev_${UUID.randomUUID().toString().replace("-", "").take(20)}"
        prefs.edit().putString(KEY_INSTALL_DEVICE_ID, created).apply()
        return created
    }

    fun getSavedAccounts(context: Context): List<SavedAccountEntry> {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_ACCOUNTS_JSON, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            val result = mutableListOf<SavedAccountEntry>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val uid = obj.optString("uid").trim()
                if (uid.isBlank()) continue
                result.add(
                    SavedAccountEntry(
                        uid = uid,
                        displayName = obj.optString("displayName"),
                        username = obj.optString("username"),
                        email = obj.optString("email"),
                        photoUrl = obj.optString("photoUrl"),
                        lastUsedAt = obj.optLong("lastUsedAt", 0L)
                    )
                )
            }
            result.sortedByDescending { it.lastUsedAt }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveAccount(context: Context, user: RafaqatUser) {
        if (user.uid.isBlank()) return
        val existing = getSavedAccounts(context).filterNot { it.uid == user.uid }
        val updatedEntry = SavedAccountEntry(
            uid = user.uid,
            displayName = user.displayName.ifBlank { user.googleAccountName.ifBlank { user.name.ifBlank { "Creator" } } },
            username = user.username,
            email = user.email,
            photoUrl = user.photoUrl.ifBlank { user.avatarUrl },
            lastUsedAt = System.currentTimeMillis()
        )
        persistList(context, (listOf(updatedEntry) + existing).take(6))
    }

    fun removeAccount(context: Context, uid: String) {
        if (uid.isBlank()) return
        val filtered = getSavedAccounts(context).filterNot { it.uid == uid }
        persistList(context, filtered)
    }

    private fun persistList(context: Context, list: List<SavedAccountEntry>) {
        val arr = JSONArray()
        for (item in list) {
            arr.put(
                JSONObject().apply {
                    put("uid", item.uid)
                    put("displayName", item.displayName)
                    put("username", item.username)
                    put("email", item.email)
                    put("photoUrl", item.photoUrl)
                    put("lastUsedAt", item.lastUsedAt)
                }
            )
        }
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_ACCOUNTS_JSON, arr.toString()).apply()
    }

    fun setPendingInviteCode(context: Context, code: String) {
        val clean = code.trim().uppercase()
        if (clean.isBlank()) return
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_PENDING_INVITE_CODE, clean).apply()
    }

    fun getPendingInviteCode(context: Context): String {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_PENDING_INVITE_CODE, "")?.trim().orEmpty()
    }

    fun clearPendingInviteCode(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().remove(KEY_PENDING_INVITE_CODE).apply()
    }

    fun isInstallReferrerChecked(context: Context): Boolean {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean("vibza_install_referrer_checked_v1", false)
    }

    fun markInstallReferrerChecked(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean("vibza_install_referrer_checked_v1", true).apply()
    }
}
