package dam.a51812.moneto.ui.screens.friends

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dam.a51812.moneto.R
import dam.a51812.moneto.data.UserRepository
import dam.a51812.moneto.model.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class FriendsState(val error: String? = null, val success: String? = null)

class FriendsViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = UserRepository()
    private val _state = MutableStateFlow(FriendsState())
    val state = _state.asStateFlow()

    val uid get() = repo.currentUserId ?: ""

    val friendships = repo.observeFriendships(uid)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // pedidos recebidos a espera de resposta
    val incoming = friendships.map { list -> list.filter { it.status == FriendshipStatus.PENDING && it.toId == uid } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // users das amizades e pedidos, por id, para mostrar nomes e emails
    val users: StateFlow<Map<String, User>> = friendships.map { list ->
        val ids = list.map { it.otherId(uid) }
        if (ids.isEmpty()) emptyMap() else repo.getFriends(ids).associateBy { it.id }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    fun sendRequest(email: String) {
        viewModelScope.launch {
            try {
                val target = repo.findUserByEmail(email)
                val ctx = getApplication<Application>()
                if (target == null) {
                    _state.value = FriendsState(error = ctx.getString(R.string.friends_not_found))
                } else if (target.id == uid) {
                    _state.value = FriendsState(error = ctx.getString(R.string.friends_cant_add_self))
                } else if (repo.getFriendship(uid, target.id) != null) {
                    _state.value = FriendsState(error = ctx.getString(R.string.friends_already_exists))
                } else {
                    repo.sendFriendRequest(uid, target.id)
                    _state.value = FriendsState(success = ctx.getString(R.string.friends_request_sent, target.name))
                }
            } catch (e: Exception) {
                _state.value = FriendsState(error = e.message)
            }
        }
    }

    fun accept(f: Friendship) {
        viewModelScope.launch { repo.acceptFriendRequest(f.id) }
    }

    fun reject(f: Friendship) {
        viewModelScope.launch { repo.rejectFriendRequest(f.id) }
    }
}
