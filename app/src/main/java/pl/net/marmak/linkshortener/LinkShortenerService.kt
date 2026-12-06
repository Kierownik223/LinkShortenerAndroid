package pl.net.marmak.linkshortener

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

interface LinkShortenerService {
    @GET("url")
    suspend fun get_url(
        @Query("id") id: String
    ): Response<UrlBody>

    @GET("stats")
    suspend fun get_stats(): Response<Stats>

    @GET("version")
    suspend fun get_version(): Response<Version>

    @POST("url")
    suspend fun post_url(
        @Body request: UrlBody
    ): Response<LinkBody>
}