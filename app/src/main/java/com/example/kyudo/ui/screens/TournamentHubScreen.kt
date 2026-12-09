package com.example.kyudo.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.kyudo.model.ArcherProfile
import com.example.kyudo.model.ArcherRoster
import com.example.kyudo.model.KnockoutMatch
import com.example.kyudo.model.StandingsEntry
import com.example.kyudo.model.TournamentPhase
import com.example.kyudo.viewmodel.KyudoUiState
import com.example.ui.theme.BambooGreen
import com.example.ui.theme.CedarWood
import com.example.ui.theme.CedarWoodDark
import com.example.ui.theme.SumiCharcoal
import com.example.ui.theme.SumiInk
import com.example.ui.theme.VermilionRed
import com.example.ui.theme.VermilionSoft
import com.example.ui.theme.WashiCream
import com.example.ui.theme.WashiPaperCard
import com.example.ui.theme.ZanshinGold
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TournamentHubScreen(
    uiState: KyudoUiState,
    nextOpponent: ArcherProfile?,
    onBackToTitle: () -> Unit,
    onOpenPreMatchScouting: () -> Unit,
    onStepToTheLine: () -> Unit,
    onInspectArcher: (String) -> Unit,
    onSimulateRemainingBracket: () -> Unit,
    onStartNextSeason: () -> Unit,
    onOpenRules: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBackToTitle)

    var selectedTab by remember {
        mutableIntStateOf(
            if (uiState.phase == TournamentPhase.LEAGUE_STAGE) 0 else 2
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        // Top Header Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBackToTitle,
                    modifier = Modifier.testTag("hub_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to Title Screen",
                        tint = SumiInk
                    )
                }
                Column {
                    Text(
                        text = "Season ${uiState.seasonNumber} • Kyūdō Grand Tournament",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = SumiInk
                    )
                    Text(
                        text = phaseSubtitle(uiState),
                        style = MaterialTheme.typography.labelMedium,
                        color = VermilionRed,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            IconButton(
                onClick = onOpenRules,
                modifier = Modifier.testTag("hub_rules_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = "Rules & Scoring",
                    tint = CedarWoodDark
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Next Match / Elimination / Champion Banner Card
        TournamentActionHeaderCard(
            uiState = uiState,
            nextOpponent = nextOpponent,
            onOpenPreMatchScouting = onOpenPreMatchScouting,
            onStepToTheLine = onStepToTheLine,
            onSimulateRemainingBracket = onSimulateRemainingBracket,
            onStartNextSeason = onStartNextSeason
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Tab Navigation: League Standings | Knockout Bracket | Round Results
        SecondaryTabRow(
            selectedTabIndex = selectedTab,
            containerColor = WashiPaperCard,
            contentColor = SumiInk,
            modifier = Modifier.clip(RoundedCornerShape(12.dp))
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                modifier = Modifier.testTag("tab_standings"),
                text = {
                    Text(
                        "League Table",
                        fontWeight = if (selectedTab == 0) FontWeight.ExtraBold else FontWeight.Medium
                    )
                }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                modifier = Modifier.testTag("tab_fixtures"),
                text = {
                    Text(
                        "Round Log",
                        fontWeight = if (selectedTab == 1) FontWeight.ExtraBold else FontWeight.Medium
                    )
                }
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                modifier = Modifier.testTag("tab_bracket"),
                text = {
                    Text(
                        "Top 8 Bracket",
                        fontWeight = if (selectedTab == 2) FontWeight.ExtraBold else FontWeight.Medium
                    )
                }
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Box(modifier = Modifier.weight(1f)) {
            when (selectedTab) {
                0 -> LiveLeagueTableTab(
                    standings = uiState.standings,
                    onInspectArcher = onInspectArcher
                )
                1 -> RoundRobinFixturesTab(
                    uiState = uiState,
                    onInspectArcher = onInspectArcher
                )
                2 -> KnockoutBracketTab(
                    uiState = uiState,
                    onInspectArcher = onInspectArcher
                )
            }
        }
    }
}

private fun phaseSubtitle(uiState: KyudoUiState): String = when (uiState.phase) {
    TournamentPhase.LEAGUE_STAGE -> "Stage 1: Round ${uiState.currentLeagueRound} of 9 • 100 cm Tokuten League"
    TournamentPhase.KNOCKOUT_QUARTERFINALS -> "Stage 2: Quarterfinals • 36 cm Tekichū Hit/Miss"
    TournamentPhase.KNOCKOUT_SEMIFINALS -> "Stage 2: Semifinals • 36 cm Tekichū Hit/Miss"
    TournamentPhase.KNOCKOUT_FINAL -> "Stage 2: Grand Final (Two 4-Arrow Sets) • Tekichū"
    TournamentPhase.SEASON_COMPLETE -> "Season ${uiState.seasonNumber} Concluded"
}

@Composable
private fun TournamentActionHeaderCard(
    uiState: KyudoUiState,
    nextOpponent: ArcherProfile?,
    onOpenPreMatchScouting: () -> Unit,
    onStepToTheLine: () -> Unit,
    onSimulateRemainingBracket: () -> Unit,
    onStartNextSeason: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = WashiPaperCard,
        border = BorderStroke(1.5.dp, CedarWood)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            when {
                uiState.phase == TournamentPhase.SEASON_COMPLETE -> {
                    val champ = uiState.championId?.let { uiState.archersById[it] }
                    val playerIsChamp = champ?.id == ArcherRoster.PLAYER_ID
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = "Season Champion",
                            tint = ZanshinGold,
                            modifier = Modifier.size(32.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (playerIsChamp) {
                                    "GRAND CHAMPION — ${champ?.name}!"
                                } else {
                                    "Season Champion: ${champ?.name ?: "Unknown"}"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (playerIsChamp) VermilionRed else SumiInk
                            )
                            Text(
                                text = "${champ?.rank ?: ""} • ${champ?.dojo ?: ""}",
                                style = MaterialTheme.typography.labelMedium,
                                color = CedarWoodDark
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = onStartNextSeason,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("start_next_season_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = VermilionRed,
                            contentColor = WashiCream
                        )
                    ) {
                        Text("Start Season ${uiState.seasonNumber + 1}", fontWeight = FontWeight.Bold)
                    }
                }

                uiState.playerEliminated -> {
                    Text(
                        text = "Eliminated from Title Contention",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = VermilionRed
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Your tournament run has ended for Season ${uiState.seasonNumber}. Simulate the remaining bracket matches to crown the Grand Champion.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SumiCharcoal
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = onSimulateRemainingBracket,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("simulate_remaining_bracket_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = VermilionRed,
                            contentColor = WashiCream
                        )
                    ) {
                        Icon(Icons.Default.FastForward, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.btn_simulate_remaining),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                nextOpponent != null -> {
                    val oppStanding = uiState.standings.find { it.archer.id == nextOpponent.id }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "NEXT OPPONENT",
                                style = MaterialTheme.typography.labelSmall,
                                color = CedarWoodDark,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = nextOpponent.name,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = SumiInk
                            )
                            Text(
                                text = "“${nextOpponent.epithet}” • ${nextOpponent.rank}",
                                style = MaterialTheme.typography.labelMedium,
                                fontStyle = FontStyle.Italic,
                                color = VermilionRed
                            )
                            Text(
                                text = "${nextOpponent.dojo} (${oppStanding?.wins ?: 0}W–${oppStanding?.losses ?: 0}L)",
                                style = MaterialTheme.typography.labelSmall,
                                color = SumiCharcoal
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onOpenPreMatchScouting,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("scout_rival_button"),
                            border = BorderStroke(1.5.dp, CedarWood)
                        ) {
                            Icon(
                                Icons.Default.Visibility,
                                contentDescription = null,
                                tint = CedarWoodDark,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Scout Card", color = SumiInk, fontWeight = FontWeight.SemiBold)
                        }

                        Button(
                            onClick = onStepToTheLine,
                            modifier = Modifier
                                .weight(1.2f)
                                .testTag("hub_step_to_line_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = VermilionRed,
                                contentColor = WashiCream
                            )
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.btn_step_to_line),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Live League Table: Rank, Archer, W-L, Total Pts, 10s, with a qualification cutoff divider below Rank 8.
 */
@Composable
private fun LiveLeagueTableTab(
    standings: List<StandingsEntry>,
    onInspectArcher: (String) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        shape = RoundedCornerShape(14.dp),
        color = WashiPaperCard,
        border = BorderStroke(1.dp, CedarWood.copy(alpha = 0.6f))
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Table Header Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CedarWood.copy(alpha = 0.18f))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "#",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.width(24.dp)
                )
                Text(
                    text = "Archer / Dojo",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "W-L",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(42.dp)
                )
                Text(
                    text = "Pts",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.End,
                    modifier = Modifier.width(38.dp)
                )
                Text(
                    text = "10s",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.End,
                    modifier = Modifier.width(30.dp)
                )
                Text(
                    text = "Avg",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.End,
                    modifier = Modifier.width(46.dp)
                )
            }

            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(standings, key = { it.archer.id }) { row ->
                    val isPlayer = row.archer.isPlayer
                    val rowBg = when {
                        isPlayer -> VermilionSoft.copy(alpha = 0.65f)
                        !row.qualified -> SumiInk.copy(alpha = 0.05f)
                        else -> WashiCream.copy(alpha = 0.5f)
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(rowBg)
                            .clickable { onInspectArcher(row.archer.id) }
                            .padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Rank badge
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(
                                    if (row.qualified) CedarWood else SumiCharcoal.copy(alpha = 0.45f)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${row.rank}",
                                style = MaterialTheme.typography.labelSmall,
                                color = WashiCream,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = row.archer.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isPlayer) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    color = if (isPlayer) VermilionRed else SumiInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (isPlayer) {
                                    Text(
                                        text = " (YOU)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = VermilionRed,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Text(
                                text = "${row.archer.rank} • ${row.archer.dojo}",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                color = CedarWoodDark,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Text(
                            text = "${row.wins}-${row.losses}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = SumiInk,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.width(42.dp)
                        )
                        Text(
                            text = "${row.totalPoints}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = VermilionRed,
                            textAlign = TextAlign.End,
                            modifier = Modifier.width(38.dp)
                        )
                        Text(
                            text = "${row.totalTens}",
                            style = MaterialTheme.typography.labelMedium,
                            color = SumiCharcoal,
                            textAlign = TextAlign.End,
                            modifier = Modifier.width(30.dp)
                        )
                        Text(
                            text = if (row.matchesPlayed == 0) "—" else "${row.avgDistanceMm.roundToInt()}mm",
                            style = MaterialTheme.typography.labelSmall,
                            color = CedarWoodDark,
                            textAlign = TextAlign.End,
                            modifier = Modifier.width(46.dp)
                        )
                    }

                    // Qualification Cutoff Divider strictly below Rank 8
                    if (row.rank == 8) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(VermilionRed)
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "▲ TOP 8 QUALIFY FOR TEKICHŪ KNOCKOUTS",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = WashiCream,
                                fontSize = 10.sp
                            )
                            Text(
                                text = "RANKS 9–10 ELIMINATED ▼",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = WashiCream,
                                fontSize = 10.sp
                            )
                        }
                    } else {
                        HorizontalDivider(color = CedarWood.copy(alpha = 0.2f))
                    }
                }
            }
        }
    }
}

@Composable
private fun RoundRobinFixturesTab(
    uiState: KyudoUiState,
    onInspectArcher: (String) -> Unit
) {
    val rounds = (1..9).toList()
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(rounds) { roundNum ->
            val roundFixtures = uiState.fixtures.filter { it.roundNumber == roundNum }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = WashiPaperCard,
                border = BorderStroke(
                    width = if (roundNum == uiState.currentLeagueRound) 1.5.dp else 1.dp,
                    color = if (roundNum == uiState.currentLeagueRound) VermilionRed else CedarWood.copy(alpha = 0.5f)
                )
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Round $roundNum of 9",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (roundNum == uiState.currentLeagueRound) VermilionRed else SumiInk
                        )
                        val allDone = roundFixtures.all { it.completed }
                        Text(
                            text = if (allDone) "Completed" else if (roundNum == uiState.currentLeagueRound) "Current Round" else "Upcoming",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (allDone) BambooGreen else CedarWoodDark
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))

                    roundFixtures.forEach { f ->
                        val home = uiState.archersById[f.homeId]
                        val away = uiState.archersById[f.awayId]
                        val involvesPlayer = f.homeId == ArcherRoster.PLAYER_ID || f.awayId == ArcherRoster.PLAYER_ID
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = home?.name ?: f.homeId,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = if (f.winnerId == f.homeId || involvesPlayer) FontWeight.Bold else FontWeight.Normal,
                                color = if (f.homeId == ArcherRoster.PLAYER_ID) VermilionRed else SumiInk,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { home?.let { onInspectArcher(it.id) } }
                            )
                            Surface(
                                color = if (f.completed) SumiInk else CedarWood.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                val scoreLabel = if (!f.completed) {
                                    "vs"
                                } else if (f.decidedByEnkin) {
                                    "${f.homePoints}–${f.awayPoints} (Enkin)"
                                } else {
                                    "${f.homePoints} – ${f.awayPoints}"
                                }
                                Text(
                                    text = scoreLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (f.completed) WashiCream else SumiInk,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                            Text(
                                text = away?.name ?: f.awayId,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = if (f.winnerId == f.awayId || involvesPlayer) FontWeight.Bold else FontWeight.Normal,
                                color = if (f.awayId == ArcherRoster.PLAYER_ID) VermilionRed else SumiInk,
                                textAlign = TextAlign.End,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { away?.let { onInspectArcher(it.id) } }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KnockoutBracketTab(
    uiState: KyudoUiState,
    onInspectArcher: (String) -> Unit
) {
    if (uiState.quarterfinals.isEmpty()) {
        // Show projected top-8 bracket seeding before Stage 1 ends
        val projected = uiState.standings.take(8)
        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = RoundedCornerShape(14.dp),
            color = WashiPaperCard,
            border = BorderStroke(1.dp, CedarWood.copy(alpha = 0.6f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Projected Stage 2 Knockout Bracket (Top 8 Seeds)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = SumiInk
                )
                Text(
                    text = "Complete all 9 rounds of the Round-Robin League to lock in official Quarterfinal seeds. Stage 2 uses the 36 cm concentric Kasumi-mato with Tekichū Hit (○) / Miss (×) scoring and shrinking 24 cm Izume sudden-death.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SumiCharcoal
                )

                if (projected.size >= 8) {
                    val projectedPairs = listOf(
                        "QF 1" to (projected[0] to projected[7]),
                        "QF 2" to (projected[3] to projected[4]),
                        "QF 3" to (projected[1] to projected[6]),
                        "QF 4" to (projected[2] to projected[5])
                    )
                    projectedPairs.forEach { (label, pair) ->
                        Surface(
                            color = WashiCream,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, CedarWood.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "$label: #${pair.first.rank} ${pair.first.archer.name}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = SumiInk
                                )
                                Text("vs", style = MaterialTheme.typography.labelSmall, color = VermilionRed)
                                Text(
                                    text = "#${pair.second.rank} ${pair.second.archer.name}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = SumiInk
                                )
                            }
                        }
                    }
                }
            }
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Grand Final Section
        uiState.finalMatch?.let { finalMatch ->
            BracketSectionHeader("GRAND FINAL • 8 ARROWS (TWO 4-ARROW SETS)")
            KnockoutMatchCard(
                match = finalMatch,
                archersById = uiState.archersById,
                onInspectArcher = onInspectArcher
            )
        }

        // Semifinals Section
        if (uiState.semifinals.isNotEmpty()) {
            BracketSectionHeader("SEMIFINALS • 4 ARROWS TEKICHŪ (36 CM)")
            uiState.semifinals.forEach { m ->
                KnockoutMatchCard(
                    match = m,
                    archersById = uiState.archersById,
                    onInspectArcher = onInspectArcher
                )
            }
        }

        // Quarterfinals Section
        BracketSectionHeader("QUARTERFINALS • 4 ARROWS TEKICHŪ (36 CM)")
        uiState.quarterfinals.forEach { m ->
            KnockoutMatchCard(
                match = m,
                archersById = uiState.archersById,
                onInspectArcher = onInspectArcher
            )
        }
    }
}

@Composable
private fun BracketSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.ExtraBold,
        color = VermilionRed,
        modifier = Modifier.padding(top = 4.dp)
    )
}

@Composable
private fun KnockoutMatchCard(
    match: KnockoutMatch,
    archersById: Map<String, ArcherProfile>,
    onInspectArcher: (String) -> Unit
) {
    val archerA = archersById[match.archerAId]
    val archerB = archersById[match.archerBId]

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = WashiPaperCard,
        border = BorderStroke(1.dp, CedarWood.copy(alpha = 0.65f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${match.roundType.title} (#${match.seedA} vs #${match.seedB})",
                    style = MaterialTheme.typography.labelSmall,
                    color = CedarWoodDark,
                    fontWeight = FontWeight.Bold
                )
                if (match.completed && match.summaryNote.isNotBlank()) {
                    Surface(
                        color = if (match.shrunkTo24cm) VermilionRed else SumiInk,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = match.summaryNote,
                            style = MaterialTheme.typography.labelSmall,
                            color = WashiCream,
                            fontSize = 10.sp,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            KnockoutArcherRow(
                seed = match.seedA,
                archer = archerA,
                markers = match.markersA,
                hits = match.hitsA,
                isWinner = match.completed && match.winnerId == match.archerAId,
                completed = match.completed,
                onClick = { archerA?.let { onInspectArcher(it.id) } }
            )

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 4.dp),
                color = CedarWood.copy(alpha = 0.25f)
            )

            KnockoutArcherRow(
                seed = match.seedB,
                archer = archerB,
                markers = match.markersB,
                hits = match.hitsB,
                isWinner = match.completed && match.winnerId == match.archerBId,
                completed = match.completed,
                onClick = { archerB?.let { onInspectArcher(it.id) } }
            )
        }
    }
}

@Composable
private fun KnockoutArcherRow(
    seed: Int,
    archer: ArcherProfile?,
    markers: List<String>,
    hits: Int,
    isWinner: Boolean,
    completed: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = "#$seed",
                style = MaterialTheme.typography.labelSmall,
                color = CedarWoodDark,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.width(24.dp)
            )
            Text(
                text = archer?.name ?: "TBD",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isWinner || archer?.isPlayer == true) FontWeight.ExtraBold else FontWeight.Medium,
                color = if (archer?.isPlayer == true) VermilionRed else SumiInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (completed || markers.isNotEmpty()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = markers.joinToString(" "),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = SumiCharcoal
                )
                Surface(
                    color = if (isWinner) VermilionRed else CedarWood.copy(alpha = 0.25f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = "$hits ○",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isWinner) WashiCream else SumiInk,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}
