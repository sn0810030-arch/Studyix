package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Forward
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ChatThreadEntity
import com.example.data.model.MessageEntity
import com.example.data.model.UserAccount
import com.example.data.model.parseReactions
import com.example.ui.SquadXViewModel
import com.example.ui.components.BadgePill
import com.example.ui.components.CoverMedia
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GlassCard
import com.example.ui.components.UserAvatar
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.ElectricPurpleBright
import com.example.ui.theme.ElectricPurpleDeep
import com.example.ui.theme.GlassBorderCyan
import com.example.ui.theme.GlassBorderPurple
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.OnlineEmerald
import com.example.ui.theme.RoseAlert
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.formatDuration
import com.example.util.formatRelativeTime
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatsScreen(
    viewModel: SquadXViewModel,
    currentUser: UserAccount,
    threads: List<ChatThreadEntity>,
    allUsers: List<UserAccount>,
    blockedIds: Set<String>,
    activeThreadId: String?,
) {
    val activeThread = remember(activeThreadId, threads) {
        threads.firstOrNull { it.id == activeThreadId }
    }

    if (activeThread != null) {
        ChatRoomScreen(
            thread = activeThread,
            allThreads = threads,
            currentUser = currentUser,
            viewModel = viewModel,
            onBack = { viewModel.closeChat() },
        )
        return
    }

    var filter by remember { mutableStateOf(0) } // 0=All, 1=Squads, 2=Direct
    var showNewDmSheet by remember { mutableStateOf(false) }

    val visibleThreads = remember(threads, filter, blockedIds) {
        threads
            .filter { it.peerUserId == null || it.peerUserId !in blockedIds }
            .filter {
                when (filter) {
                    1 -> it.groupChat
                    2 -> !it.groupChat
                    else -> true
                }
            }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text("Chats", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
                Text("Group squads & private DMs", style = MaterialTheme.typography.bodySmall, color = TextMuted)
            }
            IconButton(
                onClick = { showNewDmSheet = true },
                modifier = Modifier.testTag("chats_new_dm_button"),
            ) {
                Icon(Icons.Rounded.AddComment, contentDescription = "Start direct message", tint = NeonBlue)
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("All", "Squads", "Direct").forEachIndexed { idx, label ->
                        FilterChip(
                            selected = filter == idx,
                            onClick = { filter = idx },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricPurple.copy(alpha = 0.25f),
                                selectedLabelColor = TextPrimary,
                                containerColor = ObsidianCard,
                                labelColor = TextSecondary,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = filter == idx,
                                borderColor = GlassBorderSubtle,
                                selectedBorderColor = NeonBlue,
                            ),
                            modifier = Modifier.height(48.dp),
                        )
                    }
                }
            }

            if (visibleThreads.isEmpty()) {
                item {
                    EmptyStatePanel(
                        title = "No conversations yet",
                        subtitle = "Start a private DM or join a squad to jump into group chat.",
                        icon = { Icon(Icons.Rounded.AddComment, null, tint = NeonBlue) },
                        actionLabel = "New Message",
                        onAction = { showNewDmSheet = true },
                    )
                }
            } else {
                items(visibleThreads, key = { it.id }) { thread ->
                    GlassCard(
                        borderColor = if (thread.unreadCount > 0) GlassBorderPurple else GlassBorderSubtle,
                        contentPadding = PaddingValues(12.dp),
                        onClick = { viewModel.openChat(thread.id) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("chat_thread_${thread.id}"),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            UserAvatar(
                                displayName = thread.title,
                                accentHex = thread.accentHex,
                                size = 50.dp,
                                online = true,
                                showRing = thread.groupChat,
                                ringGradient = thread.unreadCount > 0,
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = thread.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        text = formatRelativeTime(thread.lastMessageAt),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (thread.unreadCount > 0) NeonBlue else TextMuted,
                                    )
                                }
                                Spacer(Modifier.height(3.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = thread.lastMessage,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (thread.unreadCount > 0) TextPrimary else TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (thread.unreadCount > 0) {
                                        Spacer(Modifier.width(8.dp))
                                        Box(
                                            modifier = Modifier
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(ElectricPurple),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = thread.unreadCount.toString(),
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = TextPrimary,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewDmSheet) {
        val candidates = remember(allUsers, currentUser.id, blockedIds) {
            allUsers.filter { it.id != currentUser.id && it.id !in blockedIds }
        }
        ModalBottomSheet(
            onDismissRequest = { showNewDmSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = ObsidianSurface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Start Direct Message", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                candidates.forEach { user ->
                    GlassCard(
                        borderColor = GlassBorderSubtle,
                        contentPadding = PaddingValues(12.dp),
                        onClick = {
                            showNewDmSheet = false
                            viewModel.openDirectChat(user)
                        },
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            UserAvatar(
                                displayName = user.displayName,
                                accentHex = user.accentHex,
                                avatarUri = user.avatarUri,
                                size = 44.dp,
                                online = user.online,
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(user.displayName, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                Text("@${user.username}", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                            }
                            BadgePill(text = if (user.online) "Online" else "Away", accent = if (user.online) OnlineEmerald else TextMuted)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChatRoomScreen(
    thread: ChatThreadEntity,
    allThreads: List<ChatThreadEntity>,
    currentUser: UserAccount,
    viewModel: SquadXViewModel,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val messages by viewModel.observeMessages(thread.id).collectAsStateWithLifecycle(initialValue = emptyList())
    val listState = rememberLazyListState()

    var draft by remember { mutableStateOf("") }
    var replyTarget by remember { mutableStateOf<MessageEntity?>(null) }
    var actionTarget by remember { mutableStateOf<MessageEntity?>(null) }
    var forwardTarget by remember { mutableStateOf<MessageEntity?>(null) }
    var isRecordingVoice by remember { mutableStateOf(false) }
    var voiceSeconds by remember { mutableIntStateOf(0) }
    var playingMessageId by remember { mutableStateOf<String?>(null) }

    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.sendMessage(
                threadId = thread.id,
                text = draft.ifBlank { "Shared a photo" },
                messageType = "IMAGE",
                mediaUri = uri.toString(),
                replyToId = replyTarget?.id,
                replyPreview = replyTarget?.let { "${it.senderName}: ${it.text.take(40)}" },
            )
            draft = ""
            replyTarget = null
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            isRecordingVoice = true
            voiceSeconds = 0
        } else {
            viewModel.toast("Microphone permission needed to record voice notes.")
        }
    }

    LaunchedEffect(isRecordingVoice) {
        while (isRecordingVoice) {
            delay(1000L)
            voiceSeconds++
        }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
    ) {
        // Chat top bar
        Surface(
            color = ObsidianSurface.copy(alpha = 0.94f),
            border = BorderStroke(0.5.dp, GlassBorderSubtle),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to chats", tint = TextPrimary)
                }
                UserAvatar(
                    displayName = thread.title,
                    accentHex = thread.accentHex,
                    size = 40.dp,
                    online = true,
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = thread.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (draft.isNotBlank()) "You are typing..." else thread.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (draft.isNotBlank()) NeonBlue else OnlineEmerald,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(
                    onClick = { viewModel.startCall("${thread.title} Voice", thread.subtitle, isVideo = false) },
                ) {
                    Icon(Icons.Rounded.Call, contentDescription = "Voice call", tint = NeonBlue)
                }
                IconButton(
                    onClick = { viewModel.startCall("${thread.title} Video", "Video room · Screen share", isVideo = true) },
                ) {
                    Icon(Icons.Rounded.Videocam, contentDescription = "Video call", tint = ElectricPurpleBright)
                }
            }
        }

        // Messages stream
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            contentPadding = PaddingValues(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(messages, key = { it.id }) { msg ->
                val isMine = msg.senderId == currentUser.id
                val reactions = remember(msg.reactionsRaw) { parseReactions(msg.reactionsRaw) }
                MessageBubble(
                    message = msg,
                    isMine = isMine,
                    isGroup = thread.groupChat,
                    reactions = reactions,
                    currentUserId = currentUser.id,
                    isPlaying = playingMessageId == msg.id,
                    onTogglePlay = {
                        playingMessageId = if (playingMessageId == msg.id) null else msg.id
                    },
                    onReactionTap = { emoji -> viewModel.toggleReaction(thread.id, msg, emoji) },
                    onTapBubble = { if (msg.messageType != "SYSTEM") actionTarget = msg },
                )
            }
        }

        // Reply preview bar
        AnimatedVisibility(visible = replyTarget != null) {
            replyTarget?.let { target ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ObsidianElevated)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(34.dp)
                            .background(NeonBlue, RoundedCornerShape(2.dp))
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Replying to ${target.senderName}", style = MaterialTheme.typography.labelSmall, color = NeonBlue)
                        Text(target.text, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    IconButton(onClick = { replyTarget = null }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Cancel reply", tint = TextMuted)
                    }
                }
            }
        }

        // Voice recording indicator bar
        AnimatedVisibility(visible = isRecordingVoice) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ElectricPurple.copy(alpha = 0.2f))
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(RoseAlert)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Recording voice note · ${formatDuration(voiceSeconds)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                    )
                }
                Text(
                    "Tap stop to send",
                    style = MaterialTheme.typography.bodySmall,
                    color = NeonBlue,
                )
            }
        }

        // Composer bar
        Surface(
            color = ObsidianSurface,
            border = BorderStroke(0.5.dp, GlassBorderSubtle),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = {
                        imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                ) {
                    Icon(Icons.Rounded.Image, contentDescription = "Attach photo", tint = NeonBlue)
                }

                TextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = { Text("Message ${thread.title}...", color = TextMuted) },
                    singleLine = false,
                    maxLines = 4,
                    shape = RoundedCornerShape(22.dp),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = ObsidianCard,
                        unfocusedContainerColor = ObsidianCard,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        cursorColor = NeonBlue,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_message_input"),
                )

                Spacer(Modifier.width(6.dp))

                if (draft.isNotBlank()) {
                    IconButton(
                        onClick = {
                            viewModel.sendMessage(
                                threadId = thread.id,
                                text = draft,
                                replyToId = replyTarget?.id,
                                replyPreview = replyTarget?.let { "${it.senderName}: ${it.text.take(40)}" },
                            )
                            draft = ""
                            replyTarget = null
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(ElectricPurple, NeonBlue)))
                            .testTag("chat_send_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send message", tint = TextPrimary)
                    }
                } else {
                    IconButton(
                        onClick = {
                            if (isRecordingVoice) {
                                val duration = voiceSeconds.coerceAtLeast(1)
                                isRecordingVoice = false
                                viewModel.sendMessage(
                                    threadId = thread.id,
                                    text = "Voice message (${formatDuration(duration)})",
                                    messageType = "VOICE",
                                    voiceDurationSec = duration,
                                )
                            } else {
                                val granted = ContextCompat.checkSelfPermission(
                                    context, Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    isRecordingVoice = true
                                    voiceSeconds = 0
                                } else {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(
                                if (isRecordingVoice) RoseAlert
                                else ObsidianElevated
                            )
                            .border(1.dp, if (isRecordingVoice) RoseAlert else GlassBorderPurple, CircleShape),
                    ) {
                        Icon(
                            if (isRecordingVoice) Icons.Rounded.Stop else Icons.Rounded.Mic,
                            contentDescription = "Record voice message",
                            tint = TextPrimary,
                        )
                    }
                }
            }
        }
    }

    // Message Action Sheet (Reactions, Reply, Forward, Copy, Delete)
    actionTarget?.let { msg ->
        ModalBottomSheet(
            onDismissRequest = { actionTarget = null },
            containerColor = ObsidianSurface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
            ) {
                Text("React", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    listOf("🔥", "💜", "⚡", "😂", "👍", "🎧").forEach { emoji ->
                        Surface(
                            shape = CircleShape,
                            color = ObsidianCard,
                            border = BorderStroke(1.dp, GlassBorderSubtle),
                            modifier = Modifier
                                .size(48.dp)
                                .clickable {
                                    viewModel.toggleReaction(thread.id, msg, emoji)
                                    actionTarget = null
                                },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(emoji, fontSize = 20.sp)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                ActionRow(Icons.AutoMirrored.Rounded.Reply, "Reply") {
                    replyTarget = msg
                    actionTarget = null
                }
                ActionRow(Icons.AutoMirrored.Rounded.Forward, "Forward") {
                    forwardTarget = msg
                    actionTarget = null
                }
                ActionRow(Icons.Rounded.ContentCopy, "Copy Text") {
                    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cb.setPrimaryClip(ClipData.newPlainText("SquadX Message", msg.text))
                    viewModel.toast("Copied message")
                    actionTarget = null
                }
                if (msg.senderId == currentUser.id) {
                    ActionRow(Icons.Rounded.Delete, "Delete Message", tint = RoseAlert) {
                        viewModel.deleteMessage(thread.id, msg.id)
                        actionTarget = null
                    }
                }
            }
        }
    }

    // Forward target chooser
    forwardTarget?.let { msg ->
        ModalBottomSheet(
            onDismissRequest = { forwardTarget = null },
            containerColor = ObsidianSurface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Forward to...", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                allThreads.filter { it.id != thread.id }.forEach { dest ->
                    GlassCard(
                        borderColor = GlassBorderSubtle,
                        contentPadding = PaddingValues(12.dp),
                        onClick = {
                            viewModel.forwardMessage(msg, dest)
                            forwardTarget = null
                        },
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            UserAvatar(displayName = dest.title, accentHex = dest.accentHex, size = 38.dp)
                            Spacer(Modifier.width(12.dp))
                            Text(dest.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color = TextPrimary,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, color = tint)
    }
}

@Composable
private fun MessageBubble(
    message: MessageEntity,
    isMine: Boolean,
    isGroup: Boolean,
    reactions: Map<String, Set<String>>,
    currentUserId: String,
    isPlaying: Boolean,
    onTogglePlay: () -> Unit,
    onReactionTap: (String) -> Unit,
    onTapBubble: () -> Unit,
) {
    if (message.messageType == "SYSTEM") {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            BadgePill(text = message.text, accent = TextSecondary)
        }
        return
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isMine) Alignment.End else Alignment.Start,
    ) {
        if (!isMine && isGroup) {
            Text(
                text = message.senderName,
                style = MaterialTheme.typography.labelSmall,
                color = ElectricPurpleBright,
                modifier = Modifier.padding(start = 10.dp, bottom = 3.dp),
            )
        }

        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isMine) 18.dp else 4.dp,
                bottomEnd = if (isMine) 4.dp else 18.dp,
            ),
            color = if (isMine) ElectricPurpleDeep.copy(alpha = 0.85f) else ObsidianCard,
            border = BorderStroke(
                1.dp,
                if (isMine) GlassBorderCyan.copy(alpha = 0.45f) else GlassBorderSubtle,
            ),
            modifier = Modifier
                .widthIn(max = 290.dp)
                .clickable(onClick = onTapBubble),
        ) {
            Column(modifier = Modifier.padding(11.dp)) {
                if (!message.forwardedFrom.isNullOrBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.AutoMirrored.Rounded.Forward,
                            contentDescription = null,
                            tint = NeonBlue,
                            modifier = Modifier.size(13.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            "Forwarded from ${message.forwardedFrom}",
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonBlue,
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                }

                if (!message.replyPreview.isNullOrBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(ObsidianVoid.copy(alpha = 0.35f))
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                    ) {
                        Text(
                            text = message.replyPreview,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                }

                when (message.messageType) {
                    "IMAGE" -> {
                        CoverMedia(
                            coverKey = "gaming",
                            mediaUri = message.mediaUri,
                            contentDescription = "Shared photo",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(12.dp)),
                        )
                        if (message.text.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(message.text, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        }
                    }
                    "VOICE" -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onTogglePlay),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(NeonBlue.copy(alpha = 0.22f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                    contentDescription = "Play voice note",
                                    tint = NeonBlue,
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = ElectricPurpleBright, modifier = Modifier.size(28.dp))
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    if (isPlaying) "Playing preview..." else "Voice note",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextPrimary,
                                )
                                Text(
                                    formatDuration(message.voiceDurationSec),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = NeonBlue,
                                )
                            }
                        }
                    }
                    else -> {
                        Text(message.text, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    }
                }

                Spacer(Modifier.height(4.dp))
                Text(
                    text = formatRelativeTime(message.createdAt),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = TextSecondary.copy(alpha = 0.75f),
                    modifier = Modifier.align(Alignment.End),
                )
            }
        }

        if (reactions.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                reactions.forEach { (emoji, users) ->
                    val reactedByMe = currentUserId in users
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (reactedByMe) ElectricPurple.copy(alpha = 0.28f) else ObsidianCard,
                        border = BorderStroke(1.dp, if (reactedByMe) ElectricPurple else GlassBorderSubtle),
                        modifier = Modifier.clickable { onReactionTap(emoji) },
                    ) {
                        Text(
                            text = "$emoji ${users.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }
        }
    }
}
