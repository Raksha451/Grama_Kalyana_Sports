package com.gramakalyana.sports.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gramakalyana.sports.data.model.*
import com.gramakalyana.sports.ui.viewmodel.ScoringViewModel
import java.util.Locale
import kotlin.math.floor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveScoringScreen(
    matchId: String,
    onBack: () -> Unit,
    onFinish: (String) -> Unit,
    viewModel: ScoringViewModel = viewModel()
) {
    val matchState by viewModel.match.collectAsState()
    val players by viewModel.players.collectAsState()
    val teamA by viewModel.teamA.collectAsState()
    val teamB by viewModel.teamB.collectAsState()
    val tournament by viewModel.tournament.collectAsState()

    LaunchedEffect(matchId) {
        viewModel.loadMatch(matchId)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Match Scoring", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, "Back")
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
        val currentMatch = matchState
        if (currentMatch == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else {
            val sportType = tournament?.sportType?.name ?: currentMatch.score?.type ?: "KABADDI"
            val currentScore = currentMatch.score ?: Score(type = sportType)
            val nameA = teamA?.name ?: "Team A"
            val nameB = teamB?.name ?: "Team B"

            val scoringPlayers = remember(players, currentMatch) {
                val filtered = players.filter { it.teamId == currentMatch.teamAId || it.teamId == currentMatch.teamBId }
                if (filtered.isNotEmpty()) filtered else players
            }

            LazyColumn(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    ScoreboardHeader(currentMatch, nameA, nameB)
                }

                if (currentMatch.status == MatchStatus.SCHEDULED) {
                    item {
                        Button(
                            onClick = { viewModel.startMatch(matchId, sportType) },
                            modifier = Modifier.fillMaxWidth().height(56.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("START MATCH", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                item {
                    when (sportType) {
                        "KABADDI" -> KabaddiControls(currentScore, nameA, nameB) { viewModel.updateScore(matchId, it) }
                        "VOLLEYBALL" -> VolleyballControls(currentScore, nameA, nameB) { viewModel.updateScore(matchId, it) }
                        "CRICKET" -> CricketControls(currentScore, nameA, nameB) { viewModel.updateScore(matchId, it) }
                        "SOCCER" -> SoccerControls(currentScore, nameA, nameB) { viewModel.updateScore(matchId, it) }
                    }
                }

                item {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text(
                        "Update Player Stats",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                items(scoringPlayers, key = { it.id }) { player ->
                    PlayerScoringRow(
                        player = player,
                        isMOM = currentMatch.manOfTheMatchId == player.id,
                        sportType = sportType,
                        onSelectMOM = { viewModel.updateManOfTheMatch(matchId, player.id) },
                        onUpdateStat = { statKey, increment -> viewModel.updatePlayerStat(player.id, statKey, increment) }
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(24.dp))
                    Button(
                        onClick = {
                            val (valA, valB) = when (currentScore.type) {
                                "KABADDI" -> currentScore.teamAScore to currentScore.teamBScore
                                "VOLLEYBALL" -> currentScore.teamASets to currentScore.teamBSets
                                "CRICKET" -> currentScore.teamARuns to currentScore.teamBRuns
                                "SOCCER" -> currentScore.teamAGoals to currentScore.teamBGoals
                                else -> currentScore.teamAScore to currentScore.teamBScore
                            }
                            val winnerId = when {
                                valA > valB -> currentMatch.teamAId
                                valB > valA -> currentMatch.teamBId
                                else -> null
                            }
                            viewModel.finishMatch(matchId, winnerId)
                            onFinish(matchId)
                        },
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        )
                    ) {
                        Text("FINISH MATCH", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun ScoreboardHeader(match: Match, nameA: String, nameB: String) {
    val score = match.score ?: Score()
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "${match.status.name} • ${score.type}",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.secondary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val (scoreA, scoreB) = when (score.type) {
                    "KABADDI" -> score.teamAScore.toString() to score.teamBScore.toString()
                    "VOLLEYBALL" -> score.teamASets.toString() to score.teamBSets.toString()
                    "CRICKET" -> "${score.teamARuns}/${score.teamAWickets}" to "${score.teamBRuns}/${score.teamBWickets}"
                    "SOCCER" -> score.teamAGoals.toString() to score.teamBGoals.toString()
                    else -> "0" to "0"
                }
                TeamScoreBox(nameA, scoreA)
                Text("VS", fontSize = 24.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
                TeamScoreBox(nameB, scoreB)
            }
            if (score.type == "VOLLEYBALL") {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "Current Set: ${score.currentSetAPoints} - ${score.currentSetBPoints}",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else if (score.type == "CRICKET") {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "Overs: ${String.format(Locale.US, "%.1f", score.teamAOvers)} | ${String.format(Locale.US, "%.1f", score.teamBOvers)}",
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun PlayerScoringRow(
    player: Player,
    isMOM: Boolean,
    sportType: String,
    onSelectMOM: () -> Unit,
    onUpdateStat: (String, Int) -> Unit
) {
    ListItem(
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        headlineContent = { Text(player.name, color = MaterialTheme.colorScheme.onSurface) },
        supportingContent = { Text("Pts: ${player.careerPoints} | MOMs: ${player.momCount}", color = MaterialTheme.colorScheme.onSurfaceVariant) },
        trailingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val buttonColors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.primary)
                when (sportType) {
                    "CRICKET" -> {
                        TextButton(onClick = { onUpdateStat("runs", 1) }, colors = buttonColors) { Text("+1R") }
                        TextButton(onClick = { onUpdateStat("wickets", 1) }, colors = buttonColors) { Text("+1W") }
                    }
                    "SOCCER" -> {
                        TextButton(onClick = { onUpdateStat("goals", 1) }, colors = buttonColors) { Text("+1G") }
                    }
                    "KABADDI" -> {
                        TextButton(onClick = { onUpdateStat("raid_points", 1) }, colors = buttonColors) { Text("+1RP") }
                        TextButton(onClick = { onUpdateStat("tackle_points", 1) }, colors = buttonColors) { Text("+1TP") }
                    }
                    else -> {
                        TextButton(onClick = { onUpdateStat("points", 1) }, colors = buttonColors) { Text("+1 Pts") }
                    }
                }
                IconButton(onClick = onSelectMOM) {
                    Icon(
                        Icons.Default.Star,
                        contentDescription = "MOM",
                        tint = if (isMOM) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                    )
                }
            }
        }
    )
}

@Composable
fun SoccerControls(score: Score, nameA: String, nameB: String, onUpdate: (Score) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Soccer Goals", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            Button(
                onClick = { onUpdate(score.copy(type = "SOCCER", teamAGoals = score.teamAGoals + 1)) },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) { Text("Goal $nameA") }
            Button(
                onClick = { onUpdate(score.copy(type = "SOCCER", teamBGoals = score.teamBGoals + 1)) },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) { Text("Goal $nameB") }
        }
    }
}

@Composable
fun KabaddiControls(score: Score, nameA: String, nameB: String, onUpdate: (Score) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            Button(onClick = { onUpdate(score.copy(type = "KABADDI", teamAScore = score.teamAScore + 1)) }) { Text("+1 $nameA") }
            Button(onClick = { onUpdate(score.copy(type = "KABADDI", teamBScore = score.teamBScore + 1)) }) { Text("+1 $nameB") }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            Button(
                onClick = { onUpdate(score.copy(type = "KABADDI", teamARaids = score.teamARaids + 1, teamAScore = score.teamAScore + 1)) },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
            ) { Text("Raid $nameA") }
            Button(
                onClick = { onUpdate(score.copy(type = "KABADDI", teamBRaids = score.teamBRaids + 1, teamBScore = score.teamBScore + 1)) },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
            ) { Text("Raid $nameB") }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            OutlinedButton(
                onClick = { onUpdate(score.copy(type = "KABADDI", teamATackles = score.teamATackles + 1, teamAScore = score.teamAScore + 1)) }
            ) { Text("Tackle $nameA") }
            OutlinedButton(
                onClick = { onUpdate(score.copy(type = "KABADDI", teamBTackles = score.teamBTackles + 1, teamBScore = score.teamBScore + 1)) }
            ) { Text("Tackle $nameB") }
        }
    }
}

@Composable
fun VolleyballControls(score: Score, nameA: String, nameB: String, onUpdate: (Score) -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            Button(onClick = { onUpdate(score.copy(type = "VOLLEYBALL", currentSetAPoints = score.currentSetAPoints + 1)) }) {
                Text("+1 Pt $nameA")
            }
            Button(onClick = { onUpdate(score.copy(type = "VOLLEYBALL", currentSetBPoints = score.currentSetBPoints + 1)) }) {
                Text("+1 Pt $nameB")
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            OutlinedButton(onClick = {
                val updatedSets = score.setScores + "${score.currentSetAPoints}-${score.currentSetBPoints}"
                onUpdate(score.copy(type = "VOLLEYBALL", teamASets = score.teamASets + 1, currentSetAPoints = 0, currentSetBPoints = 0, setScores = updatedSets))
            }) { Text("Set $nameA") }
            OutlinedButton(onClick = {
                val updatedSets = score.setScores + "${score.currentSetAPoints}-${score.currentSetBPoints}"
                onUpdate(score.copy(type = "VOLLEYBALL", teamBSets = score.teamBSets + 1, currentSetAPoints = 0, currentSetBPoints = 0, setScores = updatedSets))
            }) { Text("Set $nameB") }
        }
    }
}

private fun incrementCricketOvers(currentOvers: Float): Float {
    val completed = floor(currentOvers.toDouble()).toInt()
    val balls = Math.round((currentOvers - completed) * 10)
    return if (balls >= 5) {
        (completed + 1).toFloat()
    } else {
        completed + (balls + 1) / 10f
    }
}

@Composable
fun CricketControls(score: Score, nameA: String, nameB: String, onUpdate: (Score) -> Unit) {
    var innings by remember { mutableIntStateOf(score.currentInnings) }
    val battingTeamName = if (innings % 2 != 0) nameA else nameB

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text("Innings: $innings", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = MaterialTheme.colorScheme.onSurface)
            Spacer(modifier = Modifier.width(12.dp))
            IconButton(onClick = { innings++; onUpdate(score.copy(type = "CRICKET", currentInnings = innings)) }) {
                Text("+", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
            IconButton(onClick = { if (innings > 1) { innings--; onUpdate(score.copy(type = "CRICKET", currentInnings = innings)) } }) {
                Text("—", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
        }

        Text("Batting: $battingTeamName", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 16.sp)

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    if (innings % 2 != 0) onUpdate(score.copy(type = "CRICKET", teamARuns = score.teamARuns + 1))
                    else onUpdate(score.copy(type = "CRICKET", teamBRuns = score.teamBRuns + 1))
                },
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) { Text("1 Run", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimary) }

            Button(
                onClick = {
                    if (innings % 2 != 0) onUpdate(score.copy(type = "CRICKET", teamARuns = score.teamARuns + 4))
                    else onUpdate(score.copy(type = "CRICKET", teamBRuns = score.teamBRuns + 4))
                },
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) { Text("4 Runs", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimary) }

            Button(
                onClick = {
                    if (innings % 2 != 0) onUpdate(score.copy(type = "CRICKET", teamARuns = score.teamARuns + 6))
                    else onUpdate(score.copy(type = "CRICKET", teamBRuns = score.teamBRuns + 6))
                },
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) { Text("6 Runs", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimary) }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
                onClick = { onUpdate(score.copy(type = "CRICKET", teamAWickets = (score.teamAWickets + 1).coerceAtMost(10))) },
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) { Text("WKT $nameA", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimary) }

            Button(
                onClick = { onUpdate(score.copy(type = "CRICKET", teamBWickets = (score.teamBWickets + 1).coerceAtMost(10))) },
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) { Text("WKT $nameB", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimary) }
        }
    }
}

@Composable
fun TeamScoreBox(name: String, score: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(name, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
        Text(score, fontSize = 32.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
    }
}
