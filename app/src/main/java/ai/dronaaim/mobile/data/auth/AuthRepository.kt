package ai.dronaaim.mobile.data.auth

import android.util.Log
import com.amplifyframework.auth.AuthException
import com.amplifyframework.auth.cognito.AWSCognitoAuthSession
import com.amplifyframework.auth.options.AuthFetchSessionOptions
import com.amplifyframework.auth.result.step.AuthSignInStep
import com.amplifyframework.kotlin.core.Amplify
import javax.inject.Inject
import javax.inject.Singleton

sealed interface SignInOutcome {
    data object SignedIn : SignInOutcome

    /** First sign-in with a temporary password: Cognito wants a new one. */
    data object NewPasswordRequired : SignInOutcome

    data class Failed(val message: String) : SignInOutcome
}

/**
 * Cognito sign-in through Amplify, the same SRP flow the web portal uses.
 * Amplify keeps the tokens in encrypted storage and refreshes the access token (1 hour) with the refresh token.
 */
@Singleton
class AuthRepository @Inject constructor() {

    suspend fun isSignedIn(): Boolean =
        runCatching { Amplify.Auth.fetchAuthSession().isSignedIn }.getOrDefault(false)

    suspend fun signIn(email: String, password: String): SignInOutcome {
        // Amplify refuses a second sign-in while a session exists, so clear any stale one first.
        if (isSignedIn()) signOut()
        return try {
            val result = Amplify.Auth.signIn(email.trim(), password)
            when {
                result.isSignedIn -> SignInOutcome.SignedIn
                result.nextStep.signInStep == AuthSignInStep.CONFIRM_SIGN_IN_WITH_NEW_PASSWORD ->
                    SignInOutcome.NewPasswordRequired
                else -> SignInOutcome.Failed(
                    "This account needs an extra sign-in step the app doesn't support yet " +
                        "(${result.nextStep.signInStep}). Please sign in on the web portal.",
                )
            }
        } catch (e: AuthException) {
            Log.w(TAG, "Sign-in failed", e)
            SignInOutcome.Failed(friendlyMessage(e))
        }
    }

    suspend fun confirmNewPassword(newPassword: String): SignInOutcome = try {
        val result = Amplify.Auth.confirmSignIn(newPassword)
        if (result.isSignedIn) SignInOutcome.SignedIn
        else SignInOutcome.Failed("Password changed, but sign-in isn't complete (${result.nextStep.signInStep}).")
    } catch (e: AuthException) {
        Log.w(TAG, "New password failed", e)
        SignInOutcome.Failed(friendlyMessage(e))
    }

    /** The Cognito access token for the API's Bearer header; refreshed by Amplify when it has expired. */
    suspend fun accessToken(forceRefresh: Boolean = false): String? = try {
        val options = AuthFetchSessionOptions.builder().forceRefresh(forceRefresh).build()
        (Amplify.Auth.fetchAuthSession(options) as? AWSCognitoAuthSession)?.userPoolTokensResult?.value?.accessToken
    } catch (e: AuthException) {
        Log.w(TAG, "Could not get an access token", e)
        null
    }

    /** The Cognito user id (the token's `sub`), which userinfo is keyed on. */
    suspend fun userSub(): String? = try {
        Amplify.Auth.getCurrentUser().userId
    } catch (e: AuthException) {
        null
    }

    suspend fun signOut() {
        runCatching { Amplify.Auth.signOut() }
    }

    private fun friendlyMessage(e: AuthException): String {
        val type = e::class.simpleName.orEmpty()
        val raw = listOfNotNull(e.message, e.cause?.message).joinToString(" ")
        return when {
            type.contains("NotAuthorized") || type.contains("UserNotFound") ->
                "Incorrect email or password. If you haven't signed in since 24 June 2026, reset your password from the web portal first."
            type.contains("PasswordResetRequired") ->
                "You need to reset your password. Use \"Forgot password\" on the web portal, then sign in here."
            type.contains("UserNotConfirmed") ->
                "Your account isn't confirmed yet. Contact hello@dronaaim.ai."
            type.contains("InvalidPassword") ->
                "That password doesn't meet the rules. ${e.recoverySuggestion}".trim()
            type.contains("TooManyRequests") || type.contains("LimitExceeded") || type.contains("TooManyFailedAttempts") ->
                "Too many attempts. Wait a few minutes and try again."
            raw.contains("network", ignoreCase = true) || raw.contains("UnknownHost", ignoreCase = true) ||
                raw.contains("Unable to resolve host", ignoreCase = true) ->
                "No internet connection. Check your connection and try again."
            else -> e.message ?: "Sign-in failed. Please try again."
        }
    }

    private companion object {
        const val TAG = "AuthRepository"
    }
}
