package com.zure.studyapp.domain.repositories

import com.zure.studyapp.domain.entities.LoginEntity

interface AuthRepository {
    suspend fun login(username: String, password: String): LoginEntity
}
