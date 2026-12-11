package ai.dronaaim.mobile.data.session

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import ai.dronaaim.mobile.core.time.ApiTimeZone
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.sessionDataStore by preferencesDataStore(name = "session")

/**
 * Small settings that outlive the app process: the insurer picked after login and the chosen time zone.
 * Tokens are not here; Amplify stores them itself.
 */
@Singleton
class SessionStore @Inject constructor(@ApplicationContext private val context: Context) {

    private val store get() = context.sessionDataStore

    val selectedInsurerId: Flow<String?> = store.data.map { it[KEY_INSURER] }

    /** The saved time zone, or the phone's own mapped to an API zone. */
    val timeZone: Flow<ApiTimeZone> = store.data.map {
        ApiTimeZone.fromApiValue(it[KEY_TZ]) ?: ApiTimeZone.fromDevice()
    }

    suspend fun currentInsurerId(): String? = selectedInsurerId.first()

    suspend fun setInsurer(insurerId: String) {
        store.edit { it[KEY_INSURER] = insurerId }
    }

    suspend fun setTimeZone(tz: ApiTimeZone) {
        store.edit { it[KEY_TZ] = tz.apiValue }
    }

    /** On sign-out: forget the insurer so the next user is asked again. The time zone is a device preference and stays. */
    suspend fun clearUser() {
        store.edit { it.remove(KEY_INSURER) }
    }

    private companion object {
        val KEY_INSURER = stringPreferencesKey("insurer_id")
        val KEY_TZ = stringPreferencesKey("time_zone")
    }
}
