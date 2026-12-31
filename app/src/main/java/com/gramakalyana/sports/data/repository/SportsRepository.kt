package com.gramakalyana.sports.data.repository

import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.gramakalyana.sports.GramaKalyanaApplication
import com.gramakalyana.sports.data.local.*
import com.gramakalyana.sports.data.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class TournamentDto(
    val id: String = "",
    val name: String = "",
    val sportType: String = "KABADDI",
    val startDate: Long = 0L,
    val endDate: Long = 0L,
    val venue: String = "",
    val organizerId: String = ""
) {
    fun toDomain(): Tournament {
        val sport = try { SportType.valueOf(sportType) } catch (e: Exception) { SportType.KABADDI }
        return Tournament(
            id = id,
            name = name,
            sportType = sport,
            startDate = startDate,
            endDate = endDate,
            venue = venue,
            organizerId = organizerId
        )
    }
}

fun Tournament.toDto(): TournamentDto {
    return TournamentDto(
        id = id,
        name = name,
        sportType = sportType.name,
        startDate = startDate,
        endDate = endDate,
        venue = venue,
        organizerId = organizerId
    )
}

data class MatchDto(
    val id: String = "",
    val tournamentId: String = "",
    val teamAId: String = "",
    val teamBId: String = "",
    val status: String = "SCHEDULED",
    val startTime: Long = 0L,
    val endTime: Long? = null,
    val winnerId: String? = null,
    val manOfTheMatchId: String? = null,
    val score: Score? = null
) {
    fun toDomain(): Match {
        val matchStatus = try { MatchStatus.valueOf(status) } catch (e: Exception) { MatchStatus.SCHEDULED }
        return Match(
            id = id,
            tournamentId = tournamentId,
            teamAId = teamAId,
            teamBId = teamBId,
            status = matchStatus,
            startTime = startTime,
            endTime = endTime,
            winnerId = winnerId,
            manOfTheMatchId = manOfTheMatchId,
            score = score
        )
    }
}

fun Match.toDto(): MatchDto {
    return MatchDto(
        id = id,
        tournamentId = tournamentId,
        teamAId = teamAId,
        teamBId = teamBId,
        status = status.name,
        startTime = startTime,
        endTime = endTime,
        winnerId = winnerId,
        manOfTheMatchId = manOfTheMatchId,
        score = score
    )
}

class SportsRepository(private val localDb: AppDatabase = GramaKalyanaApplication.instance.database) {
    private val database: DatabaseReference = FirebaseDatabase.getInstance().reference

    private fun TournamentEntity.toDomain(): Tournament {
        val sport = try { SportType.valueOf(sportType) } catch (e: Exception) { SportType.KABADDI }
        return Tournament(
            id = id,
            name = name,
            sportType = sport,
            venue = venue,
            startDate = startDate,
            organizerId = organizerId
        )
    }

    private fun TeamEntity.toDomain(): Team {
        return Team(
            id = id,
            name = name,
            villageName = villageName,
            tournamentId = tournamentId
        )
    }

    private fun PlayerEntity.toDomain(): Player {
        val statsMap = try {
            if (statsJson.isNotBlank()) {
                statsJson.split(";").associate {
                    val parts = it.split(":")
                    parts[0] to (parts.getOrNull(1)?.toIntOrNull() ?: 0)
                }
            } else emptyMap()
        } catch (e: Exception) {
            emptyMap()
        }
        return Player(
            id = id,
            name = name,
            teamId = teamId,
            position = position.ifBlank { null },
            jerseyNumber = jerseyNumber.toIntOrNull(),
            careerPoints = careerPoints,
            momCount = momCount,
            stats = statsMap
        )
    }

    private fun Player.toEntity(): PlayerEntity {
        val statsStr = stats.entries.joinToString(";") { "${it.key}:${it.value}" }
        return PlayerEntity(
            id = id,
            name = name,
            teamId = teamId,
            jerseyNumber = jerseyNumber?.toString() ?: "",
            position = position ?: "",
            role = "",
            careerPoints = careerPoints,
            momCount = momCount,
            statsJson = statsStr
        )
    }

    private fun MatchEntity.toDomain(): Match {
        val matchStatus = try { MatchStatus.valueOf(status) } catch (e: Exception) { MatchStatus.SCHEDULED }
        val scoreObj = when (sportType) {
            "KABADDI" -> Score(type = "KABADDI", teamAScore = scoreA, teamBScore = scoreB)
            "VOLLEYBALL" -> Score(type = "VOLLEYBALL", teamASets = scoreA, teamBSets = scoreB)
            "CRICKET" -> Score(type = "CRICKET", teamARuns = scoreA, teamBRuns = scoreB)
            "SOCCER" -> Score(type = "SOCCER", teamAGoals = scoreA, teamBGoals = scoreB)
            else -> Score(type = sportType)
        }
        return Match(
            id = id,
            tournamentId = tournamentId,
            teamAId = teamAId,
            teamBId = teamBId,
            status = matchStatus,
            startTime = if (startTime > 0L) startTime else lastUpdated,
            score = scoreObj
        )
    }

    private fun Match.toEntity(): MatchEntity {
        val typeStr = score?.type ?: "KABADDI"
        val sA = score?.let {
            when (it.type) {
                "KABADDI" -> it.teamAScore
                "VOLLEYBALL" -> it.teamASets
                "CRICKET" -> it.teamARuns
                "SOCCER" -> it.teamAGoals
                else -> 0
            }
        } ?: 0
        val sB = score?.let {
            when (it.type) {
                "KABADDI" -> it.teamBScore
                "VOLLEYBALL" -> it.teamBSets
                "CRICKET" -> it.teamBRuns
                "SOCCER" -> it.teamBGoals
                else -> 0
            }
        } ?: 0
        return MatchEntity(
            id = id,
            tournamentId = tournamentId,
            teamAId = teamAId,
            teamBId = teamBId,
            scoreA = sA,
            scoreB = sB,
            status = status.name,
            sportType = typeStr,
            startTime = startTime,
            lastUpdated = System.currentTimeMillis()
        )
    }

    // Tournament Methods
    suspend fun createTournament(tournament: Tournament) = withContext(Dispatchers.IO) {
        localDb.tournamentDao().insertTournament(
            TournamentEntity(
                id = tournament.id,
                name = tournament.name,
                sportType = tournament.sportType.name,
                venue = tournament.venue,
                startDate = tournament.startDate,
                organizerId = tournament.organizerId
            )
        )

        try {
            database.child("tournaments").child(tournament.id).setValue(tournament.toDto())
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun getTournaments(): Flow<List<Tournament>> = callbackFlow {
        launch(Dispatchers.IO) {
            val initialLocal = localDb.tournamentDao().getAllTournaments().map { it.toDomain() }
            trySend(initialLocal)
        }

        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val remoteList = snapshot.children.mapNotNull { it.getValue(TournamentDto::class.java)?.toDomain() }
                launch(Dispatchers.IO) {
                    remoteList.forEach { t ->
                        localDb.tournamentDao().insertTournament(
                            TournamentEntity(
                                id = t.id,
                                name = t.name,
                                sportType = t.sportType.name,
                                venue = t.venue,
                                startDate = t.startDate,
                                organizerId = t.organizerId
                            )
                        )
                    }
                    val combined = localDb.tournamentDao().getAllTournaments().map { it.toDomain() }
                    trySend(if (combined.isNotEmpty()) combined else remoteList)
                }
            }
            override fun onCancelled(error: DatabaseError) {
                launch(Dispatchers.IO) {
                    val fallback = localDb.tournamentDao().getAllTournaments().map { it.toDomain() }
                    trySend(fallback)
                }
            }
        }
        database.child("tournaments").addValueEventListener(listener)
        awaitClose { database.child("tournaments").removeEventListener(listener) }
    }

    fun getTournament(tournamentId: String): Flow<Tournament?> = callbackFlow {
        launch(Dispatchers.IO) {
            val local = localDb.tournamentDao().getTournamentById(tournamentId)?.toDomain()
            if (local != null) trySend(local)
        }

        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val dto = snapshot.getValue(TournamentDto::class.java)
                val t = dto?.toDomain()
                if (t != null) {
                    launch(Dispatchers.IO) {
                        localDb.tournamentDao().insertTournament(
                            TournamentEntity(
                                id = t.id,
                                name = t.name,
                                sportType = t.sportType.name,
                                venue = t.venue,
                                startDate = t.startDate,
                                organizerId = t.organizerId
                            )
                        )
                        trySend(t)
                    }
                }
            }
            override fun onCancelled(error: DatabaseError) {
                launch(Dispatchers.IO) {
                    val fallback = localDb.tournamentDao().getTournamentById(tournamentId)?.toDomain()
                    trySend(fallback)
                }
            }
        }
        database.child("tournaments").child(tournamentId).addValueEventListener(listener)
        awaitClose { database.child("tournaments").child(tournamentId).removeEventListener(listener) }
    }

    // Team Methods
    suspend fun addTeam(team: Team) = withContext(Dispatchers.IO) {
        localDb.teamDao().insertTeam(
            TeamEntity(
                id = team.id,
                name = team.name,
                villageName = team.villageName,
                tournamentId = team.tournamentId
            )
        )

        try {
            database.child("teams").child(team.id).setValue(team)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun deleteTeam(teamId: String) = withContext(Dispatchers.IO) {
        localDb.teamDao().deleteTeam(teamId)
        try {
            database.child("teams").child(teamId).removeValue()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun getAllTeams(): Flow<List<Team>> = callbackFlow {
        launch(Dispatchers.IO) {
            val initialLocal = localDb.teamDao().getAllTeams().map { it.toDomain() }
            trySend(initialLocal)
        }

        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val remoteList = snapshot.children.mapNotNull { it.getValue(Team::class.java) }
                launch(Dispatchers.IO) {
                    remoteList.forEach { team ->
                        localDb.teamDao().insertTeam(
                            TeamEntity(
                                id = team.id,
                                name = team.name,
                                villageName = team.villageName,
                                tournamentId = team.tournamentId
                            )
                        )
                    }
                    val combined = localDb.teamDao().getAllTeams().map { it.toDomain() }
                    trySend(if (combined.isNotEmpty()) combined else remoteList)
                }
            }
            override fun onCancelled(error: DatabaseError) {
                launch(Dispatchers.IO) {
                    val fallback = localDb.teamDao().getAllTeams().map { it.toDomain() }
                    trySend(fallback)
                }
            }
        }
        database.child("teams").addValueEventListener(listener)
        awaitClose { database.child("teams").removeEventListener(listener) }
    }

    fun getTeams(tournamentId: String): Flow<List<Team>> = callbackFlow {
        launch(Dispatchers.IO) {
            val initialLocal = localDb.teamDao().getTeamsForTournament(tournamentId).map { it.toDomain() }
            trySend(initialLocal)
        }

        val query = database.child("teams").orderByChild("tournamentId").equalTo(tournamentId)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val remoteList = snapshot.children.mapNotNull { it.getValue(Team::class.java) }
                launch(Dispatchers.IO) {
                    remoteList.forEach { team ->
                        localDb.teamDao().insertTeam(
                            TeamEntity(
                                id = team.id,
                                name = team.name,
                                villageName = team.villageName,
                                tournamentId = team.tournamentId
                            )
                        )
                    }
                    val combined = localDb.teamDao().getTeamsForTournament(tournamentId).map { it.toDomain() }
                    trySend(if (combined.isNotEmpty()) combined else remoteList)
                }
            }
            override fun onCancelled(error: DatabaseError) {
                launch(Dispatchers.IO) {
                    val fallback = localDb.teamDao().getTeamsForTournament(tournamentId).map { it.toDomain() }
                    trySend(fallback)
                }
            }
        }
        query.addValueEventListener(listener)
        awaitClose { query.removeEventListener(listener) }
    }

    fun getTeam(teamId: String): Flow<Team?> = callbackFlow {
        launch(Dispatchers.IO) {
            val local = localDb.teamDao().getTeamById(teamId)?.toDomain()
            if (local != null) trySend(local)
        }

        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val team = snapshot.getValue(Team::class.java)
                if (team != null) {
                    launch(Dispatchers.IO) {
                        localDb.teamDao().insertTeam(
                            TeamEntity(
                                id = team.id,
                                name = team.name,
                                villageName = team.villageName,
                                tournamentId = team.tournamentId
                            )
                        )
                        trySend(team)
                    }
                }
            }
            override fun onCancelled(error: DatabaseError) {
                launch(Dispatchers.IO) {
                    val fallback = localDb.teamDao().getTeamById(teamId)?.toDomain()
                    trySend(fallback)
                }
            }
        }
        database.child("teams").child(teamId).addValueEventListener(listener)
        awaitClose { database.child("teams").child(teamId).removeEventListener(listener) }
    }

    // Player Methods
    suspend fun addPlayer(player: Player, teamId: String) = withContext(Dispatchers.IO) {
        val playerWithTeam = player.copy(teamId = if (teamId == "global") "" else teamId)
        localDb.playerDao().insertPlayer(playerWithTeam.toEntity())

        try {
            database.child("players").child(player.id).setValue(playerWithTeam)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun updatePlayer(player: Player) = withContext(Dispatchers.IO) {
        localDb.playerDao().insertPlayer(player.toEntity())

        try {
            database.child("players").child(player.id).setValue(player)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun deletePlayer(playerId: String) = withContext(Dispatchers.IO) {
        localDb.playerDao().deletePlayer(playerId)
        try {
            database.child("players").child(playerId).removeValue()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun getPlayers(teamId: String): Flow<List<Player>> = callbackFlow {
        launch(Dispatchers.IO) {
            val initialLocal = if (teamId == "global") {
                localDb.playerDao().getAllPlayers().map { it.toDomain() }
            } else {
                localDb.playerDao().getPlayersForTeam(teamId).map { it.toDomain() }
            }
            trySend(initialLocal)
        }

        val query = if (teamId == "global") database.child("players") else database.child("players").orderByChild("teamId").equalTo(teamId)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val remoteList = snapshot.children.mapNotNull { it.getValue(Player::class.java) }
                launch(Dispatchers.IO) {
                    remoteList.forEach { player ->
                        localDb.playerDao().insertPlayer(player.toEntity())
                    }
                    val combined = if (teamId == "global") {
                        localDb.playerDao().getAllPlayers().map { it.toDomain() }
                    } else {
                        localDb.playerDao().getPlayersForTeam(teamId).map { it.toDomain() }
                    }
                    trySend(if (combined.isNotEmpty()) combined else remoteList)
                }
            }
            override fun onCancelled(error: DatabaseError) {
                launch(Dispatchers.IO) {
                    val fallback = if (teamId == "global") {
                        localDb.playerDao().getAllPlayers().map { it.toDomain() }
                    } else {
                        localDb.playerDao().getPlayersForTeam(teamId).map { it.toDomain() }
                    }
                    trySend(fallback)
                }
            }
        }
        query.addValueEventListener(listener)
        awaitClose { query.removeEventListener(listener) }
    }

    fun getPlayer(playerId: String): Flow<Player?> = callbackFlow {
        launch(Dispatchers.IO) {
            val local = localDb.playerDao().getPlayerById(playerId)?.toDomain()
            if (local != null) trySend(local)
        }

        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val player = snapshot.getValue(Player::class.java)
                if (player != null) {
                    launch(Dispatchers.IO) {
                        localDb.playerDao().insertPlayer(player.toEntity())
                        trySend(player)
                    }
                }
            }
            override fun onCancelled(error: DatabaseError) {
                launch(Dispatchers.IO) {
                    val fallback = localDb.playerDao().getPlayerById(playerId)?.toDomain()
                    trySend(fallback)
                }
            }
        }
        database.child("players").child(playerId).addValueEventListener(listener)
        awaitClose { database.child("players").child(playerId).removeEventListener(listener) }
    }

    fun getAllPlayers(): Flow<List<Player>> = getPlayers("global")

    suspend fun incrementPlayerStat(playerId: String, statKey: String, increment: Int = 1) = withContext(Dispatchers.IO) {
        try {
            val playerRef = database.child("players").child(playerId)
            val localEntity = localDb.playerDao().getPlayerById(playerId)
            val currentPlayer = localEntity?.toDomain()

            val currentStats = currentPlayer?.stats ?: emptyMap()
            val currentStatVal = currentStats[statKey] ?: 0
            val newStatVal = currentStatVal + increment
            val updatedStats = currentStats.toMutableMap().apply { put(statKey, newStatVal) }

            val currentCareerPts = currentPlayer?.careerPoints ?: 0
            val isScoringStat = statKey in listOf("runs", "goals", "raid_points", "tackle_points", "points", "wickets", "attacks", "blocks")
            val newCareerPts = if (isScoringStat) {
                (currentCareerPts + increment).coerceAtLeast(0)
            } else {
                currentCareerPts
            }

            val updatedPlayer = currentPlayer?.copy(
                stats = updatedStats,
                careerPoints = newCareerPts
            ) ?: Player(
                id = playerId,
                stats = updatedStats,
                careerPoints = newCareerPts
            )

            // Store locally in Room DB immediately so UI updates
            localDb.playerDao().insertPlayer(updatedPlayer.toEntity())

            // Sync to Firebase
            playerRef.child("stats").setValue(updatedStats)
            playerRef.child("careerPoints").setValue(newCareerPts)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun updatePlayerStats(
        playerId: String,
        careerPoints: Int,
        momCount: Int,
        stats: Map<String, Int>
    ) = withContext(Dispatchers.IO) {
        try {
            val localEntity = localDb.playerDao().getPlayerById(playerId)
            val currentPlayer = localEntity?.toDomain() ?: Player(id = playerId)
            val updatedPlayer = currentPlayer.copy(
                careerPoints = careerPoints,
                momCount = momCount,
                stats = stats
            )
            localDb.playerDao().insertPlayer(updatedPlayer.toEntity())

            val playerRef = database.child("players").child(playerId)
            playerRef.child("careerPoints").setValue(careerPoints)
            playerRef.child("momCount").setValue(momCount)
            playerRef.child("stats").setValue(stats)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    // Match & Scoring Methods
    suspend fun createMatch(match: Match) = withContext(Dispatchers.IO) {
        val sportType = match.score?.type ?: "KABADDI"
        localDb.matchDao().insertMatch(
            MatchEntity(
                id = match.id,
                tournamentId = match.tournamentId,
                teamAId = match.teamAId,
                teamBId = match.teamBId,
                scoreA = 0,
                scoreB = 0,
                status = match.status.name,
                sportType = sportType,
                startTime = match.startTime,
                lastUpdated = System.currentTimeMillis()
            )
        )

        try {
            database.child("matches").child(match.id).setValue(match.toDto())
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun updateMatchScore(matchId: String, score: Score) = withContext(Dispatchers.IO) {
        val scoreA = when(score.type) {
            "KABADDI" -> score.teamAScore
            "VOLLEYBALL" -> score.teamASets
            "CRICKET" -> score.teamARuns
            "SOCCER" -> score.teamAGoals
            else -> 0
        }
        val scoreB = when(score.type) {
            "KABADDI" -> score.teamBScore
            "VOLLEYBALL" -> score.teamBSets
            "CRICKET" -> score.teamBRuns
            "SOCCER" -> score.teamBGoals
            else -> 0
        }
        localDb.matchDao().getMatchById(matchId)?.let {
            localDb.matchDao().insertMatch(it.copy(scoreA = scoreA, scoreB = scoreB, sportType = score.type, lastUpdated = System.currentTimeMillis()))
        }

        try {
            database.child("matches").child(matchId).child("score").setValue(score)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun updateMatchStatus(matchId: String, status: MatchStatus) = withContext(Dispatchers.IO) {
        localDb.matchDao().getMatchById(matchId)?.let {
            localDb.matchDao().insertMatch(it.copy(status = status.name, lastUpdated = System.currentTimeMillis()))
        }

        try {
            database.child("matches").child(matchId).child("status").setValue(status.name)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun updateManOfTheMatch(matchId: String, playerId: String) = withContext(Dispatchers.IO) {
        try {
            val matchRef = database.child("matches").child(matchId)
            matchRef.child("manOfTheMatchId").setValue(playerId)

            val localEntity = localDb.playerDao().getPlayerById(playerId)
            if (localEntity != null) {
                val p = localEntity.toDomain()
                val updated = p.copy(momCount = p.momCount + 1)
                localDb.playerDao().insertPlayer(updated.toEntity())
                database.child("players").child(playerId).child("momCount").setValue(updated.momCount)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun completeMatch(matchId: String, winnerId: String?) = withContext(Dispatchers.IO) {
        localDb.matchDao().getMatchById(matchId)?.let {
            localDb.matchDao().insertMatch(it.copy(status = MatchStatus.COMPLETED.name, lastUpdated = System.currentTimeMillis()))
        }

        try {
            database.child("matches").child(matchId).child("status").setValue(MatchStatus.COMPLETED.name)
            database.child("matches").child(matchId).child("winnerId").setValue(winnerId)
            database.child("matches").child(matchId).child("endTime").setValue(System.currentTimeMillis())
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun observeMatch(matchId: String): Flow<Match?> = callbackFlow {
        launch(Dispatchers.IO) {
            val local = localDb.matchDao().getMatchById(matchId)?.toDomain()
            if (local != null) trySend(local)
        }

        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val dto = snapshot.getValue(MatchDto::class.java)
                val match = dto?.toDomain()
                if (match != null) {
                    launch(Dispatchers.IO) {
                        localDb.matchDao().insertMatch(match.toEntity())
                        trySend(match)
                    }
                }
            }
            override fun onCancelled(error: DatabaseError) {
                launch(Dispatchers.IO) {
                    val fallback = localDb.matchDao().getMatchById(matchId)?.toDomain()
                    trySend(fallback)
                }
            }
        }
        database.child("matches").child(matchId).addValueEventListener(listener)
        awaitClose { database.child("matches").child(matchId).removeEventListener(listener) }
    }

    fun observeLiveMatches(): Flow<List<Match>> = callbackFlow {
        launch(Dispatchers.IO) {
            val initialLocal = localDb.matchDao().getAllMatches().map { it.toDomain() }
            trySend(initialLocal)
        }

        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val remoteList = snapshot.children.mapNotNull { it.getValue(MatchDto::class.java)?.toDomain() }
                launch(Dispatchers.IO) {
                    remoteList.forEach { m ->
                        localDb.matchDao().insertMatch(m.toEntity())
                    }
                    val combined = localDb.matchDao().getAllMatches().map { it.toDomain() }
                    trySend(if (combined.isNotEmpty()) combined else remoteList)
                }
            }
            override fun onCancelled(error: DatabaseError) {
                launch(Dispatchers.IO) {
                    val fallback = localDb.matchDao().getAllMatches().map { it.toDomain() }
                    trySend(fallback)
                }
            }
        }
        database.child("matches").addValueEventListener(listener)
        awaitClose { database.child("matches").removeEventListener(listener) }
    }

    fun observeMatchScore(matchId: String): Flow<Score?> = callbackFlow {
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val score = snapshot.getValue(Score::class.java)
                trySend(score)
            }
            override fun onCancelled(error: DatabaseError) {}
        }
        database.child("matches").child(matchId).child("score").addValueEventListener(listener)
        awaitClose { database.child("matches").child(matchId).child("score").removeEventListener(listener) }
    }
}
