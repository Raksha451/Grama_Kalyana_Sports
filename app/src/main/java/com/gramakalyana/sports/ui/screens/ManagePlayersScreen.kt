package com.gramakalyana.sports.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.firebase.auth.FirebaseAuth
import com.gramakalyana.sports.data.model.Player
import com.gramakalyana.sports.ui.viewmodel.PlayersViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManagePlayersScreen(
    teamId: String,
    onBack: () -> Unit,
    onPlayerSelected: (String) -> Unit = {},
    showAppBar: Boolean = true,
    viewModel: PlayersViewModel = viewModel(),
    isAdmin: Boolean = false
) {
    val context = LocalContext.current
    val currentUser = FirebaseAuth.getInstance().currentUser
    val isAuthorized = isAdmin || currentUser != null

    LaunchedEffect(teamId) {
        viewModel.loadPlayers(teamId)
    }

    var showAddDialog by remember { mutableStateOf(false) }
    var playerToEdit by remember { mutableStateOf<Player?>(null) }
    var playerToDelete by remember { mutableStateOf<Player?>(null) }

    var playerName by remember { mutableStateOf("") }
    var jerseyNumber by remember { mutableStateOf("") }
    var position by remember { mutableStateOf("") }

    val players by viewModel.players.collectAsState()

    Scaffold(
        topBar = {
            if (showAppBar) {
                TopAppBar(
                    title = { Text("Manage Players", fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        titleContentColor = MaterialTheme.colorScheme.onPrimary,
                        navigationIconContentColor = MaterialTheme.colorScheme.onPrimary
                    )
                )
            }
        },
        floatingActionButton = {
            if (isAuthorized) {
                FloatingActionButton(
                    onClick = {
                        playerName = ""
                        jerseyNumber = ""
                        position = ""
                        showAddDialog = true
                    },
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add Player")
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
            ) {
                val countLabel = if (teamId == "global") {
                    "Total Players: ${players.size}"
                } else {
                    "Total Players in Team: ${players.size}"
                }
                Text(
                    text = countLabel,
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp)
            ) {
                items(players, key = { it.id }) { player ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        ListItem(
                            headlineContent = { Text(player.name, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) },
                            supportingContent = {
                                val pos = player.position?.ifBlank { "Player" } ?: "Player"
                                val jersey = player.jerseyNumber?.toString() ?: "-"
                                Text("Position: $pos | Jersey: #$jersey")
                            },
                            leadingContent = {
                                Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            },
                            trailingContent = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (isAuthorized) {
                                        IconButton(
                                            onClick = {
                                                playerToEdit = player
                                                playerName = player.name
                                                jerseyNumber = player.jerseyNumber?.toString() ?: ""
                                                position = player.position ?: ""
                                            }
                                        ) {
                                            Icon(
                                                Icons.Default.Edit,
                                                contentDescription = "Edit Player",
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                playerToDelete = player
                                            }
                                        ) {
                                            Icon(
                                                Icons.Default.Delete,
                                                contentDescription = "Delete Player",
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                    TextButton(
                                        onClick = { onPlayerSelected(player.id) },
                                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.secondary)
                                    ) {
                                        Text("Profile →", fontWeight = FontWeight.Bold)
                                    }
                                }
                            },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                        )
                    }
                }
            }
        }

        // Add Player Dialog
        if (showAddDialog) {
            AlertDialog(
                onDismissRequest = { showAddDialog = false },
                containerColor = MaterialTheme.colorScheme.surface,
                title = { Text("Add New Player", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = playerName,
                            onValueChange = { playerName = it },
                            label = { Text("Player Name") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = jerseyNumber,
                                onValueChange = { input ->
                                    jerseyNumber = input.filter { it.isDigit() }
                                },
                                label = { Text("Jersey #") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = position,
                                onValueChange = { position = it },
                                label = { Text("Position") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (playerName.isNotBlank()) {
                                viewModel.addPlayer(
                                    Player(
                                        name = playerName.trim(),
                                        jerseyNumber = jerseyNumber.toIntOrNull(),
                                        position = position.trim().ifBlank { null }
                                    ),
                                    teamId
                                )
                                Toast.makeText(context, "Player Added!", Toast.LENGTH_SHORT).show()
                                showAddDialog = false
                            }
                        }
                    ) {
                        Text("SAVE PLAYER")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showAddDialog = false }) {
                        Text("Cancel")
                    }
                }
            )
        }

        // Edit Player Dialog
        val editingPlayer = playerToEdit
        if (editingPlayer != null) {
            AlertDialog(
                onDismissRequest = { playerToEdit = null },
                containerColor = MaterialTheme.colorScheme.surface,
                title = { Text("Edit Player", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = playerName,
                            onValueChange = { playerName = it },
                            label = { Text("Player Name") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = jerseyNumber,
                                onValueChange = { input ->
                                    jerseyNumber = input.filter { it.isDigit() }
                                },
                                label = { Text("Jersey #") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = position,
                                onValueChange = { position = it },
                                label = { Text("Position") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (playerName.isNotBlank()) {
                                viewModel.updatePlayer(
                                    editingPlayer.copy(
                                        name = playerName.trim(),
                                        jerseyNumber = jerseyNumber.toIntOrNull(),
                                        position = position.trim().ifBlank { null }
                                    )
                                )
                                Toast.makeText(context, "Player Updated!", Toast.LENGTH_SHORT).show()
                                playerToEdit = null
                            }
                        }
                    ) {
                        Text("SAVE CHANGES")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { playerToEdit = null }) {
                        Text("Cancel")
                    }
                }
            )
        }

        // Delete Player Confirmation Dialog
        val deletingPlayer = playerToDelete
        if (deletingPlayer != null) {
            AlertDialog(
                onDismissRequest = { playerToDelete = null },
                containerColor = MaterialTheme.colorScheme.surface,
                title = { Text("Delete Player", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold) },
                text = {
                    Text(
                        "Are you sure you want to delete ${deletingPlayer.name}? This action cannot be undone.",
                        color = MaterialTheme.colorScheme.onSurface
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.deletePlayer(deletingPlayer.id)
                            Toast.makeText(context, "Player Deleted!", Toast.LENGTH_SHORT).show()
                            playerToDelete = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("DELETE")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { playerToDelete = null }) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}
