package com.rafaqat.tok.config

/**
 * Authentic Configuration for Rafaqat Tok.
 * Firebase project rafaqat-tok and Cloudinary storage nodes.
 */
object RafaqatTokConfig {
    const val FIREBASE_PROJECT_NUMBER = "825575309207"
    const val FIREBASE_PROJECT_ID = "rafaqat-tok"
    const val FIREBASE_STORAGE_BUCKET = "rafaqat-tok.firebasestorage.app"
    const val APPLICATION_ID = "com.vibza.clips"

    const val PRIMARY_CLOUDINARY_CLOUD_NAME = "apq8orlj"
    const val PRIMARY_CLOUDINARY_UPLOAD_PRESET = "Rafaqat tok"

    val CLOUDINARY_STORAGE_NODES: List<String> = listOf(
        "apq8orlj", "itjnmgiw", "kxkghuaa", "my0utyqs", "q5omrrrw",
        "nyexzges", "gvokoytf", "uqh8yqrq", "fp9fpreh", "egcsvgmj"
    )

    // Firestore Collections
    const val COLLECTION_USERS = "users"
    const val COLLECTION_VIDEOS = "videos"
    const val COLLECTION_LIKES = "likes"
    const val COLLECTION_SAVES = "saves"
    const val COLLECTION_FOLLOWS = "follows"
    const val COLLECTION_VIEWS = "views"
    const val COLLECTION_SOUNDS = "sounds"
    const val COLLECTION_PROFILE_VIEWS = "profile_views"
    const val COLLECTION_CHATS = "chats"
    const val SUBCOLLECTION_MESSAGES = "messages"
    const val SUBCOLLECTION_FOLLOWERS = "followers"
    const val SUBCOLLECTION_FOLLOWING = "following"
    const val SUBCOLLECTION_LIKES = "likes"
    const val SUBCOLLECTION_SAVES = "saves"
    const val SUBCOLLECTION_VIEWS = "views"
    const val SUBCOLLECTION_COMMENTS = "comments"
    const val COLLECTION_LIVE_STREAMS = "live_streams"
    const val COLLECTION_GIFT_TRANSACTIONS = "gift_transactions"
    const val COLLECTION_LIVE_VIOLATIONS = "live_violations"
    const val COLLECTION_LIVE_REPORTS = "live_reports"
    const val COLLECTION_LIVE_SECURITY_AUDITS = "live_security_audits"
    const val COLLECTION_VIDEO_TEMPLATES = "video_templates"
    const val COLLECTION_APP_CONFIG = "app_config"
    const val DOC_MASTER_REMOTE_CONFIG = "master_remote_config"
    const val DOC_BAD_WORDS_FILTER = "bad_words_filter"
    const val COLLECTION_WITHDRAW_REQUESTS = "withdraw_requests"
    const val COLLECTION_RECHARGE_REQUESTS = "recharge_requests"
    const val SUBCOLLECTION_NOTIFICATIONS = "notifications"
    const val COLLECTION_REPOSTS = "reposts"
    const val SUBCOLLECTION_REPOSTS = "reposts"
    const val COLLECTION_VIDEO_REPORTS = "video_reports"
    const val SUBCOLLECTION_DAILY_TASKS = "daily_tasks"
    const val DOC_ADS_CONFIG = "ads_config"
    const val COLLECTION_SPONSORED_ADS = "sponsored_ads"
    const val COLLECTION_MONETIZATION_REQUESTS = "monetization_requests"
    const val COLLECTION_REFERRALS = "referrals"

    // Coin Tasks & 24h Profile Booster Economy (No Cash Withdraw from Coins)
    const val DAILY_UPLOAD_COIN_REWARD = 50L
    const val DAILY_UPLOAD_REWARD_LIMIT = 3
    const val PROFILE_BOOSTER_COST_COINS = 1000L
    const val PROFILE_BOOSTER_DURATION_MILLIS = 24L * 60L * 60L * 1000L

    // Separate Creator Monetization Program (Ad-Revenue 70/30 Share & Min Rs. 3,000 Withdraw)
    const val MONETIZE_MIN_FOLLOWERS = 500L
    const val MONETIZE_MIN_LIKES = 5_000L
    const val MONETIZE_MIN_VIEWS = 40_000L
    const val MONETIZE_MIN_INVITES = 3L
    const val MONETIZE_CREATOR_SHARE_PERCENT = 70
    const val MONETIZE_ADMIN_SHARE_PERCENT = 30
    const val MONETIZE_MIN_WITHDRAW_PKR = 3_000L

    const val LIVE_TIMEOUT_DURATION_MILLIS = 10 * 60 * 1000L // 10 minutes
    const val LIVE_REPORTS_AUTO_LOCK_THRESHOLD = 3
    const val LIVE_REPORTS_AUTO_LOCK_WINDOW_MILLIS = 60 * 1000L

    val WEBRTC_STUN_SERVERS: List<String> = listOf(
        "stun:stun.l.google.com:19302",
        "stun:stun1.l.google.com:19302"
    )
}
