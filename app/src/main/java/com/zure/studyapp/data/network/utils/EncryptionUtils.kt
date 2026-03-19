package com.zure.studyapp.data.network.utils

import android.util.Base64
import okhttp3.RequestBody
import okio.Buffer
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

object EncryptionUtils {
    private const val ALGORITHM = "DES"
    private const val TRANSFORMATION = "DES/CBC/PKCS5Padding"
    private const val SECRET_KEY = "a93#f16m"
    private const val IV_KEY = "4f*7a153"

    fun encrypt(data: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        val secretKeySpec = SecretKeySpec(SECRET_KEY.toByteArray(), ALGORITHM)
        val ivParameterSpec = IvParameterSpec(IV_KEY.toByteArray())
        
        cipher.init(Cipher.ENCRYPT_MODE, secretKeySpec, ivParameterSpec)
        val encrypted = cipher.doFinal(data.toByteArray())
        return Base64.encodeToString(encrypted, Base64.NO_WRAP)
    }

    fun decrypt(encryptedData: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        val secretKeySpec = SecretKeySpec(SECRET_KEY.toByteArray(), ALGORITHM)
        val ivParameterSpec = IvParameterSpec(IV_KEY.toByteArray())
        
        cipher.init(Cipher.DECRYPT_MODE, secretKeySpec, ivParameterSpec)
        val decoded = Base64.decode(encryptedData, Base64.NO_WRAP)
        val decrypted = cipher.doFinal(decoded)
        return String(decrypted)
    }
}

/**
 * 扩展 RequestBody，使其支持 string() 方法
 */
fun RequestBody.string(): String {
    val buffer = Buffer()
    this.writeTo(buffer)
    return buffer.readUtf8()
}
