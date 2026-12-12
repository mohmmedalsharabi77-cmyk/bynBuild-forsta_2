package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class RemotiveResponse(
    val jobs: List<RemotiveJobDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class RemotiveJobDto(
    val id: Long = 0L,
    val url: String = "",
    val title: String = "",
    @Json(name = "company_name") val companyName: String = "",
    val category: String = "",
    @Json(name = "job_type") val jobType: String = "",
    @Json(name = "publication_date") val publicationDate: String = "",
    @Json(name = "candidate_required_location") val location: String = "",
    val salary: String? = null,
    val description: String = ""
)

@JsonClass(generateAdapter = true)
data class ArbeitnowResponse(
    val data: List<ArbeitnowJobDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class ArbeitnowJobDto(
    val slug: String = "",
    @Json(name = "company_name") val companyName: String = "",
    val title: String = "",
    val description: String = "",
    val remote: Boolean = false,
    val url: String = "",
    val tags: List<String> = emptyList(),
    @Json(name = "job_types") val jobTypes: List<String> = emptyList(),
    val location: String = "",
    @Json(name = "created_at") val createdAt: Long = 0L
)

@JsonClass(generateAdapter = true)
data class TheMuseResponse(
    val results: List<TheMuseJobDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class TheMuseJobDto(
    val id: Long = 0L,
    val name: String = "",
    val contents: String = "",
    @Json(name = "publication_date") val publicationDate: String = "",
    val locations: List<TheMuseNamedDto> = emptyList(),
    val categories: List<TheMuseNamedDto> = emptyList(),
    val levels: List<TheMuseNamedDto> = emptyList(),
    val company: TheMuseNamedDto? = null,
    val refs: TheMuseRefsDto? = null
)

@JsonClass(generateAdapter = true)
data class TheMuseNamedDto(
    val name: String = ""
)

@JsonClass(generateAdapter = true)
data class TheMuseRefsDto(
    @Json(name = "landing_page") val landingPage: String = ""
)

interface RemotiveApi {
    @GET("api/remote-jobs")
    suspend fun getRemoteJobs(@Query("limit") limit: Int = 35): RemotiveResponse
}

interface ArbeitnowApi {
    @GET("api/job-board-api")
    suspend fun getJobBoard(): ArbeitnowResponse
}

interface TheMuseApi {
    @GET("api/public/jobs")
    suspend fun getJobs(
        @Query("page") page: Int = 1,
        @Query("level") level: String? = null
    ): TheMuseResponse
}

object LiveOpportunityServiceFactory {
    private val okHttpClient: OkHttpClient by lazy {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .addInterceptor(logging)
            .build()
    }

    val remotiveApi: RemotiveApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://remotive.com/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create())
            .build()
            .create(RemotiveApi::class.java)
    }

    val arbeitnowApi: ArbeitnowApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://www.arbeitnow.com/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create())
            .build()
            .create(ArbeitnowApi::class.java)
    }

    val theMuseApi: TheMuseApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://www.themuse.com/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create())
            .build()
            .create(TheMuseApi::class.java)
    }
}
