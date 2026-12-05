package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TipsAndUpdates
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ChatSessionEntity
import com.example.model.AppLanguage
import com.example.model.MgDestination
import com.example.model.UserSettings
import com.example.model.VoiceProvider
import com.example.ui.components.MgGlassCard
import com.example.ui.components.MgGlowingButton
import com.example.ui.components.MgGlowingOrb
import com.example.ui.theme.LocalMgGlow

private data class QuickStarter(
    val label: String,
    val tag: String,
    val prompt: String
)

@Composable
fun DashboardScreen(
    settings: UserSettings,
    sessions: List<ChatSessionEntity>,
    onSelectLanguage: (AppLanguage) -> Unit,
    onOpenChat: () -> Unit,
    onLaunchQuickPrompt: (String) -> Unit,
    onOpenVoiceMode: () -> Unit,
    onNavigate: (MgDestination) -> Unit,
    onSelectSession: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val glow = LocalMgGlow.current

    val starters = listOf(
        QuickStarter(
            label = "यूट्यूब आइडिया (Hindi)",
            tag = "Hindi",
            prompt = "टेक और AI चैनल के लिए 5 वायरल YouTube वीडियो आइडिया बताओ।"
        ),
        QuickStarter(
            label = "Viral Script (Hinglish)",
            tag = "Hinglish",
            prompt = "Bhai ek 60-second YouTube Shorts script likho AI productivity tools par."
        ),
        QuickStarter(
            label = "Thumbnail & Video Prompt",
            tag = "Prompt",
            prompt = "Mujhe ek futuristic dark AI studio video prompt aur high-CTR thumbnail prompt do."
        ),
        QuickStarter(
            label = "Step-by-Step Plan (EN)",
            tag = "English",
            prompt = "Give me a clear step-by-step plan to grow a new YouTube channel from 0 to 10k subscribers."
        )
    )

    val greetingText = when (settings.defaultLanguage) {
        AppLanguage.HINDI -> "नमस्ते! मैं MG AI हूँ"
        AppLanguage.HINGLISH -> "Namaste! Main MG AI hoon"
        AppLanguage.ENGLISH -> "Hello! I am MG AI"
    }

    val subGreeting = when (settings.defaultLanguage) {
        AppLanguage.HINDI -> "आपका पर्सनल AI असिस्टेंट — हिन्दी, Hinglish और English में बात करें।"
        AppLanguage.HINGLISH -> "Aapka personal AI assistant — Hindi, Hinglish ya English mein kuch bhi poochhein."
        AppLanguage.ENGLISH -> "Your personal AI co-pilot for smart chat, voice, and YouTube growth."
    }

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier.fillMaxSize()
    ) {
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            // Hero AI Core Card
            item {
                MgGlassCard(
                    highlighted = true,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        MgGlowingOrb(
                            size = 96.dp,
                            isActive = true,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable(onClick = onOpenVoiceMode)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = greetingText,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = subGreeting,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            MgGlowingButton(
                                text = "Ask MG AI",
                                onClick = onOpenChat,
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.ChatBubble,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("dashboard_open_chat_button")
                            )

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = glow.glassSurface,
                                border = BorderStroke(1.dp, glow.primaryGlowBrush),
                                modifier = Modifier
                                    .weight(0.85f)
                                    .testTag("dashboard_voice_button")
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable(onClick = onOpenVoiceMode)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(vertical = 13.dp, horizontal = 12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Mic,
                                        contentDescription = null,
                                        tint = glow.electricBlue,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Voice Mode",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Default Language Selector Bar
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "RESPONSE LANGUAGE",
                        style = MaterialTheme.typography.labelSmall,
                        color = glow.electricBlue
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        AppLanguage.entries.forEach { lang ->
                            val selected = settings.defaultLanguage == lang
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) glow.glassSurfaceBright else glow.glassSurface,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) glow.primaryGlowBrush else Brush.linearGradient(
                                        listOf(glow.subtleBorder, glow.subtleBorder)
                                    )
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("lang_chip_${lang.code}")
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onSelectLanguage(lang) }
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp)
                                ) {
                                    Text(
                                        text = lang.displayName,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) glow.electricBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Quick Prompt Starters
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "QUICK PROMPTS (HINDI • HINGLISH • EN)",
                        style = MaterialTheme.typography.labelSmall,
                        color = glow.violetGlow
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(starters) { starter ->
                            MgGlassCard(
                                onClick = { onLaunchQuickPrompt(starter.prompt) },
                                contentPadding = PaddingValues(14.dp),
                                modifier = Modifier.width(230.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = glow.electricBlue.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = starter.tag,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = glow.electricBlue,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = starter.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = starter.prompt,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Creator & Productivity Suite
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "CREATOR & AI WORKSPACE",
                        style = MaterialTheme.typography.labelSmall,
                        color = glow.electricBlue
                    )

                    // YouTube Studio Hero Card
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, glow.subtleBorderBrush),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dashboard_youtube_studio_card")
                            .clip(MaterialTheme.shapes.medium)
                            .clickable { onNavigate(MgDestination.YOUTUBE_STUDIO) }
                    ) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Image(
                                painter = painterResource(id = R.drawable.img_studio_banner),
                                contentDescription = "YouTube Studio banner",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .matchParentSize()
                            )
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(
                                                MaterialTheme.colorScheme.background.copy(alpha = 0.92f),
                                                MaterialTheme.colorScheme.background.copy(alpha = 0.72f)
                                            )
                                        )
                                    )
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = glow.youtubeAccent.copy(alpha = 0.18f),
                                    border = BorderStroke(1.dp, glow.youtubeAccent.copy(alpha = 0.5f))
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PlayCircle,
                                        contentDescription = null,
                                        tint = glow.youtubeAccent,
                                        modifier = Modifier
                                            .padding(10.dp)
                                            .size(26.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "YouTube Studio",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    Text(
                                        text = "Video Ideas, Scripts, Titles, Prompts & Content Analyzer",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = "Open YouTube Studio",
                                    tint = glow.electricBlue
                                )
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        WorkspaceTile(
                            title = "AI Tools",
                            subtitle = "Guides, Prompts & Translator",
                            icon = Icons.Filled.AutoAwesome,
                            accentColor = glow.neonPurple,
                            tag = "dashboard_ai_tools_card",
                            onClick = { onNavigate(MgDestination.AI_TOOLS) },
                            modifier = Modifier.weight(1f)
                        )
                        WorkspaceTile(
                            title = "Integrations",
                            subtitle = if (settings.voiceProvider == VoiceProvider.ELEVENLABS) {
                                "ElevenLabs + YT Ready"
                            } else {
                                "Voice & YouTube Setup"
                            },
                            icon = Icons.Filled.Settings,
                            accentColor = glow.electricBlue,
                            tag = "dashboard_settings_card",
                            onClick = { onNavigate(MgDestination.SETTINGS) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Recent Sessions
            if (sessions.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "RECENT SESSIONS",
                            style = MaterialTheme.typography.labelSmall,
                            color = glow.violetGlow
                        )
                        sessions.take(3).forEach { session ->
                            MgGlassCard(
                                onClick = { onSelectSession(session.id) },
                                contentPadding = PaddingValues(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.TipsAndUpdates,
                                        contentDescription = null,
                                        tint = glow.electricBlue,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = session.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onBackground,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = session.lastPreview,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = null,
                                        tint = glow.textMuted,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkspaceTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    MgGlassCard(
        onClick = onClick,
        contentPadding = PaddingValues(16.dp),
        modifier = modifier.testTag(tag)
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = accentColor.copy(alpha = 0.16f)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier
                    .padding(8.dp)
                    .size(22.dp)
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
