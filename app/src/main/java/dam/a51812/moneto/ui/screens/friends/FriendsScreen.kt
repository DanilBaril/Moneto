package dam.a51812.moneto.ui.screens.friends

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import dam.a51812.moneto.R
import dam.a51812.moneto.model.FriendshipStatus
import dam.a51812.moneto.model.FriendshipType

// circulo com a foto do amigo, ou a inicial do nome se nao tiver foto
@Composable
fun Avatar(name: String?, photoUrl: String? = null) {
    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(40.dp)) {
        if (!photoUrl.isNullOrBlank()) {
            AsyncImage(model = photoUrl, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            Box(contentAlignment = Alignment.Center) {
                Text(name?.firstOrNull()?.uppercase() ?: "?",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FriendsScreen(
    onNavigateToProfile: (String) -> Unit,
    onBack: () -> Unit,
    vm: FriendsViewModel = viewModel()
) {
    val friendships by vm.friendships.collectAsState()
    val incoming by vm.incoming.collectAsState()
    val users by vm.users.collectAsState()
    val state by vm.state.collectAsState()
    var showAdd by remember { mutableStateOf(false) }
    var showRequests by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    val uid = vm.uid

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(if (showRequests) R.string.friends_requests else R.string.friends_title)) },
                navigationIcon = {
                    IconButton(onClick = { if (showRequests) showRequests = false else onBack() }) {
                        Icon(Icons.Default.ArrowBack, stringResource(R.string.back))
                    }
                },
                actions = {
                    if (!showRequests) {
                        // pedidos recebidos, com badge a mostrar quantos
                        IconButton(onClick = { showRequests = true }) {
                            BadgedBox(badge = {
                                if (incoming.isNotEmpty()) Badge { Text("${incoming.size}") }
                            }) {
                                Icon(Icons.Default.Notifications, stringResource(R.string.friends_requests))
                            }
                        }
                        IconButton(onClick = { showAdd = true }) {
                            Icon(Icons.Default.PersonAdd, stringResource(R.string.friends_add))
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding)) {
            state.error?.let {
                Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(16.dp))
            }
            state.success?.let {
                Text(it, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(16.dp))
            }
            if (showRequests) {
                if (incoming.isEmpty()) {
                    Text(stringResource(R.string.friends_no_requests), modifier = Modifier.padding(16.dp))
                }
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(incoming) { f ->
                        val sender = users[f.fromId]
                        ListItem(
                            leadingContent = { Avatar(sender?.name, sender?.photoUrl) },
                            headlineContent = { Text(sender?.name ?: "...", fontWeight = FontWeight.SemiBold) },
                            supportingContent = { Text(sender?.email ?: "") },
                            trailingContent = {
                                Row {
                                    FilledTonalIconButton(onClick = { vm.accept(f) }) {
                                        Icon(Icons.Default.Check, stringResource(R.string.friends_accept), tint = MaterialTheme.colorScheme.primary)
                                    }
                                    Spacer(Modifier.width(4.dp))
                                    FilledTonalIconButton(onClick = { vm.reject(f) }) {
                                        Icon(Icons.Default.Close, stringResource(R.string.friends_reject), tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        )
                        HorizontalDivider()
                    }
                }
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    // amigos aceites
                    items(friendships.filter { it.status == FriendshipStatus.FRIEND }) { f ->
                        val friend = users[f.otherId(uid)]
                        val chegado = f.type == FriendshipType.CHEGADO
                        ListItem(
                            leadingContent = { Avatar(friend?.name, friend?.photoUrl) },
                            headlineContent = { Text(friend?.name ?: "...", fontWeight = FontWeight.SemiBold) },
                            supportingContent = {
                                Text(stringResource(if (chegado) R.string.friend_type_chegado else R.string.friend_type_amigo),
                                    color = if (chegado) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant)
                            },
                            modifier = Modifier.clickable { onNavigateToProfile(f.otherId(uid)) }
                        )
                        HorizontalDivider()
                    }
                    // pedidos enviados a aguardar resposta
                    items(friendships.filter { it.status == FriendshipStatus.PENDING && it.fromId == uid }) { f ->
                        ListItem(
                            leadingContent = { Avatar(users[f.toId]?.name, users[f.toId]?.photoUrl) },
                            headlineContent = { Text(users[f.toId]?.name ?: "...") },
                            supportingContent = { Text(stringResource(R.string.friends_sent)) },
                            trailingContent = { Icon(Icons.Default.HourglassEmpty, null, tint = MaterialTheme.colorScheme.onSurfaceVariant) }
                        )
                        HorizontalDivider()
                    }
                }
            }
        }
    }

    if (showAdd) {
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text(stringResource(R.string.friends_add_title)) },
            text = {
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text(stringResource(R.string.friends_friend_email)) }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (email.contains("@")) {
                        vm.sendRequest(email)
                        showAdd = false
                        email = ""
                    }
                }) { Text(stringResource(R.string.add)) }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text(stringResource(R.string.cancel)) } }
        )
    }
}
