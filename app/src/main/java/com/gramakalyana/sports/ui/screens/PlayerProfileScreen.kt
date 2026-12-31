package com.gramakalyana.sports.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.firebase.auth.FirebaseAuth
import com.gramakalyana.sports.data.model.Player
import com.gramakalyana.sports.data.model.SportType
import com.gramakalyana.sports.ui.viewmodel.PlayerProfileViewModel
import java.util.Locale

private val SportOrange = Color(0xFFFF8C00)
private val DarkCardBg = Color(0xFF242424)

private data class PrimarySummary(
    val val1: String,
    val label1: String,
    val val2: String,
    val label2: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerProfileScreen(
    playerId: String,
    onBack: () -> Unit,
    viewModel: PlayerProfileViewModel = viewModel()
) {
    val playerState by viewModel.player.collectAsState()
    val detectedSportType by viewModel.sportType.collectAsState()
    val context = LocalContext.current
    val currentUser = FirebaseAuth.getInstance().currentUser

    LaunchedEffect(playerId) {
        viewModel.loadPlayerProfile(playerId)
    }

    var showEditDialog by remember { mutableStateOf(false) }

    val currentPlayer = playerState
    val effectiveSportType = detectedSportType ?: inferSportFromStats(currentPlayer?.stats)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Player Profile",
                        fontWeight = FontWeight.Bold,
                        color = SportOrange
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.Default.ArrowBack,
                            contentDescription = "Back",
                            tint = SportOrange
                        )
                    }
                },
                actions = {
                    if (currentUser != null) {
                        IconButton(onClick = { showEditDialog = true }) {
                            Icon(
                                Icons.Default.Edit,
                                contentDescription = "Edit Stats",
                                tint = SportOrange
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF1A1A1A)
                )
            )
        }
    ) { padding ->
        val scrollState = rememberScrollState()

        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .background(Color(0xFF121212))
                .verticalScroll(scrollState)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header Arch Cutout
            Box(
                modifier = Modifier
                    .size(width = 140.dp, height = 48.dp)
                    .clip(RoundedCornerShape(bottomStart = 70.dp, bottomEnd = 70.dp))
                    .background(Color(0xFF3B2400)),
                contentAlignment = Alignment.Center
            ) {}

            Spacer(modifier = Modifier.height(12.dp))

            // Player Name
            Text(
                text = currentPlayer?.name ?: "Loading...",
                fontSize = 32.sp,
                fontWeight = FontWeight.Black,
                color = SportOrange
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Position & Jersey Subtitle
            val positionText = currentPlayer?.position?.ifBlank { "Player" } ?: "Player"
            val jerseyText = currentPlayer?.jerseyNumber?.let { "#$it" } ?: "#-"
            Text(
                text = "$positionText | Jersey: $jerseyText",
                color = Color(0xFFCCCCCC),
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Sport Type Badge Chip
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.Transparent,
                border = BorderStroke(1.5.dp, SportOrange),
                modifier = Modifier.padding(vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Star,
                        contentDescription = null,
                        tint = SportOrange,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = effectiveSportType.name,
                        color = SportOrange,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Highlights Row (Career Pts & MOM Awards)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = DarkCardBg)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Default.EmojiEvents,
                            contentDescription = null,
                            tint = SportOrange,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Career Pts",
                            fontSize = 13.sp,
                            color = Color(0xFFDDDDDD),
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = (currentPlayer?.careerPoints ?: 0).toString(),
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold,
                            color = SportOrange
                        )
                    }
                }

                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = DarkCardBg)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Default.Star,
                            contentDescription = null,
                            tint = SportOrange,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "MOM Awards",
                            fontSize = 13.sp,
                            color = Color(0xFFDDDDDD),
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = (currentPlayer?.momCount ?: 0).toString(),
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold,
                            color = SportOrange
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Summary Card (Divided by Vertical Line)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = DarkCardBg)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp, horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val statsMap = currentPlayer?.stats ?: emptyMap()
                    val summary = when (effectiveSportType) {
                        SportType.CRICKET -> PrimarySummary(
                            statsMap["runs"]?.toString() ?: "0", "Runs",
                            statsMap["wickets"]?.toString() ?: "0", "Wickets"
                        )
                        SportType.KABADDI -> PrimarySummary(
                            statsMap["raid_points"]?.toString() ?: "0", "Raid Pts",
                            statsMap["tackle_points"]?.toString() ?: "0", "Tackle Pts"
                        )
                        SportType.VOLLEYBALL -> PrimarySummary(
                            statsMap["attacks"]?.toString() ?: "0", "Spikes",
                            statsMap["blocks"]?.toString() ?: "0", "Blocks"
                        )
                        SportType.SOCCER -> PrimarySummary(
                            statsMap["goals"]?.toString() ?: "0", "Goals",
                            statsMap["assists"]?.toString() ?: "0", "Assists"
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            summary.val1,
                            fontSize = 30.sp,
                            fontWeight = FontWeight.Black,
                            color = SportOrange
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            summary.label1,
                            fontSize = 14.sp,
                            color = Color(0xFFDDDDDD),
                            fontWeight = FontWeight.Bold
                        )
                    }

                    VerticalDivider(
                        modifier = Modifier.height(44.dp),
                        color = Color(0xFF383838),
                        thickness = 1.dp
                    )

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            summary.val2,
                            fontSize = 30.sp,
                            fontWeight = FontWeight.Black,
                            color = SportOrange
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            summary.label2,
                            fontSize = 14.sp,
                            color = Color(0xFFDDDDDD),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Sport-Specific Metrics Section Header
            Text(
                text = "Sport-Specific Metrics",
                modifier = Modifier.align(Alignment.Start),
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = SportOrange
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Sport-Specific Metrics Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = DarkCardBg)
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    val stats = currentPlayer?.stats ?: emptyMap()

                    when (effectiveSportType) {
                        SportType.KABADDI -> {
                            MetricRow("Total Raids", (stats["total_raids"] ?: 0).toString())
                            MetricRow("Success Raids", (stats["success_raids"] ?: 0).toString())
                            MetricRow("Super Raids", (stats["super_raids"] ?: 0).toString())
                            MetricRow("Super Tackles", (stats["super_tackles"] ?: 0).toString(), isLast = true)
                        }
                        SportType.CRICKET -> {
                            val matches = stats["matches"] ?: 0
                            val runs = stats["runs"] ?: 0
                            val battingAvg = if (matches > 0) String.format(Locale.US, "%.1f", runs.toFloat() / matches) else "0.0"
                            val strikeRate = if (stats.containsKey("strike_rate")) "${stats["strike_rate"]}.0" else "0.0"
                            val bestBowling = if (stats.containsKey("best_bowling_wickets")) "${stats["best_bowling_wickets"]}/${stats["best_bowling_runs"] ?: 0}" else "-"

                            MetricRow("Matches Played", matches.toString())
                            MetricRow("Batting Average", battingAvg)
                            MetricRow("Strike Rate", strikeRate)
                            MetricRow("Best Bowling", bestBowling, isLast = true)
                        }
                        SportType.VOLLEYBALL -> {
                            MetricRow("Matches Played", (stats["matches"] ?: 0).toString())
                            MetricRow("Serve Aces", (stats["aces"] ?: 0).toString())
                            MetricRow("Blocks", (stats["blocks"] ?: 0).toString())
                            MetricRow("Digs", (stats["digs"] ?: 0).toString(), isLast = true)
                        }
                        SportType.SOCCER -> {
                            MetricRow("Matches Played", (stats["matches"] ?: 0).toString())
                            MetricRow("Yellow Cards", (stats["yellow_cards"] ?: 0).toString())
                            MetricRow("Red Cards", (stats["red_cards"] ?: 0).toString())
                            MetricRow("Clean Sheets", (stats["clean_sheets"] ?: 0).toString(), isLast = true)
                        }
                    }
                }
            }

            if (currentUser != null) {
                Spacer(modifier = Modifier.height(24.dp))
                Button(
                    onClick = { showEditDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SportOrange,
                        contentColor = Color.Black
                    )
                ) {
                    Text("UPDATE PLAYER STATS", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }
        }
    }

    // Edit Stats Dialog for Admin & Scorer
    if (showEditDialog && currentPlayer != null) {
        EditPlayerStatsDialog(
            player = currentPlayer,
            sportType = effectiveSportType,
            onDismiss = { showEditDialog = false },
            onSave = { updatedCareerPoints, updatedMom, updatedStats ->
                viewModel.updatePlayerStats(playerId, updatedCareerPoints, updatedMom, updatedStats)
                Toast.makeText(context, "Player Stats Updated Successfully!", Toast.LENGTH_SHORT).show()
                showEditDialog = false
            }
        )
    }
}

private fun inferSportFromStats(stats: Map<String, Int>?): SportType {
    if (stats == null || stats.isEmpty()) return SportType.KABADDI
    return when {
        stats.containsKey("total_raids") || stats.containsKey("raid_points") -> SportType.KABADDI
        stats.containsKey("runs") || stats.containsKey("wickets") || stats.containsKey("batting_avg") -> SportType.CRICKET
        stats.containsKey("aces") || stats.containsKey("attacks") -> SportType.VOLLEYBALL
        stats.containsKey("goals") || stats.containsKey("assists") -> SportType.SOCCER
        else -> SportType.KABADDI
    }
}

@Composable
fun MetricRow(label: String, value: String, isLast: Boolean = false) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp, horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                color = Color(0xFFDDDDDD),
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = value,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = SportOrange
            )
        }
        if (!isLast) {
            HorizontalDivider(color = Color(0xFF383838), thickness = 1.dp)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditPlayerStatsDialog(
    player: Player,
    sportType: SportType,
    onDismiss: () -> Unit,
    onSave: (Int, Int, Map<String, Int>) -> Unit
) {
    val stats = player.stats

    var careerPointsText by remember { mutableStateOf(player.careerPoints.toString()) }
    var momCountText by remember { mutableStateOf(player.momCount.toString()) }

    var stat1Text by remember {
        mutableStateOf(
            (when (sportType) {
                SportType.KABADDI -> stats["raid_points"]
                SportType.CRICKET -> stats["runs"]
                SportType.VOLLEYBALL -> stats["attacks"]
                SportType.SOCCER -> stats["goals"]
            } ?: 0).toString()
        )
    }
    var stat2Text by remember {
        mutableStateOf(
            (when (sportType) {
                SportType.KABADDI -> stats["tackle_points"]
                SportType.CRICKET -> stats["wickets"]
                SportType.VOLLEYBALL -> stats["blocks"]
                SportType.SOCCER -> stats["assists"]
            } ?: 0).toString()
        )
    }
    var metric1Text by remember {
        mutableStateOf(
            (when (sportType) {
                SportType.KABADDI -> stats["total_raids"]
                SportType.CRICKET -> stats["matches"]
                SportType.VOLLEYBALL -> stats["matches"]
                SportType.SOCCER -> stats["matches"]
            } ?: 0).toString()
        )
    }
    var metric2Text by remember {
        mutableStateOf(
            (when (sportType) {
                SportType.KABADDI -> stats["success_raids"]
                SportType.CRICKET -> stats["batting_avg"]
                SportType.VOLLEYBALL -> stats["aces"]
                SportType.SOCCER -> stats["yellow_cards"]
            } ?: 0).toString()
        )
    }
    var metric3Text by remember {
        mutableStateOf(
            (when (sportType) {
                SportType.KABADDI -> stats["super_raids"]
                SportType.CRICKET -> stats["strike_rate"]
                SportType.VOLLEYBALL -> stats["blocks"]
                SportType.SOCCER -> stats["red_cards"]
            } ?: 0).toString()
        )
    }
    var metric4Text by remember {
        mutableStateOf(
            (when (sportType) {
                SportType.KABADDI -> stats["super_tackles"]
                SportType.CRICKET -> stats["best_bowling_wickets"]
                SportType.VOLLEYBALL -> stats["digs"]
                SportType.SOCCER -> stats["clean_sheets"]
            } ?: 0).toString()
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                "Update Player Stats (${sportType.name})",
                fontWeight = FontWeight.Bold,
                color = SportOrange
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = careerPointsText,
                    onValueChange = { careerPointsText = it },
                    label = { Text("Career Points") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                OutlinedTextField(
                    value = momCountText,
                    onValueChange = { momCountText = it },
                    label = { Text("MOM Awards") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )

                val (label1, label2) = when (sportType) {
                    SportType.KABADDI -> "Raid Points" to "Tackle Points"
                    SportType.CRICKET -> "Runs" to "Wickets"
                    SportType.VOLLEYBALL -> "Spikes / Attacks" to "Blocks"
                    SportType.SOCCER -> "Goals" to "Assists"
                }

                OutlinedTextField(
                    value = stat1Text,
                    onValueChange = { stat1Text = it },
                    label = { Text(label1) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                OutlinedTextField(
                    value = stat2Text,
                    onValueChange = { stat2Text = it },
                    label = { Text(label2) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )

                val (m1Label, m2Label, m3Label, m4Label) = when (sportType) {
                    SportType.KABADDI -> listOf("Total Raids", "Success Raids", "Super Raids", "Super Tackles")
                    SportType.CRICKET -> listOf("Matches Played", "Batting Average", "Strike Rate", "Best Bowling Wickets")
                    SportType.VOLLEYBALL -> listOf("Matches Played", "Serve Aces", "Blocks", "Digs")
                    SportType.SOCCER -> listOf("Matches Played", "Yellow Cards", "Red Cards", "Clean Sheets")
                }

                OutlinedTextField(
                    value = metric1Text,
                    onValueChange = { metric1Text = it },
                    label = { Text(m1Label) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                OutlinedTextField(
                    value = metric2Text,
                    onValueChange = { metric2Text = it },
                    label = { Text(m2Label) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                OutlinedTextField(
                    value = metric3Text,
                    onValueChange = { metric3Text = it },
                    label = { Text(m3Label) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                OutlinedTextField(
                    value = metric4Text,
                    onValueChange = { metric4Text = it },
                    label = { Text(m4Label) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val updatedCareer = careerPointsText.toIntOrNull() ?: player.careerPoints
                    val updatedMom = momCountText.toIntOrNull() ?: player.momCount

                    val updatedMap = HashMap(stats)

                    val val1 = stat1Text.toIntOrNull() ?: 0
                    val val2 = stat2Text.toIntOrNull() ?: 0
                    val m1 = metric1Text.toIntOrNull() ?: 0
                    val m2 = metric2Text.toIntOrNull() ?: 0
                    val m3 = metric3Text.toIntOrNull() ?: 0
                    val m4 = metric4Text.toIntOrNull() ?: 0

                    when (sportType) {
                        SportType.KABADDI -> {
                            updatedMap["raid_points"] = val1
                            updatedMap["tackle_points"] = val2
                            updatedMap["total_raids"] = m1
                            updatedMap["success_raids"] = m2
                            updatedMap["super_raids"] = m3
                            updatedMap["super_tackles"] = m4
                        }
                        SportType.CRICKET -> {
                            updatedMap["runs"] = val1
                            updatedMap["wickets"] = val2
                            updatedMap["matches"] = m1
                            updatedMap["batting_avg"] = m2
                            updatedMap["strike_rate"] = m3
                            updatedMap["best_bowling_wickets"] = m4
                        }
                        SportType.VOLLEYBALL -> {
                            updatedMap["attacks"] = val1
                            updatedMap["blocks"] = val2
                            updatedMap["matches"] = m1
                            updatedMap["aces"] = m2
                            updatedMap["digs"] = m4
                        }
                        SportType.SOCCER -> {
                            updatedMap["goals"] = val1
                            updatedMap["assists"] = val2
                            updatedMap["matches"] = m1
                            updatedMap["yellow_cards"] = m2
                            updatedMap["red_cards"] = m3
                            updatedMap["clean_sheets"] = m4
                        }
                    }

                    onSave(updatedCareer, updatedMom, updatedMap)
                },
                colors = ButtonDefaults.buttonColors(containerColor = SportOrange, contentColor = Color.Black)
            ) {
                Text("SAVE", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCEL", color = Color.White)
            }
        }
    )
}
