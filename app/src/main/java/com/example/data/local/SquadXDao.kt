package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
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
import kotlinx.coroutines.flow.Flow

@Dao
interface SquadXDao {

    // Users
    @Query("SELECT * FROM users ORDER BY points DESC")
    fun observeAllUsers(): Flow<List<UserAccount>>

    @Query("SELECT * FROM users WHERE id = :userId LIMIT 1")
    fun observeUser(userId: String): Flow<UserAccount?>

    @Query("SELECT * FROM users WHERE id = :userId LIMIT 1")
    suspend fun getUserById(userId: String): UserAccount?

    @Query("SELECT * FROM users WHERE LOWER(username) = LOWER(:username) LIMIT 1")
    suspend fun getUserByUsername(username: String): UserAccount?

    @Query("SELECT * FROM users WHERE LOWER(email) = LOWER(:email) LIMIT 1")
    suspend fun getUserByEmail(email: String): UserAccount?

    @Query("SELECT COUNT(*) FROM users")
    suspend fun countUsers(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUser(user: UserAccount)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertUsers(users: List<UserAccount>)

    @Update
    suspend fun updateUser(user: UserAccount)

    @Query("UPDATE users SET points = points + :delta WHERE id = :userId")
    suspend fun addPoints(userId: String, delta: Int)

    // Follows
    @Query("SELECT * FROM follows WHERE followerId = :userId")
    fun observeFollowing(userId: String): Flow<List<FollowRelation>>

    @Query("SELECT * FROM follows WHERE followingId = :userId")
    fun observeFollowers(userId: String): Flow<List<FollowRelation>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFollow(follow: FollowRelation)

    @Query("DELETE FROM follows WHERE followerId = :followerId AND followingId = :followingId")
    suspend fun deleteFollow(followerId: String, followingId: String)

    // Blocks & Reports
    @Query("SELECT * FROM blocked_users WHERE blockerId = :userId")
    fun observeBlocked(userId: String): Flow<List<BlockedUser>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBlock(block: BlockedUser)

    @Query("DELETE FROM blocked_users WHERE blockerId = :blockerId AND blockedId = :blockedId")
    suspend fun deleteBlock(blockerId: String, blockedId: String)

    @Query("SELECT * FROM reports ORDER BY createdAt DESC")
    fun observeReports(): Flow<List<UserReport>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReport(report: UserReport)

    // Squads
    @Query("SELECT * FROM squads ORDER BY memberCount DESC")
    fun observeAllSquads(): Flow<List<SquadEntity>>

    @Query("SELECT * FROM squads WHERE id = :squadId LIMIT 1")
    fun observeSquad(squadId: String): Flow<SquadEntity?>

    @Query("SELECT * FROM squads WHERE UPPER(inviteCode) = UPPER(:code) LIMIT 1")
    suspend fun getSquadByInviteCode(code: String): SquadEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSquad(squad: SquadEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSquads(squads: List<SquadEntity>)

    @Query("UPDATE squads SET memberCount = memberCount + :delta WHERE id = :squadId")
    suspend fun updateSquadMemberCount(squadId: String, delta: Int)

    @Query("SELECT * FROM squad_members")
    fun observeAllMemberships(): Flow<List<SquadMemberEntity>>

    @Query("SELECT * FROM squad_members WHERE squadId = :squadId")
    fun observeSquadMembers(squadId: String): Flow<List<SquadMemberEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMember(member: SquadMemberEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMembers(members: List<SquadMemberEntity>)

    @Query("DELETE FROM squad_members WHERE squadId = :squadId AND userId = :userId")
    suspend fun removeMember(squadId: String, userId: String)

    @Query("UPDATE squad_members SET role = :role WHERE squadId = :squadId AND userId = :userId")
    suspend fun updateMemberRole(squadId: String, userId: String, role: String)

    // Chats & Messages
    @Query("SELECT * FROM chat_threads ORDER BY lastMessageAt DESC")
    fun observeChatThreads(): Flow<List<ChatThreadEntity>>

    @Query("SELECT * FROM chat_threads WHERE id = :threadId LIMIT 1")
    fun observeThread(threadId: String): Flow<ChatThreadEntity?>

    @Query("SELECT * FROM chat_threads WHERE squadId = :squadId LIMIT 1")
    suspend fun getThreadBySquadId(squadId: String): ChatThreadEntity?

    @Query("SELECT * FROM chat_threads WHERE peerUserId = :peerId AND groupChat = 0 LIMIT 1")
    suspend fun getDirectThreadByPeer(peerId: String): ChatThreadEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertThread(thread: ChatThreadEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertThreads(threads: List<ChatThreadEntity>)

    @Query("UPDATE chat_threads SET lastMessage = :preview, lastMessageAt = :timestamp, unreadCount = 0 WHERE id = :threadId")
    suspend fun updateThreadPreview(threadId: String, preview: String, timestamp: Long)

    @Query("UPDATE chat_threads SET unreadCount = 0 WHERE id = :threadId")
    suspend fun markThreadRead(threadId: String)

    @Query("SELECT * FROM messages WHERE threadId = :threadId ORDER BY createdAt ASC")
    fun observeMessages(threadId: String): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages WHERE id = :messageId LIMIT 1")
    suspend fun getMessageById(messageId: String): MessageEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: MessageEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMessages(messages: List<MessageEntity>)

    @Query("UPDATE messages SET reactionsRaw = :reactionsRaw WHERE id = :messageId")
    suspend fun updateMessageReactions(messageId: String, reactionsRaw: String)

    @Query("DELETE FROM messages WHERE id = :messageId")
    suspend fun deleteMessage(messageId: String)

    // Stories
    @Query("SELECT * FROM stories ORDER BY createdAt DESC")
    fun observeStories(): Flow<List<StoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStory(story: StoryEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertStories(stories: List<StoryEntity>)

    @Query("UPDATE stories SET viewed = 1 WHERE id = :storyId")
    suspend fun markStoryViewed(storyId: String)

    // Posts & Comments
    @Query("SELECT * FROM posts ORDER BY createdAt DESC")
    fun observePosts(): Flow<List<PostEntity>>

    @Query("SELECT * FROM posts WHERE id = :postId LIMIT 1")
    suspend fun getPostById(postId: String): PostEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPost(post: PostEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPosts(posts: List<PostEntity>)

    @Query("UPDATE posts SET likedByMe = :liked, likesCount = likesCount + :delta WHERE id = :postId")
    suspend fun togglePostLike(postId: String, liked: Boolean, delta: Int)

    @Query("UPDATE posts SET sharesCount = sharesCount + 1 WHERE id = :postId")
    suspend fun incrementPostShares(postId: String)

    @Query("UPDATE posts SET commentsCount = commentsCount + 1 WHERE id = :postId")
    suspend fun incrementPostComments(postId: String)

    @Query("SELECT * FROM comments WHERE postId = :postId ORDER BY createdAt ASC")
    fun observeComments(postId: String): Flow<List<CommentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertComment(comment: CommentEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertComments(comments: List<CommentEntity>)

    // Polls
    @Query("SELECT * FROM polls ORDER BY createdAt DESC")
    fun observePolls(): Flow<List<PollEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPoll(poll: PollEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPolls(polls: List<PollEntity>)

    @Query("SELECT * FROM poll_votes")
    fun observeAllPollVotes(): Flow<List<PollVoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPollVote(vote: PollVoteEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPollVotes(votes: List<PollVoteEntity>)

    @Query("DELETE FROM poll_votes WHERE pollId = :pollId AND userId = :userId")
    suspend fun clearUserVotesForPoll(pollId: String, userId: String)

    @Query("DELETE FROM poll_votes WHERE pollId = :pollId AND userId = :userId AND optionIndex = :optionIndex")
    suspend fun deleteSinglePollVote(pollId: String, userId: String, optionIndex: Int)

    // Challenges
    @Query("SELECT * FROM challenges ORDER BY joinedByMe DESC, rewardPoints DESC")
    fun observeChallenges(): Flow<List<ChallengeEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertChallenges(challenges: List<ChallengeEntity>)

    @Query("UPDATE challenges SET joinedByMe = :joined, participantsCount = participantsCount + :delta, progressPercent = :progress WHERE id = :challengeId")
    suspend fun updateChallengeState(challengeId: String, joined: Boolean, delta: Int, progress: Int)

    // Notifications
    @Query("SELECT * FROM notifications ORDER BY createdAt DESC")
    fun observeNotifications(): Flow<List<NotificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: NotificationEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertNotifications(notifications: List<NotificationEntity>)

    @Query("UPDATE notifications SET read = 1 WHERE id = :notificationId")
    suspend fun markNotificationRead(notificationId: String)

    @Query("UPDATE notifications SET read = 1")
    suspend fun markAllNotificationsRead()
}
