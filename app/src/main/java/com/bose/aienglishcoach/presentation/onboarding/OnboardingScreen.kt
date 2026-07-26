package com.bose.aienglishcoach.presentation.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bose.aienglishcoach.domain.model.EnglishLevel
import com.bose.aienglishcoach.domain.model.ExplanationLanguage
import com.bose.aienglishcoach.domain.model.LearningGoal
import com.bose.aienglishcoach.domain.model.UserProfile

@Composable
fun OnboardingScreen(
    onFinished: () -> Unit,
    viewModel: OnboardingViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 24.dp)
        ) {
            Spacer(Modifier.height(24.dp))
            StepIndicator(current = state.stepIndex, total = state.totalSteps)
            Spacer(Modifier.height(28.dp))

            Text(
                text = state.step.title(),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = state.step.subtitle(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(24.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (state.step) {
                    OnboardingStep.LEVEL -> EnglishLevel.entries.forEach { level ->
                        ChoiceRow(
                            title = level.displayName,
                            subtitle = level.promptDescription,
                            selected = state.level == level,
                            onClick = { viewModel.selectLevel(level) }
                        )
                    }

                    OnboardingStep.GOALS -> LearningGoal.entries.forEach { goal ->
                        ChoiceRow(
                            title = goal.displayName,
                            subtitle = null,
                            selected = goal in state.goals,
                            onClick = { viewModel.toggleGoal(goal) }
                        )
                    }

                    OnboardingStep.LANGUAGE -> ExplanationLanguage.entries.forEach { language ->
                        ChoiceRow(
                            title = language.displayName,
                            subtitle = if (language.includesTamil) {
                                "Corrections stay in English; explanations also appear in Tamil."
                            } else {
                                "Everything in English."
                            },
                            selected = state.explanationLanguage == language,
                            onClick = { viewModel.selectLanguage(language) }
                        )
                    }

                    OnboardingStep.DAILY_GOAL -> UserProfile.DAILY_GOAL_OPTIONS.forEach { minutes ->
                        ChoiceRow(
                            title = "$minutes minutes a day",
                            subtitle = when (minutes) {
                                5 -> "A quick daily habit."
                                10 -> "Recommended — one full conversation."
                                15 -> "A conversation plus weak-area practice."
                                else -> "Serious daily practice."
                            },
                            selected = state.dailyGoalMinutes == minutes,
                            onClick = { viewModel.selectDailyGoal(minutes) }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (state.stepIndex > 0) {
                    TextButton(onClick = viewModel::back) { Text("Back") }
                }
                Spacer(Modifier.weight(1f))
                Button(
                    onClick = { viewModel.next(onFinished) },
                    enabled = state.canContinue && !state.isSaving
                ) {
                    Text(if (state.isLastStep) "Start practising" else "Continue")
                }
            }
        }
    }
}

@Composable
private fun StepIndicator(current: Int, total: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(total) { index ->
            Box(
                modifier = Modifier
                    .height(5.dp)
                    .width(if (index == current) 28.dp else 14.dp)
                    .clip(CircleShape)
                    .background(
                        if (index <= current) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        }
                    )
            )
        }
    }
}

@Composable
private fun ChoiceRow(
    title: String,
    subtitle: String?,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (selected) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                }
            )
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                }
            )
            if (subtitle != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (selected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
        }
        if (selected) {
            Spacer(Modifier.width(12.dp))
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = "Selected",
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

private fun OnboardingStep.title(): String = when (this) {
    OnboardingStep.LEVEL -> "How is your English today?"
    OnboardingStep.GOALS -> "What do you want to improve?"
    OnboardingStep.LANGUAGE -> "How should I explain mistakes?"
    OnboardingStep.DAILY_GOAL -> "How much time each day?"
}

private fun OnboardingStep.subtitle(): String = when (this) {
    OnboardingStep.LEVEL -> "Be honest — it only changes how I talk to you."
    OnboardingStep.GOALS -> "Pick as many as you like."
    OnboardingStep.LANGUAGE -> "You can change this any time in Settings."
    OnboardingStep.DAILY_GOAL -> "Ten focused minutes a day beats an hour once a week."
}
