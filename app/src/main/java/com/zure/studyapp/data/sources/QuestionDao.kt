package com.zure.studyapp.data.sources

import androidx.room.*
import com.zure.studyapp.data.models.Category
import com.zure.studyapp.data.models.Question
import com.zure.studyapp.utils.RawQuestion
import kotlinx.coroutines.flow.Flow

@Dao
interface QuestionDao {
    @Query("SELECT * FROM questions")
    fun getAll(): Flow<List<Question>>

    @Query("SELECT * FROM questions WHERE id = :id")
    suspend fun getById(id: Int): Question?

    @Query("SELECT * FROM questions WHERE id = :id")
    fun getByIdFlow(id: Int): Flow<Question?>

    @Query("SELECT * FROM questions WHERE categoryId = :categoryId")
    fun getByCategory(categoryId: Int): Flow<List<Question>>

    @Query("SELECT * FROM questions WHERE nextReviewDate <= :currentTime")
    fun getTodayReviews(currentTime: Long): Flow<List<Question>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(question: Question): Long

    @Update
    suspend fun update(question: Question)

    @Delete
    suspend fun delete(question: Question)

    @Query("DELETE FROM questions WHERE id = :id")
    suspend fun deleteById(id: Int)

    @Query("SELECT COUNT(*) FROM questions")
    fun getTotalCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM questions WHERE easinessFactor >= 3.5 OR interval > 30")
    fun getMasteredCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM questions WHERE nextReviewDate <= :currentTime")
    fun getTodayTaskCount(currentTime: Long): Flow<Int>

    @Query("""
        SELECT COUNT(*) FROM questions 
        WHERE nextReviewDate <= :currentTime 
        AND nextReviewDate > 0
    """)
    fun getTodayCompletedCount(currentTime: Long): Flow<Int>

    @Transaction
    suspend fun insertQuestionsWithCategories(
        questions: List<Question>,
        categoryDao: CategoryDao,
        rawQuestions: List<RawQuestion>
    ) {
        rawQuestions.forEachIndexed { index, raw ->
            // 1. 处理分类：如果不存在则插入
            val categoryId = categoryDao.getByName(raw.categoryName)?.id?.toLong()
                ?: categoryDao.insert(Category(id = 0, name = raw.categoryName))

            // 2. 插入题目
            insert(questions[index].copy(categoryId = categoryId.toInt()))
        }
    }
}
