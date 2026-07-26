package com.bose.aienglishcoach.presentation.mistakes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Spellcheck
import androidx.compose.material3.AssistChip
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.bose.aienglishcoach.domain.model.MistakeCategory
import com.bose.aienglishcoach.domain.model.TrackedMistake
import com.bose.aienglishcoach.domain.model.WeakArea
import com.bose.aienglishcoach.domain.repository.MistakeRepository
import com.bose.aienglishcoach.domain.usecase.GetWeakAreasUseCase
import com.bose.aienglishcoach.presentation.components.EmptyState
import com.bose.aienglishcoach.presentation.theme.LocalCoachColors
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class MistakesUiState(
    val weakAreas: List<WeakArea> = emptyList(),
    val mistakes: List<TrackedMistake> = emptyList()
) {
    val grouped: List<Pair<MistakeCategory, List<TrackedMistake>>>
        get() {
            val order = weakAreas.map { it.category }
            return mistakes
                .groupBy { it.category }
                .toList()
                .sortedBy { (category, _) ->
                    order.indexOf(category).takeIf { it >= 0 } ?: Int.MAX_VALUE
                }
        }
}

@HiltViewModel
class MistakesViewModel @Inject constructor(
    private val mistakeRepository: MistakeRepository,
    getWeakAreas: GetWeakAreasUseCase
) : ViewModel() {

    val state: StateFlow<MistakesUiState> = combine(
        getWeakAreas.observe(),
        mistakeRepository.observeAll()
    ) { areas, mistakes ->
        MistakesUiState(weakAreas = areas, mistakes = mistakes)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MistakesUiState())

    fun toggleMastered(mistake: TrackedMistake) {
        viewModelScope.launch {
            mistakeRepository.setMastered(mistake.id, !mistake.isMastered)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MistakesScreen(
    onNavigateBack: () -> Unit,
    onStartDrill: (MistakeCategory) -> Unit,
    viewModel: MistakesViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("My Mistakes") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        if (state.mistakes.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(padding),
                verticalArrangement = Arrangement.Center
            ) {
                EmptyState(
                    icon = Icons.Filled.Spellcheck,
                    title = "No mistakes tracked yet",
                    message = "Have a conversation and every correction will be collected here, " +
                        "grouped by what kind of mistake it was."
                )
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = padding.calculateTopPadding(),
                bottom = padding.calculateBottomPadding() + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            state.grouped.forEach { (category, mistakes) ->
                item(key = "header-${category.name}") {
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = category.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            val occurrences = mistakes.sumOf { it.occurrenceCount }
                            Text(
                                text = (if (occurrences == 1) "1 time" else "$occurrences times") +
                                    " · ${mistakes.size} distinct",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        AssistChip(
                            onClick = { onStartDrill(category) },
                            label = { Text("Practise") }
                        )
                    }
                }

                items(items = mistakes, key = { it.id }) { mistake ->
                    MistakeRow(
                        mistake = mistake,
                        onToggleMastered = { viewModel.toggleMastered(mistake) }
                    )
                }
            }
        }
    }
}

@Composable
private fun MistakeRow(
    mistake: TrackedMistake,
    onToggleMastered: () -> Unit
) {
    val coachColors = LocalCoachColors.current

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = mistake.original,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textDecoration = TextDecoration.LineThrough
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("→", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = mistake.corrected,
                        style = MaterialTheme.typography.bodyLarge,
                        color = coachColors.correct,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (mistake.explanation.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = mistake.explanation,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (mistake.occurrenceCount == 1) {
                        "Seen once · ${mistake.severity.displayName}"
                    } else {
                        "Seen ${mistake.occurrenceCount} times · ${mistake.severity.displayName}"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            IconButton(onClick = onToggleMastered) {
                Icon(
                    imageVector = if (mistake.isMastered) {
                        Icons.Filled.CheckCircle
                    } else {
                        Icons.Filled.RadioButtonUnchecked
                    },
                    contentDescription = if (mistake.isMastered) "Mastered" else "Mark as mastered",
                    tint = if (mistake.isMastered) {
                        coachColors.correct
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}
