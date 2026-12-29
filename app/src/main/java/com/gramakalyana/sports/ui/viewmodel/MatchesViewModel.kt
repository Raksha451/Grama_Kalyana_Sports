package com.gramakalyana.sports.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gramakalyana.sports.data.model.Match
import com.gramakalyana.sports.data.model.Player
import com.gramakalyana.sports.data.model.Team
import com.gramakalyana.sports.data.repository.SportsRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MatchesViewModel(private val repository: SportsRepository = SportsRepository()) : ViewModel() {
    private val _matches = MutableStateFlow<List<Match>>(emptyList())
    val matches: StateFlow<List<Match>> = _matches

    private val _currentMatch = MutableStateFlow<Match?>(null)
    val currentMatch: StateFlow<Match?> = _currentMatch

    val teams: StateFlow<List<Team>> = repository.getAllTeams()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val players: StateFlow<List<Player>> = repository.getAllPlayers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private var matchesJob: Job? = null
    private var currentMatchJob: Job? = null

    fun loadMatches(tournamentId: String) {
        matchesJob?.cancel()
        matchesJob = viewModelScope.launch {
            repository.observeLiveMatches().collect { allMatches ->
                _matches.value = allMatches.filter { it.tournamentId == tournamentId }
            }
        }
    }

    fun loadAllMatches() {
        matchesJob?.cancel()
        matchesJob = viewModelScope.launch {
            repository.observeLiveMatches().collect { allMatches ->
                _matches.value = allMatches
            }
        }
    }

    fun loadMatch(matchId: String) {
        currentMatchJob?.cancel()
        currentMatchJob = viewModelScope.launch {
            repository.observeMatch(matchId).collect { match ->
                _currentMatch.value = match
            }
        }
    }

    fun createMatch(match: Match) {
        viewModelScope.launch {
            repository.createMatch(match)
        }
    }
}
