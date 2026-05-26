package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_progress")
data class UserProgress(
    @PrimaryKey val id: Int = 1,
    val coins: Int = 0,
    val memoryLevel: Int = 1,
    val coloringLevel: Int = 1,
    val puzzleLevel: Int = 1,
    val bubbleLevel: Int = 1
)
