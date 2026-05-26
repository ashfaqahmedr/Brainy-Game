package com.example.data

import kotlinx.coroutines.flow.Flow

class ProgressRepository(private val progressDao: ProgressDao) {
    val userProgress: Flow<UserProgress?> = progressDao.getProgress()

    suspend fun initializeProgress() {
        progressDao.insertProgress(UserProgress())
    }

    suspend fun updateProgress(progress: UserProgress) {
        progressDao.updateProgress(progress)
    }
}
