package com.zure.studyapp.utils

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import android.util.Log
import androidx.room.Room
import com.zure.studyapp.data.sources.StudyAppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class BackupManager private constructor(
    private val context: Context
) {
    companion object {
        private const val TAG = "BackupManager"
        private const val DATABASE_NAME = "study_app_database"
        private const val BACKUP_PREFIX = "studyapp_backup_"
        private const val DATABASE_VERSION = 1
        
        @Volatile
        private var instance: BackupManager? = null
        
        fun getInstance(context: Context): BackupManager {
            return instance ?: synchronized(this) {
                instance ?: BackupManager(context.applicationContext).also {
                    instance = it
                }
            }
        }
    }
    
    private val databasePath: String
        get() = context.getDatabasePath(DATABASE_NAME).absolutePath
    
    suspend fun backupDatabase(backupUri: Uri): Result<String> = withContext(Dispatchers.IO) {
        try {
            context.contentResolver.openOutputStream(backupUri)?.use { outputStream ->
                val dbFile = context.getDatabasePath(DATABASE_NAME)
                if (!dbFile.exists()) {
                    return@withContext Result.failure(Exception("数据库文件不存在"))
                }
                
                FileInputStream(dbFile).use { inputStream ->
                    inputStream.copyTo(outputStream)
                }
            }
            
            Log.d(TAG, "备份成功：${backupUri.path}")
            Result.success("备份成功")
        } catch (e: Exception) {
            Log.e(TAG, "备份失败", e)
            Result.failure(Exception("备份失败：${e.message}"))
        }
    }
    
    suspend fun restoreDatabase(backupUri: Uri): Result<String> = withContext(Dispatchers.IO) {
        try {
            val tempDbFile = File(context.cacheDir, "temp_restore_db")
            
            context.contentResolver.openInputStream(backupUri)?.use { inputStream ->
                FileOutputStream(tempDbFile).use { outputStream ->
                    inputStream.copyTo(outputStream)
                }
            }
            
            if (!validateDatabase(tempDbFile)) {
                tempDbFile.delete()
                return@withContext Result.failure(Exception("数据库校验失败，文件可能已损坏或版本不匹配"))
            }
            
            closeDatabaseConnections()
            
            val dbFile = context.getDatabasePath(DATABASE_NAME)
            val backupFile = File(dbFile.absolutePath + ".backup")
            
            if (dbFile.exists()) {
                dbFile.copyTo(backupFile, overwrite = true)
            }
            
            tempDbFile.copyTo(dbFile, overwrite = true)
            tempDbFile.delete()
            
            clearDatabaseCache()
            
            Log.d(TAG, "恢复成功")
            Result.success("恢复成功")
        } catch (e: Exception) {
            Log.e(TAG, "恢复失败", e)
            try {
                val dbFile = context.getDatabasePath(DATABASE_NAME)
                val backupFile = File(dbFile.absolutePath + ".backup")
                if (backupFile.exists()) {
                    backupFile.copyTo(dbFile, overwrite = true)
                    backupFile.delete()
                }
            } catch (rollbackEx: Exception) {
                Log.e(TAG, "回滚失败", rollbackEx)
            }
            Result.failure(Exception("恢复失败：${e.message}"))
        }
    }
    
    private fun validateDatabase(dbFile: File): Boolean {
        return try {
            val sqliteDb = SQLiteDatabase.openDatabase(
                dbFile.absolutePath,
                null,
                SQLiteDatabase.OPEN_READONLY
            )
            
            val version = sqliteDb.version
            if (version != DATABASE_VERSION) {
                Log.e(TAG, "数据库版本不匹配：期望=$DATABASE_VERSION, 实际=$version")
                sqliteDb.close()
                return false
            }
            
            val requiredTables = listOf("categories", "questions", "androidx_room_table_info")
            val cursor = sqliteDb.rawQuery(
                "SELECT name FROM sqlite_master WHERE type='table'",
                null
            )
            
            val existingTables = mutableListOf<String>()
            while (cursor.moveToNext()) {
                val tableName = cursor.getString(0)
                existingTables.add(tableName)
            }
            cursor.close()
            
            val hasAllTables = requiredTables.all { table ->
                existingTables.any { existing -> existing == table }
            }
            
            if (!hasAllTables) {
                Log.e(TAG, "数据库表结构不完整")
                sqliteDb.close()
                return false
            }
            
            val categoryCursor = sqliteDb.rawQuery(
                "PRAGMA table_info(categories)",
                null
            )
            val categoryColumns = mutableListOf<String>()
            while (categoryCursor.moveToNext()) {
                categoryColumns.add(categoryCursor.getString(1))
            }
            categoryCursor.close()
            
            val requiredCategoryColumns = listOf("id", "name")
            if (!requiredCategoryColumns.all { it in categoryColumns }) {
                Log.e(TAG, "categories 表结构不匹配")
                sqliteDb.close()
                return false
            }
            
            val questionCursor = sqliteDb.rawQuery(
                "PRAGMA table_info(questions)",
                null
            )
            val questionColumns = mutableListOf<String>()
            while (questionCursor.moveToNext()) {
                questionColumns.add(questionCursor.getString(1))
            }
            questionCursor.close()
            
            val requiredQuestionColumns = listOf("id", "title", "contentMd", "categoryId", 
                "easinessFactor", "nextReviewDate", "interval")
            if (!requiredQuestionColumns.all { it in questionColumns }) {
                Log.e(TAG, "questions 表结构不匹配")
                sqliteDb.close()
                return false
            }
            
            sqliteDb.close()
            true
        } catch (e: Exception) {
            Log.e(TAG, "数据库校验异常", e)
            false
        }
    }
    
    private fun closeDatabaseConnections() {
        try {
            val field = StudyAppDatabase::class.java.getDeclaredField("instance")
            field.isAccessible = true
            val dbInstance = field.get(null) as? StudyAppDatabase
            dbInstance?.close()
            field.isAccessible = false
        } catch (e: Exception) {
            Log.w(TAG, "关闭数据库连接失败", e)
        }
    }
    
    private fun clearDatabaseCache() {
        try {
            val cacheDir = File(context.cacheDir, "room")
            if (cacheDir.exists()) {
                cacheDir.deleteRecursively()
            }
            
            val codeCacheDir = File(context.codeCacheDir, "room")
            if (codeCacheDir.exists()) {
                codeCacheDir.deleteRecursively()
            }
        } catch (e: Exception) {
            Log.w(TAG, "清除缓存失败", e)
        }
    }
    
    fun generateBackupFileName(): String {
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        return "${BACKUP_PREFIX}${timestamp}.db"
    }
}
