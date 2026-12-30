package com.gramakalyana.sports.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.firebase.auth.FirebaseAuth
import com.gramakalyana.sports.data.model.MatchStatus
import com.gramakalyana.sports.data.model.Team
import com.gramakalyana.sports.data.model.Tournament
import com.gramakalyana.sports.ui.viewmodel.MatchesViewModel
import com.gramakalyana.sports.ui.viewmodel.PlayersViewModel
import com.gramakalyana.sports.ui.viewmodel.TeamsViewModel
import com.gramakalyana.sports.ui.viewmodel.TournamentViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TournamentDetailScreen(
    tournamentId: String,
    onBack: () -> Unit,
    onManageTeams: () -> Unit,
    onTeamSelected: (String) -> Unit,
    onViewSchedule: () -> Unit,
    onAdminLogin: () -> Unit = {},
    tournamentViewModel: TournamentViewModel = viewModel(),
    teamsViewModel: TeamsViewModel = viewModel(),
    matchesViewModel: MatchesViewModel = viewModel(),
    playersViewModel: PlayersViewModel = viewModel(),
    isAdmin: Boolean = false
) {
    var selectedTab by remember { mutableStateOf(0) }
    val tabs = listOf("Overview", "Teams", "Schedule")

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

    val tournaments by tournamentViewModel.tournaments.collectAsState()
    val tournament = tournaments.find { it.id == tournamentId }

    val teams by teamsViewModel.teams.collectAsState()
    val matches by matchesViewModel.matches.collectAsState()
    val allPlayers by playersViewModel.players.collectAsState()

    LaunchedEffect(tournamentId) {
        teamsViewModel.loadTeams(tournamentId)
        matchesViewModel.loadMatches(tournamentId)
        playersViewModel.loadPlayers("global")
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(tournament?.name ?: "Tournament Detail", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    Button(
                        onClick = {
                            if (currentUser != null) {
                                auth.signOut()
                                currentUser = null
                                onAdminLogin()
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
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary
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
                0 -> TournamentOverviewContent(
                    tournament = tournament,
                    totalTeams = teams.size,
                    matchesPlayed = matches.count { it.status == MatchStatus.COMPLETED },
                    totalMatches = matches.size
                )
                1 -> TournamentTeamsContent(teams, allPlayers, onManageTeams, onTeamSelected, isAdmin)
                2 -> TournamentScheduleContent(onViewSchedule)
            }
        }
    }
}

@Composable
fun TournamentOverviewContent(
    tournament: Tournament?,
    totalTeams: Int,
    matchesPlayed: Int,
    totalMatches: Int
) {
    Column(modifier = Modifier.padding(16.dp)) {
        Text(tournament?.name ?: "Loading...", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Text("Location: ${tournament?.venue ?: "N/A"}", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("Sport: ${tournament?.sportType?.name ?: "N/A"}", color = MaterialTheme.colorScheme.onSurfaceVariant)

        Spacer(modifier = Modifier.height(24.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Stats Summary", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(8.dp))
                Text("Total Teams: $totalTeams", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Matches Played: $matchesPlayed / $totalMatches", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun TournamentTeamsContent(
    teams: List<Team>,
    allPlayers: List<com.gramakalyana.sports.data.model.Player> = emptyList(),
    onManageTeams: () -> Unit,
    onTeamSelected: (String) -> Unit,
    isAdmin: Boolean
) {
    Column(modifier = Modifier.padding(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
        ) {
            Text("Participating Teams", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = MaterialTheme.colorScheme.primary)
            if (isAdmin) {
                TextButton(
                    onClick = onManageTeams,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.secondary)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Text("Add/Edit Teams", fontWeight = FontWeight.Bold)
                }
            }
        }

        LazyColumn {
            items(teams) { team ->
                val playerCount = maxOf(team.players.size, allPlayers.count { it.teamId == team.id })
                ListItem(
                    modifier = Modifier.clickable { onTeamSelected(team.id) },
                    headlineContent = { Text(team.name, fontWeight = FontWeight.Bold) },
                    supportingContent = {
                        val villagePart = if (team.villageName.isNotBlank()) "${team.villageName} • " else ""
                        Text("$villagePart$playerCount Players")
                    },
                    trailingContent = { Text("View Players →", color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
    }
}

@Composable
fun TournamentScheduleContent(onViewSchedule: () -> Unit) {
    Column(modifier = Modifier.padding(16.dp)) {
        Button(
            onClick = onViewSchedule,
            modifier = Modifier.fillMaxWidth().height(50.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
        ) {
            Text("FULL SCHEDULE / FIXTURES", fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text("Quick View", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 18.sp)
        Spacer(modifier = Modifier.height(8.dp))

        Text("Navigate to full schedule to see all matches.", color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
