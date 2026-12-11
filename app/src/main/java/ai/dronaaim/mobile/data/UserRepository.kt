package ai.dronaaim.mobile.data

import ai.dronaaim.mobile.data.api.DronaApi
import ai.dronaaim.mobile.data.auth.AuthRepository
import ai.dronaaim.mobile.data.session.SessionStore
import ai.dronaaim.mobile.domain.Mappers
import ai.dronaaim.mobile.domain.UserProfile
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

/** The signed-in user, from /users/userinfo. Cached for the life of the process; cleared on sign-out. */
@Singleton
class UserRepository @Inject constructor(
    private val api: DronaApi,
    private val auth: AuthRepository,
    private val session: SessionStore,
) {
    private val mutex = Mutex()
    private var cached: UserProfile? = null

    suspend fun profile(refresh: Boolean = false): UserProfile = mutex.withLock {
        cached?.takeUnless { refresh }?.let { return it }
        val sub = auth.userSub() ?: throw SessionExpiredException()
        Mappers.userProfile(api.userInfo(sub)).also { cached = it }
    }

    suspend fun signOut() {
        mutex.withLock { cached = null }
        session.clearUser()
        auth.signOut()
    }
}
