package com.familyguard.child.net

import com.familyguard.child.data.DevicePrefs
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

interface DeviceApi {
    @POST("api/device/pair")
    suspend fun pair(@Body req: PairRequest): PairResponse

    @GET("api/device/config")
    suspend fun getConfig(): ConfigResponse

    @POST("api/device/report/installed-apps")
    suspend fun reportInstalledApps(@Body req: ReportInstalledAppsRequest): OkResponse

    @POST("api/device/report/usage")
    suspend fun reportUsage(@Body req: ReportUsageRequest): OkResponse

    @POST("api/device/report/location")
    suspend fun reportLocation(@Body req: ReportLocationRequest): OkResponse

    @POST("api/device/report/browsing")
    suspend fun reportBrowsing(@Body req: ReportBrowsingRequest): OkResponse
}

object ApiClient {
    fun create(prefs: DevicePrefs): DeviceApi {
        val authInterceptor = Interceptor { chain ->
            val token = prefs.deviceToken
            val request = if (token != null) {
                chain.request().newBuilder()
                    .addHeader("Authorization", "Device $token")
                    .build()
            } else {
                chain.request()
            }
            chain.proceed(request)
        }

        val client = OkHttpClient.Builder()
            .addInterceptor(authInterceptor)
            .build()

        return Retrofit.Builder()
            .baseUrl(prefs.serverBaseUrl)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(DeviceApi::class.java)
    }
}
