package ai.dronaaim.mobile.data.api

import ai.dronaaim.mobile.data.auth.AuthRepository
import kotlinx.coroutines.runBlocking
import okhttp3.Authenticator
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route
import javax.inject.Inject

/** Adds `Authorization: Bearer <Cognito access token>` to every API call. Runs on OkHttp's background threads. */
class AuthInterceptor @Inject constructor(private val auth: AuthRepository) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val token = runBlocking { auth.accessToken() }
        val request = chain.request().newBuilder().apply {
            if (token != null) header("Authorization", "Bearer $token")
        }.build()
        return chain.proceed(request)
    }
}

/** On a 401, forces one token refresh and retries once. A second 401 reaches the caller (the session has ended). */
class TokenRefreshAuthenticator @Inject constructor(private val auth: AuthRepository) : Authenticator {
    override fun authenticate(route: Route?, response: Response): Request? {
        if (response.priorResponse != null) return null
        val token = runBlocking { auth.accessToken(forceRefresh = true) } ?: return null
        return response.request.newBuilder().header("Authorization", "Bearer $token").build()
    }
}
