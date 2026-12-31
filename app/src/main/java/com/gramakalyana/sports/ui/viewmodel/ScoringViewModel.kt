package com.gramakalyana.sports.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gramakalyana.sports.data.model.*
import com.gramakalyana.sports.data.repository.SportsRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class ScoringViewModel(private val repository: SportsRepository = SportsRepository()) : ViewModel() {
    private val _match = MutableStateFlow<Match?>(null)
    val match: StateFlow<Match?> = _match

    private val _players = MutableStateFlow<List<Player>>(emptyList())
    val players: StateFlow<List<Player>> = _players

    private val _teamA = MutableStateFlow<Team?>(null)
    val teamA: StateFlow<Team?> = _teamA

    private val _teamB = MutableStateFlow<Team?>(null)
    val teamB: StateFlow<Team?> = _teamB

    private val _tournament = MutableStateFlow<Tournament?>(null)
    val tournament: StateFlow<Tournament?> = _tournament

    private var matchJob: Job? = null
    private var teamAJob: Job? = null
    private var teamBJob: Job? = null
    private var tournamentJob: Job? = null
    private var playersJob: Job? = null

    private var loadedTeamAId: String? = null
    private var loadedTeamBId: String? = null
    private var loadedTournamentId: String? = null

    fun loadMatch(matchId: String) {
        matchJob?.cancel()
        matchJob = viewModelScope.launch {
            repository.observeMatch(matchId).collect { updatedMatch ->
                _match.value = updatedMatch
                updatedMatch?.let { m ->
                    if (m.teamAId != loadedTeamAId && m.teamAId.isNotBlank()) {
                        loadedTeamAId = m.teamAId
                        teamAJob?.cancel()
                        teamAJob = viewModelScope.launch {
                            repository.getTeam(m.teamAId).collect { _teamA.value = it }
                        }
                    }
                    if (m.teamBId != loadedTeamBId && m.teamBId.isNotBlank()) {
                        loadedTeamBId = m.teamBId
                        teamBJob?.cancel()
                        teamBJob = viewModelScope.launch {
                            repository.getTeam(m.teamBId).collect { _teamB.value = it }
                        }
                    }
                    if (m.tournamentId != loadedTournamentId && m.tournamentId.isNotBlank()) {
                        loadedTournamentId = m.tournamentId
                        tournamentJob?.cancel()
                        tournamentJob = viewModelScope.launch {
                            repository.getTournament(m.tournamentId).collect { _tournament.value = it }
                        }
                    }
                }
            }
        }
        if (playersJob == null || playersJob?.isActive != true) {
            playersJob = viewModelScope.launch {
                repository.getAllPlayers().collect { updatedList ->
                    if (_players.value.isEmpty()) {
                        _players.value = updatedList
                    } else {
                        val currentMap = _players.value.associateBy { it.id }
                        _players.value = updatedList.map { remoteP ->
                            val localP = currentMap[remoteP.id]
                            if (localP != null && (localP.careerPoints > remoteP.careerPoints || localP.momCount > remoteP.momCount)) {
                                localP
                            } else {
                                remoteP
                            }
                        }
                    }
                }
            }
        }
    }

    fun startMatch(matchId: String, sportType: String) {
        val current = _match.value
        val initialScore = current?.score ?: Score(type = sportType)
        if (current != null) {
            _match.value = current.copy(
                status = MatchStatus.LIVE,
                score = initialScore
            )
        }
        viewModelScope.launch {
            repository.updateMatchScore(matchId, initialScore)
            repository.updateMatchStatus(matchId, MatchStatus.LIVE)
        }
    }

    fun updateScore(matchId: String, newScore: Score) {
        val current = _match.value
        if (current != null) {
            _match.value = current.copy(
                status = MatchStatus.LIVE,
                score = newScore
            )
        }
        viewModelScope.launch {
            repository.updateMatchScore(matchId, newScore)
            repository.updateMatchStatus(matchId, MatchStatus.LIVE)
        }
    }

    fun updateManOfTheMatch(matchId: String, playerId: String) {
        _match.value = _match.value?.copy(manOfTheMatchId = playerId)
        _players.value = _players.value.map { p ->
            if (p.id == playerId) {
                p.copy(momCount = p.momCount + 1)
            } else {
                p
            }
        }
        viewModelScope.launch {
            repository.updateManOfTheMatch(matchId, playerId)
        }
    }

    fun updatePlayerStat(playerId: String, statKey: String, increment: Int) {
        _players.value = _players.value.map { p ->
            if (p.id == playerId) {
                val currentStats = p.stats.toMutableMap()
                val currentVal = currentStats[statKey] ?: 0
                val newVal = currentVal + increment
                currentStats[statKey] = newVal
                val isScoringStat = statKey in listOf("runs", "goals", "raid_points", "tackle_points", "points", "wickets", "attacks", "blocks")
                val newPts = if (isScoringStat) (p.careerPoints + increment).coerceAtLeast(0) else p.careerPoints
                p.copy(stats = currentStats, careerPoints = newPts)
            } else {
                p
            }
        }
        viewModelScope.launch {
            repository.incrementPlayerStat(playerId, statKey, increment)
        }
    }

    fun finishMatch(matchId: String, winnerId: String?) {
        viewModelScope.launch {
            repository.completeMatch(matchId, winnerId)
        }
    }
}
