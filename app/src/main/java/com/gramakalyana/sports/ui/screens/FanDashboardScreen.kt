package com.gramakalyana.sports.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.firebase.auth.FirebaseAuth
import com.gramakalyana.sports.data.model.Match
import com.gramakalyana.sports.data.model.MatchStatus
import com.gramakalyana.sports.data.model.Player
import com.gramakalyana.sports.data.model.Score
import com.gramakalyana.sports.data.model.Team
import com.gramakalyana.sports.data.model.Tournament
import com.gramakalyana.sports.ui.viewmodel.FanViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FanDashboardScreen(
    onAdminLogin: () -> Unit,
    onMatchSelected: (String) -> Unit,
    onTournamentSelected: (String) -> Unit,
    onPlayerSelected: (String) -> Unit = {},
    viewModel: FanViewModel = viewModel()
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("LIVE", "TOURNAMENTS", "PLAYERS", "AI CHAT")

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
                title = {
                    Text(
                        "Grama Kalyana Sports",
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp
                    )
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
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.Black,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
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
            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                edgePadding = 0.dp,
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
                                fontSize = 13.sp
                            )
                        }
                    )
                }
            }

            when (selectedTab) {
                0 -> LiveMatchesTab(liveMatches, teams, onMatchSelected)
                1 -> PublicTournamentsTab(tournaments, onTournamentSelected)
                2 -> PublicPlayersTab(players, onPlayerSelected)
                3 -> AiChatTab(liveMatches, tournaments, teams, players)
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
                    .background(Color(0xFF1E1E1E))
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Text(
                    "Live Now",
                    color = MaterialTheme.colorScheme.primary,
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
                LiveMatchCard(teamAName, teamBName, scoreText, s.type, match.status, match.startTime) { onMatchSelected(match.id) }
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
    startTime: Long = 0L,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        elevation = CardDefaults.cardElevation(2.dp),
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                sport.uppercase(),
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    teamA,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                    color = Color.White
                )
                Text(
                    score,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
                Text(
                    teamB,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f),
                    color = Color.White
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
            )
            Spacer(modifier = Modifier.height(6.dp))
            val label = when (status) {
                MatchStatus.LIVE -> "Updating live..."
                MatchStatus.COMPLETED -> "Match completed"
                MatchStatus.SCHEDULED -> {
                    if (startTime > 0L) {
                        val sdf = SimpleDateFormat("MMM dd, yyyy • hh:mm a", Locale.getDefault())
                        "Scheduled: ${sdf.format(Date(startTime))}"
                    } else {
                        "Scheduled"
                    }
                }
                else -> "Scheduled"
            }
            Text(
                label,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

data class ChatMessage(
    val id: String = java.util.UUID.randomUUID().toString(),
    val text: String,
    val isUser: Boolean,
    val timestamp: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiChatTab(
    matches: List<Match>,
    tournaments: List<Tournament>,
    teams: List<Team>,
    players: List<Player>
) {
    val timeFormatter = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

    val initialMessage = remember {
        ChatMessage(
            text = "Hello! 👋 I'm your Grama Kalyana AI assistant. Ask me about today's match schedule, tournaments, or player rankings!",
            isUser = false,
            timestamp = timeFormatter.format(Date())
        )
    }

    var messages by remember { mutableStateOf(listOf(initialMessage)) }
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    fun sendMessage(prompt: String) {
        val trimmed = prompt.trim()
        if (trimmed.isEmpty()) return

        val nowTime = timeFormatter.format(Date())
        val userMsg = ChatMessage(text = trimmed, isUser = true, timestamp = nowTime)

        val aiReplyText = generateAiResponse(trimmed, matches, tournaments, teams, players)
        val aiMsg = ChatMessage(text = aiReplyText, isUser = false, timestamp = nowTime)

        messages = messages + userMsg + aiMsg
        inputText = ""
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF2B2118)),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "Welcome to Grama Kalyana AI! 🤖",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Ask me about today's matches or player stats.",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f)
                )
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                ChatBubbleItem(msg)
            }
        }

        val suggestions = listOf(
            "Today's match schedule",
            "Top players list",
            "Upcoming matches",
            "Live match update"
        )
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(suggestions) { suggestion ->
                OutlinedButton(
                    onClick = { sendMessage(suggestion) },
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(suggestion, fontSize = 12.sp)
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = { Text("Ask about matches...", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(24.dp),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                    focusedContainerColor = Color(0xFF1E1E1E),
                    unfocusedContainerColor = Color(0xFF1E1E1E)
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { sendMessage(inputText) })
            )
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(
                onClick = { sendMessage(inputText) },
                modifier = Modifier
                    .size(48.dp)
                    .background(Color.Transparent)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Send",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}

@Composable
fun ChatBubbleItem(msg: ChatMessage) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (msg.isUser) Alignment.End else Alignment.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (msg.isUser) 16.dp else 4.dp,
                bottomEnd = if (msg.isUser) 4.dp else 16.dp
            ),
            color = if (msg.isUser) MaterialTheme.colorScheme.primary else Color(0xFF2A2A2A),
            modifier = Modifier.widthIn(max = 280.dp)
        ) {
            Text(
                text = msg.text,
                modifier = Modifier.padding(12.dp),
                color = if (msg.isUser) MaterialTheme.colorScheme.onPrimary else Color.White,
                fontSize = 14.sp
            )
        }
        Text(
            text = msg.timestamp,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp, start = 4.dp, end = 4.dp)
        )
    }
}

fun generateAiResponse(
    userPrompt: String,
    matches: List<Match>,
    tournaments: List<Tournament>,
    teams: List<Team>,
    players: List<Player>
): String {
    val promptLower = userPrompt.lowercase()

    return when {
        promptLower.contains("live") || promptLower.contains("now") || promptLower.contains("ongoing") || promptLower.contains("update") || promptLower.contains("current") -> {
            val live = matches.filter { it.status == MatchStatus.LIVE }
            if (live.isNotEmpty()) {
                val sb = StringBuilder("🔴 Live Matches Currently In Progress:\n\n")
                live.forEachIndexed { idx, m ->
                    val teamA = teams.find { it.id == m.teamAId }?.name ?: "Team A"
                    val teamB = teams.find { it.id == m.teamBId }?.name ?: "Team B"
                    val s = m.score ?: Score()
                    val scoreText = when (s.type) {
                        "KABADDI" -> "${s.teamAScore} - ${s.teamBScore}"
                        "VOLLEYBALL" -> "${s.teamASets} - ${s.teamBSets}"
                        "CRICKET" -> "${s.teamARuns}/${s.teamAWickets} - ${s.teamBRuns}/${s.teamBWickets}"
                        "SOCCER" -> "${s.teamAGoals} - ${s.teamBGoals}"
                        else -> "0 - 0"
                    }
                    sb.append("${idx + 1}. $teamA vs $teamB (${s.type})\n   Score: $scoreText\n   Status: Updating live...\n\n")
                }
                sb.append("Switch to the LIVE tab for real-time score updates!")
                sb.toString()
            } else if (matches.isNotEmpty()) {
                val sb = StringBuilder("🔴 Live Match Score Updates:\n\n")
                matches.take(4).forEachIndexed { idx, m ->
                    val teamA = teams.find { it.id == m.teamAId }?.name ?: "Team A"
                    val teamB = teams.find { it.id == m.teamBId }?.name ?: "Team B"
                    val s = m.score ?: Score()
                    val scoreText = when (s.type) {
                        "KABADDI" -> "${s.teamAScore} - ${s.teamBScore}"
                        "VOLLEYBALL" -> "${s.teamASets} - ${s.teamBSets}"
                        "CRICKET" -> "${s.teamARuns}/${s.teamAWickets} - ${s.teamBRuns}/${s.teamBWickets}"
                        "SOCCER" -> "${s.teamAGoals} - ${s.teamBGoals}"
                        else -> "0 - 0"
                    }
                    sb.append("${idx + 1}. $teamA vs $teamB (${s.type})\n   Score: $scoreText\n\n")
                }
                sb.toString()
            } else {
                "There are currently no live matches in progress. Check back soon for live updates!"
            }
        }
        promptLower.contains("schedule") || promptLower.contains("upcoming") || promptLower.contains("today") || promptLower.contains("future") || promptLower.contains("next") -> {
            val scheduled = matches.filter { it.status == MatchStatus.SCHEDULED }
            if (scheduled.isNotEmpty()) {
                val sb = StringBuilder("📅 Upcoming Scheduled Matches:\n\n")
                scheduled.forEachIndexed { idx, m ->
                    val teamA = teams.find { it.id == m.teamAId }?.name ?: "Team A"
                    val teamB = teams.find { it.id == m.teamBId }?.name ?: "Team B"
                    val s = m.score ?: Score()
                    sb.append("${idx + 1}. $teamA vs $teamB (${s.type})\n   Status: Scheduled\n\n")
                }
                sb.append("Stay tuned for live scores when these matches start!")
                sb.toString()
            } else {
                "No upcoming matches scheduled for the next few days. Check back after new tournament fixtures are added!"
            }
        }
        promptLower.contains("player") || promptLower.contains("rankings") || promptLower.contains("top") || promptLower.contains("stat") -> {
            if (players.isNotEmpty()) {
                val sortedPlayers = players.sortedByDescending { it.careerPoints }.take(5)
                val sb = StringBuilder("⭐ Top Players & Leaderboard:\n\n")
                sortedPlayers.forEachIndexed { idx, p ->
                    val pos = p.position?.ifBlank { "Player" } ?: "Player"
                    sb.append("${idx + 1}. ${p.name} ($pos)\n   Career Points: ${p.careerPoints} | MOMs: ${p.momCount}\n\n")
                }
                sb.append("Tap any player on the PLAYERS tab for complete career stats!")
                sb.toString()
            } else {
                "No registered players found yet."
            }
        }
        promptLower.contains("tournament") || promptLower.contains("championship") || promptLower.contains("venue") -> {
            if (tournaments.isNotEmpty()) {
                val sb = StringBuilder("🏆 Active Tournaments:\n\n")
                tournaments.forEachIndexed { idx, t ->
                    sb.append("${idx + 1}. ${t.name}\n   Venue: ${t.venue} | Sport: ${t.sportType}\n\n")
                }
                sb.append("Select any tournament on the TOURNAMENTS tab to view full schedule!")
                sb.toString()
            } else {
                "No active tournaments found at the moment."
            }
        }
        else -> {
            "Hello! 👋 I'm your Grama Kalyana AI assistant.\n\nHere is what I can assist you with:\n• 🔴 Live match scores & real-time updates\n• 📅 Upcoming match schedule & fixtures\n• 🏆 Tournament details & venues\n• ⭐ Player statistics & rankings\n\nAsk me anything about current matches, schedules, or players!"
        }
    }
}
