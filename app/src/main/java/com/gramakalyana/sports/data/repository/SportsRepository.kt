package com.gramakalyana.sports.data.repository

import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.gramakalyana.sports.GramaKalyanaApplication
import com.gramakalyana.sports.data.local.*
import com.gramakalyana.sports.data.model.*
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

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
        return Player(
            id = id,
            name = name,
            teamId = teamId,
            position = position.ifBlank { null },
            jerseyNumber = jerseyNumber.toIntOrNull()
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
    suspend fun createTournament(tournament: Tournament) {
        // Always store locally first so local state updates immediately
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

        // Then push to remote database
        try {
            database.child("tournaments").child(tournament.id).setValue(tournament).await()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun getTournaments(): Flow<List<Tournament>> = callbackFlow {
        // Emit local cache immediately
        val initialLocal = localDb.tournamentDao().getAllTournaments().map { it.toDomain() }
        trySend(initialLocal)

        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val remoteList = snapshot.children.mapNotNull { it.getValue(Tournament::class.java) }
                launch {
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
                launch {
                    val fallback = localDb.tournamentDao().getAllTournaments().map { it.toDomain() }
                    trySend(fallback)
                }
            }
        }
        database.child("tournaments").addValueEventListener(listener)
        awaitClose { database.child("tournaments").removeEventListener(listener) }
    }

    fun getTournament(tournamentId: String): Flow<Tournament?> = callbackFlow {
        launch {
            val local = localDb.tournamentDao().getTournamentById(tournamentId)?.toDomain()
            if (local != null) trySend(local)
        }

        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val t = snapshot.getValue(Tournament::class.java)
                if (t != null) {
                    launch {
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
                launch {
                    val fallback = localDb.tournamentDao().getTournamentById(tournamentId)?.toDomain()
                    trySend(fallback)
                }
            }
        }
        database.child("tournaments").child(tournamentId).addValueEventListener(listener)
        awaitClose { database.child("tournaments").child(tournamentId).removeEventListener(listener) }
    }

    // Team Methods
    suspend fun addTeam(team: Team) {
        // Store locally first
        localDb.teamDao().insertTeam(
            TeamEntity(
                id = team.id,
                name = team.name,
                villageName = team.villageName,
                tournamentId = team.tournamentId
            )
        )

        try {
            database.child("teams").child(team.id).setValue(team).await()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun deleteTeam(teamId: String) {
        localDb.teamDao().deleteTeam(teamId)
        try {
            database.child("teams").child(teamId).removeValue().await()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun getAllTeams(): Flow<List<Team>> = callbackFlow {
        val initialLocal = localDb.teamDao().getAllTeams().map { it.toDomain() }
        trySend(initialLocal)

        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val remoteList = snapshot.children.mapNotNull { it.getValue(Team::class.java) }
                launch {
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
                launch {
                    val fallback = localDb.teamDao().getAllTeams().map { it.toDomain() }
                    trySend(fallback)
                }
            }
        }
        database.child("teams").addValueEventListener(listener)
        awaitClose { database.child("teams").removeEventListener(listener) }
    }

    fun getTeams(tournamentId: String): Flow<List<Team>> = callbackFlow {
        val initialLocal = localDb.teamDao().getTeamsForTournament(tournamentId).map { it.toDomain() }
        trySend(initialLocal)

        val query = database.child("teams").orderByChild("tournamentId").equalTo(tournamentId)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val remoteList = snapshot.children.mapNotNull { it.getValue(Team::class.java) }
                launch {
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
                launch {
                    val fallback = localDb.teamDao().getTeamsForTournament(tournamentId).map { it.toDomain() }
                    trySend(fallback)
                }
            }
        }
        query.addValueEventListener(listener)
        awaitClose { query.removeEventListener(listener) }
    }

    fun getTeam(teamId: String): Flow<Team?> = callbackFlow {
        launch {
            val local = localDb.teamDao().getTeamById(teamId)?.toDomain()
            if (local != null) trySend(local)
        }

        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val team = snapshot.getValue(Team::class.java)
                if (team != null) {
                    launch {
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
                launch {
                    val fallback = localDb.teamDao().getTeamById(teamId)?.toDomain()
                    trySend(fallback)
                }
            }
        }
        database.child("teams").child(teamId).addValueEventListener(listener)
        awaitClose { database.child("teams").child(teamId).removeEventListener(listener) }
    }

    // Player Methods
    suspend fun addPlayer(player: Player, teamId: String) {
        val playerWithTeam = player.copy(teamId = if (teamId == "global") "" else teamId)

        // Always store locally first
        localDb.playerDao().insertPlayer(
            PlayerEntity(
                id = player.id,
                name = player.name,
                teamId = playerWithTeam.teamId,
                jerseyNumber = player.jerseyNumber?.toString() ?: "",
                position = player.position ?: "",
                role = ""
            )
        )

        try {
            database.child("players").child(player.id).setValue(playerWithTeam).await()
            if (teamId.isNotBlank() && teamId != "global") {
                val teamRef = database.child("teams").child(teamId)
                val snapshot = teamRef.get().await()
                val team = snapshot.getValue(Team::class.java)
                if (team != null) {
                    val updatedPlayers = team.players.toMutableList()
                    if (!updatedPlayers.contains(player.id)) {
                        updatedPlayers.add(player.id)
                        teamRef.child("players").setValue(updatedPlayers).await()
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun getPlayers(teamId: String): Flow<List<Player>> = callbackFlow {
        val initialLocal = if (teamId == "global") {
            localDb.playerDao().getAllPlayers().map { it.toDomain() }
        } else {
            localDb.playerDao().getPlayersForTeam(teamId).map { it.toDomain() }
        }
        trySend(initialLocal)

        val query = if (teamId == "global") database.child("players") else database.child("players").orderByChild("teamId").equalTo(teamId)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val remoteList = snapshot.children.mapNotNull { it.getValue(Player::class.java) }
                launch {
                    remoteList.forEach { player ->
                        localDb.playerDao().insertPlayer(
                            PlayerEntity(
                                id = player.id,
                                name = player.name,
                                teamId = player.teamId,
                                jerseyNumber = player.jerseyNumber?.toString() ?: "",
                                position = player.position ?: "",
                                role = ""
                            )
                        )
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
                launch {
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
        launch {
            val local = localDb.playerDao().getPlayerById(playerId)?.toDomain()
            if (local != null) trySend(local)
        }

        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val player = snapshot.getValue(Player::class.java)
                if (player != null) {
                    launch {
                        localDb.playerDao().insertPlayer(
                            PlayerEntity(
                                id = player.id,
                                name = player.name,
                                teamId = player.teamId,
                                jerseyNumber = player.jerseyNumber?.toString() ?: "",
                                position = player.position ?: "",
                                role = ""
                            )
                        )
                        trySend(player)
                    }
                }
            }
            override fun onCancelled(error: DatabaseError) {
                launch {
                    val fallback = localDb.playerDao().getPlayerById(playerId)?.toDomain()
                    trySend(fallback)
                }
            }
        }
        database.child("players").child(playerId).addValueEventListener(listener)
        awaitClose { database.child("players").child(playerId).removeEventListener(listener) }
    }

    fun getAllPlayers(): Flow<List<Player>> = getPlayers("global")

    suspend fun updatePlayerCareerPoints(playerId: String, pointsToAdd: Int) {
        try {
            val playerRef = database.child("players").child(playerId)
            val snapshot = playerRef.child("careerPoints").get().await()
            val currentPoints = snapshot.getValue(Int::class.java) ?: 0
            playerRef.child("careerPoints").setValue(currentPoints + pointsToAdd).await()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun incrementPlayerStat(playerId: String, statKey: String, increment: Int = 1) {
        try {
            val statRef = database.child("players").child(playerId).child("stats").child(statKey)
            val snapshot = statRef.get().await()
            val currentValue = snapshot.getValue(Int::class.java) ?: 0
            statRef.setValue(currentValue + increment).await()

            if (statKey == "runs" || statKey == "goals" || statKey == "raid_points" || statKey == "points") {
                updatePlayerCareerPoints(playerId, increment)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    // Match & Scoring Methods
    suspend fun createMatch(match: Match) {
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
            database.child("matches").child(match.id).setValue(match).await()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun updateMatchScore(matchId: String, score: Score) {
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
            database.child("matches").child(matchId).child("score").setValue(score).await()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun updateMatchStatus(matchId: String, status: MatchStatus) {
        localDb.matchDao().getMatchById(matchId)?.let {
            localDb.matchDao().insertMatch(it.copy(status = status.name, lastUpdated = System.currentTimeMillis()))
        }

        try {
            database.child("matches").child(matchId).child("status").setValue(status.name).await()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun updateManOfTheMatch(matchId: String, playerId: String) {
        try {
            val matchRef = database.child("matches").child(matchId)
            val oldMomSnapshot = matchRef.child("manOfTheMatchId").get().await()
            val oldMomId = oldMomSnapshot.getValue(String::class.java)

            if (oldMomId != playerId) {
                val momCountRef = database.child("players").child(playerId).child("momCount")
                val currentCount = momCountRef.get().await().getValue(Int::class.java) ?: 0
                momCountRef.setValue(currentCount + 1).await()

                if (oldMomId != null) {
                    val oldMomCountRef = database.child("players").child(oldMomId).child("momCount")
                    val oldCount = oldMomCountRef.get().await().getValue(Int::class.java) ?: 0
                    if (oldCount > 0) oldMomCountRef.setValue(oldCount - 1).await()
                }
            }

            matchRef.child("manOfTheMatchId").setValue(playerId).await()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun completeMatch(matchId: String, winnerId: String?) {
        localDb.matchDao().getMatchById(matchId)?.let {
            localDb.matchDao().insertMatch(it.copy(status = MatchStatus.COMPLETED.name, lastUpdated = System.currentTimeMillis()))
        }

        try {
            database.child("matches").child(matchId).child("status").setValue(MatchStatus.COMPLETED.name).await()
            database.child("matches").child(matchId).child("winnerId").setValue(winnerId).await()
            database.child("matches").child(matchId).child("endTime").setValue(System.currentTimeMillis()).await()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun observeMatch(matchId: String): Flow<Match?> = callbackFlow {
        launch {
            val local = localDb.matchDao().getMatchById(matchId)?.toDomain()
            if (local != null) trySend(local)
        }

        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val match = snapshot.getValue(Match::class.java)
                if (match != null) {
                    launch {
                        localDb.matchDao().insertMatch(match.toEntity())
                        trySend(match)
                    }
                }
            }
            override fun onCancelled(error: DatabaseError) {
                launch {
                    val fallback = localDb.matchDao().getMatchById(matchId)?.toDomain()
                    trySend(fallback)
                }
            }
        }
        database.child("matches").child(matchId).addValueEventListener(listener)
        awaitClose { database.child("matches").child(matchId).removeEventListener(listener) }
    }

    fun observeLiveMatches(): Flow<List<Match>> = callbackFlow {
        val initialLocal = localDb.matchDao().getAllMatches().map { it.toDomain() }
        trySend(initialLocal)

        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val remoteList = snapshot.children.mapNotNull { it.getValue(Match::class.java) }
                launch {
                    remoteList.forEach { m ->
                        localDb.matchDao().insertMatch(m.toEntity())
                    }
                    val combined = localDb.matchDao().getAllMatches().map { it.toDomain() }
                    trySend(if (combined.isNotEmpty()) combined else remoteList)
                }
            }
            override fun onCancelled(error: DatabaseError) {
                launch {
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
