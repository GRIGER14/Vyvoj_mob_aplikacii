package sk.receipttracker.util

import android.accounts.AccountManager
import android.content.Context
import android.content.Intent
import android.util.Log
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.tasks.Task
import sk.receipttracker.data.model.UserAccount

object GoogleAuthHelper {

    private const val TAG = "GoogleAuthHelper"

    fun getGoogleSignInIntent(context: Context): Intent {
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
            .requestId()
            .requestProfile()
            .build()

        val googleSignInClient = GoogleSignIn.getClient(context, gso)
        return googleSignInClient.signInIntent
    }

    fun handleSignInResult(completedTask: Task<GoogleSignInAccount>): Pair<UserAccount?, Int?> {
        return try {
            val account = completedTask.getResult(ApiException::class.java)
            if (account != null && !account.id.isNullOrBlank()) {
                val userId = account.id!!
                val name = account.displayName ?: account.givenName ?: account.email ?: "Používateľ"
                val email = account.email ?: ""
                val photo = account.photoUrl?.toString()

                Log.d(TAG, "Google Sign-In Success: $userId - $name ($email)")

                Pair(
                    UserAccount(
                        id = userId,
                        displayName = name,
                        email = email,
                        photoUrl = photo
                    ),
                    null
                )
            } else {
                Log.w(TAG, "Google Sign-In Account or ID was null")
                Pair(null, null)
            }
        } catch (e: ApiException) {
            Log.e(TAG, "Google Sign-In failed with status code: ${e.statusCode}", e)
            Pair(null, e.statusCode)
        } catch (e: Exception) {
            Log.e(TAG, "Unexpected error during Google Sign-In", e)
            Pair(null, -1)
        }
    }

    fun getDeviceGoogleAccounts(context: Context): List<String> {
        return try {
            val am = AccountManager.get(context)
            val accounts = am.getAccountsByType("com.google")
            accounts.map { it.name }.filter { it.isNotBlank() }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun createGoogleUserFromEmail(email: String, name: String? = null): UserAccount {
        val cleanEmail = email.trim()
        val displayName = name?.trim()?.ifEmpty { null }
            ?: cleanEmail.substringBefore("@").replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        val id = "google_" + cleanEmail.lowercase()

        return UserAccount(
            id = id,
            displayName = displayName,
            email = cleanEmail,
            photoUrl = null
        )
    }

    fun getLastSignedInUser(context: Context): UserAccount? {
        return try {
            val account = GoogleSignIn.getLastSignedInAccount(context)
            if (account != null && !account.id.isNullOrBlank()) {
                UserAccount(
                    id = account.id!!,
                    displayName = account.displayName ?: account.email ?: "Používateľ",
                    email = account.email ?: "",
                    photoUrl = account.photoUrl?.toString()
                )
            } else {
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error getting last signed in user", e)
            null
        }
    }

    fun signOut(context: Context, onComplete: () -> Unit = {}) {
        try {
            val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN).build()
            val googleSignInClient = GoogleSignIn.getClient(context, gso)
            googleSignInClient.signOut().addOnCompleteListener {
                onComplete()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error signing out Google client", e)
            onComplete()
        }
    }
}
