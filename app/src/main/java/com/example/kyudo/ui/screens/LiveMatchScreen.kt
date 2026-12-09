package com.example.kyudo.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kyudo.ui.components.AzuchiTargetCanvas
import com.example.kyudo.ui.components.DirectionalWindGauge
import com.example.kyudo.ui.components.ThumbDrawPad
import com.example.kyudo.ui.components.rememberBowDrawController
import com.example.kyudo.viewmodel.LiveMatchState
import com.example.ui.theme.BambooGreen
import com.example.ui.theme.CedarWood
import com.example.ui.theme.CedarWoodDark
import com.example.ui.theme.SumiCharcoal
import com.example.ui.theme.SumiInk
import com.example.ui.theme.TokutenBlue
import com.example.ui.theme.VermilionRed
import com.example.ui.theme.WashiCream
import com.example.ui.theme.WashiPaperCard

@Composable
fun LiveMatchScreen(
    playerName: String,
    matchState: LiveMatchState,
    onFireArrow: (rawAimX: Float, rawAimY: Float) -> Unit,
    onReturnToHub: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onReturnToHub)

    val (drawState, touchModifier) = rememberBowDrawController(
        enabled = !matchState.isMatchFinished,
        wind = matchState.wind,
        onShotLanded = onFireArrow
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // 1. Compact HUD Bar (Top ~15% of screen):
        // Player vs. Opponent names, current stage label, arrow counter (1/4 or Set 1/2),
        // live score, and directional wind gauge (arrow icon + m/s value).
        MatchHudBar(
            playerName = playerName,
            matchState = matchState,
            modifier = Modifier.weight(0.15f)
        )

        // 2. Compose Canvas (Middle 55% of screen):
        // Dark earthen sandbank (azuchi) displaying centered archery target, live aiming reticle,
        // smooth arrow flight animation, and pinned arrows that stay visible until the set ends.
        AzuchiTargetCanvas(
            targetSpec = matchState.targetSpec,
            pinnedShots = matchState.pinnedShotsOnTarget,
            drawState = drawState,
            wind = matchState.wind,
            showWindDriftIndicator = false,
            showIzumeShrunkBanner = matchState.showIzumeShrunkBanner,
            bannerText = matchState.lastShotBanner,
            modifier = Modifier.weight(0.55f)
        )

        // 3. Dedicated Thumb Draw Pad (Bottom 30% of screen):
        // Clearly outlined touch zone labeled "HOLD & DRAG TO DRAW" with a circular draw/focus ring meter.
        Box(modifier = Modifier.weight(0.30f)) {
            if (!matchState.isMatchFinished) {
                ThumbDrawPad(
                    drawState = drawState,
                    touchModifier = touchModifier,
                    enabled = true,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                MatchFinishedPanel(
                    matchState = matchState,
                    onReturnToHub = onReturnToHub,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
private fun MatchHudBar(
    playerName: String,
    matchState: LiveMatchState,
    modifier: Modifier = Modifier
) {
    val arrowCounterLabel = when {
        matchState.isEnkinMode -> "Enkin Sudden-Death"
        matchState.isTieBreaker -> "Izume R${matchState.izumeRound}"
        matchState.totalSets > 1 -> "Set ${matchState.currentSet}/${matchState.totalSets} • Arrow ${matchState.currentArrowInSet}/4"
        else -> "Arrow ${matchState.currentArrowInSet}/4"
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("match_hud_bar"),
        shape = RoundedCornerShape(14.dp),
        color = WashiPaperCard,
        border = BorderStroke(1.5.dp, CedarWood)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left: Stage + Arrow Counter + Scoreboard
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.SpaceEvenly
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = SumiInk,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = matchState.stageLabel,
                            color = WashiCream,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = arrowCounterLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = VermilionRed
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Player Score Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$playerName (You)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = VermilionRed,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (matchState.playerMarkers.isNotEmpty()) {
                        Text(
                            text = matchState.playerMarkers.joinToString(" "),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = SumiCharcoal,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        )
                    }
                    Text(
                        text = if (matchState.isKnockout) "${matchState.playerScore} ○" else "${matchState.playerScore} pts",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = SumiInk
                    )
                }

                // Opponent Score Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = matchState.opponent.name,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = TokutenBlue,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (matchState.opponentMarkers.isNotEmpty()) {
                        Text(
                            text = matchState.opponentMarkers.joinToString(" "),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = SumiCharcoal,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        )
                    }
                    Text(
                        text = if (matchState.isKnockout) "${matchState.opponentScore} ○" else "${matchState.opponentScore} pts",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = SumiInk
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            // Right: Directional Wind Gauge
            DirectionalWindGauge(wind = matchState.wind)
        }
    }
}

@Composable
private fun MatchFinishedPanel(
    matchState: LiveMatchState,
    onReturnToHub: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.testTag("match_finished_panel"),
        shape = RoundedCornerShape(18.dp),
        color = WashiPaperCard,
        border = BorderStroke(2.dp, if (matchState.playerWon) BambooGreen else VermilionRed)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (matchState.playerWon) "VICTORY — MATCH WON" else "DEFEAT — MATCH CONCLUDED",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (matchState.playerWon) BambooGreen else VermilionRed,
                    letterSpacing = 0.8.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = matchState.matchSummaryText,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = SumiInk
                )
                if (matchState.isKnockout) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "You: ${matchState.playerMarkers.joinToString(" ")}   |   ${matchState.opponent.name.substringBefore(" ")}: ${matchState.opponentMarkers.joinToString(" ")}",
                        style = MaterialTheme.typography.labelSmall,
                        color = CedarWoodDark
                    )
                }
            }

            Button(
                onClick = onReturnToHub,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("return_to_hub_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = VermilionRed,
                    contentColor = WashiCream
                )
            ) {
                Text("Return to Tournament Standings & Bracket", fontWeight = FontWeight.Bold)
            }
        }
    }
}
