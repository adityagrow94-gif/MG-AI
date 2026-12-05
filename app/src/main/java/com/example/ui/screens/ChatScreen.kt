package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ChatMessageEntity
import com.example.model.AppLanguage
import com.example.model.AudioPlaybackStatus
import com.example.model.ChatAudioState
import com.example.ui.components.MgGlassCard
import com.example.ui.components.MgGlowingOrb
import com.example.ui.theme.LocalMgGlow

@Composable
fun ChatScreen(
    messages: List<ChatMessageEntity>,
    chatInput: String,
    streamingReply: String?,
    isGenerating: Boolean,
    isListeningMic: Boolean,
    chatAudioState: ChatAudioState,
    errorMessage: String?,
    defaultLanguage: AppLanguage,
    onInputChange: (String) -> Unit,
    onSend: () -> Unit,
    onQuickPrompt: (String) -> Unit,
    onMicClick: () -> Unit,
    onVoiceInteractionClick: () -> Unit,
    onPlayMessage: (messageId: String, text: String) -> Unit,
    onPauseAudio: () -> Unit,
    onResumeAudio: () -> Unit,
    onStopAudio: () -> Unit,
    onDismissAudioError: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glow = LocalMgGlow.current
    val context = LocalContext.current
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size, streamingReply) {
        val total = messages.size + if (streamingReply != null) 1 else 0
        if (total > 0) {
            listState.animateScrollToItem(total - 1)
        }
    }

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 820.dp)
                .fillMaxSize()
                .imePadding()
        ) {
            // Active Audio Playback Control Bar inside Chat
            if (chatAudioState.status != AudioPlaybackStatus.IDLE) {
                ChatAudioBanner(
                    audioState = chatAudioState,
                    onPause = onPauseAudio,
                    onResume = onResumeAudio,
                    onStop = onStopAudio,
                    onDismissError = onDismissAudioError
                )
            }

            // Messages Area
            if (messages.isEmpty() && streamingReply == null) {
                EmptyChatHero(
                    defaultLanguage = defaultLanguage,
                    onQuickPrompt = onQuickPrompt,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )
            } else {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    items(messages, key = { it.id }) { msg ->
                        if (msg.role == "user") {
                            UserMessageBubble(text = msg.content)
                        } else {
                            val isThisMessage = chatAudioState.messageId == msg.id
                            val msgPlaybackStatus = if (isThisMessage) {
                                chatAudioState.status
                            } else {
                                AudioPlaybackStatus.IDLE
                            }
                            AssistantMessageBubble(
                                messageId = msg.id,
                                text = msg.content,
                                playbackStatus = msgPlaybackStatus,
                                onCopy = { copyToClipboard(context, msg.content) },
                                onPlay = { onPlayMessage(msg.id, msg.content) },
                                onPause = onPauseAudio,
                                onResume = onResumeAudio,
                                onStop = onStopAudio
                            )
                        }
                    }

                    if (streamingReply != null) {
                        item(key = "streaming_reply") {
                            AssistantMessageBubble(
                                messageId = "streaming",
                                text = if (streamingReply.isBlank()) "MG AI सोच रहा है…" else "$streamingReply ▍",
                                isStreaming = true,
                                playbackStatus = AudioPlaybackStatus.IDLE,
                                onCopy = {},
                                onPlay = {},
                                onPause = {},
                                onResume = {},
                                onStop = {}
                            )
                        }
                    }
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.28f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp)
                        .clickable(onClick = onDismissError)
                ) {
                    Text(
                        text = "$errorMessage (Tap to dismiss)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            // Bottom Composer Bar
            ChatComposerBar(
                input = chatInput,
                isGenerating = isGenerating,
                isListeningMic = isListeningMic,
                defaultLanguage = defaultLanguage,
                onInputChange = onInputChange,
                onSend = onSend,
                onMicClick = onMicClick,
                onVoiceInteractionClick = onVoiceInteractionClick
            )
        }
    }
}

@Composable
private fun ChatAudioBanner(
    audioState: ChatAudioState,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
    onDismissError: () -> Unit
) {
    val glow = LocalMgGlow.current
    val isError = audioState.status == AudioPlaybackStatus.ERROR
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isError) {
            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.28f)
        } else {
            glow.glassSurfaceBright
        },
        border = BorderStroke(
            1.dp,
            if (isError) MaterialTheme.colorScheme.error.copy(alpha = 0.6f) else glow.electricBlue.copy(alpha = 0.55f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .testTag("chat_audio_banner")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            when (audioState.status) {
                AudioPlaybackStatus.LOADING -> {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        color = glow.electricBlue,
                        modifier = Modifier.size(18.dp)
                    )
                }
                else -> {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = null,
                        tint = if (isError) MaterialTheme.colorScheme.error else glow.electricBlue,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when (audioState.status) {
                        AudioPlaybackStatus.LOADING -> "Generating ${audioState.providerLabel}…"
                        AudioPlaybackStatus.PLAYING -> "Playing • ${audioState.providerLabel}"
                        AudioPlaybackStatus.PAUSED -> "Paused • ${audioState.providerLabel}"
                        AudioPlaybackStatus.ERROR -> audioState.errorMessage ?: "Voice playback error"
                        AudioPlaybackStatus.IDLE -> ""
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onBackground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (audioState.status == AudioPlaybackStatus.PLAYING) {
                IconButton(
                    onClick = onPause,
                    modifier = Modifier.testTag("audio_banner_pause")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Pause,
                        contentDescription = "Pause voice",
                        tint = glow.electricBlue
                    )
                }
            } else if (audioState.status == AudioPlaybackStatus.PAUSED) {
                IconButton(
                    onClick = onResume,
                    modifier = Modifier.testTag("audio_banner_resume")
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = "Resume voice",
                        tint = glow.electricBlue
                    )
                }
            }

            IconButton(
                onClick = if (isError) onDismissError else onStop,
                modifier = Modifier.testTag("audio_banner_stop")
            ) {
                Icon(
                    imageVector = Icons.Filled.Stop,
                    contentDescription = "Stop voice",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun EmptyChatHero(
    defaultLanguage: AppLanguage,
    onQuickPrompt: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val glow = LocalMgGlow.current
    val suggestions = listOf(
        "आज मेरा दिन प्रोडक्टिव बनाने के लिए स्टेप-बाय-स्टेप प्लान बनाओ।",
        "Bhai YouTube par tech channel grow karne ke 5 practical tips batao.",
        "Write a cinematic video prompt & thumbnail idea for an AI documentary."
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier.padding(20.dp)
    ) {
        MgGlowingOrb(size = 86.dp, isActive = true)
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = when (defaultLanguage) {
                AppLanguage.HINDI -> "MG AI से बात करें"
                AppLanguage.HINGLISH -> "MG AI se poochhein"
                AppLanguage.ENGLISH -> "Chat with MG AI"
            },
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Understands Hindi, Hinglish & English • Replies in your language",
            style = MaterialTheme.typography.bodySmall,
            color = glow.electricBlue
        )
        Spacer(modifier = Modifier.height(18.dp))

        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.widthIn(max = 520.dp)
        ) {
            suggestions.forEach { prompt ->
                MgGlassCard(
                    onClick = { onQuickPrompt(prompt) },
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 11.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = prompt,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        }
    }
}

@Composable
private fun UserMessageBubble(text: String) {
    val glow = LocalMgGlow.current
    Row(
        horizontalArrangement = Arrangement.End,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 340.dp)
                .clip(
                    RoundedCornerShape(
                        topStart = 20.dp,
                        topEnd = 6.dp,
                        bottomStart = 20.dp,
                        bottomEnd = 20.dp
                    )
                )
                .background(
                    Brush.linearGradient(
                        listOf(
                            glow.royalIndigo.copy(alpha = 0.85f),
                            glow.neonPurple.copy(alpha = 0.82f)
                        )
                    )
                )
                .border(
                    width = 1.dp,
                    color = glow.electricBlue.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(
                        topStart = 20.dp,
                        topEnd = 6.dp,
                        bottomStart = 20.dp,
                        bottomEnd = 20.dp
                    )
                )
                .padding(horizontal = 15.dp, vertical = 11.dp)
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White
            )
        }
    }
}

@Composable
private fun AssistantMessageBubble(
    messageId: String,
    text: String,
    isStreaming: Boolean = false,
    playbackStatus: AudioPlaybackStatus,
    onCopy: () -> Unit,
    onPlay: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit
) {
    val glow = LocalMgGlow.current
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.Start,
        modifier = Modifier.fillMaxWidth()
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_mg_orb),
            contentDescription = "MG AI Avatar",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .padding(top = 4.dp)
                .size(28.dp)
                .clip(CircleShape)
                .border(1.dp, glow.primaryGlowBrush, CircleShape)
        )
        Spacer(modifier = Modifier.width(8.dp))

        Surface(
            shape = RoundedCornerShape(
                topStart = 6.dp,
                topEnd = 20.dp,
                bottomStart = 20.dp,
                bottomEnd = 20.dp
            ),
            color = glow.glassSurface,
            border = BorderStroke(1.dp, glow.subtleBorderBrush),
            modifier = Modifier.widthIn(max = 580.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )

                if (!isStreaming) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onCopy,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = "Copy response",
                                tint = glow.textMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        when (playbackStatus) {
                            AudioPlaybackStatus.LOADING -> {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    CircularProgressIndicator(
                                        strokeWidth = 2.dp,
                                        color = glow.electricBlue,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            AudioPlaybackStatus.PLAYING -> {
                                IconButton(
                                    onClick = onPause,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .testTag("bubble_pause_$messageId")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Pause,
                                        contentDescription = "Pause voice",
                                        tint = glow.electricBlue,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = onStop,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .testTag("bubble_stop_$messageId")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Stop,
                                        contentDescription = "Stop voice",
                                        tint = glow.violetGlow,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            AudioPlaybackStatus.PAUSED -> {
                                IconButton(
                                    onClick = onResume,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .testTag("bubble_resume_$messageId")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PlayArrow,
                                        contentDescription = "Resume voice",
                                        tint = glow.electricBlue,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = onStop,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .testTag("bubble_stop_$messageId")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Stop,
                                        contentDescription = "Stop voice",
                                        tint = glow.violetGlow,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            AudioPlaybackStatus.IDLE, AudioPlaybackStatus.ERROR -> {
                                IconButton(
                                    onClick = onPlay,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .testTag("bubble_play_$messageId")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = "Play voice response",
                                        tint = glow.electricBlue,
                                        modifier = Modifier.size(17.dp)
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

@Composable
private fun ChatComposerBar(
    input: String,
    isGenerating: Boolean,
    isListeningMic: Boolean,
    defaultLanguage: AppLanguage,
    onInputChange: (String) -> Unit,
    onSend: () -> Unit,
    onMicClick: () -> Unit,
    onVoiceInteractionClick: () -> Unit
) {
    val glow = LocalMgGlow.current
    val hintText = when (defaultLanguage) {
        AppLanguage.HINDI -> "MG AI से कुछ भी पूछें…"
        AppLanguage.HINGLISH -> "MG AI se kuch bhi poochhein…"
        AppLanguage.ENGLISH -> "Ask MG AI anything…"
    }

    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, glow.subtleBorder),
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
    ) {
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = if (isListeningMic) glow.neonPurple.copy(alpha = 0.32f) else glow.glassSurface,
                border = BorderStroke(
                    1.dp,
                    if (isListeningMic) glow.primaryGlowBrush else Brush.linearGradient(
                        listOf(glow.subtleBorder, glow.subtleBorder)
                    )
                ),
                modifier = Modifier
                    .testTag("mic_button")
                    .minimumInteractiveComponentSize()
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onMicClick)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Mic,
                        contentDescription = "Microphone dictation",
                        tint = if (isListeningMic) glow.electricBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            OutlinedTextField(
                value = input,
                onValueChange = onInputChange,
                placeholder = {
                    Text(
                        text = hintText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = glow.textMuted,
                        maxLines = 1
                    )
                },
                maxLines = 4,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { onSend() }),
                shape = RoundedCornerShape(22.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = glow.electricBlue,
                    unfocusedBorderColor = glow.subtleBorder,
                    focusedContainerColor = glow.glassSurface,
                    unfocusedContainerColor = glow.glassSurface,
                    focusedTextColor = MaterialTheme.colorScheme.onBackground,
                    unfocusedTextColor = MaterialTheme.colorScheme.onBackground
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("chat_input_field")
            )

            Surface(
                shape = CircleShape,
                color = glow.glassSurface,
                border = BorderStroke(1.dp, glow.subtleBorderBrush),
                modifier = Modifier
                    .testTag("voice_interaction_button")
                    .minimumInteractiveComponentSize()
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onVoiceInteractionClick)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.GraphicEq,
                        contentDescription = "Voice interaction mode",
                        tint = glow.violetGlow,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Surface(
                shape = CircleShape,
                color = Color.Transparent,
                modifier = Modifier
                    .testTag("send_message_button")
                    .minimumInteractiveComponentSize()
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(
                        brush = if (input.isNotBlank() && !isGenerating) {
                            glow.primaryGlowBrush
                        } else {
                            Brush.linearGradient(listOf(glow.glassSurface, glow.glassSurface))
                        },
                        shape = CircleShape
                    )
                    .clickable(enabled = input.isNotBlank() && !isGenerating, onClick = onSend)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (isGenerating) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            color = glow.electricBlue,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send message",
                            tint = if (input.isNotBlank()) Color.White else glow.textMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun copyToClipboard(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText("MG AI", text))
    Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
}
