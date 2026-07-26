package com.bose.aienglishcoach

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bose.aienglishcoach.presentation.navigation.AppNavHost
import com.bose.aienglishcoach.presentation.root.AppStart
import com.bose.aienglishcoach.presentation.root.RootViewModel
import com.bose.aienglishcoach.presentation.theme.AiEnglishCoachTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val rootViewModel: RootViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            AiEnglishCoachTheme {
                val startState by rootViewModel.startState.collectAsStateWithLifecycle()

                // Latched deliberately: saving the profile at the end of onboarding flips the
                // flow to HOME, and re-deriving the start destination would rebuild the
                // NavHost and throw away the back stack mid-navigation.
                var resolvedStart by remember { mutableStateOf<AppStart?>(null) }
                LaunchedEffect(startState) {
                    if (resolvedStart == null && startState != AppStart.LOADING) {
                        resolvedStart = startState
                    }
                }

                Surface(modifier = Modifier.fillMaxSize()) {
                    when (val start = resolvedStart) {
                        null -> Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }

                        else -> AppNavHost(startAtOnboarding = start == AppStart.ONBOARDING)
                    }
                }
            }
        }
    }
}
