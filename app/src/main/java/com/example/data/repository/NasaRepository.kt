package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.BuildConfig
import com.example.data.api.NasaApiService
import com.example.data.model.ApodModel
import okhttp3.Cache
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

private const val TAG = "NasaRepository"

object RetrofitClient {
    private var okHttpClient: OkHttpClient? = null
    private var api: NasaApiService? = null

    fun getApiService(context: Context?): NasaApiService {
        if (api != null) return api!!

        val builder = OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .writeTimeout(10, TimeUnit.SECONDS)
            .connectionPool(ConnectionPool(8, 5, TimeUnit.MINUTES))
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) CosmosExplorer/1.0")
                    .header("Accept", "application/json")
                    .build()
                chain.proceed(request)
            }

        context?.cacheDir?.let { cacheDir ->
            try {
                val httpCacheDirectory = File(cacheDir, "nasa_http_cache")
                builder.cache(Cache(httpCacheDirectory, 30L * 1024 * 1024))
            } catch (e: Exception) {
                Log.w(TAG, "Failed creating http cache", e)
            }
        }

        val client = builder.build()
        okHttpClient = client

        val retrofit = Retrofit.Builder()
            .baseUrl("https://api.nasa.gov/")
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create())
            .build()

        val service = retrofit.create(NasaApiService::class.java)
        api = service
        return service
    }
}

class NasaRepository(private val context: Context? = null) {
    private val api: NasaApiService
        get() = RetrofitClient.getApiService(context)

    private val apodCacheByDate = ConcurrentHashMap<String, ApodModel>()

    private val apiKey: String
        get() = try {
            BuildConfig.NASA_API_KEY.ifEmpty { "DEMO_KEY" }
        } catch (_: Exception) {
            "DEMO_KEY"
        }

    var lastWasFallback: Boolean = false
        private set

    private fun getPastDate(daysAgo: Int): String {
        val calendar = Calendar.getInstance()
        calendar.add(Calendar.DAY_OF_YEAR, -daysAgo)
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(calendar.time)
    }

    private fun saveApodToPreferences(apod: ApodModel) {
        try {
            context?.getSharedPreferences("nasa_cache", Context.MODE_PRIVATE)?.edit()?.apply {
                putString("cached_title", apod.title)
                putString("cached_explanation", apod.explanation)
                putString("cached_date", apod.date)
                putString("cached_url", apod.url)
                putString("cached_hdurl", apod.hdurl)
                putString("cached_media_type", apod.mediaType)
                putString("cached_copyright", apod.copyright)
                apply()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to cache APOD", e)
        }
    }

    fun getCachedOrFeaturedApod(): ApodModel {
        try {
            val prefs = context?.getSharedPreferences("nasa_cache", Context.MODE_PRIVATE)
            val title = prefs?.getString("cached_title", null)
            val url = prefs?.getString("cached_url", null)
            if (!title.isNullOrBlank() && !url.isNullOrBlank()) {
                return ApodModel(
                    title = title,
                    explanation = prefs.getString("cached_explanation", "") ?: "",
                    date = prefs.getString("cached_date", getPastDate(0)) ?: getPastDate(0),
                    url = url,
                    hdurl = prefs.getString("cached_hdurl", null),
                    mediaType = prefs.getString("cached_media_type", "image") ?: "image",
                    copyright = prefs.getString("cached_copyright", null)
                )
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed reading cached APOD", e)
        }

        return ApodModel(
            title = "Geminids Between Winter Walnut Trees",
            explanation = "Colorful meteors streak the night sky from the Geminids meteor shower, which peaked in mid-December. Asteroid 3200 Phaethon sheds dust grains that create these brilliant trails over bare winter walnut trees.",
            date = "2026-12-17",
            url = "https://assets.science.nasa.gov/content/dam/science/cds/apod/apod/2026/december/Nogales_Geminidas.jpeg",
            hdurl = "https://assets.science.nasa.gov/content/dam/science/cds/apod/apod/2026/december/Nogales_Geminidas.jpeg",
            mediaType = "image",
            copyright = "Eder Galway"
        )
    }

    suspend fun getScienceApodList(perPage: Int = 30): List<com.example.data.model.ScienceApodItem> {
        return try {
            api.getScienceApodList(perPage = perPage)
        } catch (e: Exception) {
            Log.w(TAG, "Failed fetching science apod list", e)
            emptyList()
        }
    }

    suspend fun getApod(date: String? = null): ApodModel {
        lastWasFallback = false

        // Check in-memory date cache first
        if (!date.isNullOrBlank() && apodCacheByDate.containsKey(date)) {
            return apodCacheByDate[date]!!
        }

        // Try Official Science NASA APOD endpoint (ultra-fast, official, updated daily)
        try {
            val items = api.getScienceApodList(perPage = 25, search = date)
            if (items.isNotEmpty()) {
                // Populate date cache with all items
                for (item in items) {
                    val converted = item.toApodModel()
                    apodCacheByDate[converted.date] = converted
                }

                if (!date.isNullOrBlank()) {
                    val match = items.firstOrNull { it.date == date }?.toApodModel()
                        ?: apodCacheByDate[date]
                    if (match != null) {
                        saveApodToPreferences(match)
                        return match
                    }
                } else {
                    val todayApod = items.first().toApodModel()
                    saveApodToPreferences(todayApod)
                    return todayApod
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Science NASA APOD endpoint error ($e), trying planetary API...")
        }

        // Fallback to api.nasa.gov/planetary/apod if science endpoint was unreachable
        if (!date.isNullOrBlank()) {
            return try {
                val apod = api.getApod(apiKey = apiKey, date = date)
                saveApodToPreferences(apod)
                apodCacheByDate[apod.date] = apod
                apod
            } catch (e: Exception) {
                if (apiKey != "DEMO_KEY") {
                    try {
                        val apod = api.getApod(apiKey = "DEMO_KEY", date = date)
                        saveApodToPreferences(apod)
                        apodCacheByDate[apod.date] = apod
                        return apod
                    } catch (_: Exception) {}
                }
                lastWasFallback = true
                getCachedOrFeaturedApod()
            }
        }

        // Live today fallback attempts
        try {
            val apod = api.getApod(apiKey = apiKey, date = null)
            saveApodToPreferences(apod)
            apodCacheByDate[apod.date] = apod
            return apod
        } catch (_: Exception) {}

        val yesterday = getPastDate(1)
        try {
            val apod = api.getApod(apiKey = apiKey, date = yesterday)
            saveApodToPreferences(apod)
            apodCacheByDate[apod.date] = apod
            return apod
        } catch (_: Exception) {}

        lastWasFallback = true
        return getCachedOrFeaturedApod()
    }
}
