package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.model.BlockedUser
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
import com.example.data.model.toggleReaction
import com.example.util.generateInviteCode
import com.example.util.sanitizeUsername
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class FirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun handleStreamError(error: Throwable, uid: String, path: String, op: OperationType): Nothing {
        val fsError = unwrapFirestoreError(error)
        if (fsError == null && error is CancellationException) throw error
        val toLog = fsError ?: (error as? Exception)
        if (toLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(toLog, op, path)
        }
        throw error
    }

    /**
     * Ensures owner user doc (/users/{uid}) and public profile (/public_profiles/{uid}) exist
     * upon first Google Sign-In.
     */
    suspend fun ensureUserProfile(firebaseUser: FirebaseUser): Result<Unit> {
        val uid = firebaseUser.uid
        val userPath = "users/$uid"
        return try {
            val userRef = db.collection("users").document(uid)
            val snap = userRef.get().await()
            if (!snap.exists()) {
                val baseName = firebaseUser.displayName?.takeIf { it.isNotBlank() } ?: "SquadX Member"
                val email = firebaseUser.email?.takeIf { it.isNotBlank() } ?: "$uid@google-user.local"
                val emailPrefix = email.substringBefore("@")
                val handle = sanitizeUsername(emailPrefix).take(22).ifEmpty { "user_${uid.take(6)}" }
                val accents = listOf(0xFFA855F7, 0xFF00E5FF, 0xFFEC4899, 0xFF38BDF8, 0xFF22C55E)
                val accent = accents[kotlin.math.abs(handle.hashCode()) % accents.size]
                val photo = firebaseUser.photoUrl?.toString()

                val privatePayload = mapOf(
                    "userId" to uid,
                    "username" to handle,
                    "displayName" to baseName,
                    "email" to email,
                    "bio" to "SquadX member exploring communities, polls & late-night games.",
                    "avatarUri" to photo,
                    "accentHex" to accent,
                    "online" to true,
                    "points" to 150L,
                    "accountPrivate" to false,
                    "showOnlineStatus" to true,
                    "allowDmsFromStrangers" to true,
                    "notifyMessages" to true,
                    "notifyInvites" to true,
                    "notifyMentions" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }

                val publicPayload = mapOf(
                    "userId" to uid,
                    "username" to handle,
                    "displayName" to baseName,
                    "bio" to "SquadX member exploring communities, polls & late-night games.",
                    "avatarUri" to photo,
                    "accentHex" to accent,
                    "online" to true,
                    "points" to 150L,
                    "visibility" to "PUBLIC",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }

                val batch = db.batch()
                batch.set(userRef, privatePayload)
                batch.set(db.collection("public_profiles").document(uid), publicPayload)
                val welcomeRef = userRef.collection("notifications").document("welcome_v1")
                batch.set(
                    welcomeRef,
                    mapOf(
                        "type" to "SYSTEM",
                        "title" to "Welcome to SquadX v1.0",
                        "body" to "Cloud sync & Google Sign-In are active. Powered by Subham Nayak.",
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                    ),
                )
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userPath)
            Result.failure(e)
        }
    }

    // --- Real-time Observation Flows ---

    fun observeCurrentUser(uid: String): Flow<UserAccount?> =
        db.collection("users").document(uid)
            .snapshots()
            .map { snap ->
                snap.toObject(FsUserAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toUi()
            }
            .catch { handleStreamError(it, uid, "users/$uid", OperationType.GET) }

    fun observePublicProfiles(uid: String): Flow<List<UserAccount>> =
        db.collection("public_profiles")
            .whereEqualTo("visibility", "PUBLIC")
            .snapshots()
            .map { snap ->
                snap.toObjects(FsPublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .map { it.toUi() }
                    .sortedByDescending { it.points }
            }
            .catch { handleStreamError(it, uid, "public_profiles", OperationType.LIST) }

    fun observeSquads(uid: String): Flow<List<SquadEntity>> {
        val publicFlow = db.collection("squads")
            .whereEqualTo("privateSquad", false)
            .snapshots()
            .map { it.toObjects(FsSquad::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { handleStreamError(it, uid, "squads", OperationType.LIST) }

        val mineFlow = db.collection("squads")
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { it.toObjects(FsSquad::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { handleStreamError(it, uid, "squads", OperationType.LIST) }

        return combine(publicFlow, mineFlow) { pub, mine ->
            (pub + mine).distinctBy { it.id }.map { it.toUi() }.sortedByDescending { it.memberCount }
        }
    }

    fun observeMemberships(uid: String): Flow<List<SquadMemberEntity>> =
        combine(
            db.collection("squads").whereEqualTo("privateSquad", false).snapshots()
                .map { it.toObjects(FsSquad::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { handleStreamError(it, uid, "squads", OperationType.LIST) },
            db.collection("squads").whereArrayContains("memberUids", uid).snapshots()
                .map { it.toObjects(FsSquad::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { handleStreamError(it, uid, "squads", OperationType.LIST) },
        ) { pub, mine ->
            (pub + mine).distinctBy { it.id }.flatMap { sq ->
                sq.memberUids.map { memberId ->
                    val role = when {
                        memberId == sq.creatorId -> "ADMIN"
                        memberId in sq.modUids -> "MODERATOR"
                        else -> "MEMBER"
                    }
                    SquadMemberEntity(sq.id, memberId, role)
                }
            }
        }

    fun observeThreads(uid: String): Flow<List<ChatThreadEntity>> =
        db.collection("threads")
            .whereArrayContains("participantUids", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(FsThread::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .map { it.toUi() }
                    .sortedByDescending { it.lastMessageAt }
            }
            .catch { handleStreamError(it, uid, "threads", OperationType.LIST) }

    fun observeMessages(uid: String, threadId: String): Flow<List<MessageEntity>> =
        db.collection("threads").document(threadId).collection("messages")
            .whereArrayContains("participantUids", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(FsMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .map { it.toUi(threadId) }
                    .sortedBy { it.createdAt }
            }
            .catch { handleStreamError(it, uid, "threads/$threadId/messages", OperationType.LIST) }

    fun observeStories(uid: String): Flow<List<StoryEntity>> =
        db.collection("stories")
            .whereEqualTo("visibility", "PUBLIC")
            .snapshots()
            .map { snap ->
                snap.toObjects(FsStory::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .map { it.toUi(uid) }
                    .sortedByDescending { it.createdAt }
            }
            .catch { handleStreamError(it, uid, "stories", OperationType.LIST) }

    fun observePosts(uid: String): Flow<List<PostEntity>> =
        db.collection("posts")
            .whereEqualTo("visibility", "PUBLIC")
            .snapshots()
            .map { snap ->
                snap.toObjects(FsPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .map { it.toUi(uid) }
                    .sortedByDescending { it.createdAt }
            }
            .catch { handleStreamError(it, uid, "posts", OperationType.LIST) }

    fun observeComments(uid: String, postId: String): Flow<List<CommentEntity>> =
        db.collection("posts").document(postId).collection("comments")
            .whereEqualTo("visibility", "PUBLIC")
            .snapshots()
            .map { snap ->
                snap.toObjects(FsComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .map { it.toUi(postId) }
                    .sortedBy { it.createdAt }
            }
            .catch { handleStreamError(it, uid, "posts/$postId/comments", OperationType.LIST) }

    fun observePolls(uid: String): Flow<List<PollEntity>> =
        db.collection("polls")
            .whereEqualTo("visibility", "PUBLIC")
            .snapshots()
            .map { snap ->
                snap.toObjects(FsPoll::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .map { it.toUi() }
                    .sortedByDescending { it.createdAt }
            }
            .catch { handleStreamError(it, uid, "polls", OperationType.LIST) }

    fun observePollVotes(uid: String, pollId: String): Flow<List<PollVoteEntity>> =
        db.collection("polls").document(pollId).collection("votes")
            .whereEqualTo("visibility", "PUBLIC")
            .snapshots()
            .map { snap ->
                snap.toObjects(FsPollVote::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .map { it.toUi() }
            }
            .catch { handleStreamError(it, uid, "polls/$pollId/votes", OperationType.LIST) }

    fun observeFollowingIds(uid: String): Flow<Set<String>> =
        db.collection("users").document(uid).collection("follows")
            .snapshots()
            .map { snap -> snap.documents.map { it.id }.toSet() }
            .catch { handleStreamError(it, uid, "users/$uid/follows", OperationType.LIST) }

    fun observeBlocked(uid: String): Flow<List<BlockedUser>> =
        db.collection("users").document(uid).collection("blocked")
            .snapshots()
            .map { snap ->
                snap.documents.map { BlockedUser(blockerId = uid, blockedId = it.id) }
            }
            .catch { handleStreamError(it, uid, "users/$uid/blocked", OperationType.LIST) }

    fun observeNotifications(uid: String): Flow<List<NotificationEntity>> =
        db.collection("users").document(uid).collection("notifications")
            .snapshots()
            .map { snap ->
                snap.toObjects(FsNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .map { it.toUi(uid) }
                    .sortedByDescending { it.createdAt }
            }
            .catch { handleStreamError(it, uid, "users/$uid/notifications", OperationType.LIST) }

    fun observeReports(uid: String): Flow<List<UserReport>> =
        db.collection("users").document(uid).collection("reports")
            .snapshots()
            .map { snap ->
                snap.toObjects(FsReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .map { it.toUi() }
                    .sortedByDescending { it.createdAt }
            }
            .catch { handleStreamError(it, uid, "users/$uid/reports", OperationType.LIST) }

    fun observeChallengeProgress(uid: String): Flow<Map<String, FsChallengeProgress>> =
        db.collection("users").document(uid).collection("challenge_progress")
            .snapshots()
            .map { snap ->
                snap.toObjects(FsChallengeProgress::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .associateBy { it.challengeId.ifBlank { it.id } }
            }
            .catch { handleStreamError(it, uid, "users/$uid/challenge_progress", OperationType.LIST) }

    // --- Mutations (all wrapped in Result<T> with handleFirestoreError) ---

    suspend fun updateProfile(
        displayName: String,
        rawUsername: String,
        bio: String,
        avatarUri: String?,
    ): Result<Unit> = runMutation("users") {
        val uid = requireUserId()
        val cleanName = displayName.trim()
        val cleanHandle = sanitizeUsername(rawUsername)
        require(cleanName.length >= 2) { "Display name must be at least 2 characters." }
        require(cleanHandle.length >= 3) { "Username must be at least 3 characters." }

        val updates = mapOf(
            "displayName" to cleanName.take(80),
            "username" to cleanHandle.take(40),
            "bio" to bio.trim().take(300),
            "avatarUri" to avatarUri?.take(600),
            "updatedAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null }

        val batch = db.batch()
        batch.update(db.collection("users").document(uid), updates)
        batch.update(db.collection("public_profiles").document(uid), updates)
        batch.commit().await()
    }

    suspend fun updateSettings(updated: UserAccount): Result<Unit> = runMutation("users/${updated.id}") {
        val uid = requireUserId()
        check(uid == updated.id) { "Refusing cross-user settings update." }
        db.collection("users").document(uid).update(
            mapOf(
                "accountPrivate" to updated.accountPrivate,
                "showOnlineStatus" to updated.showOnlineStatus,
                "allowDmsFromStrangers" to updated.allowDmsFromStrangers,
                "notifyMessages" to updated.notifyMessages,
                "notifyInvites" to updated.notifyInvites,
                "notifyMentions" to updated.notifyMentions,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
    }

    suspend fun addPoints(delta: Int, title: String? = null, body: String? = null): Result<Unit> = runMutation("users") {
        val uid = requireUserId()
        val batch = db.batch()
        batch.update(
            db.collection("users").document(uid),
            mapOf("points" to FieldValue.increment(delta.toLong()), "updatedAt" to FieldValue.serverTimestamp()),
        )
        batch.update(
            db.collection("public_profiles").document(uid),
            mapOf("points" to FieldValue.increment(delta.toLong()), "updatedAt" to FieldValue.serverTimestamp()),
        )
        if (!title.isNullOrBlank() && !body.isNullOrBlank()) {
            val nRef = db.collection("users").document(uid).collection("notifications").document("n_${UUID.randomUUID().toString().take(8)}")
            batch.set(
                nRef,
                mapOf(
                    "type" to "SYSTEM",
                    "title" to title.take(120),
                    "body" to body.take(400),
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                ),
            )
        }
        batch.commit().await()
    }

    suspend fun createSquad(
        creator: UserAccount,
        name: String,
        description: String,
        category: String,
        privateSquad: Boolean,
    ): Result<SquadEntity> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required."))
        val cleanName = name.trim()
        if (cleanName.length < 3) return Result.failure(IllegalArgumentException("Squad name must be at least 3 characters."))
        val squadId = "sq_${UUID.randomUUID().toString().take(8)}"
        val handle = sanitizeUsername(cleanName.replace(" ", "_")).take(24).ifEmpty { "squad" }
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
        val inviteCode = generateInviteCode(cleanName)
        return try {
            val squadPayload = mapOf(
                "name" to cleanName.take(80),
                "handle" to handle,
                "description" to description.trim().ifEmpty { "New $category community on SquadX." }.take(400),
                "category" to category,
                "coverKey" to coverKey,
                "privateSquad" to privateSquad,
                "inviteCode" to inviteCode,
                "creatorId" to uid,
                "memberUids" to listOf(uid),
                "modUids" to emptyList<String>(),
                "memberCount" to 1L,
                "accentHex" to accent,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            val threadId = "th_$squadId"
            val threadPayload = mapOf(
                "groupChat" to true,
                "squadId" to squadId,
                "title" to cleanName.take(80),
                "subtitle" to if (privateSquad) "Private squad · Group chat" else "Public squad · Group chat",
                "coverKey" to coverKey,
                "accentHex" to accent,
                "participantUids" to listOf(uid),
                "lastMessage" to "${creator.displayName} created $cleanName",
                "lastMessageAt" to FieldValue.serverTimestamp(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            val batch = db.batch()
            batch.set(db.collection("squads").document(squadId), squadPayload)
            batch.set(db.collection("threads").document(threadId), threadPayload)
            batch.commit().await()
            addPoints(60)
            Result.success(
                SquadEntity(
                    id = squadId,
                    name = cleanName,
                    handle = handle,
                    description = description.trim().ifEmpty { "New $category community on SquadX." },
                    category = category,
                    coverKey = coverKey,
                    privateSquad = privateSquad,
                    inviteCode = inviteCode,
                    creatorId = uid,
                    memberCount = 1,
                    accentHex = accent,
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "squads/$squadId")
            Result.failure(e)
        }
    }

    suspend fun joinSquad(squad: SquadEntity): Result<Unit> = runMutation("squads/${squad.id}") {
        val uid = requireUserId()
        val ref = db.collection("squads").document(squad.id)
        db.runTransaction { tx ->
            val snap = tx.get(ref)
            val existing = (snap.get("memberUids") as? List<*>)?.filterIsInstance<String>().orEmpty()
            if (uid !in existing) {
                tx.update(
                    ref,
                    mapOf(
                        "memberUids" to FieldValue.arrayUnion(uid),
                        "memberCount" to (existing.size + 1).toLong(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }
        }.await()
        // Best-effort join to linked public squad chat thread
        try {
            val threadRef = db.collection("threads").document("th_${squad.id}")
            val tSnap = threadRef.get().await()
            if (tSnap.exists()) {
                val parts = (tSnap.get("participantUids") as? List<*>)?.filterIsInstance<String>().orEmpty()
                if (uid !in parts) {
                    threadRef.update(
                        mapOf(
                            "participantUids" to FieldValue.arrayUnion(uid),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    ).await()
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Thread can still be joined when opening chat
        }
        addPoints(25, "Joined ${squad.name}", "Check out the group chat & live polls.")
    }

    suspend fun joinByInviteCode(code: String): Result<SquadEntity> {
        val clean = code.trim().uppercase()
        if (clean.length < 4) return Result.failure(IllegalArgumentException("Enter a valid invite code."))
        return try {
            val snap = db.collection("squads")
                .whereEqualTo("privateSquad", false)
                .whereEqualTo("inviteCode", clean)
                .get()
                .await()
            val sq = snap.toObjects(FsSquad::class.java).firstOrNull()?.toUi()
                ?: return Result.failure(
                    IllegalArgumentException("No public squad matched code $clean. For private squads, ask the squad admin to add you.")
                )
            joinSquad(sq).getOrThrow()
            Result.success(sq)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "squads")
            Result.failure(e)
        }
    }

    suspend fun leaveSquad(squadId: String): Result<Unit> = runMutation("squads/$squadId") {
        val uid = requireUserId()
        val ref = db.collection("squads").document(squadId)
        db.runTransaction { tx ->
            val snap = tx.get(ref)
            val existing = (snap.get("memberUids") as? List<*>)?.filterIsInstance<String>().orEmpty()
            if (uid in existing) {
                tx.update(
                    ref,
                    mapOf(
                        "memberUids" to FieldValue.arrayRemove(uid),
                        "memberCount" to (existing.size - 1).coerceAtLeast(0).toLong(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }
        }.await()
    }

    suspend fun setMemberRole(squadId: String, targetUserId: String, role: String): Result<Unit> =
        runMutation("squads/$squadId") {
            requireUserId()
            val ref = db.collection("squads").document(squadId)
            val op = if (role == "MODERATOR" || role == "ADMIN") {
                FieldValue.arrayUnion(targetUserId)
            } else {
                FieldValue.arrayRemove(targetUserId)
            }
            ref.update(mapOf("modUids" to op, "updatedAt" to FieldValue.serverTimestamp())).await()
        }

    suspend fun removeSquadMember(squadId: String, targetUserId: String): Result<Unit> =
        runMutation("squads/$squadId") {
            requireUserId()
            val ref = db.collection("squads").document(squadId)
            ref.update(
                mapOf(
                    "memberUids" to FieldValue.arrayRemove(targetUserId),
                    "modUids" to FieldValue.arrayRemove(targetUserId),
                    "memberCount" to FieldValue.increment(-1L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
        }

    suspend fun openOrCreateSquadThread(squad: SquadEntity): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required."))
        val threadId = "th_${squad.id}"
        val ref = db.collection("threads").document(threadId)
        return try {
            val snap = ref.get().await()
            if (!snap.exists()) {
                ref.set(
                    mapOf(
                        "groupChat" to true,
                        "squadId" to squad.id,
                        "title" to squad.name.take(80),
                        "subtitle" to "${squad.category} · Squad chat",
                        "coverKey" to squad.coverKey,
                        "accentHex" to squad.accentHex,
                        "participantUids" to listOf(uid),
                        "lastMessage" to "Start the conversation!",
                        "lastMessageAt" to FieldValue.serverTimestamp(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            } else {
                val parts = (snap.get("participantUids") as? List<*>)?.filterIsInstance<String>().orEmpty()
                if (uid !in parts) {
                    ref.update(
                        mapOf(
                            "participantUids" to FieldValue.arrayUnion(uid),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    ).await()
                }
            }
            Result.success(threadId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "threads/$threadId")
            Result.failure(e)
        }
    }

    suspend fun openOrCreateDirectThread(peer: UserAccount): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required."))
        val sorted = listOf(uid, peer.id).sorted()
        val threadId = "dm_${sorted[0].take(10)}_${sorted[1].take(10)}"
        val ref = db.collection("threads").document(threadId)
        return try {
            val snap = ref.get().await()
            if (!snap.exists()) {
                ref.set(
                    mapOf(
                        "groupChat" to false,
                        "title" to peer.displayName.take(80),
                        "subtitle" to "@${peer.username} · Direct",
                        "peerUserId" to peer.id,
                        "accentHex" to peer.accentHex,
                        "participantUids" to sorted,
                        "lastMessage" to "Say hello to ${peer.displayName}",
                        "lastMessageAt" to FieldValue.serverTimestamp(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            }
            Result.success(threadId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "threads/$threadId")
            Result.failure(e)
        }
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
    ): Result<Unit> = runMutation("threads/$threadId/messages") {
        val uid = requireUserId()
        val threadRef = db.collection("threads").document(threadId)
        val threadSnap = threadRef.get().await()
        val participants = (threadSnap.get("participantUids") as? List<*>)
            ?.filterIsInstance<String>()
            ?.takeIf { it.isNotEmpty() }
            ?: listOf(uid)
        val msgRef = threadRef.collection("messages").document("m_${UUID.randomUUID().toString().take(8)}")
        val preview = when (messageType) {
            "IMAGE" -> "${sender.displayName}: Photo"
            "VOICE" -> "${sender.displayName}: Voice note (${voiceDurationSec}s)"
            else -> "${sender.displayName}: ${text.trim()}"
        }.take(400)

        val payload = mapOf(
            "senderId" to uid,
            "senderName" to sender.displayName.take(80),
            "text" to text.trim().take(2000),
            "messageType" to messageType,
            "mediaUri" to mediaUri?.take(600),
            "voiceDurationSec" to voiceDurationSec.toLong(),
            "replyToId" to replyToId,
            "replyPreview" to replyPreview?.take(160),
            "forwardedFrom" to forwardedFrom?.take(80),
            "reactionsRaw" to "",
            "participantUids" to participants,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null }

        val batch = db.batch()
        batch.set(msgRef, payload)
        batch.update(
            threadRef,
            mapOf(
                "lastMessage" to preview,
                "lastMessageAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
        )
        batch.commit().await()
    }

    suspend fun toggleMessageReaction(threadId: String, message: MessageEntity, emoji: String): Result<Unit> =
        runMutation("threads/$threadId/messages/${message.id}") {
            val uid = requireUserId()
            val updated = toggleReaction(message.reactionsRaw, emoji, uid)
            db.collection("threads").document(threadId).collection("messages").document(message.id)
                .update(mapOf("reactionsRaw" to updated.take(1000), "updatedAt" to FieldValue.serverTimestamp()))
                .await()
        }

    suspend fun deleteMessage(threadId: String, messageId: String): Result<Unit> =
        runMutation("threads/$threadId/messages/$messageId") {
            requireUserId()
            db.collection("threads").document(threadId).collection("messages").document(messageId).delete().await()
        }

    suspend fun createStory(author: UserAccount, caption: String, mediaUri: String?): Result<Unit> =
        runMutation("stories") {
            val uid = requireUserId()
            val storyId = "st_${UUID.randomUUID().toString().take(8)}"
            val payload = mapOf(
                "authorId" to uid,
                "authorName" to author.displayName.take(80),
                "authorHandle" to "@${author.username}".take(40),
                "caption" to caption.trim().ifEmpty { "Sharing a moment on SquadX." }.take(400),
                "mediaUri" to mediaUri?.take(600),
                "coverKey" to "hero",
                "accentHex" to author.accentHex,
                "viewedByUids" to emptyList<String>(),
                "visibility" to "PUBLIC",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            db.collection("stories").document(storyId).set(payload).await()
            addPoints(20)
        }

    suspend fun markStoryViewed(storyId: String): Result<Unit> = runMutation("stories/$storyId") {
        val uid = requireUserId()
        db.collection("stories").document(storyId)
            .update(mapOf("viewedByUids" to FieldValue.arrayUnion(uid), "updatedAt" to FieldValue.serverTimestamp()))
            .await()
    }

    suspend fun createPost(author: UserAccount, content: String, squad: SquadEntity?, mediaUri: String?): Result<Unit> =
        runMutation("posts") {
            val uid = requireUserId()
            val clean = content.trim()
            require(clean.isNotEmpty() || mediaUri != null) { "Write something or attach a photo first." }
            val postId = "p_${UUID.randomUUID().toString().take(8)}"
            val payload = mapOf(
                "authorId" to uid,
                "authorName" to author.displayName.take(80),
                "authorHandle" to "@${author.username}".take(40),
                "authorAvatarUri" to author.avatarUri?.take(600),
                "squadId" to squad?.id,
                "squadName" to squad?.name?.take(80),
                "content" to clean.take(2000),
                "mediaUri" to mediaUri?.take(600),
                "likedByUids" to emptyList<String>(),
                "likesCount" to 0L,
                "commentsCount" to 0L,
                "sharesCount" to 0L,
                "visibility" to "PUBLIC",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            db.collection("posts").document(postId).set(payload).await()
            addPoints(30)
        }

    suspend fun toggleLike(post: PostEntity): Result<Unit> = runMutation("posts/${post.id}") {
        val uid = requireUserId()
        val ref = db.collection("posts").document(post.id)
        val delta = if (post.likedByMe) -1L else 1L
        val arrayOp = if (post.likedByMe) FieldValue.arrayRemove(uid) else FieldValue.arrayUnion(uid)
        ref.update(
            mapOf(
                "likedByUids" to arrayOp,
                "likesCount" to FieldValue.increment(delta),
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
        ).await()
    }

    suspend fun addComment(postId: String, author: UserAccount, text: String): Result<Unit> =
        runMutation("posts/$postId/comments") {
            val uid = requireUserId()
            val clean = text.trim()
            require(clean.isNotEmpty()) { "Comment cannot be empty." }
            val cRef = db.collection("posts").document(postId).collection("comments")
                .document("c_${UUID.randomUUID().toString().take(8)}")
            val pRef = db.collection("posts").document(postId)
            val batch = db.batch()
            batch.set(
                cRef,
                mapOf(
                    "authorId" to uid,
                    "authorName" to author.displayName.take(80),
                    "authorHandle" to "@${author.username}".take(40),
                    "text" to clean.take(600),
                    "visibility" to "PUBLIC",
                    "createdAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.update(
                pRef,
                mapOf(
                    "commentsCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.commit().await()
            addPoints(10)
        }

    suspend fun incrementShare(postId: String): Result<Unit> = runMutation("posts/$postId") {
        requireUserId()
        db.collection("posts").document(postId)
            .update(
                mapOf(
                    "sharesCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
    }

    suspend fun createPoll(
        author: UserAccount,
        question: String,
        options: List<String>,
        squad: SquadEntity?,
        anonymous: Boolean,
        multipleChoice: Boolean,
    ): Result<Unit> = runMutation("polls") {
        val uid = requireUserId()
        val cleanQ = question.trim()
        val cleanOpts = options.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        require(cleanQ.length >= 3) { "Enter a poll question." }
        require(cleanOpts.size >= 2) { "Add at least two poll options." }
        val pollId = "poll_${UUID.randomUUID().toString().take(8)}"
        val payload = mapOf(
            "squadId" to squad?.id,
            "squadName" to (squad?.name ?: "SquadX Community").take(80),
            "authorId" to uid,
            "authorName" to author.displayName.take(80),
            "question" to cleanQ.take(240),
            "optionsPipe" to cleanOpts.joinToString("|").take(500),
            "anonymous" to anonymous,
            "multipleChoice" to multipleChoice,
            "visibility" to "PUBLIC",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null }
        db.collection("polls").document(pollId).set(payload).await()
        addPoints(25)
    }

    suspend fun votePoll(poll: PollEntity, optionIndex: Int, existingVotes: List<PollVoteEntity>): Result<Unit> =
        runMutation("polls/${poll.id}/votes") {
            val uid = requireUserId()
            val votesCol = db.collection("polls").document(poll.id).collection("votes")
            val voteId = "${uid}_$optionIndex"
            if (poll.multipleChoice) {
                val already = existingVotes.any { it.pollId == poll.id && it.userId == uid && it.optionIndex == optionIndex }
                if (already) {
                    votesCol.document(voteId).delete().await()
                } else {
                    votesCol.document(voteId).set(
                        mapOf(
                            "pollId" to poll.id,
                            "voterId" to uid,
                            "optionIndex" to optionIndex.toLong(),
                            "visibility" to "PUBLIC",
                            "createdAt" to FieldValue.serverTimestamp(),
                        ),
                    ).await()
                }
            } else {
                val batch = db.batch()
                existingVotes.filter { it.pollId == poll.id && it.userId == uid }.forEach { v ->
                    batch.delete(votesCol.document("${uid}_${v.optionIndex}"))
                }
                batch.set(
                    votesCol.document(voteId),
                    mapOf(
                        "pollId" to poll.id,
                        "voterId" to uid,
                        "optionIndex" to optionIndex.toLong(),
                        "visibility" to "PUBLIC",
                        "createdAt" to FieldValue.serverTimestamp(),
                    ),
                )
                batch.commit().await()
            }
            addPoints(5)
        }

    suspend fun toggleChallengeProgress(challengeId: String, title: String, rewardPoints: Int, currentlyJoined: Boolean, currentPct: Int): Result<Unit> =
        runMutation("users") {
            val uid = requireUserId()
            val nextPct = if (currentlyJoined) (currentPct + 25).coerceAtMost(100) else 15
            db.collection("users").document(uid).collection("challenge_progress").document(challengeId)
                .set(
                    mapOf(
                        "challengeId" to challengeId,
                        "joined" to true,
                        "progressPercent" to nextPct.toLong(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            if (!currentlyJoined) {
                addPoints(15)
            } else if (nextPct == 100 && currentPct < 100) {
                addPoints(rewardPoints, "Challenge Completed!", "Earned +$rewardPoints XP from $title.")
            }
        }

    suspend fun toggleFollow(targetUserId: String, currentlyFollowing: Boolean): Result<Unit> =
        runMutation("users") {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("follows").document(targetUserId)
            if (currentlyFollowing) ref.delete().await()
            else {
                ref.set(mapOf("targetUserId" to targetUserId, "createdAt" to FieldValue.serverTimestamp())).await()
                addPoints(10)
            }
        }

    suspend fun toggleBlock(targetUserId: String, currentlyBlocked: Boolean): Result<Unit> =
        runMutation("users") {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("blocked").document(targetUserId)
            if (currentlyBlocked) ref.delete().await()
            else {
                ref.set(mapOf("blockedUserId" to targetUserId, "createdAt" to FieldValue.serverTimestamp())).await()
                db.collection("users").document(uid).collection("follows").document(targetUserId).delete().await()
            }
        }

    suspend fun reportUser(target: UserAccount, reason: String, details: String): Result<Unit> =
        runMutation("users") {
            val uid = requireUserId()
            val rId = "rep_${UUID.randomUUID().toString().take(8)}"
            val payload = mapOf(
                "reporterId" to uid,
                "targetUserId" to target.id,
                "targetName" to target.displayName.take(80),
                "reason" to reason.take(80),
                "details" to details.trim().take(500),
                "createdAt" to FieldValue.serverTimestamp(),
            )
            db.collection("users").document(uid).collection("reports").document(rId).set(payload).await()
            addPoints(0, "Report Submitted", "Moderation review logged for @${target.username} ($reason).")
        }

    suspend fun markNotificationRead(id: String): Result<Unit> = runMutation("users") {
        val uid = requireUserId()
        db.collection("users").document(uid).collection("notifications").document(id)
            .update("read", true).await()
    }

    suspend fun markAllNotificationsRead(ids: List<String>): Result<Unit> = runMutation("users") {
        val uid = requireUserId()
        val batch = db.batch()
        ids.forEach { id ->
            batch.update(db.collection("users").document(uid).collection("notifications").document(id), "read", true)
        }
        batch.commit().await()
    }

    private suspend fun runMutation(path: String, block: suspend () -> Unit): Result<Unit> = try {
        block()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, path)
        Result.failure(e)
    }
}
