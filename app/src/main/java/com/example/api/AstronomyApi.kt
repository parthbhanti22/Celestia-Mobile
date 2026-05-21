package com.example.api

import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET

@JsonClass(generateAdapter = true)
data class ApiBody(
    val id: String,
    val name: String,
    val englishName: String,
    val isPlanet: Boolean?,
    val semimajorAxis: Double?,
    val perihelion: Double?,
    val aphelion: Double?,
    val eccentricity: Double?,
    val density: Double?,
    val gravity: Double?,
    val meanRadius: Double?,
    val mass: ApiMass?
)

@JsonClass(generateAdapter = true)
data class ApiMass(
    val massValue: Double,
    val massExponent: Int
)

@JsonClass(generateAdapter = true)
data class BodiesResponse(
    val bodies: List<ApiBody>
)

interface AstronomyApiService {
    @GET("bodies")
    suspend fun getBodies(): BodiesResponse
}

object AstronomyApi {
    private val moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    private val retrofit = Retrofit.Builder()
        .baseUrl("https://api.le-systeme-solaire.net/rest/")
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()

    val service: AstronomyApiService by lazy {
        retrofit.create(AstronomyApiService::class.java)
    }
}
