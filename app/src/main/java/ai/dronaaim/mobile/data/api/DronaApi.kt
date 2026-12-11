package ai.dronaaim.mobile.data.api

import ai.dronaaim.mobile.data.api.dto.ApiEnvelope
import ai.dronaaim.mobile.data.api.dto.DashboardRangeBody
import ai.dronaaim.mobile.data.api.dto.EventBreakdownDto
import ai.dronaaim.mobile.data.api.dto.FleetListBody
import ai.dronaaim.mobile.data.api.dto.FleetListResponseDto
import ai.dronaaim.mobile.data.api.dto.FnolPendingDto
import ai.dronaaim.mobile.data.api.dto.InsurerStatsDto
import ai.dronaaim.mobile.data.api.dto.SafetyTrendPointDto
import ai.dronaaim.mobile.data.api.dto.UserInfoDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * The endpoints the Super Insurer dashboard uses. Paths are relative to BuildConfig.API_BASE_URL.
 * The Bearer token is added by AuthInterceptor.
 */
interface DronaApi {

    /** The signed-in user and every org/role they hold. `t` stops caches, as on the web. */
    @GET("users/userinfo/{cognitoSub}")
    suspend fun userInfo(
        @Path("cognitoSub") cognitoSub: String,
        @Query("t") cacheBuster: Long = System.currentTimeMillis(),
    ): UserInfoDto

    @POST("dashboard/insurer-stats")
    suspend fun insurerStats(@Body body: DashboardRangeBody): ApiEnvelope<InsurerStatsDto>

    @POST("dashboard/safety-score-trend")
    suspend fun safetyScoreTrend(@Body body: DashboardRangeBody): ApiEnvelope<List<SafetyTrendPointDto>>

    @POST("dashboard/event-breakdown")
    suspend fun eventBreakdown(@Body body: DashboardRangeBody): ApiEnvelope<EventBreakdownDto>

    /** Answers 404 when nothing matches (or the page is past the end), so the raw Response is returned. */
    @POST("fleet/fleetList")
    suspend fun fleetList(
        @Query("page") page: Int,
        @Query("limit") limit: Int,
        @Body body: FleetListBody,
    ): Response<FleetListResponseDto>

    /** Newest pending FNOL events first. Not filtered by date. */
    @GET("fnol/decision-pending/{insurerId}")
    suspend fun pendingFnol(
        @Path("insurerId") insurerId: String,
        @Query("page") page: Int,
        @Query("limit") limit: Int,
    ): Response<FnolPendingDto>
}
