package com.zure.studyapp.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs

/**
 * 支持 3D 翻转动画的卡片组件
 * @param isFlipped 是否翻转到背面
 * @param onFlip 翻转状态改变时的回调
 * @param frontContent 正面内容
 * @param backContent 背面内容
 * @param modifier 修饰符
 * @param enabled 是否启用翻转
 * @param animationDuration 动画持续时间
 */
@Composable
fun FlipCard(
    isFlipped: Boolean,
    onFlip: (Boolean) -> Unit,
    frontContent: @Composable () -> Unit,
    backContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    animationDuration: Int = 600,
    elevation: Dp = 4.dp
) {
    // 1. 核心动画：控制整体旋转角度
    val rotationY by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = tween(
            durationMillis = animationDuration,
            easing = FastOutSlowInEasing
        ),
        label = "rotationY"
    )

    val density = LocalDensity.current
    val cardElevationPx = with(density) { elevation.toPx() }

    Card(
        modifier = modifier
            .aspectRatio(1f)
            .then(
                if (enabled) {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null // 移除点击水波纹，避免干扰翻转视觉
                    ) {
                        onFlip(!isFlipped)
                    }
                } else {
                    Modifier
                }
            )
            .graphicsLayer {
                // 增加摄像机距离，强化 3D 透视效果
                cameraDistance = 12f * density.density
                this.rotationY = rotationY

//                // 根据旋转角度动态调整阴影，模拟光影变化
//                val absRotation = abs((rotationY % 360f + 360f) % 360f - 180f)
//                shadowElevation = cardElevationPx * (1f - absRotation / 180f)
            },
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            // 正面内容容器
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        // 修正点：当旋转超过 90 度时，立即隐藏正面，防止重叠
                        alpha = if (rotationY <= 90f) 1f else 0f
                        this.rotationY = 0f
                    }
                    .padding(16.dp)
            ) {
                frontContent()
            }

            // 背面内容容器
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        // 修正点：只有在超过 90 度时才显示背面
                        alpha = if (rotationY > 90f) 1f else 0f
                        // 修正点：必须设置旋转 180 度，否则背面文字是镜像反转的
                        this.rotationY = 180f
                    }
                    .padding(16.dp)
            ) {
                backContent()
            }
        }
    }
}

/**
 * 状态管理工具
 */
class FlipCardState(initialFlipped: Boolean) {
    var isFlipped by mutableStateOf(initialFlipped)
        private set

    fun flip() { isFlipped = !isFlipped }
    fun flipTo(flipped: Boolean) { isFlipped = flipped }
}

@Composable
fun rememberFlipCardState(initialFlipped: Boolean = false): FlipCardState {
    return remember { FlipCardState(initialFlipped) }
}