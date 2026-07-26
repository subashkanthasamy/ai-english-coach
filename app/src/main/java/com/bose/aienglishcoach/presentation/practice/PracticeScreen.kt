package com.bose.aienglishcoach.presentation.practice

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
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
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.bose.aienglishcoach.domain.model.MistakeCategory
import com.bose.aienglishcoach.domain.model.PracticeGroup
import com.bose.aienglishcoach.domain.model.PracticeMode
import com.bose.aienglishcoach.domain.model.WeakArea
import com.bose.aienglishcoach.domain.usecase.GetWeakAreasUseCase
import com.bose.aienglishcoach.presentation.components.SectionTitle
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class PracticeViewModel @Inject constructor(
    getWeakAreas: GetWeakAreasUseCase
) : ViewModel() {
    val weakAreas: StateFlow<List<WeakArea>> = getWeakAreas.observe()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PracticeScreen(
    onNavigateBack: () -> Unit,
    onStartMode: (PracticeMode) -> Unit,
    onStartDrill: (MistakeCategory) -> Unit,
    viewModel: PracticeViewModel = hiltViewModel()
) {
    val weakAreas by viewModel.weakAreas.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("What would you like to practise?") },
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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item { Spacer(Modifier.height(4.dp)) }

            item {
                PracticeRow(
                    title = PracticeMode.DAILY_CONVERSATION.title,
                    subtitle = PracticeMode.DAILY_CONVERSATION.subtitle,
                    onClick = { onStartMode(PracticeMode.DAILY_CONVERSATION) }
                )
            }

            item { SectionTitle(PracticeGroup.OFFICE.displayName) }

            items(PracticeMode.inGroup(PracticeGroup.OFFICE)) { mode ->
                PracticeRow(
                    title = mode.title,
                    subtitle = mode.subtitle,
                    onClick = { onStartMode(mode) }
                )
            }

            item { SectionTitle(PracticeGroup.WEAK_AREA.displayName) }

            if (weakAreas.none { !it.isMastered }) {
                item {
                    Text(
                        text = "Nothing to drill yet. Have a few conversations and your recurring " +
                            "mistakes will show up here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(weakAreas.filterNot { it.isMastered }) { area ->
                    PracticeRow(
                        title = area.category.displayName,
                        subtitle = buildString {
                            append(area.totalOccurrences)
                            append(if (area.totalOccurrences == 1) " mistake · " else " mistakes · ")
                            append(area.category.practiceHint)
                        },
                        onClick = { onStartDrill(area.category) }
                    )
                }
            }
        }
    }
}

@Composable
private fun PracticeRow(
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
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(10.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
}
