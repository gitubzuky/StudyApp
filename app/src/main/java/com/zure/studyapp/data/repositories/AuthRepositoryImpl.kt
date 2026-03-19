package com.zure.studyapp.data.repositories

import com.zure.studyapp.data.mappers.LoginMapper
import com.zure.studyapp.data.models.LoginRequest
import com.zure.studyapp.data.network.services.ApiService
import com.zure.studyapp.domain.entities.LoginEntity
import com.zure.studyapp.domain.repositories.AuthRepository
import javax.inject.Inject

class AuthRepositoryImpl @Inject constructor(
    private val apiService: ApiService
) : AuthRepository {
    override suspend fun login(username: String, password: String): LoginEntity {
        val request = LoginRequest(username, password)
        val response = apiService.login(request)
        
        if (response.code != 200) {
            throw Exception(response.msg)
        }
        
        val responseData = response.data ?: throw Exception("登录失败：返回数据为空")
        return LoginMapper.mapToEntity(responseData)
    }
}
