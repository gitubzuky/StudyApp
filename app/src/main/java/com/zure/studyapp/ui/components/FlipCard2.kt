package com.zure.studyapp.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import java.util.Date
import kotlin.math.abs
import kotlin.math.sin

/**
 * 支持手势滑动和 3D 翻转动画的卡片组件
 * 专为记忆类应用设计，支持 Markdown 内容承载
 *
 * @param isFlipped 外部状态：是否翻转到背面
 * @param onFlip 状态改变回调：通知外部更新 isFlipped 状态
 * @param frontContent 正面内容插槽
 * @param backContent 背面内容插槽
 * @param modifier 修饰符
 * @param enabled 是否启用交互（滑动和点击）
 * @param sensitivity 滑动灵敏度：数值越大翻转越容易（建议 0.5f - 1.0f）
 * @param animationDuration 自动动画持续时间（毫秒）
 * @param elevation 卡片阴影深度
 */
@Composable
fun FlipCard2(
    isFlipped: Boolean,
    onFlip: (Boolean) -> Unit,
    frontContent: @Composable () -> Unit,
    backContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    sensitivity: Float = 0.7f, // 默认灵敏度，0.5f 在 Android 设备上较为跟手
    animationDuration: Int = 500,
    elevation: Dp = 6.dp
) {
    val scope = rememberCoroutineScope()

    // 使用 Animatable 管理 0f 到 180f 的旋转角度。
    // 相比 animateFloatAsState，Animatable 支持 snapTo 即时中断动画，是手势跟随的基础。
    val rotation = remember { Animatable(if (isFlipped) 180f else 0f) }

    // 【逻辑 A：同步外部状态】
    // 当外部 viewmodel 改变 isFlipped 时（如点击了“重置”按钮），驱动卡片自动旋转
    LaunchedEffect(isFlipped) {
        // 仅当物理角度与逻辑状态不一致时触发动画，避免重复执行
        if (abs(rotation.value - if (isFlipped) 180f else 0f) > 0.1f) {
            rotation.animateTo(
                targetValue = if (isFlipped) 180f else 0f,
                animationSpec = tween(animationDuration, easing = FastOutSlowInEasing)
            )
        }
    }
    // 新增：用于记录触摸开始的时间戳
    var dragStartTime by remember { mutableLongStateOf(0L) }
    // 记录滑动方向
    var dragDirection by remember { mutableFloatStateOf(0f) }
    Card(
        modifier = modifier
            .graphicsLayer {
                // 【逻辑 B：3D 渲染核心】
                rotationY = rotation.value // 绕 Y 轴水平翻转
                cameraDistance = 12f * density // 设置相机距离以产生近大远小的透视感
                shape = RoundedCornerShape(12.dp)
                clip = false // 允许阴影在旋转时溢出边界，防止视觉切断
            }
            .then(
                // 【逻辑 C：点击支持】
                if (enabled) Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null // 移除水波纹，防止干扰 3D 视觉连续性
                ) {
                    onFlip(!isFlipped)
                } else Modifier
            )
            .pointerInput(enabled, isFlipped) {
                if (!enabled) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = {
                        dragDirection = 0f
                        // 记录开始滑动的时间
                        dragStartTime = System.currentTimeMillis()
                    },
                    onDragEnd = {
                        val duration = System.currentTimeMillis() - dragStartTime
                        val current = rotation.value

                        // 【新增逻辑：惯性/快速拂动判定】
                        // 如果滑动时间少于 500ms，视为快速翻转意图
                        val isFling = duration < 500

                        val target = if (isFling) {
                            // 快速滑动时，根据当前位置偏向哪边就直接去哪边
                            // 如果往右划 (dragDirection > 0)，通常是想翻到背面 (180f), 如果往左划 (dragDirection < 0)，通常是想翻到背面 (0f),
                            if (dragDirection * (if (current > 90f) -1f else 1f) > 0) 180f else 0f
                        } else {
                            // 原有的吸附判定逻辑（长距离慢速滑动）
                            if (isFlipped) {
                                if (current > 120f) 180f else 0f
                            } else {
                                if (current > 60f) 180f else 0f
                            }
                        }

                        scope.launch {
                            rotation.animateTo(
                                targetValue = target,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioLowBouncy,
                                    stiffness = if (isFling) Spring.StiffnessMedium else Spring.StiffnessLow
                                )
                            )
                            onFlip(target == 180f)
                        }
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()

                        dragDirection += dragAmount
                        // 【逻辑 E：手势方向修正】
                        // 当卡片旋转超过 90 度后，我们观察的是卡片的“物理背面”
                        // 此时在屏幕上向右划，对于背面视角其实是反向运动
                        // 故通过 directionFactor 动态修正手指移动与旋转角度的正负相关性
                        val directionFactor = if (rotation.value > 90f) -1f else 1f

                        // 计算增量：原始像素 * 灵敏度 * 方向修正
                        val delta = dragAmount * sensitivity * directionFactor
                        val newRotation = (rotation.value + delta).coerceIn(0f, 180f)

                        scope.launch {
                            rotation.snapTo(newRotation) // 拖拽时即时刷新，无动画延迟
                        }
                    }
                )
            },
        elevation = CardDefaults.cardElevation(defaultElevation = elevation)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithContent {
                    drawContent()
                    // 【逻辑 F：动态侧面阴影】
                    // 使用正弦函数：当旋转到 90 度时 sin(90)=1，阴影最深
                    // 模拟卡片侧立时因受光面减小而产生的暗部效果
                    val shadowAlpha =
                        abs(sin(Math.toRadians(rotation.value.toDouble()))).toFloat() * 0.15f
                    drawRect(color = Color.Black, alpha = shadowAlpha)
                }
        ) {
            // 【逻辑 G：分层内容显示】
            // 正面容器
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        // 跨越 90 度临界点后完全透明，防止背面内容透过
                        alpha = if (rotation.value <= 90f) 1f else 0f
                    }
                    .padding(6.dp),
                contentAlignment = Alignment.Center
            ) {
                frontContent()
            }

            // 背面容器
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        alpha = if (rotation.value > 90f) 1f else 0f
                        // 必须再次旋转 180 度，否则背面内容（如文字）是镜像倒过来的
                        rotationY = 180f
                    }
                    .padding(6.dp),
                contentAlignment = Alignment.Center
            ) {
                backContent()
            }
        }
    }
}

/**
 * 状态管理工具
 */
class FlipCardState2(initialFlipped: Boolean) {
    var isFlipped by mutableStateOf(initialFlipped)
        private set

    fun flip() { isFlipped = !isFlipped }
    fun flipTo(flipped: Boolean) { isFlipped = flipped }
}

@Composable
fun rememberFlipCardState2(initialFlipped: Boolean = false): FlipCardState {
    return remember { FlipCardState(initialFlipped) }
}