package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.model.CommentEntity
import com.example.data.model.NotificationEntity
import com.example.data.model.PollEntity
import com.example.data.model.PollVoteEntity
import com.example.data.model.PostEntity
import com.example.data.model.SquadEntity
import com.example.data.model.StoryEntity
import com.example.data.model.UserAccount
import com.example.ui.SquadXViewModel
import com.example.ui.components.BadgePill
import com.example.ui.components.CoverMedia
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.PollCard
import com.example.ui.components.SquadXWordmark
import com.example.ui.components.UserAvatar
import com.example.ui.theme.DividerDark
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.ElectricPurpleBright
import com.example.ui.theme.GlassBorderCyan
import com.example.ui.theme.GlassBorderPurple
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.RoseAlert
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.formatCount
import com.example.util.formatRelativeTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: SquadXViewModel,
    currentUser: UserAccount,
    users: List<UserAccount>,
    squads: List<SquadEntity>,
    stories: List<StoryEntity>,
    posts: List<PostEntity>,
    polls: List<PollEntity>,
    pollVotes: List<PollVoteEntity>,
    followingIds: Set<String>,
    blockedIds: Set<String>,
    notifications: List<NotificationEntity>,
) {
    val context = LocalContext.current
    var feedFilter by remember { mutableStateOf(0) } // 0=For You, 1=Polls, 2=Following
    var viewingStory by remember { mutableStateOf<StoryEntity?>(null) }
    var showCreateStory by remember { mutableStateOf(false) }
    var showCreatePost by remember { mutableStateOf(false) }
    var showCreatePoll by remember { mutableStateOf(false) }
    var commentPost by remember { mutableStateOf<PostEntity?>(null) }
    var reportTarget by remember { mutableStateOf<UserAccount?>(null) }

    val unreadCount = remember(notifications) { notifications.count { !it.read } }
    val userMap = remember(users) { users.associateBy { it.id } }

    val visiblePosts = remember(posts, feedFilter, followingIds, blockedIds, currentUser.id) {
        posts
            .filter { it.authorId !in blockedIds }
            .let { list ->
                if (feedFilter == 2) list.filter { it.authorId in followingIds || it.authorId == currentUser.id }
                else list
            }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Header bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            SquadXWordmark(showTagline = true)
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { showCreatePoll = true },
                    modifier = Modifier.testTag("home_create_poll_button"),
                ) {
                    Icon(
                        Icons.Rounded.Poll,
                        contentDescription = "Create poll",
                        tint = NeonBlue,
                    )
                }
                IconButton(
                    onClick = { showCreatePost = true },
                    modifier = Modifier.testTag("home_create_post_button"),
                ) {
                    Icon(
                        Icons.Rounded.Add,
                        contentDescription = "New post",
                        tint = ElectricPurpleBright,
                    )
                }
                Box {
                    IconButton(
                        onClick = { viewModel.setShowNotifications(true) },
                        modifier = Modifier.testTag("home_notifications_button"),
                    ) {
                        Icon(
                            Icons.Rounded.Notifications,
                            contentDescription = "Notifications",
                            tint = TextPrimary,
                        )
                    }
                    if (unreadCount > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 8.dp, end = 8.dp)
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(RoseAlert)
                                .border(1.5.dp, ObsidianVoid, CircleShape)
                        )
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Stories rail
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(72.dp)
                                .clickable { showCreateStory = true }
                                .testTag("story_add_button"),
                        ) {
                            Box(modifier = Modifier.size(66.dp)) {
                                UserAvatar(
                                    displayName = currentUser.displayName,
                                    accentHex = currentUser.accentHex,
                                    avatarUri = currentUser.avatarUri,
                                    size = 64.dp,
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.linearGradient(listOf(ElectricPurple, NeonBlue))
                                        )
                                        .border(2.dp, ObsidianVoid, CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        Icons.Rounded.Add,
                                        contentDescription = "Add story",
                                        tint = TextPrimary,
                                        modifier = Modifier.size(15.dp),
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Your story",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    items(stories.filter { it.authorId !in blockedIds }, key = { it.id }) { story ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(72.dp)
                                .clickable {
                                    viewingStory = story
                                    viewModel.markStoryViewed(story.id)
                                },
                        ) {
                            UserAvatar(
                                displayName = story.authorName,
                                accentHex = story.accentHex,
                                avatarUri = story.mediaUri ?: userMap[story.authorId]?.avatarUri,
                                size = 66.dp,
                                showRing = true,
                                ringGradient = !story.viewed,
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = story.authorName.substringBefore(" "),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (story.viewed) TextMuted else TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // Quick composer banner
            item {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    borderColor = GlassBorderPurple.copy(alpha = 0.45f),
                    contentPadding = PaddingValues(12.dp),
                    onClick = { showCreatePost = true },
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        UserAvatar(
                            displayName = currentUser.displayName,
                            accentHex = currentUser.accentHex,
                            avatarUri = currentUser.avatarUri,
                            size = 40.dp,
                            online = true,
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = "Drop a thought, photo, or squad update...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Icon(
                            Icons.Rounded.AddPhotoAlternate,
                            contentDescription = "Add photo",
                            tint = NeonBlue,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }

            // Feed filter chips
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf("For You", "Live Polls", "Following").forEachIndexed { idx, label ->
                        FilterChip(
                            selected = feedFilter == idx,
                            onClick = { feedFilter = idx },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricPurple.copy(alpha = 0.25f),
                                selectedLabelColor = TextPrimary,
                                containerColor = ObsidianCard,
                                labelColor = TextSecondary,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = feedFilter == idx,
                                borderColor = GlassBorderSubtle,
                                selectedBorderColor = ElectricPurple,
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("feed_filter_$idx"),
                        )
                    }
                }
            }

            if (feedFilter == 1) {
                items(polls, key = { it.id }) { poll ->
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        PollCard(
                            poll = poll,
                            votes = pollVotes,
                            currentUserId = currentUser.id,
                            onVote = { opt -> viewModel.votePoll(poll, opt) },
                        )
                    }
                }
                if (polls.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            title = "No active polls",
                            subtitle = "Start an anonymous or multi-choice poll for your squad.",
                            icon = { Icon(Icons.Rounded.Poll, null, tint = NeonBlue) },
                            actionLabel = "Create Poll",
                            onAction = { showCreatePoll = true },
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                }
            } else {
                // Inject top live poll card in For You feed
                if (feedFilter == 0 && polls.isNotEmpty()) {
                    item(key = "featured_poll") {
                        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                            PollCard(
                                poll = polls.first(),
                                votes = pollVotes,
                                currentUserId = currentUser.id,
                                onVote = { opt -> viewModel.votePoll(polls.first(), opt) },
                            )
                        }
                    }
                }

                if (visiblePosts.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            title = if (feedFilter == 2) "Follow more creators" else "Your feed is quiet",
                            subtitle = if (feedFilter == 2) "Explore squads and follow people to see their posts here."
                            else "Share the first photo or update with SquadX.",
                            icon = { Icon(Icons.Rounded.AddPhotoAlternate, null, tint = ElectricPurpleBright) },
                            actionLabel = "Create Post",
                            onAction = { showCreatePost = true },
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                } else {
                    items(visiblePosts, key = { it.id }) { post ->
                        val authorUser = userMap[post.authorId]
                        val isMe = post.authorId == currentUser.id
                        val isFollowing = post.authorId in followingIds
                        PostFeedCard(
                            post = post,
                            authorOnline = authorUser?.online == true,
                            authorAccentHex = authorUser?.accentHex ?: 0xFFA855F7,
                            authorAvatarUri = post.authorAvatarUri ?: authorUser?.avatarUri,
                            isMe = isMe,
                            isFollowing = isFollowing,
                            onLike = { viewModel.toggleLike(post) },
                            onComment = { commentPost = post },
                            onShare = {
                                viewModel.recordPostShare(post.id)
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "${post.authorName} on SquadX: ${post.content}\n\nPowered by Subham Nayak"
                                    )
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Share SquadX post"))
                            },
                            onFollow = { viewModel.toggleFollow(post.authorId) },
                            onBlock = { authorUser?.let { viewModel.toggleBlock(it) } },
                            onReport = { authorUser?.let { reportTarget = it } },
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                }
            }
        }
    }

    // Story viewer overlay
    viewingStory?.let { story ->
        StoryViewerDialog(
            story = story,
            onDismiss = { viewingStory = null },
        )
    }

    if (showCreateStory) {
        CreateStoryDialog(
            onDismiss = { showCreateStory = false },
            onPublish = { caption, uri ->
                viewModel.createStory(caption, uri)
                showCreateStory = false
            },
        )
    }

    if (showCreatePost) {
        CreatePostSheet(
            squads = squads,
            onDismiss = { showCreatePost = false },
            onPublish = { content, squad, uri ->
                viewModel.createPost(content, squad, uri) { showCreatePost = false }
            },
        )
    }

    if (showCreatePoll) {
        CreatePollSheet(
            squads = squads,
            onDismiss = { showCreatePoll = false },
            onCreate = { q, opts, squad, anon, multi ->
                viewModel.createPoll(q, opts, squad, anon, multi) { showCreatePoll = false }
            },
        )
    }

    commentPost?.let { post ->
        val comments by viewModel.observeComments(post.id).collectAsStateWithLifecycle(initialValue = emptyList())
        CommentsSheet(
            post = post,
            comments = comments,
            onDismiss = { commentPost = null },
            onSendComment = { text -> viewModel.addComment(post.id, text) },
        )
    }

    reportTarget?.let { target ->
        ReportUserDialog(
            target = target,
            onDismiss = { reportTarget = null },
            onSubmit = { reason, details ->
                viewModel.reportUser(target, reason, details)
                reportTarget = null
            },
        )
    }
}

@Composable
private fun PostFeedCard(
    post: PostEntity,
    authorOnline: Boolean,
    authorAccentHex: Long,
    authorAvatarUri: String?,
    isMe: Boolean,
    isFollowing: Boolean,
    onLike: () -> Unit,
    onComment: () -> Unit,
    onShare: () -> Unit,
    onFollow: () -> Unit,
    onBlock: () -> Unit,
    onReport: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val likeScale by animateFloatAsState(
        targetValue = if (post.likedByMe) 1.18f else 1f,
        animationSpec = spring(dampingRatio = 0.45f),
        label = "likeScale",
    )

    GlassCard(
        modifier = modifier.fillMaxWidth(),
        borderColor = GlassBorderSubtle,
        contentPadding = PaddingValues(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            UserAvatar(
                displayName = post.authorName,
                accentHex = authorAccentHex,
                avatarUri = authorAvatarUri,
                size = 42.dp,
                online = authorOnline,
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = post.authorName,
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = formatRelativeTime(post.createdAt),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted,
                    )
                }
                Text(
                    text = listOfNotNull(post.authorHandle, post.squadName).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = ElectricPurpleBright,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (!isMe) {
                TextButton(
                    onClick = onFollow,
                    modifier = Modifier.height(48.dp),
                ) {
                    Text(
                        text = if (isFollowing) "Following" else "Follow",
                        color = if (isFollowing) TextSecondary else NeonBlue,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = "More options", tint = TextSecondary)
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        containerColor = ObsidianElevated,
                    ) {
                        DropdownMenuItem(
                            text = { Text("Block @${post.authorHandle.removePrefix("@")}", color = TextPrimary) },
                            leadingIcon = { Icon(Icons.Rounded.Block, null, tint = RoseAlert) },
                            onClick = { menuExpanded = false; onBlock() },
                        )
                        DropdownMenuItem(
                            text = { Text("Report user", color = TextPrimary) },
                            leadingIcon = { Icon(Icons.Rounded.Flag, null, tint = RoseAlert) },
                            onClick = { menuExpanded = false; onReport() },
                        )
                    }
                }
            }
        }

        if (post.content.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = post.content,
                style = MaterialTheme.typography.bodyLarge,
                color = TextPrimary,
            )
        }

        if (!post.mediaUri.isNullOrBlank() || !post.coverKey.isNullOrBlank()) {
            Spacer(Modifier.height(12.dp))
            CoverMedia(
                coverKey = post.coverKey,
                mediaUri = post.mediaUri,
                contentDescription = "Post attachment",
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, GlassBorderSubtle, RoundedCornerShape(16.dp)),
            )
        }

        Spacer(Modifier.height(8.dp))
        HorizontalDivider(color = DividerDark)
        Spacer(Modifier.height(2.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .height(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onLike)
                    .padding(horizontal = 10.dp)
                    .testTag("post_like_${post.id}"),
            ) {
                Icon(
                    imageVector = if (post.likedByMe) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = "Like post",
                    tint = if (post.likedByMe) RoseAlert else TextSecondary,
                    modifier = Modifier
                        .size(22.dp)
                        .scale(likeScale),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = formatCount(post.likesCount),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (post.likedByMe) RoseAlert else TextSecondary,
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .height(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onComment)
                    .padding(horizontal = 10.dp)
                    .testTag("post_comment_${post.id}"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.ChatBubbleOutline,
                    contentDescription = "Comment on post",
                    tint = TextSecondary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = formatCount(post.commentsCount),
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary,
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .height(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onShare)
                    .padding(horizontal = 10.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Share,
                    contentDescription = "Share post",
                    tint = TextSecondary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = formatCount(post.sharesCount),
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary,
                )
            }
        }
    }
}

@Composable
private fun StoryViewerDialog(
    story: StoryEntity,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianVoid)
                .clickable(onClick = onDismiss),
        ) {
            CoverMedia(
                coverKey = story.coverKey,
                mediaUri = story.mediaUri,
                contentDescription = story.caption,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                ObsidianVoid.copy(alpha = 0.72f),
                                Color.Transparent,
                                ObsidianVoid.copy(alpha = 0.88f),
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 40.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Brush.horizontalGradient(listOf(ElectricPurple, NeonBlue)))
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        UserAvatar(
                            displayName = story.authorName,
                            accentHex = story.accentHex,
                            size = 40.dp,
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(story.authorName, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text(
                                "${story.authorHandle} · ${formatRelativeTime(story.createdAt)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close story", tint = TextPrimary)
                        }
                    }
                }
                GlassCard(borderColor = GlassBorderPurple) {
                    Text(story.caption, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                }
            }
        }
    }
}

@Composable
private fun CreateStoryDialog(
    onDismiss: () -> Unit,
    onPublish: (String, String?) -> Unit,
) {
    var caption by remember { mutableStateOf("") }
    var mediaUri by remember { mutableStateOf<Uri?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) {
        if (it != null) mediaUri = it
    }

    Dialog(onDismissRequest = onDismiss) {
        GlassCard(borderColor = GlassBorderPurple, fillColor = ObsidianSurface) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Add Story", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = TextSecondary)
                }
            }
            Spacer(Modifier.height(8.dp))
            if (mediaUri != null) {
                AsyncImage(
                    model = mediaUri,
                    contentDescription = "Story preview",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .clip(RoundedCornerShape(14.dp)),
                )
                Spacer(Modifier.height(10.dp))
            }
            OutlinedButton(
                onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                border = BorderStroke(1.dp, GlassBorderCyan),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                Icon(Icons.Rounded.AddPhotoAlternate, null, tint = NeonBlue)
                Spacer(Modifier.width(8.dp))
                Text(if (mediaUri == null) "Pick Story Photo" else "Change Photo", color = TextPrimary)
            }
            Spacer(Modifier.height(12.dp))
            SquadXTextField(
                value = caption,
                onValueChange = { caption = it },
                label = "Caption",
                placeholder = "What's happening in your squad?",
                singleLine = false,
                maxLines = 3,
            )
            Spacer(Modifier.height(16.dp))
            NeonGradientButton(
                text = "Share Story",
                onClick = { onPublish(caption, mediaUri?.toString()) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreatePostSheet(
    squads: List<SquadEntity>,
    onDismiss: () -> Unit,
    onPublish: (String, SquadEntity?, String?) -> Unit,
) {
    var content by remember { mutableStateOf("") }
    var selectedSquad by remember { mutableStateOf<SquadEntity?>(squads.firstOrNull()) }
    var mediaUri by remember { mutableStateOf<Uri?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) {
        if (it != null) mediaUri = it
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = ObsidianSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Text("Create Post", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
            Spacer(Modifier.height(12.dp))
            SquadXTextField(
                value = content,
                onValueChange = { content = it },
                label = "Write your update",
                placeholder = "Share a highlight, clip note, or question...",
                singleLine = false,
                maxLines = 5,
                modifier = Modifier.testTag("create_post_input"),
            )
            Spacer(Modifier.height(12.dp))
            Text("Tag a Squad", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedSquad == null,
                        onClick = { selectedSquad = null },
                        label = { Text("Everyone") },
                        modifier = Modifier.height(48.dp),
                    )
                }
                items(squads, key = { it.id }) { sq ->
                    FilterChip(
                        selected = selectedSquad?.id == sq.id,
                        onClick = { selectedSquad = sq },
                        label = { Text(sq.name) },
                        modifier = Modifier.height(48.dp),
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            if (mediaUri != null) {
                AsyncImage(
                    model = mediaUri,
                    contentDescription = "Selected post photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(14.dp)),
                )
                Spacer(Modifier.height(10.dp))
            }
            OutlinedButton(
                onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                border = BorderStroke(1.dp, GlassBorderCyan),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                Icon(Icons.Rounded.AddPhotoAlternate, null, tint = NeonBlue)
                Spacer(Modifier.width(8.dp))
                Text(if (mediaUri == null) "Attach Photo" else "Change Photo", color = TextPrimary)
            }
            Spacer(Modifier.height(16.dp))
            NeonGradientButton(
                text = "Publish Post",
                onClick = { onPublish(content, selectedSquad, mediaUri?.toString()) },
                enabled = content.isNotBlank() || mediaUri != null,
                modifier = Modifier.fillMaxWidth(),
                testTag = "publish_post_button",
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreatePollSheet(
    squads: List<SquadEntity>,
    onDismiss: () -> Unit,
    onCreate: (String, List<String>, SquadEntity?, Boolean, Boolean) -> Unit,
) {
    var question by remember { mutableStateOf("") }
    val options = remember { mutableStateListOf("", "") }
    var selectedSquad by remember { mutableStateOf<SquadEntity?>(squads.firstOrNull()) }
    var anonymous by remember { mutableStateOf(false) }
    var multipleChoice by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = ObsidianSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Create Live Poll", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
            SquadXTextField(
                value = question,
                onValueChange = { question = it },
                label = "Poll Question",
                placeholder = "What should the squad do tonight?",
                modifier = Modifier.testTag("poll_question_input"),
            )
            options.forEachIndexed { idx, value ->
                SquadXTextField(
                    value = value,
                    onValueChange = { options[idx] = it },
                    label = "Option ${idx + 1}",
                    placeholder = "Enter choice...",
                    trailingIcon = if (options.size > 2) {
                        {
                            IconButton(onClick = { options.removeAt(idx) }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Remove option", tint = TextMuted)
                            }
                        }
                    } else null,
                )
            }
            if (options.size < 5) {
                TextButton(
                    onClick = { options.add("") },
                    modifier = Modifier.height(48.dp),
                ) {
                    Icon(Icons.Rounded.Add, null, tint = NeonBlue)
                    Spacer(Modifier.width(6.dp))
                    Text("Add Option", color = NeonBlue)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Anonymous Voting", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    Text("Hide voter identity on results", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                }
                Switch(
                    checked = anonymous,
                    onCheckedChange = { anonymous = it },
                    colors = SwitchDefaults.colors(checkedTrackColor = ElectricPurple),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Multiple Choice", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    Text("Allow picking more than one option", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                }
                Switch(
                    checked = multipleChoice,
                    onCheckedChange = { multipleChoice = it },
                    colors = SwitchDefaults.colors(checkedTrackColor = NeonBlue),
                )
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(squads, key = { it.id }) { sq ->
                    FilterChip(
                        selected = selectedSquad?.id == sq.id,
                        onClick = { selectedSquad = sq },
                        label = { Text(sq.name) },
                        modifier = Modifier.height(48.dp),
                    )
                }
            }
            NeonGradientButton(
                text = "Launch Poll",
                onClick = { onCreate(question, options.toList(), selectedSquad, anonymous, multipleChoice) },
                modifier = Modifier.fillMaxWidth(),
                testTag = "launch_poll_button",
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CommentsSheet(
    post: PostEntity,
    comments: List<CommentEntity>,
    onDismiss: () -> Unit,
    onSendComment: (String) -> Unit,
) {
    var draft by remember { mutableStateOf("") }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = ObsidianSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            Text("Comments (${comments.size})", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
            Spacer(Modifier.height(12.dp))
            if (comments.isEmpty()) {
                Text(
                    "Be the first to comment on ${post.authorName}'s post.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted,
                    modifier = Modifier.padding(vertical = 20.dp),
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(comments, key = { it.id }) { c ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ObsidianCard,
                            border = BorderStroke(1.dp, GlassBorderSubtle),
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(c.authorName, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                    Text(formatRelativeTime(c.createdAt), style = MaterialTheme.typography.bodySmall, color = TextMuted)
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(c.text, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.weight(1f)) {
                    SquadXTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        label = "Comment",
                        placeholder = "Add a comment...",
                    )
                }
                Spacer(Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        if (draft.isNotBlank()) {
                            onSendComment(draft)
                            draft = ""
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(ElectricPurple, NeonBlue))),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send comment", tint = TextPrimary)
                }
            }
        }
    }
}

@Composable
fun ReportUserDialog(
    target: UserAccount,
    onDismiss: () -> Unit,
    onSubmit: (reason: String, details: String) -> Unit,
) {
    val reasons = listOf("Spam", "Harassment", "Impersonation", "Inappropriate Content")
    var selectedReason by remember { mutableStateOf(reasons.first()) }
    var details by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        GlassCard(borderColor = RoseAlert.copy(alpha = 0.5f), fillColor = ObsidianSurface) {
            Text("Report @${target.username}", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                reasons.forEach { reason ->
                    val chosen = selectedReason == reason
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (chosen) RoseAlert.copy(alpha = 0.2f) else ObsidianCard,
                        border = BorderStroke(1.dp, if (chosen) RoseAlert else GlassBorderSubtle),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clickable { selectedReason = reason },
                    ) {
                        Box(contentAlignment = Alignment.CenterStart, modifier = Modifier.padding(horizontal = 14.dp)) {
                            Text(reason, color = if (chosen) TextPrimary else TextSecondary)
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            SquadXTextField(
                value = details,
                onValueChange = { details = it },
                label = "Extra details (optional)",
                placeholder = "Describe the issue...",
                singleLine = false,
                maxLines = 3,
            )
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                ) { Text("Cancel", color = TextSecondary) }
                NeonGradientButton(
                    text = "Submit",
                    onClick = { onSubmit(selectedReason, details) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsSheet(
    notifications: List<NotificationEntity>,
    onMarkRead: (String) -> Unit,
    onMarkAllRead: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = ObsidianSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Notifications", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                TextButton(onClick = onMarkAllRead, modifier = Modifier.height(48.dp)) {
                    Text("Mark all read", color = NeonBlue)
                }
            }
            Spacer(Modifier.height(8.dp))
            if (notifications.isEmpty()) {
                Text("You're all caught up!", color = TextMuted, modifier = Modifier.padding(vertical = 24.dp))
            } else {
                LazyColumn(
                    modifier = Modifier.height(340.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(notifications, key = { it.id }) { n ->
                        val accent = when (n.type) {
                            "INVITE" -> NeonBlue
                            "MENTION" -> ElectricPurpleBright
                            "POLL" -> Color(0xFFFBBF24)
                            else -> ElectricPurple
                        }
                        GlassCard(
                            borderColor = if (n.read) GlassBorderSubtle else accent.copy(alpha = 0.6f),
                            fillColor = if (n.read) ObsidianCard else ObsidianElevated,
                            onClick = { onMarkRead(n.id) },
                            contentPadding = PaddingValues(14.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                BadgePill(text = n.type, accent = accent)
                                Text(formatRelativeTime(n.createdAt), style = MaterialTheme.typography.bodySmall, color = TextMuted)
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(n.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Spacer(Modifier.height(4.dp))
                            Text(n.body, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }
                }
            }
        }
    }
}
