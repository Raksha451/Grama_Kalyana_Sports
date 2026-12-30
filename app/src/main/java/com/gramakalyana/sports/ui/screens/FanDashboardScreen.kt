package com.gramakalyana.sports.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gramakalyana.sports.data.model.Match
import com.gramakalyana.sports.data.model.MatchStatus
import com.gramakalyana.sports.data.model.Player
import com.gramakalyana.sports.data.model.Score
import com.gramakalyana.sports.data.model.Team
import com.gramakalyana.sports.data.model.Tournament
import com.gramakalyana.sports.ui.viewmodel.FanViewModel

import com.google.firebase.auth.FirebaseAuth

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FanDashboardScreen(
    onAdminLogin: () -> Unit,
    onMatchSelected: (String) -> Unit,
    onTournamentSelected: (String) -> Unit,
    onPlayerSelected: (String) -> Unit = {},
    viewModel: FanViewModel = viewModel()
) {
    var selectedTab by remember { mutableStateOf(0) }
    val tabs = listOf("MATCHES", "TOURNAMENTS", "PLAYERS")

    val liveMatches by viewModel.liveMatches.collectAsState()
    val tournaments by viewModel.tournaments.collectAsState()
    val teams by viewModel.teams.collectAsState()
    val players by viewModel.players.collectAsState()

    val auth = remember { FirebaseAuth.getInstance() }
    var currentUser by remember { mutableStateOf(auth.currentUser) }

    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose {
            auth.removeAuthStateListener(listener)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Grama Kalyana", fontWeight = FontWeight.Black) },
                actions = {
                    Button(
                        onClick = {
                            if (currentUser != null) {
                                auth.signOut()
                                currentUser = null
                            } else {
                                onAdminLogin()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    ) {
                        Text(
                            text = if (currentUser != null) "Logout" else "Scorer Login",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                indicator = { tabPositions ->
                    if (selectedTab < tabPositions.size) {
                        TabRowDefaults.Indicator(
                            Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                            height = 3.dp,
                            color = Color.White
                        )
                    }
                }
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = {
                            Text(
                                title,
                                color = if (selectedTab == index) Color.White else MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.75f),
                                fontWeight = if (selectedTab == index) FontWeight.Black else FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                    )
                }
            }

            when (selectedTab) {
                0 -> LiveMatchesTab(liveMatches, teams, onMatchSelected)
                1 -> PublicTournamentsTab(tournaments, onTournamentSelected)
                2 -> PublicPlayersTab(players, onPlayerSelected)
            }
        }
    }
}

@Composable
fun LiveMatchesTab(matches: List<Match>, teams: List<Team>, onMatchSelected: (String) -> Unit) {
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .padding(16.dp)
            ) {
                Text(
                    "Matches",
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            }
        }

        if (matches.isEmpty()) {
            item {
                Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    Text("No matches available at the moment", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            items(matches) { match ->
                val s = match.score ?: Score()
                val scoreText = when (s.type) {
                    "KABADDI" -> "${s.teamAScore} - ${s.teamBScore}"
                    "VOLLEYBALL" -> "${s.teamASets} - ${s.teamBSets}"
                    "CRICKET" -> "${s.teamARuns}/${s.teamAWickets} - ${s.teamBRuns}/${s.teamBWickets}"
                    "SOCCER" -> "${s.teamAGoals} - ${s.teamBGoals}"
                    else -> "0 - 0"
                }
                val teamAName = teams.find { it.id == match.teamAId }?.name ?: "Team A"
                val teamBName = teams.find { it.id == match.teamBId }?.name ?: "Team B"
                LiveMatchCard(teamAName, teamBName, scoreText, s.type, match.status) { onMatchSelected(match.id) }
            }
        }
    }
}

@Composable
fun PublicTournamentsTab(tournaments: List<Tournament>, onTournamentSelected: (String) -> Unit) {
    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        if (tournaments.isEmpty()) {
            item {
                Text("No active tournaments found.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            items(tournaments) { tournament ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                        .clickable { onTournamentSelected(tournament.id) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(tournament.name, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = MaterialTheme.colorScheme.primary)
                        Text("Location: ${tournament.venue}", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Sport: ${tournament.sportType}", fontSize = 12.sp, color = MaterialTheme.colorScheme.secondary)
                    }
                }
            }
        }
    }
}

@Composable
fun PublicPlayersTab(players: List<Player>, onPlayerSelected: (String) -> Unit = {}) {
    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        if (players.isEmpty()) {
            item {
                Text("No players registered yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            items(players) { player ->
                ListItem(
                    modifier = Modifier.clickable { onPlayerSelected(player.id) },
                    headlineContent = { Text(player.name, fontWeight = FontWeight.Bold) },
                    supportingContent = { Text("${player.position?.ifBlank { "Player" } ?: "Player"} | ${player.careerPoints} Career Points") },
                    leadingContent = {
                        Icon(
                            Icons.Default.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveMatchCard(
    teamA: String,
    teamB: String,
    score: String,
    sport: String,
    status: MatchStatus = MatchStatus.LIVE,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        elevation = CardDefaults.cardElevation(4.dp),
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("$sport • ${status.name}", fontSize = 14.sp, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(teamA, fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.weight(1f))
                Text(score, fontSize = 22.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
                Text(teamB, fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.End)
            }
            Spacer(modifier = Modifier.height(8.dp))
            if (status == MatchStatus.LIVE) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.secondary,
                    trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                )
                Text("Updating live...", fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                val label = if (status == MatchStatus.COMPLETED) "Match completed" else "Scheduled"
                Text(label, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
