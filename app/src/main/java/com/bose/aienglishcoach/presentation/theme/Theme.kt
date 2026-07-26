package com.bose.aienglishcoach.presentation.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Indigo40,
    onPrimary = Color.White,
    primaryContainer = Indigo90,
    onPrimaryContainer = Indigo10,
    secondary = Teal40,
    onSecondary = Color.White,
    secondaryContainer = Teal90,
    onSecondaryContainer = Teal20,
    tertiary = Amber40,
    onTertiary = Color.White,
    tertiaryContainer = Amber90,
    onTertiaryContainer = Amber20,
    error = Red40,
    onError = Color.White,
    background = Neutral99,
    onBackground = Neutral10,
    surface = Neutral99,
    onSurface = Neutral10,
    surfaceVariant = Neutral95,
    onSurfaceVariant = Neutral20,
    outlineVariant = Neutral90
)

private val DarkColors = darkColorScheme(
    primary = Indigo80,
    onPrimary = Indigo20,
    primaryContainer = Indigo20,
    onPrimaryContainer = Indigo90,
    secondary = Teal80,
    onSecondary = Teal20,
    secondaryContainer = Teal20,
    onSecondaryContainer = Teal90,
    tertiary = Amber80,
    onTertiary = Amber20,
    tertiaryContainer = Amber20,
    onTertiaryContainer = Amber90,
    error = Red80,
    onError = Color(0xFF601410),
    background = Neutral10,
    onBackground = Neutral90,
    surface = Neutral10,
    onSurface = Neutral90,
    surfaceVariant = Neutral20,
    onSurfaceVariant = Neutral90,
    outlineVariant = Neutral20
)

/**
 * Correction-specific colours. Material's own roles do not carry a
 * "this is the corrected sentence" meaning, and the conversation screen leans on
 * that distinction constantly, so it gets its own small palette.
 */
@Immutable
data class CoachSemanticColors(
    val correct: Color,
    val correctContainer: Color,
    val mistake: Color,
    val mistakeContainer: Color
)

private val LightSemantic = CoachSemanticColors(
    correct = CorrectGreenLight,
    correctContainer = CorrectContainerLight,
    mistake = MistakeOrangeLight,
    mistakeContainer = MistakeContainerLight
)

private val DarkSemantic = CoachSemanticColors(
    correct = CorrectGreenDark,
    correctContainer = CorrectContainerDark,
    mistake = MistakeOrangeDark,
    mistakeContainer = MistakeContainerDark
)

val LocalCoachColors = staticCompositionLocalOf { LightSemantic }

@Composable
fun AiEnglishCoachTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(
        LocalCoachColors provides if (darkTheme) DarkSemantic else LightSemantic
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = CoachTypography,
            content = content
        )
    }
}
