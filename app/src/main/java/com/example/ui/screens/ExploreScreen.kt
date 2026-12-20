package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.HowToVote
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.SeedData
import com.example.data.model.ChallengeEntity
import com.example.data.model.SquadEntity
import com.example.data.model.UserAccount
import com.example.ui.SquadXViewModel
import com.example.ui.components.BadgePill
import com.example.ui.components.CoverMedia
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.UserAvatar
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CyberMagenta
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
import com.example.ui.theme.OnlineEmerald
import com.example.ui.theme.RoseAlert
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ExploreScreen(
    viewModel: SquadXViewModel,
    currentUser: UserAccount,
    allUsers: List<UserAccount>,
    squads: List<SquadEntity>,
    challenges: List<ChallengeEntity>,
    followingIds: Set<String>,
    blockedIds: Set<String>,
) {
    var search by remember { mutableStateOf("") }
    var activeSection by remember { mutableStateOf(0) } // 0=Arcade, 1=Challenges, 2=Leaderboard, 3=People
    var showQuiz by remember { mutableStateOf(false) }
    var showTruthOrDare by remember { mutableStateOf(false) }
    var showVotingGame by remember { mutableStateOf(false) }

    val rankedUsers = remember(allUsers) { allUsers.sortedByDescending { it.points } }
    val filteredUsers = remember(allUsers, search, currentUser.id, blockedIds) {
        val q = search.trim().lowercase()
        allUsers.filter {
            it.id != currentUser.id && it.id !in blockedIds &&
                (q.isEmpty() || it.displayName.lowercase().contains(q) || it.username.lowercase().contains(q) || it.bio.lowercase().contains(q))
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Text("Explore & Play", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
            Text("Games, challenges, rankings & people", style = MaterialTheme.typography.bodySmall, color = TextMuted)
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .widthIn(max = 640.dp)
                .align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                SquadXTextField(
                    value = search,
                    onValueChange = { search = it },
                    label = "Discover",
                    placeholder = "Search creators, games, challenges...",
                    leadingIcon = { Icon(Icons.Rounded.Search, null, tint = TextSecondary) },
                    modifier = Modifier.testTag("explore_search_input"),
                )
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Arcade", "Challenges", "Leaderboard", "People").forEachIndexed { idx, label ->
                        item {
                            FilterChip(
                                selected = activeSection == idx,
                                onClick = { activeSection = idx },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NeonBlue.copy(alpha = 0.2f),
                                    selectedLabelColor = TextPrimary,
                                    containerColor = ObsidianCard,
                                    labelColor = TextSecondary,
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = activeSection == idx,
                                    borderColor = GlassBorderSubtle,
                                    selectedBorderColor = NeonBlue,
                                ),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("explore_tab_$idx"),
                            )
                        }
                    }
                }
            }

            when (activeSection) {
                0 -> {
                    // Featured hero banner
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .border(1.dp, GlassBorderPurple, RoundedCornerShape(22.dp))
                                .clickable { showQuiz = true },
                        ) {
                            CoverMedia(
                                coverKey = "hero",
                                mediaUri = null,
                                contentDescription = "SquadX Arena",
                                modifier = Modifier.matchParentSize(),
                            )
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(ObsidianVoid.copy(alpha = 0.92f), Color.Transparent)
                                        )
                                    )
                            )
                            Column(
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .padding(18.dp),
                            ) {
                                BadgePill(text = "LIVE ARENA", accent = NeonBlue)
                                Spacer(Modifier.height(8.dp))
                                Text("SquadX Game Night", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                                Text("Earn XP & climb the leaderboard", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            GameTile(
                                title = "Group Quiz",
                                subtitle = "5-round trivia",
                                badge = "+100 XP",
                                icon = Icons.Rounded.Quiz,
                                accent = ElectricPurple,
                                onClick = { showQuiz = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("game_quiz_card"),
                            )
                            GameTile(
                                title = "Truth / Dare",
                                subtitle = "Neon deck",
                                badge = "+20 XP",
                                icon = Icons.Rounded.Casino,
                                accent = CyberMagenta,
                                onClick = { showTruthOrDare = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("game_tod_card"),
                            )
                        }
                    }

                    item {
                        GameTile(
                            title = "This or That Voting Game",
                            subtitle = "Rapid-fire squad debates with instant matchup voting",
                            badge = "+25 XP",
                            icon = Icons.Rounded.HowToVote,
                            accent = NeonBlue,
                            onClick = { showVotingGame = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("game_voting_card"),
                        )
                    }

                    item {
                        Text("Trending Squads", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    }

                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(squads, key = { it.id }) { sq ->
                                GlassCard(
                                    borderColor = Color(sq.accentHex).copy(alpha = 0.45f),
                                    contentPadding = PaddingValues(12.dp),
                                    onClick = {
                                        viewModel.openSquadDetail(sq.id)
                                        viewModel.selectTab(com.example.ui.SquadXTab.SQUADS)
                                    },
                                    modifier = Modifier.width(196.dp),
                                ) {
                                    CoverMedia(
                                        coverKey = sq.coverKey,
                                        mediaUri = null,
                                        contentDescription = sq.name,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(84.dp)
                                            .clip(RoundedCornerShape(12.dp)),
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        sq.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        "${sq.memberCount} members · ${sq.category}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextMuted,
                                    )
                                }
                            }
                        }
                    }
                }

                1 -> {
                    items(challenges, key = { it.id }) { ch ->
                        val accent = Color(ch.accentHex)
                        GlassCard(borderColor = accent.copy(alpha = 0.4f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                BadgePill(text = ch.category, accent = accent)
                                BadgePill(text = "+${ch.rewardPoints} XP", accent = AmberGold)
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(ch.title, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                            Spacer(Modifier.height(4.dp))
                            Text(ch.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            Spacer(Modifier.height(10.dp))
                            LinearProgressIndicator(
                                progress = { ch.progressPercent / 100f },
                                color = accent,
                                trackColor = ObsidianElevated,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    "${ch.participantsCount} joined · ${ch.progressPercent}% done",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextMuted,
                                )
                                TextButton(
                                    onClick = { viewModel.toggleChallenge(ch) },
                                    modifier = Modifier.height(48.dp),
                                ) {
                                    Text(
                                        text = when {
                                            ch.progressPercent >= 100 -> "Completed"
                                            ch.joinedByMe -> "Log +25%"
                                            else -> "Join Challenge"
                                        },
                                        color = if (ch.progressPercent >= 100) OnlineEmerald else accent,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                }

                2 -> {
                    item {
                        GlassCard(
                            borderColor = AmberGold.copy(alpha = 0.5f),
                            contentPadding = PaddingValues(14.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.EmojiEvents, null, tint = AmberGold, modifier = Modifier.size(28.dp))
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text("SquadX Leaderboard", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    val myRank = rankedUsers.indexOfFirst { it.id == currentUser.id } + 1
                                    Text(
                                        "You are ranked #$myRank with ${currentUser.points} XP",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = NeonBlue,
                                    )
                                }
                            }
                        }
                    }

                    itemsIndexed(rankedUsers, key = { _, u -> u.id }) { index, u ->
                        val isMe = u.id == currentUser.id
                        val rankColor = when (index) {
                            0 -> AmberGold
                            1 -> Color(0xFFCBD5E1)
                            2 -> Color(0xFFCD7F32)
                            else -> TextMuted
                        }
                        GlassCard(
                            borderColor = if (isMe) NeonBlue else GlassBorderSubtle,
                            contentPadding = PaddingValues(12.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "#${index + 1}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = rankColor,
                                    modifier = Modifier.width(34.dp),
                                )
                                UserAvatar(
                                    displayName = u.displayName,
                                    accentHex = u.accentHex,
                                    avatarUri = u.avatarUri,
                                    size = 42.dp,
                                    online = u.online,
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isMe) "${u.displayName} (You)" else u.displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary,
                                    )
                                    Text("@${u.username}", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                                }
                                BadgePill(
                                    text = "${u.points} XP",
                                    accent = if (index == 0) AmberGold else ElectricPurpleBright,
                                    icon = { Icon(Icons.Rounded.Bolt, null, tint = if (index == 0) AmberGold else ElectricPurpleBright, modifier = Modifier.size(12.dp)) },
                                )
                            }
                        }
                    }
                }

                3 -> {
                    items(filteredUsers, key = { it.id }) { u ->
                        val isFollowing = u.id in followingIds
                        GlassCard(
                            borderColor = GlassBorderSubtle,
                            contentPadding = PaddingValues(12.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                UserAvatar(
                                    displayName = u.displayName,
                                    accentHex = u.accentHex,
                                    avatarUri = u.avatarUri,
                                    size = 46.dp,
                                    online = u.online,
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(u.displayName, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                    Text("@${u.username}", style = MaterialTheme.typography.bodySmall, color = NeonBlue)
                                    Text(
                                        u.bio,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                OutlinedButton(
                                    onClick = { viewModel.toggleFollow(u.id) },
                                    border = BorderStroke(1.dp, if (isFollowing) GlassBorderSubtle else NeonBlue),
                                    modifier = Modifier.height(48.dp),
                                ) {
                                    Text(
                                        if (isFollowing) "Following" else "Follow",
                                        color = if (isFollowing) TextSecondary else NeonBlue,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showQuiz) {
        GroupQuizSheet(
            onDismiss = { showQuiz = false },
            onComplete = { pts ->
                viewModel.awardGamePoints(pts, "Group Trivia Quiz")
                showQuiz = false
            },
        )
    }

    if (showTruthOrDare) {
        TruthOrDareSheet(
            onDismiss = { showTruthOrDare = false },
            onCompleteRound = { viewModel.awardGamePoints(20, "Truth or Dare") },
        )
    }

    if (showVotingGame) {
        VotingGameSheet(
            onDismiss = { showVotingGame = false },
            onComplete = {
                viewModel.awardGamePoints(25, "This or That Voting")
                showVotingGame = false
            },
        )
    }
}

@Composable
private fun GameTile(
    title: String,
    subtitle: String,
    badge: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    GlassCard(
        borderColor = accent.copy(alpha = 0.45f),
        onClick = onClick,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(24.dp))
            }
            BadgePill(text = badge, accent = accent)
        }
        Spacer(Modifier.height(12.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GroupQuizSheet(
    onDismiss: () -> Unit,
    onComplete: (Int) -> Unit,
) {
    val questions = SeedData.quizQuestions
    var index by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var selectedOpt by remember { mutableStateOf<Int?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = ObsidianSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 30.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (index >= questions.size) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(Icons.Rounded.EmojiEvents, null, tint = AmberGold, modifier = Modifier.size(64.dp))
                    Spacer(Modifier.height(10.dp))
                    Text("Quiz Complete!", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
                    Text(
                        "You scored $score / ${questions.size} (+${score * 20} XP)",
                        style = MaterialTheme.typography.titleMedium,
                        color = NeonBlue,
                    )
                    Spacer(Modifier.height(18.dp))
                    NeonGradientButton(
                        text = "Claim XP & Close",
                        onClick = { onComplete(score * 20) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            } else {
                val q = questions[index]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BadgePill(text = "${q.category} · ${index + 1}/${questions.size}", accent = NeonBlue)
                    Text("Score: $score", style = MaterialTheme.typography.labelLarge, color = AmberGold)
                }
                Text(q.prompt, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                q.options.forEachIndexed { idx, opt ->
                    val answered = selectedOpt != null
                    val isCorrect = idx == q.correctIndex
                    val isPicked = idx == selectedOpt
                    val border = when {
                        answered && isCorrect -> OnlineEmerald
                        answered && isPicked && !isCorrect -> RoseAlert
                        else -> GlassBorderSubtle
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = when {
                            answered && isCorrect -> OnlineEmerald.copy(alpha = 0.16f)
                            answered && isPicked -> RoseAlert.copy(alpha = 0.16f)
                            else -> ObsidianCard
                        },
                        border = BorderStroke(1.dp, border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .clickable(enabled = !answered) {
                                selectedOpt = idx
                                if (idx == q.correctIndex) score++
                            },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(opt, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                            if (answered && isCorrect) {
                                Icon(Icons.Rounded.CheckCircle, null, tint = OnlineEmerald)
                            } else if (answered && isPicked) {
                                Icon(Icons.Rounded.Close, null, tint = RoseAlert)
                            }
                        }
                    }
                }
                NeonGradientButton(
                    text = if (index == questions.lastIndex) "See Results" else "Next Question",
                    enabled = selectedOpt != null,
                    onClick = {
                        selectedOpt = null
                        index++
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TruthOrDareSheet(
    onDismiss: () -> Unit,
    onCompleteRound: () -> Unit,
) {
    var mode by remember { mutableStateOf("TRUTH") }
    var truthIdx by remember { mutableIntStateOf(0) }
    var dareIdx by remember { mutableIntStateOf(0) }

    val cardText = if (mode == "TRUTH") SeedData.truths[truthIdx % SeedData.truths.size]
    else SeedData.dares[dareIdx % SeedData.dares.size]

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = ObsidianSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 30.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("Truth or Dare", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { mode = "TRUTH"; truthIdx++ },
                    border = BorderStroke(1.5.dp, if (mode == "TRUTH") NeonBlue else GlassBorderSubtle),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                ) { Text("Truth", color = NeonBlue) }
                OutlinedButton(
                    onClick = { mode = "DARE"; dareIdx++ },
                    border = BorderStroke(1.5.dp, if (mode == "DARE") CyberMagenta else GlassBorderSubtle),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                ) { Text("Dare", color = CyberMagenta) }
            }

            GlassCard(
                borderColor = if (mode == "TRUTH") GlassBorderCyan else CyberMagenta.copy(alpha = 0.6f),
                fillColor = ObsidianElevated,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    AnimatedContent(targetState = cardText, label = "todCard") { txt ->
                        Text(
                            text = txt,
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BadgePill(text = mode, accent = if (mode == "TRUTH") NeonBlue else CyberMagenta)
                    IconButton(onClick = { if (mode == "TRUTH") truthIdx++ else dareIdx++ }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Next card", tint = TextSecondary)
                    }
                }
            }

            NeonGradientButton(
                text = "Completed! Claim +20 XP",
                onClick = {
                    onCompleteRound()
                    if (mode == "TRUTH") truthIdx++ else dareIdx++
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VotingGameSheet(
    onDismiss: () -> Unit,
    onComplete: () -> Unit,
) {
    val pairs = SeedData.votingMatchups
    var idx by remember { mutableIntStateOf(0) }
    var votedSide by remember { mutableStateOf<Int?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = ObsidianSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 30.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (idx >= pairs.size) {
                Text("All Matchups Done!", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                Text("Thanks for voting with the squad.", color = TextSecondary)
                NeonGradientButton(
                    text = "Collect +25 XP",
                    onClick = onComplete,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                val (left, right) = pairs[idx]
                BadgePill(text = "ROUND ${idx + 1} OF ${pairs.size}", accent = NeonBlue)
                Text("Pick Your Vibe", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                listOf(0 to left, 1 to right).forEach { (side, label) ->
                    val chosen = votedSide == side
                    val fakeBaseline = if (side == 0) 58 else 42
                    GlassCard(
                        borderColor = if (chosen) NeonBlue else GlassBorderSubtle,
                        onClick = { if (votedSide == null) votedSide = side },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(label, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            if (votedSide != null) {
                                Text(
                                    "$fakeBaseline%",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (chosen) NeonBlue else TextSecondary,
                                )
                            }
                        }
                    }
                }
                NeonGradientButton(
                    text = if (idx == pairs.lastIndex) "Finish" else "Next Matchup",
                    enabled = votedSide != null,
                    onClick = {
                        votedSide = null
                        idx++
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
