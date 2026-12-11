package ai.dronaaim.mobile.data

import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import kotlin.coroutines.cancellation.CancellationException

/** Thrown when the session can't be refreshed: the user has to sign in again. */
class SessionExpiredException : Exception("Your session has ended. Please sign in again.")

object ApiErrors {

    fun isSessionExpired(e: Throwable): Boolean =
        e is SessionExpiredException || (e is HttpException && e.code() == 401)

    /** A short message people can act on. */
    fun message(e: Throwable): String = when (e) {
        is SessionExpiredException -> e.message!!
        is UnknownHostException -> "No internet connection."
        is SocketTimeoutException -> "The server took too long to answer. Try again."
        is IOException -> "Network problem. Check your connection and try again."
        is HttpException -> when (e.code()) {
            401 -> "Your session has ended. Please sign in again."
            403 -> "Your account doesn't have access to this data."
            in 500..599 -> "The server had a problem (${e.code()}). Try again in a moment."
            else -> "Request failed (${e.code()})."
        }
        is SerializationException -> "The server sent data the app didn't expect."
        else -> e.message ?: "Something went wrong."
    }

    /** runCatching that doesn't swallow coroutine cancellation. */
    inline fun <T> attempt(block: () -> T): Result<T> = try {
        Result.success(block())
    } catch (c: CancellationException) {
        throw c
    } catch (t: Throwable) {
        Result.failure(t)
    }
}
