package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.AiTaskState
import com.example.model.AiToolType
import com.example.ui.components.MgGlassCard
import com.example.ui.components.MgGlowingButton
import com.example.ui.theme.LocalMgGlow

@Composable
fun AiToolsScreen(
    selectedTool: AiToolType,
    taskState: AiTaskState,
    onSelectTool: (AiToolType) -> Unit,
    onRunTool: (primary: String, secondary: String) -> Unit,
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
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "MG AI Tools",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Step-by-step instructions, cinematic prompt engineering, and Hindi/Hinglish/English translation.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(AiToolType.entries) { tool ->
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
                                .testTag("ai_tool_${tool.name.lowercase()}")
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelectTool(tool) }
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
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
                        minLines = 3,
                        maxLines = 5,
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
                            .testTag("ai_tool_primary_input")
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    val optionLabel = when (selectedTool) {
                        AiToolType.STEP_BY_STEP_GUIDE -> "Context or Experience Level (Optional)"
                        AiToolType.PROMPT_ARCHITECT -> "Target AI Model / Style (Optional)"
                        AiToolType.LANGUAGE_REWRITER -> "Target Language & Tone (Optional)"
                    }
                    Text(
                        text = optionLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = secondaryInput,
                        onValueChange = { secondaryInput = it },
                        placeholder = {
                            Text(
                                text = when (selectedTool) {
                                    AiToolType.STEP_BY_STEP_GUIDE -> "e.g., Beginner, 7-day plan"
                                    AiToolType.PROMPT_ARCHITECT -> "e.g., Veo / Midjourney / Cinematic dark"
                                    AiToolType.LANGUAGE_REWRITER -> "e.g., Natural Hinglish, creator tone"
                                },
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
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    MgGlowingButton(
                        text = "Run ${selectedTool.title}",
                        enabled = taskState !is AiTaskState.Loading,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        onClick = { onRunTool(primaryInput, secondaryInput) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_tool_run_button")
                    )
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
                                    text = "MG AI is generating your result…",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            }
                        }
                    }
                }
                is AiTaskState.Streaming -> {
                    item {
                        AiToolResultCard(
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
                    item {
                        AiToolResultCard(
                            title = selectedTool.title,
                            text = taskState.text,
                            isStreaming = false,
                            onCopy = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                clipboard?.setPrimaryClip(ClipData.newPlainText("MG AI Tool", taskState.text))
                                Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
                            },
                            onSpeak = { onSpeak(taskState.text) },
                            onContinueInChat = { onContinueInChat(selectedTool.title, taskState.text) }
                        )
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
private fun AiToolResultCard(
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
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(onClick = onCopy) {
                    Icon(
                        imageVector = Icons.Filled.ContentCopy,
                        contentDescription = "Copy result",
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
                    Text("Continue in Chat")
                }
            }
        }
    }
}
