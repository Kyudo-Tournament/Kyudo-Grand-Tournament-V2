package com.example.kyudo.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kyudo.model.PracticeSessionStats
import com.example.kyudo.model.PracticeSettings
import com.example.kyudo.model.PracticeWindDirectionMode
import com.example.kyudo.model.ShotResult
import com.example.kyudo.model.TargetSpec
import com.example.kyudo.model.WindState
import com.example.kyudo.ui.components.AzuchiTargetCanvas
import com.example.kyudo.ui.components.DirectionalWindGauge
import com.example.kyudo.ui.components.ThumbDrawPad
import com.example.kyudo.ui.components.rememberBowDrawController
import com.example.ui.theme.CedarWood
import com.example.ui.theme.CedarWoodDark
import com.example.ui.theme.SumiCharcoal
import com.example.ui.theme.SumiInk
import com.example.ui.theme.VermilionRed
import com.example.ui.theme.WashiCream
import com.example.ui.theme.WashiPaperCard
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PracticeDojoScreen(
    settings: PracticeSettings,
    stats: PracticeSessionStats,
    wind: WindState,
    pinnedShots: List<ShotResult>,
    lastShot: ShotResult?,
    onBackToTitle: () -> Unit,
    onSelectTarget: (TargetSpec) -> Unit,
    onWindSpeedChange: (Float) -> Unit,
    onWindDirectionChange: (PracticeWindDirectionMode) -> Unit,
    onToggleDriftIndicator: (Boolean) -> Unit,
    onTogglePanelExpanded: () -> Unit,
    onClearArrows: () -> Unit,
    onResetStats: () -> Unit,
    onFirePracticeArrow: (rawAimX: Float, rawAimY: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBackToTitle)

    val (drawState, touchModifier) = rememberBowDrawController(
        enabled = true,
        wind = wind,
        onShotLanded = onFirePracticeArrow
    )

    val postShotReadout = lastShot?.let { shot ->
        val scorePart = if (settings.targetSpec.isRingScoring) {
            "${shot.ringName} (${shot.points} pts)"
        } else {
            "${shot.ringName}"
        }
        "Arrow ${shot.arrowNumber}/4: $scorePart • ${shot.distanceMm.roundToInt()} mm from center"
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Top HUD + Session Stats Bar + Toggle Range Settings Button
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = WashiPaperCard,
            border = BorderStroke(1.5.dp, CedarWood)
        ) {
            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onBackToTitle,
                            modifier = Modifier
                                .size(34.dp)
                                .testTag("practice_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back to Title",
                                tint = SumiInk
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Column {
                            Text(
                                text = "Dojo Practice Range",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = SumiInk
                            )
                            Text(
                                text = "Quiver: ${pinnedShots.size}/4 arrows • Offline Sandbox",
                                style = MaterialTheme.typography.labelSmall,
                                color = CedarWoodDark
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DirectionalWindGauge(wind = wind)
                        IconButton(
                            onClick = onTogglePanelExpanded,
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("toggle_practice_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = "Toggle Range Settings",
                                tint = if (settings.panelExpanded) VermilionRed else SumiInk
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Compact Session Stats Bar: Shots, Hit % or Avg Pts, Avg Distance mm, Hit Streak, Reset Stats & Clear Arrows
                PracticeSessionStatsRow(
                    settings = settings,
                    stats = stats,
                    onClearArrows = onClearArrows,
                    onResetStats = onResetStats
                )
            }
        }

        // Toggleable Range Settings Panel
        AnimatedVisibility(visible = settings.panelExpanded) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("practice_settings_panel"),
                shape = RoundedCornerShape(14.dp),
                color = WashiPaperCard,
                border = BorderStroke(1.dp, CedarWood.copy(alpha = 0.7f))
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // 1. Target Size Chips: 100 cm, 36 cm, 24 cm
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Target Size:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = SumiInk
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TargetSpec.entries.forEach { spec ->
                                FilterChip(
                                    selected = settings.targetSpec == spec,
                                    onClick = { onSelectTarget(spec) },
                                    label = {
                                        Text(
                                            text = spec.chipLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = VermilionRed,
                                        selectedLabelColor = WashiCream
                                    ),
                                    modifier = Modifier.height(28.dp)
                                )
                            }
                        }
                    }

                    // 2. Wind Speed Slider (0.0 to 10.0 m/s in 0.5 steps) + Presets (Calm, Light, Crosswind, Gale)
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = String.format(Locale.US, "Wind Speed: %.1f m/s", settings.windSpeedMps),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = SumiInk
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                val presets = listOf(
                                    "Calm" to 0.0f,
                                    "Light" to 2.0f,
                                    "Crosswind" to 5.0f,
                                    "Gale" to 8.5f
                                )
                                presets.forEach { (label, valMps) ->
                                    TextButton(
                                        onClick = { onWindSpeedChange(valMps) },
                                        modifier = Modifier.height(26.dp),
                                        contentPadding = androidx.compose.foundation.layout.PaddingValues(
                                            horizontal = 6.dp,
                                            vertical = 0.dp
                                        )
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontSize = 10.sp,
                                            color = if (settings.windSpeedMps == valMps) VermilionRed else CedarWoodDark,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                        Slider(
                            value = settings.windSpeedMps,
                            onValueChange = onWindSpeedChange,
                            valueRange = 0f..10f,
                            steps = 19, // 0.0 to 10.0 in 0.5 steps
                            colors = SliderDefaults.colors(
                                thumbColor = VermilionRed,
                                activeTrackColor = VermilionRed,
                                inactiveTrackColor = CedarWood.copy(alpha = 0.3f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(26.dp)
                        )
                    }

                    // 3. Wind Direction Selector (Left, Right, Head/Tail, Randomize Every Shot)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        PracticeWindDirectionMode.entries.forEach { mode ->
                            FilterChip(
                                selected = settings.windDirectionMode == mode,
                                onClick = { onWindDirectionChange(mode) },
                                label = {
                                    Text(
                                        text = mode.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 10.sp
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CedarWood,
                                    selectedLabelColor = WashiCream
                                ),
                                modifier = Modifier.height(26.dp)
                            )
                        }
                    }

                    // 4. Show Wind Drift Indicator Toggle (OFF by default)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Show Wind Drift Indicator (dotted preview line)",
                            style = MaterialTheme.typography.labelSmall,
                            color = SumiCharcoal,
                            fontWeight = FontWeight.SemiBold
                        )
                        Switch(
                            checked = settings.showWindDriftIndicator,
                            onCheckedChange = onToggleDriftIndicator,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = WashiCream,
                                checkedTrackColor = VermilionRed
                            ),
                            modifier = Modifier.testTag("wind_drift_indicator_switch")
                        )
                    }
                }
            }
        }

        // Middle Compose Canvas (Azuchi Sandbank & Target)
        AzuchiTargetCanvas(
            targetSpec = settings.targetSpec,
            pinnedShots = pinnedShots,
            drawState = drawState,
            wind = wind,
            showWindDriftIndicator = settings.showWindDriftIndicator,
            showIzumeShrunkBanner = settings.targetSpec == TargetSpec.IZUME_24CM,
            bannerText = postShotReadout,
            modifier = Modifier.weight(0.55f)
        )

        // Bottom Dedicated Thumb Draw Pad
        Box(modifier = Modifier.weight(0.30f)) {
            ThumbDrawPad(
                drawState = drawState,
                touchModifier = touchModifier,
                enabled = true,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun PracticeSessionStatsRow(
    settings: PracticeSettings,
    stats: PracticeSessionStats,
    onClearArrows: () -> Unit,
    onResetStats: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatBadge(label = "Shots", value = "${stats.totalShots}")
            if (settings.targetSpec.isRingScoring) {
                StatBadge(
                    label = "Avg Pts",
                    value = String.format(Locale.US, "%.1f", stats.avgPoints)
                )
            } else {
                StatBadge(
                    label = "Hit %",
                    value = "${stats.hitPercentage.roundToInt()}%"
                )
            }
            StatBadge(
                label = "Avg Dist",
                value = if (stats.totalShots == 0) "0 mm" else "${stats.avgDistanceMm.roundToInt()} mm"
            )
            StatBadge(
                label = "Streak",
                value = "${stats.currentHitStreak}"
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            OutlinedButton(
                onClick = onClearArrows,
                modifier = Modifier
                    .height(28.dp)
                    .testTag("clear_arrows_button"),
                border = BorderStroke(1.dp, CedarWood),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    horizontal = 8.dp,
                    vertical = 0.dp
                )
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteSweep,
                    contentDescription = "Clear Arrows",
                    tint = CedarWoodDark,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = "Clear",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = SumiInk
                )
            }

            OutlinedButton(
                onClick = onResetStats,
                modifier = Modifier
                    .height(28.dp)
                    .testTag("reset_stats_button"),
                border = BorderStroke(1.dp, CedarWood),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    horizontal = 8.dp,
                    vertical = 0.dp
                )
            ) {
                Icon(
                    imageVector = Icons.Default.RestartAlt,
                    contentDescription = "Reset Stats",
                    tint = VermilionRed,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = "Reset",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = VermilionRed
                )
            }
        }
    }
}

@Composable
private fun StatBadge(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.ExtraBold,
            color = SumiInk
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 9.sp,
            color = CedarWoodDark
        )
    }
}
