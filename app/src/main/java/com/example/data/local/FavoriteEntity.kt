package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "favorite_apods")
data class FavoriteEntity(
    @PrimaryKey val date: String,
    val title: String,
    val explanation: String,
    val url: String,
    val mediaType: String,
    val timestamp: Long = System.currentTimeMillis()
)
