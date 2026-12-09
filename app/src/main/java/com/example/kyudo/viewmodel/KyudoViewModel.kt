package com.example.kyudo.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.kyudo.data.KyudoStorage
import com.example.kyudo.data.PersistedSeasonState
import com.example.kyudo.engine.KyudoPhysicsEngine
import com.example.kyudo.model.ArcherProfile
import com.example.kyudo.model.ArcherRoster
import com.example.kyudo.model.GithubReleaseUpdate
import com.example.kyudo.model.KnockoutMatch
import com.example.kyudo.model.KnockoutRoundType
import com.example.kyudo.model.LeagueFixture
import com.example.kyudo.model.PracticeSessionStats
import com.example.kyudo.model.PracticeSettings
import com.example.kyudo.model.PracticeWindDirectionMode
import com.example.kyudo.model.ShotResult
import com.example.kyudo.model.StandingsEntry
import com.example.kyudo.model.TargetSpec
import com.example.kyudo.model.TournamentPhase
import com.example.kyudo.model.WindState
import com.example.kyudo.updater.GithubAutoUpdater
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.roundToInt

enum class AppScreen {
    TITLE,
    TOURNAMENT_HUB,
    LIVE_MATCH,
    PRACTICE_DOJO
}

data class ScoutingModalData(
    val opponent: ArcherProfile,
    val wins: Int,
    val losses: Int,
    val stageTitle: String,
    val canStartMatch: Boolean
)

data class LiveMatchState(
    val isKnockout: Boolean,
    val stageLabel: String, // e.g. "League R1/9", "Quarterfinal", "Grand Final • Set 1/2"
    val opponent: ArcherProfile,
    val targetSpec: TargetSpec,
    val wind: WindState,
    val currentSet: Int = 1,
    val totalSets: Int = 1,
    val currentArrowInSet: Int = 1, // 1..4
    val playerShotsAll: List<ShotResult> = emptyList(),
    val opponentShotsAll: List<ShotResult> = emptyList(),
    val pinnedShotsOnTarget: List<ShotResult> = emptyList(),
    val playerScore: Int = 0,
    val opponentScore: Int = 0,
    val playerMarkers: List<String> = emptyList(),
    val opponentMarkers: List<String> = emptyList(),
    val isTieBreaker: Boolean = false,
    val isEnkinMode: Boolean = false,
    val izumeRound: Int = 0, // 1..4, 5 = Enkin
    val showIzumeShrunkBanner: Boolean = false,
    val lastShotBanner: String? = null,
    val isMatchFinished: Boolean = false,
    val playerWon: Boolean = false,
    val matchSummaryText: String = ""
)

data class UpdateDialogState(
    val releaseUpdate: GithubReleaseUpdate? = null,
    val isChecking: Boolean = false,
    val isDownloading: Boolean = false,
    val downloadProgress: Float = 0f,
    val downloadedFile: File? = null,
    val statusMessage: String? = null
)

data class KyudoUiState(
    val currentScreen: AppScreen = AppScreen.TITLE,
    val playerName: String = "Takeshi",
    val seasonNumber: Int = 1,
    val careerChampionships: Int = 0,
    val bestFourArrowScore: Int = 0,
    val hasActiveTournament: Boolean = false,
    val phase: TournamentPhase = TournamentPhase.LEAGUE_STAGE,
    val currentLeagueRound: Int = 1,
    val fixtures: List<LeagueFixture> = emptyList(),
    val standings: List<StandingsEntry> = emptyList(),
    val quarterfinals: List<KnockoutMatch> = emptyList(),
    val semifinals: List<KnockoutMatch> = emptyList(),
    val finalMatch: KnockoutMatch? = null,
    val championId: String? = null,
    val playerEliminated: Boolean = false,
    val scoutingModal: ScoutingModalData? = null,
    val liveMatch: LiveMatchState? = null,
    val practiceSettings: PracticeSettings = PracticeSettings(),
    val practiceStats: PracticeSessionStats = PracticeSessionStats(),
    val practiceWind: WindState = WindState(2.0f, 0f),
    val practicePinnedShots: List<ShotResult> = emptyList(),
    val practiceLastShot: ShotResult? = null,
    val showRulesSheet: Boolean = false,
    val updateDialogState: UpdateDialogState = UpdateDialogState()
) {
    val archers: List<ArcherProfile>
        get() = ArcherRoster.allArchers(playerName)

    val archersById: Map<String, ArcherProfile>
        get() = archers.associateBy { it.id }
}

class KyudoViewModel(application: Application) : AndroidViewModel(application) {
    private val storage = KyudoStorage(application.applicationContext)

    private val _uiState = MutableStateFlow(KyudoUiState())
    val uiState: StateFlow<KyudoUiState> = _uiState.asStateFlow()

    init {
        loadFromStorage()
        checkForUpdatesSilently()
    }

    private fun loadFromStorage() {
        val loaded = storage.loadState() ?: return
        val archers = ArcherRoster.allArchers(loaded.playerName)
        val standings = if (loaded.fixtures.isNotEmpty()) {
            KyudoPhysicsEngine.computeStandings(archers, loaded.fixtures)
        } else {
            emptyList()
        }
        val playerEliminated = computeIsPlayerEliminated(
            phase = loaded.phase,
            standings = standings,
            qf = loaded.quarterfinals,
            sf = loaded.semifinals,
            finalMatch = loaded.finalMatch
        )

        _uiState.update {
            it.copy(
                playerName = loaded.playerName,
                seasonNumber = loaded.seasonNumber,
                careerChampionships = loaded.careerChampionships,
                bestFourArrowScore = loaded.bestFourArrowScore,
                hasActiveTournament = loaded.hasActiveTournament,
                phase = loaded.phase,
                currentLeagueRound = loaded.currentLeagueRound,
                fixtures = loaded.fixtures,
                standings = standings,
                quarterfinals = loaded.quarterfinals,
                semifinals = loaded.semifinals,
                finalMatch = loaded.finalMatch,
                championId = loaded.championId,
                playerEliminated = playerEliminated
            )
        }
    }

    private fun persistCurrentState() {
        val s = _uiState.value
        storage.saveState(
            PersistedSeasonState(
                playerName = s.playerName,
                seasonNumber = s.seasonNumber,
                careerChampionships = s.careerChampionships,
                bestFourArrowScore = s.bestFourArrowScore,
                phase = s.phase,
                currentLeagueRound = s.currentLeagueRound,
                fixtures = s.fixtures,
                quarterfinals = s.quarterfinals,
                semifinals = s.semifinals,
                finalMatch = s.finalMatch,
                championId = s.championId,
                hasActiveTournament = s.hasActiveTournament
            )
        )
    }

    fun updatePlayerName(newName: String) {
        val trimmed = newName.take(22)
        _uiState.update { state ->
            val updatedArchers = ArcherRoster.allArchers(trimmed)
            val updatedStandings = if (state.fixtures.isNotEmpty()) {
                KyudoPhysicsEngine.computeStandings(updatedArchers, state.fixtures)
            } else {
                emptyList()
            }
            state.copy(
                playerName = trimmed,
                standings = updatedStandings
            )
        }
        persistCurrentState()
    }

    fun startNewSeason(incrementSeason: Boolean = false) {
        val current = _uiState.value
        val nextSeasonNum = if (incrementSeason) current.seasonNumber + 1 else current.seasonNumber
        val archers = ArcherRoster.allArchers(current.playerName)
        val schedule = KyudoPhysicsEngine.generateRoundRobinSchedule(archers.map { it.id })
        val initialStandings = KyudoPhysicsEngine.computeStandings(archers, schedule)

        _uiState.update {
            it.copy(
                currentScreen = AppScreen.TOURNAMENT_HUB,
                seasonNumber = nextSeasonNum,
                hasActiveTournament = true,
                phase = TournamentPhase.LEAGUE_STAGE,
                currentLeagueRound = 1,
                fixtures = schedule,
                standings = initialStandings,
                quarterfinals = emptyList(),
                semifinals = emptyList(),
                finalMatch = null,
                championId = null,
                playerEliminated = false,
                scoutingModal = null,
                liveMatch = null
            )
        }
        persistCurrentState()
    }

    fun continueTournament() {
        if (!_uiState.value.hasActiveTournament || _uiState.value.fixtures.isEmpty()) {
            startNewSeason(incrementSeason = false)
        } else {
            _uiState.update { it.copy(currentScreen = AppScreen.TOURNAMENT_HUB) }
        }
    }

    fun navigateToTitle() {
        _uiState.update {
            it.copy(
                currentScreen = AppScreen.TITLE,
                scoutingModal = null
            )
        }
    }

    fun navigateToTournamentHub() {
        _uiState.update {
            it.copy(
                currentScreen = AppScreen.TOURNAMENT_HUB,
                liveMatch = null,
                scoutingModal = null
            )
        }
    }

    fun setRulesSheetVisible(visible: Boolean) {
        _uiState.update { it.copy(showRulesSheet = visible) }
    }

    // --- Scouting Card Modal ---

    fun openScoutingForArcher(archerId: String, allowStartMatch: Boolean = false) {
        val state = _uiState.value
        val profile = state.archersById[archerId] ?: return
        val standing = state.standings.find { it.archer.id == archerId }
        val stageTitle = when (state.phase) {
            TournamentPhase.LEAGUE_STAGE -> "Round ${state.currentLeagueRound} of 9 • Tokuten League"
            TournamentPhase.KNOCKOUT_QUARTERFINALS -> "Knockout Stage • Quarterfinals"
            TournamentPhase.KNOCKOUT_SEMIFINALS -> "Knockout Stage • Semifinals"
            TournamentPhase.KNOCKOUT_FINAL -> "Knockout Stage • Grand Final"
            TournamentPhase.SEASON_COMPLETE -> "Tournament Dossier"
        }
        _uiState.update {
            it.copy(
                scoutingModal = ScoutingModalData(
                    opponent = profile,
                    wins = standing?.wins ?: 0,
                    losses = standing?.losses ?: 0,
                    stageTitle = stageTitle,
                    canStartMatch = allowStartMatch
                )
            )
        }
    }

    fun openPreMatchScouting() {
        val opp = getNextPlayerOpponent() ?: return
        openScoutingForArcher(opp.id, allowStartMatch = true)
    }

    fun dismissScoutingModal() {
        _uiState.update { it.copy(scoutingModal = null) }
    }

    fun getNextPlayerOpponent(): ArcherProfile? {
        val state = _uiState.value
        if (state.playerEliminated) return null
        return when (state.phase) {
            TournamentPhase.LEAGUE_STAGE -> {
                val playerFixture = state.fixtures.find {
                    it.roundNumber == state.currentLeagueRound &&
                        !it.completed &&
                        (it.homeId == ArcherRoster.PLAYER_ID || it.awayId == ArcherRoster.PLAYER_ID)
                } ?: return null
                val oppId = if (playerFixture.homeId == ArcherRoster.PLAYER_ID) {
                    playerFixture.awayId
                } else {
                    playerFixture.homeId
                }
                state.archersById[oppId]
            }
            TournamentPhase.KNOCKOUT_QUARTERFINALS -> {
                val m = state.quarterfinals.find {
                    !it.completed && (it.archerAId == ArcherRoster.PLAYER_ID || it.archerBId == ArcherRoster.PLAYER_ID)
                } ?: return null
                val oppId = if (m.archerAId == ArcherRoster.PLAYER_ID) m.archerBId else m.archerAId
                state.archersById[oppId]
            }
            TournamentPhase.KNOCKOUT_SEMIFINALS -> {
                val m = state.semifinals.find {
                    !it.completed && (it.archerAId == ArcherRoster.PLAYER_ID || it.archerBId == ArcherRoster.PLAYER_ID)
                } ?: return null
                val oppId = if (m.archerAId == ArcherRoster.PLAYER_ID) m.archerBId else m.archerAId
                state.archersById[oppId]
            }
            TournamentPhase.KNOCKOUT_FINAL -> {
                val m = state.finalMatch?.takeIf {
                    !it.completed && (it.archerAId == ArcherRoster.PLAYER_ID || it.archerBId == ArcherRoster.PLAYER_ID)
                } ?: return null
                val oppId = if (m.archerAId == ArcherRoster.PLAYER_ID) m.archerBId else m.archerAId
                state.archersById[oppId]
            }
            TournamentPhase.SEASON_COMPLETE -> null
        }
    }

    // --- Live Match Execution ---

    fun stepToTheLine() {
        val state = _uiState.value
        val opponent = getNextPlayerOpponent() ?: return
        val isKnockout = state.phase != TournamentPhase.LEAGUE_STAGE
        val totalSets = if (state.phase == TournamentPhase.KNOCKOUT_FINAL) 2 else 1
        val stageLabel = when (state.phase) {
            TournamentPhase.LEAGUE_STAGE -> "League R${state.currentLeagueRound}/9"
            TournamentPhase.KNOCKOUT_QUARTERFINALS -> "Quarterfinal"
            TournamentPhase.KNOCKOUT_SEMIFINALS -> "Semifinal"
            TournamentPhase.KNOCKOUT_FINAL -> "Grand Final"
            TournamentPhase.SEASON_COMPLETE -> "Exhibition"
        }
        val targetSpec = if (isKnockout) TargetSpec.KASUMI_36CM else TargetSpec.TOKUTEN_100CM
        val wind = KyudoPhysicsEngine.generateMatchWind(state.currentLeagueRound, isKnockout)

        _uiState.update {
            it.copy(
                scoutingModal = null,
                currentScreen = AppScreen.LIVE_MATCH,
                liveMatch = LiveMatchState(
                    isKnockout = isKnockout,
                    stageLabel = stageLabel,
                    opponent = opponent,
                    targetSpec = targetSpec,
                    wind = wind,
                    currentSet = 1,
                    totalSets = totalSets,
                    currentArrowInSet = 1
                )
            )
        }
    }

    /**
     * Called when the player releases an arrow from the Thumb Draw Pad in a live tournament match.
     */
    fun fireTournamentArrow(rawAimX: Float, rawAimY: Float) {
        val state = _uiState.value
        val match = state.liveMatch ?: return
        if (match.isMatchFinished) return

        val globalArrowIndex = if (match.isTieBreaker) {
            match.playerShotsAll.size + 1
        } else {
            (match.currentSet - 1) * 4 + match.currentArrowInSet
        }

        val playerShot = KyudoPhysicsEngine.evaluateShot(
            rawAimX = rawAimX,
            rawAimY = rawAimY,
            wind = match.wind,
            targetSpec = match.targetSpec,
            isPlayer = true,
            arrowNumber = globalArrowIndex,
            isTieBreaker = match.isTieBreaker
        )

        val aiShot = KyudoPhysicsEngine.generateAiShot(
            archer = match.opponent,
            wind = match.wind,
            targetSpec = match.targetSpec,
            isKnockoutOrIzume = match.isKnockout || match.isTieBreaker,
            arrowNumber = globalArrowIndex,
            isTieBreaker = match.isTieBreaker
        )

        val newPlayerShots = match.playerShotsAll + playerShot
        val newOpponentShots = match.opponentShotsAll + aiShot
        val newPinned = match.pinnedShotsOnTarget + playerShot + aiShot

        val newPlayerScore = match.playerScore + playerShot.points
        val newOpponentScore = match.opponentScore + aiShot.points
        val newPlayerMarkers = match.playerMarkers + if (match.isKnockout) {
            playerShot.tekichuSymbol
        } else {
            playerShot.points.toString()
        }
        val newOpponentMarkers = match.opponentMarkers + if (match.isKnockout) {
            aiShot.tekichuSymbol
        } else {
            aiShot.points.toString()
        }

        val shotBanner = if (match.isEnkinMode) {
            "You: ${playerShot.distanceMm.roundToInt()} mm • ${match.opponent.name.substringBefore(" ")}: ${aiShot.distanceMm.roundToInt()} mm"
        } else if (match.isKnockout) {
            "You: ${playerShot.ringName} • ${match.opponent.name.substringBefore(" ")}: ${aiShot.ringName}"
        } else {
            "You: ${playerShot.ringName} (${playerShot.distanceMm.roundToInt()} mm) • ${match.opponent.name.substringBefore(" ")}: ${aiShot.points} pts"
        }

        // Case 1: Tie-breaker shot (Enkin in League, or Izume/Enkin in Knockouts)
        if (match.isTieBreaker) {
            if (!match.isKnockout || match.isEnkinMode) {
                // Enkin: closest arrow to exact center in mm wins immediately
                val playerWins = playerShot.distanceMm <= aiShot.distanceMm
                val summary = "Enkin Sudden-Death: You ${playerShot.distanceMm.roundToInt()} mm vs ${match.opponent.name} ${aiShot.distanceMm.roundToInt()} mm"
                val finishedMatch = match.copy(
                    playerShotsAll = newPlayerShots,
                    opponentShotsAll = newOpponentShots,
                    pinnedShotsOnTarget = listOf(playerShot, aiShot),
                    playerScore = if (playerWins && match.isKnockout) newPlayerScore else match.playerScore,
                    opponentScore = if (!playerWins && match.isKnockout) newOpponentScore else match.opponentScore,
                    playerMarkers = newPlayerMarkers,
                    opponentMarkers = newOpponentMarkers,
                    lastShotBanner = shotBanner,
                    isMatchFinished = true,
                    playerWon = playerWins,
                    matchSummaryText = summary
                )
                _uiState.update { it.copy(liveMatch = finishedMatch) }
                recordCompletedMatch(finishedMatch, enkinPlayerMm = playerShot.distanceMm, enkinOppMm = aiShot.distanceMm)
                return
            } else {
                // Knockout Izume Round (Rounds 1..4)
                if (playerShot.isHit != aiShot.isHit) {
                    val playerWins = playerShot.isHit
                    val targetDesc = if (match.izumeRound >= 3) "24 cm Shrunk Izume" else "36 cm Izume"
                    val summary = "Decided in Izume Round ${match.izumeRound} ($targetDesc): ${playerShot.tekichuSymbol} vs ${aiShot.tekichuSymbol}"
                    val finishedMatch = match.copy(
                        playerShotsAll = newPlayerShots,
                        opponentShotsAll = newOpponentShots,
                        pinnedShotsOnTarget = listOf(playerShot, aiShot),
                        playerScore = newPlayerScore,
                        opponentScore = newOpponentScore,
                        playerMarkers = newPlayerMarkers,
                        opponentMarkers = newOpponentMarkers,
                        lastShotBanner = shotBanner,
                        isMatchFinished = true,
                        playerWon = playerWins,
                        matchSummaryText = summary
                    )
                    _uiState.update { it.copy(liveMatch = finishedMatch) }
                    recordCompletedMatch(finishedMatch, enkinPlayerMm = null, enkinOppMm = null)
                    return
                } else {
                    // Still tied after this Izume round! Advance to next Izume round.
                    val nextIzumeRound = match.izumeRound + 1
                    val shrinkNow = nextIzumeRound >= 3
                    val nextTarget = if (shrinkNow) TargetSpec.IZUME_24CM else TargetSpec.KASUMI_36CM
                    val nextEnkin = nextIzumeRound >= 5
                    val nextBanner = when {
                        nextEnkin -> "Still tied after Izume R4! Moving to Enkin (closest to center in mm wins)."
                        nextIzumeRound == 3 -> "Izume — Target Shrunk to 24 cm! 1-arrow sudden death continues."
                        else -> "Both archers ${if (playerShot.isHit) "HIT (○)" else "MISSED (×)"}! Next Izume sudden-death arrow."
                    }
                    _uiState.update {
                        it.copy(
                            liveMatch = match.copy(
                                targetSpec = nextTarget,
                                playerShotsAll = newPlayerShots,
                                opponentShotsAll = newOpponentShots,
                                pinnedShotsOnTarget = listOf(playerShot, aiShot),
                                playerScore = newPlayerScore,
                                opponentScore = newOpponentScore,
                                playerMarkers = newPlayerMarkers,
                                opponentMarkers = newOpponentMarkers,
                                izumeRound = nextIzumeRound,
                                showIzumeShrunkBanner = shrinkNow,
                                isEnkinMode = nextEnkin,
                                lastShotBanner = nextBanner
                            )
                        )
                    }
                    return
                }
            }
        }

        // Case 2: Regulation arrow (1..4 in current set)
        if (match.currentArrowInSet < 4) {
            _uiState.update {
                it.copy(
                    liveMatch = match.copy(
                        currentArrowInSet = match.currentArrowInSet + 1,
                        playerShotsAll = newPlayerShots,
                        opponentShotsAll = newOpponentShots,
                        pinnedShotsOnTarget = newPinned,
                        playerScore = newPlayerScore,
                        opponentScore = newOpponentScore,
                        playerMarkers = newPlayerMarkers,
                        opponentMarkers = newOpponentMarkers,
                        lastShotBanner = shotBanner
                    )
                )
            }
            return
        }

        // End of a 4-arrow set:
        if (match.currentSet < match.totalSets) {
            // Grand Final Set 1 finished -> Clear pinned arrows and shift wind for Set 2!
            val newWind = KyudoPhysicsEngine.generateMatchWind(2, isKnockout = true)
            _uiState.update {
                it.copy(
                    liveMatch = match.copy(
                        currentSet = match.currentSet + 1,
                        currentArrowInSet = 1,
                        wind = newWind,
                        playerShotsAll = newPlayerShots,
                        opponentShotsAll = newOpponentShots,
                        pinnedShotsOnTarget = emptyList(), // clear pinned arrows between sets
                        playerScore = newPlayerScore,
                        opponentScore = newOpponentScore,
                        playerMarkers = newPlayerMarkers,
                        opponentMarkers = newOpponentMarkers,
                        lastShotBanner = "Set 1 complete ($newPlayerScore–$newOpponentScore). Pinned arrows cleared & wind shifted for Set 2!"
                    )
                )
            }
            return
        }

        // End of all regulation sets: check winner or tie-breaker
        if (newPlayerScore != newOpponentScore) {
            val playerWins = newPlayerScore > newOpponentScore
            val summary = if (match.isKnockout) {
                "Final Tekichū Score: $newPlayerScore ○ – $newOpponentScore ○"
            } else {
                "Final Tokuten Points: $newPlayerScore pts – $newOpponentScore pts"
            }
            val finishedMatch = match.copy(
                playerShotsAll = newPlayerShots,
                opponentShotsAll = newOpponentShots,
                pinnedShotsOnTarget = newPinned,
                playerScore = newPlayerScore,
                opponentScore = newOpponentScore,
                playerMarkers = newPlayerMarkers,
                opponentMarkers = newOpponentMarkers,
                lastShotBanner = shotBanner,
                isMatchFinished = true,
                playerWon = playerWins,
                matchSummaryText = summary
            )
            _uiState.update { it.copy(liveMatch = finishedMatch) }
            recordCompletedMatch(finishedMatch, enkinPlayerMm = null, enkinOppMm = null)
        } else {
            // Tied after regulation!
            if (!match.isKnockout) {
                // Stage 1 League Tie-Breaker: Enkin (1 sudden-death arrow each, closest in mm wins)
                _uiState.update {
                    it.copy(
                        liveMatch = match.copy(
                            playerShotsAll = newPlayerShots,
                            opponentShotsAll = newOpponentShots,
                            pinnedShotsOnTarget = emptyList(),
                            playerScore = newPlayerScore,
                            opponentScore = newOpponentScore,
                            playerMarkers = newPlayerMarkers,
                            opponentMarkers = newOpponentMarkers,
                            isTieBreaker = true,
                            isEnkinMode = true,
                            lastShotBanner = "Tied at $newPlayerScore pts! Enkin Sudden-Death: 1 arrow each, closest to center (mm) wins."
                        )
                    )
                }
            } else {
                // Stage 2 Knockout Tie-Breaker: Izume Round 1 (standard 36cm target, radius 58)
                _uiState.update {
                    it.copy(
                        liveMatch = match.copy(
                            playerShotsAll = newPlayerShots,
                            opponentShotsAll = newOpponentShots,
                            pinnedShotsOnTarget = emptyList(),
                            playerScore = newPlayerScore,
                            opponentScore = newOpponentScore,
                            playerMarkers = newPlayerMarkers,
                            opponentMarkers = newOpponentMarkers,
                            isTieBreaker = true,
                            izumeRound = 1,
                            showIzumeShrunkBanner = false,
                            isEnkinMode = false,
                            lastShotBanner = "Tied at $newPlayerScore hits! Entering Izume Sudden-Death (Round 1 on 36 cm target)."
                        )
                    )
                }
            }
        }
    }

    private fun recordCompletedMatch(
        finishedMatch: LiveMatchState,
        enkinPlayerMm: Float?,
        enkinOppMm: Float?
    ) {
        val state = _uiState.value
        val archersMap = state.archersById

        if (!finishedMatch.isKnockout) {
            // Record Stage 1 League match + simulate the other 4 AI-vs-AI matches in currentLeagueRound
            val regPlayerShots = finishedMatch.playerShotsAll.take(4)
            val fourArrowScore = regPlayerShots.sumOf { it.points }
            val updatedBestScore = maxOf(state.bestFourArrowScore, fourArrowScore)

            val playerTens = regPlayerShots.count { it.points == 10 }
            val oppRegShots = finishedMatch.opponentShotsAll.take(4)
            val oppTens = oppRegShots.count { it.points == 10 }
            val playerTotalMm = finishedMatch.playerShotsAll.sumOf { it.distanceMm.toDouble() }.toFloat()
            val oppTotalMm = finishedMatch.opponentShotsAll.sumOf { it.distanceMm.toDouble() }.toFloat()

            val updatedFixtures = state.fixtures.map { fixture ->
                if (fixture.roundNumber != state.currentLeagueRound || fixture.completed) {
                    fixture
                } else if (fixture.homeId == ArcherRoster.PLAYER_ID || fixture.awayId == ArcherRoster.PLAYER_ID) {
                    val playerIsHome = fixture.homeId == ArcherRoster.PLAYER_ID
                    val winnerId = if (finishedMatch.playerWon) ArcherRoster.PLAYER_ID else finishedMatch.opponent.id
                    fixture.copy(
                        completed = true,
                        homePoints = if (playerIsHome) finishedMatch.playerScore else finishedMatch.opponentScore,
                        awayPoints = if (playerIsHome) finishedMatch.opponentScore else finishedMatch.playerScore,
                        homeTens = if (playerIsHome) playerTens else oppTens,
                        awayTens = if (playerIsHome) oppTens else playerTens,
                        homeTotalDistMm = if (playerIsHome) playerTotalMm else oppTotalMm,
                        awayTotalDistMm = if (playerIsHome) oppTotalMm else playerTotalMm,
                        homeArrowsCount = finishedMatch.playerShotsAll.size,
                        awayArrowsCount = finishedMatch.opponentShotsAll.size,
                        winnerId = winnerId,
                        decidedByEnkin = finishedMatch.isEnkinMode,
                        enkinHomeMm = if (playerIsHome) enkinPlayerMm else enkinOppMm,
                        enkinAwayMm = if (playerIsHome) enkinOppMm else enkinPlayerMm
                    )
                } else {
                    // Simulate AI-vs-AI match automatically
                    KyudoPhysicsEngine.simulateAiLeagueMatch(fixture, archersMap)
                }
            }

            val newStandings = KyudoPhysicsEngine.computeStandings(state.archers, updatedFixtures)
            val allNineRoundsDone = state.currentLeagueRound >= 9

            if (!allNineRoundsDone) {
                _uiState.update {
                    it.copy(
                        bestFourArrowScore = updatedBestScore,
                        currentLeagueRound = state.currentLeagueRound + 1,
                        fixtures = updatedFixtures,
                        standings = newStandings
                    )
                }
            } else {
                // Seed top 8 into Quarterfinals: #1 vs #8, #2 vs #7, #3 vs #6, #4 vs #5
                val qfMatches = createQuarterfinalBracket(newStandings)
                val playerRank = newStandings.find { it.archer.id == ArcherRoster.PLAYER_ID }?.rank ?: 10
                val eliminatedInLeague = playerRank > 8
                _uiState.update {
                    it.copy(
                        bestFourArrowScore = updatedBestScore,
                        phase = TournamentPhase.KNOCKOUT_QUARTERFINALS,
                        fixtures = updatedFixtures,
                        standings = newStandings,
                        quarterfinals = qfMatches,
                        playerEliminated = eliminatedInLeague
                    )
                }
            }
            persistCurrentState()
        } else {
            // Record Stage 2 Knockout match + simulate other AI matches in the current knockout round
            val playerWon = finishedMatch.playerWon
            val winnerId = if (playerWon) ArcherRoster.PLAYER_ID else finishedMatch.opponent.id
            val note = when {
                finishedMatch.isEnkinMode -> "Enkin (${(enkinPlayerMm ?: 0f).coerceAtMost(enkinOppMm ?: 999f).roundToInt()} mm)"
                finishedMatch.izumeRound >= 3 -> "Izume R${finishedMatch.izumeRound} (24cm)"
                finishedMatch.izumeRound >= 1 -> "Izume R${finishedMatch.izumeRound}"
                else -> "${finishedMatch.playerScore}–${finishedMatch.opponentScore}"
            }

            when (state.phase) {
                TournamentPhase.KNOCKOUT_QUARTERFINALS -> {
                    val updatedQf = state.quarterfinals.map { m ->
                        if (m.completed) {
                            m
                        } else if (m.archerAId == ArcherRoster.PLAYER_ID || m.archerBId == ArcherRoster.PLAYER_ID) {
                            val playerIsA = m.archerAId == ArcherRoster.PLAYER_ID
                            m.copy(
                                completed = true,
                                hitsA = if (playerIsA) finishedMatch.playerScore else finishedMatch.opponentScore,
                                hitsB = if (playerIsA) finishedMatch.opponentScore else finishedMatch.playerScore,
                                markersA = if (playerIsA) finishedMatch.playerMarkers else finishedMatch.opponentMarkers,
                                markersB = if (playerIsA) finishedMatch.opponentMarkers else finishedMatch.playerMarkers,
                                winnerId = winnerId,
                                izumeRoundsPlayed = finishedMatch.izumeRound,
                                shrunkTo24cm = finishedMatch.showIzumeShrunkBanner,
                                decidedByEnkin = finishedMatch.isEnkinMode,
                                summaryNote = note
                            )
                        } else {
                            KyudoPhysicsEngine.simulateAiKnockoutMatch(m, archersMap)
                        }
                    }
                    val sfMatches = createSemifinalBracket(updatedQf)
                    _uiState.update {
                        it.copy(
                            phase = TournamentPhase.KNOCKOUT_SEMIFINALS,
                            quarterfinals = updatedQf,
                            semifinals = sfMatches,
                            playerEliminated = !playerWon
                        )
                    }
                }

                TournamentPhase.KNOCKOUT_SEMIFINALS -> {
                    val updatedSf = state.semifinals.map { m ->
                        if (m.completed) {
                            m
                        } else if (m.archerAId == ArcherRoster.PLAYER_ID || m.archerBId == ArcherRoster.PLAYER_ID) {
                            val playerIsA = m.archerAId == ArcherRoster.PLAYER_ID
                            m.copy(
                                completed = true,
                                hitsA = if (playerIsA) finishedMatch.playerScore else finishedMatch.opponentScore,
                                hitsB = if (playerIsA) finishedMatch.opponentScore else finishedMatch.playerScore,
                                markersA = if (playerIsA) finishedMatch.playerMarkers else finishedMatch.opponentMarkers,
                                markersB = if (playerIsA) finishedMatch.opponentMarkers else finishedMatch.playerMarkers,
                                winnerId = winnerId,
                                izumeRoundsPlayed = finishedMatch.izumeRound,
                                shrunkTo24cm = finishedMatch.showIzumeShrunkBanner,
                                decidedByEnkin = finishedMatch.isEnkinMode,
                                summaryNote = note
                            )
                        } else {
                            KyudoPhysicsEngine.simulateAiKnockoutMatch(m, archersMap)
                        }
                    }
                    val finalMatch = createFinalBracket(updatedSf)
                    _uiState.update {
                        it.copy(
                            phase = TournamentPhase.KNOCKOUT_FINAL,
                            semifinals = updatedSf,
                            finalMatch = finalMatch,
                            playerEliminated = !playerWon
                        )
                    }
                }

                TournamentPhase.KNOCKOUT_FINAL -> {
                    val currentFinal = state.finalMatch ?: return
                    val playerIsA = currentFinal.archerAId == ArcherRoster.PLAYER_ID
                    val updatedFinal = currentFinal.copy(
                        completed = true,
                        hitsA = if (playerIsA) finishedMatch.playerScore else finishedMatch.opponentScore,
                        hitsB = if (playerIsA) finishedMatch.opponentScore else finishedMatch.playerScore,
                        markersA = if (playerIsA) finishedMatch.playerMarkers else finishedMatch.opponentMarkers,
                        markersB = if (playerIsA) finishedMatch.opponentMarkers else finishedMatch.playerMarkers,
                        winnerId = winnerId,
                        izumeRoundsPlayed = finishedMatch.izumeRound,
                        shrunkTo24cm = finishedMatch.showIzumeShrunkBanner,
                        decidedByEnkin = finishedMatch.isEnkinMode,
                        summaryNote = note
                    )
                    val newTitles = if (playerWon) state.careerChampionships + 1 else state.careerChampionships
                    _uiState.update {
                        it.copy(
                            phase = TournamentPhase.SEASON_COMPLETE,
                            finalMatch = updatedFinal,
                            championId = winnerId,
                            careerChampionships = newTitles,
                            playerEliminated = !playerWon
                        )
                    }
                }
                else -> {}
            }
            persistCurrentState()
        }
    }

    /**
     * When the player is eliminated (ranks 9-10 in League or defeated in QF/SF),
     * tapping "Simulate Remaining Bracket" simulates all remaining knockout rounds to crown the champion.
     */
    fun simulateRemainingBracket() {
        val state = _uiState.value
        val archersMap = state.archersById

        var qf = state.quarterfinals
        if (qf.isEmpty() && state.standings.size >= 8) {
            qf = createQuarterfinalBracket(state.standings)
        }
        val completedQf = qf.map { if (it.completed) it else KyudoPhysicsEngine.simulateAiKnockoutMatch(it, archersMap) }

        var sf = state.semifinals
        if (sf.isEmpty()) {
            sf = createSemifinalBracket(completedQf)
        }
        val completedSf = sf.map { if (it.completed) it else KyudoPhysicsEngine.simulateAiKnockoutMatch(it, archersMap) }

        val finalInit = state.finalMatch ?: createFinalBracket(completedSf)
        val completedFinal = if (finalInit.completed) {
            finalInit
        } else {
            KyudoPhysicsEngine.simulateAiKnockoutMatch(finalInit, archersMap)
        }

        _uiState.update {
            it.copy(
                phase = TournamentPhase.SEASON_COMPLETE,
                quarterfinals = completedQf,
                semifinals = completedSf,
                finalMatch = completedFinal,
                championId = completedFinal.winnerId
            )
        }
        persistCurrentState()
    }

    private fun createQuarterfinalBracket(standings: List<StandingsEntry>): List<KnockoutMatch> {
        val top8 = standings.take(8)
        if (top8.size < 8) return emptyList()
        // Seed top 8: #1 vs #8, #4 vs #5, #2 vs #7, #3 vs #6
        val pairings = listOf(
            Triple("qf_1", 1 to top8[0].archer.id, 8 to top8[7].archer.id),
            Triple("qf_2", 4 to top8[3].archer.id, 5 to top8[4].archer.id),
            Triple("qf_3", 2 to top8[1].archer.id, 7 to top8[6].archer.id),
            Triple("qf_4", 3 to top8[2].archer.id, 6 to top8[5].archer.id)
        )
        return pairings.map { (id, a, b) ->
            KnockoutMatch(
                matchId = id,
                roundType = KnockoutRoundType.QUARTERFINAL,
                seedA = a.first,
                seedB = b.first,
                archerAId = a.second,
                archerBId = b.second
            )
        }
    }

    private fun createSemifinalBracket(completedQf: List<KnockoutMatch>): List<KnockoutMatch> {
        if (completedQf.size < 4) return emptyList()
        val qf1 = completedQf[0]
        val qf2 = completedQf[1]
        val qf3 = completedQf[2]
        val qf4 = completedQf[3]

        val winner1Id = qf1.winnerId ?: qf1.archerAId
        val seed1 = if (winner1Id == qf1.archerAId) qf1.seedA else qf1.seedB
        val winner2Id = qf2.winnerId ?: qf2.archerAId
        val seed2 = if (winner2Id == qf2.archerAId) qf2.seedA else qf2.seedB

        val winner3Id = qf3.winnerId ?: qf3.archerAId
        val seed3 = if (winner3Id == qf3.archerAId) qf3.seedA else qf3.seedB
        val winner4Id = qf4.winnerId ?: qf4.archerAId
        val seed4 = if (winner4Id == qf4.archerAId) qf4.seedA else qf4.seedB

        return listOf(
            KnockoutMatch(
                matchId = "sf_1",
                roundType = KnockoutRoundType.SEMIFINAL,
                seedA = seed1,
                seedB = seed2,
                archerAId = winner1Id,
                archerBId = winner2Id
            ),
            KnockoutMatch(
                matchId = "sf_2",
                roundType = KnockoutRoundType.SEMIFINAL,
                seedA = seed3,
                seedB = seed4,
                archerAId = winner3Id,
                archerBId = winner4Id
            )
        )
    }

    private fun createFinalBracket(completedSf: List<KnockoutMatch>): KnockoutMatch {
        val sf1 = completedSf[0]
        val sf2 = completedSf[1]
        val w1 = sf1.winnerId ?: sf1.archerAId
        val s1 = if (w1 == sf1.archerAId) sf1.seedA else sf1.seedB
        val w2 = sf2.winnerId ?: sf2.archerAId
        val s2 = if (w2 == sf2.archerAId) sf2.seedA else sf2.seedB

        return KnockoutMatch(
            matchId = "final_1",
            roundType = KnockoutRoundType.FINAL,
            seedA = s1,
            seedB = s2,
            archerAId = w1,
            archerBId = w2
        )
    }

    private fun computeIsPlayerEliminated(
        phase: TournamentPhase,
        standings: List<StandingsEntry>,
        qf: List<KnockoutMatch>,
        sf: List<KnockoutMatch>,
        finalMatch: KnockoutMatch?
    ): Boolean {
        val pid = ArcherRoster.PLAYER_ID
        return when (phase) {
            TournamentPhase.LEAGUE_STAGE -> false
            TournamentPhase.KNOCKOUT_QUARTERFINALS -> {
                val rank = standings.find { it.archer.id == pid }?.rank ?: 1
                rank > 8
            }
            TournamentPhase.KNOCKOUT_SEMIFINALS -> {
                sf.none { it.archerAId == pid || it.archerBId == pid }
            }
            TournamentPhase.KNOCKOUT_FINAL -> {
                finalMatch != null && finalMatch.archerAId != pid && finalMatch.archerBId != pid
            }
            TournamentPhase.SEASON_COMPLETE -> {
                finalMatch?.winnerId != pid
            }
        }
    }

    // --- Offline Dojo Practice Mode (isolated from Career Tournament stats) ---

    fun enterPracticeDojo() {
        val settings = _uiState.value.practiceSettings
        val initialWind = KyudoPhysicsEngine.generatePracticeWind(
            speedMps = settings.windSpeedMps,
            mode = settings.windDirectionMode
        )
        _uiState.update {
            it.copy(
                currentScreen = AppScreen.PRACTICE_DOJO,
                practiceWind = initialWind
            )
        }
    }

    fun updatePracticeTarget(targetSpec: TargetSpec) {
        _uiState.update {
            it.copy(
                practiceSettings = it.practiceSettings.copy(targetSpec = targetSpec),
                practicePinnedShots = emptyList(),
                practiceLastShot = null
            )
        }
    }

    fun updatePracticeWindSpeed(speedMps: Float) {
        val stepped = ((speedMps * 2f).roundToInt() / 2f).coerceIn(0f, 10f)
        _uiState.update { state ->
            val newWind = KyudoPhysicsEngine.generatePracticeWind(
                speedMps = stepped,
                mode = state.practiceSettings.windDirectionMode
            )
            state.copy(
                practiceSettings = state.practiceSettings.copy(windSpeedMps = stepped),
                practiceWind = newWind
            )
        }
    }

    fun updatePracticeWindDirection(mode: PracticeWindDirectionMode) {
        _uiState.update { state ->
            val newWind = KyudoPhysicsEngine.generatePracticeWind(
                speedMps = state.practiceSettings.windSpeedMps,
                mode = mode
            )
            state.copy(
                practiceSettings = state.practiceSettings.copy(windDirectionMode = mode),
                practiceWind = newWind
            )
        }
    }

    fun togglePracticeWindDriftIndicator(enabled: Boolean) {
        _uiState.update {
            it.copy(practiceSettings = it.practiceSettings.copy(showWindDriftIndicator = enabled))
        }
    }

    fun togglePracticePanelExpanded() {
        _uiState.update {
            it.copy(practiceSettings = it.practiceSettings.copy(panelExpanded = !it.practiceSettings.panelExpanded))
        }
    }

    fun clearPracticeArrows() {
        _uiState.update { it.copy(practicePinnedShots = emptyList(), practiceLastShot = null) }
    }

    fun resetPracticeStats() {
        _uiState.update {
            it.copy(
                practiceStats = PracticeSessionStats(),
                practicePinnedShots = emptyList(),
                practiceLastShot = null
            )
        }
    }

    fun firePracticeArrow(rawAimX: Float, rawAimY: Float) {
        val state = _uiState.value
        val settings = state.practiceSettings
        // Auto-clear after 4 arrows so the 5th shot starts a fresh 4-arrow quiver
        val basePinned = if (state.practicePinnedShots.size >= 4) {
            emptyList()
        } else {
            state.practicePinnedShots
        }

        val shot = KyudoPhysicsEngine.evaluateShot(
            rawAimX = rawAimX,
            rawAimY = rawAimY,
            wind = state.practiceWind,
            targetSpec = settings.targetSpec,
            isPlayer = true,
            arrowNumber = basePinned.size + 1
        )

        val oldStats = state.practiceStats
        val newTotalShots = oldStats.totalShots + 1
        val newTotalHits = oldStats.totalHits + if (shot.isHit) 1 else 0
        val newTotalPts = oldStats.totalPoints + shot.points
        val newTotalDist = oldStats.totalDistanceMm + shot.distanceMm
        val newStreak = if (shot.isHit) oldStats.currentHitStreak + 1 else 0
        val newBestStreak = maxOf(oldStats.bestHitStreak, newStreak)

        val nextWind = if (settings.windDirectionMode == PracticeWindDirectionMode.RANDOM_EACH_SHOT) {
            KyudoPhysicsEngine.generatePracticeWind(settings.windSpeedMps, settings.windDirectionMode)
        } else {
            state.practiceWind
        }

        _uiState.update {
            it.copy(
                practicePinnedShots = basePinned + shot,
                practiceLastShot = shot,
                practiceWind = nextWind,
                practiceStats = PracticeSessionStats(
                    totalShots = newTotalShots,
                    totalHits = newTotalHits,
                    totalPoints = newTotalPts,
                    totalDistanceMm = newTotalDist,
                    currentHitStreak = newStreak,
                    bestHitStreak = newBestStreak
                )
            )
        }
    }

    // --- GitHub Releases Auto-Updater ---

    private fun checkForUpdatesSilently() {
        viewModelScope.launch {
            val update = GithubAutoUpdater.checkForUpdate(BuildConfig.VERSION_CODE)
            if (update != null) {
                _uiState.update {
                    it.copy(
                        updateDialogState = UpdateDialogState(releaseUpdate = update)
                    )
                }
            }
        }
    }

    fun checkForUpdatesManual() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    updateDialogState = UpdateDialogState(
                        isChecking = true,
                        statusMessage = "Checking GitHub Releases..."
                    )
                )
            }
            val update = GithubAutoUpdater.checkForUpdate(BuildConfig.VERSION_CODE)
            if (update != null) {
                _uiState.update {
                    it.copy(
                        updateDialogState = UpdateDialogState(releaseUpdate = update)
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        updateDialogState = UpdateDialogState(
                            isChecking = false,
                            statusMessage = "You are running the latest version (v${BuildConfig.VERSION_NAME})."
                        )
                    )
                }
            }
        }
    }

    fun dismissUpdateDialog() {
        _uiState.update { it.copy(updateDialogState = UpdateDialogState()) }
    }

    fun startUpdateDownloadAndInstall(context: Context) {
        val release = _uiState.value.updateDialogState.releaseUpdate ?: return
        val existingFile = _uiState.value.updateDialogState.downloadedFile
        if (existingFile != null && existingFile.exists()) {
            val launched = GithubAutoUpdater.installDownloadedApk(context, existingFile)
            if (!launched) {
                _uiState.update {
                    it.copy(
                        updateDialogState = it.updateDialogState.copy(
                            statusMessage = "Grant 'Install unknown apps' permission, then tap Install Now again."
                        )
                    )
                }
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    updateDialogState = it.updateDialogState.copy(
                        isDownloading = true,
                        downloadProgress = 0.02f,
                        statusMessage = "Downloading kyudo_update.apk..."
                    )
                )
            }
            val apkFile = GithubAutoUpdater.downloadApkToCache(
                context = context,
                downloadUrl = release.apkDownloadUrl,
                onProgress = { progress ->
                    _uiState.update { state ->
                        state.copy(
                            updateDialogState = state.updateDialogState.copy(
                                downloadProgress = progress
                            )
                        )
                    }
                }
            )
            if (apkFile != null && apkFile.exists()) {
                _uiState.update {
                    it.copy(
                        updateDialogState = it.updateDialogState.copy(
                            isDownloading = false,
                            downloadProgress = 1f,
                            downloadedFile = apkFile,
                            statusMessage = "Download complete. Launching installer..."
                        )
                    )
                }
                val launched = GithubAutoUpdater.installDownloadedApk(context, apkFile)
                if (!launched) {
                    _uiState.update {
                        it.copy(
                            updateDialogState = it.updateDialogState.copy(
                                statusMessage = "Enable 'Install unknown apps' in Android Settings, then tap Update Now again."
                            )
                        )
                    }
                }
            } else {
                _uiState.update {
                    it.copy(
                        updateDialogState = it.updateDialogState.copy(
                            isDownloading = false,
                            statusMessage = "Download failed. Please check your connection and try again."
                        )
                    )
                }
            }
        }
    }
}
