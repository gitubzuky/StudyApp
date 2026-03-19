package com.zure.studyapp.data.network.services

import com.zure.studyapp.data.models.ApiResponse
import com.zure.studyapp.data.models.LoginRequest
import com.zure.studyapp.data.models.LoginResponseData
import retrofit2.http.Body
import retrofit2.http.POST

interface ApiService {
    @POST("/api/evaluator/user/login")
    suspend fun login(@Body request: LoginRequest): ApiResponse<LoginResponseData>
}
