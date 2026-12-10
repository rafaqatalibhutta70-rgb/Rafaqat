package com.rafaqat.tok.data.repository

import android.content.Context
import android.util.Log
import com.android.installreferrer.api.InstallReferrerClient
import com.android.installreferrer.api.InstallReferrerStateListener
import com.rafaqat.tok.config.PlayStoreLinkHelper

object PlayInstallReferrerManager {
    fun checkOnce(
        context: Context,
        onInviteCodeFound: (String) -> Unit
    ) {
        val appContext = context.applicationContext ?: context
        if (SavedAccountsStore.isInstallReferrerChecked(appContext)) return

        try {
            val client = InstallReferrerClient.newBuilder(appContext).build()
            client.startConnection(object : InstallReferrerStateListener {
                override fun onInstallReferrerSetupFinished(responseCode: Int) {
                    try {
                        when (responseCode) {
                            InstallReferrerClient.InstallReferrerResponse.OK -> {
                                val referrerString = runCatching { client.installReferrer?.installReferrer }.getOrNull()
                                val code = PlayStoreLinkHelper.extractInviteCodeFromRaw(referrerString)
                                SavedAccountsStore.markInstallReferrerChecked(appContext)
                                if (!code.isNullOrBlank()) {
                                    SavedAccountsStore.setPendingInviteCode(appContext, code)
                                    runCatching { onInviteCodeFound(code) }
                                }
                            }
                            InstallReferrerClient.InstallReferrerResponse.FEATURE_NOT_SUPPORTED,
                            InstallReferrerClient.InstallReferrerResponse.DEVELOPER_ERROR -> {
                                SavedAccountsStore.markInstallReferrerChecked(appContext)
                            }
                            else -> Unit
                        }
                    } catch (t: Throwable) {
                        Log.w("PlayInstallReferrer", "Could not read install referrer", t)
                    } finally {
                        runCatching { client.endConnection() }
                    }
                }

                override fun onInstallReferrerServiceDisconnected() = Unit
            })
        } catch (t: Throwable) {
            Log.w("PlayInstallReferrer", "InstallReferrerClient unavailable", t)
        }
    }
}
