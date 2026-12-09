package com.example.kyudo.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.kyudo.viewmodel.ScoutingModalData
import com.example.kyudo.viewmodel.UpdateDialogState
import com.example.ui.theme.BambooGreen
import com.example.ui.theme.CedarWood
import com.example.ui.theme.CedarWoodDark
import com.example.ui.theme.SumiCharcoal
import com.example.ui.theme.SumiInk
import com.example.ui.theme.TokutenBlue
import com.example.ui.theme.VermilionRed
import com.example.ui.theme.WashiCream
import com.example.ui.theme.WashiPaperCard
import com.example.ui.theme.ZanshinGold
import kotlin.math.roundToInt

@Composable
fun ScoutingCardDialog(
    data: ScoutingModalData,
    onDismiss: () -> Unit,
    onStepToTheLine: () -> Unit
) {
    val archer = data.opponent
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("scouting_card_modal"),
            shape = RoundedCornerShape(20.dp),
            color = WashiCream,
            border = BorderStroke(2.5.dp, CedarWood),
            shadowElevation = 10.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                // Header stage banner + W-L badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = data.stageTitle.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = CedarWoodDark,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        color = SumiInk,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "Record: ${data.wins}W – ${data.losses}L",
                            color = WashiCream,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Name & Epithet
                Text(
                    text = archer.name,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = SumiInk
                )
                Text(
                    text = "“${archer.epithet}”",
                    style = MaterialTheme.typography.titleMedium,
                    fontStyle = FontStyle.Italic,
                    fontWeight = FontWeight.SemiBold,
                    color = VermilionRed
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Rank & Dojo chips
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = WashiPaperCard,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, CedarWood.copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = archer.rank,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = SumiInk,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        color = WashiPaperCard,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, CedarWood.copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = archer.dojo,
                            style = MaterialTheme.typography.labelMedium,
                            color = CedarWoodDark,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = CedarWood.copy(alpha = 0.3f))
                Spacer(modifier = Modifier.height(12.dp))

                // Bio paragraph
                Text(
                    text = archer.bio,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SumiCharcoal
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Visual rating bars: Precision, Wind Reading, Knockout Nerve
                Surface(
                    color = WashiPaperCard,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, CedarWood.copy(alpha = 0.4f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ScoutingRatingBar(
                            label = "Precision",
                            subLabel = "σ ${archer.baseSigma.roundToInt()}",
                            progress = archer.precisionRating,
                            barColor = VermilionRed
                        )
                        ScoutingRatingBar(
                            label = "Wind Reading",
                            subLabel = "${(archer.windComp * 100).roundToInt()}% Comp",
                            progress = archer.windReadingRating,
                            barColor = TokutenBlue
                        )
                        ScoutingRatingBar(
                            label = "Knockout Nerve",
                            subLabel = if (archer.clutchFactor <= 0.95f) "Clutch" else if (archer.clutchFactor <= 1.03f) "Steady" else "Volatile",
                            progress = archer.knockoutNerveRating,
                            barColor = BambooGreen
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        border = BorderStroke(1.dp, CedarWood),
                        modifier = Modifier.testTag("scouting_close_button")
                    ) {
                        Text("Close", color = SumiInk)
                    }
                    if (data.canStartMatch) {
                        Spacer(modifier = Modifier.width(10.dp))
                        Button(
                            onClick = onStepToTheLine,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = VermilionRed,
                                contentColor = WashiCream
                            ),
                            modifier = Modifier.testTag("step_to_line_button")
                        ) {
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

@Composable
private fun ScoutingRatingBar(
    label: String,
    subLabel: String,
    progress: Float,
    barColor: androidx.compose.ui.graphics.Color
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = SumiInk
            )
            Text(
                text = subLabel,
                style = MaterialTheme.typography.labelSmall,
                color = CedarWoodDark
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(CedarWood.copy(alpha = 0.2f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress.coerceIn(0.05f, 1f))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(4.dp))
                    .background(barColor)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RulesAndScoringBottomSheet(
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = WashiCream,
        contentColor = SumiInk
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Kyūdō Grand Tournament — Rules & Scoring",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = SumiInk
            )

            RuleSectionCard(
                title = "Stage 1 • Round-Robin League (Tokuten Point Scoring)",
                body = "• 10 archers compete across 9 rounds (playing every rival once).\n" +
                    "• Target: 100 cm 5-color Tokuten-mato (radius = 100 units).\n" +
                    "• Ring Scoring by radial distance r from center (0, 0):\n" +
                    "   – Gold (r ≤ 20): 10 pts\n" +
                    "   – Red (r ≤ 40): 9 pts\n" +
                    "   – Blue (r ≤ 60): 7 pts\n" +
                    "   – Black (r ≤ 80): 5 pts\n" +
                    "   – White (r ≤ 100): 3 pts\n" +
                    "   – Miss (r > 100): 0 pts\n" +
                    "• Match Length: 4 arrows per archer. If tied on points, 1 sudden-death Enkin arrow each decides the winner by closest distance (mm) to exact center.\n" +
                    "• Standings Sort Order: 1) Wins, 2) Total Points, 3) Head-to-Head, 4) Total 10s, 5) Lowest Avg Distance (mm). Top 8 advance; Ranks 9–10 are eliminated."
            )

            RuleSectionCard(
                title = "Stage 2 • Knockout Bracket (Tekichū Hit/Miss & Shrinking Izume)",
                body = "• Top 8 seeds pair up (#1 vs #8, #4 vs #5, #2 vs #7, #3 vs #6).\n" +
                    "• Target: 36 cm black-and-white concentric Kasumi-mato (radius = 58 units).\n" +
                    "• Authentic Tekichū Scoring: Hit (○ = 1 pt) if r ≤ 58; Miss (× = 0 pts) if r > 58.\n" +
                    "• Match Length: 4 arrows in Quarterfinals & Semifinals; 8 arrows in the Grand Final (two 4-arrow sets with wind shift between sets).\n" +
                    "• Knockout Tie-Breaker (Izume):\n" +
                    "   – Sudden-Death Rounds 1–2: 1 arrow each on standard 36 cm target (r ≤ 58). Hit vs. Miss wins immediately.\n" +
                    "   – Sudden-Death Rounds 3–4: Target shrinks to 24 cm Izume-mato (r ≤ 38).\n" +
                    "   – Round 5+: Enkin (closest arrow to exact center in mm wins)."
            )

            RuleSectionCard(
                title = "Thumb Draw Pad, Zanshin Focus & Wind Deflection",
                body = "• Press and hold inside the bottom Thumb Draw Pad, then drag to aim with relative offset so your thumb never obscures the target.\n" +
                    "• While holding, your breath settles into a 1.5-second gold Focus sweet spot. Holding too long introduces progressive hand tremor.\n" +
                    "• Check the directional Wind Gauge (m/s) before drawing and aim into the wind to compensate for arrow drift."
            )

            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CedarWood,
                    contentColor = WashiCream
                )
            ) {
                Text("Return to Dojo", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun RuleSectionCard(title: String, body: String) {
    Surface(
        color = WashiPaperCard,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, CedarWood.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = VermilionRed
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = SumiInk
            )
        }
    }
}

@Composable
fun UpdateAvailableDialog(
    state: UpdateDialogState,
    onDismiss: () -> Unit,
    onUpdateNow: () -> Unit
) {
    val context = LocalContext.current
    val release = state.releaseUpdate

    if (release != null) {
        AlertDialog(
            onDismissRequest = { if (!state.isDownloading) onDismiss() },
            containerColor = WashiCream,
            titleContentColor = SumiInk,
            textContentColor = SumiCharcoal,
            title = {
                Column {
                    Text(
                        text = "Update Available (${release.tagName})",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = release.releaseTitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = VermilionRed
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        color = WashiPaperCard,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, CedarWood.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = release.releaseNotes,
                            style = MaterialTheme.typography.bodySmall,
                            color = SumiInk,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp)
                        )
                    }

                    if (state.isDownloading) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            LinearProgressIndicator(
                                progress = { state.downloadProgress },
                                modifier = Modifier.fillMaxWidth(),
                                color = VermilionRed,
                                trackColor = CedarWood.copy(alpha = 0.25f)
                            )
                            Text(
                                text = "Downloading kyudo_update.apk... ${(state.downloadProgress * 100).roundToInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = CedarWoodDark
                            )
                        }
                    }

                    if (!state.statusMessage.isNullOrBlank()) {
                        Text(
                            text = state.statusMessage,
                            style = MaterialTheme.typography.labelSmall,
                            color = VermilionRed,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = onUpdateNow,
                    enabled = !state.isDownloading,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VermilionRed,
                        contentColor = WashiCream
                    ),
                    modifier = Modifier.testTag("update_now_button")
                ) {
                    Text(
                        text = if (state.downloadedFile != null) "Install APK" else "Update Now",
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = onDismiss,
                    enabled = !state.isDownloading,
                    modifier = Modifier.testTag("update_later_button")
                ) {
                    Text("Later", color = CedarWoodDark)
                }
            }
        )
    } else if (state.isChecking || !state.statusMessage.isNullOrBlank()) {
        AlertDialog(
            onDismissRequest = onDismiss,
            containerColor = WashiCream,
            title = {
                Text(
                    text = "Tournament Updater",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (state.isChecking) {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth(),
                            color = VermilionRed
                        )
                    }
                    Text(
                        text = state.statusMessage ?: "Checking for updates...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SumiInk
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = onDismiss) {
                    Text("OK", color = VermilionRed, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}
