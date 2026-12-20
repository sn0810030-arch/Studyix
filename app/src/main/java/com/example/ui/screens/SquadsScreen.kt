package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.window.Dialog
import com.example.data.model.PollEntity
import com.example.data.model.PollVoteEntity
import com.example.data.model.SquadEntity
import com.example.data.model.SquadMemberEntity
import com.example.data.model.UserAccount
import com.example.ui.SquadXViewModel
import com.example.ui.components.BadgePill
import com.example.ui.components.CoverMedia
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.PollCard
import com.example.ui.components.QrInviteCard
import com.example.ui.components.UserAvatar
import com.example.ui.theme.AmberGold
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SquadsScreen(
    viewModel: SquadXViewModel,
    currentUser: UserAccount,
    squads: List<SquadEntity>,
    memberships: List<SquadMemberEntity>,
    allUsers: List<UserAccount>,
    polls: List<PollEntity>,
    pollVotes: List<PollVoteEntity>,
    activeSquadDetailId: String?,
) {
    val activeDetail = remember(activeSquadDetailId, squads) {
        squads.firstOrNull { it.id == activeSquadDetailId }
    }

    if (activeDetail != null) {
        SquadDetailScreen(
            squad = activeDetail,
            currentUser = currentUser,
            memberships = memberships.filter { it.squadId == activeDetail.id },
            allUsers = allUsers,
            squadPolls = polls.filter { it.squadId == activeDetail.id },
            pollVotes = pollVotes,
            viewModel = viewModel,
            onBack = { viewModel.closeSquadDetail() },
        )
        return
    }

    var filterTab by remember { mutableStateOf(0) } // 0=All, 1=My Squads, 2=Private
    var search by remember { mutableStateOf("") }
    var showCreateSquad by remember { mutableStateOf(false) }
    var showJoinByCode by remember { mutableStateOf(false) }
    var qrSquad by remember { mutableStateOf<SquadEntity?>(null) }

    val mySquadIds = remember(memberships, currentUser.id) {
        memberships.filter { it.userId == currentUser.id }.map { it.squadId }.toSet()
    }

    val filtered = remember(squads, mySquadIds, filterTab, search) {
        squads.filter { sq ->
            val matchesTab = when (filterTab) {
                1 -> sq.id in mySquadIds
                2 -> sq.privateSquad
                else -> true
            }
            val q = search.trim().lowercase()
            val matchesSearch = q.isEmpty() ||
                sq.name.lowercase().contains(q) ||
                sq.category.lowercase().contains(q) ||
                sq.description.lowercase().contains(q)
            matchesTab && matchesSearch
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
                Text("Squads", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
                Text("${mySquadIds.size} joined · ${squads.size} communities", style = MaterialTheme.typography.bodySmall, color = TextMuted)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(
                    onClick = { showJoinByCode = true },
                    modifier = Modifier.testTag("squads_join_code_button"),
                ) {
                    Icon(Icons.Rounded.QrCode2, contentDescription = "Join by invite code", tint = NeonBlue)
                }
                IconButton(
                    onClick = { showCreateSquad = true },
                    modifier = Modifier.testTag("squads_create_button"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Create squad", tint = ElectricPurpleBright)
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp).let {
                PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 100.dp)
            },
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                SquadXTextField(
                    value = search,
                    onValueChange = { search = it },
                    label = "Search squads",
                    placeholder = "Gaming, music, creators...",
                    leadingIcon = { Icon(Icons.Rounded.Search, null, tint = TextSecondary) },
                    modifier = Modifier.testTag("squads_search_input"),
                )
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("All", "My Squads", "Private").forEachIndexed { idx, label ->
                        FilterChip(
                            selected = filterTab == idx,
                            onClick = { filterTab = idx },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricPurple.copy(alpha = 0.25f),
                                selectedLabelColor = TextPrimary,
                                containerColor = ObsidianCard,
                                labelColor = TextSecondary,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = filterTab == idx,
                                borderColor = GlassBorderSubtle,
                                selectedBorderColor = NeonBlue,
                            ),
                            modifier = Modifier.height(48.dp),
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStatePanel(
                        title = "No squads match",
                        subtitle = "Create a new squad or enter an invite code to unlock a private community.",
                        icon = { Icon(Icons.Rounded.Group, null, tint = ElectricPurpleBright) },
                        actionLabel = "Create Squad",
                        onAction = { showCreateSquad = true },
                    )
                }
            } else {
                items(filtered, key = { it.id }) { squad ->
                    val joined = squad.id in mySquadIds
                    val myRole = memberships.firstOrNull { it.squadId == squad.id && it.userId == currentUser.id }?.role
                    SquadCard(
                        squad = squad,
                        isJoined = joined,
                        myRole = myRole,
                        onOpen = { viewModel.openSquadDetail(squad.id) },
                        onJoin = { viewModel.joinSquad(squad) },
                        onChat = { viewModel.openSquadChat(squad) },
                        onQr = { qrSquad = squad },
                    )
                }
            }
        }
    }

    if (showCreateSquad) {
        CreateSquadSheet(
            onDismiss = { showCreateSquad = false },
            onCreate = { name, desc, cat, isPrivate ->
                viewModel.createSquad(name, desc, cat, isPrivate) {
                    showCreateSquad = false
                    viewModel.openSquadDetail(it.id)
                }
            },
        )
    }

    if (showJoinByCode) {
        JoinByInviteDialog(
            onDismiss = { showJoinByCode = false },
            onJoinCode = { code ->
                viewModel.joinByInviteCode(code) { sq ->
                    showJoinByCode = false
                    viewModel.openSquadDetail(sq.id)
                }
            },
        )
    }

    qrSquad?.let { sq ->
        QrInviteSheet(
            squad = sq,
            onDismiss = { qrSquad = null },
            onCopied = { viewModel.toast("Invite link copied!") },
        )
    }
}

@Composable
private fun SquadCard(
    squad: SquadEntity,
    isJoined: Boolean,
    myRole: String?,
    onOpen: () -> Unit,
    onJoin: () -> Unit,
    onChat: () -> Unit,
    onQr: () -> Unit,
) {
    GlassCard(
        borderColor = Color(squad.accentHex).copy(alpha = 0.42f),
        contentPadding = PaddingValues(0.dp),
        onClick = onOpen,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("squad_card_${squad.id}"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(126.dp),
        ) {
            CoverMedia(
                coverKey = squad.coverKey,
                mediaUri = null,
                contentDescription = squad.name,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, ObsidianVoid.copy(alpha = 0.9f))
                        )
                    )
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                BadgePill(text = squad.category, accent = NeonBlue)
                BadgePill(
                    text = if (squad.privateSquad) "Private" else "Public",
                    accent = if (squad.privateSquad) ElectricPurpleBright else Color(0xFF22C55E),
                    icon = {
                        Icon(
                            if (squad.privateSquad) Icons.Rounded.Lock else Icons.Rounded.Public,
                            contentDescription = null,
                            tint = if (squad.privateSquad) ElectricPurpleBright else Color(0xFF22C55E),
                            modifier = Modifier.size(12.dp),
                        )
                    },
                )
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = squad.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (myRole == "ADMIN" || myRole == "MODERATOR") {
                        Spacer(Modifier.width(8.dp))
                        BadgePill(
                            text = myRole,
                            accent = if (myRole == "ADMIN") AmberGold else NeonBlue,
                        )
                    }
                }
                Text(
                    text = "${formatCount(squad.memberCount)} members · @${squad.handle}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
        }

        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = squad.description,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (isJoined) {
                    NeonGradientButton(
                        text = "Open Chat",
                        onClick = onChat,
                        modifier = Modifier.weight(1f),
                        leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Chat, null, modifier = Modifier.size(18.dp), tint = TextPrimary) },
                    )
                } else {
                    NeonGradientButton(
                        text = if (squad.privateSquad) "Request / Join" else "Join Squad",
                        onClick = onJoin,
                        modifier = Modifier.weight(1f),
                    )
                }
                OutlinedButton(
                    onClick = onQr,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, GlassBorderPurple),
                    modifier = Modifier.height(52.dp),
                ) {
                    Icon(Icons.Rounded.QrCode2, contentDescription = "Show QR invite", tint = ElectricPurpleBright)
                }
            }
        }
    }
}

@Composable
private fun SquadDetailScreen(
    squad: SquadEntity,
    currentUser: UserAccount,
    memberships: List<SquadMemberEntity>,
    allUsers: List<UserAccount>,
    squadPolls: List<PollEntity>,
    pollVotes: List<PollVoteEntity>,
    viewModel: SquadXViewModel,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    var showQrSheet by remember { mutableStateOf(false) }
    val userMap = remember(allUsers) { allUsers.associateBy { it.id } }
    val myMembership = memberships.firstOrNull { it.userId == currentUser.id }
    val isJoined = myMembership != null
    val canModerate = myMembership?.role == "ADMIN" || myMembership?.role == "MODERATOR"

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp),
            ) {
                CoverMedia(
                    coverKey = squad.coverKey,
                    mediaUri = null,
                    contentDescription = squad.name,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(ObsidianVoid.copy(alpha = 0.5f), ObsidianVoid.copy(alpha = 0.94f))
                            )
                        )
                )
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                        .clip(CircleShape)
                        .background(ObsidianVoid.copy(alpha = 0.55f)),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
                IconButton(
                    onClick = { showQrSheet = true },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                        .clip(CircleShape)
                        .background(ObsidianVoid.copy(alpha = 0.55f))
                        .testTag("squad_detail_qr_button"),
                ) {
                    Icon(Icons.Rounded.QrCode2, contentDescription = "QR Invite", tint = NeonBlue)
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        BadgePill(text = squad.category, accent = NeonBlue)
                        BadgePill(
                            text = if (squad.privateSquad) "Private" else "Public",
                            accent = if (squad.privateSquad) ElectricPurpleBright else Color(0xFF22C55E),
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(squad.name, style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
                    Text(
                        "${formatCount(squad.memberCount)} members · Invite: ${squad.inviteCode}",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary,
                    )
                }
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(squad.description, style = MaterialTheme.typography.bodyLarge, color = TextSecondary)

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (isJoined) {
                        NeonGradientButton(
                            text = "Group Chat",
                            onClick = { viewModel.openSquadChat(squad) },
                            modifier = Modifier.weight(1f),
                            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Chat, null, modifier = Modifier.size(18.dp), tint = TextPrimary) },
                        )
                    } else {
                        NeonGradientButton(
                            text = "Join Squad",
                            onClick = { viewModel.joinSquad(squad) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            viewModel.startCall("${squad.name} Voice", "${squad.memberCount} members · Audio lounge", isVideo = false)
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, GlassBorderCyan),
                        modifier = Modifier.height(52.dp),
                    ) {
                        Icon(Icons.Rounded.Call, contentDescription = "Voice lounge", tint = NeonBlue)
                    }
                    OutlinedButton(
                        onClick = {
                            viewModel.startCall("${squad.name} Video", "Video room · Screen share ready", isVideo = true)
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, GlassBorderPurple),
                        modifier = Modifier.height(52.dp),
                    ) {
                        Icon(Icons.Rounded.Videocam, contentDescription = "Video room", tint = ElectricPurpleBright)
                    }
                }
            }
        }

        if (squadPolls.isNotEmpty()) {
            item {
                Text(
                    "Active Polls",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
            items(squadPolls, key = { it.id }) { poll ->
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    PollCard(
                        poll = poll,
                        votes = pollVotes,
                        currentUserId = currentUser.id,
                        onVote = { idx -> viewModel.votePoll(poll, idx) },
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Members & Roles (${memberships.size})",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                )
                if (canModerate) {
                    BadgePill(
                        text = "Mod Mode",
                        accent = AmberGold,
                        icon = { Icon(Icons.Rounded.Shield, null, tint = AmberGold, modifier = Modifier.size(12.dp)) },
                    )
                }
            }
        }

        items(memberships, key = { "${it.squadId}_${it.userId}" }) { member ->
            val user = userMap[member.userId] ?: return@items
            var menuOpen by remember { mutableStateOf(false) }
            GlassCard(
                borderColor = GlassBorderSubtle,
                contentPadding = PaddingValues(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    UserAvatar(
                        displayName = user.displayName,
                        accentHex = user.accentHex,
                        avatarUri = user.avatarUri,
                        size = 44.dp,
                        online = user.online,
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(user.displayName, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Spacer(Modifier.width(6.dp))
                            BadgePill(
                                text = member.role,
                                accent = when (member.role) {
                                    "ADMIN" -> AmberGold
                                    "MODERATOR" -> NeonBlue
                                    else -> TextSecondary
                                },
                            )
                        }
                        Text("@${user.username} · ${user.points} XP", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                    }
                    if (canModerate && user.id != currentUser.id) {
                        Box {
                            IconButton(onClick = { menuOpen = true }) {
                                Icon(Icons.Rounded.MoreVert, contentDescription = "Manage member", tint = TextSecondary)
                            }
                            DropdownMenu(
                                expanded = menuOpen,
                                onDismissRequest = { menuOpen = false },
                                containerColor = ObsidianElevated,
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Make Moderator", color = TextPrimary) },
                                    leadingIcon = { Icon(Icons.Rounded.Shield, null, tint = NeonBlue) },
                                    onClick = {
                                        menuOpen = false
                                        viewModel.setMemberRole(squad.id, user.id, "MODERATOR")
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Make Admin", color = TextPrimary) },
                                    leadingIcon = { Icon(Icons.Rounded.AdminPanelSettings, null, tint = AmberGold) },
                                    onClick = {
                                        menuOpen = false
                                        viewModel.setMemberRole(squad.id, user.id, "ADMIN")
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Set Member", color = TextPrimary) },
                                    onClick = {
                                        menuOpen = false
                                        viewModel.setMemberRole(squad.id, user.id, "MEMBER")
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Remove from squad", color = RoseAlert) },
                                    leadingIcon = { Icon(Icons.Rounded.PersonRemove, null, tint = RoseAlert) },
                                    onClick = {
                                        menuOpen = false
                                        viewModel.removeSquadMember(squad.id, user.id)
                                    },
                                )
                            }
                        }
                    } else if (user.id != currentUser.id) {
                        IconButton(onClick = { viewModel.openDirectChat(user) }) {
                            Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = "Message", tint = NeonBlue)
                        }
                    }
                }
            }
        }

        if (isJoined) {
            item {
                TextButton(
                    onClick = {
                        viewModel.leaveSquad(squad.id)
                        onBack()
                    },
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .height(48.dp),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ExitToApp, null, tint = RoseAlert)
                    Spacer(Modifier.width(8.dp))
                    Text("Leave Squad", color = RoseAlert)
                }
            }
        }
    }

    if (showQrSheet) {
        QrInviteSheet(
            squad = squad,
            onDismiss = { showQrSheet = false },
            onCopied = { viewModel.toast("Invite link copied!") },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QrInviteSheet(
    squad: SquadEntity,
    onDismiss: () -> Unit,
    onCopied: () -> Unit,
) {
    val context = LocalContext.current
    val inviteUrl = "squadx://join/${squad.inviteCode}"

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = ObsidianSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
        ) {
            QrInviteCard(
                squadName = squad.name,
                inviteCode = squad.inviteCode,
                isPrivate = squad.privateSquad,
                onCopy = {
                    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cb.setPrimaryClip(ClipData.newPlainText("SquadX Invite", inviteUrl))
                    onCopied()
                },
                onShare = {
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(
                            Intent.EXTRA_TEXT,
                            "Join my squad '${squad.name}' on SquadX!\nInvite Code: ${squad.inviteCode}\nLink: $inviteUrl\n\nPowered by Subham Nayak"
                        )
                    }
                    context.startActivity(Intent.createChooser(intent, "Share SquadX Invite"))
                },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateSquadSheet(
    onDismiss: () -> Unit,
    onCreate: (name: String, description: String, category: String, isPrivate: Boolean) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Gaming") }
    var isPrivate by remember { mutableStateOf(false) }
    val categories = listOf("Gaming", "Music", "Creators", "Community")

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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Create a Squad", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
            SquadXTextField(
                value = name,
                onValueChange = { name = it },
                label = "Squad Name",
                placeholder = "e.g. Neon Racers",
                modifier = Modifier.testTag("create_squad_name_input"),
            )
            SquadXTextField(
                value = description,
                onValueChange = { description = it },
                label = "Description",
                placeholder = "What is your squad about?",
                singleLine = false,
                maxLines = 3,
            )
            Text("Category", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(categories) { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat) },
                        modifier = Modifier.height(48.dp),
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Private Squad", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    Text("Require invite link or QR code to join", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                }
                Switch(
                    checked = isPrivate,
                    onCheckedChange = { isPrivate = it },
                    colors = SwitchDefaults.colors(checkedTrackColor = ElectricPurple),
                )
            }
            NeonGradientButton(
                text = "Create Squad",
                onClick = { onCreate(name, description, category, isPrivate) },
                enabled = name.trim().length >= 3,
                modifier = Modifier.fillMaxWidth(),
                testTag = "create_squad_submit_button",
            )
        }
    }
}

@Composable
private fun JoinByInviteDialog(
    onDismiss: () -> Unit,
    onJoinCode: (String) -> Unit,
) {
    var code by remember { mutableStateOf("") }
    Dialog(onDismissRequest = onDismiss) {
        GlassCard(borderColor = GlassBorderCyan, fillColor = ObsidianSurface) {
            Text("Join via Invite Code", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
            Spacer(Modifier.height(6.dp))
            Text(
                "Enter a public squad invite code shared by a squad member.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
            Spacer(Modifier.height(12.dp))
            SquadXTextField(
                value = code,
                onValueChange = { code = it },
                label = "Invite Code",
                placeholder = "SQX-XXXXX-XXXX",
                modifier = Modifier.testTag("invite_code_input"),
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
                    text = "Join",
                    onClick = { onJoinCode(code) },
                    enabled = code.trim().length >= 4,
                    modifier = Modifier.weight(1f),
                    testTag = "invite_code_submit_button",
                )
            }
        }
    }
}
