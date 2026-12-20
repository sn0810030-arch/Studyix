package com.example.ui.screens

import android.Manifest
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.BlockedUser
import com.example.data.model.PostEntity
import com.example.data.model.SquadEntity
import com.example.data.model.SquadMemberEntity
import com.example.data.model.UserAccount
import com.example.data.model.UserReport
import com.example.ui.SquadXTab
import com.example.ui.SquadXViewModel
import com.example.ui.components.BadgePill
import com.example.ui.components.CoverMedia
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.UserAvatar
import com.example.ui.theme.AmberGold
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.ElectricPurpleBright
import com.example.ui.theme.GlassBorderCyan
import com.example.ui.theme.GlassBorderPurple
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.RoseAlert
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.formatRelativeTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    viewModel: SquadXViewModel,
    currentUser: UserAccount,
    allUsers: List<UserAccount>,
    squads: List<SquadEntity>,
    memberships: List<SquadMemberEntity>,
    posts: List<PostEntity>,
    followingCount: Int,
    followersCount: Int,
    blockedUsers: List<BlockedUser>,
    reports: List<UserReport>,
    onSignOut: () -> Unit,
) {
    var tab by remember { mutableStateOf(0) } // 0=Activity, 1=Squads, 2=Settings
    var showEditSheet by remember { mutableStateOf(false) }

    val notifPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.toast(if (granted) "Notification alerts enabled!" else "Notifications disabled in system settings.")
    }

    val mySquads = remember(squads, memberships, currentUser.id) {
        val ids = memberships.filter { it.userId == currentUser.id }.map { it.squadId }.toSet()
        squads.filter { it.id in ids }
    }
    val myPosts = remember(posts, currentUser.id) {
        posts.filter { it.authorId == currentUser.id }
    }
    val userMap = remember(allUsers) { allUsers.associateBy { it.id } }

    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 640.dp),
        contentPadding = PaddingValues(bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Box(modifier = Modifier.fillMaxWidth()) {
                CoverMedia(
                    coverKey = "hero",
                    mediaUri = null,
                    contentDescription = "Profile banner",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(145.dp),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(145.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(ObsidianVoid.copy(alpha = 0.25f), ObsidianVoid)
                            )
                        )
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 86.dp, start = 16.dp, end = 16.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        UserAvatar(
                            displayName = currentUser.displayName,
                            accentHex = currentUser.accentHex,
                            avatarUri = currentUser.avatarUri,
                            size = 90.dp,
                            online = currentUser.showOnlineStatus,
                            showRing = true,
                            ringGradient = true,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { showEditSheet = true },
                                border = BorderStroke(1.dp, GlassBorderCyan),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("profile_edit_button"),
                            ) {
                                Icon(Icons.Rounded.Edit, null, modifier = Modifier.size(16.dp), tint = NeonBlue)
                                Spacer(Modifier.width(6.dp))
                                Text("Edit Profile", color = TextPrimary)
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(currentUser.displayName, style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
                        Spacer(Modifier.width(8.dp))
                        BadgePill(
                            text = "${currentUser.points} XP",
                            accent = AmberGold,
                            icon = { Icon(Icons.Rounded.Bolt, null, tint = AmberGold, modifier = Modifier.size(12.dp)) },
                        )
                    }
                    Text("@${currentUser.username}", style = MaterialTheme.typography.labelMedium, color = NeonBlue)
                    if (currentUser.bio.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(currentUser.bio, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }

                    Spacer(Modifier.height(14.dp))
                    GlassCard(
                        borderColor = GlassBorderPurple.copy(alpha = 0.45f),
                        contentPadding = PaddingValues(vertical = 12.dp, horizontal = 8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            StatBlock("Posts", myPosts.size.toString())
                            StatBlock("Squads", mySquads.size.toString())
                            StatBlock("Following", followingCount.toString())
                            StatBlock("Followers", followersCount.toString())
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("Activity", "Squads", "Settings").forEachIndexed { idx, label ->
                    FilterChip(
                        selected = tab == idx,
                        onClick = { tab = idx },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricPurple.copy(alpha = 0.25f),
                            selectedLabelColor = TextPrimary,
                            containerColor = ObsidianCard,
                            labelColor = TextSecondary,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = tab == idx,
                            borderColor = GlassBorderSubtle,
                            selectedBorderColor = ElectricPurple,
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("profile_tab_$idx"),
                    )
                }
            }
        }

        when (tab) {
            0 -> {
                if (myPosts.isEmpty()) {
                    item {
                        GlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                        ) {
                            Text("No posts yet", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Share updates, photos, or live polls from the Home feed to grow your activity timeline.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                    }
                } else {
                    items(myPosts, key = { it.id }) { p ->
                        GlassCard(
                            borderColor = GlassBorderSubtle,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(p.squadName ?: "SquadX Feed", style = MaterialTheme.typography.labelSmall, color = ElectricPurpleBright)
                                Text(formatRelativeTime(p.createdAt), style = MaterialTheme.typography.bodySmall, color = TextMuted)
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(p.content, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "${p.likesCount} likes · ${p.commentsCount} comments",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
                            )
                        }
                    }
                }
            }

            1 -> {
                items(mySquads, key = { it.id }) { sq ->
                    GlassCard(
                        borderColor = Color(sq.accentHex).copy(alpha = 0.45f),
                        contentPadding = PaddingValues(12.dp),
                        onClick = {
                            viewModel.openSquadDetail(sq.id)
                            viewModel.selectTab(SquadXTab.SQUADS)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(sq.accentHex).copy(alpha = 0.25f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.Group, null, tint = Color(sq.accentHex))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(sq.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                Text("${sq.category} · ${sq.memberCount} members", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                            }
                            val role = memberships.firstOrNull { it.squadId == sq.id && it.userId == currentUser.id }?.role ?: "MEMBER"
                            BadgePill(text = role, accent = if (role == "ADMIN") AmberGold else NeonBlue)
                        }
                    }
                }
            }

            2 -> {
                // Privacy & Security
                item {
                    GlassCard(
                        borderColor = GlassBorderPurple,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Security, null, tint = ElectricPurpleBright)
                            Spacer(Modifier.width(8.dp))
                            Text("Privacy & Security", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        }
                        Spacer(Modifier.height(10.dp))
                        SettingSwitchRow(
                            title = "Private Account",
                            subtitle = "Only approved followers see full profile",
                            checked = currentUser.accountPrivate,
                            onChange = { v -> viewModel.updateSettings { it.copy(accountPrivate = v) } },
                        )
                        SettingSwitchRow(
                            title = "Show Online Status",
                            subtitle = "Display green dot in squads & chats",
                            checked = currentUser.showOnlineStatus,
                            onChange = { v -> viewModel.updateSettings { it.copy(showOnlineStatus = v) } },
                        )
                        SettingSwitchRow(
                            title = "Allow Direct Messages",
                            subtitle = "Accept DMs from squad members",
                            checked = currentUser.allowDmsFromStrangers,
                            onChange = { v -> viewModel.updateSettings { it.copy(allowDmsFromStrangers = v) } },
                        )
                    }
                }

                // Notifications
                item {
                    GlassCard(
                        borderColor = GlassBorderCyan.copy(alpha = 0.45f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Notifications, null, tint = NeonBlue)
                            Spacer(Modifier.width(8.dp))
                            Text("Notifications", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        }
                        Spacer(Modifier.height(10.dp))
                        SettingSwitchRow(
                            title = "Message Alerts",
                            subtitle = "Group chats & direct messages",
                            checked = currentUser.notifyMessages,
                            onChange = { v -> viewModel.updateSettings { it.copy(notifyMessages = v) } },
                        )
                        SettingSwitchRow(
                            title = "Squad Invitations",
                            subtitle = "Links, QR invites & join alerts",
                            checked = currentUser.notifyInvites,
                            onChange = { v -> viewModel.updateSettings { it.copy(notifyInvites = v) } },
                        )
                        SettingSwitchRow(
                            title = "Mentions & Polls",
                            subtitle = "When someone @mentions you",
                            checked = currentUser.notifyMentions,
                            onChange = { v -> viewModel.updateSettings { it.copy(notifyMentions = v) } },
                        )
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            Spacer(Modifier.height(6.dp))
                            OutlinedButton(
                                onClick = { notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS) },
                                border = BorderStroke(1.dp, GlassBorderCyan),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                            ) { Text("Allow System Notification Permission", color = NeonBlue) }
                        }
                    }
                }

                // Blocked & Moderation Log
                item {
                    GlassCard(
                        borderColor = GlassBorderSubtle,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Block, null, tint = RoseAlert)
                            Spacer(Modifier.width(8.dp))
                            Text("Blocked Users (${blockedUsers.size})", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        }
                        if (blockedUsers.isEmpty()) {
                            Spacer(Modifier.height(6.dp))
                            Text("No blocked users.", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                        } else {
                            blockedUsers.forEach { b ->
                                val u = userMap[b.blockedId]
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(u?.displayName ?: b.blockedId, color = TextPrimary)
                                    TextButton(
                                        onClick = { if (u != null) viewModel.toggleBlock(u) },
                                        modifier = Modifier.height(48.dp),
                                    ) { Text("Unblock", color = NeonBlue) }
                                }
                            }
                        }

                        if (reports.isNotEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Flag, null, tint = AmberGold, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Moderation Reports (${reports.size})", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            }
                            reports.take(3).forEach { r ->
                                Text(
                                    "• ${r.targetName}: ${r.reason}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    modifier = Modifier.padding(top = 4.dp),
                                )
                            }
                        }
                    }
                }

                // Branding & Storage Note
                item {
                    GlassCard(
                        borderColor = GlassBorderPurple.copy(alpha = 0.45f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        Text("SquadX · Version 1.0", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Spacer(Modifier.height(4.dp))
                        Text("Powered by Subham Nayak", style = MaterialTheme.typography.labelLarge, color = NeonBlue)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Connected to Cloud Firestore & Google Sign-In for real-time squad sync. Media picking uses Android Photo Picker; configure Firebase Storage and Cloud Messaging in the Firebase Console for cloud media hosting and background push alerts.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted,
                        )
                    }
                }

                item {
                    OutlinedButton(
                        onClick = onSignOut,
                        border = BorderStroke(1.dp, RoseAlert.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .height(52.dp)
                            .testTag("profile_sign_out_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, null, tint = RoseAlert)
                        Spacer(Modifier.width(8.dp))
                        Text("Sign Out", color = RoseAlert, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showEditSheet) {
        EditProfileSheet(
            user = currentUser,
            onDismiss = { showEditSheet = false },
            onSave = { name, username, bio, avatar ->
                viewModel.updateProfile(name, username, bio, avatar) { ok ->
                    if (ok) showEditSheet = false
                }
            },
        )
    }
}

@Composable
private fun StatBlock(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextMuted)
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = ElectricPurple),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditProfileSheet(
    user: UserAccount,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String?) -> Unit,
) {
    var name by remember { mutableStateOf(user.displayName) }
    var username by remember { mutableStateOf(user.username) }
    var bio by remember { mutableStateOf(user.bio) }
    var avatarUri by remember { mutableStateOf(user.avatarUri) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) avatarUri = uri.toString()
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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Edit Profile", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .background(ObsidianCard)
                        .border(1.5.dp, GlassBorderCyan, CircleShape)
                        .clickable { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    contentAlignment = Alignment.Center,
                ) {
                    if (!avatarUri.isNullOrBlank()) {
                        AsyncImage(
                            model = avatarUri,
                            contentDescription = "Profile photo preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize(),
                        )
                    } else {
                        Icon(Icons.Rounded.AddAPhoto, contentDescription = "Pick photo", tint = NeonBlue)
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column {
                    Text("Profile Picture", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    Text("Tap avatar to pick from gallery", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                }
            }
            SquadXTextField(
                value = name,
                onValueChange = { name = it },
                label = "Display Name",
                placeholder = "Your name",
                leadingIcon = { Icon(Icons.Rounded.Person, null, tint = ElectricPurpleBright) },
            )
            SquadXTextField(
                value = username,
                onValueChange = { username = it },
                label = "Unique Username",
                placeholder = "username",
                leadingIcon = { Icon(Icons.Rounded.AlternateEmail, null, tint = NeonBlue) },
            )
            SquadXTextField(
                value = bio,
                onValueChange = { bio = it },
                label = "Bio",
                placeholder = "Tell squads about yourself...",
                singleLine = false,
                maxLines = 3,
            )
            NeonGradientButton(
                text = "Save Changes",
                onClick = { onSave(name, username, bio, avatarUri) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("edit_profile_save_button"),
            )
        }
    }
}
