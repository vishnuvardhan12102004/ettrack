package com.example.data.remote

import com.squareup.moshi.Json
import retrofit2.http.GET
import retrofit2.http.Query

data class NominatimAddress(
    val city: String? = null,
    val town: String? = null,
    val village: String? = null,
    val suburb: String? = null,
    val county: String? = null,
    val state: String? = null,
    @Json(name = "state_district") val stateDistrict: String? = null,
    val country: String? = null,
    val postcode: String? = null
)

data class NominatimPlace(
    @Json(name = "place_id") val placeId: Long = 0,
    val lat: String = "0",
    val lon: String = "0",
    val name: String? = null,
    @Json(name = "display_name") val displayName: String = "",
    val type: String? = null,
    val address: NominatimAddress? = null
)

interface NominatimApi {
    @GET("search")
    suspend fun searchPlaces(
        @Query("q") query: String,
        @Query("format") format: String = "jsonv2",
        @Query("addressdetails") addressDetails: Int = 1,
        @Query("limit") limit: Int = 8
    ): List<NominatimPlace>

    @GET("reverse")
    suspend fun reverseGeocode(
        @Query("lat") lat: Double,
        @Query("lon") lon: Double,
        @Query("format") format: String = "jsonv2",
        @Query("addressdetails") addressDetails: Int = 1
    ): NominatimPlace
}
