package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AiTaskState
import com.example.model.YouTubeIdeaItem
import com.example.model.YouTubeSearchVideoResult
import com.example.model.YouTubeToolType
import com.example.ui.components.MgGlassCard
import com.example.ui.components.MgGlowingButton
import com.example.ui.theme.LocalMgGlow

@Composable
fun YouTubeStudioScreen(
    selectedTool: YouTubeToolType,
    taskState: AiTaskState,
    liveResults: List<YouTubeSearchVideoResult>,
    lookupNotice: String?,
    isYouTubeConnected: Boolean,
    onSelectTool: (YouTubeToolType) -> Unit,
    onGenerate: (primary: String, secondary: String) -> Unit,
    onOpenSettings: () -> Unit,
    onSpeak: (String) -> Unit,
    onContinueInChat: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val glow = LocalMgGlow.current
    val context = LocalContext.current

    var primaryInput by rememberSaveable(selectedTool) { mutableStateOf("") }
    var secondaryInput by rememberSaveable(selectedTool) { mutableStateOf("") }

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier.fillMaxSize()
    ) {
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .widthIn(max = 780.dp)
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, glow.subtleBorderBrush),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box {
                        Image(
                            painter = painterResource(id = R.drawable.img_studio_banner),
                            contentDescription = "YouTube Studio header",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize()
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.background.copy(alpha = 0.7f),
                                            MaterialTheme.colorScheme.background.copy(alpha = 0.94f)
                                        )
                                    )
                                )
                        )
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.PlayCircle,
                                    contentDescription = null,
                                    tint = glow.youtubeAccent,
                                    modifier = Modifier.size(26.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "MG YouTube Studio",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Generate ideas, scripts, SEO titles & descriptions, video/thumbnail prompts, and search real YouTube Data API v3 results.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(YouTubeToolType.entries) { tool ->
                        val selected = selectedTool == tool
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
                                .testTag("yt_tool_${tool.name.lowercase()}")
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelectTool(tool) }
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = tool.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) glow.electricBlue else MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = tool.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = glow.textMuted,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            item {
                MgGlassCard(modifier = Modifier.fillMaxWidth()) {
                    if (selectedTool == YouTubeToolType.CONTENT_ANALYZER) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (isYouTubeConnected) {
                                    glow.success.copy(alpha = 0.16f)
                                } else {
                                    glow.warning.copy(alpha = 0.14f)
                                }
                            ) {
                                Text(
                                    text = if (isYouTubeConnected) {
                                        "YouTube Data API v3 Connected"
                                    } else {
                                        "YOUTUBE_DATA_API_KEY Not Set"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isYouTubeConnected) glow.success else glow.warning,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                            TextButton(onClick = onOpenSettings) {
                                Icon(
                                    imageVector = Icons.Filled.Settings,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("API Status", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }

                    Text(
                        text = selectedTool.inputLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = primaryInput,
                        onValueChange = { primaryInput = it },
                        placeholder = {
                            Text(
                                text = selectedTool.inputHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = glow.textMuted
                            )
                        },
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = glow.electricBlue,
                            unfocusedBorderColor = glow.subtleBorder,
                            focusedContainerColor = MaterialTheme.colorScheme.background,
                            unfocusedContainerColor = MaterialTheme.colorScheme.background,
                            focusedTextColor = MaterialTheme.colorScheme.onBackground,
                            unfocusedTextColor = MaterialTheme.colorScheme.onBackground
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("yt_primary_input")
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    val secondaryLabel = when (selectedTool) {
                        YouTubeToolType.VIDEO_IDEAS -> "Audience / Language Note (Optional)"
                        YouTubeToolType.SCRIPT_WRITER -> "Tone & Pacing (Optional)"
                        YouTubeToolType.TITLE_DESCRIPTION -> "Target Keywords (Optional)"
                        YouTubeToolType.VIDEO_THUMBNAIL_PROMPTS -> "Visual Style / AI Tool (Optional)"
                        YouTubeToolType.CONTENT_ANALYZER -> "Analysis Focus (Optional)"
                    }
                    Text(
                        text = secondaryLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = secondaryInput,
                        onValueChange = { secondaryInput = it },
                        placeholder = {
                            Text(
                                text = "e.g., Hinglish, high energy, beginner creators",
                                style = MaterialTheme.typography.bodySmall,
                                color = glow.textMuted
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = glow.neonPurple,
                            unfocusedBorderColor = glow.subtleBorder,
                            focusedContainerColor = MaterialTheme.colorScheme.background,
                            unfocusedContainerColor = MaterialTheme.colorScheme.background,
                            focusedTextColor = MaterialTheme.colorScheme.onBackground,
                            unfocusedTextColor = MaterialTheme.colorScheme.onBackground
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("yt_secondary_input")
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    MgGlowingButton(
                        text = if (selectedTool == YouTubeToolType.CONTENT_ANALYZER) {
                            "Search & Analyze"
                        } else {
                            "Generate with MG AI"
                        },
                        enabled = taskState !is AiTaskState.Loading,
                        leadingIcon = {
                            Icon(
                                imageVector = if (selectedTool == YouTubeToolType.CONTENT_ANALYZER) {
                                    Icons.Filled.Search
                                } else {
                                    Icons.Filled.AutoAwesome
                                },
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        onClick = { onGenerate(primaryInput, secondaryInput) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("yt_generate_button")
                    )
                }
            }

            if (!lookupNotice.isNullOrBlank()) {
                item {
                    MgGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = lookupNotice,
                            style = MaterialTheme.typography.bodySmall,
                            color = glow.warning
                        )
                    }
                }
            }

            if (liveResults.isNotEmpty()) {
                item {
                    Text(
                        text = "LIVE YOUTUBE DATA API v3 RESULTS",
                        style = MaterialTheme.typography.labelSmall,
                        color = glow.success
                    )
                }
                items(liveResults, key = { it.videoId }) { video ->
                    MgGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = video.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        val statsLine = buildList {
                            add(video.channelTitle)
                            video.viewCount?.let { add("$it views") }
                            video.likeCount?.let { add("$it likes") }
                            video.commentCount?.let { add("$it comments") }
                        }.joinToString(" • ")
                        Text(
                            text = statsLine,
                            style = MaterialTheme.typography.labelSmall,
                            color = glow.electricBlue
                        )
                        if (video.description.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = video.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            when (taskState) {
                AiTaskState.Idle -> Unit
                AiTaskState.Loading -> {
                    item {
                        MgGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.5.dp,
                                    color = glow.electricBlue,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = "MG AI is crafting your YouTube studio output…",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            }
                        }
                    }
                }
                is AiTaskState.Streaming -> {
                    item {
                        StudioOutputCard(
                            title = selectedTool.title,
                            text = "${taskState.text} ▍",
                            isStreaming = true,
                            onCopy = {},
                            onSpeak = {},
                            onContinueInChat = {}
                        )
                    }
                }
                is AiTaskState.Success -> {
                    val structured = taskState.structuredIdeas
                    if (structured != null) {
                        item {
                            MgGlassCard(highlighted = true, modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "Strategy Insight",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = glow.electricBlue
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = structured.nicheSummary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            }
                        }
                        items(structured.ideas) { idea ->
                            IdeaCard(
                                idea = idea,
                                onWriteScript = {
                                    onSelectTool(YouTubeToolType.SCRIPT_WRITER)
                                    primaryInput = idea.title
                                    secondaryInput = "Hook: ${idea.hook}"
                                },
                                onCopy = {
                                    copyText(
                                        context,
                                        "${idea.title}\nHook: ${idea.hook}\nThumbnail: ${idea.thumbnailIdea}"
                                    )
                                }
                            )
                        }
                    } else {
                        item {
                            StudioOutputCard(
                                title = selectedTool.title,
                                text = taskState.text,
                                isStreaming = false,
                                onCopy = { copyText(context, taskState.text) },
                                onSpeak = { onSpeak(taskState.text) },
                                onContinueInChat = { onContinueInChat(selectedTool.title, taskState.text) }
                            )
                        }
                    }
                }
                is AiTaskState.Error -> {
                    item {
                        MgGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = taskState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IdeaCard(
    idea: YouTubeIdeaItem,
    onWriteScript: () -> Unit,
    onCopy: () -> Unit
) {
    val glow = LocalMgGlow.current
    MgGlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = glow.neonPurple.copy(alpha = 0.18f)
            ) {
                Text(
                    text = idea.format,
                    style = MaterialTheme.typography.labelSmall,
                    color = glow.violetGlow,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            IconButton(onClick = onCopy, modifier = Modifier.size(34.dp)) {
                Icon(
                    imageVector = Icons.Filled.ContentCopy,
                    contentDescription = "Copy idea",
                    tint = glow.textMuted,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = idea.title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Hook: ${idea.hook}",
            style = MaterialTheme.typography.bodyMedium,
            color = glow.electricBlue
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Thumbnail: ${idea.thumbnailIdea}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Why it works: ${idea.whyItWorks}",
            style = MaterialTheme.typography.bodySmall,
            color = glow.textMuted
        )
        Spacer(modifier = Modifier.height(8.dp))
        TextButton(onClick = onWriteScript) {
            Text(
                text = "Turn into Full Script →",
                style = MaterialTheme.typography.labelLarge,
                color = glow.electricBlue
            )
        }
    }
}

@Composable
private fun StudioOutputCard(
    title: String,
    text: String,
    isStreaming: Boolean,
    onCopy: () -> Unit,
    onSpeak: () -> Unit,
    onContinueInChat: () -> Unit
) {
    val glow = LocalMgGlow.current
    MgGlassCard(highlighted = true, modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = glow.electricBlue
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        if (!isStreaming) {
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onCopy) {
                    Icon(
                        imageVector = Icons.Filled.ContentCopy,
                        contentDescription = "Copy output",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onSpeak) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = "Read aloud",
                        tint = glow.electricBlue
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                TextButton(onClick = onContinueInChat) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Chat,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Refine in Chat")
                }
            }
        }
    }
}

private fun copyText(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText("MG AI Studio", text))
    Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
}
