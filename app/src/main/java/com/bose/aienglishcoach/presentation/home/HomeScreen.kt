package com.bose.aienglishcoach.presentation.home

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bose.aienglishcoach.domain.model.HomeDashboard
import com.bose.aienglishcoach.domain.model.MistakeCategory
import com.bose.aienglishcoach.domain.model.PracticeMode
import com.bose.aienglishcoach.presentation.components.BarDatum
import com.bose.aienglishcoach.presentation.components.GoalRing
import com.bose.aienglishcoach.presentation.components.HorizontalBarChart
import com.bose.aienglishcoach.presentation.components.InfoBanner
import com.bose.aienglishcoach.presentation.components.SectionTitle
import com.bose.aienglishcoach.presentation.components.StatTile

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onStartConversation: (PracticeMode) -> Unit,
    onStartDrill: (MistakeCategory) -> Unit,
    onOpenPractice: () -> Unit,
    onOpenMistakes: () -> Unit,
    onOpenVocabulary: () -> Unit,
    onOpenProgress: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("AI English Coach") },
                actions = {
                    IconButton(onClick = onOpenHistory) {
                        Icon(Icons.Filled.History, contentDescription = "History")
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Filled.Settings, contentDescription = "Settings")
                    }
                }
            )
        }
    ) { padding ->
        when (val current = state) {
            HomeUiState.Loading -> Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }

            is HomeUiState.Ready -> HomeContent(
                dashboard = current.dashboard,
                greeting = current.greeting,
                contentPadding = padding,
                onStartConversation = onStartConversation,
                onStartDrill = onStartDrill,
                onOpenPractice = onOpenPractice,
                onOpenMistakes = onOpenMistakes,
                onOpenVocabulary = onOpenVocabulary,
                onOpenProgress = onOpenProgress
            )
        }
    }
}

@Composable
private fun HomeContent(
    dashboard: HomeDashboard,
    greeting: String,
    contentPadding: PaddingValues,
    onStartConversation: (PracticeMode) -> Unit,
    onStartDrill: (MistakeCategory) -> Unit,
    onOpenPractice: () -> Unit,
    onOpenMistakes: () -> Unit,
    onOpenVocabulary: () -> Unit,
    onOpenProgress: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 20.dp,
            end = 20.dp,
            top = contentPadding.calculateTopPadding(),
            bottom = contentPadding.calculateBottomPadding() + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = greeting,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${dashboard.profile.level.displayName} · ${dashboard.goalMinutes} min goal",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StreakChip(days = dashboard.streakDays)
            }
        }

        if (!dashboard.isCoachLive) {
            item {
                InfoBanner(
                    text = "Running the offline practice coach. Add OPENAI_API_KEY to " +
                        "local.properties for full AI corrections.",
                    icon = Icons.Filled.Info
                )
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    GoalRing(
                        progress = dashboard.goalProgressFraction,
                        centerLabel = "${dashboard.todayMinutes}",
                        subLabel = "of ${dashboard.goalMinutes} min"
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = if (dashboard.isGoalMet) {
                            "Today's goal is done. Anything more is a bonus."
                        } else {
                            "Today's goal"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = { onStartConversation(PracticeMode.DAILY_CONVERSATION) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Start conversation")
                    }
                }
            }
        }

        dashboard.recommendation?.let { recommendation ->
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Your coach recommends",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${recommendation.category.displayName} practice",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = buildString {
                                append("You've made ")
                                append(recommendation.recentOccurrences)
                                append(" ")
                                append(recommendation.category.proseName)
                                append(if (recommendation.recentOccurrences == 1) " mistake" else " mistakes")
                                when (recommendation.sessionsConsidered) {
                                    0 -> Unit
                                    1 -> append(" in your last session")
                                    else -> append(" across your last ${recommendation.sessionsConsidered} sessions")
                                }
                                append(".")
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(onClick = { onStartDrill(recommendation.category) }) {
                            Text("Start ${recommendation.estimatedMinutes}-minute practice")
                        }
                    }
                }
            }
        }

        item { SectionTitle("Practice") }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PracticeShortcut(
                    icon = Icons.Filled.Chat,
                    title = "Daily Conversation",
                    subtitle = "Free chat about your day",
                    onClick = { onStartConversation(PracticeMode.DAILY_CONVERSATION) }
                )
                PracticeShortcut(
                    icon = Icons.Filled.Business,
                    title = "Office English",
                    subtitle = "Stand-ups, bugs, managers, meetings",
                    onClick = onOpenPractice
                )
                PracticeShortcut(
                    icon = Icons.Filled.Warning,
                    title = "My Mistakes",
                    subtitle = if (dashboard.weakAreas.isEmpty()) {
                        "Nothing tracked yet"
                    } else {
                        "${dashboard.weakAreas.count { !it.isMastered }} areas to work on"
                    },
                    onClick = onOpenMistakes
                )
                PracticeShortcut(
                    icon = Icons.AutoMirrored.Filled.MenuBook,
                    title = "Vocabulary",
                    subtitle = "${dashboard.metrics.vocabularyCount} words saved",
                    onClick = onOpenVocabulary
                )
            }
        }

        item {
            SectionTitle("Recent progress", trailing = "Last 7 days")
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile(
                    label = "Clean sentences",
                    value = "${dashboard.metrics.grammarAccuracyPercent}%",
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    label = "Sentences",
                    value = dashboard.metrics.sentencesThisWeek.toString(),
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    label = "Days active",
                    value = "${dashboard.metrics.daysPractisedThisWeek}/7",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (dashboard.weakAreas.isNotEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenProgress),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Top weak areas", style = MaterialTheme.typography.titleMedium)
                            Icon(
                                imageVector = Icons.Filled.BarChart,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        HorizontalBarChart(
                            data = dashboard.weakAreas.take(4).map { area ->
                                BarDatum(
                                    label = area.category.displayName,
                                    value = area.totalOccurrences,
                                    caption = if (area.isMastered) {
                                        "mastered"
                                    } else {
                                        "${area.totalOccurrences}×"
                                    }
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StreakChip(days: Int) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.tertiaryContainer)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Filled.LocalFireDepartment,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onTertiaryContainer,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = if (days == 1) "1 day" else "$days days",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onTertiaryContainer
        )
    }
}

@Composable
private fun PracticeShortcut(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
