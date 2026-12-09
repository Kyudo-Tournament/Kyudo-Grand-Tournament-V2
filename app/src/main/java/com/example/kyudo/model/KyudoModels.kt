package com.example.kyudo.model

import kotlin.math.cos
import kotlin.math.sin

data class ArcherProfile(
    val id: String,
    val name: String,
    val rank: String,
    val dojo: String,
    val epithet: String,
    val baseSigma: Float,
    val windComp: Float,
    val clutchFactor: Float,
    val bio: String,
    val isPlayer: Boolean = false
) {
    // Visual rating bars for Pre-Match Scouting Card (normalized 0.0f..1.0f)
    val precisionRating: Float
        get() = ((52f - baseSigma) / 30f).coerceIn(0.25f, 0.98f)

    val windReadingRating: Float
        get() = windComp.coerceIn(0.20f, 0.99f)

    val knockoutNerveRating: Float
        get() = ((1.35f - clutchFactor) / 0.62f).coerceIn(0.25f, 0.98f)
}

object ArcherRoster {
    const val PLAYER_ID = "player_0"

    fun createPlayerProfile(customName: String): ArcherProfile = ArcherProfile(
        id = PLAYER_ID,
        name = customName.ifBlank { "Takeshi" },
        rank = "Renshi 5th Dan",
        dojo = "Aoba Seishin Dojo",
        epithet = "The Rising Challenger",
        baseSigma = 26.0f,
        windComp = 0.85f,
        clutchFactor = 0.95f,
        bio = "Invited to the Kyūdō Grand Tournament after winning the regional Prefectural Cup. Known for a calm zanshin follow-through.",
        isPlayer = true
    )

    val AI_RIVALS: List<ArcherProfile> = listOf(
        ArcherProfile(
            id = "ai_1",
            name = "Kenji Kuroda",
            rank = "Hanshi 8th Dan",
            dojo = "Kyoto Stillwater Dojo",
            epithet = "The Stillwater Pillar",
            baseSigma = 24.0f,
            windComp = 0.88f,
            clutchFactor = 0.92f,
            bio = "A quiet master who has drawn the same bamboo yumi at dawn in Kyoto for forty winters. Rarely rattles, rarely misses, and thrives when the target shrinks."
        ),
        ArcherProfile(
            id = "ai_2",
            name = "Shiori Takahashi",
            rank = "Kyoshi 7th Dan",
            dojo = "Kamakura Coastal Hall",
            epithet = "Voice of the Sea Breeze",
            baseSigma = 27.0f,
            windComp = 0.96f,
            clutchFactor = 0.95f,
            bio = "Raised shooting on an open cliffside overlooking Sagami Bay. Where other archers wait for lulls, she reads shifting crosswinds effortlessly."
        ),
        ArcherProfile(
            id = "ai_3",
            name = "Aoi Fujimoto",
            rank = "Renshi 6th Dan",
            dojo = "Nara Cedar Pavilion",
            epithet = "The Gold Collector",
            baseSigma = 25.0f,
            windComp = 0.84f,
            clutchFactor = 1.18f,
            bio = "Surgical on the 100 cm point target and famous for dominant league runs, though the sudden finality of Hit/Miss elimination still tests her nerves."
        ),
        ArcherProfile(
            id = "ai_4",
            name = "Renji Sato",
            rank = "Kyoshi 7th Dan",
            dojo = "Shinano Mountain Shrine",
            epithet = "The Mountain Closer",
            baseSigma = 31.0f,
            windComp = 0.80f,
            clutchFactor = 0.78f,
            bio = "Treats the round-robin league purely as warmup. Once the black-and-white target hangs in the knockouts, his release turns ice-cold."
        ),
        ArcherProfile(
            id = "ai_5",
            name = "Haruto Watanabe",
            rank = "3rd Dan",
            dojo = "Sapporo Frost Club",
            epithet = "Northern Flash",
            baseSigma = 28.5f,
            windComp = 0.58f,
            clutchFactor = 1.05f,
            bio = "A sharp indoor prodigy from Hokkaido. Blisteringly accurate in calm air, but stubbornly vulnerable to heavy outdoor crosswinds."
        ),
        ArcherProfile(
            id = "ai_6",
            name = "Mei Nakamura",
            rank = "4th Dan",
            dojo = "Tokyo Imperial Annex",
            epithet = "The Textbook Bow",
            baseSigma = 32.0f,
            windComp = 0.78f,
            clutchFactor = 1.00f,
            bio = "Steeped in classical ceremonial form, Nakamura shoots with identical mechanical composure whether leading or trailing."
        ),
        ArcherProfile(
            id = "ai_7",
            name = "Daichi Mori",
            rank = "5th Dan",
            dojo = "Hida Alpine Dojo",
            epithet = "Iron Draw",
            baseSigma = 33.0f,
            windComp = 0.92f,
            clutchFactor = 0.96f,
            bio = "Draws an unusually heavy mountain bow whose arrows cut straight through gusts, making him a dangerous draw in stormy rounds."
        ),
        ArcherProfile(
            id = "ai_8",
            name = "Yuna Kobayashi",
            rank = "2nd Dan",
            dojo = "Kanazawa Garden Dojo",
            epithet = "The Autumn Upset",
            baseSigma = 38.0f,
            windComp = 0.72f,
            clutchFactor = 0.94f,
            bio = "Often sneaks into the #7 or #8 seed on the final league round, then shoots fearlessly with nothing to lose in the Quarterfinals."
        ),
        ArcherProfile(
            id = "ai_9",
            name = "Kenta Yoshida",
            rank = "1st Dan",
            dojo = "Osaka University Club",
            epithet = "First Arrow",
            baseSigma = 44.0f,
            windComp = 0.62f,
            clutchFactor = 1.10f,
            bio = "Freshly promoted to 1st Dan and eager to prove himself against veterans. Erratic under pressure, yet capable of stealing a match if underestimated."
        )
    )

    fun allArchers(playerName: String): List<ArcherProfile> =
        listOf(createPlayerProfile(playerName)) + AI_RIVALS
}

enum class TargetSpec(
    val chipLabel: String,
    val title: String,
    val radiusUnits: Float,
    val physicalDiameterCm: Int,
    val isRingScoring: Boolean
) {
    TOKUTEN_100CM(
        chipLabel = "100 cm",
        title = "100 cm Tokuten-mato",
        radiusUnits = 100f,
        physicalDiameterCm = 100,
        isRingScoring = true
    ),
    KASUMI_36CM(
        chipLabel = "36 cm",
        title = "36 cm Kasumi-mato",
        radiusUnits = 58f,
        physicalDiameterCm = 36,
        isRingScoring = false
    ),
    IZUME_24CM(
        chipLabel = "24 cm",
        title = "24 cm Izume-mato",
        radiusUnits = 38f,
        physicalDiameterCm = 24,
        isRingScoring = false
    )
}

data class WindState(
    val speedMps: Float,
    val angleRad: Float // 0 = Right (+X), PI = Left (-X), -PI/2 = Up (-Y), PI/2 = Down (+Y)
) {
    companion object {
        // Each 1.0 m/s deflects arrow by 6.2 normalized coordinate units
        const val WIND_DEFLECTION_PER_MPS = 6.2f
    }

    val deflectionX: Float
        get() = cos(angleRad) * speedMps * WIND_DEFLECTION_PER_MPS

    val deflectionY: Float
        get() = sin(angleRad) * speedMps * WIND_DEFLECTION_PER_MPS

    val directionLabel: String
        get() {
            if (speedMps < 0.05f) return "Calm"
            val deg = ((Math.toDegrees(angleRad.toDouble()) % 360.0) + 360.0) % 360.0
            return when {
                deg < 22.5 || deg >= 337.5 -> "E →"
                deg < 67.5 -> "SE ↘"
                deg < 112.5 -> "S ↓"
                deg < 157.5 -> "SW ↙"
                deg < 202.5 -> "W ←"
                deg < 247.5 -> "NW ↖"
                deg < 292.5 -> "N ↑"
                else -> "NE ↗"
            }
        }
}

data class ShotResult(
    val x: Float,
    val y: Float,
    val rawAimX: Float,
    val rawAimY: Float,
    val radialDistanceUnits: Float,
    val distanceMm: Float,
    val points: Int,
    val isHit: Boolean,
    val ringName: String,
    val isPlayer: Boolean,
    val arrowNumber: Int,
    val isTieBreaker: Boolean = false
) {
    val tekichuSymbol: String
        get() = if (isHit) "○" else "×"
}

data class LeagueFixture(
    val roundNumber: Int, // 1..9
    val homeId: String,
    val awayId: String,
    val completed: Boolean = false,
    val homePoints: Int = 0,
    val awayPoints: Int = 0,
    val homeTens: Int = 0,
    val awayTens: Int = 0,
    val homeTotalDistMm: Float = 0f,
    val awayTotalDistMm: Float = 0f,
    val homeArrowsCount: Int = 0,
    val awayArrowsCount: Int = 0,
    val winnerId: String? = null,
    val decidedByEnkin: Boolean = false,
    val enkinHomeMm: Float? = null,
    val enkinAwayMm: Float? = null
)

data class StandingsEntry(
    val rank: Int,
    val archer: ArcherProfile,
    val matchesPlayed: Int,
    val wins: Int,
    val losses: Int,
    val totalPoints: Int,
    val totalTens: Int,
    val avgDistanceMm: Float,
    val qualified: Boolean
)

enum class KnockoutRoundType(val title: String, val baseArrows: Int, val setsCount: Int) {
    QUARTERFINAL("Quarterfinals", 4, 1),
    SEMIFINAL("Semifinals", 4, 1),
    FINAL("Grand Final", 8, 2)
}

data class KnockoutMatch(
    val matchId: String,
    val roundType: KnockoutRoundType,
    val seedA: Int,
    val seedB: Int,
    val archerAId: String,
    val archerBId: String,
    val completed: Boolean = false,
    val hitsA: Int = 0,
    val hitsB: Int = 0,
    val markersA: List<String> = emptyList(),
    val markersB: List<String> = emptyList(),
    val winnerId: String? = null,
    val izumeRoundsPlayed: Int = 0,
    val shrunkTo24cm: Boolean = false,
    val decidedByEnkin: Boolean = false,
    val summaryNote: String = ""
)

enum class TournamentPhase {
    LEAGUE_STAGE,
    KNOCKOUT_QUARTERFINALS,
    KNOCKOUT_SEMIFINALS,
    KNOCKOUT_FINAL,
    SEASON_COMPLETE
}

enum class PracticeWindDirectionMode(val label: String) {
    LEFT("Left ←"),
    RIGHT("Right →"),
    HEAD_TAIL("Head / Tail ↕"),
    RANDOM_EACH_SHOT("Randomize")
}

data class PracticeSettings(
    val targetSpec: TargetSpec = TargetSpec.TOKUTEN_100CM,
    val windSpeedMps: Float = 2.0f,
    val windDirectionMode: PracticeWindDirectionMode = PracticeWindDirectionMode.RIGHT,
    val showWindDriftIndicator: Boolean = false,
    val panelExpanded: Boolean = true
)

data class PracticeSessionStats(
    val totalShots: Int = 0,
    val totalHits: Int = 0,
    val totalPoints: Int = 0,
    val totalDistanceMm: Float = 0f,
    val currentHitStreak: Int = 0,
    val bestHitStreak: Int = 0
) {
    val hitPercentage: Float
        get() = if (totalShots == 0) 0f else (totalHits.toFloat() / totalShots.toFloat()) * 100f

    val avgPoints: Float
        get() = if (totalShots == 0) 0f else totalPoints.toFloat() / totalShots.toFloat()

    val avgDistanceMm: Float
        get() = if (totalShots == 0) 0f else totalDistanceMm / totalShots.toFloat()
}

data class GithubReleaseUpdate(
    val tagName: String,
    val remoteBuildNumber: Int,
    val releaseTitle: String,
    val releaseNotes: String,
    val apkDownloadUrl: String
)
