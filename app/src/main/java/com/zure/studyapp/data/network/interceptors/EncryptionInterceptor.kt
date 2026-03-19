package com.zure.studyapp.data.network.interceptors

import com.zure.studyapp.data.network.utils.EncryptionUtils
import com.zure.studyapp.data.network.utils.string
import okhttp3.FormBody
import okhttp3.HttpUrl
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.json.JSONObject

class EncryptionInterceptor : Interceptor {
    private val appKey = "jyyh"
    private val secret = "sdf#12^%$418s)5"

    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()
        val requestBuilder = originalRequest.newBuilder()

        // 添加公共头信息
        requestBuilder.addHeader("appkey", appKey)
        requestBuilder.addHeader("secret", secret)

        // 处理POST请求，加密参数
        if (originalRequest.method == "POST") {
            val encryptedRequest = handlePostRequest(originalRequest, requestBuilder)
            return chain.proceed(encryptedRequest)
        }

        return chain.proceed(requestBuilder.build())
    }

    private fun handlePostRequest(originalRequest: Request, requestBuilder: Request.Builder): Request {
        val originalBody = originalRequest.body
        var params = JSONObject()

        // 解析原始请求体
        if (originalBody is FormBody) {
            for (i in 0 until originalBody.size) {
                params.put(originalBody.name(i), originalBody.value(i))
            }
        } else {
            // 处理JSON请求体
            val bodyString = originalBody?.string() ?: ""
            if (bodyString.isNotEmpty()) {
                // params = JSONObject(bodyString)
                // 建议改为（防止 bodyString 不是合法 JSON 时崩溃）
                try {
                    params = JSONObject(bodyString)
                } catch (e: Exception) {
                    // 如果解析失败，params 保持为空的 JSONObject()
                }
            }
        }

        // 加密参数
        val encryptedParams = EncryptionUtils.encrypt(params.toString())

        // 创建新的请求体
        val mediaType = "application/json; charset=utf-8".toMediaType()
        val newBody = JSONObject().apply {
            put("data", encryptedParams)
        }.toString().toRequestBody(mediaType)

        return requestBuilder
            .method(originalRequest.method, newBody)
            .build()
    }
}
