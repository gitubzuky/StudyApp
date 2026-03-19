package com.zure.studyapp.domain.usecases

import com.zure.studyapp.domain.entities.LoginEntity
import com.zure.studyapp.domain.repositories.AuthRepository
import javax.inject.Inject

class LoginUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(username: String, password: String): LoginEntity {
        return authRepository.login(username, password)
    }
}
