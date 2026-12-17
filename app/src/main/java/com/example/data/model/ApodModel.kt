package com.example.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class ApodModel(
    val title: String,
    val explanation: String,
    val date: String,
    val url: String,
    val hdurl: String? = null,
    @Json(name = "media_type") val mediaType: String,
    val copyright: String? = null
)

@JsonClass(generateAdapter = true)
data class ScienceApodItem(
    val date: String,
    val title: String,
    val explanation: String? = null,
    @Json(name = "media_type") val mediaType: String? = null,
    val hdurl: String? = null,
    val url: String? = null,
    val copyright: String? = null,
    val credit: String? = null
) {
    fun toApodModel(): ApodModel {
        val cleanExplanation = explanation
            ?.replace(Regex("<[^>]*>"), "")
            ?.replace("&quot;", "\"")
            ?.replace("&#039;", "'")
            ?.replace("&amp;", "&")
            ?.replace("Explanation:", "")
            ?.trim()
            ?: ""

        val cleanCopyright = (copyright ?: credit)
            ?.replace(Regex("<[^>]*>"), "")
            ?.trim()

        val imageUrl = hdurl ?: url ?: ""

        return ApodModel(
            title = title,
            explanation = cleanExplanation,
            date = date,
            url = imageUrl,
            hdurl = hdurl ?: imageUrl,
            mediaType = mediaType ?: "image",
            copyright = cleanCopyright
        )
    }
}
