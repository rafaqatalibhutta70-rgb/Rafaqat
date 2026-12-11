package com.rafaqat.tok.data.repository

import android.app.Activity
import android.content.ContentValues
import android.content.Context
import android.content.ContextWrapper
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.AuthCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.Source
import com.rafaqat.tok.R
import com.rafaqat.tok.config.RafaqatTokConfig
import com.rafaqat.tok.safety.AppSafety
import com.rafaqat.tok.data.model.AdsConfig
import com.rafaqat.tok.data.model.ChatThread
import com.rafaqat.tok.data.model.DailyTaskProgress
import com.rafaqat.tok.data.model.DirectMessage
import com.rafaqat.tok.data.model.NotificationEvent
import com.rafaqat.tok.data.model.ProfileViewEvent
import com.rafaqat.tok.data.model.PublicFeedResult
import com.rafaqat.tok.data.model.RafaqatUser
import com.rafaqat.tok.data.model.ReferralInviteItem
import com.rafaqat.tok.data.model.RemoteAppConfig
import com.rafaqat.tok.data.model.SoundTrack
import com.rafaqat.tok.data.model.SponsoredAdItem
import com.rafaqat.tok.data.model.UserPrivacySettings
import com.rafaqat.tok.data.model.VideoComment
import com.rafaqat.tok.data.model.VideoPost
import com.rafaqat.tok.data.model.VideoTemplate
import com.rafaqat.tok.data.model.VideoUploadResult
import com.rafaqat.tok.data.model.WithdrawRequestItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import java.util.regex.Pattern

class RafaqatRepository @JvmOverloads constructor(
    private val providedAuth: FirebaseAuth? = null,
    private val providedDb: FirebaseFirestore? = null
) {
    private val authOrNull: FirebaseAuth?
        get() = providedAuth ?: AppSafety.safeAuth()

    private val dbOrNull: FirebaseFirestore?
        get() = providedDb ?: AppSafety.safeFirestore()

    private val auth: FirebaseAuth
        get() = authOrNull ?: throw IllegalStateException("Authentication service is initializing. Please try again.")

    private val db: FirebaseFirestore
        get() = dbOrNull ?: throw IllegalStateException("Cloud database is temporarily unavailable. Please retry.")

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(120, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .build()

    val currentUserId: String
        get() = runCatching { authOrNull?.currentUser?.uid }.getOrNull() ?: ""

    val isUserSignedIn: Boolean
        get() = runCatching { authOrNull?.currentUser != null }.getOrDefault(false)

    fun generateInviteCodeForUid(uid: String): String {
        if (uid.isBlank()) return ""
        val alphabet = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ"
        return try {
            val digest = MessageDigest.getInstance("SHA-256").digest(uid.toByteArray())
            val sb = StringBuilder("VBZ-")
            for (i in 0 until 6) {
                val idx = (digest[i].toInt() and 0xFF) % alphabet.length
                sb.append(alphabet[idx])
            }
            sb.toString()
        } catch (_: Throwable) {
            "VBZ-${uid.take(6).uppercase()}"
        }
    }

    private inline fun <T> safeRunCatching(block: () -> T): Result<T> {
        return try {
            Result.success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            Result.failure(if (t is Exception) t else Exception(t.localizedMessage ?: "Unexpected error", t))
        }
    }

    private fun mapDocToRafaqatUser(doc: DocumentSnapshot): RafaqatUser? {
        return try {
            val parsedUser = try {
                doc.toObject(RafaqatUser::class.java)
            } catch (e: Exception) {
                Log.w("RafaqatRepository", "Failed parsing user ${doc.id}", e)
                null
            }
            val privacyMap = doc.get("privacySettings") as? Map<*, *>
            val privacySettings = if (privacyMap != null) {
                UserPrivacySettings(
                    likesPrivacy = privacyMap["likesPrivacy"] as? String ?: "Only Me",
                    commentsPrivacy = privacyMap["commentsPrivacy"] as? String ?: "Everyone",
                    followingListPrivacy = privacyMap["followingListPrivacy"] as? String ?: "Everyone",
                    followersListPrivacy = privacyMap["followersListPrivacy"] as? String ?: "Everyone",
                    isPrivateAccount = (privacyMap["isPrivateAccount"] as? Boolean)
                        ?: (privacyMap["privateAccount"] as? Boolean)
                        ?: false,
                    defaultVideoPrivacy = privacyMap["defaultVideoPrivacy"] as? String ?: "Everyone",
                    savedVideosPrivacy = privacyMap["savedVideosPrivacy"] as? String ?: "Only Me",
                    activityStatus = privacyMap["activityStatus"] as? Boolean ?: true,
                    directMessagesPrivacy = privacyMap["directMessagesPrivacy"] as? String ?: "Everyone",
                    blockedUserIds = (privacyMap["blockedUserIds"] as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                )
            } else {
                parsedUser?.privacySettings ?: UserPrivacySettings()
            }
            val isVerifiedVal = doc.safeBoolean("isVerified")
                ?: doc.safeBoolean("verified")
                ?: parsedUser?.isVerified
                ?: false
            val isGoogleLinkedVal = doc.safeBoolean("isGoogleLinked")
                ?: doc.safeBoolean("googleLinked")
                ?: parsedUser?.isGoogleLinked
                ?: false
            val isLiveBannedVal = doc.safeBoolean("isLiveBanned")
                ?: doc.safeBoolean("liveBanned")
                ?: parsedUser?.isLiveBanned
                ?: false
            val resolvedInviteCode = (doc.getString("inviteCode") ?: parsedUser?.inviteCode ?: "")
                .ifBlank { generateInviteCodeForUid(doc.id) }
            (parsedUser ?: RafaqatUser(uid = doc.id)).copy(
                uid = doc.id,
                inviteCode = resolvedInviteCode,
                isVerified = isVerifiedVal,
                isGoogleLinked = isGoogleLinkedVal,
                isLiveBanned = isLiveBannedVal,
                privacySettings = privacySettings
            )
        } catch (e: Exception) {
            Log.w("RafaqatRepository", "Failed mapping user doc ${doc.id}", e)
            null
        }
    }

    fun observeUserProfile(uid: String): Flow<RafaqatUser> = callbackFlow {
        val safeDb = dbOrNull
        if (uid.isBlank() || safeDb == null) {
            trySend(RafaqatUser(uid = uid))
            close()
            return@callbackFlow
        }
        val listener = try {
            safeDb.collection(RafaqatTokConfig.COLLECTION_USERS).document(uid)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        Log.e("RafaqatRepository", "Error observing user profile", error)
                        trySend(RafaqatUser(uid = uid))
                        return@addSnapshotListener
                    }
                    if (snapshot == null || !snapshot.exists()) {
                        trySend(RafaqatUser(uid = uid))
                        return@addSnapshotListener
                    }
                    val user = mapDocToRafaqatUser(snapshot) ?: RafaqatUser(uid = snapshot.id)
                    trySend(user)
                }
        } catch (t: Throwable) {
            Log.w("RafaqatRepository", "observeUserProfile init fallback", t)
            trySend(RafaqatUser(uid = uid))
            close()
            return@callbackFlow
        }
        awaitClose { runCatching { listener.remove() } }
    }

    fun mapDocToVideoPost(doc: com.google.firebase.firestore.DocumentSnapshot): VideoPost? {
        return try {
            val videoUrl = doc.getString("videoUrl")?.trim()
                ?: doc.getString("url")?.trim()
                ?: ""
            if (videoUrl.isBlank()) return null

            val isPriv = doc.safeBoolean("private")
                ?: doc.safeBoolean("isPrivate")
                ?: false

            val privacy = doc.getString("privacy")
                ?: if (isPriv) "Only Me" else "Everyone"
            val allowComments = doc.safeBoolean("allowComments") ?: true

            val videoId = doc.getString("videoId")?.ifBlank { doc.id } ?: doc.id
            val username = doc.getString("username")?.ifBlank { null }
                ?: doc.getString("uploaderUsername")?.ifBlank { null }
                ?: "creator"
            val userAvatar = doc.getString("userAvatar")
                ?: doc.getString("uploaderAvatar")
                ?: ""

            VideoPost(
                id = doc.id,
                videoId = videoId,
                videoUrl = videoUrl,
                thumbnailUrl = doc.getString("thumbnailUrl") ?: "",
                caption = doc.getString("caption") ?: "",
                userId = doc.getString("userId") ?: "",
                username = username,
                userAvatar = userAvatar,
                uploaderUsername = username,
                uploaderAvatar = userAvatar,
                likes = doc.safeLong("likes") ?: doc.safeLong("likesCount") ?: 0L,
                likesCount = doc.safeLong("likesCount") ?: doc.safeLong("likes") ?: 0L,
                views = doc.safeLong("views") ?: doc.safeLong("viewsCount") ?: 0L,
                viewsCount = doc.safeLong("viewsCount") ?: doc.safeLong("views") ?: 0L,
                savesCount = doc.safeLong("savesCount") ?: 0L,
                commentsCount = doc.safeLong("commentsCount") ?: 0L,
                repostsCount = doc.safeLong("repostsCount") ?: 0L,
                isPinned = doc.safeBoolean("pinned") ?: doc.safeBoolean("isPinned") ?: false,
                isPrivate = isPriv || privacy == "Only Me",
                privacy = privacy,
                allowComments = allowComments,
                isLikedByMe = false,
                isSavedByMe = false,
                soundName = doc.getString("soundName") ?: "",
                soundId = doc.getString("soundId") ?: "",
                boostExpiresAt = doc.safeLong("boostExpiresAt") ?: 0L,
                timestamp = doc.safeLong("timestamp") ?: System.currentTimeMillis()
            )
        } catch (e: Exception) {
            Log.e("RafaqatRepository", "Failed to parse document ${doc.id}", e)
            null
        }
    }

    fun observeUserVideos(uid: String): Flow<List<VideoPost>> = callbackFlow {
        val safeDb = dbOrNull
        if (uid.isBlank() || safeDb == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val query = safeDb.collection(RafaqatTokConfig.COLLECTION_VIDEOS)
            .whereEqualTo("userId", uid)

        val listener = try {
            query.addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("RafaqatRepository", "Error observing user videos", error)
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                if (snapshot == null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val videos = snapshot.documents.mapNotNull { doc ->
                    mapDocToVideoPost(doc)
                }.sortedByDescending { it.timestamp }
                trySend(videos)
            }
        } catch (t: Throwable) {
            Log.w("RafaqatRepository", "observeUserVideos init fallback", t)
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        awaitClose { runCatching { listener.remove() } }
    }

    fun observePublicVideosFeed(isAuthenticated: Boolean = isUserSignedIn): Flow<PublicFeedResult> = callbackFlow {
        val safeDb = dbOrNull
        if (safeDb == null) {
            trySend(
                PublicFeedResult(
                    videos = emptyList(),
                    isLoading = false,
                    isPermissionDenied = false,
                    errorMessage = "Cloud feed is reconnecting. Tap Retry shortly."
                )
            )
            close()
            return@callbackFlow
        }
        trySend(PublicFeedResult(isLoading = true))

        val stateLock = Any()
        var primaryVideos: List<VideoPost> = emptyList()
        var legacyVideos: List<VideoPost> = emptyList()
        var primarySettled = false
        var lastPermissionDenied = false
        var lastErrorMsg: String? = null

        fun emitMerged() {
            val result = synchronized(stateLock) {
                val merged = (primaryVideos + legacyVideos)
                    .distinctBy { it.id }
                    .filter { !it.isPrivate && it.privacy != "Only Me" && it.videoUrl.isNotBlank() }
                    .sortedByDescending { it.timestamp }
                if (merged.isNotEmpty()) {
                    PublicFeedResult(videos = merged, isLoading = false, isPermissionDenied = false, errorMessage = null)
                } else if (primarySettled) {
                    PublicFeedResult(
                        videos = emptyList(),
                        isLoading = false,
                        isPermissionDenied = lastPermissionDenied,
                        errorMessage = lastErrorMsg
                    )
                } else {
                    null
                }
            }
            if (result != null) {
                trySend(result)
            }
        }

        // Supplemental fallback when signed in so legacy docs ("private": false or missing "isPrivate") also appear
        if (isAuthenticated) {
            launch(Dispatchers.IO) {
                val found = mutableListOf<VideoPost>()
                try {
                    val legacySnap = safeDb.collection(RafaqatTokConfig.COLLECTION_VIDEOS)
                        .whereEqualTo("private", false)
                        .get()
                        .await()
                    found.addAll(legacySnap.documents.mapNotNull { doc -> mapDocToVideoPost(doc) })
                } catch (c: CancellationException) {
                    throw c
                } catch (_: Exception) {}

                if (found.isEmpty()) {
                    try {
                        val broadSnap = safeDb.collection(RafaqatTokConfig.COLLECTION_VIDEOS)
                            .limit(100)
                            .get()
                            .await()
                        found.addAll(broadSnap.documents.mapNotNull { doc -> mapDocToVideoPost(doc) })
                    } catch (c: CancellationException) {
                        throw c
                    } catch (_: Exception) {}
                }
                val filtered = found.filter { !it.isPrivate && it.privacy != "Only Me" }
                synchronized(stateLock) {
                    legacyVideos = filtered
                }
                emitMerged()
            }
        }

        val query = safeDb.collection(RafaqatTokConfig.COLLECTION_VIDEOS)
            .whereEqualTo("isPrivate", false)

        val listener = try {
            query.addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("RafaqatRepository", "Error observing all videos", error)
                    val isDenied = error.code == FirebaseFirestoreException.Code.PERMISSION_DENIED
                    val msg = if (isDenied) {
                        if (isAuthenticated) {
                            "Firestore rules blocked video feed access. Check Firebase Console rules or tap Retry."
                        } else {
                            "Sign in with Google to watch and upload clips."
                        }
                    } else {
                        error.localizedMessage ?: "Could not connect to feed."
                    }
                    synchronized(stateLock) {
                        primarySettled = true
                        lastPermissionDenied = isDenied
                        lastErrorMsg = msg
                    }
                    emitMerged()
                    return@addSnapshotListener
                }
                val parsedPrimary = if (snapshot == null || snapshot.isEmpty) {
                    emptyList()
                } else {
                    snapshot.documents.mapNotNull { doc ->
                        mapDocToVideoPost(doc)?.takeIf { !it.isPrivate }
                    }
                }
                synchronized(stateLock) {
                    primarySettled = true
                    lastPermissionDenied = false
                    lastErrorMsg = null
                    primaryVideos = parsedPrimary
                }
                emitMerged()
            }
        } catch (t: Throwable) {
            Log.w("RafaqatRepository", "observePublicVideosFeed init fallback", t)
            trySend(PublicFeedResult(videos = emptyList(), isLoading = false, errorMessage = "Could not connect to feed."))
            close()
            return@callbackFlow
        }
        awaitClose { runCatching { listener.remove() } }
    }

    fun observeAllVideos(): Flow<List<VideoPost>> = kotlinx.coroutines.flow.flow {
        observePublicVideosFeed(isUserSignedIn).collect { state ->
            if (!state.isLoading) {
                emit(state.videos)
            }
        }
    }

    suspend fun fetchVideoById(videoId: String): VideoPost? = withContext(Dispatchers.IO) {
        if (videoId.isBlank()) return@withContext null
        try {
            val doc = db.collection(RafaqatTokConfig.COLLECTION_VIDEOS).document(videoId).get().await()
            if (doc.exists()) {
                mapDocToVideoPost(doc)
            } else {
                val snap = db.collection(RafaqatTokConfig.COLLECTION_VIDEOS)
                    .whereEqualTo("videoId", videoId)
                    .limit(1)
                    .get()
                    .await()
                if (!snap.isEmpty) {
                    mapDocToVideoPost(snap.documents.first())
                } else {
                    null
                }
            }
        } catch (e: Exception) {
            Log.e("RafaqatRepository", "fetchVideoById error", e)
            null
        }
    }

    suspend fun signInWithGoogleCredential(
        authCredential: AuthCredential,
        deviceId: String = ""
    ): Result<RafaqatUser> = withContext(Dispatchers.IO) {
        try {
            val authResult = auth.signInWithCredential(authCredential).await()
            val firebaseUser = authResult.user ?: return@withContext Result.failure(Exception("Authentication failed"))
            Result.success(upsertSignedInUserDoc(firebaseUser, deviceId))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("RafaqatRepository", "Google sign in error", e)
            Result.failure(e)
        }
    }

    suspend fun syncSignedInFirebaseUser(
        deviceId: String = ""
    ): Result<RafaqatUser> = withContext(Dispatchers.IO) {
        try {
            val firebaseUser = auth.currentUser
                ?: return@withContext Result.failure(Exception("No active signed-in Google account."))
            Result.success(upsertSignedInUserDoc(firebaseUser, deviceId))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("RafaqatRepository", "OAuth session sync error", e)
            Result.failure(e)
        }
    }

    private suspend fun upsertSignedInUserDoc(
        firebaseUser: FirebaseUser,
        deviceId: String
    ): RafaqatUser {
        val uid = firebaseUser.uid
        val name = firebaseUser.displayName ?: "Creator"
        val email = firebaseUser.email ?: ""
        val photo = firebaseUser.photoUrl?.toString() ?: ""
        val generatedInviteCode = generateInviteCodeForUid(uid)

        val userRef = db.collection(RafaqatTokConfig.COLLECTION_USERS).document(uid)
        val doc = userRef.get().await()
        return if (!doc.exists()) {
            val generatedUsername = if (email.isNotBlank()) {
                email.substringBefore("@").replace(Regex("[^a-zA-Z0-9_]"), "_")
            } else {
                "user_${uid.take(6)}"
            }
            val newUser = RafaqatUser(
                uid = uid,
                name = name,
                displayName = name,
                username = generatedUsername,
                email = email,
                photoUrl = photo,
                avatarUrl = photo,
                googleAccountName = name,
                isGoogleLinked = true,
                inviteCode = generatedInviteCode,
                signupDeviceId = deviceId,
                bio = "New creator on Vibza ✨"
            )
            userRef.set(newUser).await()
            newUser
        } else {
            val updates = mutableMapOf<String, Any>(
                "isGoogleLinked" to true,
                "googleAccountName" to name
            )
            if (doc.getString("inviteCode").isNullOrBlank()) {
                updates["inviteCode"] = generatedInviteCode
            }
            if (deviceId.isNotBlank() && doc.getString("signupDeviceId").isNullOrBlank()) {
                updates["signupDeviceId"] = deviceId
            }
            if (email.isNotBlank() && doc.getString("email").isNullOrBlank()) {
                updates["email"] = email
            }
            if (photo.isNotBlank() && doc.getString("photoUrl").isNullOrBlank()) {
                updates["photoUrl"] = photo
            }
            if (photo.isNotBlank() && doc.getString("avatarUrl").isNullOrBlank()) {
                updates["avatarUrl"] = photo
            }
            userRef.set(updates, SetOptions.merge()).await()
            mapDocToRafaqatUser(doc)
                ?: RafaqatUser(
                    uid = uid,
                    name = name,
                    displayName = name,
                    email = email,
                    photoUrl = photo,
                    avatarUrl = photo,
                    inviteCode = generatedInviteCode,
                    signupDeviceId = deviceId
                )
        }
    }

    suspend fun syncCurrentUserFromServer(deviceId: String = ""): Result<Unit> = withContext(Dispatchers.IO) {
        val firebaseUser = auth.currentUser ?: return@withContext Result.failure(Exception("Not signed in"))
        safeRunCatching {
            val uid = firebaseUser.uid
            val userRef = db.collection(RafaqatTokConfig.COLLECTION_USERS).document(uid)
            val serverSnap = userRef.get(Source.SERVER).await()
            val email = firebaseUser.email ?: ""
            val name = firebaseUser.displayName ?: "Creator"
            val photo = firebaseUser.photoUrl?.toString() ?: ""
            val updates = mutableMapOf<String, Any>(
                "isGoogleLinked" to true,
                "googleAccountName" to name
            )
            if (serverSnap.getString("inviteCode").isNullOrBlank()) {
                updates["inviteCode"] = generateInviteCodeForUid(uid)
            }
            if (deviceId.isNotBlank() && serverSnap.getString("signupDeviceId").isNullOrBlank()) {
                updates["signupDeviceId"] = deviceId
            }
            if (email.isNotBlank() && serverSnap.getString("email").isNullOrBlank()) {
                updates["email"] = email
            }
            if (photo.isNotBlank() && serverSnap.getString("photoUrl").isNullOrBlank()) {
                updates["photoUrl"] = photo
            }
            if (photo.isNotBlank() && serverSnap.getString("avatarUrl").isNullOrBlank()) {
                updates["avatarUrl"] = photo
            }
            userRef.set(updates, SetOptions.merge()).await()
            Unit
        }
    }

    suspend fun logout(context: Context? = null) = withContext(Dispatchers.IO + NonCancellable) {
        if (context != null) {
            try {
                CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Throwable) {
                Log.w("RafaqatRepository", "Failed to clear credential state on logout", e)
            }
        }
        runCatching { authOrNull?.signOut() }
    }

    private tailrec fun findActivityContext(context: Context): Activity? = when (context) {
        is Activity -> context
        is ContextWrapper -> findActivityContext(context.baseContext)
        else -> null
    }

    private suspend fun reauthenticateWithGoogle(
        context: Context,
        firebaseUser: FirebaseUser
    ) {
        val webClientId = runCatching {
            context.getString(R.string.default_web_client_id).trim()
        }.getOrDefault("")
        val activity = withContext(Dispatchers.Main) { findActivityContext(context) }
        val activityOrContext = activity ?: context

        if (webClientId.isNotBlank()) {
            try {
                val credentialManager = CredentialManager.create(activityOrContext)
                val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = webClientId).build()
                val request = GetCredentialRequest.Builder()
                    .addCredentialOption(signInOption)
                    .build()
                val result = withContext(Dispatchers.Main) {
                    credentialManager.getCredential(activityOrContext, request)
                }
                val credential = result.credential
                if (credential is CustomCredential &&
                    credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                ) {
                    val googleIdToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                    val authCred = GoogleAuthProvider.getCredential(googleIdToken, null)
                    firebaseUser.reauthenticate(authCred).await()
                    return
                }
            } catch (c: CancellationException) {
                throw c
            } catch (t: Throwable) {
                Log.w("RafaqatRepository", "Credential Manager reauth failed; trying browser OAuth reauth", t)
            }
        }

        if (activity != null) {
            val provider = com.google.firebase.auth.OAuthProvider.newBuilder("google.com")
                .addCustomParameter("prompt", "select_account")
                .build()
            withContext(Dispatchers.Main) {
                firebaseUser.startActivityForReauthenticateWithProvider(activity, provider).await()
            }
            return
        }

        throw IllegalStateException("Could not verify your Google account. Please Log Out and Sign In again.")
    }

    suspend fun deleteOwnAccount(context: Context? = null): Result<Unit> = withContext(Dispatchers.IO) {
        val firebaseUser = auth.currentUser
            ?: return@withContext Result.failure(Exception("Not signed in"))
        val uid = firebaseUser.uid
        try {
            // Re-authenticate FIRST if last sign-in was over 4 minutes ago so user clips/profile are never wiped on auth failure
            val lastSignInMs = firebaseUser.metadata?.lastSignInTimestamp ?: 0L
            val needsFreshAuth = lastSignInMs <= 0L || (System.currentTimeMillis() - lastSignInMs) > 4 * 60_000L
            if (needsFreshAuth) {
                if (context == null) {
                    return@withContext Result.failure(
                        Exception("For security, please Log Out and Sign In again before deleting your account.")
                    )
                }
                reauthenticateWithGoogle(context, firebaseUser)
            }

            // 1. Delete user's uploaded videos
            val userVideosSnap = db.collection(RafaqatTokConfig.COLLECTION_VIDEOS)
                .whereEqualTo("userId", uid)
                .get()
                .await()
            for (doc in userVideosSnap.documents) {
                doc.reference.delete().await()
            }

            // 2. Clean up personal subcollections & user profile document
            val userDocRef = db.collection(RafaqatTokConfig.COLLECTION_USERS).document(uid)
            val subCollectionsToClean = listOf(
                RafaqatTokConfig.SUBCOLLECTION_DAILY_TASKS,
                RafaqatTokConfig.COLLECTION_PROFILE_VIEWS,
                RafaqatTokConfig.SUBCOLLECTION_NOTIFICATIONS
            )
            for (subName in subCollectionsToClean) {
                runCatching {
                    val subSnap = userDocRef.collection(subName).limit(100).get().await()
                    for (subDoc in subSnap.documents) {
                        subDoc.reference.delete().await()
                    }
                }
            }
            userDocRef.delete().await()

            // 3. Delete Firebase Authentication account (with automatic re-auth retry if clock skewed)
            try {
                firebaseUser.delete().await()
            } catch (recentErr: FirebaseAuthRecentLoginRequiredException) {
                if (context != null) {
                    reauthenticateWithGoogle(context, firebaseUser)
                    firebaseUser.delete().await()
                } else {
                    throw recentErr
                }
            }

            // 4. Clean local credential & saved account state
            withContext(NonCancellable) {
                if (context != null) {
                    runCatching { SavedAccountsStore.removeAccount(context, uid) }
                    runCatching {
                        CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
                    }
                }
                auth.signOut()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (_: GetCredentialCancellationException) {
            Result.failure(Exception("Account deletion cancelled. No data was deleted."))
        } catch (e: FirebaseAuthRecentLoginRequiredException) {
            Log.w("RafaqatRepository", "Account deletion requires recent sign-in", e)
            Result.failure(Exception("For security, please Log Out and Sign In again before deleting your account."))
        } catch (e: Exception) {
            Log.e("RafaqatRepository", "Delete account error", e)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(
        uid: String,
        displayName: String,
        username: String,
        bio: String,
        avatarUrl: String?,
        context: Context? = null
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (uid.isBlank()) return@withContext Result.failure(Exception("Not signed in"))
        safeRunCatching {
            val cleanUsername = username.trim().removePrefix("@").ifBlank { "creator" }
            val cleanDisplayName = displayName.trim().ifBlank { cleanUsername }
            val resolvedAvatarUrl = if (!avatarUrl.isNullOrBlank()) {
                val trimmed = avatarUrl.trim()
                if ((trimmed.startsWith("content://") || trimmed.startsWith("file://")) && context != null) {
                    val uploaded = uploadCoverImageToCloudinary(context, Uri.parse(trimmed))
                    if (uploaded.isBlank()) throw IllegalStateException("Could not upload profile photo. Check internet connection.")
                    uploaded
                } else {
                    trimmed
                }
            } else {
                null
            }
            val updates = mutableMapOf<String, Any>(
                "displayName" to cleanDisplayName,
                "name" to cleanDisplayName,
                "username" to cleanUsername,
                "bio" to bio.trim()
            )
            if (!resolvedAvatarUrl.isNullOrBlank()) {
                updates["avatarUrl"] = resolvedAvatarUrl
                updates["photoUrl"] = resolvedAvatarUrl
            }
            db.collection(RafaqatTokConfig.COLLECTION_USERS).document(uid)
                .set(updates, SetOptions.merge())
                .await()
            Unit
        }
    }

    fun observeProfileViews(uid: String): Flow<List<ProfileViewEvent>> = callbackFlow {
        val safeDb = dbOrNull
        if (uid.isBlank() || safeDb == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val query = safeDb.collection(RafaqatTokConfig.COLLECTION_USERS)
            .document(uid)
            .collection(RafaqatTokConfig.COLLECTION_PROFILE_VIEWS)
            .orderBy("viewedAtMillis", Query.Direction.DESCENDING)
            .limit(30)

        val listener = try {
            query.addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null || snapshot.isEmpty) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val views = snapshot.documents.mapNotNull { doc ->
                    try {
                        doc.toObject(ProfileViewEvent::class.java)?.copy(id = doc.id)
                    } catch (e: Exception) {
                        Log.w("RafaqatRepository", "Failed parsing profile view ${doc.id}", e)
                        null
                    }
                }
                trySend(views)
            }
        } catch (t: Throwable) {
            Log.w("RafaqatRepository", "observeProfileViews init fallback", t)
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        awaitClose { runCatching { listener.remove() } }
    }

    suspend fun uploadVideoToCloudinaryAndFirestore(
        context: Context,
        videoUri: Uri,
        caption: String,
        sound: SoundTrack,
        isPrivate: Boolean,
        allowComments: Boolean,
        privacy: String = if (isPrivate) "Only Me" else "Everyone",
        thumbnailUri: Uri? = null,
        saveToDevice: Boolean = false,
        onProgress: (Int) -> Unit
    ): Result<VideoUploadResult> = withContext(Dispatchers.IO) {
        val uid = currentUserId
        if (uid.isBlank()) return@withContext Result.failure(Exception("Please sign in with your Google account to post videos."))

        var tempFile: File? = null
        try {
            onProgress(5)
            tempFile = File(context.cacheDir, "upload_${System.currentTimeMillis()}.mp4")
            try {
                context.contentResolver.openInputStream(videoUri)?.use { input ->
                    FileOutputStream(tempFile).use { output ->
                        input.copyTo(output)
                    }
                } ?: return@withContext Result.failure(Exception("Unable to read selected video file."))
            } catch (sec: SecurityException) {
                return@withContext Result.failure(
                    Exception("Video file permission expired. Please select the video again.", sec)
                )
            }

            if (tempFile.length() <= 0L) {
                return@withContext Result.failure(Exception("Recorded or selected video file is empty."))
            }

            onProgress(20)

            val userRef = db.collection(RafaqatTokConfig.COLLECTION_USERS).document(uid)
            val userDoc = try { userRef.get().await() } catch (_: Exception) { null }
            val user = if (userDoc != null && userDoc.exists()) {
                mapDocToRafaqatUser(userDoc)
            } else {
                val firebaseUser = auth.currentUser
                val name = firebaseUser?.displayName ?: "Creator"
                val email = firebaseUser?.email ?: ""
                val photo = firebaseUser?.photoUrl?.toString() ?: ""
                val generatedUsername = if (email.isNotBlank()) email.substringBefore("@") else "creator"
                val newUser = RafaqatUser(
                    uid = uid,
                    name = name,
                    displayName = name,
                    username = generatedUsername,
                    email = email,
                    photoUrl = photo,
                    avatarUrl = photo,
                    googleAccountName = name,
                    isGoogleLinked = true
                )
                try {
                    userRef.set(newUser, SetOptions.merge()).await()
                } catch (e: Exception) {
                    Log.w("RafaqatRepository", "Could not seed user doc", e)
                }
                newUser
            }
            val username = user?.username?.ifBlank { user.displayName.ifBlank { "creator" } } ?: "creator"
            val userAvatar = user?.avatarUrl?.ifBlank { user?.photoUrl ?: "" } ?: ""

            val fileLength = tempFile.length()
            val reqBody = object : RequestBody() {
                override fun contentType() = "video/mp4".toMediaTypeOrNull()
                override fun contentLength() = fileLength
                override fun writeTo(sink: okio.BufferedSink) {
                    tempFile.inputStream().use { input ->
                        val buf = ByteArray(8192)
                        var read: Int
                        var totalWritten = 0L
                        while (input.read(buf).also { read = it } != -1) {
                            sink.write(buf, 0, read)
                            totalWritten += read
                            if (fileLength > 0) {
                                val pct = 20 + ((totalWritten.toDouble() / fileLength) * 60).toInt()
                                onProgress(pct.coerceIn(20, 80))
                            }
                        }
                    }
                }
            }

            val body = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("file", tempFile.name, reqBody)
                .addFormDataPart("upload_preset", RafaqatTokConfig.PRIMARY_CLOUDINARY_UPLOAD_PRESET)
                .build()

            var secureUrl = ""
            var lastError = "Cloudinary upload failed"

            for (cloudNode in RafaqatTokConfig.CLOUDINARY_STORAGE_NODES) {
                try {
                    val url = "https://api.cloudinary.com/v1_1/$cloudNode/video/upload"
                    val request = Request.Builder().url(url).post(body).build()
                    client.newCall(request).execute().use { response ->
                        if (response.isSuccessful) {
                            val responseBody = response.body?.string() ?: "{}"
                            val json = JSONObject(responseBody)
                            val returnedUrl = json.optString("secure_url")
                            if (returnedUrl.isNotBlank()) {
                                secureUrl = returnedUrl
                            }
                        } else {
                            lastError = "Upload to cloud $cloudNode failed (HTTP ${response.code})"
                        }
                    }
                    if (secureUrl.isNotBlank()) break
                } catch (e: Exception) {
                    lastError = "Node $cloudNode error: ${e.localizedMessage}"
                }
            }

            if (secureUrl.isBlank()) {
                return@withContext Result.failure(Exception(lastError))
            }

            val customThumbUrl = if (thumbnailUri != null) {
                uploadCoverImageToCloudinary(context, thumbnailUri)
            } else {
                ""
            }
            val thumbnailUrl = customThumbUrl.ifBlank {
                secureUrl.replace("/upload/", "/upload/so_0,w_400,h_700,c_fill/")
            }
            onProgress(85)

            if (saveToDevice) {
                saveVideoFileToGallery(context, tempFile)
            }

            val now = System.currentTimeMillis()
            val effectiveIsPrivate = isPrivate || privacy == "Only Me"
            val activeBoostExpiry = (user?.boostExpiresAt ?: 0L).takeIf { it > now && !effectiveIsPrivate } ?: 0L
            val videoId = db.collection(RafaqatTokConfig.COLLECTION_VIDEOS).document().id
            val resolvedSoundName = sound.title.ifBlank { "Original Sound - @$username" }
            val videoPost = VideoPost(
                id = videoId,
                videoId = videoId,
                videoUrl = secureUrl,
                thumbnailUrl = thumbnailUrl,
                caption = caption,
                userId = uid,
                username = username,
                userAvatar = userAvatar,
                uploaderUsername = username,
                uploaderAvatar = userAvatar,
                likes = 0L,
                likesCount = 0L,
                views = 0L,
                viewsCount = 0L,
                savesCount = 0L,
                commentsCount = 0L,
                repostsCount = 0L,
                isPinned = false,
                isPrivate = effectiveIsPrivate,
                privacy = privacy,
                allowComments = allowComments,
                soundId = sound.id,
                soundName = resolvedSoundName,
                boostExpiresAt = activeBoostExpiry,
                timestamp = now
            )

            val videoPayload = hashMapOf<String, Any>(
                "videoId" to videoId,
                "videoUrl" to secureUrl,
                "thumbnailUrl" to thumbnailUrl,
                "caption" to caption,
                "userId" to uid,
                "username" to username,
                "userAvatar" to userAvatar,
                "uploaderUsername" to username,
                "uploaderAvatar" to userAvatar,
                "likes" to 0L,
                "likesCount" to 0L,
                "views" to 0L,
                "viewsCount" to 0L,
                "savesCount" to 0L,
                "commentsCount" to 0L,
                "repostsCount" to 0L,
                "isPinned" to false,
                "isPrivate" to effectiveIsPrivate,
                "privacy" to privacy,
                "allowComments" to allowComments,
                "soundId" to sound.id,
                "soundName" to resolvedSoundName,
                "boostExpiresAt" to activeBoostExpiry,
                "timestamp" to now
            )

            db.collection(RafaqatTokConfig.COLLECTION_VIDEOS).document(videoId).set(videoPayload).await()
            try {
                db.collection(RafaqatTokConfig.COLLECTION_USERS).document(uid)
                    .set(mapOf("postsCount" to FieldValue.increment(1)), SetOptions.merge())
                    .await()
            } catch (e: Exception) {
                Log.w("RafaqatRepository", "Could not increment postsCount", e)
            }

            val isPublicUpload = !effectiveIsPrivate && privacy == "Everyone"
            val uploadOutcome = if (isPublicUpload) {
                verifyPendingReferralOnPublicUpload(uid, username, userAvatar)
                val (coinsEarned, dailyCount, capReached) = grantDailyUploadCoinReward(uid, videoId)
                VideoUploadResult(
                    post = videoPost,
                    coinsEarned = coinsEarned,
                    dailyUploadCount = dailyCount,
                    dailyRewardCapReached = capReached,
                    skippedNonPublic = false
                )
            } else {
                VideoUploadResult(
                    post = videoPost,
                    coinsEarned = 0L,
                    dailyUploadCount = 0,
                    dailyRewardCapReached = false,
                    skippedNonPublic = true
                )
            }

            onProgress(100)
            Result.success(uploadOutcome)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("RafaqatRepository", "Video upload error", e)
            Result.failure(e)
        } finally {
            try {
                tempFile?.delete()
            } catch (_: Exception) {}
        }
    }

    private fun uploadCoverImageToCloudinary(context: Context, imageUri: Uri): String {
        var coverTemp: File? = null
        return try {
            coverTemp = File(context.cacheDir, "cover_${System.currentTimeMillis()}.jpg")
            try {
                context.contentResolver.openInputStream(imageUri)?.use { input ->
                    FileOutputStream(coverTemp).use { output -> input.copyTo(output) }
                } ?: return ""
            } catch (_: SecurityException) {
                return ""
            }
            if (coverTemp.length() <= 0L) return ""

            val reqBody = okhttp3.RequestBody.create("image/jpeg".toMediaTypeOrNull(), coverTemp)
            val body = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("file", coverTemp.name, reqBody)
                .addFormDataPart("upload_preset", RafaqatTokConfig.PRIMARY_CLOUDINARY_UPLOAD_PRESET)
                .build()

            for (cloudNode in RafaqatTokConfig.CLOUDINARY_STORAGE_NODES) {
                try {
                    val url = "https://api.cloudinary.com/v1_1/$cloudNode/image/upload"
                    val request = Request.Builder().url(url).post(body).build()
                    client.newCall(request).execute().use { response ->
                        if (response.isSuccessful) {
                            val returnedUrl = JSONObject(response.body?.string() ?: "{}").optString("secure_url")
                            if (returnedUrl.isNotBlank()) return returnedUrl
                        }
                    }
                } catch (_: Exception) {}
            }
            ""
        } catch (_: Exception) {
            ""
        } finally {
            try { coverTemp?.delete() } catch (_: Exception) {}
        }
    }

    private fun saveVideoFileToGallery(context: Context, sourceFile: File) {
        try {
            val fileName = "Vibza_${System.currentTimeMillis()}.mp4"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                    put(MediaStore.Video.Media.RELATIVE_PATH, Environment.DIRECTORY_MOVIES + "/Vibza")
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val destUri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) ?: return
                resolver.openOutputStream(destUri)?.use { out ->
                    sourceFile.inputStream().use { input -> input.copyTo(out) }
                }
                values.clear()
                values.put(MediaStore.Video.Media.IS_PENDING, 0)
                resolver.update(destUri, values, null, null)
            } else {
                val outDir = File(
                    context.getExternalFilesDir(Environment.DIRECTORY_MOVIES) ?: context.cacheDir,
                    "Vibza"
                ).apply { if (!exists()) mkdirs() }
                sourceFile.copyTo(File(outDir, fileName), overwrite = true)
            }
        } catch (e: Exception) {
            Log.w("RafaqatRepository", "Could not save video to device gallery", e)
        }
    }

    suspend fun toggleLike(videoId: String): Result<Boolean> = withContext(Dispatchers.IO) {
        val uid = currentUserId
        if (uid.isBlank()) return@withContext Result.failure(Exception("Not authenticated"))
        safeRunCatching {
            val videoRef = db.collection(RafaqatTokConfig.COLLECTION_VIDEOS).document(videoId)
            val subLikeRef = videoRef.collection(RafaqatTokConfig.SUBCOLLECTION_LIKES).document(uid)

            val (nowLiked, videoOwnerUid) = db.runTransaction { transaction ->
                val videoSnap = transaction.get(videoRef)
                val subLikeSnap = transaction.get(subLikeRef)
                val currentlyLiked = subLikeSnap.exists()
                val ownerUid = videoSnap.getString("userId") ?: ""
                val currentLikes = (videoSnap.safeLong("likesCount")
                    ?: videoSnap.safeLong("likes")
                    ?: 0L).coerceAtLeast(0L)

                if (currentlyLiked) {
                    transaction.delete(subLikeRef)
                    val newCount = (currentLikes - 1L).coerceAtLeast(0L)
                    transaction.update(videoRef, mapOf("likesCount" to newCount, "likes" to newCount))
                    false to ownerUid
                } else {
                    val now = System.currentTimeMillis()
                    transaction.set(
                        subLikeRef,
                        mapOf("userId" to uid, "videoId" to videoId, "timestamp" to now)
                    )
                    val newCount = currentLikes + 1L
                    transaction.update(videoRef, mapOf("likesCount" to newCount, "likes" to newCount))
                    true to ownerUid
                }
            }.await()

            try {
                val topLikeRef = db.collection(RafaqatTokConfig.COLLECTION_LIKES).document("${videoId}_${uid}")
                if (nowLiked) {
                    topLikeRef.set(
                        mapOf("userId" to uid, "videoId" to videoId, "timestamp" to System.currentTimeMillis())
                    ).await()
                } else {
                    topLikeRef.delete().await()
                }
            } catch (e: Exception) {
                Log.w("RafaqatRepository", "Top-level likes sync skipped", e)
            }

            if (nowLiked && videoOwnerUid.isNotBlank() && videoOwnerUid != uid) {
                sendNotificationInternal(
                    targetUid = videoOwnerUid,
                    type = "like",
                    message = "liked your video",
                    videoId = videoId
                )
            }

            nowLiked
        }
    }

    fun observeUserLikedVideoIds(uid: String): Flow<Set<String>> = callbackFlow {
        val safeDb = dbOrNull
        if (uid.isBlank() || safeDb == null) {
            trySend(emptySet())
            close()
            return@callbackFlow
        }
        val query = safeDb.collection(RafaqatTokConfig.COLLECTION_LIKES)
            .whereEqualTo("userId", uid)
        val listener = try {
            query.addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w("RafaqatRepository", "observeUserLikedVideoIds error", error)
                    return@addSnapshotListener
                }
                val ids = snapshot?.documents?.mapNotNull { doc ->
                    doc.getString("videoId")?.ifBlank { null }
                }?.toSet() ?: emptySet()
                trySend(ids)
            }
        } catch (t: Throwable) {
            Log.w("RafaqatRepository", "observeUserLikedVideoIds init fallback", t)
            trySend(emptySet())
            close()
            return@callbackFlow
        }
        awaitClose { runCatching { listener.remove() } }
    }

    suspend fun fetchLikedVideoIdsForVideos(uid: String, videoIds: List<String>): Set<String> = withContext(Dispatchers.IO) {
        val safeDb = dbOrNull ?: return@withContext emptySet()
        if (uid.isBlank() || videoIds.isEmpty()) return@withContext emptySet()
        coroutineScope {
            videoIds.distinct().map { vid ->
                async {
                    try {
                        val doc = safeDb.collection(RafaqatTokConfig.COLLECTION_VIDEOS)
                            .document(vid)
                            .collection(RafaqatTokConfig.SUBCOLLECTION_LIKES)
                            .document(uid)
                            .get()
                            .await()
                        if (doc.exists()) vid else null
                    } catch (c: CancellationException) {
                        throw c
                    } catch (_: Exception) {
                        null
                    }
                }
            }.awaitAll().filterNotNull().toSet()
        }
    }

    suspend fun toggleSave(videoId: String): Result<Boolean> = withContext(Dispatchers.IO) {
        val uid = currentUserId
        if (uid.isBlank()) return@withContext Result.failure(Exception("Not authenticated"))
        safeRunCatching {
            val videoRef = db.collection(RafaqatTokConfig.COLLECTION_VIDEOS).document(videoId)
            val topSaveRef = db.collection(RafaqatTokConfig.COLLECTION_SAVES).document("${videoId}_${uid}")
            val subSaveRef = videoRef.collection(RafaqatTokConfig.SUBCOLLECTION_SAVES).document(uid)

            val nowSaved = db.runTransaction { transaction ->
                val videoSnap = transaction.get(videoRef)
                val topSaveSnap = transaction.get(topSaveRef)
                val subSaveSnap = transaction.get(subSaveRef)
                val currentlySaved = topSaveSnap.exists() || subSaveSnap.exists()
                val currentSaves = (videoSnap.safeLong("savesCount") ?: 0L).coerceAtLeast(0L)

                if (currentlySaved) {
                    transaction.delete(topSaveRef)
                    transaction.delete(subSaveRef)
                    if (videoSnap.exists()) {
                        transaction.update(videoRef, "savesCount", (currentSaves - 1L).coerceAtLeast(0L))
                    }
                    false
                } else {
                    val payload = mapOf(
                        "userId" to uid,
                        "videoId" to videoId,
                        "timestamp" to System.currentTimeMillis()
                    )
                    transaction.set(topSaveRef, payload)
                    transaction.set(subSaveRef, payload)
                    if (videoSnap.exists()) {
                        transaction.update(videoRef, "savesCount", currentSaves + 1L)
                    }
                    true
                }
            }.await()
            nowSaved
        }
    }

    fun observeUserSavedVideoIds(uid: String): Flow<Set<String>> = callbackFlow {
        val safeDb = dbOrNull
        if (uid.isBlank() || safeDb == null) {
            trySend(emptySet())
            close()
            return@callbackFlow
        }
        val query = safeDb.collection(RafaqatTokConfig.COLLECTION_SAVES)
            .whereEqualTo("userId", uid)
        val listener = try {
            query.addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w("RafaqatRepository", "observeUserSavedVideoIds error", error)
                    return@addSnapshotListener
                }
                val ids = snapshot?.documents?.mapNotNull { doc ->
                    doc.getString("videoId")?.ifBlank { null }
                }?.toSet() ?: emptySet()
                trySend(ids)
            }
        } catch (t: Throwable) {
            Log.w("RafaqatRepository", "observeUserSavedVideoIds init fallback", t)
            trySend(emptySet())
            close()
            return@callbackFlow
        }
        awaitClose { runCatching { listener.remove() } }
    }

    suspend fun followUser(targetUserId: String): Result<Boolean> = withContext(Dispatchers.IO) {
        val uid = currentUserId
        if (uid.isBlank() || targetUserId.isBlank() || uid == targetUserId) {
            return@withContext Result.failure(Exception("Invalid follow target"))
        }

        safeRunCatching {
            val myFollowingRef = db.collection(RafaqatTokConfig.COLLECTION_USERS)
                .document(uid)
                .collection(RafaqatTokConfig.SUBCOLLECTION_FOLLOWING)
                .document(targetUserId)
            val targetFollowerRef = db.collection(RafaqatTokConfig.COLLECTION_USERS)
                .document(targetUserId)
                .collection(RafaqatTokConfig.SUBCOLLECTION_FOLLOWERS)
                .document(uid)
            val myUserRef = db.collection(RafaqatTokConfig.COLLECTION_USERS).document(uid)
            val targetUserRef = db.collection(RafaqatTokConfig.COLLECTION_USERS).document(targetUserId)

            val nowFollowing = db.runTransaction { transaction ->
                val myFollowingSnap = transaction.get(myFollowingRef)
                val myUserSnap = transaction.get(myUserRef)
                val targetUserSnap = transaction.get(targetUserRef)

                val currentlyFollowing = myFollowingSnap.exists()
                val myFollowingCount = (myUserSnap.safeLong("followingCount") ?: 0L).coerceAtLeast(0L)
                val targetFollowersCount = (targetUserSnap.safeLong("followersCount") ?: 0L).coerceAtLeast(0L)

                if (currentlyFollowing) {
                    transaction.delete(myFollowingRef)
                    transaction.delete(targetFollowerRef)
                    if (myUserSnap.exists()) {
                        transaction.update(myUserRef, "followingCount", (myFollowingCount - 1L).coerceAtLeast(0L))
                    }
                    if (targetUserSnap.exists()) {
                        transaction.update(targetUserRef, "followersCount", (targetFollowersCount - 1L).coerceAtLeast(0L))
                    }
                    false
                } else {
                    val now = System.currentTimeMillis()
                    transaction.set(
                        myFollowingRef,
                        mapOf("userId" to targetUserId, "followerId" to uid, "timestamp" to now)
                    )
                    transaction.set(
                        targetFollowerRef,
                        mapOf("userId" to uid, "followerId" to uid, "targetUserId" to targetUserId, "timestamp" to now)
                    )
                    if (myUserSnap.exists()) {
                        transaction.update(myUserRef, "followingCount", myFollowingCount + 1L)
                    }
                    if (targetUserSnap.exists()) {
                        transaction.update(targetUserRef, "followersCount", targetFollowersCount + 1L)
                    }
                    true
                }
            }.await()

            try {
                val followDocRef = db.collection(RafaqatTokConfig.COLLECTION_FOLLOWS).document("${uid}_${targetUserId}")
                if (nowFollowing) {
                    followDocRef.set(
                        mapOf(
                            "followerId" to uid,
                            "followingId" to targetUserId,
                            "timestamp" to System.currentTimeMillis()
                        )
                    ).await()
                } else {
                    followDocRef.delete().await()
                }
            } catch (e: Exception) {
                Log.w("RafaqatRepository", "Top-level follows sync skipped", e)
            }

            if (nowFollowing) {
                sendNotificationInternal(
                    targetUid = targetUserId,
                    type = "follow",
                    message = "started following you"
                )
            }

            nowFollowing
        }
    }

    fun observeFollowingIds(uid: String): Flow<Set<String>> = callbackFlow {
        val safeDb = dbOrNull
        if (uid.isBlank() || safeDb == null) {
            trySend(emptySet())
            close()
            return@callbackFlow
        }
        val ref = safeDb.collection(RafaqatTokConfig.COLLECTION_USERS)
            .document(uid)
            .collection(RafaqatTokConfig.SUBCOLLECTION_FOLLOWING)
        val listener = try {
            ref.addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w("RafaqatRepository", "observeFollowingIds error", error)
                    return@addSnapshotListener
                }
                val ids = snapshot?.documents?.map { it.id }?.toSet() ?: emptySet()
                trySend(ids)
            }
        } catch (t: Throwable) {
            Log.w("RafaqatRepository", "observeFollowingIds init fallback", t)
            trySend(emptySet())
            close()
            return@callbackFlow
        }
        awaitClose { runCatching { listener.remove() } }
    }

    fun observeFollowerIds(uid: String): Flow<Set<String>> = callbackFlow {
        val safeDb = dbOrNull
        if (uid.isBlank() || safeDb == null) {
            trySend(emptySet())
            close()
            return@callbackFlow
        }
        val ref = safeDb.collection(RafaqatTokConfig.COLLECTION_USERS)
            .document(uid)
            .collection(RafaqatTokConfig.SUBCOLLECTION_FOLLOWERS)
        val listener = try {
            ref.addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w("RafaqatRepository", "observeFollowerIds error", error)
                    return@addSnapshotListener
                }
                val ids = snapshot?.documents?.map { it.id }?.toSet() ?: emptySet()
                trySend(ids)
            }
        } catch (t: Throwable) {
            Log.w("RafaqatRepository", "observeFollowerIds init fallback", t)
            trySend(emptySet())
            close()
            return@callbackFlow
        }
        awaitClose { runCatching { listener.remove() } }
    }

    fun observeAllUsers(): Flow<List<RafaqatUser>> = callbackFlow {
        val safeDb = dbOrNull
        if (safeDb == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val query = safeDb.collection(RafaqatTokConfig.COLLECTION_USERS).limit(100)
        val listener = try {
            query.addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val users = snapshot.documents.mapNotNull { doc ->
                    mapDocToRafaqatUser(doc)
                }
                trySend(users)
            }
        } catch (t: Throwable) {
            Log.w("RafaqatRepository", "observeAllUsers init fallback", t)
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        awaitClose { runCatching { listener.remove() } }
    }

    suspend fun refreshRegisteredUsers(): Result<Int> = withContext(Dispatchers.IO) {
        safeRunCatching {
            val snap = try {
                db.collection(RafaqatTokConfig.COLLECTION_USERS)
                    .limit(100)
                    .get(Source.SERVER)
                    .await()
            } catch (_: Exception) {
                db.collection(RafaqatTokConfig.COLLECTION_USERS)
                    .limit(100)
                    .get()
                    .await()
            }
            snap.documents.size
        }
    }

    suspend fun fetchSocialListUsers(uid: String, isFollowingList: Boolean): List<RafaqatUser> = withContext(Dispatchers.IO) {
        if (uid.isBlank()) return@withContext emptyList()
        try {
            val subcollection = if (isFollowingList) {
                RafaqatTokConfig.SUBCOLLECTION_FOLLOWING
            } else {
                RafaqatTokConfig.SUBCOLLECTION_FOLLOWERS
            }
            val snap = db.collection(RafaqatTokConfig.COLLECTION_USERS)
                .document(uid)
                .collection(subcollection)
                .limit(50)
                .get()
                .await()
            val targetIds = snap.documents.map { it.id }
            fetchUsersByIds(targetIds)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("RafaqatRepository", "fetchSocialListUsers error", e)
            emptyList()
        }
    }

    suspend fun fetchPublicInteractionVideos(targetUid: String, topLevelCollection: String): List<VideoPost> = withContext(Dispatchers.IO) {
        if (targetUid.isBlank() || topLevelCollection.isBlank()) return@withContext emptyList()
        try {
            val snap = db.collection(topLevelCollection)
                .whereEqualTo("userId", targetUid)
                .limit(30)
                .get()
                .await()
            val videoIds = snap.documents.mapNotNull { doc ->
                doc.getString("videoId")?.ifBlank { null }
            }.distinct()
            if (videoIds.isEmpty()) return@withContext emptyList()
            coroutineScope {
                videoIds.map { vid ->
                    async {
                        try {
                            val vDoc = db.collection(RafaqatTokConfig.COLLECTION_VIDEOS).document(vid).get().await()
                            if (vDoc.exists()) {
                                mapDocToVideoPost(vDoc)?.takeIf { !it.isPrivate && it.privacy == "Everyone" }
                            } else {
                                null
                            }
                        } catch (_: Exception) {
                            null
                        }
                    }
                }.awaitAll().filterNotNull().sortedByDescending { it.timestamp }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("RafaqatRepository", "fetchPublicInteractionVideos($topLevelCollection) skipped", e)
            emptyList()
        }
    }

    suspend fun recordVideoView(videoId: String) = withContext(Dispatchers.IO) {
        val uid = currentUserId
        if (uid.isBlank() || videoId.isBlank()) return@withContext
        val videoRef = db.collection(RafaqatTokConfig.COLLECTION_VIDEOS).document(videoId)
        val subViewRef = videoRef.collection(RafaqatTokConfig.SUBCOLLECTION_VIEWS).document(uid)
        val topViewRef = db.collection(RafaqatTokConfig.COLLECTION_VIEWS).document("${videoId}_${uid}")

        try {
            val recorded = db.runTransaction { transaction ->
                val videoSnap = transaction.get(videoRef)
                val subViewSnap = transaction.get(subViewRef)
                val ownerUid = videoSnap.getString("userId") ?: ""
                // Prevent self-view farming and duplicate views from the same account
                if (ownerUid == uid || subViewSnap.exists() || !videoSnap.exists()) {
                    return@runTransaction false
                }
                val currentViews = (videoSnap.safeLong("viewsCount")
                    ?: videoSnap.safeLong("views")
                    ?: 0L).coerceAtLeast(0L)
                val now = System.currentTimeMillis()
                transaction.set(
                    subViewRef,
                    mapOf("userId" to uid, "videoId" to videoId, "timestamp" to now)
                )
                val nextViews = currentViews + 1L
                transaction.update(videoRef, mapOf("viewsCount" to nextViews, "views" to nextViews))
                true
            }.await()

            if (recorded) {
                try {
                    topViewRef.set(
                        mapOf("userId" to uid, "videoId" to videoId, "timestamp" to System.currentTimeMillis())
                    ).await()
                } catch (e: Exception) {
                    Log.w("RafaqatRepository", "Top-level views sync skipped", e)
                }
            }
        } catch (e: Exception) {
            Log.e("RafaqatRepository", "recordVideoView error", e)
        }
    }

    fun observeVideoComments(videoId: String): Flow<List<VideoComment>> = callbackFlow {
        val safeDb = dbOrNull
        if (videoId.isBlank() || safeDb == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val query = safeDb.collection(RafaqatTokConfig.COLLECTION_VIDEOS)
            .document(videoId)
            .collection(RafaqatTokConfig.SUBCOLLECTION_COMMENTS)
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .limit(100)
        val listener = try {
            query.addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val comments = snapshot.documents.mapNotNull { doc ->
                    try {
                        doc.toObject(VideoComment::class.java)?.copy(id = doc.id)
                    } catch (e: Exception) {
                        Log.w("RafaqatRepository", "Failed parsing comment ${doc.id}", e)
                        null
                    }
                }
                trySend(comments)
            }
        } catch (t: Throwable) {
            Log.w("RafaqatRepository", "observeVideoComments init fallback", t)
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        awaitClose { runCatching { listener.remove() } }
    }

    suspend fun addVideoComment(videoId: String, text: String, user: RafaqatUser): Result<Unit> = withContext(Dispatchers.IO) {
        val uid = currentUserId
        if (uid.isBlank()) return@withContext Result.failure(Exception("Not authenticated"))
        val cleanText = text.trim()
        if (cleanText.isBlank()) return@withContext Result.failure(Exception("Empty comment"))
        if (isContentAbusive(cleanText)) {
            return@withContext Result.failure(Exception("Comment violates Community Guidelines"))
        }
        safeRunCatching {
            val videoRef = db.collection(RafaqatTokConfig.COLLECTION_VIDEOS).document(videoId)
            val videoSnap = videoRef.get().await()
            val ownerUid = videoSnap.getString("userId") ?: ""
            val allowComments = videoSnap.safeBoolean("allowComments") ?: true
            if (!allowComments) {
                throw IllegalStateException("Comments are turned off for this video.")
            }

            if (ownerUid.isNotBlank() && ownerUid != uid) {
                val ownerDoc = db.collection(RafaqatTokConfig.COLLECTION_USERS).document(ownerUid).get().await()
                val ownerPrivacyMap = ownerDoc.get("privacySettings") as? Map<*, *>
                val ownerBlocked = (ownerPrivacyMap?.get("blockedUserIds") as? List<*>)
                    ?.filterIsInstance<String>() ?: emptyList()
                if (ownerBlocked.contains(uid) || user.privacySettings.blockedUserIds.contains(ownerUid)) {
                    throw IllegalStateException("You cannot comment on this creator's video.")
                }

                val commentsPrivacy = ownerPrivacyMap?.get("commentsPrivacy") as? String ?: "Everyone"
                if (commentsPrivacy == "Followers" || commentsPrivacy == "Friends") {
                    val isFollowingOwner = db.collection(RafaqatTokConfig.COLLECTION_USERS)
                        .document(ownerUid)
                        .collection(RafaqatTokConfig.SUBCOLLECTION_FOLLOWERS)
                        .document(uid)
                        .get()
                        .await()
                        .exists()
                    if (!isFollowingOwner) {
                        throw IllegalStateException("Only followers can comment on this creator's videos.")
                    }
                    if (commentsPrivacy == "Friends") {
                        val ownerFollowsMe = db.collection(RafaqatTokConfig.COLLECTION_USERS)
                            .document(uid)
                            .collection(RafaqatTokConfig.SUBCOLLECTION_FOLLOWERS)
                            .document(ownerUid)
                            .get()
                            .await()
                            .exists()
                        if (!ownerFollowsMe) {
                            throw IllegalStateException("Only mutual friends can comment on this creator's videos.")
                        }
                    }
                }
            }

            val commentRef = videoRef.collection(RafaqatTokConfig.SUBCOLLECTION_COMMENTS).document()
            val payload = mapOf(
                "videoId" to videoId,
                "userId" to uid,
                "username" to user.username.ifBlank { user.displayName.ifBlank { "creator" } },
                "userAvatar" to user.avatarUrl.ifBlank { user.photoUrl },
                "text" to cleanText,
                "timestamp" to System.currentTimeMillis()
            )
            commentRef.set(payload).await()
            try {
                videoRef.update("commentsCount", FieldValue.increment(1)).await()
            } catch (e: Exception) {
                Log.w("RafaqatRepository", "Could not increment commentsCount", e)
            }
            if (ownerUid.isNotBlank() && ownerUid != uid) {
                sendNotificationInternal(
                    targetUid = ownerUid,
                    type = "comment",
                    message = "commented: \"${cleanText.take(60)}\"",
                    videoId = videoId
                )
            }
            Unit
        }
    }

    @Volatile var remoteBlockedWords: List<String> = emptyList()
    @Volatile var remoteFilterEnabled: Boolean = true

    fun observeRemoteConfig(): Flow<RemoteAppConfig> = callbackFlow {
        val safeDb = dbOrNull
        if (safeDb == null) {
            trySend(RemoteAppConfig())
            close()
            return@callbackFlow
        }
        val ref = safeDb.collection(RafaqatTokConfig.COLLECTION_APP_CONFIG).document(RafaqatTokConfig.DOC_MASTER_REMOTE_CONFIG)
        val listener = try {
            ref.addSnapshotListener { snap, error ->
                if (error != null) { Log.e("RafaqatRepository", "observeRemoteConfig error", error); return@addSnapshotListener }
                val cfg = try {
                    if (snap != null && snap.exists()) RemoteAppConfig(
                        maintenanceMode = snap.safeBoolean("maintenanceMode") ?: false,
                        maintenanceMessage = snap.safeString("maintenanceMessage"),
                        disableLiveStreaming = snap.safeBoolean("disableLiveStreaming") ?: false,
                        disableVideoUploads = snap.safeBoolean("disableVideoUploads") ?: false,
                        disableRechargeAndWithdraw = snap.safeBoolean("disableRechargeAndWithdraw") ?: false,
                        emergencyLockdown = snap.safeBoolean("emergencyLockdown") ?: false,
                        latestVersionCode = (snap.safeLong("latestVersionCode") ?: 0L).coerceAtLeast(0L),
                        latestVersionName = snap.safeString("latestVersionName"),
                        updateUrl = snap.safeString("updateUrl"),
                        updateMessage = snap.safeString("updateMessage"),
                        forceUpdate = snap.safeBoolean("forceUpdate") ?: false
                    ) else RemoteAppConfig()
                } catch (e: Exception) {
                    Log.w("RafaqatRepository", "observeRemoteConfig parse fallback", e)
                    RemoteAppConfig()
                }
                trySend(cfg)
            }
        } catch (t: Throwable) {
            Log.w("RafaqatRepository", "observeRemoteConfig init fallback", t)
            trySend(RemoteAppConfig())
            close()
            return@callbackFlow
        }
        awaitClose { runCatching { listener.remove() } }
    }

    private fun isDemoPlaceholderAdText(text: String?): Boolean {
        val normalized = text?.trim()?.lowercase(Locale.US).orEmpty()
        if (normalized.isEmpty()) return true
        return normalized.contains("sponsored promotion") ||
            normalized.contains("promote your brand") ||
            normalized.contains("add real ad link") ||
            normalized.contains("via firebase") ||
            normalized.contains("real ad slot active") ||
            normalized.contains("sponsored partner") ||
            normalized == "vibza partner" ||
            normalized == "open link"
    }

    fun observeBadWordsConfig(): Flow<Pair<Boolean, List<String>>> = callbackFlow {
        val safeDb = dbOrNull
        if (safeDb == null) {
            trySend(Pair(true, emptyList()))
            close()
            return@callbackFlow
        }
        val ref = safeDb.collection(RafaqatTokConfig.COLLECTION_APP_CONFIG).document(RafaqatTokConfig.DOC_BAD_WORDS_FILTER)
        val listener = try {
            ref.addSnapshotListener { snap, error ->
                if (error != null) { Log.e("RafaqatRepository", "observeBadWordsConfig error", error); return@addSnapshotListener }
                val parsed = try {
                    val enabled = snap?.safeBoolean("filterEnabled") ?: true
                    val words = (snap?.get("blockedWords") as? List<*>)?.mapNotNull { it?.toString()?.trim() }?.filter { it.isNotEmpty() } ?: emptyList()
                    Pair(enabled, words)
                } catch (e: Exception) {
                    Log.w("RafaqatRepository", "observeBadWordsConfig parse fallback", e)
                    Pair(true, emptyList())
                }
                trySend(parsed)
            }
        } catch (t: Throwable) {
            Log.w("RafaqatRepository", "observeBadWordsConfig init fallback", t)
            trySend(Pair(true, emptyList()))
            close()
            return@callbackFlow
        }
        awaitClose { runCatching { listener.remove() } }
    }

    fun observeAdsConfig(isAuthenticated: Boolean = true): Flow<AdsConfig> {
        val docFlow = callbackFlow {
            val safeDb = dbOrNull
            if (safeDb == null) {
                trySend(AdsConfig())
                close()
                return@callbackFlow
            }
            val ref = safeDb.collection(RafaqatTokConfig.COLLECTION_APP_CONFIG).document(RafaqatTokConfig.DOC_ADS_CONFIG)
            val listener = try {
                ref.addSnapshotListener { snap, error ->
                    if (error != null) {
                        Log.w("RafaqatRepository", "observeAdsConfig doc fallback", error)
                        trySend(AdsConfig())
                        return@addSnapshotListener
                    }
                    val cfg = try {
                        if (snap != null && snap.exists()) {
                            val creatorShare = (snap.safeLong("creatorSharePercent")
                                ?: RafaqatTokConfig.MONETIZE_CREATOR_SHARE_PERCENT.toLong())
                                .toInt()
                                .coerceIn(10, 90)
                            val adminShare = 100 - creatorShare
                            val rawTitle = snap.safeString("defaultTitle")
                            val rawSubtitle = snap.safeString("defaultSubtitle")
                            val rawCta = snap.safeString("defaultCtaText")
                            AdsConfig(
                                isEnabled = snap.safeBoolean("isEnabled") ?: true,
                                feedAdInterval = (snap.safeLong("feedAdInterval") ?: 5L).toInt().coerceIn(1, 50),
                                followAdInterval = (snap.safeLong("followAdInterval") ?: 5L).toInt().coerceIn(1, 50),
                                optionAdInterval = (snap.safeLong("optionAdInterval") ?: 5L).toInt().coerceIn(1, 50),
                                defaultTitle = if (isDemoPlaceholderAdText(rawTitle)) "" else rawTitle,
                                defaultSubtitle = if (isDemoPlaceholderAdText(rawSubtitle)) "" else rawSubtitle,
                                defaultBadge = snap.safeString("defaultBadge").ifBlank { "Ad" },
                                defaultCtaText = if (isDemoPlaceholderAdText(rawCta)) "Visit" else rawCta,
                                defaultClickUrl = snap.safeString("defaultClickUrl"),
                                defaultImageUrl = snap.safeString("defaultImageUrl"),
                                defaultVideoUrl = snap.safeString("defaultVideoUrl"),
                                creatorSharePercent = creatorShare,
                                adminSharePercent = adminShare,
                                adRatePer1000AdsPkr = (snap.safeLong("adRatePer1000AdsPkr") ?: 0L).coerceAtLeast(0L)
                            )
                        } else {
                            AdsConfig()
                        }
                    } catch (e: Exception) {
                        Log.w("RafaqatRepository", "observeAdsConfig parse fallback", e)
                        AdsConfig()
                    }
                    trySend(cfg)
                }
            } catch (t: Throwable) {
                Log.w("RafaqatRepository", "observeAdsConfig init fallback", t)
                trySend(AdsConfig())
                close()
                return@callbackFlow
            }
            awaitClose { runCatching { listener.remove() } }
        }

        val itemsFlow: Flow<List<SponsoredAdItem>> = if (!isAuthenticated) {
            kotlinx.coroutines.flow.flowOf(emptyList())
        } else {
            callbackFlow {
                val safeDb = dbOrNull
                if (safeDb == null) {
                    trySend(emptyList())
                    close()
                    return@callbackFlow
                }
                val ref = safeDb.collection(RafaqatTokConfig.COLLECTION_SPONSORED_ADS)
                val listener = try {
                    ref.addSnapshotListener { snap, error ->
                        if (error != null || snap == null) {
                            trySend(emptyList())
                            return@addSnapshotListener
                        }
                        val list = snap.documents.mapNotNull { doc ->
                            try {
                                doc.toObject(SponsoredAdItem::class.java)?.copy(id = doc.id)
                            } catch (_: Exception) {
                                null
                            }
                        }.filter { item ->
                            item.active &&
                                (item.clickUrl.startsWith("http://", ignoreCase = true) ||
                                    item.clickUrl.startsWith("https://", ignoreCase = true)) &&
                                !isDemoPlaceholderAdText(item.title) &&
                                !isDemoPlaceholderAdText(item.subtitle)
                        }.sortedByDescending { it.priority }
                        trySend(list)
                    }
                } catch (t: Throwable) {
                    Log.w("RafaqatRepository", "observeSponsoredAds init fallback", t)
                    trySend(emptyList())
                    close()
                    return@callbackFlow
                }
                awaitClose { runCatching { listener.remove() } }
            }
        }

        return combine(docFlow, itemsFlow) { cfg, items ->
            cfg.copy(sponsoredAds = items)
        }
    }

    fun detectAbusiveContent(text: String): Pair<Boolean, String> {
        val abusiveKeywords = mapOf(
            "hate" to "Hate Speech",
            "kill" to "Violent Threat",
            "suicide" to "Self-Harm",
            "fraud" to "Scam & Fraud",
            "gali" to "Profanity",
            "bhosd" to "Vulgarity",
            "madarchod" to "Severe Abuse",
            "choot" to "Explicit Language",
            "haram" to "Religious Disrespect",
            "kutt" to "Harassment",
            "kamina" to "Harassment"
        )
        for ((word, category) in abusiveKeywords) {
            val pattern = Pattern.compile("\\b$word\\b", Pattern.CASE_INSENSITIVE)
            if (pattern.matcher(text).find()) {
                return Pair(true, category)
            }
        }
        if (remoteFilterEnabled) {
            for (word in remoteBlockedWords) {
                val pattern = Pattern.compile("\\b" + Pattern.quote(word) + "\\b", Pattern.CASE_INSENSITIVE)
                if (pattern.matcher(text).find()) return Pair(true, "Community Guidelines")
            }
        }
        return Pair(false, "")
    }

    fun isContentAbusive(text: String): Boolean = detectAbusiveContent(text).first

    fun observeVideoTemplates(): Flow<List<VideoTemplate>> = callbackFlow {
        val safeDb = dbOrNull
        if (safeDb == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val query = safeDb.collection(RafaqatTokConfig.COLLECTION_VIDEO_TEMPLATES)
            .orderBy("timestamp", Query.Direction.DESCENDING)

        val listener = try {
            query.addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val templates = snapshot.documents.mapNotNull { doc ->
                    try {
                        doc.toObject(VideoTemplate::class.java)?.copy(id = doc.id)
                    } catch (e: Exception) {
                        Log.w("RafaqatRepository", "Failed parsing template ${doc.id}", e)
                        null
                    }
                }
                trySend(templates)
            }
        } catch (t: Throwable) {
            Log.w("RafaqatRepository", "observeVideoTemplates init fallback", t)
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        awaitClose { runCatching { listener.remove() } }
    }

    suspend fun uploadVideoTemplate(
        title: String,
        description: String,
        thumbnailUrl: String,
        videoUrl: String,
        soundName: String,
        clipsCount: Int,
        creatorUsername: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        safeRunCatching {
            val payload = mapOf(
                "title" to title,
                "description" to description,
                "thumbnailUrl" to thumbnailUrl,
                "videoUrl" to videoUrl,
                "soundName" to soundName,
                "clipsCount" to clipsCount,
                "usageCount" to 0L,
                "creatorUsername" to creatorUsername,
                "timestamp" to System.currentTimeMillis()
            )
            db.collection(RafaqatTokConfig.COLLECTION_VIDEO_TEMPLATES).add(payload).await()
            Unit
        }
    }

    // ----------------------------------------------------
    // User Privacy & Blocked Accounts Management
    // ----------------------------------------------------
    suspend fun updatePrivacySettings(settings: UserPrivacySettings): Result<Unit> = withContext(Dispatchers.IO) {
        val uid = currentUserId
        if (uid.isBlank()) return@withContext Result.failure(Exception("Not authenticated"))
        safeRunCatching {
            val settingsMap = mapOf(
                "likesPrivacy" to settings.likesPrivacy,
                "commentsPrivacy" to settings.commentsPrivacy,
                "followingListPrivacy" to settings.followingListPrivacy,
                "followersListPrivacy" to settings.followersListPrivacy,
                "isPrivateAccount" to settings.isPrivateAccount,
                "defaultVideoPrivacy" to settings.defaultVideoPrivacy,
                "savedVideosPrivacy" to settings.savedVideosPrivacy,
                "activityStatus" to settings.activityStatus,
                "directMessagesPrivacy" to settings.directMessagesPrivacy,
                "blockedUserIds" to settings.blockedUserIds
            )
            db.collection(RafaqatTokConfig.COLLECTION_USERS)
                .document(uid)
                .set(
                    mapOf(
                        "privacySettings" to settingsMap,
                        "lastActiveAt" to if (settings.activityStatus) System.currentTimeMillis() else 0L
                    ),
                    SetOptions.merge()
                )
                .await()
            Unit
        }
    }

    suspend fun updateActivityHeartbeat(enabled: Boolean) = withContext(Dispatchers.IO) {
        val uid = currentUserId
        if (uid.isBlank()) return@withContext
        try {
            db.collection(RafaqatTokConfig.COLLECTION_USERS)
                .document(uid)
                .set(
                    mapOf("lastActiveAt" to if (enabled) System.currentTimeMillis() else 0L),
                    SetOptions.merge()
                )
                .await()
        } catch (_: Exception) {}
    }

    suspend fun blockUser(targetUid: String): Result<Unit> = withContext(Dispatchers.IO) {
        val uid = currentUserId
        if (uid.isBlank() || targetUid.isBlank() || uid == targetUid) {
            return@withContext Result.failure(Exception("Invalid block operation"))
        }
        safeRunCatching {
            val userRef = db.collection(RafaqatTokConfig.COLLECTION_USERS).document(uid)
            db.runTransaction { transaction ->
                val snapshot = transaction.get(userRef)
                val privacyMap = snapshot.get("privacySettings") as? Map<*, *>
                val currentBlocked = (privacyMap?.get("blockedUserIds") as? List<*>)
                    ?.filterIsInstance<String>()?.toMutableList() ?: mutableListOf()
                if (!currentBlocked.contains(targetUid)) {
                    currentBlocked.add(targetUid)
                    transaction.set(
                        userRef,
                        mapOf("privacySettings" to mapOf("blockedUserIds" to currentBlocked)),
                        SetOptions.merge()
                    )
                }
            }.await()
            Unit
        }
    }

    suspend fun unblockUser(targetUid: String): Result<Unit> = withContext(Dispatchers.IO) {
        val uid = currentUserId
        if (uid.isBlank() || targetUid.isBlank()) {
            return@withContext Result.failure(Exception("Invalid unblock operation"))
        }
        safeRunCatching {
            val userRef = db.collection(RafaqatTokConfig.COLLECTION_USERS).document(uid)
            db.runTransaction { transaction ->
                val snapshot = transaction.get(userRef)
                val privacyMap = snapshot.get("privacySettings") as? Map<*, *>
                val currentBlocked = (privacyMap?.get("blockedUserIds") as? List<*>)
                    ?.filterIsInstance<String>()?.toMutableList() ?: mutableListOf()
                if (currentBlocked.remove(targetUid)) {
                    transaction.set(
                        userRef,
                        mapOf("privacySettings" to mapOf("blockedUserIds" to currentBlocked)),
                        SetOptions.merge()
                    )
                }
            }.await()
            Unit
        }
    }

    suspend fun fetchUsersByIds(uids: List<String>): List<RafaqatUser> = withContext(Dispatchers.IO) {
        if (uids.isEmpty()) return@withContext emptyList()
        coroutineScope {
            uids.distinct().take(50).map { uid ->
                async {
                    try {
                        val doc = db.collection(RafaqatTokConfig.COLLECTION_USERS).document(uid).get().await()
                        if (doc.exists()) {
                            mapDocToRafaqatUser(doc) ?: RafaqatUser(uid = doc.id)
                        } else {
                            null
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.e("RafaqatRepository", "Failed to fetch user $uid", e)
                        null
                    }
                }
            }.awaitAll().filterNotNull()
        }
    }

    // ----------------------------------------------------
    // Notifications, Profile Views, Reposts, Moderation & Chats
    // ----------------------------------------------------
    private suspend fun sendNotificationInternal(
        targetUid: String,
        type: String,
        message: String,
        videoId: String = ""
    ) {
        val uid = currentUserId
        if (uid.isBlank() || targetUid.isBlank() || uid == targetUid) return
        try {
            val senderDoc = db.collection(RafaqatTokConfig.COLLECTION_USERS).document(uid).get().await()
            val senderName = senderDoc.getString("username")?.ifBlank { null }
                ?: senderDoc.getString("displayName")?.ifBlank { null }
                ?: auth.currentUser?.displayName
                ?: "creator"
            val senderAvatar = senderDoc.getString("avatarUrl")?.ifBlank { null }
                ?: senderDoc.getString("photoUrl")
                ?: auth.currentUser?.photoUrl?.toString()
                ?: ""

            val payload = mapOf(
                "type" to type,
                "fromUid" to uid,
                "fromUsername" to senderName,
                "fromAvatar" to senderAvatar,
                "videoId" to videoId,
                "message" to message,
                "read" to false,
                "timestamp" to System.currentTimeMillis()
            )
            db.collection(RafaqatTokConfig.COLLECTION_USERS)
                .document(targetUid)
                .collection(RafaqatTokConfig.SUBCOLLECTION_NOTIFICATIONS)
                .add(payload)
                .await()
        } catch (e: Exception) {
            Log.w("RafaqatRepository", "Failed to send notification", e)
        }
    }

    fun observeNotifications(uid: String): Flow<List<NotificationEvent>> = callbackFlow {
        val safeDb = dbOrNull
        if (uid.isBlank() || safeDb == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val query = safeDb.collection(RafaqatTokConfig.COLLECTION_USERS)
            .document(uid)
            .collection(RafaqatTokConfig.SUBCOLLECTION_NOTIFICATIONS)
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .limit(60)
        val listener = try {
            query.addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snapshot.documents.mapNotNull { doc ->
                    try {
                        doc.toObject(NotificationEvent::class.java)?.copy(id = doc.id)
                    } catch (_: Exception) {
                        null
                    }
                }
                trySend(list)
            }
        } catch (t: Throwable) {
            Log.w("RafaqatRepository", "observeNotifications init fallback", t)
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        awaitClose { runCatching { listener.remove() } }
    }

    suspend fun markNotificationsRead(uid: String) = withContext(Dispatchers.IO) {
        if (uid.isBlank()) return@withContext
        try {
            val unread = db.collection(RafaqatTokConfig.COLLECTION_USERS)
                .document(uid)
                .collection(RafaqatTokConfig.SUBCOLLECTION_NOTIFICATIONS)
                .whereEqualTo("read", false)
                .limit(100)
                .get()
                .await()
            unread.documents.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { doc -> batch.update(doc.reference, "read", true) }
                batch.commit().await()
            }
        } catch (e: Exception) {
            Log.w("RafaqatRepository", "Could not mark notifications read", e)
        }
    }

    suspend fun recordProfileView(targetUid: String, viewer: RafaqatUser) = withContext(Dispatchers.IO) {
        val viewerUid = currentUserId
        if (viewerUid.isBlank() || targetUid.isBlank() || viewerUid == targetUid) return@withContext
        try {
            val payload = mapOf(
                "viewerId" to viewerUid,
                "viewerName" to viewer.displayName.ifBlank { viewer.name.ifBlank { "Creator" } },
                "viewerUsername" to viewer.username.ifBlank { "creator" },
                "viewerAvatar" to viewer.avatarUrl.ifBlank { viewer.photoUrl },
                "viewedAtMillis" to System.currentTimeMillis()
            )
            db.collection(RafaqatTokConfig.COLLECTION_USERS)
                .document(targetUid)
                .collection(RafaqatTokConfig.COLLECTION_PROFILE_VIEWS)
                .document(viewerUid)
                .set(payload)
                .await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("RafaqatRepository", "Could not record profile view", e)
        }
    }

    suspend fun toggleRepost(videoId: String): Result<Boolean> = withContext(Dispatchers.IO) {
        val uid = currentUserId
        if (uid.isBlank()) return@withContext Result.failure(Exception("Not authenticated"))
        safeRunCatching {
            val videoRef = db.collection(RafaqatTokConfig.COLLECTION_VIDEOS).document(videoId)
            val subRepostRef = videoRef.collection(RafaqatTokConfig.SUBCOLLECTION_REPOSTS).document(uid)
            val topRepostRef = db.collection(RafaqatTokConfig.COLLECTION_REPOSTS).document("${videoId}_${uid}")

            val (nowReposted, videoOwnerUid) = db.runTransaction { transaction ->
                val videoSnap = transaction.get(videoRef)
                val subSnap = transaction.get(subRepostRef)
                val currentlyReposted = subSnap.exists()
                val ownerUid = videoSnap.getString("userId") ?: ""
                val currentCount = (videoSnap.safeLong("repostsCount") ?: 0L).coerceAtLeast(0L)

                if (currentlyReposted) {
                    transaction.delete(subRepostRef)
                    transaction.update(videoRef, "repostsCount", (currentCount - 1L).coerceAtLeast(0L))
                    false to ownerUid
                } else {
                    val now = System.currentTimeMillis()
                    transaction.set(
                        subRepostRef,
                        mapOf("userId" to uid, "videoId" to videoId, "timestamp" to now)
                    )
                    transaction.update(videoRef, "repostsCount", currentCount + 1L)
                    true to ownerUid
                }
            }.await()

            try {
                if (nowReposted) {
                    topRepostRef.set(
                        mapOf("userId" to uid, "videoId" to videoId, "timestamp" to System.currentTimeMillis())
                    ).await()
                } else {
                    topRepostRef.delete().await()
                }
            } catch (e: Exception) {
                Log.w("RafaqatRepository", "Top-level reposts sync skipped", e)
            }

            if (nowReposted && videoOwnerUid.isNotBlank() && videoOwnerUid != uid) {
                sendNotificationInternal(
                    targetUid = videoOwnerUid,
                    type = "repost",
                    message = "reposted your video",
                    videoId = videoId
                )
            }

            nowReposted
        }
    }

    fun observeUserRepostedVideoIds(uid: String): Flow<Set<String>> = callbackFlow {
        val safeDb = dbOrNull
        if (uid.isBlank() || safeDb == null) {
            trySend(emptySet())
            close()
            return@callbackFlow
        }
        val query = safeDb.collection(RafaqatTokConfig.COLLECTION_REPOSTS)
            .whereEqualTo("userId", uid)
        val listener = try {
            query.addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w("RafaqatRepository", "observeUserRepostedVideoIds error", error)
                    return@addSnapshotListener
                }
                val ids = snapshot?.documents?.mapNotNull { doc ->
                    doc.getString("videoId")?.ifBlank { null }
                }?.toSet() ?: emptySet()
                trySend(ids)
            }
        } catch (t: Throwable) {
            Log.w("RafaqatRepository", "observeUserRepostedVideoIds init fallback", t)
            trySend(emptySet())
            close()
            return@callbackFlow
        }
        awaitClose { runCatching { listener.remove() } }
    }

    suspend fun deleteOwnVideo(videoId: String): Result<Unit> = withContext(Dispatchers.IO) {
        val uid = currentUserId
        if (uid.isBlank() || videoId.isBlank()) return@withContext Result.failure(Exception("Not authenticated"))
        safeRunCatching {
            val videoRef = db.collection(RafaqatTokConfig.COLLECTION_VIDEOS).document(videoId)
            val snap = videoRef.get().await()
            if (!snap.exists()) return@safeRunCatching
            if (snap.getString("userId") != uid) {
                throw IllegalStateException("Only the creator can delete this video")
            }
            videoRef.delete().await()
            try {
                val userRef = db.collection(RafaqatTokConfig.COLLECTION_USERS).document(uid)
                val currentPosts = (userRef.get().await().safeLong("postsCount") ?: 0L).coerceAtLeast(1L)
                userRef.update("postsCount", currentPosts - 1L).await()
            } catch (_: Exception) {}
            Unit
        }
    }

    suspend fun togglePinOwnVideo(videoId: String, pinned: Boolean): Result<Unit> = withContext(Dispatchers.IO) {
        val uid = currentUserId
        if (uid.isBlank() || videoId.isBlank()) return@withContext Result.failure(Exception("Not authenticated"))
        safeRunCatching {
            db.collection(RafaqatTokConfig.COLLECTION_VIDEOS)
                .document(videoId)
                .update(mapOf("isPinned" to pinned, "pinned" to pinned))
                .await()
            Unit
        }
    }

    suspend fun reportVideo(videoId: String, reportedUid: String, reason: String): Result<Unit> = withContext(Dispatchers.IO) {
        val uid = currentUserId
        if (uid.isBlank()) return@withContext Result.failure(Exception("Please sign in to report videos."))
        safeRunCatching {
            val payload = mapOf(
                "videoId" to videoId,
                "reportedUid" to reportedUid,
                "reporterUid" to uid,
                "reason" to reason,
                "timestamp" to System.currentTimeMillis()
            )
            db.collection(RafaqatTokConfig.COLLECTION_VIDEO_REPORTS).add(payload).await()
            Unit
        }
    }

    fun observeUserChats(uid: String): Flow<List<ChatThread>> = callbackFlow {
        val safeDb = dbOrNull
        if (uid.isBlank() || safeDb == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val query = safeDb.collection(RafaqatTokConfig.COLLECTION_CHATS)
            .whereArrayContains("participants", uid)
        val listener = try {
            query.addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val threads = snapshot.documents.mapNotNull { doc ->
                    try {
                        doc.toObject(ChatThread::class.java)?.copy(id = doc.id)
                    } catch (_: Exception) {
                        null
                    }
                }.sortedByDescending { it.lastTimestamp }
                trySend(threads)
            }
        } catch (t: Throwable) {
            Log.w("RafaqatRepository", "observeUserChats init fallback", t)
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        awaitClose { runCatching { listener.remove() } }
    }

    fun observeChatMessages(chatId: String): Flow<List<DirectMessage>> = callbackFlow {
        val safeDb = dbOrNull
        if (chatId.isBlank() || safeDb == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val query = safeDb.collection(RafaqatTokConfig.COLLECTION_CHATS)
            .document(chatId)
            .collection(RafaqatTokConfig.SUBCOLLECTION_MESSAGES)
            .orderBy("timestamp", Query.Direction.ASCENDING)
            .limit(150)
        val listener = try {
            query.addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val messages = snapshot.documents.mapNotNull { doc ->
                    try {
                        doc.toObject(DirectMessage::class.java)?.copy(id = doc.id)
                    } catch (_: Exception) {
                        null
                    }
                }
                trySend(messages)
            }
        } catch (t: Throwable) {
            Log.w("RafaqatRepository", "observeChatMessages init fallback", t)
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        awaitClose { runCatching { listener.remove() } }
    }

    suspend fun sendDirectMessage(
        targetUid: String,
        text: String,
        senderUser: RafaqatUser,
        isMutualFriend: Boolean
    ): Result<String> = withContext(Dispatchers.IO) {
        val uid = currentUserId
        if (uid.isBlank() || targetUid.isBlank() || uid == targetUid) {
            return@withContext Result.failure(Exception("Invalid message recipient"))
        }
        val cleanText = text.trim()
        if (cleanText.isBlank()) return@withContext Result.failure(Exception("Message cannot be empty"))
        if (isContentAbusive(cleanText)) {
            return@withContext Result.failure(Exception("Message violates Community Guidelines"))
        }
        safeRunCatching {
            val targetDoc = db.collection(RafaqatTokConfig.COLLECTION_USERS).document(targetUid).get().await()
            val targetPrivacyMap = targetDoc.get("privacySettings") as? Map<*, *>
            val targetBlocked = (targetPrivacyMap?.get("blockedUserIds") as? List<*>)
                ?.filterIsInstance<String>() ?: emptyList()
            val targetDmPrivacy = targetPrivacyMap?.get("directMessagesPrivacy") as? String ?: "Everyone"

            if (targetBlocked.contains(uid) || senderUser.privacySettings.blockedUserIds.contains(targetUid)) {
                throw IllegalStateException("Messaging is unavailable for this user.")
            }
            when (targetDmPrivacy) {
                "No One" -> throw IllegalStateException("This creator has turned off Direct Messages.")
                "Friends" -> if (!isMutualFriend) {
                    throw IllegalStateException("Only mutual friends can message this creator.")
                }
            }

            val targetName = targetDoc.getString("username")?.ifBlank { null }
                ?: targetDoc.getString("displayName")?.ifBlank { null }
                ?: targetDoc.getString("name")
                ?: "creator"
            val targetAvatar = targetDoc.getString("avatarUrl")?.ifBlank { null }
                ?: targetDoc.getString("photoUrl")
                ?: ""

            val senderName = senderUser.username.ifBlank { senderUser.displayName.ifBlank { "creator" } }
            val senderAvatar = senderUser.avatarUrl.ifBlank { senderUser.photoUrl }

            val chatId = listOf(uid, targetUid).sorted().joinToString("_")
            val chatRef = db.collection(RafaqatTokConfig.COLLECTION_CHATS).document(chatId)
            val now = System.currentTimeMillis()

            val chatMeta = mapOf(
                "participants" to listOf(uid, targetUid).sorted(),
                "participantNames" to mapOf(uid to senderName, targetUid to targetName),
                "participantAvatars" to mapOf(uid to senderAvatar, targetUid to targetAvatar),
                "lastMessage" to cleanText,
                "lastTimestamp" to now
            )
            chatRef.set(chatMeta, SetOptions.merge()).await()

            val msgPayload = mapOf(
                "chatId" to chatId,
                "senderUid" to uid,
                "senderName" to senderName,
                "text" to cleanText,
                "timestamp" to now
            )
            chatRef.collection(RafaqatTokConfig.SUBCOLLECTION_MESSAGES).add(msgPayload).await()
            chatId
        }
    }

    fun observeSounds(): Flow<List<SoundTrack>> = callbackFlow {
        val safeDb = dbOrNull
        if (safeDb == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val query = safeDb.collection(RafaqatTokConfig.COLLECTION_SOUNDS)
        val listener = try {
            query.addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snapshot.documents.mapNotNull { doc ->
                    try {
                        doc.toObject(SoundTrack::class.java)?.copy(id = doc.id)
                    } catch (_: Exception) {
                        null
                    }
                }
                trySend(list)
            }
        } catch (t: Throwable) {
            Log.w("RafaqatRepository", "observeSounds init fallback", t)
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        awaitClose { runCatching { listener.remove() } }
    }

    // ----------------------------------------------------
    // Daily Coin Tasks (50 Coins x 3/day), 24h Booster, & Separate Monetization
    // ----------------------------------------------------
    fun todayPktDateKey(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("Asia/Karachi")
        return sdf.format(Date())
    }

    private suspend fun grantDailyUploadCoinReward(uid: String, videoId: String): Triple<Long, Int, Boolean> {
        val dateKey = todayPktDateKey()
        val safeDb = dbOrNull ?: return Triple(0L, 0, false)
        val userRef = safeDb.collection(RafaqatTokConfig.COLLECTION_USERS).document(uid)
        val taskRef = userRef.collection(RafaqatTokConfig.SUBCOLLECTION_DAILY_TASKS).document(dateKey)
        return try {
            safeDb.runTransaction { transaction ->
                val taskSnap = transaction.get(taskRef)
                val userSnap = transaction.get(userRef)
                val currentCount = (taskSnap.safeLong("uploadRewardCount") ?: 0L).toInt().coerceAtLeast(0)
                if (currentCount >= RafaqatTokConfig.DAILY_UPLOAD_REWARD_LIMIT) {
                    return@runTransaction Triple(0L, currentCount, true)
                }
                val newCount = currentCount + 1
                val newCoinsToday = newCount * RafaqatTokConfig.DAILY_UPLOAD_COIN_REWARD
                val existingIds = (taskSnap.get("rewardedVideoIds") as? List<*>)
                    ?.filterIsInstance<String>()
                    ?.toMutableList() ?: mutableListOf()
                if (!existingIds.contains(videoId)) {
                    existingIds.add(videoId)
                }
                val currentBalance = (userSnap.safeLong("coinsBalance") ?: 0L).coerceAtLeast(0L)
                val nextBalance = currentBalance + RafaqatTokConfig.DAILY_UPLOAD_COIN_REWARD

                transaction.set(
                    userRef,
                    mapOf("coinsBalance" to nextBalance),
                    SetOptions.merge()
                )
                transaction.set(
                    taskRef,
                    mapOf(
                        "uploadRewardCount" to newCount,
                        "uploadCoinsToday" to newCoinsToday,
                        "rewardedVideoIds" to existingIds,
                        "updatedAt" to System.currentTimeMillis()
                    ),
                    SetOptions.merge()
                )
                Triple(RafaqatTokConfig.DAILY_UPLOAD_COIN_REWARD, newCount, false)
            }.await()
        } catch (c: CancellationException) {
            throw c
        } catch (e: Exception) {
            Log.w("RafaqatRepository", "Daily upload coin reward skipped", e)
            Triple(0L, 0, false)
        }
    }

    fun observeDailyTaskProgress(uid: String): Flow<DailyTaskProgress> = callbackFlow {
        val safeDb = dbOrNull
        val dateKey = todayPktDateKey()
        if (uid.isBlank() || safeDb == null) {
            trySend(DailyTaskProgress(dateKey = dateKey))
            close()
            return@callbackFlow
        }
        val ref = safeDb.collection(RafaqatTokConfig.COLLECTION_USERS)
            .document(uid)
            .collection(RafaqatTokConfig.SUBCOLLECTION_DAILY_TASKS)
            .document(dateKey)
        val listener = try {
            ref.addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w("RafaqatRepository", "observeDailyTaskProgress error", error)
                    trySend(DailyTaskProgress(dateKey = dateKey))
                    return@addSnapshotListener
                }
                if (snapshot == null || !snapshot.exists()) {
                    trySend(DailyTaskProgress(dateKey = dateKey))
                    return@addSnapshotListener
                }
                val parsed = try {
                    snapshot.toObject(DailyTaskProgress::class.java)?.copy(dateKey = snapshot.id)
                } catch (_: Exception) {
                    null
                } ?: DailyTaskProgress(
                    dateKey = snapshot.id,
                    uploadRewardCount = (snapshot.safeLong("uploadRewardCount") ?: 0L).toInt(),
                    uploadCoinsToday = snapshot.safeLong("uploadCoinsToday") ?: 0L
                )
                trySend(parsed)
            }
        } catch (t: Throwable) {
            Log.w("RafaqatRepository", "observeDailyTaskProgress init fallback", t)
            trySend(DailyTaskProgress(dateKey = dateKey))
            close()
            return@callbackFlow
        }
        awaitClose { runCatching { listener.remove() } }
    }

    suspend fun claimRewardedAdCoins(rewardCoins: Long = 25L): Result<Long> = withContext(Dispatchers.IO) {
        val uid = currentUserId
        if (uid.isBlank()) return@withContext Result.failure(Exception("Please sign in with Google first."))
        val safeBonus = rewardCoins.coerceIn(1L, 50L)
        safeRunCatching {
            val userRef = db.collection(RafaqatTokConfig.COLLECTION_USERS).document(uid)
            db.runTransaction { transaction ->
                val userSnap = transaction.get(userRef)
                val currentBalance = (userSnap.safeLong("coinsBalance") ?: 0L).coerceAtLeast(0L)
                val nextBalance = currentBalance + safeBonus
                transaction.set(
                    userRef,
                    mapOf("coinsBalance" to nextBalance),
                    SetOptions.merge()
                )
                nextBalance
            }.await()
        }
    }

    suspend fun activateProfileBooster(
        totalViews: Long,
        totalLikes: Long,
        followersCount: Long
    ): Result<Long> = withContext(Dispatchers.IO) {
        val uid = currentUserId
        if (uid.isBlank()) return@withContext Result.failure(Exception("Please sign in with Google first."))
        safeRunCatching {
            val userRef = db.collection(RafaqatTokConfig.COLLECTION_USERS).document(uid)
            val now = System.currentTimeMillis()
            val expiresAt = now + RafaqatTokConfig.PROFILE_BOOSTER_DURATION_MILLIS

            db.runTransaction { transaction ->
                val userSnap = transaction.get(userRef)
                val currentCoins = (userSnap.safeLong("coinsBalance") ?: 0L).coerceAtLeast(0L)
                val currentExpiry = userSnap.safeLong("boostExpiresAt") ?: 0L
                if (currentExpiry > now) {
                    throw IllegalStateException("Your 24h Profile Booster is already active.")
                }
                if (currentCoins < RafaqatTokConfig.PROFILE_BOOSTER_COST_COINS) {
                    throw IllegalStateException("Need ${RafaqatTokConfig.PROFILE_BOOSTER_COST_COINS} Coins to activate 24h Profile Booster.")
                }
                val remainingCoins = currentCoins - RafaqatTokConfig.PROFILE_BOOSTER_COST_COINS
                transaction.set(
                    userRef,
                    mapOf(
                        "coinsBalance" to remainingCoins,
                        "boostStartedAt" to now,
                        "boostExpiresAt" to expiresAt,
                        "boostBaselineViews" to totalViews,
                        "boostBaselineLikes" to totalLikes,
                        "boostBaselineFollowers" to followersCount
                    ),
                    SetOptions.merge()
                )
            }.await()

            // Tag all creator's existing public videos with boostExpiresAt in safe chunks
            try {
                val videosSnap = db.collection(RafaqatTokConfig.COLLECTION_VIDEOS)
                    .whereEqualTo("userId", uid)
                    .get()
                    .await()
                val publicDocs = videosSnap.documents.filter { doc ->
                    val isPriv = (doc.safeBoolean("isPrivate") ?: doc.safeBoolean("private") ?: false) ||
                        (doc.getString("privacy") == "Only Me")
                    !isPriv
                }
                publicDocs.chunked(400).forEach { chunk ->
                    val batch = db.batch()
                    chunk.forEach { doc ->
                        batch.update(doc.reference, "boostExpiresAt", expiresAt)
                    }
                    batch.commit().await()
                }
            } catch (e: Exception) {
                Log.w("RafaqatRepository", "Could not batch tag videos with boostExpiresAt", e)
            }

            expiresAt
        }
    }

    suspend fun applyForMonetization(): Result<Unit> = withContext(Dispatchers.IO) {
        val uid = currentUserId
        if (uid.isBlank()) return@withContext Result.failure(Exception("Please sign in with Google first."))

        safeRunCatching {
            val userRef = db.collection(RafaqatTokConfig.COLLECTION_USERS).document(uid)
            val reqRef = db.collection(RafaqatTokConfig.COLLECTION_MONETIZATION_REQUESTS).document(uid)

            // Verify server-side user stats and public video totals (never trust local UI counts)
            val userSnap = try {
                userRef.get(Source.SERVER).await()
            } catch (_: Exception) {
                userRef.get().await()
            }
            val verifiedFollowers = (userSnap.safeLong("followersCount") ?: 0L).coerceAtLeast(0L)
            if (verifiedFollowers < RafaqatTokConfig.MONETIZE_MIN_FOLLOWERS) {
                throw IllegalStateException("Need ${RafaqatTokConfig.MONETIZE_MIN_FOLLOWERS} real followers to apply.")
            }

            val videosQuery = db.collection(RafaqatTokConfig.COLLECTION_VIDEOS)
                .whereEqualTo("userId", uid)
            val videosSnap = try {
                videosQuery.get(Source.SERVER).await()
            } catch (_: Exception) {
                videosQuery.get().await()
            }

            var verifiedLikes = 0L
            var verifiedViews = 0L
            for (doc in videosSnap.documents) {
                val isPrivate = (doc.safeBoolean("isPrivate") ?: doc.safeBoolean("private") ?: false) ||
                    (doc.getString("privacy") == "Only Me")
                if (!isPrivate) {
                    verifiedLikes += (doc.safeLong("likesCount") ?: doc.safeLong("likes") ?: 0L).coerceAtLeast(0L)
                    verifiedViews += (doc.safeLong("viewsCount") ?: doc.safeLong("views") ?: 0L).coerceAtLeast(0L)
                }
            }
            val effectiveLikes = maxOf(verifiedLikes, (userSnap.safeLong("totalLikes") ?: 0L).coerceAtLeast(0L))

            if (effectiveLikes < RafaqatTokConfig.MONETIZE_MIN_LIKES) {
                throw IllegalStateException("Need ${RafaqatTokConfig.MONETIZE_MIN_LIKES} real likes on public videos.")
            }
            if (verifiedViews < RafaqatTokConfig.MONETIZE_MIN_VIEWS) {
                throw IllegalStateException("Need ${RafaqatTokConfig.MONETIZE_MIN_VIEWS} real views on public videos.")
            }

            val referralsSnap = try {
                db.collection(RafaqatTokConfig.COLLECTION_REFERRALS)
                    .whereEqualTo("inviterUid", uid)
                    .get(Source.SERVER)
                    .await()
            } catch (_: Exception) {
                db.collection(RafaqatTokConfig.COLLECTION_REFERRALS)
                    .whereEqualTo("inviterUid", uid)
                    .get()
                    .await()
            }
            val verifiedInvitesFromDocs = referralsSnap.documents.count {
                (it.getString("status") ?: "pending").equals("verified", ignoreCase = true)
            }.toLong()
            val verifiedInvites = maxOf(
                verifiedInvitesFromDocs,
                (userSnap.safeLong("verifiedInvitesCount") ?: 0L).coerceAtLeast(0L)
            )
            if (verifiedInvites < RafaqatTokConfig.MONETIZE_MIN_INVITES) {
                throw IllegalStateException("Invite ${RafaqatTokConfig.MONETIZE_MIN_INVITES} active friends who publish 1 public clip (${verifiedInvites}/${RafaqatTokConfig.MONETIZE_MIN_INVITES} completed).")
            }

            val username = userSnap.getString("username") ?: ""
            val displayName = userSnap.getString("displayName") ?: userSnap.getString("name") ?: "Creator"

            db.runTransaction { transaction ->
                val snap = transaction.get(userRef)
                val status = snap.getString("monetizeStatus") ?: "none"
                when (status) {
                    "active" -> throw IllegalStateException("Monetization is already active on your account.")
                    "pending" -> throw IllegalStateException("Your monetization application is already pending Admin review.")
                }
                val now = System.currentTimeMillis()
                transaction.set(
                    userRef,
                    mapOf(
                        "monetizeStatus" to "pending",
                        "monetizeAppliedAt" to now
                    ),
                    SetOptions.merge()
                )
                transaction.set(
                    reqRef,
                    mapOf(
                        "userId" to uid,
                        "username" to username,
                        "displayName" to displayName,
                        "followersCount" to verifiedFollowers,
                        "totalLikes" to effectiveLikes,
                        "totalViews" to verifiedViews,
                        "verifiedInvitesCount" to verifiedInvites,
                        "status" to "pending",
                        "timestamp" to now
                    )
                )
            }.await()
            Unit
        }
    }

    suspend fun submitMonetizationWithdraw(
        amountPkr: Long,
        method: String,
        accountPhone: String,
        accountTitle: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val uid = currentUserId
        if (uid.isBlank()) return@withContext Result.failure(Exception("Please sign in with Google first."))
        if (amountPkr < RafaqatTokConfig.MONETIZE_MIN_WITHDRAW_PKR) {
            return@withContext Result.failure(Exception("Minimum withdrawal is Rs. ${RafaqatTokConfig.MONETIZE_MIN_WITHDRAW_PKR} PKR."))
        }
        val cleanMethod = method.trim()
        if (cleanMethod != "EasyPaisa" && cleanMethod != "JazzCash") {
            return@withContext Result.failure(Exception("Select EasyPaisa or JazzCash."))
        }
        val normalizedPhone = accountPhone.filter { it.isDigit() }
        if (!Regex("^03\\d{9}$").matches(normalizedPhone)) {
            return@withContext Result.failure(Exception("Enter valid 11-digit mobile number (03XXXXXXXXX)."))
        }
        val cleanTitle = accountTitle.trim()
        if (cleanTitle.length < 3) {
            return@withContext Result.failure(Exception("Enter valid account title / full name."))
        }

        safeRunCatching {
            // Prevent duplicate pending withdrawal spam
            val existingPending = db.collection(RafaqatTokConfig.COLLECTION_WITHDRAW_REQUESTS)
                .whereEqualTo("userId", uid)
                .get()
                .await()
                .documents
                .any { (it.getString("status") ?: "pending").equals("pending", ignoreCase = true) }
            if (existingPending) {
                throw IllegalStateException("You already have a pending withdrawal under review.")
            }

            val userRef = db.collection(RafaqatTokConfig.COLLECTION_USERS).document(uid)
            val reqRef = db.collection(RafaqatTokConfig.COLLECTION_WITHDRAW_REQUESTS).document()
            db.runTransaction { transaction ->
                val snap = transaction.get(userRef)
                val status = snap.getString("monetizeStatus") ?: "none"
                if (status != "active") {
                    throw IllegalStateException("Admin monetization approval is required before withdrawing PKR.")
                }
                val availablePkr = (snap.safeLong("monetizeBalancePkr") ?: 0L).coerceAtLeast(0L)
                if (availablePkr < amountPkr) {
                    throw IllegalStateException("Insufficient Verified Balance (Available: Rs. $availablePkr PKR).")
                }
                val pendingPkr = (snap.safeLong("monetizePendingWithdrawPkr") ?: 0L).coerceAtLeast(0L)
                transaction.set(
                    userRef,
                    mapOf(
                        "monetizeBalancePkr" to (availablePkr - amountPkr),
                        "monetizePendingWithdrawPkr" to (pendingPkr + amountPkr)
                    ),
                    SetOptions.merge()
                )
                transaction.set(
                    reqRef,
                    mapOf(
                        "userId" to uid,
                        "amount" to amountPkr,
                        "method" to cleanMethod,
                        "accountInfo" to normalizedPhone,
                        "accountTitle" to cleanTitle,
                        "source" to "monetization_pkr",
                        "status" to "pending",
                        "timestamp" to System.currentTimeMillis()
                    )
                )
            }.await()
            Unit
        }
    }

    fun observeUserWithdrawRequests(uid: String): Flow<List<WithdrawRequestItem>> = callbackFlow {
        val safeDb = dbOrNull
        if (uid.isBlank() || safeDb == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val query = safeDb.collection(RafaqatTokConfig.COLLECTION_WITHDRAW_REQUESTS)
            .whereEqualTo("userId", uid)
        val listener = try {
            query.addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snapshot.documents.mapNotNull { doc ->
                    try {
                        doc.toObject(WithdrawRequestItem::class.java)?.copy(id = doc.id)
                    } catch (_: Exception) {
                        null
                    }
                }.sortedByDescending { it.timestamp }
                trySend(list)
            }
        } catch (t: Throwable) {
            Log.w("RafaqatRepository", "observeUserWithdrawRequests init fallback", t)
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        awaitClose { runCatching { listener.remove() } }
    }

    suspend fun claimInviteCode(rawCode: String, deviceId: String): Result<String> = withContext(Dispatchers.IO) {
        val uid = currentUserId
        if (uid.isBlank()) return@withContext Result.failure(Exception("Please sign in with Google first."))
        val normalizedCode = rawCode.trim().uppercase()
        if (!normalizedCode.startsWith("VBZ-") || normalizedCode.length < 8) {
            return@withContext Result.failure(Exception("Enter a valid invite code (e.g. VBZ-XXXXXX)."))
        }

        safeRunCatching {
            val myUserRef = db.collection(RafaqatTokConfig.COLLECTION_USERS).document(uid)
            val mySnap = try { myUserRef.get(Source.SERVER).await() } catch (_: Exception) { myUserRef.get().await() }
            if (!mySnap.getString("referredByUid").isNullOrBlank()) {
                throw IllegalStateException("You have already claimed a friend's invite code.")
            }
            val myOwnCode = (mySnap.getString("inviteCode") ?: "").ifBlank { generateInviteCodeForUid(uid) }
            if (myOwnCode.equals(normalizedCode, ignoreCase = true)) {
                throw IllegalStateException("You cannot use your own invite code.")
            }

            val existingReferralDoc = db.collection(RafaqatTokConfig.COLLECTION_REFERRALS).document(uid).get().await()
            if (existingReferralDoc.exists()) {
                throw IllegalStateException("Referral already recorded for this account.")
            }

            val inviterQuery = db.collection(RafaqatTokConfig.COLLECTION_USERS)
                .whereEqualTo("inviteCode", normalizedCode)
                .limit(1)
                .get()
                .await()
            val inviterDoc = inviterQuery.documents.firstOrNull()
                ?: throw IllegalStateException("Invite code not found. Check the code and try again.")
            val inviterUid = inviterDoc.id
            if (inviterUid == uid) {
                throw IllegalStateException("You cannot invite yourself.")
            }
            val inviterDeviceId = inviterDoc.getString("signupDeviceId") ?: ""
            if (deviceId.isNotBlank() && inviterDeviceId.isNotBlank() && inviterDeviceId == deviceId) {
                throw IllegalStateException("Same-device self-referral is blocked. Ask a real friend on their own phone!")
            }

            val existingFromSameDevice = if (deviceId.isNotBlank()) {
                db.collection(RafaqatTokConfig.COLLECTION_REFERRALS)
                    .whereEqualTo("inviterUid", inviterUid)
                    .whereEqualTo("deviceId", deviceId)
                    .limit(1)
                    .get()
                    .await()
                    .documents
                    .isNotEmpty()
            } else false
            if (existingFromSameDevice) {
                throw IllegalStateException("This device already counted as an invite for this creator.")
            }

            // Check if invitee already has at least 1 public video
            val myPublicVideoExists = db.collection(RafaqatTokConfig.COLLECTION_VIDEOS)
                .whereEqualTo("userId", uid)
                .get()
                .await()
                .documents
                .any { doc ->
                    val isPriv = (doc.safeBoolean("isPrivate") ?: doc.safeBoolean("private") ?: false) ||
                        (doc.getString("privacy") == "Only Me")
                    !isPriv
                }

            val now = System.currentTimeMillis()
            val inviteeName = mySnap.getString("displayName") ?: mySnap.getString("name") ?: "Creator"
            val inviteeUsername = mySnap.getString("username") ?: "user_${uid.take(6)}"
            val inviteeAvatar = mySnap.getString("avatarUrl") ?: mySnap.getString("photoUrl") ?: ""
            val initialStatus = if (myPublicVideoExists) "verified" else "pending"

            val inviterRef = db.collection(RafaqatTokConfig.COLLECTION_USERS).document(inviterUid)
            val referralRef = db.collection(RafaqatTokConfig.COLLECTION_REFERRALS).document(uid)

            db.runTransaction { tx ->
                if (tx.get(referralRef).exists()) {
                    throw IllegalStateException("Referral already claimed.")
                }
                tx.set(
                    myUserRef,
                    mapOf(
                        "referredByUid" to inviterUid,
                        "referredByCode" to normalizedCode
                    ),
                    SetOptions.merge()
                )
                tx.set(
                    referralRef,
                    mapOf(
                        "inviterUid" to inviterUid,
                        "inviteeUid" to uid,
                        "inviteeName" to inviteeName,
                        "inviteeUsername" to inviteeUsername,
                        "inviteeAvatar" to inviteeAvatar,
                        "inviteCode" to normalizedCode,
                        "deviceId" to deviceId,
                        "status" to initialStatus,
                        "createdAt" to now,
                        "verifiedAt" to if (myPublicVideoExists) now else 0L
                    )
                )
                tx.set(
                    inviterRef,
                    if (myPublicVideoExists) {
                        mapOf("verifiedInvitesCount" to FieldValue.increment(1))
                    } else {
                        mapOf("pendingInvitesCount" to FieldValue.increment(1))
                    },
                    SetOptions.merge()
                )
            }.await()

            val inviterUsername = inviterDoc.getString("username") ?: "creator"
            sendNotificationInternal(
                targetUid = inviterUid,
                type = "follow",
                message = if (myPublicVideoExists) {
                    "joined with your invite & is Verified Active (+1 toward Monetization)!"
                } else {
                    "joined with your invite! Once they upload 1 clip, it counts toward Monetization."
                }
            )
            inviterUsername
        }
    }

    private suspend fun verifyPendingReferralOnPublicUpload(
        inviteeUid: String,
        inviteeUsername: String,
        inviteeAvatar: String
    ) {
        try {
            val safeDb = dbOrNull ?: return
            val referralRef = safeDb.collection(RafaqatTokConfig.COLLECTION_REFERRALS).document(inviteeUid)
            val refSnap = referralRef.get().await()
            if (!refSnap.exists()) return
            val status = refSnap.getString("status") ?: "pending"
            if (status.equals("verified", ignoreCase = true)) return
            val inviterUid = refSnap.getString("inviterUid") ?: return
            if (inviterUid.isBlank()) return

            val inviterRef = safeDb.collection(RafaqatTokConfig.COLLECTION_USERS).document(inviterUid)
            val now = System.currentTimeMillis()
            val promoted = safeDb.runTransaction { tx ->
                val curRefSnap = tx.get(referralRef)
                if (!curRefSnap.exists() || curRefSnap.getString("status") == "verified") {
                    return@runTransaction false
                }
                val inviterSnap = tx.get(inviterRef)
                val currentPending = (inviterSnap.safeLong("pendingInvitesCount") ?: 0L).coerceAtLeast(0L)
                tx.update(
                    referralRef,
                    mapOf(
                        "status" to "verified",
                        "verifiedAt" to now
                    )
                )
                tx.set(
                    inviterRef,
                    mapOf(
                        "verifiedInvitesCount" to FieldValue.increment(1),
                        "pendingInvitesCount" to (currentPending - 1L).coerceAtLeast(0L)
                    ),
                    SetOptions.merge()
                )
                true
            }.await()

            if (promoted) {
                sendNotificationInternal(
                    targetUid = inviterUid,
                    type = "follow",
                    message = "posted their first clip! (+1 Verified Invite toward Monetization)"
                )
            }
        } catch (c: CancellationException) {
            throw c
        } catch (e: Exception) {
            Log.w("RafaqatRepository", "verifyPendingReferralOnPublicUpload skipped", e)
        }
    }

    fun observeUserReferrals(uid: String): Flow<List<ReferralInviteItem>> = callbackFlow {
        val safeDb = dbOrNull
        if (uid.isBlank() || safeDb == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val query = safeDb.collection(RafaqatTokConfig.COLLECTION_REFERRALS)
            .whereEqualTo("inviterUid", uid)
        val listener = try {
            query.addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snapshot.documents.mapNotNull { doc ->
                    try {
                        doc.toObject(ReferralInviteItem::class.java)?.copy(id = doc.id)
                    } catch (_: Exception) {
                        null
                    }
                }.sortedByDescending { it.createdAt }
                trySend(list)
            }
        } catch (t: Throwable) {
            Log.w("RafaqatRepository", "observeUserReferrals init fallback", t)
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        awaitClose { runCatching { listener.remove() } }
    }
}

fun formatCount(count: Long): String {
    return when {
        count >= 1_000_000 -> String.format(Locale.US, "%.1fM", count / 1_000_000.0)
        count >= 1_000 -> String.format(Locale.US, "%.1fK", count / 1_000.0)
        else -> count.toString()
    }
}

fun formatCount(count: Int): String = formatCount(count.toLong())

internal fun parseSafeLong(raw: Any?): Long? {
    return when (raw) {
        is Number -> raw.toLong()
        is String -> {
            val trimmed = raw.trim()
            trimmed.toLongOrNull() ?: trimmed.toDoubleOrNull()?.toLong()
        }
        else -> null
    }
}

internal fun parseSafeBoolean(raw: Any?): Boolean? {
    return when (raw) {
        is Boolean -> raw
        is Number -> raw.toLong() != 0L
        is String -> when (raw.trim().lowercase(Locale.US)) {
            "true", "1", "yes" -> true
            "false", "0", "no" -> false
            else -> null
        }
        else -> null
    }
}

internal fun DocumentSnapshot.safeLong(field: String): Long? {
    return try {
        parseSafeLong(get(field))
    } catch (_: Exception) {
        null
    }
}

internal fun DocumentSnapshot.safeBoolean(field: String): Boolean? {
    return try {
        parseSafeBoolean(get(field))
    } catch (_: Exception) {
        null
    }
}

internal fun DocumentSnapshot.safeString(field: String): String {
    return try {
        get(field)?.toString()?.trim().orEmpty()
    } catch (_: Exception) {
        ""
    }
}
