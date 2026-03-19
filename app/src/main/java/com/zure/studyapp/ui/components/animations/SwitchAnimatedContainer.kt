package com.zure.studyapp.ui.components.animations

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * 卡片切换动画容器
 * 封装了水平推移、纵向揭开和深度堆栈三种经过调优的动效
 */
@Composable
fun <T> SwitchAnimatedContainer(
    targetState: T, // 使用泛型可以监听更多样的目标状态
    direction: AnimationDirection,
    animationType: SwitchAnimationType,
    modifier: Modifier = Modifier,
    content: @Composable (T) -> Unit
) {
    AnimatedContent(
        targetState = targetState,
        transitionSpec = {
            SwitchAnimationSpecs.getTransition(animationType, direction)
                // 允许内容在切换过程中超出容器边界（对缩放/位移动效很重要）
                .using(SizeTransform(clip = false))
        },
        modifier = modifier,
        label = "SwitchAnimatedContainer"
    ) { targetData ->
        // 关键：必须使用这里的 targetData，确保动画中的“旧层”持有旧数据，“新层”持有新数据
        content(targetData)
    }
}

/**
 * 定义通用的物理方向
 */
enum class AnimationDirection {
    Forward, // 向前（如：下一题，对应右入左出）
    Backward // 向后（如：上一题，对应左入右出）
}

/**
 * 动画类型定义 - 属于 UI 表现层
 */
enum class SwitchAnimationType {
    None, Slide, Reveal, DepthStack
}

/**
 * 动画规格工厂 - 封装精确的缓动参数
 */
object SwitchAnimationSpecs {
    fun getTransition(type: SwitchAnimationType, direction: AnimationDirection): ContentTransform {
        // 直接根据传入的枚举值判断方向，不再依赖索引大小比较
        val isForward = direction == AnimationDirection.Forward
        val transform = when (type) {
            SwitchAnimationType.Slide -> {
                val slideIn = slideInHorizontally(animationSpec = tween(400)) { if (isForward) it else -it }
                val slideOut = slideOutHorizontally(animationSpec = tween(400)) { if (isForward) -it else it }
                (slideIn + fadeIn()).togetherWith(slideOut + fadeOut())
            }
            SwitchAnimationType.Reveal -> {
                val enterEasing = CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f)
                val slideIn = slideInVertically(animationSpec = tween(500, easing = enterEasing)) { if (isForward) it / 2 else -it / 2 }
                val slideOut = slideOutVertically(animationSpec = tween(400)) { if (isForward) -it / 2 else it / 2 }
                (slideIn + fadeIn()).togetherWith(slideOut + fadeOut())
            }
            SwitchAnimationType.DepthStack -> {
                // 进场：从小到大缩放
                // 出场：从大到更大缩放（产生被推开的效果）
                (scaleIn(initialScale = 0.85f, animationSpec = tween(450)) + fadeIn())
                    .togetherWith(scaleOut(targetScale = 1.15f, animationSpec = tween(450)) + fadeOut())
            }
            else -> fadeIn() togetherWith fadeOut()
        }

        // 核心优化：确保新进入的内容（target）在层级上方
        return transform.apply {
            // targetContentZIndex 设为 1f（默认 0f），确保新卡片盖在旧卡片上
            // 解决 DepthStack 动画中旧卡片淡出时遮挡新卡片缩放的问题
            targetContentZIndex = 1f
        }
    }
}