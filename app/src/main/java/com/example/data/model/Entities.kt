package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "users",
    indices = [Index(value = ["username"], unique = true)]
)
data class UserAccount(
    @PrimaryKey val id: String,
    val username: String,
    val displayName: String,
    val email: String,
    val passwordHash: String = "",
    val passwordSalt: String = "",
    val bio: String = "",
    val avatarUri: String? = null,
    val accentHex: Long = 0xFFA855F7,
    val online: Boolean = true,
    val points: Int = 120,
    val accountPrivate: Boolean = false,
    val showOnlineStatus: Boolean = true,
    val allowDmsFromStrangers: Boolean = true,
    val notifyMessages: Boolean = true,
    val notifyInvites: Boolean = true,
    val notifyMentions: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "follows", primaryKeys = ["followerId", "followingId"])
data class FollowRelation(
    val followerId: String,
    val followingId: String,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "blocked_users", primaryKeys = ["blockerId", "blockedId"])
data class BlockedUser(
    val blockerId: String,
    val blockedId: String,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "reports")
data class UserReport(
    @PrimaryKey val id: String,
    val reporterId: String,
    val targetUserId: String,
    val targetName: String,
    val reason: String,
    val details: String,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "squads")
data class SquadEntity(
    @PrimaryKey val id: String,
    val name: String,
    val handle: String,
    val description: String,
    val category: String,
    val coverKey: String,
    val privateSquad: Boolean,
    val inviteCode: String,
    val creatorId: String,
    val memberCount: Int,
    val accentHex: Long,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "squad_members", primaryKeys = ["squadId", "userId"])
data class SquadMemberEntity(
    val squadId: String,
    val userId: String,
    val role: String, // "ADMIN", "MODERATOR", "MEMBER"
    val joinedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "chat_threads")
data class ChatThreadEntity(
    @PrimaryKey val id: String,
    val groupChat: Boolean,
    val squadId: String?,
    val title: String,
    val subtitle: String,
    val peerUserId: String?,
    val coverKey: String?,
    val accentHex: Long,
    val lastMessage: String,
    val lastMessageAt: Long,
    val unreadCount: Int = 0,
)

@Entity(tableName = "messages")
data class MessageEntity(
    @PrimaryKey val id: String,
    val threadId: String,
    val senderId: String,
    val senderName: String,
    val text: String,
    val messageType: String = "TEXT", // "TEXT", "IMAGE", "VOICE", "POLL", "SYSTEM"
    val mediaUri: String? = null,
    val voiceDurationSec: Int = 0,
    val replyToId: String? = null,
    val replyPreview: String? = null,
    val forwardedFrom: String? = null,
    val reactionsRaw: String = "", // format: "emoji:uid1|uid2;emoji2:uid3"
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "stories")
data class StoryEntity(
    @PrimaryKey val id: String,
    val authorId: String,
    val authorName: String,
    val authorHandle: String,
    val caption: String,
    val mediaUri: String? = null,
    val coverKey: String = "hero",
    val accentHex: Long = 0xFFA855F7,
    val viewed: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "posts")
data class PostEntity(
    @PrimaryKey val id: String,
    val authorId: String,
    val authorName: String,
    val authorHandle: String,
    val authorAvatarUri: String? = null,
    val squadId: String? = null,
    val squadName: String? = null,
    val content: String,
    val mediaUri: String? = null,
    val coverKey: String? = null,
    val likesCount: Int = 0,
    val likedByMe: Boolean = false,
    val commentsCount: Int = 0,
    val sharesCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "comments")
data class CommentEntity(
    @PrimaryKey val id: String,
    val postId: String,
    val authorId: String,
    val authorName: String,
    val authorHandle: String,
    val text: String,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "polls")
data class PollEntity(
    @PrimaryKey val id: String,
    val squadId: String?,
    val squadName: String,
    val authorId: String,
    val authorName: String,
    val question: String,
    val optionsPipe: String, // "Opt 1|Opt 2|Opt 3"
    val anonymous: Boolean = false,
    val multipleChoice: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "poll_votes", primaryKeys = ["pollId", "userId", "optionIndex"])
data class PollVoteEntity(
    val pollId: String,
    val userId: String,
    val optionIndex: Int,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "challenges")
data class ChallengeEntity(
    @PrimaryKey val id: String,
    val title: String,
    val category: String,
    val description: String,
    val rewardPoints: Int,
    val participantsCount: Int,
    val joinedByMe: Boolean = false,
    val progressPercent: Int = 0,
    val accentHex: Long = 0xFF00E5FF,
)

@Entity(tableName = "notifications")
data class NotificationEntity(
    @PrimaryKey val id: String,
    val recipientId: String,
    val type: String, // "MESSAGE", "INVITE", "MENTION", "LIKE", "POLL", "SYSTEM"
    val title: String,
    val body: String,
    val targetId: String? = null,
    val read: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)

// Helper extensions for reactions and polls
fun parseReactions(raw: String): Map<String, Set<String>> {
    if (raw.isBlank()) return emptyMap()
    return raw.split(";").mapNotNull { segment ->
        val parts = segment.split(":")
        if (parts.size != 2 || parts[0].isBlank()) return@mapNotNull null
        val users = parts[1].split("|").filter { it.isNotBlank() }.toSet()
        if (users.isEmpty()) null else parts[0] to users
    }.toMap()
}

fun encodeReactions(map: Map<String, Set<String>>): String {
    return map.entries
        .filter { it.value.isNotEmpty() }
        .joinToString(";") { (emoji, users) -> "$emoji:${users.joinToString("|")}" }
}

fun toggleReaction(raw: String, emoji: String, userId: String): String {
    val current = parseReactions(raw).toMutableMap()
    val set = current[emoji]?.toMutableSet() ?: mutableSetOf()
    if (userId in set) set.remove(userId) else set.add(userId)
    if (set.isEmpty()) current.remove(emoji) else current[emoji] = set
    return encodeReactions(current)
}

fun PollEntity.optionsList(): List<String> =
    optionsPipe.split("|").map { it.trim() }.filter { it.isNotEmpty() }
