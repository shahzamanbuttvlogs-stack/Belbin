package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ChatMessageEntity
import com.example.model.TeamRole
import com.example.ui.AppVisualTheme
import com.example.ui.components.CoreModeTogglePill
import com.example.ui.components.CyberCoreCommandWidget
import com.example.ui.components.SavedNotesSheet
import com.example.ui.components.chamferedHudShape
import com.example.ui.theme.CyberCyanGlow
import com.example.ui.theme.CyberCyanPrimary
import com.example.ui.theme.CyberHudSurface
import com.example.ui.theme.CyberOutline

@Composable
fun DashboardScreen(
    messageCounts: Map<String, Int>,
    bookmarkedMessages: List<ChatMessageEntity>,
    speakingKey: String?,
    hasSavedMeeting: Boolean,
    visualTheme: AppVisualTheme,
    onSelectVisualTheme: (AppVisualTheme) -> Unit,
    onToggleTheme: () -> Unit,
    onOpenRoleChat: (TeamRole) -> Unit,
    onOpenRoleVoiceTalk: (TeamRole) -> Unit,
    onOpenVoiceTalk: () -> Unit,
    onOpenTeamMeeting: () -> Unit,
    onOpenLiveVoiceMeeting: () -> Unit,
    onOpenStudyHub: () -> Unit,
    onOpenAlertsHub: () -> Unit,
    onOpenImageStudio: () -> Unit,
    onOpenCalculator: () -> Unit,
    onToggleSpeak: (key: String, text: String) -> Unit,
    onRemoveBookmark: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var showSavedNotes by remember { mutableStateOf(false) }
    val isCyberCore = visualTheme == AppVisualTheme.CYBER_CORE

    if (showSavedNotes) {
        SavedNotesSheet(
            bookmarkedMessages = bookmarkedMessages,
            speakingKey = speakingKey,
            onToggleSpeak = onToggleSpeak,
            onRemoveBookmark = onRemoveBookmark,
            onDismiss = { showSavedNotes = false }
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            val columns = if (maxWidth >= 600.dp) 3 else 2

            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 820.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Top Brand Header + Core / Classic Toggle Pill
                item(span = { GridItemSpan(columns) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.dashboard_title),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isCyberCore) {
                                    "CYBER CORE HUD • 6 AI MENTORS"
                                } else {
                                    stringResource(R.string.dashboard_subtitle)
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        CoreModeTogglePill(
                            visualTheme = visualTheme,
                            onSelectCore = { onSelectVisualTheme(AppVisualTheme.CYBER_CORE) },
                            onSelectClassic = { onSelectVisualTheme(AppVisualTheme.CLASSIC_JADE) },
                            onCycleTheme = onToggleTheme
                        )
                    }
                }

                // Cyber Core Holographic HUD OR Classic Hero Banner
                item(span = { GridItemSpan(columns) }) {
                    if (isCyberCore) {
                        CyberCoreCommandWidget(
                            activeRole = TeamRole.BILAL,
                            bookmarkedCount = bookmarkedMessages.size,
                            onOpenMemory = { showSavedNotes = true },
                            onOpenSkills = onOpenStudyHub,
                            onOpenTeamMeeting = onOpenLiveVoiceMeeting,
                            onOpenAlerts = onOpenAlertsHub,
                            onOpenVoiceTalk = onOpenVoiceTalk
                        )
                    } else {
                        HeroDashboardCard()
                    }
                }

                // Team Meeting & Live Voice Call CTA
                item(span = { GridItemSpan(columns) }) {
                    TeamMeetingCtaCard(
                        isCyberCore = isCyberCore,
                        hasSavedMeeting = hasSavedMeeting,
                        onClick = onOpenTeamMeeting
                    )
                }

                // All-in-One Quick Tools Grid (Voice Talk, Saved Notes, Image Studio, Smart Calc)
                item(span = { GridItemSpan(columns) }) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            QuickToolCard(
                                icon = Icons.Rounded.GraphicEq,
                                title = "Voice Talk",
                                subtitle = "Bol kar baat karein",
                                tint = MaterialTheme.colorScheme.primaryContainer,
                                accent = MaterialTheme.colorScheme.primary,
                                isCyberCore = isCyberCore,
                                onClick = onOpenVoiceTalk,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("dashboard_voice_talk_button")
                            )
                            QuickToolCard(
                                icon = Icons.Rounded.Bookmarks,
                                title = "Saved Notes (${bookmarkedMessages.size})",
                                subtitle = "Bookmarked mashware",
                                tint = MaterialTheme.colorScheme.tertiaryContainer,
                                accent = MaterialTheme.colorScheme.tertiary,
                                isCyberCore = isCyberCore,
                                onClick = { showSavedNotes = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("dashboard_saved_notes_button")
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            QuickToolCard(
                                icon = Icons.Rounded.Image,
                                title = "AI Image Studio",
                                subtitle = "Logos & diagrams",
                                tint = MaterialTheme.colorScheme.secondaryContainer,
                                accent = MaterialTheme.colorScheme.secondary,
                                isCyberCore = isCyberCore,
                                onClick = onOpenImageStudio,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("dashboard_image_studio_button")
                            )
                            QuickToolCard(
                                icon = Icons.Rounded.Calculate,
                                title = "Smart Calc",
                                subtitle = "Math & PKR hisab",
                                tint = MaterialTheme.colorScheme.primaryContainer,
                                accent = MaterialTheme.colorScheme.primary,
                                isCyberCore = isCyberCore,
                                onClick = onOpenCalculator,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("dashboard_calculator_button")
                            )
                        }
                    }
                }

                // Section Header
                item(span = { GridItemSpan(columns) }) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp, bottom = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.section_team_members),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = "Belbin Roles",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // 6 Team Member Cards
                items(TeamRole.entries, key = { it.id }) { role ->
                    val count = messageCounts[role.id] ?: 0
                    TeamRoleCard(
                        role = role,
                        messageCount = count,
                        isCyberCore = isCyberCore,
                        onClick = { onOpenRoleChat(role) },
                        onOpenVoiceTalk = { onOpenRoleVoiceTalk(role) }
                    )
                }

                item(span = { GridItemSpan(columns) }) {
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
private fun QuickToolCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    tint: Color,
    accent: Color,
    isCyberCore: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = if (isCyberCore) chamferedHudShape(10.dp) else RoundedCornerShape(16.dp)
    Card(
        onClick = onClick,
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, if (isCyberCore) CyberOutline else MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(tint),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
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
}

@Composable
private fun HeroDashboardCard() {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(142.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_team_banner),
                    contentDescription = "Meri Growth Team mentorship illustration",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0x33085C43),
                                    Color(0xE6043224)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp)
                ) {
                    Surface(
                        color = Color(0x33FFFFFF),
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = stringResource(R.string.dashboard_hero_badge),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.dashboard_hero_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                    Text(
                        text = stringResource(R.string.dashboard_hero_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFD8F3DC),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun TeamMeetingCtaCard(
    isCyberCore: Boolean,
    hasSavedMeeting: Boolean,
    onClick: () -> Unit
) {
    val shape = if (isCyberCore) chamferedHudShape(12.dp) else RoundedCornerShape(20.dp)
    Card(
        onClick = onClick,
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        border = if (isCyberCore) BorderStroke(1.dp, CyberCyanPrimary.copy(alpha = 0.65f)) else null,
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("team_meeting_button")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    if (isCyberCore) {
                        Brush.horizontalGradient(
                            colors = listOf(CyberHudSurface, Color(0xFF0A2B40))
                        )
                    } else {
                        Brush.horizontalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primary,
                                MaterialTheme.colorScheme.secondary
                            )
                        )
                    }
                )
                .padding(horizontal = 18.dp, vertical = 15.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isCyberCore) CyberCyanPrimary.copy(alpha = 0.16f) else Color(0x29FFFFFF)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isCyberCore) Icons.Rounded.Call else Icons.Rounded.Groups,
                            contentDescription = "Team Meeting",
                            tint = if (isCyberCore) CyberCyanGlow else Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Live Voice & Team Meeting",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            if (hasSavedMeeting) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    color = Color(0x33FFFFFF),
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text(
                                        text = "Saved",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Sab 6 bots voice mein live baat karen • Bilal moderates",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isCyberCore) CyberCyanGlow else Color(0xFFE2F7EC)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(if (isCyberCore) CyberCyanPrimary else Color.White),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "Open Team Meeting",
                        tint = if (isCyberCore) Color(0xFF031926) else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TeamRoleCard(
    role: TeamRole,
    messageCount: Int,
    isCyberCore: Boolean,
    onClick: () -> Unit,
    onOpenVoiceTalk: () -> Unit
) {
    val shape = if (isCyberCore) chamferedHudShape(12.dp) else RoundedCornerShape(20.dp)
    Card(
        onClick = onClick,
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (isCyberCore) CyberOutline else MaterialTheme.colorScheme.outlineVariant
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("team_card_${role.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(if (isCyberCore) role.accentColor.copy(alpha = 0.16f) else role.tintColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = role.icon,
                        contentDescription = "${role.displayName} - ${role.belbinTitle}",
                        tint = if (isCyberCore) CyberCyanGlow else role.accentColor,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Surface(
                    color = if (messageCount > 0) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = if (messageCount > 0) "$messageCount msgs" else "Chat",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (messageCount > 0) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = role.displayName,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = role.belbinTitle,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (isCyberCore) CyberCyanPrimary else role.accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = role.shortUrduTagline,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                minLines = 2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Pic • PDF • Web",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    onClick = onOpenVoiceTalk,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .size(30.dp)
                        .testTag("card_voice_talk_${role.id}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = "${role.displayName} Voice Talk",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}
