package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.SeedData
import com.example.data.model.BlockedUser
import com.example.data.model.ChallengeEntity
import com.example.data.model.ChatThreadEntity
import com.example.data.model.CommentEntity
import com.example.data.model.MessageEntity
import com.example.data.model.NotificationEntity
import com.example.data.model.PollEntity
import com.example.data.model.PollVoteEntity
import com.example.data.model.PostEntity
import com.example.data.model.SquadEntity
import com.example.data.model.SquadMemberEntity
import com.example.data.model.StoryEntity
import com.example.data.model.UserAccount
import com.example.data.model.UserReport
import com.example.data.remote.FirestoreRepository
import com.example.data.remote.unwrapFirestoreError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class SquadXTab(val label: String) {
    HOME("Home"),
    SQUADS("Squads"),
    CHATS("Chats"),
    EXPLORE("Explore"),
    PROFILE("Profile"),
}

sealed interface CallOverlayState {
    data class Active(
        val title: String,
        val subtitle: String,
        val isVideo: Boolean,
        val isMuted: Boolean = false,
        val isCameraOn: Boolean = true,
        val isScreenSharing: Boolean = false,
        val startedAtMillis: Long = System.currentTimeMillis(),
    ) : CallOverlayState
}

@OptIn(ExperimentalCoroutinesApi::class)
class SquadXViewModel(
    private val repo: FirestoreRepository,
    private val currentUserId: String,
) : ViewModel() {

    private val _selectedTab = MutableStateFlow(SquadXTab.HOME)
    val selectedTab: StateFlow<SquadXTab> = _selectedTab.asStateFlow()

    private val _activeChatThreadId = MutableStateFlow<String?>(null)
    val activeChatThreadId: StateFlow<String?> = _activeChatThreadId.asStateFlow()

    private val _activeSquadDetailId = MutableStateFlow<String?>(null)
    val activeSquadDetailId: StateFlow<String?> = _activeSquadDetailId.asStateFlow()

    private val _showNotifications = MutableStateFlow(false)
    val showNotifications: StateFlow<Boolean> = _showNotifications.asStateFlow()

    private val _callOverlay = MutableStateFlow<CallOverlayState.Active?>(null)
    val callOverlay: StateFlow<CallOverlayState.Active?> = _callOverlay.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    private fun <T> Flow<T>.guardStream(fallback: T): Flow<T> = catch { error ->
        val fsError = unwrapFirestoreError(error)
        if (fsError == null && error is CancellationException) throw error
        emit(fallback)
    }

    val currentUser: StateFlow<UserAccount?> = repo.observeCurrentUser(currentUserId)
        .guardStream(null)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val allUsers: StateFlow<List<UserAccount>> = repo.observePublicProfiles(currentUserId)
        .guardStream(emptyList())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val squads: StateFlow<List<SquadEntity>> = repo.observeSquads(currentUserId)
        .guardStream(emptyList())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val memberships: StateFlow<List<SquadMemberEntity>> = repo.observeMemberships(currentUserId)
        .guardStream(emptyList())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val chatThreads: StateFlow<List<ChatThreadEntity>> = repo.observeThreads(currentUserId)
        .guardStream(emptyList())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val stories: StateFlow<List<StoryEntity>> = repo.observeStories(currentUserId)
        .guardStream(emptyList())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val posts: StateFlow<List<PostEntity>> = repo.observePosts(currentUserId)
        .guardStream(emptyList())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val polls: StateFlow<List<PollEntity>> = repo.observePolls(currentUserId)
        .guardStream(emptyList())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val pollVotes: StateFlow<List<PollVoteEntity>> = polls
        .flatMapLatest { list ->
            if (list.isEmpty()) flowOf(emptyList())
            else combine(list.map { poll -> repo.observePollVotes(currentUserId, poll.id).guardStream(emptyList()) }) { arrays ->
                arrays.flatMap { it }
            }
        }
        .guardStream(emptyList())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val challenges: StateFlow<List<ChallengeEntity>> = repo.observeChallengeProgress(currentUserId)
        .map { progressMap ->
            SeedData.challenges().map { ch ->
                val saved = progressMap[ch.id]
                if (saved != null) {
                    ch.copy(
                        joinedByMe = saved.joined,
                        progressPercent = saved.progressPercent.toInt(),
                    )
                } else {
                    ch
                }
            }
        }
        .guardStream(SeedData.challenges())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), SeedData.challenges())

    val notifications: StateFlow<List<NotificationEntity>> = repo.observeNotifications(currentUserId)
        .guardStream(emptyList())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val reports: StateFlow<List<UserReport>> = repo.observeReports(currentUserId)
        .guardStream(emptyList())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val followingIds: StateFlow<Set<String>> = repo.observeFollowingIds(currentUserId)
        .guardStream(emptySet())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    val followersCount: StateFlow<Int> = MutableStateFlow(0).asStateFlow()

    val blockedUsers: StateFlow<List<BlockedUser>> = repo.observeBlocked(currentUserId)
        .guardStream(emptyList())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    fun selectTab(tab: SquadXTab) {
        _selectedTab.value = tab
    }

    fun openChat(threadId: String) {
        _activeChatThreadId.value = threadId
    }

    fun closeChat() {
        _activeChatThreadId.value = null
    }

    fun openSquadDetail(squadId: String) {
        _activeSquadDetailId.value = squadId
    }

    fun closeSquadDetail() {
        _activeSquadDetailId.value = null
    }

    fun setShowNotifications(show: Boolean) {
        _showNotifications.value = show
    }

    fun observeMessages(threadId: String): Flow<List<MessageEntity>> =
        repo.observeMessages(currentUserId, threadId).guardStream(emptyList())

    fun observeComments(postId: String): Flow<List<CommentEntity>> =
        repo.observeComments(currentUserId, postId).guardStream(emptyList())

    fun resetNavigationState() {
        _activeChatThreadId.value = null
        _activeSquadDetailId.value = null
        _showNotifications.value = false
        _callOverlay.value = null
        _selectedTab.value = SquadXTab.HOME
    }

    fun updateProfile(
        displayName: String,
        username: String,
        bio: String,
        avatarUri: String?,
        onDone: (Boolean) -> Unit,
    ) {
        viewModelScope.launch {
            repo.updateProfile(displayName, username, bio, avatarUri)
                .onSuccess {
                    toast("Profile updated")
                    onDone(true)
                }
                .onFailure {
                    toast(it.message ?: "Could not update profile")
                    onDone(false)
                }
        }
    }

    fun updateSettings(transform: (UserAccount) -> UserAccount) {
        val user = currentUser.value ?: return
        viewModelScope.launch {
            repo.updateSettings(transform(user))
                .onFailure { toast(it.message ?: "Could not save settings") }
        }
    }

    fun createSquad(
        name: String,
        description: String,
        category: String,
        isPrivate: Boolean,
        onCreated: (SquadEntity) -> Unit,
    ) {
        val user = currentUser.value ?: return
        viewModelScope.launch {
            repo.createSquad(user, name, description, category, isPrivate)
                .onSuccess {
                    toast("Squad '${it.name}' created! +60 XP")
                    onCreated(it)
                }
                .onFailure { toast(it.message ?: "Could not create squad") }
        }
    }

    fun joinSquad(squad: SquadEntity) {
        viewModelScope.launch {
            repo.joinSquad(squad)
                .onSuccess { toast("Joined ${squad.name}! +25 XP") }
                .onFailure { toast(it.message ?: "Failed to join squad") }
        }
    }

    fun leaveSquad(squadId: String) {
        viewModelScope.launch {
            repo.leaveSquad(squadId)
                .onSuccess { toast("Left squad") }
                .onFailure { toast(it.message ?: "Could not leave squad") }
        }
    }

    fun joinByInviteCode(code: String, onSuccess: (SquadEntity) -> Unit) {
        viewModelScope.launch {
            repo.joinByInviteCode(code)
                .onSuccess {
                    toast("Joined ${it.name} via invite!")
                    onSuccess(it)
                }
                .onFailure { toast(it.message ?: "Invalid invite code") }
        }
    }

    fun setMemberRole(squadId: String, userId: String, role: String) {
        viewModelScope.launch {
            repo.setMemberRole(squadId, userId, role)
                .onSuccess { toast("Role updated to $role") }
                .onFailure { toast(it.message ?: "Only the squad admin can update roles") }
        }
    }

    fun removeSquadMember(squadId: String, userId: String) {
        viewModelScope.launch {
            repo.removeSquadMember(squadId, userId)
                .onSuccess { toast("Member removed") }
                .onFailure { toast(it.message ?: "Only the squad admin can remove members") }
        }
    }

    fun openDirectChat(peer: UserAccount) {
        viewModelScope.launch {
            repo.openOrCreateDirectThread(peer)
                .onSuccess { threadId ->
                    _activeSquadDetailId.value = null
                    _selectedTab.value = SquadXTab.CHATS
                    _activeChatThreadId.value = threadId
                }
                .onFailure { toast(it.message ?: "Could not open chat") }
        }
    }

    fun openSquadChat(squad: SquadEntity) {
        viewModelScope.launch {
            repo.openOrCreateSquadThread(squad)
                .onSuccess { threadId ->
                    _activeSquadDetailId.value = null
                    _selectedTab.value = SquadXTab.CHATS
                    _activeChatThreadId.value = threadId
                }
                .onFailure { toast(it.message ?: "Join the squad first to access group chat") }
        }
    }

    fun sendMessage(
        threadId: String,
        text: String,
        messageType: String = "TEXT",
        mediaUri: String? = null,
        voiceDurationSec: Int = 0,
        replyToId: String? = null,
        replyPreview: String? = null,
    ) {
        val user = currentUser.value ?: return
        viewModelScope.launch {
            repo.sendMessage(threadId, user, text, messageType, mediaUri, voiceDurationSec, replyToId, replyPreview)
                .onFailure { toast(it.message ?: "Message failed to send") }
        }
    }

    fun toggleReaction(threadId: String, message: MessageEntity, emoji: String) {
        viewModelScope.launch {
            repo.toggleMessageReaction(threadId, message, emoji)
                .onFailure { toast(it.message ?: "Could not react to message") }
        }
    }

    fun forwardMessage(source: MessageEntity, targetThread: ChatThreadEntity) {
        val user = currentUser.value ?: return
        viewModelScope.launch {
            repo.sendMessage(
                threadId = targetThread.id,
                sender = user,
                text = source.text,
                messageType = source.messageType,
                mediaUri = source.mediaUri,
                voiceDurationSec = source.voiceDurationSec,
                forwardedFrom = source.senderName,
            )
                .onSuccess { toast("Forwarded to ${targetThread.title}") }
                .onFailure { toast(it.message ?: "Forward failed") }
        }
    }

    fun deleteMessage(threadId: String, messageId: String) {
        viewModelScope.launch {
            repo.deleteMessage(threadId, messageId)
                .onSuccess { toast("Message deleted") }
                .onFailure { toast(it.message ?: "Could not delete message") }
        }
    }

    fun createStory(caption: String, mediaUri: String?) {
        val user = currentUser.value ?: return
        viewModelScope.launch {
            repo.createStory(user, caption, mediaUri)
                .onSuccess { toast("Story posted! +20 XP") }
                .onFailure { toast(it.message ?: "Could not post story") }
        }
    }

    fun markStoryViewed(storyId: String) {
        viewModelScope.launch { repo.markStoryViewed(storyId) }
    }

    fun createPost(content: String, squad: SquadEntity?, mediaUri: String?, onDone: () -> Unit) {
        val user = currentUser.value ?: return
        viewModelScope.launch {
            repo.createPost(user, content, squad, mediaUri)
                .onSuccess {
                    toast("Post shared! +30 XP")
                    onDone()
                }
                .onFailure { toast(it.message ?: "Could not publish post") }
        }
    }

    fun toggleLike(post: PostEntity) {
        viewModelScope.launch {
            repo.toggleLike(post)
                .onFailure { toast(it.message ?: "Could not update like") }
        }
    }

    fun addComment(postId: String, text: String) {
        val user = currentUser.value ?: return
        viewModelScope.launch {
            repo.addComment(postId, user, text)
                .onSuccess { toast("Comment added") }
                .onFailure { toast(it.message ?: "Could not post comment") }
        }
    }

    fun recordPostShare(postId: String) {
        viewModelScope.launch { repo.incrementShare(postId) }
    }

    fun createPoll(
        question: String,
        options: List<String>,
        squad: SquadEntity?,
        anonymous: Boolean,
        multipleChoice: Boolean,
        onDone: () -> Unit,
    ) {
        val user = currentUser.value ?: return
        viewModelScope.launch {
            repo.createPoll(user, question, options, squad, anonymous, multipleChoice)
                .onSuccess {
                    toast("Poll published! +25 XP")
                    onDone()
                }
                .onFailure { toast(it.message ?: "Check poll details") }
        }
    }

    fun votePoll(poll: PollEntity, optionIndex: Int) {
        viewModelScope.launch {
            repo.votePoll(poll, optionIndex, pollVotes.value)
                .onFailure { toast(it.message ?: "Could not record vote") }
        }
    }

    fun toggleChallenge(challenge: ChallengeEntity) {
        viewModelScope.launch {
            repo.toggleChallengeProgress(
                challengeId = challenge.id,
                title = challenge.title,
                rewardPoints = challenge.rewardPoints,
                currentlyJoined = challenge.joinedByMe,
                currentPct = challenge.progressPercent,
            )
                .onSuccess {
                    if (challenge.joinedByMe) toast("Progress logged for ${challenge.title}!")
                    else toast("Joined ${challenge.title}! +15 XP")
                }
                .onFailure { toast(it.message ?: "Could not update challenge") }
        }
    }

    fun awardGamePoints(points: Int, gameTitle: String) {
        viewModelScope.launch {
            repo.addPoints(points, "$gameTitle Reward", "Earned +$points XP playing $gameTitle.")
                .onSuccess { toast("+$points XP from $gameTitle!") }
                .onFailure { toast(it.message ?: "Could not save points") }
        }
    }

    fun toggleFollow(targetUserId: String) {
        if (targetUserId == currentUserId) return
        val currently = targetUserId in followingIds.value
        viewModelScope.launch {
            repo.toggleFollow(targetUserId, currently)
                .onSuccess { toast(if (currently) "Unfollowed" else "Following! +10 XP") }
                .onFailure { toast(it.message ?: "Could not update follow state") }
        }
    }

    fun toggleBlock(target: UserAccount) {
        val isBlocked = blockedUsers.value.any { it.blockedId == target.id }
        viewModelScope.launch {
            repo.toggleBlock(target.id, isBlocked)
                .onSuccess {
                    toast(if (isBlocked) "Unblocked @${target.username}" else "Blocked @${target.username}")
                }
                .onFailure { toast(it.message ?: "Could not update block list") }
        }
    }

    fun reportUser(target: UserAccount, reason: String, details: String) {
        viewModelScope.launch {
            repo.reportUser(target, reason, details)
                .onSuccess { toast("Report sent for moderation") }
                .onFailure { toast(it.message ?: "Could not submit report") }
        }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch { repo.markNotificationRead(id) }
    }

    fun markAllNotificationsRead() {
        val unreadIds = notifications.value.filter { !it.read }.map { it.id }
        if (unreadIds.isEmpty()) return
        viewModelScope.launch {
            repo.markAllNotificationsRead(unreadIds)
                .onSuccess { toast("All notifications marked read") }
        }
    }

    // Local Call Lounge overlay
    fun startCall(title: String, subtitle: String, isVideo: Boolean) {
        _callOverlay.value = CallOverlayState.Active(
            title = title,
            subtitle = subtitle,
            isVideo = isVideo,
            isCameraOn = isVideo,
        )
    }

    fun updateCallState(transform: (CallOverlayState.Active) -> CallOverlayState.Active) {
        val current = _callOverlay.value ?: return
        _callOverlay.value = transform(current)
    }

    fun endCall() {
        _callOverlay.value = null
        toast("Call ended")
    }

    fun toast(message: String) {
        _snackbarEvents.tryEmit(message)
    }
}
