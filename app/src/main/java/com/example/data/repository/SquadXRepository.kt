package com.example.data.repository

import android.util.Base64
import com.example.data.local.SeedData
import com.example.data.local.SessionStore
import com.example.data.local.SquadXDao
import com.example.data.model.BlockedUser
import com.example.data.model.ChallengeEntity
import com.example.data.model.ChatThreadEntity
import com.example.data.model.CommentEntity
import com.example.data.model.FollowRelation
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
import com.example.data.model.toggleReaction
import com.example.util.generateInviteCode
import com.example.util.sanitizeUsername
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.UUID

class SquadXRepository(
    private val dao: SquadXDao,
    private val sessionStore: SessionStore,
) {
    val activeUserIdFlow: Flow<String?> = sessionStore.activeUserIdFlow
    val allUsersFlow: Flow<List<UserAccount>> = dao.observeAllUsers()
    val allSquadsFlow: Flow<List<SquadEntity>> = dao.observeAllSquads()
    val allMembershipsFlow: Flow<List<SquadMemberEntity>> = dao.observeAllMemberships()
    val chatThreadsFlow: Flow<List<ChatThreadEntity>> = dao.observeChatThreads()
    val storiesFlow: Flow<List<StoryEntity>> = dao.observeStories()
    val postsFlow: Flow<List<PostEntity>> = dao.observePosts()
    val pollsFlow: Flow<List<PollEntity>> = dao.observePolls()
    val pollVotesFlow: Flow<List<PollVoteEntity>> = dao.observeAllPollVotes()
    val challengesFlow: Flow<List<ChallengeEntity>> = dao.observeChallenges()
    val notificationsFlow: Flow<List<NotificationEntity>> = dao.observeNotifications()
    val reportsFlow: Flow<List<UserReport>> = dao.observeReports()

    fun observeUser(userId: String): Flow<UserAccount?> = dao.observeUser(userId)
    fun observeFollowing(userId: String): Flow<List<FollowRelation>> = dao.observeFollowing(userId)
    fun observeFollowers(userId: String): Flow<List<FollowRelation>> = dao.observeFollowers(userId)
    fun observeBlocked(userId: String): Flow<List<BlockedUser>> = dao.observeBlocked(userId)
    fun observeMessages(threadId: String): Flow<List<MessageEntity>> = dao.observeMessages(threadId)
    fun observeComments(postId: String): Flow<List<CommentEntity>> = dao.observeComments(postId)
    fun observeSquadMembers(squadId: String): Flow<List<SquadMemberEntity>> = dao.observeSquadMembers(squadId)

    suspend fun ensureSeeded() {
        if (dao.countUsers() == 0) {
            dao.insertUsers(SeedData.users())
            dao.insertSquads(SeedData.squads())
            dao.insertMembers(SeedData.memberships())
            dao.insertThreads(SeedData.threads())
            dao.insertMessages(SeedData.messages())
            dao.insertStories(SeedData.stories())
            dao.insertPosts(SeedData.posts())
            dao.insertComments(SeedData.comments())
            dao.insertPolls(SeedData.polls())
            dao.insertPollVotes(SeedData.pollVotes())
            dao.insertChallenges(SeedData.challenges())
        }
    }

    private fun newSalt(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    private fun hashPassword(password: String, salt: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        val digest = md.digest("$salt:$password".toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(digest, Base64.NO_WRAP)
    }

    suspend fun register(
        displayName: String,
        rawUsername: String,
        email: String,
        password: String,
        avatarUri: String? = null,
    ): Result<UserAccount> {
        val cleanName = displayName.trim()
        val username = sanitizeUsername(rawUsername)
        val cleanEmail = email.trim().lowercase()
        if (cleanName.length < 2) return Result.failure(IllegalArgumentException("Enter your display name."))
        if (username.length < 3) return Result.failure(IllegalArgumentException("Username must be at least 3 characters."))
        if (!cleanEmail.contains("@")) return Result.failure(IllegalArgumentException("Enter a valid email address."))
        if (password.length < 6) return Result.failure(IllegalArgumentException("Password must be at least 6 characters."))
        if (dao.getUserByUsername(username) != null) {
            return Result.failure(IllegalArgumentException("That @username is already taken."))
        }
        if (dao.getUserByEmail(cleanEmail) != null) {
            return Result.failure(IllegalArgumentException("An account with this email already exists."))
        }

        val salt = newSalt()
        val uid = "u_${UUID.randomUUID().toString().take(8)}"
        val accents = listOf(0xFFA855F7, 0xFF00E5FF, 0xFFEC4899, 0xFF38BDF8, 0xFF22C55E)
        val account = UserAccount(
            id = uid,
            username = username,
            displayName = cleanName,
            email = cleanEmail,
            passwordHash = hashPassword(password, salt),
            passwordSalt = salt,
            bio = "SquadX member exploring communities, polls & late-night games.",
            avatarUri = avatarUri,
            accentHex = accents[kotlin.math.abs(username.hashCode()) % accents.size],
            online = true,
            points = 150,
        )
        dao.upsertUser(account)
        // Auto-join flagship public squad & seed starter notifications
        dao.upsertMember(SquadMemberEntity("sq_cyber", uid, "MEMBER"))
        dao.updateSquadMemberCount("sq_cyber", 1)
        dao.insertNotifications(SeedData.notifications(uid))
        dao.insertFollow(FollowRelation(uid, "u_aria"))
        dao.insertFollow(FollowRelation(uid, "u_kai"))
        sessionStore.setActiveUserId(uid)
        return Result.success(account)
    }

    suspend fun login(identifier: String, password: String): Result<UserAccount> {
        val clean = identifier.trim()
        if (clean.isEmpty() || password.isEmpty()) {
            return Result.failure(IllegalArgumentException("Enter your username/email and password."))
        }
        val user = if (clean.contains("@")) dao.getUserByEmail(clean)
        else dao.getUserByUsername(sanitizeUsername(clean))
        if (user == null) {
            return Result.failure(IllegalArgumentException("Account not found. Check your credentials or sign up."))
        }
        if (user.passwordSalt.isBlank() || user.passwordHash != hashPassword(password, user.passwordSalt)) {
            return Result.failure(IllegalArgumentException("Incorrect password. Please try again."))
        }
        sessionStore.setActiveUserId(user.id)
        return Result.success(user)
    }

    suspend fun signOut() {
        sessionStore.setActiveUserId(null)
    }

    suspend fun updateProfile(
        userId: String,
        displayName: String,
        rawUsername: String,
        bio: String,
        avatarUri: String?,
    ): Result<UserAccount> {
        val existing = dao.getUserById(userId)
            ?: return Result.failure(IllegalStateException("Profile not found."))
        val username = sanitizeUsername(rawUsername)
        if (displayName.trim().length < 2) {
            return Result.failure(IllegalArgumentException("Display name must be at least 2 characters."))
        }
        if (username.length < 3) {
            return Result.failure(IllegalArgumentException("Username must be at least 3 characters."))
        }
        val taken = dao.getUserByUsername(username)
        if (taken != null && taken.id != userId) {
            return Result.failure(IllegalArgumentException("@$username is already claimed by another user."))
        }
        val updated = existing.copy(
            displayName = displayName.trim(),
            username = username,
            bio = bio.trim().take(180),
            avatarUri = avatarUri,
        )
        dao.updateUser(updated)
        return Result.success(updated)
    }

    suspend fun updateSettings(user: UserAccount) {
        dao.updateUser(user)
    }

    // Squads
    suspend fun createSquad(
        creator: UserAccount,
        name: String,
        description: String,
        category: String,
        privateSquad: Boolean,
    ): Result<SquadEntity> {
        val cleanName = name.trim()
        if (cleanName.length < 3) return Result.failure(IllegalArgumentException("Squad name must be at least 3 characters."))
        val handle = sanitizeUsername(cleanName.replace(" ", "_")).take(18).ifEmpty { "squad" }
        val squadId = "sq_${UUID.randomUUID().toString().take(8)}"
        val coverKey = when (category) {
            "Gaming" -> "gaming"
            "Music" -> "music"
            "Creators" -> "creators"
            else -> "hero"
        }
        val accent = when (category) {
            "Gaming" -> 0xFFA855F7
            "Music" -> 0xFF00E5FF
            "Creators" -> 0xFFEC4899
            else -> 0xFF38BDF8
        }
        val squad = SquadEntity(
            id = squadId,
            name = cleanName,
            handle = handle,
            description = description.trim().ifEmpty { "New $category community on SquadX." },
            category = category,
            coverKey = coverKey,
            privateSquad = privateSquad,
            inviteCode = generateInviteCode(cleanName),
            creatorId = creator.id,
            memberCount = 1,
            accentHex = accent,
        )
        dao.insertSquad(squad)
        dao.upsertMember(SquadMemberEntity(squadId, creator.id, "ADMIN"))
        // Create linked group chat thread immediately
        val thread = ChatThreadEntity(
            id = "th_$squadId",
            groupChat = true,
            squadId = squadId,
            title = cleanName,
            subtitle = if (privateSquad) "Private squad · 1 online" else "Public squad · 1 online",
            peerUserId = null,
            coverKey = coverKey,
            accentHex = accent,
            lastMessage = "${creator.displayName} created $cleanName",
            lastMessageAt = System.currentTimeMillis(),
        )
        dao.upsertThread(thread)
        dao.insertMessage(
            MessageEntity(
                id = "m_${UUID.randomUUID().toString().take(8)}",
                threadId = thread.id,
                senderId = creator.id,
                senderName = creator.displayName,
                text = "Welcome to $cleanName! Share your invite link or QR code to bring the squad in.",
                messageType = "SYSTEM",
            )
        )
        dao.addPoints(creator.id, 60)
        return Result.success(squad)
    }

    suspend fun joinSquad(squad: SquadEntity, user: UserAccount): Result<Unit> {
        val current = dao.observeSquadMembers(squad.id).first()
        if (current.any { it.userId == user.id }) return Result.success(Unit)
        dao.upsertMember(SquadMemberEntity(squad.id, user.id, "MEMBER"))
        dao.updateSquadMemberCount(squad.id, 1)
        val existingThread = dao.getThreadBySquadId(squad.id)
        if (existingThread == null) {
            dao.upsertThread(
                ChatThreadEntity(
                    id = "th_${squad.id}",
                    groupChat = true,
                    squadId = squad.id,
                    title = squad.name,
                    subtitle = "${squad.category} · Squad chat",
                    peerUserId = null,
                    coverKey = squad.coverKey,
                    accentHex = squad.accentHex,
                    lastMessage = "${user.displayName} joined the squad!",
                    lastMessageAt = System.currentTimeMillis(),
                )
            )
        }
        dao.insertNotification(
            NotificationEntity(
                id = "n_${UUID.randomUUID().toString().take(8)}",
                recipientId = user.id,
                type = "INVITE",
                title = "Joined ${squad.name}",
                body = "Say hi in the group chat and check out active polls.",
                targetId = squad.id,
            )
        )
        dao.addPoints(user.id, 25)
        return Result.success(Unit)
    }

    suspend fun leaveSquad(squadId: String, userId: String) {
        dao.removeMember(squadId, userId)
        dao.updateSquadMemberCount(squadId, -1)
    }

    suspend fun joinByInviteCode(code: String, user: UserAccount): Result<SquadEntity> {
        val clean = code.trim().uppercase()
        val squad = dao.getSquadByInviteCode(clean)
            ?: return Result.failure(IllegalArgumentException("No squad found for invite code '$clean'."))
        joinSquad(squad, user)
        return Result.success(squad)
    }

    suspend fun setMemberRole(squadId: String, userId: String, role: String) {
        dao.updateMemberRole(squadId, userId, role)
    }

    suspend fun removeSquadMember(squadId: String, userId: String) {
        dao.removeMember(squadId, userId)
        dao.updateSquadMemberCount(squadId, -1)
    }

    // Messaging
    suspend fun openOrCreateDirectThread(peer: UserAccount): ChatThreadEntity {
        val existing = dao.getDirectThreadByPeer(peer.id)
        if (existing != null) return existing
        val thread = ChatThreadEntity(
            id = "th_dm_${peer.id}",
            groupChat = false,
            squadId = null,
            title = peer.displayName,
            subtitle = "@${peer.username} · ${if (peer.online) "Online" else "Away"}",
            peerUserId = peer.id,
            coverKey = null,
            accentHex = peer.accentHex,
            lastMessage = "Say hello to ${peer.displayName}",
            lastMessageAt = System.currentTimeMillis(),
        )
        dao.upsertThread(thread)
        return thread
    }

    suspend fun openOrCreateSquadThread(squad: SquadEntity): ChatThreadEntity {
        val existing = dao.getThreadBySquadId(squad.id)
        if (existing != null) return existing
        val thread = ChatThreadEntity(
            id = "th_${squad.id}",
            groupChat = true,
            squadId = squad.id,
            title = squad.name,
            subtitle = "${squad.memberCount} members · Squad chat",
            peerUserId = null,
            coverKey = squad.coverKey,
            accentHex = squad.accentHex,
            lastMessage = "Start the conversation!",
            lastMessageAt = System.currentTimeMillis(),
        )
        dao.upsertThread(thread)
        return thread
    }

    suspend fun sendMessage(
        threadId: String,
        sender: UserAccount,
        text: String,
        messageType: String = "TEXT",
        mediaUri: String? = null,
        voiceDurationSec: Int = 0,
        replyToId: String? = null,
        replyPreview: String? = null,
        forwardedFrom: String? = null,
    ) {
        val trimmed = text.trim()
        if (trimmed.isEmpty() && mediaUri == null && messageType != "VOICE") return
        val msg = MessageEntity(
            id = "m_${UUID.randomUUID().toString().take(8)}",
            threadId = threadId,
            senderId = sender.id,
            senderName = sender.displayName,
            text = trimmed,
            messageType = messageType,
            mediaUri = mediaUri,
            voiceDurationSec = voiceDurationSec,
            replyToId = replyToId,
            replyPreview = replyPreview,
            forwardedFrom = forwardedFrom,
            createdAt = System.currentTimeMillis(),
        )
        dao.insertMessage(msg)
        val preview = when (messageType) {
            "IMAGE" -> "${sender.displayName}: 📷 Photo"
            "VOICE" -> "${sender.displayName}: 🎙 Voice note (${voiceDurationSec}s)"
            else -> "${sender.displayName}: $trimmed"
        }
        dao.updateThreadPreview(threadId, preview, msg.createdAt)
        dao.addPoints(sender.id, 5)
    }

    suspend fun toggleMessageReaction(messageId: String, emoji: String, userId: String) {
        val msg = dao.getMessageById(messageId) ?: return
        val updated = toggleReaction(msg.reactionsRaw, emoji, userId)
        dao.updateMessageReactions(messageId, updated)
    }

    suspend fun forwardMessage(source: MessageEntity, targetThreadId: String, sender: UserAccount) {
        sendMessage(
            threadId = targetThreadId,
            sender = sender,
            text = source.text,
            messageType = source.messageType,
            mediaUri = source.mediaUri,
            voiceDurationSec = source.voiceDurationSec,
            forwardedFrom = source.senderName,
        )
    }

    suspend fun deleteMessage(messageId: String) {
        dao.deleteMessage(messageId)
    }

    suspend fun markThreadRead(threadId: String) {
        dao.markThreadRead(threadId)
    }

    // Stories & Posts
    suspend fun createStory(author: UserAccount, caption: String, mediaUri: String?) {
        val story = StoryEntity(
            id = "st_${UUID.randomUUID().toString().take(8)}",
            authorId = author.id,
            authorName = author.displayName,
            authorHandle = "@${author.username}",
            caption = caption.trim().ifEmpty { "Sharing a moment with SquadX." },
            mediaUri = mediaUri,
            coverKey = "hero",
            accentHex = author.accentHex,
        )
        dao.insertStory(story)
        dao.addPoints(author.id, 20)
    }

    suspend fun markStoryViewed(storyId: String) = dao.markStoryViewed(storyId)

    suspend fun createPost(
        author: UserAccount,
        content: String,
        squad: SquadEntity?,
        mediaUri: String?,
    ): Result<Unit> {
        val clean = content.trim()
        if (clean.isEmpty() && mediaUri == null) {
            return Result.failure(IllegalArgumentException("Write something or attach a photo first."))
        }
        val post = PostEntity(
            id = "p_${UUID.randomUUID().toString().take(8)}",
            authorId = author.id,
            authorName = author.displayName,
            authorHandle = "@${author.username}",
            authorAvatarUri = author.avatarUri,
            squadId = squad?.id,
            squadName = squad?.name,
            content = clean,
            mediaUri = mediaUri,
            coverKey = null,
        )
        dao.insertPost(post)
        dao.addPoints(author.id, 30)
        return Result.success(Unit)
    }

    suspend fun toggleLike(post: PostEntity) {
        val next = !post.likedByMe
        dao.togglePostLike(post.id, next, if (next) 1 else -1)
    }

    suspend fun addComment(postId: String, author: UserAccount, text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        dao.insertComment(
            CommentEntity(
                id = "c_${UUID.randomUUID().toString().take(8)}",
                postId = postId,
                authorId = author.id,
                authorName = author.displayName,
                authorHandle = "@${author.username}",
                text = clean,
            )
        )
        dao.incrementPostComments(postId)
        dao.addPoints(author.id, 10)
    }

    suspend fun incrementShare(postId: String) = dao.incrementPostShares(postId)

    // Polls
    suspend fun createPoll(
        author: UserAccount,
        question: String,
        options: List<String>,
        squad: SquadEntity?,
        anonymous: Boolean,
        multipleChoice: Boolean,
    ): Result<Unit> {
        val cleanQ = question.trim()
        val cleanOpts = options.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        if (cleanQ.length < 5) return Result.failure(IllegalArgumentException("Enter a poll question."))
        if (cleanOpts.size < 2) return Result.failure(IllegalArgumentException("Add at least two poll options."))
        dao.insertPoll(
            PollEntity(
                id = "poll_${UUID.randomUUID().toString().take(8)}",
                squadId = squad?.id,
                squadName = squad?.name ?: "SquadX Community",
                authorId = author.id,
                authorName = author.displayName,
                question = cleanQ,
                optionsPipe = cleanOpts.joinToString("|"),
                anonymous = anonymous,
                multipleChoice = multipleChoice,
            )
        )
        dao.addPoints(author.id, 25)
        return Result.success(Unit)
    }

    suspend fun votePoll(poll: PollEntity, userId: String, optionIndex: Int, existingVotes: List<PollVoteEntity>) {
        if (poll.multipleChoice) {
            val already = existingVotes.any { it.pollId == poll.id && it.userId == userId && it.optionIndex == optionIndex }
            if (already) dao.deleteSinglePollVote(poll.id, userId, optionIndex)
            else dao.insertPollVote(PollVoteEntity(poll.id, userId, optionIndex))
        } else {
            dao.clearUserVotesForPoll(poll.id, userId)
            dao.insertPollVote(PollVoteEntity(poll.id, userId, optionIndex))
        }
        dao.addPoints(userId, 5)
    }

    // Challenges & Entertainment Points
    suspend fun toggleChallenge(challenge: ChallengeEntity, userId: String) {
        if (challenge.joinedByMe) {
            val nextProgress = (challenge.progressPercent + 25).coerceAtMost(100)
            dao.updateChallengeState(challenge.id, true, 0, nextProgress)
            if (nextProgress == 100 && challenge.progressPercent < 100) {
                dao.addPoints(userId, challenge.rewardPoints)
                dao.insertNotification(
                    NotificationEntity(
                        id = "n_${UUID.randomUUID().toString().take(8)}",
                        recipientId = userId,
                        type = "SYSTEM",
                        title = "Challenge Completed!",
                        body = "You earned +${challenge.rewardPoints} XP from ${challenge.title}.",
                    )
                )
            }
        } else {
            dao.updateChallengeState(challenge.id, true, 1, 15)
            dao.addPoints(userId, 15)
        }
    }

    suspend fun awardGamePoints(userId: String, points: Int, gameTitle: String) {
        if (points <= 0) return
        dao.addPoints(userId, points)
        dao.insertNotification(
            NotificationEntity(
                id = "n_${UUID.randomUUID().toString().take(8)}",
                recipientId = userId,
                type = "SYSTEM",
                title = "+$points XP Earned",
                body = "Nice round in $gameTitle!",
            )
        )
    }

    // Follow, Block, Report
    suspend fun toggleFollow(currentUserId: String, targetUserId: String, currentlyFollowing: Boolean) {
        if (currentlyFollowing) dao.deleteFollow(currentUserId, targetUserId)
        else {
            dao.insertFollow(FollowRelation(currentUserId, targetUserId))
            dao.addPoints(currentUserId, 10)
        }
    }

    suspend fun toggleBlock(currentUserId: String, targetUserId: String, currentlyBlocked: Boolean) {
        if (currentlyBlocked) dao.deleteBlock(currentUserId, targetUserId)
        else {
            dao.insertBlock(BlockedUser(currentUserId, targetUserId))
            dao.deleteFollow(currentUserId, targetUserId)
        }
    }

    suspend fun reportUser(reporterId: String, target: UserAccount, reason: String, details: String) {
        dao.insertReport(
            UserReport(
                id = "rep_${UUID.randomUUID().toString().take(8)}",
                reporterId = reporterId,
                targetUserId = target.id,
                targetName = target.displayName,
                reason = reason,
                details = details.trim(),
            )
        )
        dao.insertNotification(
            NotificationEntity(
                id = "n_${UUID.randomUUID().toString().take(8)}",
                recipientId = reporterId,
                type = "SYSTEM",
                title = "Report Submitted",
                body = "Moderation review logged for @${target.username} ($reason).",
            )
        )
    }

    suspend fun markNotificationRead(id: String) = dao.markNotificationRead(id)
    suspend fun markAllNotificationsRead() = dao.markAllNotificationsRead()
}
