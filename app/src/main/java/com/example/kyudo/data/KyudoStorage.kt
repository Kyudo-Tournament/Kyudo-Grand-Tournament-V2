package com.example.kyudo.data

import android.content.Context
import android.content.SharedPreferences
import com.example.kyudo.model.KnockoutMatch
import com.example.kyudo.model.KnockoutRoundType
import com.example.kyudo.model.LeagueFixture
import com.example.kyudo.model.TournamentPhase
import org.json.JSONArray
import org.json.JSONObject

data class PersistedSeasonState(
    val playerName: String,
    val seasonNumber: Int,
    val careerChampionships: Int,
    val bestFourArrowScore: Int,
    val phase: TournamentPhase,
    val currentLeagueRound: Int,
    val fixtures: List<LeagueFixture>,
    val quarterfinals: List<KnockoutMatch>,
    val semifinals: List<KnockoutMatch>,
    val finalMatch: KnockoutMatch?,
    val championId: String?,
    val hasActiveTournament: Boolean
)

class KyudoStorage(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("kyudo_grand_tournament_v2_prefs", Context.MODE_PRIVATE)

    fun saveState(state: PersistedSeasonState) {
        prefs.edit().apply {
            putString("player_name", state.playerName)
            putInt("season_number", state.seasonNumber)
            putInt("career_championships", state.careerChampionships)
            putInt("best_four_arrow_score", state.bestFourArrowScore)
            putString("phase", state.phase.name)
            putInt("current_league_round", state.currentLeagueRound)
            putString("fixtures_json", encodeFixtures(state.fixtures))
            putString("qf_json", encodeKnockouts(state.quarterfinals))
            putString("sf_json", encodeKnockouts(state.semifinals))
            putString("final_json", state.finalMatch?.let { encodeKnockout(it).toString() })
            putString("champion_id", state.championId)
            putBoolean("has_active_tournament", state.hasActiveTournament)
            apply()
        }
    }

    fun loadState(): PersistedSeasonState? {
        val playerName = prefs.getString("player_name", "Takeshi") ?: "Takeshi"
        val seasonNumber = prefs.getInt("season_number", 1)
        val careerChampionships = prefs.getInt("career_championships", 0)
        val bestScore = prefs.getInt("best_four_arrow_score", 0)
        val hasActive = prefs.getBoolean("has_active_tournament", false)
        val fixturesRaw = prefs.getString("fixtures_json", null) ?: return PersistedSeasonState(
            playerName = playerName,
            seasonNumber = seasonNumber,
            careerChampionships = careerChampionships,
            bestFourArrowScore = bestScore,
            phase = TournamentPhase.LEAGUE_STAGE,
            currentLeagueRound = 1,
            fixtures = emptyList(),
            quarterfinals = emptyList(),
            semifinals = emptyList(),
            finalMatch = null,
            championId = null,
            hasActiveTournament = false
        )

        val phaseName = prefs.getString("phase", TournamentPhase.LEAGUE_STAGE.name)
        val phase = runCatching { TournamentPhase.valueOf(phaseName!!) }
            .getOrDefault(TournamentPhase.LEAGUE_STAGE)
        val currentRound = prefs.getInt("current_league_round", 1)
        val fixtures = decodeFixtures(fixturesRaw)
        val qf = decodeKnockouts(prefs.getString("qf_json", "[]") ?: "[]")
        val sf = decodeKnockouts(prefs.getString("sf_json", "[]") ?: "[]")
        val finalRaw = prefs.getString("final_json", null)
        val finalMatch = finalRaw?.takeIf { it.isNotBlank() }?.let {
            runCatching { decodeKnockout(JSONObject(it)) }.getOrNull()
        }
        val championId = prefs.getString("champion_id", null)

        return PersistedSeasonState(
            playerName = playerName,
            seasonNumber = seasonNumber,
            careerChampionships = careerChampionships,
            bestFourArrowScore = bestScore,
            phase = phase,
            currentLeagueRound = currentRound,
            fixtures = fixtures,
            quarterfinals = qf,
            semifinals = sf,
            finalMatch = finalMatch,
            championId = championId,
            hasActiveTournament = hasActive && fixtures.isNotEmpty()
        )
    }

    private fun encodeFixtures(list: List<LeagueFixture>): String {
        val arr = JSONArray()
        for (f in list) {
            val obj = JSONObject().apply {
                put("roundNumber", f.roundNumber)
                put("homeId", f.homeId)
                put("awayId", f.awayId)
                put("completed", f.completed)
                put("homePoints", f.homePoints)
                put("awayPoints", f.awayPoints)
                put("homeTens", f.homeTens)
                put("awayTens", f.awayTens)
                put("homeTotalDistMm", f.homeTotalDistMm.toDouble())
                put("awayTotalDistMm", f.awayTotalDistMm.toDouble())
                put("homeArrowsCount", f.homeArrowsCount)
                put("awayArrowsCount", f.awayArrowsCount)
                put("winnerId", f.winnerId ?: "")
                put("decidedByEnkin", f.decidedByEnkin)
                if (f.enkinHomeMm != null) put("enkinHomeMm", f.enkinHomeMm.toDouble())
                if (f.enkinAwayMm != null) put("enkinAwayMm", f.enkinAwayMm.toDouble())
            }
            arr.put(obj)
        }
        return arr.toString()
    }

    private fun decodeFixtures(json: String): List<LeagueFixture> {
        return runCatching {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        LeagueFixture(
                            roundNumber = o.optInt("roundNumber", 1),
                            homeId = o.optString("homeId"),
                            awayId = o.optString("awayId"),
                            completed = o.optBoolean("completed", false),
                            homePoints = o.optInt("homePoints", 0),
                            awayPoints = o.optInt("awayPoints", 0),
                            homeTens = o.optInt("homeTens", 0),
                            awayTens = o.optInt("awayTens", 0),
                            homeTotalDistMm = o.optDouble("homeTotalDistMm", 0.0).toFloat(),
                            awayTotalDistMm = o.optDouble("awayTotalDistMm", 0.0).toFloat(),
                            homeArrowsCount = o.optInt("homeArrowsCount", 0),
                            awayArrowsCount = o.optInt("awayArrowsCount", 0),
                            winnerId = o.optString("winnerId").takeIf { it.isNotEmpty() },
                            decidedByEnkin = o.optBoolean("decidedByEnkin", false),
                            enkinHomeMm = if (o.has("enkinHomeMm")) o.optDouble("enkinHomeMm").toFloat() else null,
                            enkinAwayMm = if (o.has("enkinAwayMm")) o.optDouble("enkinAwayMm").toFloat() else null
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeKnockouts(list: List<KnockoutMatch>): String {
        val arr = JSONArray()
        list.forEach { arr.put(encodeKnockout(it)) }
        return arr.toString()
    }

    private fun encodeKnockout(m: KnockoutMatch): JSONObject {
        return JSONObject().apply {
            put("matchId", m.matchId)
            put("roundType", m.roundType.name)
            put("seedA", m.seedA)
            put("seedB", m.seedB)
            put("archerAId", m.archerAId)
            put("archerBId", m.archerBId)
            put("completed", m.completed)
            put("hitsA", m.hitsA)
            put("hitsB", m.hitsB)
            put("markersA", JSONArray(m.markersA))
            put("markersB", JSONArray(m.markersB))
            put("winnerId", m.winnerId ?: "")
            put("izumeRoundsPlayed", m.izumeRoundsPlayed)
            put("shrunkTo24cm", m.shrunkTo24cm)
            put("decidedByEnkin", m.decidedByEnkin)
            put("summaryNote", m.summaryNote)
        }
    }

    private fun decodeKnockouts(json: String): List<KnockoutMatch> {
        return runCatching {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    add(decodeKnockout(arr.getJSONObject(i)))
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun decodeKnockout(o: JSONObject): KnockoutMatch {
        val markersA = mutableListOf<String>()
        o.optJSONArray("markersA")?.let { arr ->
            for (i in 0 until arr.length()) markersA.add(arr.optString(i))
        }
        val markersB = mutableListOf<String>()
        o.optJSONArray("markersB")?.let { arr ->
            for (i in 0 until arr.length()) markersB.add(arr.optString(i))
        }
        val roundType = runCatching {
            KnockoutRoundType.valueOf(o.optString("roundType"))
        }.getOrDefault(KnockoutRoundType.QUARTERFINAL)

        return KnockoutMatch(
            matchId = o.optString("matchId"),
            roundType = roundType,
            seedA = o.optInt("seedA", 1),
            seedB = o.optInt("seedB", 8),
            archerAId = o.optString("archerAId"),
            archerBId = o.optString("archerBId"),
            completed = o.optBoolean("completed", false),
            hitsA = o.optInt("hitsA", 0),
            hitsB = o.optInt("hitsB", 0),
            markersA = markersA,
            markersB = markersB,
            winnerId = o.optString("winnerId").takeIf { it.isNotEmpty() },
            izumeRoundsPlayed = o.optInt("izumeRoundsPlayed", 0),
            shrunkTo24cm = o.optBoolean("shrunkTo24cm", false),
            decidedByEnkin = o.optBoolean("decidedByEnkin", false),
            summaryNote = o.optString("summaryNote", "")
        )
    }
}
