package sk.receipttracker.data.model

data class UserAccount(
    val id: String,
    val displayName: String,
    val email: String,
    val photoUrl: String? = null
)
