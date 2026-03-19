package com.zure.studyapp.domain.usecases

import com.zure.studyapp.domain.entities.QuestionEntity
import com.zure.studyapp.domain.repositories.QuestionRepository
import java.util.Calendar
import javax.inject.Inject
import kotlin.random.Random

class UpdateReviewStatusUseCase @Inject constructor(
    private val questionRepository: QuestionRepository
) {
    suspend operator fun invoke(questionId: Int, quality: Int): Result<QuestionEntity> {
        val question = questionRepository.getQuestionById(questionId)
            ?: return Result.failure(Exception("题目不存在"))

        val updatedQuestion = calculateSpacedRepetition(question, quality)
        questionRepository.updateQuestion(updatedQuestion)

        return Result.success(updatedQuestion)
    }

    private fun calculateSpacedRepetition(question: QuestionEntity, quality: Int): QuestionEntity {
        var easinessFactor = question.easinessFactor
        var interval = question.interval
        val nextReviewDate: Long

        // 1. 处理“复习失败”(FORGOT) 逻辑：引入“重学”短间隔
        if (quality < 3) {
            // 遗忘时重置间隔，但不在此刻严厉惩罚 EF
            interval = 0 // 标记为 0，代表需要“立即重学”或设置极短间隔

            // 此时 nextReviewDate 设为当前时间，或者 10 分钟后（这里取当前，让它留在今日复习堆中）
            // 在实际 UI 逻辑中，你可以判断 interval == 0 则不从当前 session 移除该卡片
            nextReviewDate = System.currentTimeMillis()

            return question.copy(
                interval = interval,
                nextReviewDate = nextReviewDate
                // 不更新 EF，给用户一次“白给”的机会
            )
        }

        // 2. 处理“复习成功” (VAGUE / MASTERED) 逻辑
        // 更新 EF
        easinessFactor += (0.1f - (5 - quality) * (0.08f + (5 - quality) * 0.02f))
        easinessFactor = easinessFactor.coerceAtLeast(1.3f)

        // 计算基础间隔 (Interval)
        interval = when {
            interval == 0 -> 1 // 从重学状态恢复
            interval == 1 -> 6
            else -> (interval * easinessFactor).toInt()
        }

        // 3. 引入随机扰动 (Fuzzing)：扰动范围为间隔的 +/- 5%
        val fuzzedInterval = applyFuzzing(interval)

        // 4. 规范化时间到凌晨
        nextReviewDate = calculateNextReviewTimestamp(fuzzedInterval)

        return question.copy(
            easinessFactor = easinessFactor,
            interval = interval, // 数据库存原始 interval 以保证下次计算基数准确
            nextReviewDate = nextReviewDate
        )
    }

    /**
     * 随机扰动逻辑：防止题目“扎堆”
     */
    private fun applyFuzzing(interval: Int): Int {
        if (interval < 3) return interval // 极短间隔不扰动

        val fuzzRange = (interval * 0.05).coerceAtLeast(1.0) // 至少扰动 1 天
        val offset = Random.nextInt(-fuzzRange.toInt(), fuzzRange.toInt() + 1)

        return (interval + offset).coerceAtLeast(1)
    }

    /**
     * 规范化时间到凌晨
     */
    private fun calculateNextReviewTimestamp(days: Int): Long {
        val calendar = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, days)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return calendar.timeInMillis
    }
}