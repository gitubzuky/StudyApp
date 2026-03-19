package com.zure.studyapp.utils

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.documentfile.provider.DocumentFile

object BackupConstants {
    const val BACKUP_MIME_TYPE = "application/x-sqlite3"
    const val BACKUP_FILE_EXTENSION = ".db"
}

/**
 * 修复后的工具类，仅保留权限管理和校验逻辑
 */
object BackupHelperUtils {

    /**
     * 释放持久化 URI 权限（通常在不需要访问文件时调用）
     */
    fun releaseUriPermissions(context: Context, uri: Uri) {
        try {
            context.contentResolver.releasePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * 校验文档文件是否可访问
     */
    fun isDocumentFileAccessible(context: Context, uri: Uri): Boolean {
        return try {
            val documentFile = DocumentFile.fromSingleUri(context, uri)
            documentFile?.exists() == true && documentFile.canRead()
        } catch (e: Exception) {
            false
        }
    }
}