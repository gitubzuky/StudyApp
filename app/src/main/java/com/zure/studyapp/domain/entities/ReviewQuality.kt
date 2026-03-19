package com.zure.studyapp.domain.entities

/**
 * 复习质量评估枚举
 * * 放置在 Domain 层，因为它直接参与 SuperMemo 2 (SM-2) 算法的计算逻辑。
 * 该枚举定义了用户对知识点掌握程度的主观反馈。
 */
enum class ReviewQuality(val value: Int) {
    /** 完全忘记：无法想起任何内容 (对应 SM-2 评分 0-1) */
    FORGOT(0),

    /** 模糊：能想起一点，但不够准确或需要提示 (对应 SM-2 评分 2-3) */
    VAGUE(3),

    /** 完全掌握：能够流利且准确地回答 (对应 SM-2 评分 4-5) */
    MASTERED(5)
}