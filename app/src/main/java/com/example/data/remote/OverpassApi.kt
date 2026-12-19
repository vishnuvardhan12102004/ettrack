package com.example.data.remote

import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.POST

data class OverpassResponse(
    val elements: List<OverpassElement> = emptyList()
)

data class OverpassCenter(
    val lat: Double = 0.0,
    val lon: Double = 0.0
)

data class OverpassElement(
    val type: String = "node",
    val id: Long = 0,
    val lat: Double? = null,
    val lon: Double? = null,
    val center: OverpassCenter? = null,
    val tags: Map<String, String>? = null
)

interface OverpassApi {
    @FormUrlEncoded
    @POST("interpreter")
    suspend fun queryPlaces(
        @Field("data") query: String
    ): OverpassResponse
}
