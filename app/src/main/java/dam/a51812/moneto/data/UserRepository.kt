package dam.a51812.moneto.data

import android.net.Uri
import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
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
    private val storage = FirebaseStorage.getInstance()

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
            .addSnapshotListener { snap, err ->
                if (err != null) Log.w("Moneto", "observeCurrentUser: $err")
                // id vem sempre do doc id, nao do campo guardado, para nunca vir errado/vazio
                trySend(snap?.toObject(User::class.java)?.copy(id = snap.id))
            }
        awaitClose { listener.remove() }
    }

    suspend fun updateUser(user: User) {
        // sem await, offline o set so completa quando voltar a net e ficava pendurado
        // o firestore guarda em cache local e sincroniza sozinho
        db.collection("users").document(user.id).set(user)
    }

    // faz upload da foto para o storage e guarda a url no doc do user
    suspend fun uploadProfilePhoto(uri: Uri) {
        val uid = auth.currentUser?.uid ?: return
        val ref = storage.reference.child("profile_photos/$uid.jpg")
        ref.putFile(uri).await()
        val url = ref.downloadUrl.await().toString()
        db.collection("users").document(uid).update("photoUrl", url).await()
    }

    // busca utilizadores pelo email para adicionar como amigo
    suspend fun findUserByEmail(email: String): User? {
        val snap = db.collection("users").whereEqualTo("email", email).get().await()
        val doc = snap.documents.firstOrNull() ?: return null
        // usa o id do doc (= uid de auth), nao o campo, senao o pedido ia para o id errado
        return doc.toObject(User::class.java)?.copy(id = doc.id)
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
            .addSnapshotListener { snap, err ->
                // sem este log um erro de regras do firestore passava despercebido e a lista vinha vazia
                if (err != null) Log.w("Moneto", "observeFriendships: $err")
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

    // remove a amizade (apaga o doc partilhado pelos dois)
    suspend fun removeFriendship(friendshipId: String) {
        db.collection("friendships").document(friendshipId).delete().await()
    }

    // muda so o nome do user atual
    suspend fun updateName(name: String) {
        val uid = auth.currentUser?.uid ?: return
        db.collection("users").document(uid).update("name", name)
    }

    fun observeUser(userId: String): Flow<User?> = callbackFlow {
        val listener = db.collection("users").document(userId)
            .addSnapshotListener { snap, err ->
                if (err != null) Log.w("Moneto", "observeUser: $err")
                trySend(snap?.toObject(User::class.java)?.copy(id = snap.id))
            }
        awaitClose { listener.remove() }
    }

    // devolve utilizadores amigos (lista simplificada para perfil público)
    suspend fun getFriends(friendIds: List<String>): List<User> {
        if (friendIds.isEmpty()) return emptyList()
        // procura pelo id do doc, nao pelo campo "id", para funcionar mesmo com docs antigos
        val snap = db.collection("users").whereIn(FieldPath.documentId(), friendIds).get().await()
        return snap.documents.mapNotNull { it.toObject(User::class.java)?.copy(id = it.id) }
    }

    // apaga a conta toda e os dados associados, para nao ficar lixo no firestore
    suspend fun deleteAccount() {
        val uid = auth.currentUser?.uid ?: return

        // apaga as amizades onde o user participa
        val friendships = db.collection("friendships").whereArrayContains("userIds", uid).get().await()
        for (doc in friendships.documents) doc.reference.delete().await()

        // apaga os dados financeiros do user nas varias coleçoes
        for (col in listOf("expenses", "subscriptions", "savings", "debts")) {
            val docs = db.collection(col).whereEqualTo("userId", uid).get().await()
            for (doc in docs.documents) doc.reference.delete().await()
        }

        // apaga a foto de perfil, ignora se nao existir
        try { storage.reference.child("profile_photos/$uid.jpg").delete().await() } catch (_: Exception) {}

        db.collection("users").document(uid).delete().await()

        // por ultimo apaga a conta do auth, precisa de login recente senao da erro
        auth.currentUser?.delete()?.await()
    }
}
