package com.gramakalyana.sports.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Sports
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.gramakalyana.sports.ui.navigation.Screen
import com.gramakalyana.sports.ui.viewmodel.MatchesViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

import androidx.compose.ui.graphics.Color

@Composable
fun MainDashboardScreen(navController: NavHostController, userRole: String = "scorer") {
    val bottomNavController = rememberNavController()

    val items = listOf(
        NavigationItem("Home", Icons.Default.Home, "home_tab"),
        NavigationItem("Tournaments", Icons.Default.EmojiEvents, "tournaments_tab"),
        NavigationItem("Players", Icons.Default.Person, "players_tab"),
        NavigationItem("Profile", Icons.Default.Sports, "profile_tab")
    )

    Scaffold(
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                val navBackStackEntry by bottomNavController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route ?: "home_tab"

                items.forEach { item ->
                    val isSelected = currentRoute == item.route
                    NavigationBarItem(
                        icon = { Icon(item.icon, contentDescription = item.title) },
                        label = { Text(item.title, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
                        selected = isSelected,
                        onClick = {
                            if (currentRoute != item.route) {
                                bottomNavController.navigate(item.route) {
                                    bottomNavController.graph.startDestinationRoute?.let { route ->
                                        popUpTo(route) { saveState = true }
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                            selectedTextColor = MaterialTheme.colorScheme.onPrimary,
                            unselectedIconColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.65f),
                            unselectedTextColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.65f),
                            indicatorColor = Color.Black.copy(alpha = 0.2f)
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = bottomNavController,
            startDestination = "home_tab",
            modifier = Modifier.padding(innerPadding)
        ) {
            composable("home_tab") {
                LiveMatchesScorerView(
                    onMatchSelected = { matchId ->
                        navController.navigate(Screen.LiveScoring.createRoute(matchId, userRole))
                    }
                )
            }
            composable("tournaments_tab") {
                TournamentListScreen(
                    onTournamentSelected = { id ->
                        navController.navigate(Screen.TournamentDetail.createRoute(id, userRole))
                    },
                    onCreateTournament = {
                        navController.navigate(Screen.CreateTournament.route)
                    },
                    onLogout = {
                        navController.navigate(Screen.RoleSelection.route) {
                            popUpTo(navController.graph.id) { inclusive = true }
                        }
                    },
                    isAdmin = userRole == "admin"
                )
            }
            composable("players_tab") {
                ManagePlayersScreen(
                    teamId = "global",
                    onBack = { bottomNavController.navigate("home_tab") },
                    onPlayerSelected = { id ->
                        navController.navigate(Screen.PlayerProfile.createRoute(id))
                    },
                    isAdmin = userRole == "admin"
                )
            }
            composable("profile_tab") {
                ProfileScreen(
                    onLogout = {
                        navController.navigate(Screen.RoleSelection.route) {
                            popUpTo(navController.graph.id) { inclusive = true }
                        }
                    },
                    userRole = userRole
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveMatchesScorerView(
    onMatchSelected: (String) -> Unit,
    viewModel: MatchesViewModel = viewModel()
) {
    val matches by viewModel.matches.collectAsState()
    val teams by viewModel.teams.collectAsState()
    val dateFormat = remember { SimpleDateFormat("MMM dd, yyyy • hh:mm a", Locale.getDefault()) }

    LaunchedEffect(Unit) {
        viewModel.loadAllMatches()
    }

    Column(modifier = Modifier.padding(16.dp)) {
        Text(
            "Matches to Score",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        if (matches.isEmpty()) {
            Text("No assigned matches to score.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(matches) { match ->
                    val nameA = teams.find { it.id == match.teamAId }?.name ?: "Team A"
                    val nameB = teams.find { it.id == match.teamBId }?.name ?: "Team B"
                    val timeLabel = if (match.startTime > 0L) dateFormat.format(Date(match.startTime)) else "TBD"
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { onMatchSelected(match.id) },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("$nameA vs $nameB", fontWeight = FontWeight.Bold)
                            Text("${match.status.name} | $timeLabel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(onClick = { onMatchSelected(match.id) }) {
                                Text("CONTINUE SCORING")
                            }
                        }
                    }
                }
            }
        }
    }
}

data class NavigationItem(val title: String, val icon: androidx.compose.ui.graphics.vector.ImageVector, val route: String)
