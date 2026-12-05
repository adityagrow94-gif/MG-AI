package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.model.AppLanguage
import com.example.model.VoiceInteractionState
import com.example.ui.theme.LocalMgGlow

@Composable
fun MgGlowingOrb(
    size: Dp = 112.dp,
    isActive: Boolean = true,
    modifier: Modifier = Modifier
) {
    val glow = LocalMgGlow.current
    val infiniteTransition = rememberInfiniteTransition(label = "orb_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = if (isActive) 1.12f else 1.02f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(size * 1.35f)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .scale(pulseScale)
        ) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        glow.electricBlue.copy(alpha = 0.36f),
                        glow.neonPurple.copy(alpha = 0.24f),
                        Color.Transparent
                    )
                ),
                radius = this.size.minDimension / 2f
            )
        }
        Image(
            painter = painterResource(id = R.drawable.img_mg_orb),
            contentDescription = "MG AI neural orb",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .border(
                    width = 1.5.dp,
                    brush = glow.subtleBorderBrush,
                    shape = CircleShape
                )
        )
    }
}

@Composable
fun MgGlassCard(
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val glow = LocalMgGlow.current
    val borderBrush = if (highlighted) {
        glow.primaryGlowBrush
    } else {
        glow.subtleBorderBrush
    }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (highlighted) glow.glassSurfaceBright else glow.glassSurface,
        border = BorderStroke(1.dp, borderBrush),
        tonalElevation = 2.dp,
        modifier = modifier.then(
            if (onClick != null) {
                Modifier
                    .clip(MaterialTheme.shapes.medium)
                    .clickable(onClick = onClick)
            } else {
                Modifier
            }
        )
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun MgGlowingButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: @Composable (() -> Unit)? = null
) {
    val glow = LocalMgGlow.current
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onBackground,
            disabledContainerColor = glow.subtleBorder,
            disabledContentColor = glow.textMuted
        ),
        contentPadding = PaddingValues(0.dp),
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .background(
                    brush = if (enabled) glow.primaryGlowBrush else Brush.linearGradient(
                        listOf(glow.subtleBorder, glow.subtleBorder)
                    ),
                    shape = RoundedCornerShape(16.dp)
                )
                .padding(horizontal = 20.dp, vertical = 13.dp)
                .fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (leadingIcon != null) {
                    leadingIcon()
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun MgTopBar(
    title: String,
    currentLanguage: AppLanguage,
    showMenuButton: Boolean,
    onMenuClick: () -> Unit,
    onVoiceInteractionClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glow = LocalMgGlow.current
    Surface(
        color = MaterialTheme.colorScheme.background.copy(alpha = 0.92f),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .fillMaxWidth()
        ) {
            if (showMenuButton) {
                IconButton(
                    onClick = onMenuClick,
                    modifier = Modifier.testTag("sidebar_menu_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Menu,
                        contentDescription = "Open sidebar menu",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            Image(
                painter = painterResource(id = R.drawable.img_mg_orb),
                contentDescription = "MG AI emblem",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .border(1.dp, glow.primaryGlowBrush, CircleShape)
            )
            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "MG AI • ${currentLanguage.displayName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = glow.electricBlue,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                shape = CircleShape,
                color = glow.glassSurface,
                border = BorderStroke(1.dp, glow.primaryGlowBrush),
                modifier = Modifier
                    .testTag("topbar_voice_button")
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable(onClick = onVoiceInteractionClick)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.GraphicEq,
                        contentDescription = "Voice interaction",
                        tint = glow.electricBlue,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Voice",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        }
    }
}

@Composable
fun VoiceInteractionOverlay(
    voiceState: VoiceInteractionState,
    partialTranscript: String,
    lastReply: String,
    errorMessage: String?,
    defaultLanguage: AppLanguage,
    onOrbClick: () -> Unit,
    onClose: () -> Unit
) {
    val glow = LocalMgGlow.current
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.background.copy(alpha = 0.97f),
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(24.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = glow.glassSurface,
                        border = BorderStroke(1.dp, glow.subtleBorderBrush)
                    ) {
                        Text(
                            text = "MG AI Voice • ${defaultLanguage.displayName}",
                            style = MaterialTheme.typography.labelMedium,
                            color = glow.electricBlue,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                        )
                    }
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("close_voice_overlay_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close voice mode",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.widthIn(max = 520.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .testTag("voice_orb_trigger")
                            .clip(CircleShape)
                            .clickable(onClick = onOrbClick)
                    ) {
                        MgGlowingOrb(
                            size = 156.dp,
                            isActive = voiceState != VoiceInteractionState.IDLE
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    val statusTitle = when (voiceState) {
                        VoiceInteractionState.IDLE -> "Tap the orb to speak"
                        VoiceInteractionState.LISTENING -> "Listening… (${defaultLanguage.displayName})"
                        VoiceInteractionState.THINKING -> "MG AI is thinking…"
                        VoiceInteractionState.SPEAKING -> "MG AI is speaking…"
                    }

                    Text(
                        text = statusTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    if (partialTranscript.isNotBlank()) {
                        MgGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "You said",
                                style = MaterialTheme.typography.labelSmall,
                                color = glow.electricBlue
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = partialTranscript,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    if (lastReply.isNotBlank()) {
                        MgGlassCard(
                            highlighted = true,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "MG AI",
                                style = MaterialTheme.typography.labelSmall,
                                color = glow.violetGlow
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = lastReply.take(260) + if (lastReply.length > 260) "…" else "",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }

                    if (!errorMessage.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (voiceState == VoiceInteractionState.LISTENING ||
                            voiceState == VoiceInteractionState.SPEAKING
                        ) {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            glow.glassSurfaceBright
                        },
                        border = BorderStroke(1.5.dp, glow.primaryGlowBrush),
                        modifier = Modifier
                            .testTag("voice_action_fab")
                            .size(72.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onOrbClick)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (voiceState == VoiceInteractionState.LISTENING ||
                                    voiceState == VoiceInteractionState.SPEAKING
                                ) {
                                    Icons.Filled.Stop
                                } else {
                                    Icons.Filled.Mic
                                },
                                contentDescription = "Toggle voice interaction",
                                tint = Color.White,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
