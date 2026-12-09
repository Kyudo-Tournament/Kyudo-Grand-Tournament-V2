package com.example.kyudo.engine

import com.example.kyudo.model.ArcherProfile
import com.example.kyudo.model.KnockoutMatch
import com.example.kyudo.model.KnockoutRoundType
import com.example.kyudo.model.LeagueFixture
import com.example.kyudo.model.PracticeWindDirectionMode
import com.example.kyudo.model.ShotResult
import com.example.kyudo.model.StandingsEntry
import com.example.kyudo.model.TargetSpec
import com.example.kyudo.model.WindState
import java.util.Random
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.roundToInt

object KyudoPhysicsEngine {
    private val random = Random()

    /**
     * Converts normalized coordinate distance r to physical millimeters from exact center.
     * On the 100 cm Tokuten-mato (diameter 1000 mm, radius 500 mm), radius = 100 units -> 5.0 mm/unit.
     * On the 36 cm Kasumi-mato (diameter 360 mm, radius 180 mm), radius = 58 units -> 3.103 mm/unit.
     * On the 24 cm Izume-mato (diameter 240 mm, radius 120 mm), radius = 38 units -> 3.158 mm/unit.
     */
    fun unitsToMillimeters(rUnits: Float, targetSpec: TargetSpec): Float {
        val physicalRadiusMm = (targetSpec.physicalDiameterCm * 10f) / 2f
        val mmPerUnit = physicalRadiusMm / targetSpec.radiusUnits
        return rUnits * mmPerUnit
    }

    /**
     * Evaluates a shot at raw aim coordinates (rawAimX, rawAimY) on the normalized grid centered at (0, 0),
     * applying wind deflection and calculating radial distance r and score according to TargetSpec.
     */
    fun evaluateShot(
        rawAimX: Float,
        rawAimY: Float,
        wind: WindState,
        targetSpec: TargetSpec,
        isPlayer: Boolean,
        arrowNumber: Int,
        isTieBreaker: Boolean = false
    ): ShotResult {
        val finalX = rawAimX + wind.deflectionX
        val finalY = rawAimY + wind.deflectionY
        val r = hypot(finalX, finalY)
        val distMm = unitsToMillimeters(r, targetSpec)

        return if (targetSpec.isRingScoring) {
            // Stage 1: 5-color Tokuten-mato with radius = 100 units
            val (pts, ringName) = when {
                r <= 20f -> 10 to "Gold (10)"
                r <= 40f -> 9 to "Red (9)"
                r <= 60f -> 7 to "Blue (7)"
                r <= 80f -> 5 to "Black (5)"
                r <= 100f -> 3 to "White (3)"
                else -> 0 to "Azuchi Miss (0)"
            }
            ShotResult(
                x = finalX,
                y = finalY,
                rawAimX = rawAimX,
                rawAimY = rawAimY,
                radialDistanceUnits = r,
                distanceMm = distMm,
                points = pts,
                isHit = r <= targetSpec.radiusUnits,
                ringName = ringName,
                isPlayer = isPlayer,
                arrowNumber = arrowNumber,
                isTieBreaker = isTieBreaker
            )
        } else {
            // Stage 2: Tekichu Hit/Miss on Kasumi-mato (r <= 58) or shrunk Izume (r <= 38)
            val hit = r <= targetSpec.radiusUnits
            ShotResult(
                x = finalX,
                y = finalY,
                rawAimX = rawAimX,
                rawAimY = rawAimY,
                radialDistanceUnits = r,
                distanceMm = distMm,
                points = if (hit) 1 else 0,
                isHit = hit,
                ringName = if (hit) "Tekichū Hit (○)" else "Miss (×)",
                isPlayer = isPlayer,
                arrowNumber = arrowNumber,
                isTieBreaker = isTieBreaker
            )
        }
    }

    /**
     * Generates an AI shot using the specified Gaussian Aim Physics:
     * - Gaussian (x, y) aim offsets with standard deviation effectiveSigma
     *   (effectiveSigma = baseSigma in League, and baseSigma * clutchFactor in Knockouts/Izume).
     * - Residual wind error: windDeflection * (1f - windComp).
     */
    fun generateAiShot(
        archer: ArcherProfile,
        wind: WindState,
        targetSpec: TargetSpec,
        isKnockoutOrIzume: Boolean,
        arrowNumber: Int,
        isTieBreaker: Boolean = false
    ): ShotResult {
        val effectiveSigma = if (isKnockoutOrIzume) {
            archer.baseSigma * archer.clutchFactor
        } else {
            archer.baseSigma
        }

        val gaussX = random.nextGaussian().toFloat() * effectiveSigma
        val gaussY = random.nextGaussian().toFloat() * effectiveSigma

        // The AI compensates for windComp fraction of the wind, leaving residual wind error:
        // finalX = gaussX + wind.deflectionX * (1f - archer.windComp)
        // Since evaluateShot adds wind.deflection, rawAim = gauss - wind.deflection * windComp
        val rawAimX = gaussX - (wind.deflectionX * archer.windComp)
        val rawAimY = gaussY - (wind.deflectionY * archer.windComp)

        return evaluateShot(
            rawAimX = rawAimX,
            rawAimY = rawAimY,
            wind = wind,
            targetSpec = targetSpec,
            isPlayer = false,
            arrowNumber = arrowNumber,
            isTieBreaker = isTieBreaker
        )
    }

    /**
     * Generates realistic tournament wind for a match or set.
     */
    fun generateMatchWind(roundIndex: Int, isKnockout: Boolean): WindState {
        val minSpeed = if (isKnockout) 1.5f else 0.5f
        val maxSpeed = if (isKnockout) 6.5f else 5.5f
        val rawSpeed = minSpeed + random.nextFloat() * (maxSpeed - minSpeed)
        val steppedSpeed = (rawSpeed * 2f).roundToInt() / 2f
        val angle = (random.nextFloat() * 2f * PI.toFloat()) - PI.toFloat()
        return WindState(speedMps = steppedSpeed, angleRad = angle)
    }

    fun generatePracticeWind(speedMps: Float, mode: PracticeWindDirectionMode): WindState {
        val angle = when (mode) {
            PracticeWindDirectionMode.LEFT -> PI.toFloat()
            PracticeWindDirectionMode.RIGHT -> 0f
            PracticeWindDirectionMode.HEAD_TAIL -> if (random.nextBoolean()) -PI.toFloat() / 2f else PI.toFloat() / 2f
            PracticeWindDirectionMode.RANDOM_EACH_SHOT -> (random.nextFloat() * 2f * PI.toFloat()) - PI.toFloat()
        }
        return WindState(speedMps = speedMps, angleRad = angle)
    }

    /**
     * Generates a 9-round Round-Robin schedule for 10 archers using the circle method.
     */
    fun generateRoundRobinSchedule(archerIds: List<String>): List<LeagueFixture> {
        require(archerIds.size == 10) { "Round-robin requires 10 archers" }
        val fixtures = mutableListOf<LeagueFixture>()
        val fixed = archerIds.first()
        val rotating = archerIds.drop(1).toMutableList() // 9 items

        for (round in 1..9) {
            val currentList = listOf(fixed) + rotating
            for (i in 0 until 5) {
                val home = currentList[i]
                val away = currentList[9 - i]
                // Alternate home/away for fairness
                if (round % 2 == 1 || i > 0) {
                    fixtures.add(LeagueFixture(roundNumber = round, homeId = home, awayId = away))
                } else {
                    fixtures.add(LeagueFixture(roundNumber = round, homeId = away, awayId = home))
                }
            }
            // Rotate clockwise
            val last = rotating.removeAt(rotating.lastIndex)
            rotating.add(0, last)
        }
        return fixtures
    }

    /**
     * Automatically simulates an AI-vs-AI League match (4 arrows on 100cm Tokuten-mato + Enkin tie-breaker if tied).
     */
    fun simulateAiLeagueMatch(
        fixture: LeagueFixture,
        archersById: Map<String, ArcherProfile>
    ): LeagueFixture {
        val homeArcher = archersById.getValue(fixture.homeId)
        val awayArcher = archersById.getValue(fixture.awayId)
        val wind = generateMatchWind(fixture.roundNumber, isKnockout = false)

        val homeShots = (1..4).map { arrowNum ->
            generateAiShot(
                archer = homeArcher,
                wind = wind,
                targetSpec = TargetSpec.TOKUTEN_100CM,
                isKnockoutOrIzume = false,
                arrowNumber = arrowNum
            )
        }
        val awayShots = (1..4).map { arrowNum ->
            generateAiShot(
                archer = awayArcher,
                wind = wind,
                targetSpec = TargetSpec.TOKUTEN_100CM,
                isKnockoutOrIzume = false,
                arrowNumber = arrowNum
            )
        }

        val homePts = homeShots.sumOf { it.points }
        val awayPts = awayShots.sumOf { it.points }
        val homeTens = homeShots.count { it.points == 10 }
        val awayTens = awayShots.count { it.points == 10 }
        var homeTotalMm = homeShots.sumOf { it.distanceMm.toDouble() }.toFloat()
        var awayTotalMm = awayShots.sumOf { it.distanceMm.toDouble() }.toFloat()
        var homeArrowCount = 4
        var awayArrowCount = 4

        var winnerId: String
        var decidedByEnkin = false
        var enkinHomeMm: Float? = null
        var enkinAwayMm: Float? = null

        if (homePts > awayPts) {
            winnerId = homeArcher.id
        } else if (awayPts > homePts) {
            winnerId = awayArcher.id
        } else {
            // League Tie-Breaker ("Enkin"): 1 sudden-death arrow each; closest to exact center in mm wins
            decidedByEnkin = true
            val homeEnkin = generateAiShot(
                archer = homeArcher,
                wind = wind,
                targetSpec = TargetSpec.TOKUTEN_100CM,
                isKnockoutOrIzume = true,
                arrowNumber = 5,
                isTieBreaker = true
            )
            val awayEnkin = generateAiShot(
                archer = awayArcher,
                wind = wind,
                targetSpec = TargetSpec.TOKUTEN_100CM,
                isKnockoutOrIzume = true,
                arrowNumber = 5,
                isTieBreaker = true
            )
            enkinHomeMm = homeEnkin.distanceMm
            enkinAwayMm = awayEnkin.distanceMm
            homeTotalMm += homeEnkin.distanceMm
            awayTotalMm += awayEnkin.distanceMm
            homeArrowCount = 5
            awayArrowCount = 5
            winnerId = if (homeEnkin.distanceMm <= awayEnkin.distanceMm) homeArcher.id else awayArcher.id
        }

        return fixture.copy(
            completed = true,
            homePoints = homePts,
            awayPoints = awayPts,
            homeTens = homeTens,
            awayTens = awayTens,
            homeTotalDistMm = homeTotalMm,
            awayTotalDistMm = awayTotalMm,
            homeArrowsCount = homeArrowCount,
            awayArrowsCount = awayArrowCount,
            winnerId = winnerId,
            decidedByEnkin = decidedByEnkin,
            enkinHomeMm = enkinHomeMm,
            enkinAwayMm = enkinAwayMm
        )
    }

    /**
     * Simulates an AI-vs-AI Knockout match with authentic Tekichu Hit/Miss and shrinking Izume tie-breaker.
     */
    fun simulateAiKnockoutMatch(
        match: KnockoutMatch,
        archersById: Map<String, ArcherProfile>
    ): KnockoutMatch {
        val archerA = archersById.getValue(match.archerAId)
        val archerB = archersById.getValue(match.archerBId)
        val markersA = mutableListOf<String>()
        val markersB = mutableListOf<String>()
        var hitsA = 0
        var hitsB = 0

        val sets = match.roundType.setsCount
        for (setIdx in 1..sets) {
            val wind = generateMatchWind(setIdx, isKnockout = true)
            for (arrow in 1..4) {
                val shotA = generateAiShot(
                    archer = archerA,
                    wind = wind,
                    targetSpec = TargetSpec.KASUMI_36CM,
                    isKnockoutOrIzume = true,
                    arrowNumber = (setIdx - 1) * 4 + arrow
                )
                val shotB = generateAiShot(
                    archer = archerB,
                    wind = wind,
                    targetSpec = TargetSpec.KASUMI_36CM,
                    isKnockoutOrIzume = true,
                    arrowNumber = (setIdx - 1) * 4 + arrow
                )
                if (shotA.isHit) hitsA++
                if (shotB.isHit) hitsB++
                markersA.add(shotA.tekichuSymbol)
                markersB.add(shotB.tekichuSymbol)
            }
        }

        if (hitsA != hitsB) {
            val winner = if (hitsA > hitsB) archerA.id else archerB.id
            return match.copy(
                completed = true,
                hitsA = hitsA,
                hitsB = hitsB,
                markersA = markersA,
                markersB = markersB,
                winnerId = winner,
                summaryNote = "$hitsA–$hitsB"
            )
        }

        // Izume tie-breaker:
        // Rounds 1-2: 36cm (radius 58)
        // Rounds 3-4: Shrunk to 24cm (radius 38)
        // Round 5+: Enkin (closest in mm)
        val izumeWind = generateMatchWind(99, isKnockout = true)
        var shrunk = false
        for (izumeRound in 1..4) {
            val target = if (izumeRound >= 3) {
                shrunk = true
                TargetSpec.IZUME_24CM
            } else {
                TargetSpec.KASUMI_36CM
            }
            val shotA = generateAiShot(archerA, izumeWind, target, true, izumeRound, true)
            val shotB = generateAiShot(archerB, izumeWind, target, true, izumeRound, true)
            markersA.add(shotA.tekichuSymbol)
            markersB.add(shotB.tekichuSymbol)
            if (shotA.isHit != shotB.isHit) {
                if (shotA.isHit) hitsA++ else hitsB++
                val winner = if (shotA.isHit) archerA.id else archerB.id
                val note = if (shrunk) "Izume R$izumeRound (24cm)" else "Izume R$izumeRound"
                return match.copy(
                    completed = true,
                    hitsA = hitsA,
                    hitsB = hitsB,
                    markersA = markersA,
                    markersB = markersB,
                    winnerId = winner,
                    izumeRoundsPlayed = izumeRound,
                    shrunkTo24cm = shrunk,
                    summaryNote = note
                )
            }
        }

        // Round 5: Enkin (closest to exact center in mm wins)
        val enkinA = generateAiShot(archerA, izumeWind, TargetSpec.IZUME_24CM, true, 5, true)
        val enkinB = generateAiShot(archerB, izumeWind, TargetSpec.IZUME_24CM, true, 5, true)
        val aWins = enkinA.distanceMm <= enkinB.distanceMm
        if (aWins) hitsA++ else hitsB++
        val winner = if (aWins) archerA.id else archerB.id
        val winningMm = if (aWins) enkinA.distanceMm else enkinB.distanceMm
        return match.copy(
            completed = true,
            hitsA = hitsA,
            hitsB = hitsB,
            markersA = markersA,
            markersB = markersB,
            winnerId = winner,
            izumeRoundsPlayed = 5,
            shrunkTo24cm = true,
            decidedByEnkin = true,
            summaryNote = "Enkin (${ winningMm.roundToInt() } mm)"
        )
    }

    /**
     * Computes League Standings strictly sorted by:
     * 1) Wins (descending)
     * 2) Total Points (descending)
     * 3) Head-to-Head result
     * 4) Total 10s (descending)
     * 5) Lowest average distance from center (ascending)
     */
    fun computeStandings(
        archers: List<ArcherProfile>,
        fixtures: List<LeagueFixture>
    ): List<StandingsEntry> {
        data class RawStats(
            val archer: ArcherProfile,
            var played: Int = 0,
            var wins: Int = 0,
            var losses: Int = 0,
            var totalPoints: Int = 0,
            var totalTens: Int = 0,
            var totalDistMm: Float = 0f,
            var totalArrows: Int = 0
        ) {
            val avgDistMm: Float
                get() = if (totalArrows == 0) 999f else totalDistMm / totalArrows.toFloat()
        }

        val statsMap = archers.associate { it.id to RawStats(it) }
        // Track head-to-head winner: pair(idA, idB) -> winnerId
        val headToHeadWinner = mutableMapOf<Pair<String, String>, String>()

        for (f in fixtures) {
            if (!f.completed) continue
            val home = statsMap[f.homeId] ?: continue
            val away = statsMap[f.awayId] ?: continue

            home.played++
            away.played++
            home.totalPoints += f.homePoints
            away.totalPoints += f.awayPoints
            home.totalTens += f.homeTens
            away.totalTens += f.awayTens
            home.totalDistMm += f.homeTotalDistMm
            away.totalDistMm += f.awayTotalDistMm
            home.totalArrows += f.homeArrowsCount
            away.totalArrows += f.awayArrowsCount

            if (f.winnerId == f.homeId) {
                home.wins++
                away.losses++
            } else if (f.winnerId == f.awayId) {
                away.wins++
                home.losses++
            }
            f.winnerId?.let { w ->
                headToHeadWinner[f.homeId to f.awayId] = w
                headToHeadWinner[f.awayId to f.homeId] = w
            }
        }

        val sorted = statsMap.values.sortedWith { a, b ->
            // 1) Wins descending
            val winCmp = b.wins.compareTo(a.wins)
            if (winCmp != 0) return@sortedWith winCmp

            // 2) Total Points descending
            val ptsCmp = b.totalPoints.compareTo(a.totalPoints)
            if (ptsCmp != 0) return@sortedWith ptsCmp

            // 3) Head-to-Head result
            val h2hWinner = headToHeadWinner[a.archer.id to b.archer.id]
            if (h2hWinner == a.archer.id) return@sortedWith -1
            if (h2hWinner == b.archer.id) return@sortedWith 1

            // 4) Total 10s descending
            val tensCmp = b.totalTens.compareTo(a.totalTens)
            if (tensCmp != 0) return@sortedWith tensCmp

            // 5) Lowest average distance from center ascending
            val distCmp = a.avgDistMm.compareTo(b.avgDistMm)
            if (distCmp != 0) return@sortedWith distCmp

            a.archer.name.compareTo(b.archer.name)
        }

        return sorted.mapIndexed { idx, raw ->
            val rank = idx + 1
            StandingsEntry(
                rank = rank,
                archer = raw.archer,
                matchesPlayed = raw.played,
                wins = raw.wins,
                losses = raw.losses,
                totalPoints = raw.totalPoints,
                totalTens = raw.totalTens,
                avgDistanceMm = if (raw.totalArrows == 0) 0f else raw.avgDistMm,
                qualified = rank <= 8
            )
        }
    }
}
