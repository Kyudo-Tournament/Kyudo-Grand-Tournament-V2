package com.example.kyudo.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SportsScore
import androidx.compose.material.icons.filled.SystemUpdateAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.R
import com.example.kyudo.viewmodel.KyudoUiState
import com.example.ui.theme.CedarWood
import com.example.ui.theme.CedarWoodDark
import com.example.ui.theme.SumiCharcoal
import com.example.ui.theme.SumiInk
import com.example.ui.theme.VermilionRed
import com.example.ui.theme.WashiCream
import com.example.ui.theme.WashiPaperCard
import com.example.ui.theme.ZanshinGold

@Composable
fun TitleScreen(
    uiState: KyudoUiState,
    onPlayerNameChange: (String) -> Unit,
    onContinueTournament: () -> Unit,
    onStartNewSeason: () -> Unit,
    onEnterPracticeDojo: () -> Unit,
    onShowRulesSheet: () -> Unit,
    onCheckForUpdates: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Dojo Hero Illustration Banner
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .clip(RoundedCornerShape(18.dp)),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(2.dp, CedarWood),
                shadowElevation = 6.dp
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_dojo_banner_1796787913279),
                    contentDescription = "Traditional Japanese Kyudo Dojo Banner",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Title & Japanese Calligraphy Subtitle
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color = SumiInk,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(R.string.subtitle_japanese),
                style = MaterialTheme.typography.titleSmall,
                color = VermilionRed,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.1.sp
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Career Honors Plaque (Championships Won + Best 4-Arrow League Score)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = WashiPaperCard,
                border = BorderStroke(1.5.dp, CedarWood.copy(alpha = 0.7f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.EmojiEvents,
                                contentDescription = "Career Championships",
                                tint = ZanshinGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${uiState.careerChampionships}",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = SumiInk
                            )
                        }
                        Text(
                            text = "Championships Won",
                            style = MaterialTheme.typography.labelSmall,
                            color = CedarWoodDark
                        )
                    }

                    Surface(
                        modifier = Modifier
                            .width(1.dp)
                            .height(34.dp),
                        color = CedarWood.copy(alpha = 0.4f)
                    ) {}

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.SportsScore,
                                contentDescription = "Best 4-Arrow Score",
                                tint = VermilionRed,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${uiState.bestFourArrowScore} / 40",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = SumiInk
                            )
                        }
                        Text(
                            text = "Best 4-Arrow League",
                            style = MaterialTheme.typography.labelSmall,
                            color = CedarWoodDark
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Editable Player Archer Name Field
            OutlinedTextField(
                value = uiState.playerName,
                onValueChange = onPlayerNameChange,
                label = { Text(stringResource(R.string.label_archer_name)) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = VermilionRed,
                    unfocusedBorderColor = CedarWood,
                    focusedLabelColor = VermilionRed,
                    unfocusedLabelColor = CedarWoodDark,
                    focusedContainerColor = WashiCream,
                    unfocusedContainerColor = WashiPaperCard
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("archer_name_input")
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Primary Action Buttons
            if (uiState.hasActiveTournament) {
                Button(
                    onClick = onContinueTournament,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("continue_tournament_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VermilionRed,
                        contentColor = WashiCream
                    )
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${stringResource(R.string.btn_continue_tournament)} (Season ${uiState.seasonNumber})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedButton(
                    onClick = onStartNewSeason,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("new_season_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.5.dp, CedarWood)
                ) {
                    Icon(
                        Icons.Default.Refresh,
                        contentDescription = null,
                        tint = CedarWoodDark,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.btn_new_season),
                        color = SumiInk,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            } else {
                Button(
                    onClick = onStartNewSeason,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("start_tournament_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VermilionRed,
                        contentColor = WashiCream
                    )
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.btn_new_season),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Offline Dojo Practice Button
            FilledTonalButton(
                onClick = onEnterPracticeDojo,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("dojo_practice_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = CedarWood,
                    contentColor = WashiCream
                )
            ) {
                Text(
                    text = stringResource(R.string.btn_dojo_practice),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Rules & Scoring Bottom Sheet Trigger
            OutlinedButton(
                onClick = onShowRulesSheet,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .testTag("rules_scoring_button"),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, CedarWood.copy(alpha = 0.7f))
            ) {
                Icon(
                    Icons.Default.Info,
                    contentDescription = null,
                    tint = CedarWoodDark,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.btn_rules_scoring),
                    color = SumiCharcoal,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Subtle Check for Updates button with current versionName at the bottom of the Title Screen
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            TextButton(
                onClick = onCheckForUpdates,
                modifier = Modifier.testTag("check_updates_button")
            ) {
                Icon(
                    imageVector = Icons.Default.SystemUpdateAlt,
                    contentDescription = "Check for Updates",
                    tint = CedarWoodDark,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "${stringResource(R.string.btn_check_updates)} • v${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.labelMedium,
                    color = CedarWoodDark
                )
            }
        }
    }
}
