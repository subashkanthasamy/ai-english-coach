package com.bose.aienglishcoach.presentation.conversation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.bose.aienglishcoach.domain.model.ConversationMessage
import com.bose.aienglishcoach.presentation.theme.LocalCoachColors

/**
 * The single most important surface in the app: what the user said, what it should have been,
 * how a fluent speaker would say it, and why — with actions to hear it, read the Tamil
 * explanation, or try the sentence again.
 */
@Composable
fun CorrectionCard(
    message: ConversationMessage,
    tamilAvailable: Boolean,
    tamilRevealed: Boolean,
    isSpeaking: Boolean,
    onListen: () -> Unit,
    onStopListening: () -> Unit,
    onToggleTamil: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    /** False when replaying history, where retrying a sentence makes no sense. */
    showRetry: Boolean = true
) {
    val correction = message.correction ?: return
    val coachColors = LocalCoachColors.current

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            if (!correction.hasMistake) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = coachColors.correct,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "That sounded good",
                        style = MaterialTheme.typography.titleMedium,
                        color = coachColors.correct
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(message.text, style = MaterialTheme.typography.bodyLarge)
                if (correction.explanation.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = correction.explanation,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LabelledSentence(
                    label = "You said",
                    text = message.text,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    strikethrough = true
                )
                Spacer(Modifier.height(10.dp))
                LabelledSentence(
                    label = "Correct",
                    text = correction.corrected,
                    color = coachColors.correct,
                    emphasised = true
                )
                if (correction.natural.isNotBlank() &&
                    correction.natural.trim() != correction.corrected.trim()
                ) {
                    Spacer(Modifier.height(10.dp))
                    LabelledSentence(
                        label = "More natural",
                        text = correction.natural,
                        color = MaterialTheme.colorScheme.primary,
                        emphasised = true
                    )
                }
                if (correction.explanation.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    LabelledSentence(
                        label = "Why",
                        text = correction.explanation,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            AnimatedVisibility(visible = tamilRevealed && correction.explanationTamil != null) {
                Column {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = correction.explanationTamil.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.secondaryContainer)
                            .padding(12.dp),
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }

            if (message.mistakeCategories.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    message.mistakeCategories.distinct().forEach { category ->
                        Text(
                            text = category.displayName,
                            style = MaterialTheme.typography.labelMedium,
                            color = coachColors.mistake,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(coachColors.mistakeContainer)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = if (isSpeaking) onStopListening else onListen) {
                    Icon(
                        imageVector = if (isSpeaking) Icons.Filled.Stop else Icons.Filled.VolumeUp,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (isSpeaking) "Stop" else "Listen")
                }
                if (tamilAvailable && correction.explanationTamil != null) {
                    TextButton(onClick = onToggleTamil) {
                        Icon(
                            imageVector = Icons.Filled.Translate,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (tamilRevealed) "Hide Tamil" else "Tamil")
                    }
                }
                if (showRetry && correction.hasMistake) {
                    TextButton(onClick = onRetry) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Try again")
                    }
                }
            }
        }
    }
}

@Composable
private fun LabelledSentence(
    label: String,
    text: String,
    color: androidx.compose.ui.graphics.Color,
    emphasised: Boolean = false,
    strikethrough: Boolean = false
) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            color = color,
            fontWeight = if (emphasised) FontWeight.SemiBold else FontWeight.Normal,
            textDecoration = if (strikethrough) TextDecoration.LineThrough else null
        )
    }
}
