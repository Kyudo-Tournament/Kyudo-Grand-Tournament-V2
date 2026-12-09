package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.kyudo.ui.components.RulesAndScoringBottomSheet
import com.example.kyudo.ui.components.ScoutingCardDialog
import com.example.kyudo.ui.components.UpdateAvailableDialog
import com.example.kyudo.ui.screens.LiveMatchScreen
import com.example.kyudo.ui.screens.PracticeDojoScreen
import com.example.kyudo.ui.screens.TitleScreen
import com.example.kyudo.ui.screens.TournamentHubScreen
import com.example.kyudo.viewmodel.AppScreen
import com.example.kyudo.viewmodel.KyudoViewModel
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                KyudoGrandTournamentApp()
            }
        }
    }
}

@Composable
fun KyudoGrandTournamentApp(
    viewModel: KyudoViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        when (uiState.currentScreen) {
            AppScreen.TITLE -> {
                TitleScreen(
                    uiState = uiState,
                    onPlayerNameChange = viewModel::updatePlayerName,
                    onContinueTournament = viewModel::continueTournament,
                    onStartNewSeason = { viewModel.startNewSeason(incrementSeason = false) },
                    onEnterPracticeDojo = viewModel::enterPracticeDojo,
                    onShowRulesSheet = { viewModel.setRulesSheetVisible(true) },
                    onCheckForUpdates = viewModel::checkForUpdatesManual,
                    modifier = Modifier.padding(innerPadding)
                )
            }

            AppScreen.TOURNAMENT_HUB -> {
                TournamentHubScreen(
                    uiState = uiState,
                    nextOpponent = viewModel.getNextPlayerOpponent(),
                    onBackToTitle = viewModel::navigateToTitle,
                    onOpenPreMatchScouting = viewModel::openPreMatchScouting,
                    onStepToTheLine = viewModel::stepToTheLine,
                    onInspectArcher = { archerId ->
                        viewModel.openScoutingForArcher(archerId, allowStartMatch = false)
                    },
                    onSimulateRemainingBracket = viewModel::simulateRemainingBracket,
                    onStartNextSeason = { viewModel.startNewSeason(incrementSeason = true) },
                    onOpenRules = { viewModel.setRulesSheetVisible(true) },
                    modifier = Modifier.padding(innerPadding)
                )
            }

            AppScreen.LIVE_MATCH -> {
                val matchState = uiState.liveMatch
                if (matchState != null) {
                    LiveMatchScreen(
                        playerName = uiState.playerName,
                        matchState = matchState,
                        onFireArrow = viewModel::fireTournamentArrow,
                        onReturnToHub = viewModel::navigateToTournamentHub,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }

            AppScreen.PRACTICE_DOJO -> {
                PracticeDojoScreen(
                    settings = uiState.practiceSettings,
                    stats = uiState.practiceStats,
                    wind = uiState.practiceWind,
                    pinnedShots = uiState.practicePinnedShots,
                    lastShot = uiState.practiceLastShot,
                    onBackToTitle = viewModel::navigateToTitle,
                    onSelectTarget = viewModel::updatePracticeTarget,
                    onWindSpeedChange = viewModel::updatePracticeWindSpeed,
                    onWindDirectionChange = viewModel::updatePracticeWindDirection,
                    onToggleDriftIndicator = viewModel::togglePracticeWindDriftIndicator,
                    onTogglePanelExpanded = viewModel::togglePracticePanelExpanded,
                    onClearArrows = viewModel::clearPracticeArrows,
                    onResetStats = viewModel::resetPracticeStats,
                    onFirePracticeArrow = viewModel::firePracticeArrow,
                    modifier = Modifier.padding(innerPadding)
                )
            }
        }

        // Pre-Match / Rival Scouting Card Modal
        uiState.scoutingModal?.let { modalData ->
            ScoutingCardDialog(
                data = modalData,
                onDismiss = viewModel::dismissScoutingModal,
                onStepToTheLine = viewModel::stepToTheLine
            )
        }

        // Rules & Scoring Guide Bottom Sheet
        if (uiState.showRulesSheet) {
            RulesAndScoringBottomSheet(
                onDismiss = { viewModel.setRulesSheetVisible(false) }
            )
        }

        // Built-in GitHub Releases Auto-Updater Dialog
        UpdateAvailableDialog(
            state = uiState.updateDialogState,
            onDismiss = viewModel::dismissUpdateDialog,
            onUpdateNow = { viewModel.startUpdateDownloadAndInstall(context) }
        )
    }
}
