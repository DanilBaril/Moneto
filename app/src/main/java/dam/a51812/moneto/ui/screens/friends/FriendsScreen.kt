package dam.a51812.moneto.ui.screens.friends

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import dam.a51812.moneto.R
import dam.a51812.moneto.model.FriendshipStatus
import dam.a51812.moneto.model.FriendshipType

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
                            headlineContent = { Text(sender?.name ?: "...") },
                            supportingContent = { Text(sender?.email ?: "") },
                            trailingContent = {
                                Row {
                                    TextButton(onClick = { vm.accept(f) }) { Text(stringResource(R.string.friends_accept)) }
                                    TextButton(onClick = { vm.reject(f) }) { Text(stringResource(R.string.friends_reject)) }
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
                        ListItem(
                            headlineContent = { Text(friend?.name ?: "...") },
                            supportingContent = {
                                Text(stringResource(if (f.type == FriendshipType.CHEGADO) R.string.friend_type_chegado else R.string.friend_type_amigo))
                            },
                            modifier = Modifier.clickable { onNavigateToProfile(f.otherId(uid)) }
                        )
                        HorizontalDivider()
                    }
                    // pedidos enviados a aguardar resposta
                    items(friendships.filter { it.status == FriendshipStatus.PENDING && it.fromId == uid }) { f ->
                        ListItem(
                            headlineContent = { Text(users[f.toId]?.name ?: "...") },
                            supportingContent = { Text(stringResource(R.string.friends_sent)) }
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
