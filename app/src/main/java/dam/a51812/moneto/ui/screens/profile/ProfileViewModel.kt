package dam.a51812.moneto.ui.screens.profile

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.FirebaseFirestore
import dam.a51812.moneto.data.UserRepository
import dam.a51812.moneto.model.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class ProfileViewModel(private val targetUserId: String) : ViewModel() {
    private val repo = UserRepository()
    private val db = FirebaseFirestore.getInstance()

    private val myId = repo.currentUserId ?: ""

    val profile: StateFlow<User?> = repo.observeUser(targetUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // amizade aceite entre o user atual e o perfil, null se nao sao amigos
    val friendship: StateFlow<Friendship?> = repo.observeFriendships(myId)
        .map { list -> list.find { it.otherId(myId) == targetUserId && it.status == FriendshipStatus.FRIEND } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val isFriend: StateFlow<Boolean> = friendship
        .map { it != null }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    // faz upload da nova foto de perfil, so faz sentido no meu perfil
    fun uploadPhoto(uri: Uri) {
        viewModelScope.launch {
            repo.uploadProfilePhoto(uri)
        }
    }

    // alterna entre amigo e chegado
    fun toggleType() {
        viewModelScope.launch {
            val f = friendship.value ?: return@launch
            val newType = if (f.type == FriendshipType.AMIGO) FriendshipType.CHEGADO else FriendshipType.AMIGO
            repo.updateFriendshipType(f.id, newType)
        }
    }

    // remove a amizade
    fun removeFriend(onDone: () -> Unit) {
        viewModelScope.launch {
            val f = friendship.value ?: return@launch
            repo.removeFriendship(f.id)
            onDone()
        }
    }

    // muda o meu nome, so faz sentido no meu perfil
    fun updateName(name: String) {
        viewModelScope.launch { repo.updateName(name) }
    }

    // dados financeiros do perfil, lidos do firestore
    val expenses = MutableStateFlow<List<Expense>>(emptyList())
    val subscriptions = MutableStateFlow<List<Subscription>>(emptyList())
    val savings = MutableStateFlow<List<Saving>>(emptyList())
    val debts = MutableStateFlow<List<Debt>>(emptyList())
    // as minhas dividas, para mostrar o saldo com esta pessoa no perfil dela
    val myDebts = MutableStateFlow<List<Debt>>(emptyList())

    init {
        viewModelScope.launch {
            try {
                expenses.value = db.collection("expenses").whereEqualTo("userId", targetUserId).get().await().toObjects(Expense::class.java)
                subscriptions.value = db.collection("subscriptions").whereEqualTo("userId", targetUserId).get().await().toObjects(Subscription::class.java)
                savings.value = db.collection("savings").whereEqualTo("userId", targetUserId).get().await().toObjects(Saving::class.java)
                debts.value = db.collection("debts").whereEqualTo("userId", targetUserId).get().await().toObjects(Debt::class.java)
                if (myId.isNotBlank()) myDebts.value = db.collection("debts").whereEqualTo("userId", myId).get().await().toObjects(Debt::class.java)
            } catch (_: Exception) {}
        }
    }
}

class ProfileViewModelFactory(private val userId: String) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return ProfileViewModel(userId) as T
    }
}
