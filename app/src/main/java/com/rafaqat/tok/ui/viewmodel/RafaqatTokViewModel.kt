package com.rafaqat.tok.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.AuthCredential
import com.google.firebase.auth.FirebaseAuth
import com.rafaqat.tok.config.RafaqatTokConfig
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
import com.rafaqat.tok.data.model.RemoteConfigGate
import com.rafaqat.tok.data.model.SoundTrack
import com.rafaqat.tok.data.model.UserPrivacySettings
import com.rafaqat.tok.data.model.VideoComment
import com.rafaqat.tok.data.model.VideoPost
import com.rafaqat.tok.data.model.VideoTemplate
import com.rafaqat.tok.data.model.WithdrawRequestItem
import com.rafaqat.tok.data.repository.RafaqatRepository
import com.rafaqat.tok.data.repository.SavedAccountsStore
import com.rafaqat.tok.safety.AppSafety
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Collections
import kotlin.coroutines.cancellation.CancellationException

class RafaqatTokViewModel @JvmOverloads constructor(
    val repository: RafaqatRepository = RafaqatRepository(),
    private val initialUserIdProvider: () -> String = { AppSafety.safeAuth()?.currentUser?.uid ?: "" }
) : ViewModel() {

    private val auth: FirebaseAuth? = AppSafety.safeAuth()

    private fun safeLaunch(
        onError: ((Throwable) -> Unit)? = null,
        block: suspend CoroutineScope.() -> Unit
    ) {
        val handler = CoroutineExceptionHandler { _, throwable ->
            runCatching { onError?.invoke(throwable) }
        }
        viewModelScope.launch(handler) {
            try {
                block()
            } catch (c: CancellationException) {
                throw c
            } catch (t: Throwable) {
                runCatching { onError?.invoke(t) }
            }
        }
    }

    private val _currentUserId = MutableStateFlow(
        try {
            initialUserIdProvider().trim()
        } catch (_: Throwable) {
            ""
        }
    )
    val currentUserId: StateFlow<String> = _currentUserId.asStateFlow()

    private val _isUserLoggedIn = MutableStateFlow(_currentUserId.value.isNotBlank())
    val isUserLoggedIn: StateFlow<Boolean> = _isUserLoggedIn.asStateFlow()

    private val _feedRefreshTrigger = MutableStateFlow(0)

    fun refreshPublicFeed() {
        _feedRefreshTrigger.value = _feedRefreshTrigger.value + 1
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val remoteConfig: StateFlow<RemoteAppConfig> = combine(_currentUserId, _feedRefreshTrigger) { uid, tick ->
        uid to tick
    }.flatMapLatest {
        repository.observeRemoteConfig()
    }.stateIn(scope = viewModelScope, started = SharingStarted.Eagerly, initialValue = RemoteAppConfig())

    @OptIn(ExperimentalCoroutinesApi::class)
    val adsConfig: StateFlow<AdsConfig> = _currentUserId
        .flatMapLatest { uid ->
            repository.observeAdsConfig(isAuthenticated = uid.isNotBlank())
        }
        .stateIn(scope = viewModelScope, started = SharingStarted.Eagerly, initialValue = AdsConfig())

    private val _subcollectionLikedIds = MutableStateFlow<Set<String>>(emptySet())
    private val _optimisticLikeOverrides = MutableStateFlow<Map<String, Boolean>>(emptyMap())
    private val _optimisticSaveOverrides = MutableStateFlow<Map<String, Boolean>>(emptyMap())
    private val _optimisticRepostOverrides = MutableStateFlow<Map<String, Boolean>>(emptyMap())
    private val viewedSessionIds: MutableSet<String> = Collections.synchronizedSet(mutableSetOf<String>())
    private val checkedSubLikedIds: MutableSet<String> = Collections.synchronizedSet(mutableSetOf<String>())

    @OptIn(ExperimentalCoroutinesApi::class)
    val currentUserProfile: StateFlow<RafaqatUser> = _currentUserId
        .flatMapLatest { uid ->
            if (uid.isNotBlank()) repository.observeUserProfile(uid)
            else flowOf(RafaqatUser())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = RafaqatUser()
        )

    private val authStateListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        val uid = firebaseAuth.currentUser?.uid ?: ""
        val previousUid = _currentUserId.value
        _isUserLoggedIn.value = uid.isNotBlank()
        _currentUserId.value = uid
        if (uid != previousUid) {
            _subcollectionLikedIds.value = emptySet()
            _optimisticLikeOverrides.value = emptyMap()
            _optimisticSaveOverrides.value = emptyMap()
            _optimisticRepostOverrides.value = emptyMap()
            viewedSessionIds.clear()
            checkedSubLikedIds.clear()
        }
    }

    init {
        runCatching { auth?.addAuthStateListener(authStateListener) }
        viewModelScope.launch {
            try {
                remoteConfig.collect { RemoteConfigGate.current = it }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {}
        }
        viewModelScope.launch {
            try {
                @OptIn(ExperimentalCoroutinesApi::class)
                combine(_currentUserId, _feedRefreshTrigger) { uid, tick -> uid to tick }
                    .flatMapLatest { repository.observeBadWordsConfig() }
                    .collect { (enabled, words) ->
                        repository.remoteFilterEnabled = enabled
                        repository.remoteBlockedWords = words
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {}
        }
        viewModelScope.launch {
            try {
                _currentUserId.collect { uid ->
                    if (uid.isNotBlank()) {
                        val active = currentUserProfile.value.privacySettings.activityStatus
                        repository.updateActivityHeartbeat(active)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {}
        }
    }

    override fun onCleared() {
        runCatching { auth?.removeAuthStateListener(authStateListener) }
        super.onCleared()
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val dailyTaskProgress: StateFlow<DailyTaskProgress> = _currentUserId
        .flatMapLatest { uid ->
            if (uid.isNotBlank()) repository.observeDailyTaskProgress(uid)
            else flowOf(DailyTaskProgress())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = DailyTaskProgress()
        )

    @OptIn(ExperimentalCoroutinesApi::class)
    val withdrawRequests: StateFlow<List<WithdrawRequestItem>> = _currentUserId
        .flatMapLatest { uid ->
            if (uid.isNotBlank()) repository.observeUserWithdrawRequests(uid)
            else flowOf(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val userPrivacySettings: StateFlow<UserPrivacySettings> = flow {
        currentUserProfile.collect { user ->
            emit(user.privacySettings)
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = UserPrivacySettings()
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    private val remoteLikedVideoIds: StateFlow<Set<String>> = _currentUserId
        .flatMapLatest { uid ->
            if (uid.isNotBlank()) repository.observeUserLikedVideoIds(uid)
            else flowOf(emptySet())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptySet()
        )

    val likedVideoIds: StateFlow<Set<String>> = combine(
        remoteLikedVideoIds,
        _subcollectionLikedIds,
        _optimisticLikeOverrides
    ) { remote, sub, overrides ->
        val merged = (remote + sub).toMutableSet()
        for ((videoId, liked) in overrides) {
            if (liked) merged.add(videoId) else merged.remove(videoId)
        }
        merged.toSet()
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptySet()
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    private val remoteSavedVideoIds: StateFlow<Set<String>> = _currentUserId
        .flatMapLatest { uid ->
            if (uid.isNotBlank()) repository.observeUserSavedVideoIds(uid)
            else flowOf(emptySet())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptySet()
        )

    val savedVideoIds: StateFlow<Set<String>> = combine(
        remoteSavedVideoIds,
        _optimisticSaveOverrides
    ) { remote, overrides ->
        val merged = remote.toMutableSet()
        for ((videoId, saved) in overrides) {
            if (saved) merged.add(videoId) else merged.remove(videoId)
        }
        merged.toSet()
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptySet()
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    private val remoteRepostedVideoIds: StateFlow<Set<String>> = _currentUserId
        .flatMapLatest { uid ->
            if (uid.isNotBlank()) repository.observeUserRepostedVideoIds(uid)
            else flowOf(emptySet())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptySet()
        )

    val repostedVideoIds: StateFlow<Set<String>> = combine(
        remoteRepostedVideoIds,
        _optimisticRepostOverrides
    ) { remote, overrides ->
        val merged = remote.toMutableSet()
        for ((videoId, reposted) in overrides) {
            if (reposted) merged.add(videoId) else merged.remove(videoId)
        }
        merged.toSet()
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptySet()
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    val followingUserIds: StateFlow<Set<String>> = _currentUserId
        .flatMapLatest { uid ->
            if (uid.isNotBlank()) repository.observeFollowingIds(uid)
            else flowOf(emptySet())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptySet()
        )

    @OptIn(ExperimentalCoroutinesApi::class)
    val followerUserIds: StateFlow<Set<String>> = _currentUserId
        .flatMapLatest { uid ->
            if (uid.isNotBlank()) repository.observeFollowerIds(uid)
            else flowOf(emptySet())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptySet()
        )

    @OptIn(ExperimentalCoroutinesApi::class)
    val allUsers: StateFlow<List<RafaqatUser>> = combine(
        _currentUserId.flatMapLatest { uid ->
            if (uid.isNotBlank()) repository.observeAllUsers()
            else flowOf(emptyList())
        },
        currentUserProfile
    ) { users, currentUser ->
        val blocked = currentUser.privacySettings.blockedUserIds.toSet()
        users.filter { it.uid.isNotBlank() && it.uid != currentUser.uid && !blocked.contains(it.uid) }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    private val rawUserVideos: Flow<List<VideoPost>> = _currentUserId
        .flatMapLatest { uid ->
            if (uid.isNotBlank()) repository.observeUserVideos(uid)
            else flowOf(emptyList())
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    val publicFeedState: StateFlow<PublicFeedResult> = combine(_currentUserId, _feedRefreshTrigger) { uid, tick ->
        uid to tick
    }.flatMapLatest { (uid, _) ->
        repository.observePublicVideosFeed(isAuthenticated = uid.isNotBlank())
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = PublicFeedResult(isLoading = true)
    )

    private val rawPublicVideos: Flow<List<VideoPost>> = publicFeedState.map { it.videos }

    val userVideos: StateFlow<List<VideoPost>> = combine(
        rawUserVideos,
        likedVideoIds,
        savedVideoIds,
        repostedVideoIds
    ) { videos, likedIds, savedIds, repostedIds ->
        videos.map { video ->
            video.copy(
                isLikedByMe = likedIds.contains(video.id),
                isSavedByMe = savedIds.contains(video.id),
                isReposted = repostedIds.contains(video.id)
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val feedVideos: StateFlow<List<VideoPost>> = combine(
        rawPublicVideos,
        rawUserVideos,
        currentUserProfile,
        followingUserIds,
        followerUserIds,
        likedVideoIds,
        savedVideoIds,
        repostedVideoIds
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val publicVids = values[0] as List<VideoPost>
        @Suppress("UNCHECKED_CAST")
        val ownVids = values[1] as List<VideoPost>
        val user = values[2] as RafaqatUser
        @Suppress("UNCHECKED_CAST")
        val followingIds = values[3] as Set<String>
        @Suppress("UNCHECKED_CAST")
        val followerIds = values[4] as Set<String>
        @Suppress("UNCHECKED_CAST")
        val likedIds = values[5] as Set<String>
        @Suppress("UNCHECKED_CAST")
        val savedIds = values[6] as Set<String>
        @Suppress("UNCHECKED_CAST")
        val repostedIds = values[7] as Set<String>

        val videos = (publicVids + ownVids.filter { !it.isPrivate && it.privacy != "Only Me" })
            .distinctBy { it.id }
            .sortedByDescending { it.timestamp }

        val now = System.currentTimeMillis()
        val blocked = user.privacySettings.blockedUserIds.toSet()
        val mapped = videos.filter { video ->
            val notBlocked = !blocked.contains(video.userId)
            val isOwner = video.userId == user.uid && user.uid.isNotBlank()
            val privacyAllowed = when (video.privacy) {
                "Only Me" -> isOwner
                "Followers" -> isOwner || followingIds.contains(video.userId)
                "Friends" -> isOwner || (followingIds.contains(video.userId) && followerIds.contains(video.userId))
                else -> !video.isPrivate || isOwner
            }
            notBlocked && privacyAllowed
        }.map { video ->
            video.copy(
                isLikedByMe = likedIds.contains(video.id),
                isSavedByMe = savedIds.contains(video.id),
                isReposted = repostedIds.contains(video.id)
            )
        }
        val boosted = mapped.filter { it.boostExpiresAt > now }
        val regular = mapped.filter { it.boostExpiresAt <= now }
        if (boosted.isEmpty()) {
            regular
        } else {
            val blended = mutableListOf<VideoPost>()
            var bIdx = 0
            var rIdx = 0
            while (bIdx < boosted.size || rIdx < regular.size) {
                if (bIdx < boosted.size) {
                    blended.add(boosted[bIdx++])
                }
                repeat(2) {
                    if (rIdx < regular.size) {
                        blended.add(regular[rIdx++])
                    }
                }
            }
            blended
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val likedVideos: StateFlow<List<VideoPost>> = combine(
        feedVideos,
        userVideos,
        likedVideoIds
    ) { feed, mine, likedIds ->
        (mine + feed)
            .distinctBy { it.id }
            .filter { likedIds.contains(it.id) }
            .sortedByDescending { it.timestamp }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val savedVideos: StateFlow<List<VideoPost>> = combine(
        feedVideos,
        userVideos,
        savedVideoIds
    ) { feed, mine, savedIds ->
        (mine + feed)
            .distinctBy { it.id }
            .filter { savedIds.contains(it.id) }
            .sortedByDescending { it.timestamp }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val repostedVideos: StateFlow<List<VideoPost>> = combine(
        feedVideos,
        userVideos,
        repostedVideoIds
    ) { feed, mine, repostedIds ->
        (mine + feed)
            .distinctBy { it.id }
            .filter { repostedIds.contains(it.id) }
            .sortedByDescending { it.timestamp }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val friendsVideos: StateFlow<List<VideoPost>> = combine(
        feedVideos,
        followingUserIds
    ) { feed, followingIds ->
        feed.filter { followingIds.contains(it.userId) }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    init {
        viewModelScope.launch {
            try {
                combine(
                    _currentUserId,
                    rawPublicVideos,
                    rawUserVideos
                ) { uid, pub, mine ->
                    uid to (pub + mine).map { it.id }.distinct()
                }.collect { (uid, ids) ->
                    if (uid.isNotBlank() && ids.isNotEmpty()) {
                        val alreadyKnown = remoteLikedVideoIds.value + _subcollectionLikedIds.value
                        val unqueriedIds = ids.filter { !checkedSubLikedIds.contains(it) && !alreadyKnown.contains(it) }
                        if (unqueriedIds.isNotEmpty()) {
                            checkedSubLikedIds.addAll(unqueriedIds)
                            val subLiked = repository.fetchLikedVideoIdsForVideos(uid, unqueriedIds)
                            if (subLiked.isNotEmpty()) {
                                _subcollectionLikedIds.value = _subcollectionLikedIds.value + subLiked
                            }
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {}
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val profileViews: StateFlow<List<ProfileViewEvent>> = _currentUserId
        .flatMapLatest { uid ->
            if (uid.isNotBlank()) repository.observeProfileViews(uid)
            else flowOf(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    @OptIn(ExperimentalCoroutinesApi::class)
    val notifications: StateFlow<List<NotificationEvent>> = _currentUserId
        .flatMapLatest { uid ->
            if (uid.isNotBlank()) repository.observeNotifications(uid)
            else flowOf(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    @OptIn(ExperimentalCoroutinesApi::class)
    val chatThreads: StateFlow<List<ChatThread>> = _currentUserId
        .flatMapLatest { uid ->
            if (uid.isNotBlank()) repository.observeUserChats(uid)
            else flowOf(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    @OptIn(ExperimentalCoroutinesApi::class)
    val soundsList: StateFlow<List<SoundTrack>> = _currentUserId
        .flatMapLatest { uid ->
            if (uid.isNotBlank()) repository.observeSounds()
            else flowOf(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    @OptIn(ExperimentalCoroutinesApi::class)
    val referrals: StateFlow<List<ReferralInviteItem>> = _currentUserId
        .flatMapLatest { uid ->
            if (uid.isNotBlank()) repository.observeUserReferrals(uid)
            else flowOf(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _inspectedUserId = MutableStateFlow<String?>(null)
    val inspectedUserId: StateFlow<String?> = _inspectedUserId.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val inspectedUserProfile: StateFlow<RafaqatUser> = _inspectedUserId
        .flatMapLatest { uid ->
            if (!uid.isNullOrBlank()) repository.observeUserProfile(uid)
            else flowOf(RafaqatUser())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = RafaqatUser()
        )

    @OptIn(ExperimentalCoroutinesApi::class)
    val inspectedUserVideos: StateFlow<List<VideoPost>> = combine(
        _inspectedUserId.flatMapLatest { uid ->
            if (!uid.isNullOrBlank()) repository.observeUserVideos(uid)
            else flowOf(emptyList())
        },
        inspectedUserProfile,
        currentUserProfile,
        followingUserIds,
        followerUserIds,
        likedVideoIds,
        savedVideoIds,
        repostedVideoIds
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val videos = values[0] as List<VideoPost>
        val inspectedProfile = values[1] as RafaqatUser
        val currentUser = values[2] as RafaqatUser
        @Suppress("UNCHECKED_CAST")
        val followingIds = values[3] as Set<String>
        @Suppress("UNCHECKED_CAST")
        val followerIds = values[4] as Set<String>
        @Suppress("UNCHECKED_CAST")
        val likedIds = values[5] as Set<String>
        @Suppress("UNCHECKED_CAST")
        val savedIds = values[6] as Set<String>
        @Suppress("UNCHECKED_CAST")
        val repostedIds = values[7] as Set<String>

        val blocked = currentUser.privacySettings.blockedUserIds.toSet()
        val targetBlockedMe = inspectedProfile.privacySettings.blockedUserIds.contains(currentUser.uid)
        val isPrivateAcctLocked = inspectedProfile.privacySettings.isPrivateAccount &&
            inspectedProfile.uid.isNotBlank() &&
            !followingIds.contains(inspectedProfile.uid)
        if (targetBlockedMe || isPrivateAcctLocked) {
            emptyList()
        } else {
            videos.filter { video ->
                val notBlocked = !blocked.contains(video.userId)
                val privacyAllowed = when (video.privacy) {
                    "Only Me" -> false
                    "Followers" -> followingIds.contains(video.userId)
                    "Friends" -> followingIds.contains(video.userId) && followerIds.contains(video.userId)
                    else -> !video.isPrivate
                }
                notBlocked && privacyAllowed
            }.map { video ->
                video.copy(
                    isLikedByMe = likedIds.contains(video.id),
                    isSavedByMe = savedIds.contains(video.id),
                    isReposted = repostedIds.contains(video.id)
                )
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    private val rawInspectedReposts: Flow<List<VideoPost>> = _inspectedUserId
        .flatMapLatest { uid ->
            if (!uid.isNullOrBlank()) {
                flow {
                    emit(repository.fetchPublicInteractionVideos(uid, RafaqatTokConfig.COLLECTION_REPOSTS))
                }
            } else flowOf(emptyList())
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val rawInspectedSaves: Flow<List<VideoPost>> = combine(_inspectedUserId, inspectedUserProfile) { uid, profile ->
        uid to profile.privacySettings.savedVideosPrivacy
    }.flatMapLatest { (uid, privacy) ->
        if (!uid.isNullOrBlank() && privacy.equals("Everyone", ignoreCase = true)) {
            flow {
                emit(repository.fetchPublicInteractionVideos(uid, RafaqatTokConfig.COLLECTION_SAVES))
            }
        } else flowOf(emptyList())
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val rawInspectedLikes: Flow<List<VideoPost>> = combine(_inspectedUserId, inspectedUserProfile) { uid, profile ->
        uid to profile.privacySettings.likesPrivacy
    }.flatMapLatest { (uid, privacy) ->
        if (!uid.isNullOrBlank() && privacy.equals("Everyone", ignoreCase = true)) {
            flow {
                emit(repository.fetchPublicInteractionVideos(uid, RafaqatTokConfig.COLLECTION_LIKES))
            }
        } else flowOf(emptyList())
    }

    private fun bindInteractionVideoFlags(source: Flow<List<VideoPost>>): StateFlow<List<VideoPost>> =
        combine(source, currentUserProfile, likedVideoIds, savedVideoIds, repostedVideoIds) { list, currentUser, likedIds, savedIds, repostedIds ->
            val blocked = currentUser.privacySettings.blockedUserIds.toSet()
            list.filter { !blocked.contains(it.userId) }.map { video ->
                video.copy(
                    isLikedByMe = likedIds.contains(video.id),
                    isSavedByMe = savedIds.contains(video.id),
                    isReposted = repostedIds.contains(video.id)
                )
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val inspectedUserRepostedVideos: StateFlow<List<VideoPost>> = bindInteractionVideoFlags(rawInspectedReposts)
    val inspectedUserSavedVideos: StateFlow<List<VideoPost>> = bindInteractionVideoFlags(rawInspectedSaves)
    val inspectedUserLikedVideos: StateFlow<List<VideoPost>> = bindInteractionVideoFlags(rawInspectedLikes)

    private val _uploadProgress = MutableStateFlow<Int?>(null)
    val uploadProgress: StateFlow<Int?> = _uploadProgress.asStateFlow()

    private val _bannerMessage = MutableStateFlow<String?>(null)
    val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

    fun openUserProfile(targetUid: String) {
        if (targetUid.isNotBlank() && targetUid != _currentUserId.value) {
            _inspectedUserId.value = targetUid
            if (_isUserLoggedIn.value) {
                viewModelScope.launch {
                    repository.recordProfileView(targetUid, currentUserProfile.value)
                }
            }
        }
    }

    fun openVideoDeepLink(videoId: String, onVideoLoaded: (VideoPost) -> Unit) {
        viewModelScope.launch {
            val video = repository.fetchVideoById(videoId)
            if (video != null) {
                val me = currentUserProfile.value
                val blocked = me.privacySettings.blockedUserIds.toSet()
                val isOwner = video.userId == me.uid && me.uid.isNotBlank()
                val followingIds = followingUserIds.value
                val followerIds = followerUserIds.value
                val allowed = !blocked.contains(video.userId) && when (video.privacy) {
                    "Only Me" -> isOwner
                    "Followers" -> isOwner || followingIds.contains(video.userId)
                    "Friends" -> isOwner || (followingIds.contains(video.userId) && followerIds.contains(video.userId))
                    else -> !video.isPrivate || isOwner
                }
                if (allowed) {
                    onVideoLoaded(
                        video.copy(
                            isLikedByMe = likedVideoIds.value.contains(video.id),
                            isSavedByMe = savedVideoIds.value.contains(video.id),
                            isReposted = repostedVideoIds.value.contains(video.id)
                        )
                    )
                } else {
                    showBanner("This video is private or unavailable.")
                }
            } else {
                showBanner("Video not found or removed.")
            }
        }
    }

    fun closeInspectedProfile() {
        _inspectedUserId.value = null
    }

    fun showBanner(msg: String) {
        _bannerMessage.value = msg
    }

    fun dismissBanner() {
        _bannerMessage.value = null
    }

    fun signInWithCredential(credential: AuthCredential, context: Context? = null) {
        viewModelScope.launch {
            val deviceId = context?.let { SavedAccountsStore.getOrCreateInstallDeviceId(it) } ?: ""
            val result = repository.signInWithGoogleCredential(credential, deviceId)
            handleSignInResult(result, context, deviceId)
        }
    }

    fun completeExistingFirebaseSignIn(context: Context? = null) {
        viewModelScope.launch {
            val deviceId = context?.let { SavedAccountsStore.getOrCreateInstallDeviceId(it) } ?: ""
            val result = repository.syncSignedInFirebaseUser(deviceId)
            handleSignInResult(result, context, deviceId)
        }
    }

    private suspend fun handleSignInResult(
        result: Result<com.rafaqat.tok.data.model.RafaqatUser>,
        context: Context?,
        deviceId: String
    ) {
        result.onSuccess { signedUser ->
            if (context != null) {
                SavedAccountsStore.saveAccount(context, signedUser)
                val pendingInvite = SavedAccountsStore.getPendingInviteCode(context)
                if (pendingInvite.isNotBlank() && signedUser.referredByUid.isBlank()) {
                    repository.claimInviteCode(pendingInvite, deviceId).onSuccess { inviterName ->
                        SavedAccountsStore.clearPendingInviteCode(context)
                        showBanner("Signed in & linked to @$inviterName's invite!")
                        return
                    }.onFailure {
                        SavedAccountsStore.clearPendingInviteCode(context)
                    }
                }
            }
            showBanner("Signed in as ${signedUser.displayName.ifBlank { signedUser.email.ifBlank { "Creator" } }}!")
        }.onFailure { err ->
            showBanner("Sign in error: ${err.message ?: "Authentication failed"}")
        }
    }

    fun syncCloudAccount(context: Context? = null) {
        viewModelScope.launch {
            val deviceId = context?.let { SavedAccountsStore.getOrCreateInstallDeviceId(it) } ?: ""
            repository.syncCurrentUserFromServer(deviceId)
                .onSuccess { showBanner("Google account synced with Firebase!") }
                .onFailure { err -> showBanner("Sync failed: ${err.message ?: "Error"}") }
        }
    }

    fun logout(context: Context? = null) {
        viewModelScope.launch {
            repository.logout(context)
            showBanner("Signed out successfully.")
        }
    }

    fun deleteOwnAccount(context: Context? = null, onResult: (Result<Unit>) -> Unit = {}) {
        safeLaunch(
            onError = { err ->
                val msg = err.message ?: "Could not delete account."
                showBanner(msg)
                onResult(Result.failure(Exception(msg, err)))
            }
        ) {
            val result = repository.deleteOwnAccount(context)
            result.onSuccess {
                showBanner("Your Vibza account and data have been deleted.")
            }.onFailure { err ->
                showBanner(err.message ?: "Could not delete account.")
            }
            onResult(result)
        }
    }

    fun toggleFollow(targetUserId: String) {
        if (!_isUserLoggedIn.value) {
            showBanner("Please sign in with Google to follow creators.")
            return
        }
        if (targetUserId.isBlank() || targetUserId == _currentUserId.value) return
        viewModelScope.launch {
            repository.followUser(targetUserId).onFailure { err ->
                showBanner("Could not update follow: ${err.message ?: "Error"}")
            }
        }
    }

    fun toggleLike(videoId: String) {
        if (!_isUserLoggedIn.value) {
            showBanner("Please sign in with Google to like videos.")
            return
        }
        val currentLiked = likedVideoIds.value.contains(videoId)
        _optimisticLikeOverrides.value = _optimisticLikeOverrides.value + (videoId to !currentLiked)
        viewModelScope.launch {
            val res = repository.toggleLike(videoId)
            res.onSuccess { newLiked ->
                if (newLiked) {
                    _subcollectionLikedIds.value = _subcollectionLikedIds.value + videoId
                } else {
                    _subcollectionLikedIds.value = _subcollectionLikedIds.value - videoId
                }
                _optimisticLikeOverrides.value = _optimisticLikeOverrides.value - videoId
            }.onFailure { err ->
                _optimisticLikeOverrides.value = _optimisticLikeOverrides.value - videoId
                showBanner("Could not update like: ${err.message ?: "Error"}")
            }
        }
    }

    fun toggleSave(videoId: String) {
        if (!_isUserLoggedIn.value) {
            showBanner("Please sign in with Google to save videos.")
            return
        }
        val currentSaved = savedVideoIds.value.contains(videoId)
        _optimisticSaveOverrides.value = _optimisticSaveOverrides.value + (videoId to !currentSaved)
        viewModelScope.launch {
            val res = repository.toggleSave(videoId)
            res.onSuccess {
                _optimisticSaveOverrides.value = _optimisticSaveOverrides.value - videoId
            }.onFailure { err ->
                _optimisticSaveOverrides.value = _optimisticSaveOverrides.value - videoId
                showBanner("Could not update save: ${err.message ?: "Error"}")
            }
        }
    }

    fun recordVideoView(videoId: String) {
        if (videoId.isBlank() || !viewedSessionIds.add(videoId)) return
        viewModelScope.launch {
            repository.recordVideoView(videoId)
        }
    }

    fun observeComments(videoId: String): Flow<List<VideoComment>> {
        return repository.observeVideoComments(videoId)
    }

    fun addComment(videoId: String, text: String) {
        if (!_isUserLoggedIn.value) {
            showBanner("Please sign in with Google to comment.")
            return
        }
        viewModelScope.launch {
            repository.addVideoComment(videoId, text, currentUserProfile.value)
                .onFailure { err ->
                    showBanner(err.message ?: "Could not post comment")
                }
        }
    }

    fun updateProfile(
        displayName: String,
        username: String,
        bio: String,
        photoUrl: String?,
        context: Context? = null
    ) {
        viewModelScope.launch {
            repository.updateProfile(
                uid = repository.currentUserId,
                displayName = displayName,
                username = username,
                bio = bio,
                avatarUrl = photoUrl,
                context = context
            ).onSuccess {
                showBanner("Profile updated successfully!")
            }.onFailure { err ->
                showBanner("Could not update profile: ${err.message ?: "Error"}")
            }
        }
    }

    fun uploadVideo(
        context: Context,
        videoUri: Uri,
        caption: String,
        sound: SoundTrack,
        isPrivate: Boolean,
        allowComments: Boolean,
        privacy: String = if (isPrivate) "Only Me" else "Everyone",
        thumbnailUri: Uri? = null,
        saveToDevice: Boolean = false,
        onValidationFailed: () -> Unit = {},
        onStarted: () -> Unit
    ) {
        if (remoteConfig.value.isAppBlocked) {
            onValidationFailed()
            showBanner(remoteConfig.value.blockMessage)
            return
        }
        if (remoteConfig.value.disableVideoUploads) {
            onValidationFailed()
            showBanner("Video uploads are temporarily disabled by admin.")
            return
        }

        if (repository.isContentAbusive(caption)) {
            onValidationFailed()
            showBanner("⚠️ Community Notice: Caption contains restricted terms. Please revise.")
            return
        }

        _uploadProgress.value = 1
        onStarted()

        safeLaunch(
            onError = { err ->
                _uploadProgress.value = null
                showBanner("Upload failed: ${err.message ?: "Network error"}")
            }
        ) {
            try {
                val result = repository.uploadVideoToCloudinaryAndFirestore(
                    context = context,
                    videoUri = videoUri,
                    caption = caption,
                    sound = sound,
                    isPrivate = isPrivate,
                    allowComments = allowComments,
                    privacy = privacy,
                    thumbnailUri = thumbnailUri,
                    saveToDevice = saveToDevice,
                    onProgress = { pct ->
                        _uploadProgress.value = pct
                    }
                )
                result.onSuccess { outcome ->
                    val msg = when {
                        outcome.coinsEarned > 0L ->
                            "Video posted! +${outcome.coinsEarned} Coins earned (${outcome.dailyUploadCount}/3 today)"
                        outcome.dailyRewardCapReached ->
                            "Video posted! Daily 3/3 coin limit (150 Coins) already complete today."
                        outcome.skippedNonPublic ->
                            "Video posted! Set audience to Everyone to earn 50 upload Coins."
                        else -> "Clip posted to Vibza successfully!"
                    }
                    showBanner(msg)
                }.onFailure { err ->
                    showBanner("Upload failed: ${err.message ?: "Network error"}")
                }
            } finally {
                _uploadProgress.value = null
            }
        }
    }

    fun refreshCreators() {
        viewModelScope.launch {
            repository.refreshRegisteredUsers()
                .onSuccess { count ->
                    showBanner("Synced $count registered creators")
                }
                .onFailure { err ->
                    showBanner("Refresh failed: ${err.message ?: "Network error"}")
                }
        }
    }

    fun updatePrivacySettings(settings: UserPrivacySettings) {
        viewModelScope.launch {
            val res = repository.updatePrivacySettings(settings)
            res.onSuccess {
                showBanner("Privacy settings saved successfully")
            }.onFailure { err ->
                showBanner("Could not update privacy: ${err.message}")
            }
        }
    }

    fun blockUser(targetUid: String, targetUsername: String = "user") {
        viewModelScope.launch {
            val res = repository.blockUser(targetUid)
            res.onSuccess {
                showBanner("Blocked @$targetUsername")
            }.onFailure { err ->
                showBanner("Could not block user: ${err.message}")
            }
        }
    }

    fun unblockUser(targetUid: String, targetUsername: String = "user") {
        viewModelScope.launch {
            val res = repository.unblockUser(targetUid)
            res.onSuccess {
                showBanner("Unblocked @$targetUsername")
            }.onFailure { err ->
                showBanner("Could not unblock: ${err.message}")
            }
        }
    }

    fun toggleRepost(videoId: String) {
        if (!_isUserLoggedIn.value) {
            showBanner("Please sign in with Google to repost videos.")
            return
        }
        val currentReposted = repostedVideoIds.value.contains(videoId)
        _optimisticRepostOverrides.value = _optimisticRepostOverrides.value + (videoId to !currentReposted)
        viewModelScope.launch {
            val res = repository.toggleRepost(videoId)
            res.onSuccess { nowReposted ->
                _optimisticRepostOverrides.value = _optimisticRepostOverrides.value - videoId
                showBanner(if (nowReposted) "Video reposted to your profile" else "Removed from Reposts")
            }.onFailure { err ->
                _optimisticRepostOverrides.value = _optimisticRepostOverrides.value - videoId
                showBanner("Could not update repost: ${err.message ?: "Error"}")
            }
        }
    }

    fun deleteOwnVideo(videoId: String) {
        viewModelScope.launch {
            repository.deleteOwnVideo(videoId)
                .onSuccess { showBanner("Video deleted") }
                .onFailure { err -> showBanner("Delete failed: ${err.message ?: "Error"}") }
        }
    }

    fun togglePinVideo(videoId: String, pinned: Boolean) {
        viewModelScope.launch {
            repository.togglePinOwnVideo(videoId, pinned)
                .onSuccess { showBanner(if (pinned) "Video pinned to profile" else "Video unpinned") }
                .onFailure { err -> showBanner("Pin failed: ${err.message ?: "Error"}") }
        }
    }

    fun reportVideo(videoId: String, reportedUid: String, reason: String) {
        if (!_isUserLoggedIn.value) {
            showBanner("Please sign in to report videos.")
            return
        }
        viewModelScope.launch {
            repository.reportVideo(videoId, reportedUid, reason)
                .onSuccess { showBanner("Report submitted. Thank you for keeping Vibza safe.") }
                .onFailure { err -> showBanner("Report failed: ${err.message ?: "Error"}") }
        }
    }

    fun markNotificationsRead() {
        val uid = _currentUserId.value
        if (uid.isBlank()) return
        viewModelScope.launch {
            repository.markNotificationsRead(uid)
        }
    }

    fun observeMessages(chatId: String): Flow<List<DirectMessage>> {
        return repository.observeChatMessages(chatId)
    }

    fun sendDirectMessage(targetUid: String, text: String, onResult: (Result<String>) -> Unit = {}) {
        if (!_isUserLoggedIn.value) {
            val err = Exception("Please sign in with Google to send messages.")
            showBanner(err.message ?: "")
            onResult(Result.failure(err))
            return
        }
        val isMutualFriend = followingUserIds.value.contains(targetUid) && followerUserIds.value.contains(targetUid)
        safeLaunch(
            onError = { err ->
                val msg = err.message ?: "Could not send message"
                showBanner(msg)
                onResult(Result.failure(Exception(msg, err)))
            }
        ) {
            val res = repository.sendDirectMessage(
                targetUid = targetUid,
                text = text,
                senderUser = currentUserProfile.value,
                isMutualFriend = isMutualFriend
            )
            res.onFailure { err ->
                showBanner(err.message ?: "Could not send message")
            }
            onResult(res)
        }
    }

    fun activateProfileBooster(onComplete: (Result<Long>) -> Unit = {}) {
        if (!_isUserLoggedIn.value) {
            val err = Exception("Please sign in with Google first.")
            showBanner(err.message ?: "")
            onComplete(Result.failure(err))
            return
        }
        val user = currentUserProfile.value
        val publicVideos = userVideos.value.filter { !it.isPrivate }
        val totalViews = publicVideos.sumOf { it.viewsCount }
        val totalLikes = maxOf(user.totalLikes, publicVideos.sumOf { it.likesCount })
        safeLaunch(
            onError = { err ->
                val msg = err.message ?: "Could not activate booster"
                showBanner(msg)
                onComplete(Result.failure(Exception(msg, err)))
            }
        ) {
            val res = repository.activateProfileBooster(
                totalViews = totalViews,
                totalLikes = totalLikes,
                followersCount = user.followersCount
            )
            res.onSuccess {
                showBanner("24h Profile All-Videos Booster is now LIVE!")
            }.onFailure { err ->
                showBanner(err.message ?: "Could not activate booster")
            }
            onComplete(res)
        }
    }

    fun claimRewardedAdBonus(onComplete: (Result<Long>) -> Unit = {}) {
        if (!_isUserLoggedIn.value) {
            val err = Exception("Please sign in with Google first.")
            showBanner(err.message ?: "")
            onComplete(Result.failure(err))
            return
        }
        safeLaunch(
            onError = { err ->
                val msg = err.message ?: "Could not credit ad reward."
                showBanner(msg)
                onComplete(Result.failure(Exception(msg, err)))
            }
        ) {
            val res = repository.claimRewardedAdCoins(com.rafaqat.tok.config.AdMobConfig.REWARDED_AD_COINS_BONUS)
            res.onSuccess {
                showBanner("Reward earned: +${com.rafaqat.tok.config.AdMobConfig.REWARDED_AD_COINS_BONUS} Studio Credits!")
            }.onFailure { err ->
                showBanner(err.message ?: "Could not credit ad reward.")
            }
            onComplete(res)
        }
    }

    fun applyForMonetization(onComplete: (Result<Unit>) -> Unit = {}) {
        if (!_isUserLoggedIn.value) {
            val err = Exception("Please sign in with Google first.")
            showBanner(err.message ?: "")
            onComplete(Result.failure(err))
            return
        }
        safeLaunch(
            onError = { err ->
                val msg = err.message ?: "Could not submit monetization application"
                showBanner(msg)
                onComplete(Result.failure(Exception(msg, err)))
            }
        ) {
            val res = repository.applyForMonetization()
            res.onSuccess {
                showBanner("Monetization application submitted for Admin review!")
            }.onFailure { err ->
                showBanner(err.message ?: "Could not submit monetization application")
            }
            onComplete(res)
        }
    }

    fun submitMonetizationWithdraw(
        amountPkr: Long,
        method: String,
        accountPhone: String,
        accountTitle: String,
        onComplete: (Result<Unit>) -> Unit = {}
    ) {
        if (!_isUserLoggedIn.value) {
            val err = Exception("Please sign in with Google first.")
            showBanner(err.message ?: "")
            onComplete(Result.failure(err))
            return
        }
        safeLaunch(
            onError = { err ->
                val msg = err.message ?: "Withdrawal failed"
                showBanner(msg)
                onComplete(Result.failure(Exception(msg, err)))
            }
        ) {
            val res = repository.submitMonetizationWithdraw(
                amountPkr = amountPkr,
                method = method,
                accountPhone = accountPhone,
                accountTitle = accountTitle
            )
            res.onSuccess {
                showBanner("Monetization withdrawal request submitted for review!")
            }.onFailure { err ->
                showBanner(err.message ?: "Withdrawal failed")
            }
            onComplete(res)
        }
    }

    fun claimInviteCode(
        rawCode: String,
        context: Context,
        onComplete: (Result<String>) -> Unit = {}
    ) {
        if (!_isUserLoggedIn.value) {
            val err = Exception("Please sign in with Google first.")
            showBanner(err.message ?: "")
            onComplete(Result.failure(err))
            return
        }
        val deviceId = SavedAccountsStore.getOrCreateInstallDeviceId(context)
        safeLaunch(
            onError = { err ->
                val msg = err.message ?: "Could not claim invite code."
                showBanner(msg)
                onComplete(Result.failure(Exception(msg, err)))
            }
        ) {
            val res = repository.claimInviteCode(rawCode, deviceId)
            res.onSuccess { inviterUsername ->
                SavedAccountsStore.clearPendingInviteCode(context)
                showBanner("Invite linked to @$inviterUsername! Publish 1 clip to verify.")
            }.onFailure { err ->
                showBanner(err.message ?: "Could not claim invite code.")
            }
            onComplete(res)
        }
    }
}
