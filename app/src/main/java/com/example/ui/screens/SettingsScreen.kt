package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.integrations.secrets.SecretConfig
import com.example.model.ApiStatusOverview
import com.example.model.AppLanguage
import com.example.model.ElevenLabsVoicePreset
import com.example.model.ServiceConnectionStatus
import com.example.model.ServiceHealthState
import com.example.model.UserSettings
import com.example.model.VoiceProvider
import com.example.ui.components.MgGlassCard
import com.example.ui.theme.LocalMgGlow

@Composable
fun SettingsScreen(
    settings: UserSettings,
    apiStatus: ApiStatusOverview,
    elevenLabsVoices: List<ElevenLabsVoicePreset>,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSetAutoSpeak: (Boolean) -> Unit,
    onSelectVoiceProvider: (VoiceProvider) -> Unit,
    onSelectElevenLabsVoiceId: (String) -> Unit,
    onTestGemini: () -> Unit,
    onTestElevenLabs: () -> Unit,
    onTestYouTube: () -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glow = LocalMgGlow.current
    val context = LocalContext.current
    var showClearDialog by remember { mutableStateOf(false) }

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
                .testTag("settings_lazy_column")
        ) {
            // API Settings & Service Connection Status Header
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "API Connection Status",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Keys are managed securely through server-side backend / AI Studio Secrets and are never displayed in full.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 1. Gemini API (Firebase AI Logic + App Check)
            item {
                ApiServiceStatusCard(
                    title = "Google Gemini AI",
                    subtitle = "Firebase AI Logic + App Check (No client key exposed)",
                    icon = Icons.Filled.AutoAwesome,
                    accentColor = glow.electricBlue,
                    health = apiStatus.gemini,
                    maskedSecretLabel = "Server-side App Check",
                    testTag = "api_status_gemini",
                    testButtonTag = "test_gemini_button",
                    onTestConnection = onTestGemini
                )
            }

            // 2. ElevenLabs Text-to-Speech API
            item {
                ApiServiceStatusCard(
                    title = "ElevenLabs Voice AI",
                    subtitle = "Hindi & Multilingual TTS (eleven_multilingual_v2)",
                    icon = Icons.Filled.GraphicEq,
                    accentColor = glow.neonPurple,
                    health = apiStatus.elevenLabs,
                    maskedSecretLabel = "Secret: ${SecretConfig.maskSecret(SecretConfig.getElevenLabsApiKey())}",
                    testTag = "api_status_elevenlabs",
                    testButtonTag = "test_elevenlabs_button",
                    onTestConnection = onTestElevenLabs
                )
            }

            // 3. YouTube Data API v3
            item {
                ApiServiceStatusCard(
                    title = "YouTube Data API v3",
                    subtitle = "Public video search & video details",
                    icon = Icons.Filled.PlayCircle,
                    accentColor = glow.youtubeAccent,
                    health = apiStatus.youTubeData,
                    maskedSecretLabel = "Secret: ${SecretConfig.maskSecret(SecretConfig.getYouTubeDataApiKey())}",
                    testTag = "api_status_youtube",
                    testButtonTag = "test_youtube_button",
                    onTestConnection = onTestYouTube
                )
            }

            // 4. YouTube OAuth 2.0 Status (Declined)
            item {
                ApiServiceStatusCard(
                    title = "YouTube OAuth 2.0",
                    subtitle = "Channel management & video upload authorization",
                    icon = Icons.Filled.Lock,
                    accentColor = glow.textMuted,
                    health = apiStatus.youTubeOAuth,
                    maskedSecretLabel = "OAuth not enabled",
                    testTag = "api_status_youtube_oauth",
                    testButtonTag = null,
                    onTestConnection = null
                )
            }

            // Voice Engine & Hindi Voice Selection
            item {
                MgGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.GraphicEq,
                            contentDescription = null,
                            tint = glow.neonPurple,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Voice & Hindi Playback",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Auto-Speak AI Replies",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "Automatically play voice replies inside chat",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.autoSpeakReplies,
                            onCheckedChange = onSetAutoSpeak,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.onBackground,
                                checkedTrackColor = glow.royalIndigo
                            ),
                            modifier = Modifier.testTag("settings_autospeak_switch")
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    VoiceProvider.entries.forEach { provider ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectVoiceProvider(provider) }
                                .padding(vertical = 4.dp)
                        ) {
                            RadioButton(
                                selected = settings.voiceProvider == provider,
                                onClick = { onSelectVoiceProvider(provider) },
                                colors = RadioButtonDefaults.colors(selectedColor = glow.neonPurple)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column {
                                Text(
                                    text = provider.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = provider.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (settings.voiceProvider == VoiceProvider.ELEVENLABS) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Hindi & Multilingual Voice",
                            style = MaterialTheme.typography.labelMedium,
                            color = glow.electricBlue
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        elevenLabsVoices.take(6).forEach { preset ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onSelectElevenLabsVoiceId(preset.voiceId) }
                                    .padding(vertical = 2.dp)
                            ) {
                                RadioButton(
                                    selected = settings.elevenLabsVoiceId == preset.voiceId,
                                    onClick = { onSelectElevenLabsVoiceId(preset.voiceId) },
                                    colors = RadioButtonDefaults.colors(selectedColor = glow.electricBlue)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Column {
                                    Text(
                                        text = preset.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    Text(
                                        text = preset.description,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = glow.textMuted
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Default Language Preferences
            item {
                MgGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Language,
                            contentDescription = null,
                            tint = glow.electricBlue,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Default Language",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "MG AI automatically replies in your message's language (Hindi, Hinglish, or English) and defaults to Hindi.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    AppLanguage.entries.forEach { lang ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectLanguage(lang) }
                                .padding(vertical = 4.dp)
                        ) {
                            RadioButton(
                                selected = settings.defaultLanguage == lang,
                                onClick = { onSelectLanguage(lang) },
                                colors = RadioButtonDefaults.colors(selectedColor = glow.electricBlue)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = lang.nativeLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }
            }

            // Data Management
            item {
                MgGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Chat History Storage",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "All chat sessions are stored locally on your device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { showClearDialog = true },
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("clear_history_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteForever,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Clear All Chat History")
                    }
                }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Clear Chat History?") },
            text = { Text("This will delete all saved MG AI conversations on this device.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearDialog = false
                        onClearHistory()
                        Toast.makeText(context, "Chat history cleared", Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Text("Clear", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun ApiServiceStatusCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    health: ServiceHealthState,
    maskedSecretLabel: String,
    testTag: String,
    testButtonTag: String?,
    onTestConnection: (() -> Unit)?
) {
    val glow = LocalMgGlow.current
    val (badgeLabel, badgeColor) = when (health.status) {
        ServiceConnectionStatus.CONNECTED -> "Connected" to glow.success
        ServiceConnectionStatus.CHECKING -> "Testing…" to glow.electricBlue
        ServiceConnectionStatus.NOT_CONFIGURED -> "Not Configured" to glow.warning
        ServiceConnectionStatus.DISABLED -> "Disabled" to glow.textMuted
        ServiceConnectionStatus.ERROR -> "Error" to MaterialTheme.colorScheme.error
        ServiceConnectionStatus.UNKNOWN -> "Ready" to glow.electricBlue
    }

    MgGlassCard(
        highlighted = health.status == ServiceConnectionStatus.CONNECTED,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = badgeColor.copy(alpha = 0.16f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    if (health.status == ServiceConnectionStatus.CHECKING) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            color = badgeColor,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    } else if (health.status == ServiceConnectionStatus.CONNECTED) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = badgeColor,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    } else if (health.status == ServiceConnectionStatus.ERROR ||
                        health.status == ServiceConnectionStatus.NOT_CONFIGURED
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ErrorOutline,
                            contentDescription = null,
                            tint = badgeColor,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Text(
                        text = badgeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeColor
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = maskedSecretLabel,
            style = MaterialTheme.typography.labelMedium,
            color = glow.electricBlue
        )

        if (health.detail.isNotBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            val latencySuffix = health.latencyMs?.let { " (${it}ms)" }.orEmpty()
            Text(
                text = "${health.detail}$latencySuffix",
                style = MaterialTheme.typography.bodySmall,
                color = if (health.status == ServiceConnectionStatus.ERROR) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }

        if (onTestConnection != null && testButtonTag != null) {
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onTestConnection,
                enabled = health.status != ServiceConnectionStatus.CHECKING,
                border = BorderStroke(1.dp, glow.subtleBorderBrush),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(testButtonTag)
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Test Connection")
            }
        }
    }
}
