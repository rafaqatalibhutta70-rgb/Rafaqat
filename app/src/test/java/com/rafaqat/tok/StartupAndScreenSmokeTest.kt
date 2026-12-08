package com.rafaqat.tok

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import com.google.firebase.FirebaseApp
import com.rafaqat.tok.ads.AdMobManager
import com.rafaqat.tok.config.AdMobConfig
import com.rafaqat.tok.config.AppUpdateChecker
import com.rafaqat.tok.config.PlayStoreLinkHelper
import com.rafaqat.tok.data.model.AdsConfig
import com.rafaqat.tok.data.model.RemoteAppConfig
import com.rafaqat.tok.data.model.SponsoredAdItem
import com.rafaqat.tok.data.model.VideoDraft
import com.rafaqat.tok.data.repository.DraftsStore
import com.rafaqat.tok.data.repository.PickerMediaCopyHelper
import com.rafaqat.tok.data.repository.parseSafeBoolean
import com.rafaqat.tok.data.repository.parseSafeLong
import com.rafaqat.tok.ui.components.resolveAdForSlot
import com.rafaqat.tok.ui.create.buildAppSettingsIntent
import com.rafaqat.tok.ui.viewmodel.RafaqatTokViewModel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class StartupAndScreenSmokeTest {

    @Test
    fun app_name_and_firebase_initialize_cleanly() {
        val context = RuntimeEnvironment.getApplication()
        assertEquals("Vibza", context.getString(R.string.app_name))
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }
        assertNotNull(FirebaseApp.getInstance())
    }

    @Test
    fun main_activity_launches_without_crash() {
        val context = RuntimeEnvironment.getApplication()
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        assertNotNull(activity)
        controller.pause().resume().destroy()
    }

    @Test
    fun main_activity_handles_invite_deep_link_without_crash() {
        val context = RuntimeEnvironment.getApplication()
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://vibza.app/invite/VBZ-TEST12"))
        val controller = Robolectric.buildActivity(MainActivity::class.java, intent).setup()
        assertNotNull(controller.get())
        controller.destroy()
    }

    @Test
    fun picker_media_copy_helper_handles_empty_missing_and_valid_uris() = runBlocking {
        val context = RuntimeEnvironment.getApplication()

        val emptyVideo = PickerMediaCopyHelper.copyVideoUriToAppFile(context, Uri.EMPTY)
        assertTrue(emptyVideo.isFailure)

        val emptyImage = PickerMediaCopyHelper.copyImageUriToAppCache(context, Uri.EMPTY)
        assertTrue(emptyImage.isFailure)

        val missingVideo = PickerMediaCopyHelper.copyVideoUriToAppFile(
            context,
            Uri.fromFile(File(context.cacheDir, "does_not_exist_123.mp4"))
        )
        assertTrue(missingVideo.isFailure)

        val sampleVideoFile = File(context.cacheDir, "sample_valid.mp4").apply {
            writeBytes(byteArrayOf(0x01, 0x02, 0x03, 0x04))
        }
        val validVideo = PickerMediaCopyHelper.copyVideoUriToAppFile(
            context,
            Uri.fromFile(sampleVideoFile)
        )
        assertTrue(validVideo.isSuccess)
        assertEquals(Uri.fromFile(sampleVideoFile), validVideo.getOrNull())

        val sampleImageFile = File(context.cacheDir, "sample_valid.jpg").apply {
            writeBytes(byteArrayOf(0x10, 0x20, 0x30))
        }
        val validImage = PickerMediaCopyHelper.copyImageUriToAppCache(
            context,
            Uri.fromFile(sampleImageFile),
            prefix = "avatar"
        )
        assertTrue(validImage.isSuccess)
        assertEquals(Uri.fromFile(sampleImageFile), validImage.getOrNull())
    }

    @Test
    fun camera_app_settings_intent_targets_vibza_package_cleanly() {
        val nonActivityIntent = buildAppSettingsIntent("com.vibza.clips", fromActivity = false)
        assertEquals(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, nonActivityIntent.action)
        assertEquals("package:com.vibza.clips", nonActivityIntent.dataString)
        assertTrue((nonActivityIntent.flags and Intent.FLAG_ACTIVITY_NEW_TASK) != 0)

        val activityIntent = buildAppSettingsIntent("com.vibza.clips", fromActivity = true)
        assertEquals(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, activityIntent.action)
        assertEquals("package:com.vibza.clips", activityIntent.dataString)
        assertEquals(0, activityIntent.flags and Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    @Test
    fun drafts_store_persists_copies_and_cleans_up_files_safely() {
        val context = RuntimeEnvironment.getApplication()
        val tempVideo = File(context.cacheDir, "draft_src_video.mp4").apply {
            writeBytes(byteArrayOf(0x55, 0x66, 0x77, 0x88.toByte()))
        }
        val draft = VideoDraft(
            id = "draft_smoke_1",
            videoUriString = Uri.fromFile(tempVideo).toString(),
            caption = "Test draft",
            category = "Comedy",
            locationTag = "",
            soundName = "Original Sound",
            filterName = "Normal"
        )

        val saved = DraftsStore.saveDraft(context, "guest_test", draft)
        assertEquals(1, saved.size)
        val persistedUri = Uri.parse(saved.first().videoUriString)
        val persistedFile = File(persistedUri.path.orEmpty())
        assertTrue(persistedFile.exists())
        assertTrue(persistedFile.absolutePath.contains("rafaqat_drafts"))

        val afterDelete = DraftsStore.deleteDraft(context, "guest_test", "draft_smoke_1")
        assertTrue(afterDelete.isEmpty())
        assertFalse(persistedFile.exists())
    }

    @Test
    fun viewmodel_initializes_safely_when_signed_out() {
        val context = RuntimeEnvironment.getApplication()
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }
        val vm = RafaqatTokViewModel()
        assertFalse(vm.isUserLoggedIn.value)
        assertEquals("", vm.currentUserId.value)
        assertTrue(vm.allUsers.value.isEmpty())
        assertTrue(vm.soundsList.value.isEmpty())
        assertTrue(vm.publicFeedState.value.isLoading)
        vm.refreshPublicFeed()
        assertNotNull(vm.publicFeedState.value)
    }

    @Test
    fun viewmodel_initializes_safely_when_already_signed_in_on_cold_start() {
        val context = RuntimeEnvironment.getApplication()
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }
        val vm = RafaqatTokViewModel(initialUserIdProvider = { "signed_in_user_uid_123" })
        assertTrue(vm.isUserLoggedIn.value)
        assertEquals("signed_in_user_uid_123", vm.currentUserId.value)
        assertNotNull(vm.currentUserProfile.value)
        assertNotNull(vm.feedVideos.value)
        assertNotNull(vm.publicFeedState.value)
    }

    @Test
    fun main_activity_reopens_cleanly_after_destroy_relaunch() {
        val context = RuntimeEnvironment.getApplication()
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }
        val firstLaunch = Robolectric.buildActivity(MainActivity::class.java).setup()
        assertNotNull(firstLaunch.get())
        firstLaunch.pause().stop().destroy()

        val secondLaunch = Robolectric.buildActivity(MainActivity::class.java).setup()
        assertNotNull(secondLaunch.get())
        secondLaunch.pause().resume().destroy()
    }

    @Test
    fun safe_firestore_value_parsers_handle_mixed_types_without_throwing() {
        assertEquals(42L, parseSafeLong(42))
        assertEquals(42L, parseSafeLong(42L))
        assertEquals(42L, parseSafeLong(42.9))
        assertEquals(108L, parseSafeLong("108"))
        assertEquals(99L, parseSafeLong(" 99.5 "))
        assertEquals(null, parseSafeLong("not_a_number"))
        assertEquals(null, parseSafeLong(null))

        assertEquals(true, parseSafeBoolean(true))
        assertEquals(false, parseSafeBoolean(false))
        assertEquals(true, parseSafeBoolean(1))
        assertEquals(false, parseSafeBoolean(0L))
        assertEquals(true, parseSafeBoolean("true"))
        assertEquals(false, parseSafeBoolean("FALSE"))
        assertEquals(true, parseSafeBoolean("1"))
        assertEquals(false, parseSafeBoolean("0"))
        assertEquals(null, parseSafeBoolean("maybe"))
        assertEquals(null, parseSafeBoolean(null))
    }

    @Test
    fun viewmodel_survives_repeated_refresh_and_signed_in_signed_out_transitions() {
        val context = RuntimeEnvironment.getApplication()
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }
        val signedInVm = RafaqatTokViewModel(initialUserIdProvider = { "uid_regression_1" })
        signedInVm.refreshPublicFeed()
        signedInVm.refreshCreators()
        signedInVm.recordVideoView("video_regression_1")
        signedInVm.recordVideoView("video_regression_1")
        signedInVm.showBanner("Regression banner")
        signedInVm.dismissBanner()

        val signedOutVm = RafaqatTokViewModel(initialUserIdProvider = { "" })
        signedOutVm.refreshPublicFeed()
        assertFalse(signedOutVm.isUserLoggedIn.value)
        assertTrue(signedOutVm.likedVideoIds.value.isEmpty())
    }

    @Test
    fun main_activity_survives_save_instance_state_and_recreation() {
        val context = RuntimeEnvironment.getApplication()
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }
        val bundle = android.os.Bundle()
        val first = Robolectric.buildActivity(MainActivity::class.java).setup()
        first.saveInstanceState(bundle).pause().stop().destroy()

        val recreated = Robolectric.buildActivity(MainActivity::class.java).create(bundle).start().resume()
        assertNotNull(recreated.get())
        recreated.pause().stop().destroy()
    }

    @Test
    fun play_store_link_helper_builds_and_parses_referral_urls_accurately() {
        val inviteUrl = PlayStoreLinkHelper.buildPlayStoreInviteUrl("vbz-ab12cd")
        assertTrue(inviteUrl.startsWith("https://apkpure.com/p/com.vibza.clips"))
        assertTrue(inviteUrl.contains("referrer=invite_code%3DVBZ-AB12CD"))

        assertEquals("VBZ-AB12CD", PlayStoreLinkHelper.extractInviteCodeFromUri(Uri.parse(inviteUrl)))
        assertEquals("VBZ-XY99ZZ", PlayStoreLinkHelper.extractInviteCodeFromRaw("utm_source=share&referrer=invite_code%253Dvbz-xy99zz"))
        assertEquals(null, PlayStoreLinkHelper.extractInviteCodeFromRaw("utm_source=google-play&utm_medium=organic"))

        val clipUrl = PlayStoreLinkHelper.buildPlayStoreClipShareUrl("clip_777")
        assertTrue(clipUrl.startsWith("https://apkpure.com/p/com.vibza.clips"))
        assertTrue(clipUrl.contains("video_id%3Dclip_777"))

        val blankInviteUrl = PlayStoreLinkHelper.buildPlayStoreInviteUrl("   ")
        assertEquals(PlayStoreLinkHelper.APP_STORE_URL, blankInviteUrl)
    }

    @Test
    fun admob_config_has_valid_ids_and_initializes_safely() {
        val context = RuntimeEnvironment.getApplication()
        assertEquals("ca-app-pub-8941939702761427~3320266978", AdMobConfig.APP_ID)
        assertEquals("ca-app-pub-8941939702761427/9857755168", AdMobConfig.BANNER_AD_UNIT_ID)
        assertEquals("ca-app-pub-8941939702761427/4368704892", AdMobConfig.INTERSTITIAL_AD_UNIT_ID)
        assertEquals("ca-app-pub-8941939702761427/5918510159", AdMobConfig.REWARDED_AD_UNIT_ID)
        assertEquals("ca-app-pub-8941939702761427/8172218533", AdMobConfig.REWARDED_INTERSTITIAL_AD_UNIT_ID)
        assertEquals("ca-app-pub-8941939702761427/7201917645", AdMobConfig.NATIVE_ADVANCED_AD_UNIT_ID)
        assertEquals("210396828", AdMobConfig.STARTIO_APP_ID)
        AdMobManager.initialize(context)
        assertFalse(AdMobManager.showInterstitialIfReady(null))
    }

    @Test
    fun app_update_checker_compares_versions_and_detects_remote_updates() {
        assertTrue(AppUpdateChecker.compareVersionNames("1.9", "1.8") > 0)
        assertTrue(AppUpdateChecker.compareVersionNames("v2.0", "1.8") > 0)
        assertEquals(0, AppUpdateChecker.compareVersionNames("1.8.0", "1.8"))
        assertTrue(AppUpdateChecker.compareVersionNames("1.7", "1.8") < 0)

        val noUpdate = AppUpdateChecker.checkFromRemoteConfig(
            RemoteAppConfig(latestVersionCode = 9L, latestVersionName = "1.8"),
            currentVersionCode = 9L,
            currentVersionName = "1.8"
        )
        assertEquals(null, noUpdate)

        val forceUpdate = AppUpdateChecker.checkFromRemoteConfig(
            RemoteAppConfig(
                latestVersionCode = 10L,
                latestVersionName = "1.9",
                updateUrl = "",
                updateMessage = "Critical live ad fix",
                forceUpdate = true
            ),
            currentVersionCode = 9L,
            currentVersionName = "1.8"
        )
        assertNotNull(forceUpdate)
        assertEquals("1.9", forceUpdate!!.latestVersionName)
        assertEquals(PlayStoreLinkHelper.APP_STORE_URL, forceUpdate.updateUrl)
        assertTrue(forceUpdate.isForceUpdate)
    }

    @Test
    fun demo_placeholder_ad_text_is_never_marked_as_verified_custom_ad() {
        val legacyDemoConfig = AdsConfig(
            isEnabled = true,
            defaultTitle = "Sponsored Promotion",
            defaultSubtitle = "Promote your brand or add real ad link via Firebase",
            defaultCtaText = "Open Link",
            sponsoredAds = listOf(
                SponsoredAdItem(
                    id = "demo_1",
                    title = "Sponsored Promotion",
                    subtitle = "Promote your brand or add real ad link via Firebase",
                    clickUrl = "https://apkpure.com/p/com.vibza.clips",
                    active = true
                )
            )
        )
        val resolved = resolveAdForSlot(legacyDemoConfig, 0)
        assertEquals("", resolved.title)
        assertEquals("", resolved.subtitle)
        assertFalse(resolved.isVerifiedCustomAd)
        assertFalse(resolved.advertiserName.equals("Vibza Partner", ignoreCase = true))

        val realSponsorConfig = AdsConfig(
            isEnabled = true,
            sponsoredAds = listOf(
                SponsoredAdItem(
                    id = "sponsor_real",
                    title = "Shop Summer Collection",
                    subtitle = "Flat 30% off storewide",
                    clickUrl = "https://example.com/sale",
                    videoUrl = "https://example.com/promo.mp4",
                    advertiserName = "Aurora Store",
                    active = true
                )
            )
        )
        val resolvedReal = resolveAdForSlot(realSponsorConfig, 0)
        assertTrue(resolvedReal.isVerifiedCustomAd)
        assertTrue(resolvedReal.hasVideoUrl)
        assertEquals("Shop Summer Collection", resolvedReal.title)
    }
}
