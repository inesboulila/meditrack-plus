package com.meditrack.data

import android.content.Context
import android.content.SharedPreferences
import com.meditrack.BuildConfig
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.*

data class RegisterReq(val email: String, val password: String, val fullName: String)
data class LoginReq(val email: String, val password: String)
data class AuthRes(val token: String, val fullName: String)

data class Appointment(
    val id: Long = 0, val title: String, val doctor: String?, val location: String?,
    val notes: String?, val scheduledAt: String, // ISO local date-time
)

data class Medication(
    val id: Long = 0, val name: String, val dosage: String?, val notes: String?,
    val timeOfDay: String, // HH:mm[:ss]
    val startDate: String, val endDate: String?, val active: Boolean = true,
)

data class HealthRecord(
    val id: Long = 0, val type: String, // WEIGHT | HEIGHT | GLUCOSE
    val value: Double, val unit: String, val recordedAt: String, val note: String?,
)

interface Api {
    @POST("api/auth/register") suspend fun register(@Body r: RegisterReq): AuthRes
    @POST("api/auth/login") suspend fun login(@Body r: LoginReq): AuthRes

    @GET("api/appointments") suspend fun appointments(): List<Appointment>
    @POST("api/appointments") suspend fun createAppointment(@Body a: Appointment): Appointment
    @DELETE("api/appointments/{id}") suspend fun deleteAppointment(@Path("id") id: Long)

    @GET("api/medications") suspend fun medications(): List<Medication>
    @POST("api/medications") suspend fun createMedication(@Body m: Medication): Medication
    @DELETE("api/medications/{id}") suspend fun deleteMedication(@Path("id") id: Long)

    @GET("api/records") suspend fun records(@Query("type") type: String?): List<HealthRecord>
    @POST("api/records") suspend fun createRecord(@Body r: HealthRecord): HealthRecord
    @DELETE("api/records/{id}") suspend fun deleteRecord(@Path("id") id: Long)
}

object ApiClient {
    val api: Api by lazy {
        val http = OkHttpClient.Builder().addInterceptor { chain ->
            val req = chain.request().newBuilder()
            Session.token?.let { req.header("Authorization", "Bearer $it") }
            chain.proceed(req.build())
        }.build()
        Retrofit.Builder().baseUrl(BuildConfig.API_BASE_URL).client(http)
            .addConverterFactory(GsonConverterFactory.create()).build().create(Api::class.java)
    }
}

object Session {
    private lateinit var prefs: SharedPreferences
    fun init(c: Context) { prefs = c.getSharedPreferences("session", Context.MODE_PRIVATE) }
    var token: String?
        get() = prefs.getString("token", null)
        set(v) = prefs.edit().putString("token", v).apply()
    var name: String?
        get() = prefs.getString("name", null)
        set(v) = prefs.edit().putString("name", v).apply()
    fun clear() = prefs.edit().clear().apply()
}
