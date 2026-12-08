package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.ChatCapabilitiesConfig
import com.example.model.TeamRole

@Composable
fun PerBotCapabilityStrip(
    activeRole: TeamRole,
    capabilities: ChatCapabilitiesConfig,
    isBusy: Boolean,
    onOpenVoiceTalk: () -> Unit,
    onPickPhoto: () -> Unit,
    onPickDocument: () -> Unit,
    onToggleLiveWeb: () -> Unit,
    onToggleCodeMath: () -> Unit,
    onToggleDeepThink: () -> Unit,
    onOpenImageStudio: () -> Unit,
    onOpenCalculator: () -> Unit,
    onOpenPromptLibrary: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
    ) {
        item {
            AssistChip(
                onClick = onOpenVoiceTalk,
                enabled = !isBusy,
                label = {
                    Text(
                        text = "${activeRole.displayName} Voice",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                colors = AssistChipDefaults.assistChipColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    labelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    leadingIconContentColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier.testTag("role_toolbar_voice_talk")
            )
        }
        item {
            AssistChip(
                onClick = onPickPhoto,
                enabled = !isBusy,
                label = { Text("Photo", style = MaterialTheme.typography.labelSmall) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.AddPhotoAlternate,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                modifier = Modifier.testTag("role_toolbar_photo")
            )
        }
        item {
            AssistChip(
                onClick = onPickDocument,
                enabled = !isBusy,
                label = { Text("PDF / Doc", style = MaterialTheme.typography.labelSmall) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Description,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                },
                modifier = Modifier.testTag("role_toolbar_doc")
            )
        }
        item {
            FilterChip(
                selected = capabilities.liveWeb,
                onClick = onToggleLiveWeb,
                label = { Text("Live Web", style = MaterialTheme.typography.labelSmall) },
                leadingIcon = {
                    Icon(Icons.Rounded.Public, contentDescription = null, modifier = Modifier.size(15.dp))
                },
                modifier = Modifier.testTag("mode_live_web_chip")
            )
        }
        item {
            FilterChip(
                selected = capabilities.codeMath,
                onClick = onToggleCodeMath,
                label = { Text("Calc / Code", style = MaterialTheme.typography.labelSmall) },
                leadingIcon = {
                    Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(15.dp))
                },
                modifier = Modifier.testTag("mode_code_math_chip")
            )
        }
        item {
            FilterChip(
                selected = capabilities.deepThink,
                onClick = onToggleDeepThink,
                label = { Text("Deep Think", style = MaterialTheme.typography.labelSmall) },
                leadingIcon = {
                    Icon(Icons.Rounded.Psychology, contentDescription = null, modifier = Modifier.size(15.dp))
                },
                modifier = Modifier.testTag("mode_deep_think_chip")
            )
        }
        item {
            AssistChip(
                onClick = onOpenImageStudio,
                label = { Text("AI Image", style = MaterialTheme.typography.labelSmall) },
                leadingIcon = {
                    Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(15.dp))
                },
                modifier = Modifier.testTag("tool_image_studio_chip")
            )
        }
        item {
            AssistChip(
                onClick = onOpenCalculator,
                label = { Text("Smart Calc", style = MaterialTheme.typography.labelSmall) },
                leadingIcon = {
                    Icon(Icons.Rounded.Calculate, contentDescription = null, modifier = Modifier.size(15.dp))
                },
                modifier = Modifier.testTag("tool_calculator_chip")
            )
        }
        item {
            AssistChip(
                onClick = onOpenPromptLibrary,
                label = { Text("Prompts", style = MaterialTheme.typography.labelSmall) },
                leadingIcon = {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp))
                },
                modifier = Modifier.testTag("tool_prompt_library_chip")
            )
        }
    }
}

@Composable
fun EmptyRoleChatState(
    role: TeamRole,
    isSearching: Boolean,
    onPickStarterPrompt: (String) -> Unit,
    onOpenVoiceTalk: () -> Unit,
    onPickPhoto: () -> Unit,
    onPickDocument: () -> Unit,
    onOpenImageStudio: () -> Unit,
    onOpenCalculator: () -> Unit
) {
    if (isSearching) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Is search ke liye koi message nahi mila.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(15.dp))
                                .background(role.tintColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = role.icon,
                                contentDescription = role.displayName,
                                tint = role.accentColor,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Assalam-o-Alaikum Boss!",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Main ${role.displayName} hoon — ${role.belbinTitle}",
                                style = MaterialTheme.typography.bodySmall,
                                color = role.accentColor,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "${role.shortUrduTagline}. ${role.displayName} ki chat ke apne tools yahan hain — Voice Talk karein, Photo ya PDF bhejein, ya neeche se sawal chunein:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RoleFeatureTile(
                            icon = Icons.Rounded.GraphicEq,
                            title = "Voice Talk",
                            subtitle = "${role.displayName} voice",
                            tint = MaterialTheme.colorScheme.primaryContainer,
                            accent = MaterialTheme.colorScheme.primary,
                            onClick = onOpenVoiceTalk,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("empty_role_voice_talk")
                        )
                        RoleFeatureTile(
                            icon = Icons.Rounded.AddPhotoAlternate,
                            title = "Photo Upload",
                            subtitle = "Pic / screenshot",
                            tint = MaterialTheme.colorScheme.secondaryContainer,
                            accent = MaterialTheme.colorScheme.secondary,
                            onClick = onPickPhoto,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("empty_role_photo")
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RoleFeatureTile(
                            icon = Icons.Rounded.Description,
                            title = "PDF / Notes",
                            subtitle = "File Q&A",
                            tint = MaterialTheme.colorScheme.tertiaryContainer,
                            accent = MaterialTheme.colorScheme.tertiary,
                            onClick = onPickDocument,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("empty_role_doc")
                        )
                        RoleFeatureTile(
                            icon = Icons.Rounded.Image,
                            title = "AI Image",
                            subtitle = "Create & edit",
                            tint = MaterialTheme.colorScheme.primaryContainer,
                            accent = MaterialTheme.colorScheme.primary,
                            onClick = onOpenImageStudio,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("empty_role_image_studio")
                        )
                        RoleFeatureTile(
                            icon = Icons.Rounded.Calculate,
                            title = "Smart Calc",
                            subtitle = "Hisab / Math",
                            tint = MaterialTheme.colorScheme.secondaryContainer,
                            accent = MaterialTheme.colorScheme.secondary,
                            onClick = onOpenCalculator,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("empty_role_calc")
                        )
                    }
                }
            }
        }

        itemsIndexed(role.starterPrompts) { index, prompt ->
            Card(
                onClick = { onPickStarterPrompt(prompt) },
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("starter_prompt_$index")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = role.accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = prompt,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun RoleFeatureTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tint: Color,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = tint.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accent,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun RoleTypingBubble(role: TeamRole) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = role.accentColor
            )
            Text(
                text = "${role.displayName} soch aur check kar raha hai…",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun ChatErrorBanner(
    message: String,
    onDismiss: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .testTag("chat_error_banner")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = "Error",
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onDismiss) {
                Text("OK")
            }
        }
    }
}
