package com.example.data.remote

import androidx.annotation.Keep
import com.example.data.model.ChatThreadEntity
import com.example.data.model.CommentEntity
import com.example.data.model.MessageEntity
import com.example.data.model.NotificationEntity
import com.example.data.model.PollEntity
import com.example.data.model.PollVoteEntity
import com.example.data.model.PostEntity
import com.example.data.model.SquadEntity
import com.example.data.model.StoryEntity
import com.example.data.model.UserAccount
import com.example.data.model.UserReport
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class FsUserAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val displayName: String = "",
    val email: String = "",
    val bio: String = "",
    val avatarUri: String? = null,
    val accentHex: Long = 0xFFA855F7,
    val online: Boolean = true,
    val points: Long = 150L,
    val accountPrivate: Boolean = false,
    val showOnlineStatus: Boolean = true,
    val allowDmsFromStrangers: Boolean = true,
    val notifyMessages: Boolean = true,
    val notifyInvites: Boolean = true,
    val notifyMentions: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toUi(): UserAccount = UserAccount(
        id = userId.ifBlank { id },
        username = username,
        displayName = displayName,
        email = email,
        bio = bio,
        avatarUri = avatarUri,
        accentHex = accentHex,
        online = online,
        points = points.toInt(),
        accountPrivate = accountPrivate,
        showOnlineStatus = showOnlineStatus,
        allowDmsFromStrangers = allowDmsFromStrangers,
        notifyMessages = notifyMessages,
        notifyInvites = notifyInvites,
        notifyMentions = notifyMentions,
        createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
    )
}

@Keep
@IgnoreExtraProperties
data class FsPublicProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val displayName: String = "",
    val bio: String = "",
    val avatarUri: String? = null,
    val accentHex: Long = 0xFFA855F7,
    val online: Boolean = true,
    val points: Long = 0L,
    val visibility: String = "PUBLIC",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toUi(): UserAccount = UserAccount(
        id = userId.ifBlank { id },
        username = username,
        displayName = displayName,
        email = "",
        bio = bio,
        avatarUri = avatarUri,
        accentHex = accentHex,
        online = online,
        points = points.toInt(),
        createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
    )
}

@Keep
@IgnoreExtraProperties
data class FsSquad(
    @DocumentId val id: String = "",
    val name: String = "",
    val handle: String = "",
    val description: String = "",
    val category: String = "Gaming",
    val coverKey: String? = "gaming",
    val privateSquad: Boolean = false,
    val inviteCode: String = "",
    val creatorId: String = "",
    val memberUids: List<String> = emptyList(),
    val modUids: List<String> = emptyList(),
    val memberCount: Long = 0L,
    val accentHex: Long = 0xFFA855F7,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toUi(): SquadEntity = SquadEntity(
        id = id,
        name = name,
        handle = handle,
        description = description,
        category = category,
        coverKey = coverKey ?: "hero",
        privateSquad = privateSquad,
        inviteCode = inviteCode,
        creatorId = creatorId,
        memberCount = memberCount.toInt(),
        accentHex = accentHex,
        createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
    )
}

@Keep
@IgnoreExtraProperties
data class FsThread(
    @DocumentId val id: String = "",
    val groupChat: Boolean = false,
    val squadId: String? = null,
    val title: String = "",
    val subtitle: String? = null,
    val peerUserId: String? = null,
    val coverKey: String? = null,
    val accentHex: Long = 0xFFA855F7,
    val participantUids: List<String> = emptyList(),
    val lastMessage: String = "",
    @ServerTimestamp val lastMessageAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toUi(): ChatThreadEntity = ChatThreadEntity(
        id = id,
        groupChat = groupChat,
        squadId = squadId,
        title = title,
        subtitle = subtitle ?: if (groupChat) "Squad chat" else "Direct message",
        peerUserId = peerUserId,
        coverKey = coverKey,
        accentHex = accentHex,
        lastMessage = lastMessage,
        lastMessageAt = (lastMessageAt ?: updatedAt ?: createdAt)?.toDate()?.time ?: System.currentTimeMillis(),
        unreadCount = 0,
    )
}

@Keep
@IgnoreExtraProperties
data class FsMessage(
    @DocumentId val id: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val text: String = "",
    val messageType: String = "TEXT",
    val mediaUri: String? = null,
    val voiceDurationSec: Long = 0L,
    val replyToId: String? = null,
    val replyPreview: String? = null,
    val forwardedFrom: String? = null,
    val reactionsRaw: String = "",
    val participantUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toUi(threadId: String): MessageEntity = MessageEntity(
        id = id,
        threadId = threadId,
        senderId = senderId,
        senderName = senderName,
        text = text,
        messageType = messageType,
        mediaUri = mediaUri,
        voiceDurationSec = voiceDurationSec.toInt(),
        replyToId = replyToId,
        replyPreview = replyPreview,
        forwardedFrom = forwardedFrom,
        reactionsRaw = reactionsRaw,
        createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
    )
}

@Keep
@IgnoreExtraProperties
data class FsStory(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorHandle: String = "",
    val caption: String = "",
    val mediaUri: String? = null,
    val coverKey: String? = "hero",
    val accentHex: Long = 0xFFA855F7,
    val viewedByUids: List<String> = emptyList(),
    val visibility: String = "PUBLIC",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toUi(currentUserId: String): StoryEntity = StoryEntity(
        id = id,
        authorId = authorId,
        authorName = authorName,
        authorHandle = authorHandle,
        caption = caption,
        mediaUri = mediaUri,
        coverKey = coverKey ?: "hero",
        accentHex = accentHex,
        viewed = currentUserId in viewedByUids,
        createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
    )
}

@Keep
@IgnoreExtraProperties
data class FsPost(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorHandle: String = "",
    val authorAvatarUri: String? = null,
    val squadId: String? = null,
    val squadName: String? = null,
    val content: String = "",
    val mediaUri: String? = null,
    val coverKey: String? = null,
    val likedByUids: List<String> = emptyList(),
    val likesCount: Long = 0L,
    val commentsCount: Long = 0L,
    val sharesCount: Long = 0L,
    val visibility: String = "PUBLIC",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toUi(currentUserId: String): PostEntity = PostEntity(
        id = id,
        authorId = authorId,
        authorName = authorName,
        authorHandle = authorHandle,
        authorAvatarUri = authorAvatarUri,
        squadId = squadId,
        squadName = squadName,
        content = content,
        mediaUri = mediaUri,
        coverKey = coverKey,
        likesCount = likesCount.toInt(),
        likedByMe = currentUserId in likedByUids,
        commentsCount = commentsCount.toInt(),
        sharesCount = sharesCount.toInt(),
        createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
    )
}

@Keep
@IgnoreExtraProperties
data class FsComment(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorHandle: String = "",
    val text: String = "",
    val visibility: String = "PUBLIC",
    @ServerTimestamp val createdAt: Timestamp? = null,
) {
    fun toUi(postId: String): CommentEntity = CommentEntity(
        id = id,
        postId = postId,
        authorId = authorId,
        authorName = authorName,
        authorHandle = authorHandle,
        text = text,
        createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
    )
}

@Keep
@IgnoreExtraProperties
data class FsPoll(
    @DocumentId val id: String = "",
    val squadId: String? = null,
    val squadName: String = "SquadX Community",
    val authorId: String = "",
    val authorName: String = "",
    val question: String = "",
    val optionsPipe: String = "",
    val anonymous: Boolean = false,
    val multipleChoice: Boolean = false,
    val visibility: String = "PUBLIC",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toUi(): PollEntity = PollEntity(
        id = id,
        squadId = squadId,
        squadName = squadName,
        authorId = authorId,
        authorName = authorName,
        question = question,
        optionsPipe = optionsPipe,
        anonymous = anonymous,
        multipleChoice = multipleChoice,
        createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
    )
}

@Keep
@IgnoreExtraProperties
data class FsPollVote(
    @DocumentId val id: String = "",
    val pollId: String = "",
    val voterId: String = "",
    val optionIndex: Long = 0L,
    val visibility: String = "PUBLIC",
    @ServerTimestamp val createdAt: Timestamp? = null,
) {
    fun toUi(): PollVoteEntity = PollVoteEntity(
        pollId = pollId,
        userId = voterId,
        optionIndex = optionIndex.toInt(),
        createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
    )
}

@Keep
@IgnoreExtraProperties
data class FsNotification(
    @DocumentId val id: String = "",
    val type: String = "SYSTEM",
    val title: String = "",
    val body: String = "",
    val targetId: String? = null,
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
) {
    fun toUi(recipientId: String): NotificationEntity = NotificationEntity(
        id = id,
        recipientId = recipientId,
        type = type,
        title = title,
        body = body,
        targetId = targetId,
        read = read,
        createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
    )
}

@Keep
@IgnoreExtraProperties
data class FsReport(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val targetUserId: String = "",
    val targetName: String = "",
    val reason: String = "",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
) {
    fun toUi(): UserReport = UserReport(
        id = id,
        reporterId = reporterId,
        targetUserId = targetUserId,
        targetName = targetName,
        reason = reason,
        details = details,
        createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
    )
}

@Keep
@IgnoreExtraProperties
data class FsChallengeProgress(
    @DocumentId val id: String = "",
    val challengeId: String = "",
    val joined: Boolean = false,
    val progressPercent: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)
