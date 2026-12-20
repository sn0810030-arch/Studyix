package com.example.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.PollEntity
import com.example.data.model.PollVoteEntity
import com.example.data.model.optionsList
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.ElectricPurpleBright
import com.example.ui.theme.ElectricPurpleDeep
import com.example.ui.theme.GlassBorderCyan
import com.example.ui.theme.GlassBorderPurple
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.OnlineEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.QrCodeEncoder

@Composable
fun SquadXAmbientBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x367C3AED), Color.Transparent),
                        center = Offset(size.width * 0.12f, size.height * 0.06f),
                        radius = size.width * 0.9f,
                    ),
                    radius = size.width * 0.9f,
                    center = Offset(size.width * 0.12f, size.height * 0.06f),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x2400E5FF), Color.Transparent),
                        center = Offset(size.width * 0.92f, size.height * 0.34f),
                        radius = size.width * 0.78f,
                    ),
                    radius = size.width * 0.78f,
                    center = Offset(size.width * 0.92f, size.height * 0.34f),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x1EA855F7), Color.Transparent),
                        center = Offset(size.width * 0.3f, size.height * 0.92f),
                        radius = size.width * 0.85f,
                    ),
                    radius = size.width * 0.85f,
                    center = Offset(size.width * 0.3f, size.height * 0.92f),
                )
            }
    ) {
        content()
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    borderColor: Color = GlassBorderSubtle,
    fillColor: Color = GlassSurface,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val cardModifier = if (onClick != null) {
        modifier
            .clip(shape)
            .clickable(onClick = onClick)
    } else modifier

    Surface(
        modifier = cardModifier,
        shape = shape,
        color = fillColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 2.dp,
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

@Composable
fun NeonGradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    testTag: String? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
) {
    val tagMod = if (testTag != null) modifier.testTag(testTag) else modifier
    val gradient = Brush.horizontalGradient(
        colors = if (enabled) listOf(ElectricPurpleDeep, ElectricPurple, Color(0xFF00B8D9))
        else listOf(Color(0xFF282A3E), Color(0xFF282A3E))
    )
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = TextPrimary,
            disabledContainerColor = Color.Transparent,
            disabledContentColor = TextMuted,
        ),
        contentPadding = PaddingValues(0.dp),
        modifier = tagMod
            .height(52.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(gradient),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = TextPrimary,
                    strokeWidth = 2.dp,
                )
            } else {
                if (leadingIcon != null) {
                    leadingIcon()
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun UserAvatar(
    displayName: String,
    accentHex: Long,
    modifier: Modifier = Modifier,
    avatarUri: String? = null,
    size: Dp = 44.dp,
    online: Boolean = false,
    showRing: Boolean = false,
    ringGradient: Boolean = false,
) {
    val initials = remember(displayName) {
        displayName.trim().split(Regex("\\s+"))
            .filter { it.isNotEmpty() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
            .ifEmpty { "SX" }
    }
    val accent = Color(accentHex)

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        val outerMod = if (showRing) {
            Modifier
                .fillMaxSize()
                .border(
                    width = 2.dp,
                    brush = if (ringGradient) Brush.sweepGradient(listOf(ElectricPurple, NeonBlue, ElectricPurple))
                    else Brush.linearGradient(listOf(TextMuted.copy(alpha = 0.45f), TextMuted.copy(alpha = 0.45f))),
                    shape = CircleShape,
                )
                .padding(3.dp)
        } else {
            Modifier.fillMaxSize()
        }

        Box(
            modifier = outerMod
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(accent.copy(alpha = 0.85f), ObsidianElevated)
                    )
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (!avatarUri.isNullOrBlank()) {
                AsyncImage(
                    model = avatarUri,
                    contentDescription = "$displayName avatar",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Text(
                    text = initials,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = (size.value * 0.34f).sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = TextPrimary,
                )
            }
        }

        if (online) {
            val dotSize = (size * 0.27f).coerceIn(10.dp, 14.dp)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(dotSize)
                    .clip(CircleShape)
                    .background(OnlineEmerald)
                    .border(2.dp, ObsidianVoid, CircleShape)
            )
        }
    }
}

fun drawableForCoverKey(key: String?): Int = when (key) {
    "gaming" -> R.drawable.img_squad_gaming
    "music" -> R.drawable.img_squad_music
    "creators" -> R.drawable.img_squad_creators
    else -> R.drawable.img_squadx_hero
}

@Composable
fun CoverMedia(
    coverKey: String?,
    mediaUri: String?,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    when {
        !mediaUri.isNullOrBlank() && mediaUri.startsWith("res://") -> {
            val key = mediaUri.removePrefix("res://")
            Image(
                painter = painterResource(drawableForCoverKey(key)),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = modifier,
            )
        }
        !mediaUri.isNullOrBlank() -> {
            AsyncImage(
                model = mediaUri,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = modifier,
            )
        }
        else -> {
            Image(
                painter = painterResource(drawableForCoverKey(coverKey)),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = modifier,
            )
        }
    }
}

@Composable
fun SquadXWordmark(
    modifier: Modifier = Modifier,
    showTagline: Boolean = false,
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Image(
            painter = painterResource(R.drawable.img_squadx_icon),
            contentDescription = "SquadX logo",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .border(1.dp, GlassBorderPurple, RoundedCornerShape(10.dp)),
        )
        Spacer(Modifier.width(10.dp))
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "SQUAD",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp,
                    ),
                    color = TextPrimary,
                )
                Text(
                    text = "X",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp,
                    ),
                    color = NeonBlue,
                )
            }
            if (showTagline) {
                Text(
                    text = "Powered by Subham Nayak",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                )
            }
        }
    }
}

@Composable
fun BadgePill(
    text: String,
    accent: Color,
    modifier: Modifier = Modifier,
    icon: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(accent.copy(alpha = 0.16f))
            .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(50))
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            icon()
            Spacer(Modifier.width(4.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun EmptyStatePanel(
    title: String,
    subtitle: String,
    icon: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    GlassCard(
        modifier = modifier.fillMaxWidth(),
        borderColor = GlassBorderSubtle,
        contentPadding = PaddingValues(24.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(ElectricPurple.copy(alpha = 0.15f))
                    .border(1.dp, GlassBorderPurple, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                icon()
            }
            Spacer(Modifier.height(14.dp))
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Spacer(Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(16.dp))
                NeonGradientButton(
                    text = actionLabel,
                    onClick = onAction,
                    modifier = Modifier.fillMaxWidth(0.7f),
                )
            }
        }
    }
}

@Composable
fun PollCard(
    poll: PollEntity,
    votes: List<PollVoteEntity>,
    currentUserId: String,
    onVote: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val options = remember(poll.optionsPipe) { poll.optionsList() }
    val pollVotes = remember(votes, poll.id) { votes.filter { it.pollId == poll.id } }
    val totalVotes = pollVotes.size
    val mySelections = remember(pollVotes, currentUserId) {
        pollVotes.filter { it.userId == currentUserId }.map { it.optionIndex }.toSet()
    }
    val hasVoted = mySelections.isNotEmpty()

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow)),
        borderColor = GlassBorderCyan.copy(alpha = 0.35f),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = poll.squadName,
                style = MaterialTheme.typography.labelSmall,
                color = NeonBlue,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (poll.anonymous) {
                    BadgePill(
                        text = "Anonymous",
                        accent = ElectricPurpleBright,
                        icon = {
                            Icon(
                                Icons.Rounded.VisibilityOff,
                                contentDescription = null,
                                tint = ElectricPurpleBright,
                                modifier = Modifier.size(12.dp),
                            )
                        },
                    )
                }
                if (poll.multipleChoice) {
                    BadgePill(text = "Multi", accent = NeonBlue)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = poll.question,
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
        )
        Spacer(Modifier.height(12.dp))

        options.forEachIndexed { idx, option ->
            val count = pollVotes.count { it.optionIndex == idx }
            val fraction = if (totalVotes == 0) 0f else count.toFloat() / totalVotes.toFloat()
            val animatedFraction by animateFloatAsState(
                targetValue = if (hasVoted || totalVotes > 0) fraction else 0f,
                animationSpec = spring(stiffness = Spring.StiffnessLow),
                label = "pollBar",
            )
            val selected = idx in mySelections

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .height(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ObsidianCard)
                    .border(
                        width = 1.dp,
                        color = if (selected) NeonBlue else GlassBorderSubtle,
                        shape = RoundedCornerShape(12.dp),
                    )
                    .clickable { onVote(idx) },
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(animatedFraction)
                        .background(
                            if (selected) Brush.horizontalGradient(
                                listOf(ElectricPurple.copy(alpha = 0.55f), NeonBlue.copy(alpha = 0.45f))
                            ) else Brush.horizontalGradient(
                                listOf(Color(0x389D4EDD), Color(0x189D4EDD))
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (selected) {
                            Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = "Selected option",
                                tint = NeonBlue,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(
                            text = option,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            ),
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${(fraction * 100).toInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) NeonBlue else TextSecondary,
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "by ${if (poll.anonymous) "Anonymous poll" else poll.authorName}",
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted,
            )
            Text(
                text = "$totalVotes ${if (totalVotes == 1) "vote" else "votes"} · Live",
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
            )
        }
    }
}

@Composable
fun QrInviteCard(
    squadName: String,
    inviteCode: String,
    isPrivate: Boolean,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val inviteUrl = "squadx://join/$inviteCode"
    val matrix = remember(inviteUrl) { QrCodeEncoder.encode(inviteUrl) }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (isPrivate) {
            BadgePill(
                text = "Private Squad Invite",
                accent = ElectricPurpleBright,
                icon = {
                    Icon(
                        Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = ElectricPurpleBright,
                        modifier = Modifier.size(12.dp),
                    )
                },
            )
            Spacer(Modifier.height(10.dp))
        }
        Text(
            text = squadName,
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary,
        )
        Spacer(Modifier.height(14.dp))

        // Crisp high-contrast QR code frame with quiet zone
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color.White,
            border = BorderStroke(2.dp, ElectricPurple),
            modifier = Modifier.size(216.dp),
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
                    .aspectRatio(1f)
            ) {
                val n = matrix.size
                val cell = size.width / n
                for (r in 0 until n) {
                    for (c in 0 until n) {
                        if (matrix[r][c]) {
                            drawRect(
                                color = Color(0xFF0A0A16),
                                topLeft = Offset(c * cell, r * cell),
                                size = Size(cell + 0.5f, cell + 0.5f),
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = ObsidianCard,
            border = BorderStroke(1.dp, GlassBorderPurple),
        ) {
            Text(
                text = inviteCode,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JetBrainsMonoFamily,
                    letterSpacing = 1.6.sp,
                ),
                color = NeonBlue,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = inviteUrl,
            style = MaterialTheme.typography.labelMedium,
            color = TextMuted,
        )
        Spacer(Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedButton(
                onClick = onCopy,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, GlassBorderCyan),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("copy_invite_button"),
            ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp), tint = NeonBlue)
                Spacer(Modifier.width(6.dp))
                Text("Copy Link", color = TextPrimary)
            }
            NeonGradientButton(
                text = "Share",
                onClick = onShare,
                modifier = Modifier.weight(1f),
                testTag = "share_invite_button",
                leadingIcon = {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp), tint = TextPrimary)
                },
            )
        }
    }
}
