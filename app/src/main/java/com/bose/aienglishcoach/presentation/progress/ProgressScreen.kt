package com.bose.aienglishcoach.presentation.progress

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.bose.aienglishcoach.domain.model.CategoryCount
import com.bose.aienglishcoach.domain.model.DailyProgress
import com.bose.aienglishcoach.domain.model.ProgressMetrics
import com.bose.aienglishcoach.domain.model.UserProfile
import com.bose.aienglishcoach.domain.model.WeakArea
import com.bose.aienglishcoach.domain.repository.ConversationRepository
import com.bose.aienglishcoach.domain.repository.MistakeRepository
import com.bose.aienglishcoach.domain.repository.ProfileRepository
import com.bose.aienglishcoach.domain.repository.ProgressRepository
import com.bose.aienglishcoach.domain.repository.VocabularyRepository
import com.bose.aienglishcoach.domain.usecase.GetWeakAreasUseCase
import com.bose.aienglishcoach.domain.usecase.ProgressMetricsCalculator
import com.bose.aienglishcoach.domain.usecase.StreakCalculator
import com.bose.aienglishcoach.presentation.components.BarDatum
import com.bose.aienglishcoach.presentation.components.HorizontalBarChart
import com.bose.aienglishcoach.presentation.components.SectionTitle
import com.bose.aienglishcoach.presentation.components.StatTile
import com.bose.aienglishcoach.presentation.components.WeeklyBars
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import javax.inject.Inject

data class ProgressUiState(
    val profile: UserProfile = UserProfile(),
    val week: List<DailyProgress> = emptyList(),
    val metrics: ProgressMetrics = ProgressMetrics.EMPTY,
    val weakAreas: List<WeakArea> = emptyList(),
    val recentMistakesByCategory: List<CategoryCount> = emptyList(),
    val streakDays: Int = 0,
    val today: LocalDate = LocalDate.now()
) {
    /** Seven entries ending today, zero-filled for days with no practice. */
    val weekMinutes: List<Int>
        get() = weekDates.map { date ->
            week.firstOrNull { it.date == date }?.minutes ?: 0
        }

    val weekLabels: List<String>
        get() = weekDates.map { it.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault()) }

    private val weekDates: List<LocalDate>
        get() = (WEEK_DAYS - 1 downTo 0).map { today.minusDays(it.toLong()) }

    companion object {
        const val WEEK_DAYS = 7
    }
}

@HiltViewModel
class ProgressViewModel @Inject constructor(
    profileRepository: ProfileRepository,
    progressRepository: ProgressRepository,
    conversationRepository: ConversationRepository,
    vocabularyRepository: VocabularyRepository,
    mistakeRepository: MistakeRepository,
    getWeakAreas: GetWeakAreasUseCase,
    private val clock: Clock
) : ViewModel() {

    private val today = LocalDate.now(clock)
    private val weekStart = today.minusDays(ProgressUiState.WEEK_DAYS - 1L)
    private val weekStartMillis =
        weekStart.atStartOfDay(clock.zone).toInstant().toEpochMilli()

    private val counts = combine(
        vocabularyRepository.observeCount(),
        mistakeRepository.observeMasteredCount()
    ) { vocabulary, mastered -> vocabulary to mastered }

    val state: StateFlow<ProgressUiState> = combine(
        profileRepository.observeProfile(),
        progressRepository.observeSince(weekStart),
        progressRepository.observeStreak(),
        getWeakAreas.observe(),
        combine(
            conversationRepository.observeRecentUserMessages(weekStartMillis),
            counts
        ) { messages, (vocabulary, mastered) -> Triple(messages, vocabulary, mastered) }
    ) { profile, week, streak, weakAreas, (messages, vocabulary, mastered) ->
        ProgressUiState(
            profile = profile ?: UserProfile(),
            week = week,
            metrics = ProgressMetricsCalculator.compute(week, vocabulary, mastered),
            weakAreas = weakAreas,
            recentMistakesByCategory = messages
                .flatMap { it.mistakeCategories }
                .groupingBy { it }
                .eachCount()
                .map { (category, count) -> CategoryCount(category, count) }
                .sortedByDescending { it.count },
            streakDays = streak,
            today = today
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProgressUiState(today = today))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProgressScreen(
    onNavigateBack: () -> Unit,
    viewModel: ProgressViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Progress") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = padding.calculateTopPadding(),
                bottom = padding.calculateBottomPadding() + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile(
                        label = "Streak",
                        value = if (state.streakDays == 1) "1 day" else "${state.streakDays} days",
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        label = "Clean sentences",
                        value = "${state.metrics.grammarAccuracyPercent}%",
                        caption = "last 7 days",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile(
                        label = "Sentences",
                        value = state.metrics.sentencesThisWeek.toString(),
                        caption = "avg ${state.metrics.averageWordsPerSentence} words",
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        label = "Mastered",
                        value = state.metrics.masteredCount.toString(),
                        caption = "mistakes retired",
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        label = "Words",
                        value = state.metrics.vocabularyCount.toString(),
                        caption = "saved",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item { SectionTitle("Practice minutes", trailing = "Goal ${state.profile.dailyGoalMinutes} min") }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        WeeklyBars(
                            values = state.weekMinutes,
                            labels = state.weekLabels,
                            goal = state.profile.dailyGoalMinutes
                        )
                    }
                }
            }

            item { SectionTitle("Mistakes this week") }

            item {
                if (state.recentMistakesByCategory.isEmpty()) {
                    Text(
                        text = "No mistakes recorded in the last 7 days.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            HorizontalBarChart(
                                data = state.recentMistakesByCategory.map {
                                    BarDatum(it.category.displayName, it.count)
                                }
                            )
                        }
                    }
                }
            }

            item { SectionTitle("All-time weak areas") }

            item {
                if (state.weakAreas.isEmpty()) {
                    Text(
                        text = "Nothing tracked yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            HorizontalBarChart(
                                data = state.weakAreas.map { area ->
                                    BarDatum(
                                        label = area.category.displayName,
                                        value = area.totalOccurrences,
                                        caption = if (area.isMastered) {
                                            "mastered"
                                        } else {
                                            "${area.totalOccurrences}× (${area.recentOccurrences} recent)"
                                        }
                                    )
                                }
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(8.dp)) }
        }
    }
}
