package com.bose.aienglishcoach.presentation.conversation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bose.aienglishcoach.domain.model.SessionOutcome
import com.bose.aienglishcoach.presentation.components.BarDatum
import com.bose.aienglishcoach.presentation.components.HorizontalBarChart
import com.bose.aienglishcoach.presentation.components.StatTile

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SessionOutcomeSheet(
    outcome: SessionOutcome,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(modifier = Modifier.padding(horizontal = 24.dp).padding(bottom = 32.dp)) {
            Text(
                text = "Session complete",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = outcome.session.mode.title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(20.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile(
                    label = "Practised",
                    value = "${outcome.minutes} min",
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    label = "Sentences",
                    value = outcome.sentenceCount.toString(),
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    label = "Clean",
                    value = "${outcome.accuracyPercent}%",
                    caption = "${outcome.cleanSentenceCount} of ${outcome.sentenceCount}",
                    modifier = Modifier.weight(1f)
                )
            }

            if (outcome.mistakesByCategory.isNotEmpty()) {
                Spacer(Modifier.height(20.dp))
                Text(
                    text = "What to watch next time",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(Modifier.height(10.dp))
                HorizontalBarChart(
                    data = outcome.mistakesByCategory.map {
                        BarDatum(label = it.category.displayName, value = it.count)
                    }
                )
            } else if (outcome.sentenceCount > 0) {
                Spacer(Modifier.height(20.dp))
                Text(
                    text = "No mistakes recorded in this session. Nicely done.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            outcome.standupSummary?.let { summary ->
                Spacer(Modifier.height(20.dp))
                Text("Your stand-up, polished", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Text(summary, style = MaterialTheme.typography.bodyLarge)
            }

            Spacer(Modifier.height(24.dp))
            Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                Text("Done")
            }
        }
    }
}

/** Plan section 12: the combined stand-up answer with Listen and Practise actions. */
@Composable
fun StandupSummaryCard(
    summary: String,
    isSpeaking: Boolean,
    onListen: () -> Unit,
    onPractise: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Daily stand-up complete",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onTertiaryContainer
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Improved version",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onTertiaryContainer
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = summary,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onTertiaryContainer
            )
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onListen) {
                    Icon(
                        imageVector = Icons.Filled.VolumeUp,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (isSpeaking) "Stop" else "Listen")
                }
                TextButton(onClick = onPractise) {
                    Icon(
                        imageVector = Icons.Filled.RecordVoiceOver,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Practise full answer")
                }
            }
        }
    }
}
