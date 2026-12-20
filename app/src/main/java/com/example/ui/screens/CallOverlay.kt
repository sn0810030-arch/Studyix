package com.example.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.ScreenShare
import androidx.compose.material.icons.rounded.StopScreenShare
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.example.ui.CallOverlayState
import com.example.ui.components.BadgePill
import com.example.ui.components.SquadXAmbientBackground
import com.example.ui.components.UserAvatar
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.GlassBorderCyan
import com.example.ui.theme.GlassBorderPurple
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.OnlineEmerald
import com.example.ui.theme.RoseAlert
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.formatDuration
import kotlinx.coroutines.delay

@Composable
fun CallLoungeOverlay(
    state: CallOverlayState.Active,
    currentUserName: String,
    onToggleMute: () -> Unit,
    onToggleCamera: () -> Unit,
    onToggleScreenShare: () -> Unit,
    onEndCall: () -> Unit,
) {
    var elapsedSec by remember { mutableIntStateOf(0) }
    LaunchedEffect(state.startedAtMillis) {
        while (true) {
            elapsedSec = ((System.currentTimeMillis() - state.startedAtMillis) / 1000L).toInt()
            delay(1000L)
        }
    }

    val pulse by rememberInfiniteTransition(label = "callPulse").animateFloat(
        initialValue = 0.94f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
        label = "pulse",
    )

    SquadXAmbientBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                BadgePill(
                    text = "Local Lounge Preview · ${formatDuration(elapsedSec)}",
                    accent = NeonBlue,
                )
                Spacer(Modifier.height(14.dp))
                Text(state.title, style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
                Spacer(Modifier.height(4.dp))
                Text(state.subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }

            // Stage
            if (state.isScreenSharing) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = ObsidianCard,
                    border = BorderStroke(1.5.dp, NeonBlue),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp),
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(Icons.Rounded.ScreenShare, null, tint = NeonBlue, modifier = Modifier.size(48.dp))
                        Spacer(Modifier.height(12.dp))
                        Text("Screen sharing active (local preview)", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text("Connect WebRTC/LiveKit to broadcast remotely", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                    }
                }
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier
                                .size(152.dp)
                                .scale(pulse)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        listOf(ElectricPurple.copy(alpha = 0.45f), Color.Transparent)
                                    )
                                )
                        )
                        UserAvatar(
                            displayName = currentUserName,
                            accentHex = 0xFFA855F7,
                            size = 108.dp,
                            showRing = true,
                            ringGradient = !state.isMuted,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        ParticipantBadge("Aria Nova", 0xFFA855F7, state.isVideo && state.isCameraOn)
                        ParticipantBadge("Kai Vance", 0xFF00E5FF, state.isVideo)
                        ParticipantBadge("Devon", 0xFF38BDF8, false)
                    }
                    Text(
                        text = if (state.isMuted) "Your mic is muted" else "Audio lounge ready · Local preview",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (state.isMuted) RoseAlert else OnlineEmerald,
                    )
                }
            }

            // Call controls
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = ObsidianElevated.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, GlassBorderPurple),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CallControlBtn(
                        icon = if (state.isMuted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                        desc = "Toggle microphone",
                        active = !state.isMuted,
                        onClick = onToggleMute,
                    )
                    CallControlBtn(
                        icon = if (state.isCameraOn) Icons.Rounded.Videocam else Icons.Rounded.VideocamOff,
                        desc = "Toggle camera",
                        active = state.isCameraOn,
                        onClick = onToggleCamera,
                    )
                    CallControlBtn(
                        icon = if (state.isScreenSharing) Icons.Rounded.StopScreenShare else Icons.Rounded.ScreenShare,
                        desc = "Share screen",
                        active = state.isScreenSharing,
                        activeColor = NeonBlue,
                        onClick = onToggleScreenShare,
                    )
                    IconButton(
                        onClick = onEndCall,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(RoseAlert),
                    ) {
                        Icon(Icons.Rounded.CallEnd, contentDescription = "End call", tint = TextPrimary)
                    }
                }
            }
        }
    }
}

@Composable
private fun ParticipantBadge(name: String, accent: Long, videoActive: Boolean) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .border(1.dp, if (videoActive) GlassBorderCyan else Color.Transparent, CircleShape)
        ) {
            UserAvatar(displayName = name, accentHex = accent, size = 54.dp, online = true)
        }
        Spacer(Modifier.height(6.dp))
        Text(name.substringBefore(" "), style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    }
}

@Composable
private fun CallControlBtn(
    icon: ImageVector,
    desc: String,
    active: Boolean,
    activeColor: Color = ElectricPurple,
    onClick: () -> Unit,
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(52.dp)
            .clip(CircleShape)
            .background(if (active) activeColor.copy(alpha = 0.28f) else ObsidianCard)
            .border(1.dp, if (active) activeColor else Color.Transparent, CircleShape),
    ) {
        Icon(icon, contentDescription = desc, tint = if (active) TextPrimary else TextSecondary)
    }
}
