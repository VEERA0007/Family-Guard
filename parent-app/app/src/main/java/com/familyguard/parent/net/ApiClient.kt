package com.familyguard.parent.net

import com.familyguard.parent.data.ParentPrefs
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.*

interface ParentApi {
    @POST("api/auth/register")
    suspend fun register(@Body req: RegisterOrLoginRequest): AuthResponse

    @POST("api/auth/login")
    suspend fun login(@Body req: RegisterOrLoginRequest): AuthResponse

    @POST("api/parent/children")
    suspend fun createChild(@Body req: CreateChildRequest): ChildDto

    @GET("api/parent/children")
    suspend fun listChildren(): List<ChildDto>

    @POST("api/parent/children/{childId}/pairing-code")
    suspend fun createPairingCode(@Path("childId") childId: String): PairingCodeResponse

    @GET("api/parent/children/{childId}/limits")
    suspend fun getLimits(@Path("childId") childId: String): LimitsDto

    @PUT("api/parent/children/{childId}/limits")
    suspend fun updateLimits(@Path("childId") childId: String, @Body req: UpdateLimitsRequest): OkResponse

    @GET("api/parent/children/{childId}/usage")
    suspend fun getUsage(@Path("childId") childId: String, @Query("date") date: String? = null): UsageResponse

    @GET("api/parent/children/{childId}/apps")
    suspend fun getApps(@Path("childId") childId: String): List<AppWithRuleDto>

    @PUT("api/parent/children/{childId}/apps/{packageName}/rule")
    suspend fun setAppRule(
        @Path("childId") childId: String,
        @Path("packageName") packageName: String,
        @Body req: SetAppRuleRequest
    ): OkResponse

    @GET("api/parent/children/{childId}/location/latest")
    suspend fun getLatestLocation(@Path("childId") childId: String): LocationDto?

    @GET("api/parent/children/{childId}/location/history")
    suspend fun getLocationHistory(@Path("childId") childId: String, @Query("since") since: Long? = null): List<LocationDto>

    @POST("api/parent/children/{childId}/geofences")
    suspend fun createGeofence(@Path("childId") childId: String, @Body req: CreateGeofenceRequest): Map<String, String>

    @GET("api/parent/children/{childId}/geofences")
    suspend fun listGeofences(@Path("childId") childId: String): List<GeofenceDto>

    @DELETE("api/parent/children/{childId}/geofences/{geofenceId}")
    suspend fun deleteGeofence(@Path("childId") childId: String, @Path("geofenceId") geofenceId: String): OkResponse

    @GET("api/parent/children/{childId}/browsing-history")
    suspend fun getBrowsingHistory(@Path("childId") childId: String): List<BrowsingEntryDto>

    @POST("api/parent/children/{childId}/website-rules")
    suspend fun setWebsiteRule(@Path("childId") childId: String, @Body req: SetWebsiteRuleRequest): OkResponse

    @GET("api/parent/children/{childId}/website-rules")
    suspend fun getWebsiteRules(@Path("childId") childId: String): List<WebsiteRuleDto>

    @GET("api/parent/children/{childId}/alerts")
    suspend fun getAlerts(@Path("childId") childId: String): List<AlertDto>
}

object ApiClient {
    fun create(prefs: ParentPrefs): ParentApi {
        val authInterceptor = Interceptor { chain ->
            val token = prefs.authToken
            val request = if (token != null) {
                chain.request().newBuilder().addHeader("Authorization", "Bearer $token").build()
            } else chain.request()
            chain.proceed(request)
        }
        val client = OkHttpClient.Builder().addInterceptor(authInterceptor).build()
        return Retrofit.Builder()
            .baseUrl(prefs.serverBaseUrl)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ParentApi::class.java)
    }
}
