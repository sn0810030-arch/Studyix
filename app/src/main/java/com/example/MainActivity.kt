package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.remote.FirestoreRepository
import com.example.ui.SquadXTab
import com.example.ui.SquadXViewModel
import com.example.ui.auth.attemptAutoSignIn
import com.example.ui.auth.authStateFlow
import com.example.ui.auth.onGoogleSignInClicked
import com.example.ui.auth.signOutWithCredentials
import com.example.ui.components.SquadXAmbientBackground
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CallLoungeOverlay
import com.example.ui.screens.ChatsScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.NotificationsSheet
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SquadsScreen
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.GlassBorderCyan
import com.example.ui.theme.GlassBorderPurple
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.RoseAlert
import com.example.ui.theme.SquadXTheme
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            SquadXTheme {
                SquadXApp()
            }
        }
    }
}

private data class NavMeta(
    val tab: SquadXTab,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val NAV_ITEMS = listOf(
    NavMeta(SquadXTab.HOME, Icons.Rounded.Home, Icons.Outlined.Home),
    NavMeta(SquadXTab.SQUADS, Icons.Rounded.Groups, Icons.Outlined.Groups),
    NavMeta(SquadXTab.CHATS, Icons.AutoMirrored.Rounded.Chat, Icons.AutoMirrored.Outlined.Chat),
    NavMeta(SquadXTab.EXPLORE, Icons.Rounded.Explore, Icons.Outlined.Explore),
    NavMeta(SquadXTab.PROFILE, Icons.Rounded.Person, Icons.Outlined.Person),
)

@Composable
fun SquadXApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val authUser by remember { Firebase.auth.authStateFlow() }
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    var autoSignInChecked by remember { mutableStateOf(Firebase.auth.currentUser != null) }
    var authLoading by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        if (Firebase.auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                scope = scope,
                onAuthSuccess = {
                    authError = null
                    autoSignInChecked = true
                },
                onUnauthenticated = {
                    autoSignInChecked = true
                },
            )
        } else {
            autoSignInChecked = true
        }
    }

    val user = authUser
    when {
        !autoSignInChecked -> {
            SquadXAmbientBackground {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = NeonBlue)
                }
            }
        }

        user == null -> {
            AuthScreen(
                isLoading = authLoading,
                errorMessage = authError,
                onGoogleSignIn = {
                    authLoading = true
                    authError = null
                    onGoogleSignInClicked(
                        context = context,
                        credentialManager = credentialManager,
                        scope = scope,
                        onAuthSuccess = {
                            authLoading = false
                            authError = null
                        },
                        onAuthError = { msg ->
                            authLoading = false
                            authError = msg
                        },
                        onAuthCancelled = {
                            authLoading = false
                        },
                    )
                },
            )
        }

        else -> {
            val uid = user.uid
            key(uid) {
                SquadXSignedInEntry(
                    firebaseUser = user,
                    onSignOut = {
                        signOutWithCredentials(credentialManager, scope)
                    },
                )
            }
        }
    }
}

@Composable
private fun SquadXSignedInEntry(
    firebaseUser: FirebaseUser,
    onSignOut: () -> Unit,
) {
    val context = LocalContext.current
    val uid = firebaseUser.uid
    val databaseId = remember(context) {
        context.applicationContext.getString(R.string.firestore_database_id)
    }
    val repository = remember(databaseId) {
        FirestoreRepository(
            db = FirebaseFirestore.getInstance(databaseId),
            auth = Firebase.auth,
        )
    }
    val viewModel: SquadXViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer {
                SquadXViewModel(
                    repo = repository,
                    currentUserId = uid,
                )
            }
        },
    )

    LaunchedEffect(uid) {
        repository.ensureUserProfile(firebaseUser)
            .onFailure { viewModel.toast(it.message ?: "Could not sync your profile") }
    }

    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    Scaffold(
        containerColor = ObsidianVoid,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = ObsidianElevated,
                    contentColor = TextPrimary,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .padding(horizontal = 12.dp)
                        .border(1.dp, GlassBorderCyan, RoundedCornerShape(14.dp)),
                )
            }
        },
    ) { _ ->
        val profile = currentUser
        if (profile == null) {
            SquadXAmbientBackground {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = NeonBlue)
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = "Syncing your SquadX profile...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted,
                        )
                    }
                }
            }
        } else {
            SquadXAuthenticatedShell(
                viewModel = viewModel,
                currentUser = profile,
                onSignOut = {
                    viewModel.resetNavigationState()
                    onSignOut()
                },
            )
        }
    }
}

@Composable
private fun SquadXAuthenticatedShell(
    viewModel: SquadXViewModel,
    currentUser: com.example.data.model.UserAccount,
    onSignOut: () -> Unit,
) {
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val activeChatId by viewModel.activeChatThreadId.collectAsStateWithLifecycle()
    val activeSquadId by viewModel.activeSquadDetailId.collectAsStateWithLifecycle()
    val showNotifications by viewModel.showNotifications.collectAsStateWithLifecycle()
    val callOverlay by viewModel.callOverlay.collectAsStateWithLifecycle()

    val allUsers by viewModel.allUsers.collectAsStateWithLifecycle()
    val squads by viewModel.squads.collectAsStateWithLifecycle()
    val memberships by viewModel.memberships.collectAsStateWithLifecycle()
    val chatThreads by viewModel.chatThreads.collectAsStateWithLifecycle()
    val stories by viewModel.stories.collectAsStateWithLifecycle()
    val posts by viewModel.posts.collectAsStateWithLifecycle()
    val polls by viewModel.polls.collectAsStateWithLifecycle()
    val pollVotes by viewModel.pollVotes.collectAsStateWithLifecycle()
    val challenges by viewModel.challenges.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val followingIds by viewModel.followingIds.collectAsStateWithLifecycle()
    val followersCount by viewModel.followersCount.collectAsStateWithLifecycle()
    val blockedUsers by viewModel.blockedUsers.collectAsStateWithLifecycle()
    val reports by viewModel.reports.collectAsStateWithLifecycle()

    val blockedIds = remember(blockedUsers) { blockedUsers.map { it.blockedId }.toSet() }
    val totalUnreadChats = remember(chatThreads) { chatThreads.sumOf { it.unreadCount } }

    // Hide bottom bar inside active full-screen chat room for spacious keyboard layout
    val inChatRoom = selectedTab == SquadXTab.CHATS && activeChatId != null

    SquadXAmbientBackground {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding(),
            ) {
                if (useRail && !inChatRoom) {
                    NavigationRail(
                        containerColor = ObsidianSurface.copy(alpha = 0.94f),
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        Spacer(Modifier.height(16.dp))
                        NAV_ITEMS.forEach { item ->
                            val selected = selectedTab == item.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.tab) },
                                icon = {
                                    Icon(
                                        if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.tab.label,
                                    )
                                },
                                label = { Text(item.tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = NeonBlue,
                                    selectedTextColor = NeonBlue,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted,
                                    indicatorColor = ElectricPurple.copy(alpha = 0.28f),
                                ),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    AnimatedContent(
                        targetState = selectedTab,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "tabSwitch",
                    ) { tab ->
                        when (tab) {
                            SquadXTab.HOME -> HomeScreen(
                                viewModel = viewModel,
                                currentUser = currentUser,
                                users = allUsers,
                                squads = squads,
                                stories = stories,
                                posts = posts,
                                polls = polls,
                                pollVotes = pollVotes,
                                followingIds = followingIds,
                                blockedIds = blockedIds,
                                notifications = notifications,
                            )
                            SquadXTab.SQUADS -> SquadsScreen(
                                viewModel = viewModel,
                                currentUser = currentUser,
                                squads = squads,
                                memberships = memberships,
                                allUsers = allUsers,
                                polls = polls,
                                pollVotes = pollVotes,
                                activeSquadDetailId = activeSquadId,
                            )
                            SquadXTab.CHATS -> ChatsScreen(
                                viewModel = viewModel,
                                currentUser = currentUser,
                                threads = chatThreads,
                                allUsers = allUsers,
                                blockedIds = blockedIds,
                                activeThreadId = activeChatId,
                            )
                            SquadXTab.EXPLORE -> ExploreScreen(
                                viewModel = viewModel,
                                currentUser = currentUser,
                                allUsers = allUsers,
                                squads = squads,
                                challenges = challenges,
                                followingIds = followingIds,
                                blockedIds = blockedIds,
                            )
                            SquadXTab.PROFILE -> ProfileScreen(
                                viewModel = viewModel,
                                currentUser = currentUser,
                                allUsers = allUsers,
                                squads = squads,
                                memberships = memberships,
                                posts = posts,
                                followingCount = followingIds.size,
                                followersCount = followersCount,
                                blockedUsers = blockedUsers,
                                reports = reports,
                                onSignOut = onSignOut,
                            )
                        }
                    }

                    // Sleek Floating Glass Bottom Navigation Bar
                    if (!useRail && !inChatRoom) {
                        SquadXBottomBar(
                            selectedTab = selectedTab,
                            unreadChats = totalUnreadChats,
                            onSelect = viewModel::selectTab,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                        )
                    }
                }
            }
        }
    }

    if (showNotifications) {
        NotificationsSheet(
            notifications = notifications,
            onMarkRead = viewModel::markNotificationRead,
            onMarkAllRead = viewModel::markAllNotificationsRead,
            onDismiss = { viewModel.setShowNotifications(false) },
        )
    }

    callOverlay?.let { activeCall ->
        CallLoungeOverlay(
            state = activeCall,
            currentUserName = currentUser.displayName,
            onToggleMute = { viewModel.updateCallState { it.copy(isMuted = !it.isMuted) } },
            onToggleCamera = { viewModel.updateCallState { it.copy(isCameraOn = !it.isCameraOn) } },
            onToggleScreenShare = { viewModel.updateCallState { it.copy(isScreenSharing = !it.isScreenSharing) } },
            onEndCall = viewModel::endCall,
        )
    }
}

@Composable
private fun SquadXBottomBar(
    selectedTab: SquadXTab,
    unreadChats: Int,
    onSelect: (SquadXTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = ObsidianSurface.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, GlassBorderPurple.copy(alpha = 0.55f)),
        shadowElevation = 12.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NAV_ITEMS.forEach { item ->
                val selected = selectedTab == item.tab
                val showChatBadge = item.tab == SquadXTab.CHATS && unreadChats > 0
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            if (selected) Brush.verticalGradient(
                                listOf(ElectricPurple.copy(alpha = 0.34f), NeonBlue.copy(alpha = 0.14f))
                            ) else Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                        )
                        .clickable { onSelect(item.tab) }
                        .testTag("nav_${item.tab.name.lowercase()}"),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box {
                            Icon(
                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                contentDescription = item.tab.label,
                                tint = if (selected) NeonBlue else TextMuted,
                                modifier = Modifier.size(23.dp),
                            )
                            if (showChatBadge) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(RoseAlert)
                                )
                            }
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = item.tab.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = if (selected) TextPrimary else TextMuted,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}
