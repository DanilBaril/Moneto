package dam.a51812.moneto.model

enum class FriendshipStatus { PENDING, FRIEND }
enum class FriendshipType { AMIGO, CHEGADO }

data class Friendship(
    val id: String = "",
    val fromId: String = "",
    val toId: String = "",
    // lista com os dois ids para queries com arrayContains
    val userIds: List<String> = emptyList(),
    val status: FriendshipStatus = FriendshipStatus.PENDING,
    val type: FriendshipType = FriendshipType.AMIGO,
    val createdAt: Long = 0
) {
    // devolve o id do outro user da amizade
    fun otherId(myId: String) = if (fromId == myId) toId else fromId
}
