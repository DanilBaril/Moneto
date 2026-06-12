package dam.a51812.moneto.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import dam.a51812.moneto.model.Friendship
import dam.a51812.moneto.model.FriendshipStatus
import dam.a51812.moneto.model.FriendshipType
import dam.a51812.moneto.model.User
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class UserRepository {
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    val currentUserId get() = auth.currentUser?.uid

    suspend fun login(email: String, password: String) {
        auth.signInWithEmailAndPassword(email, password).await()
    }

    suspend fun register(email: String, password: String, name: String) {
        val result = auth.createUserWithEmailAndPassword(email, password).await()
        val uid = result.user!!.uid
        // ordem inicial das categorias no orcamento
        val user = User(id = uid, name = name, email = email, categoryOrder = listOf("ALIMENTACAO", "SERVICOS", "LAZER", "IMPREVISTOS"))
        db.collection("users").document(uid).set(user).await()
    }

    fun logout() = auth.signOut()

    fun isLoggedIn() = auth.currentUser != null

    fun observeCurrentUser(): Flow<User?> = callbackFlow {
        val uid = auth.currentUser?.uid ?: run { trySend(null); close(); return@callbackFlow }
        val listener = db.collection("users").document(uid)
            .addSnapshotListener { snap, _ ->
                trySend(snap?.toObject(User::class.java))
            }
        awaitClose { listener.remove() }
    }

    suspend fun updateUser(user: User) {
        // sem await, offline o set so completa quando voltar a net e ficava pendurado
        // o firestore guarda em cache local e sincroniza sozinho
        db.collection("users").document(user.id).set(user)
    }

    // busca utilizadores pelo email para adicionar como amigo
    suspend fun findUserByEmail(email: String): User? {
        val snap = db.collection("users").whereEqualTo("email", email).get().await()
        return snap.documents.firstOrNull()?.toObject(User::class.java)
    }

    // id unico por par de users para nao haver pedidos duplicados
    private fun friendshipId(a: String, b: String) = if (a < b) "${a}_$b" else "${b}_$a"

    suspend fun getFriendship(a: String, b: String): Friendship? {
        val snap = db.collection("friendships").document(friendshipId(a, b)).get().await()
        return snap.toObject(Friendship::class.java)
    }

    suspend fun sendFriendRequest(fromId: String, toId: String) {
        val id = friendshipId(fromId, toId)
        val f = Friendship(id = id, fromId = fromId, toId = toId, userIds = listOf(fromId, toId), createdAt = System.currentTimeMillis())
        db.collection("friendships").document(id).set(f).await()
    }

    // todas as amizades e pedidos onde o user participa
    fun observeFriendships(userId: String): Flow<List<Friendship>> = callbackFlow {
        val listener = db.collection("friendships").whereArrayContains("userIds", userId)
            .addSnapshotListener { snap, _ ->
                trySend(snap?.toObjects(Friendship::class.java) ?: emptyList())
            }
        awaitClose { listener.remove() }
    }

    suspend fun acceptFriendRequest(friendshipId: String) {
        db.collection("friendships").document(friendshipId).update("status", FriendshipStatus.FRIEND.name).await()
    }

    suspend fun rejectFriendRequest(friendshipId: String) {
        db.collection("friendships").document(friendshipId).delete().await()
    }

    suspend fun updateFriendshipType(friendshipId: String, type: FriendshipType) {
        db.collection("friendships").document(friendshipId).update("type", type.name)
    }

    fun observeUser(userId: String): Flow<User?> = callbackFlow {
        val listener = db.collection("users").document(userId)
            .addSnapshotListener { snap, _ -> trySend(snap?.toObject(User::class.java)) }
        awaitClose { listener.remove() }
    }

    // devolve utilizadores amigos (lista simplificada para perfil público)
    suspend fun getFriends(friendIds: List<String>): List<User> {
        if (friendIds.isEmpty()) return emptyList()
        val snap = db.collection("users").whereIn("id", friendIds).get().await()
        return snap.toObjects(User::class.java)
    }
}
