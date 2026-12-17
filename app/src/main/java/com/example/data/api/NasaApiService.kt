package com.example.data.api

import com.example.data.model.ApodModel
import com.example.data.model.ScienceApodItem
import retrofit2.http.GET
import retrofit2.http.Query
import retrofit2.http.Url

interface NasaApiService {
    @GET("planetary/apod")
    suspend fun getApod(
        @Query("api_key") apiKey: String = "DEMO_KEY",
        @Query("date") date: String? = null
    ): ApodModel

    @GET
    suspend fun getScienceApodList(
        @Url url: String = "https://science.nasa.gov/wp-json/wp/v2/apod-basic",
        @Query("per_page") perPage: Int = 25,
        @Query("search") search: String? = null
    ): List<ScienceApodItem>
}
