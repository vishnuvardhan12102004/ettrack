package com.example.data.remote

import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

data class WikipediaThumbnail(
    val source: String? = null,
    val width: Int? = null,
    val height: Int? = null
)

data class WikipediaSummary(
    val title: String? = null,
    val description: String? = null,
    val extract: String? = null,
    val thumbnail: WikipediaThumbnail? = null,
    val originalimage: WikipediaThumbnail? = null
)

data class WikiQueryResponse(
    val query: WikiQueryPages? = null
)

data class WikiQueryPages(
    val pages: Map<String, WikiPageItem>? = null
)

data class WikiPageItem(
    val pageid: Long? = null,
    val title: String? = null,
    val extract: String? = null,
    val thumbnail: WikipediaThumbnail? = null
)

interface WikipediaApi {
    @GET("api/rest_v1/page/summary/{title}")
    suspend fun getSummary(
        @Path("title", encoded = true) title: String
    ): WikipediaSummary

    @GET("w/api.php")
    suspend fun searchNearbyWithPhotos(
        @Query("action") action: String = "query",
        @Query("format") format: String = "json",
        @Query("generator") generator: String = "geosearch",
        @Query("ggscoord") coords: String,
        @Query("ggsradius") radiusMeters: Int = 10000,
        @Query("ggslimit") limit: Int = 15,
        @Query("prop") prop: String = "pageimages|extracts",
        @Query("piprop") piprop: String = "thumbnail",
        @Query("pithumbsize") thumbSize: Int = 640,
        @Query("exintro") exIntro: Int = 1,
        @Query("explaintext") exPlainText: Int = 1,
        @Query("exsentences") exSentences: Int = 2
    ): WikiQueryResponse
}
