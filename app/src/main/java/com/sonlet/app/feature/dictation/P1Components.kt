package com.sonlet.app.feature.dictation

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.sonlet.app.R
import com.sonlet.app.dictation.core.DictationPhase
import com.sonlet.app.dictation.core.DictationStyle
import com.sonlet.app.dictation.core.DictationUiState
import com.sonlet.app.dictation.core.HOLD_PHASES
import com.sonlet.app.ui.theme.AmberColors
import com.sonlet.app.ui.theme.AmberSizes
import com.sonlet.app.ui.theme.AmberSpace
import com.sonlet.app.ui.theme.AmberType

/**
 * P1 交互组件(DESIGN.md「Amber Roundel」):
 * 主操作是琥珀圆盘,状态标记是圆盘(roundel),筛选是 32dp 胶囊,波形是镜像圆头柱。
 * 波形仅基于真实采样 RMS,不充当"正在说话"的唯一判定。
 */

/**
 * 语音主按钮的按住说话模式(FR-101):
 * - READY 按下 → 开始;RECORDING 松开 → 结束转写
 * - 按住期间上滑超过 [cancelDragDistance] → 取消(松开不再触发结束)
 * - 按下时启动未完成即松开 → Controller pendingFinish(CC-02)
 * - 快速点击由 <300ms 误触路径兜底
 *
 * 不变量:手势 key 不得依赖状态机阶段。按下会推动状态机进入 STARTING,
 * 若 key 含 phase 就会在按住的同一帧重启协程、丢掉在途手势(松手永远不到达)。
 * 是否挂载本手势由调用方按 [HOLD_PHASES] 决定。
 */
fun Modifier.voiceHoldGesture(
    cancelDragDistance: Float,
    onPressStart: () -> Unit,
    onPressRelease: () -> Unit,
    onPressCancel: () -> Unit,
): Modifier = pointerInput(cancelDragDistance) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        onPressStart()
        var cancelled = false
        val startY = down.position.y
        while (true) {
            val event = awaitPointerEvent()
            // 多指时只跟随发起手势的那根手指
            val change = event.changes.firstOrNull { it.id == down.id } ?: break
            if (!cancelled && (startY - change.position.y) > cancelDragDistance) {
                cancelled = true
                onPressCancel()
            }
            change.consume()
            if (!change.pressed) break
        }
        // 取消路径只回调一次 cancel:释放时不再重复通知
        if (!cancelled) {
            onPressRelease()
        }
    }
}

/**
 * 按住说话主按钮:70dp 琥珀圆盘 + 白色麦克风,下方一行全大写小标签。
 * 圆盘是 Amber Roundel 里唯一的主操作形态,不再用文字按钮。
 */
@Composable
fun HoldToTalkButton(
    state: DictationUiState,
    modifier: Modifier = Modifier,
    onPressStart: () -> Unit,
    onPressRelease: () -> Unit,
    onPressCancel: () -> Unit,
) {
    val density = LocalDensity.current
    val cancelDrag = with(density) { 80.dp.toPx() }
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = tween(120),
        label = "hold-press-scale",
    )
    // STARTING 也属于可交互态:按钮在该阶段仍挂载,松手必须能结束会话
    val interactive = state.phase in HOLD_PHASES
    val label = when {
        state.phase == DictationPhase.READY -> stringResource(R.string.btn_hold_to_talk)
        state.phase == DictationPhase.RECORDING -> stringResource(R.string.btn_release_to_transcribe)
        state.phase == DictationPhase.STARTING -> stringResource(R.string.btn_state_starting)
        state.phase == DictationPhase.TRANSCRIBING -> stringResource(R.string.btn_state_transcribing)
        state.phase == DictationPhase.CANCELLING -> stringResource(R.string.btn_state_stopping)
        else -> stringResource(R.string.btn_state_preparing)
    }
    val a11y = stringResource(
        if (state.phase == DictationPhase.RECORDING) {
            R.string.a11y_voice_button_finish
        } else {
            R.string.a11y_voice_button_start
        },
    )
    val startAction = stringResource(R.string.a11y_voice_button_start)
    val finishAction = stringResource(R.string.a11y_voice_button_finish)
    // 未可交互时是"空圆环"(1dp keyline),不是灰色实心块——样式里没有禁用灰
    val discColor: Color = if (interactive) AmberColors.Amber else AmberColors.Stage
    val ringColor: Color = if (interactive) AmberColors.Amber else AmberColors.Keyline
    val glyphColor: Color = if (interactive) AmberColors.OnAmber else AmberColors.Meta

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AmberSpace.l),
    ) {
        Box(
            modifier = Modifier
                .size(AmberSizes.disc)
                .scale(scale)
                .clip(CircleShape)
                .background(discColor)
                .border(AmberSizes.hairline, ringColor, CircleShape)
                .testTag(HOLD_TO_TALK_TEST_TAG)
                // 外接键盘/键盘导航:无法"按住",改成空格或回车切换(READY 开始,RECORDING 结束)。
                .focusable(enabled = interactive)
                .onKeyEvent { event ->
                    if (!interactive || event.type != KeyEventType.KeyDown) return@onKeyEvent false
                    if (event.key != Key.Spacebar && event.key != Key.Enter) return@onKeyEvent false
                    when (state.phase) {
                        DictationPhase.READY -> {
                            pressed = true
                            onPressStart()
                            true
                        }
                        DictationPhase.RECORDING -> {
                            pressed = false
                            onPressRelease()
                            true
                        }
                        else -> false
                    }
                }
                .then(
                    if (interactive) {
                        Modifier.voiceHoldGesture(
                            cancelDragDistance = cancelDrag,
                            onPressStart = {
                                pressed = true
                                onPressStart()
                            },
                            onPressRelease = {
                                pressed = false
                                onPressRelease()
                            },
                            onPressCancel = {
                                pressed = false
                                onPressCancel()
                            },
                        )
                    } else {
                        Modifier
                    },
                )
                .semantics {
                    contentDescription = a11y
                    if (interactive) {
                        // TalkBack/外接键盘无法"按住":提供一个等效的单次动作
                        customActions = listOf(
                            CustomAccessibilityAction(
                                if (state.phase == DictationPhase.READY) startAction else finishAction,
                            ) {
                                if (state.phase == DictationPhase.READY) onPressStart() else onPressRelease()
                                true
                            },
                        )
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = SonletIcons.Mic,
                contentDescription = null,
                tint = glyphColor,
                modifier = Modifier.size(28.dp),
            )
        }
        Text(
            text = label,
            style = AmberType.capsCaption,
            color = if (interactive) AmberColors.Grey else AmberColors.Meta,
        )
    }
}

/**
 * 录音波形:以中线镜像的圆头柱。
 * 已记录的柱是琥珀,静音/未开始的柱是 keyline —— 样式里的图表语言,不用直角柱。
 */
@Composable
fun RecordingSurface(
    volumeLevel: Float,
    recording: Boolean,
    modifier: Modifier = Modifier,
) {
    val history = remember { mutableStateOf(FloatArray(WAVE_BARS)) }
    // 组合期不得写 state(会触发额外重组,同一帧还可能被重复推进);
    // 波形推进放到组合之后,按 volumeLevel 变化逐帧滚动
    LaunchedEffect(volumeLevel, recording) {
        val current = history.value
        if (recording) {
            val next = current.copyOf()
            System.arraycopy(next, 1, next, 0, WAVE_BARS - 1)
            next[WAVE_BARS - 1] = volumeLevel
            history.value = next
        } else if (current.any { it > 0.01f }) {
            history.value = FloatArray(WAVE_BARS)
        }
    }
    Canvas(modifier = modifier.fillMaxWidth().height(AmberSizes.barMax * 2)) {
        val barWidth = AmberSizes.barWidth.toPx()
        val gap = AmberSizes.barGap.toPx()
        val step = barWidth + gap
        val total = WAVE_BARS * step - gap
        val startX = (size.width - total) / 2f
        val centerY = size.height / 2f
        val maxHalf = AmberSizes.barMax.toPx()
        history.value.forEachIndexed { index, level ->
            val v = level.coerceIn(0f, 1f)
            // 静止时留一条细线,读得出"正在听",也不假装有声音
            val half = (v * maxHalf).coerceAtLeast(1.5.dp.toPx())
            val color = if (v > 0.01f) AmberColors.Amber else AmberColors.Keyline
            val x = startX + index * step
            val radius = CornerRadius(barWidth / 2f, barWidth / 2f)
            drawRoundRect(
                color = color,
                topLeft = Offset(x, centerY - half),
                size = Size(barWidth, half),
                cornerRadius = radius,
            )
            drawRoundRect(
                color = color,
                topLeft = Offset(x, centerY),
                size = Size(barWidth, half),
                cornerRadius = radius,
            )
        }
    }
}

/** 风格选择(P1 FR-104):仅 READY 展示;规则处理,非语义润色 */
@Composable
fun StyleSelector(
    selected: DictationStyle,
    onSelect: (DictationStyle) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(AmberSpace.l),
    ) {
        SectionHead(text = stringResource(R.string.style_section_label))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(AmberSpace.m),
        ) {
            StyleCapsule(DictationStyle.VERBATIM, selected, onSelect)
            StyleCapsule(DictationStyle.NATURAL, selected, onSelect)
            StyleCapsule(DictationStyle.CONCISE, selected, onSelect)
            StyleCapsule(DictationStyle.NOTES, selected, onSelect)
        }
    }
}

/** 区块标题:Heavy 14 全大写白;可选右侧琥珀色全大写链接 */
@Composable
fun SectionHead(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        style = AmberType.sectionHead,
        color = AmberColors.Text,
        modifier = modifier,
    )
}

/**
 * 筛选胶囊:32dp 高,选中是琥珀实心 + 白字,未选中是 1dp keyline 描边 + 白字。
 * 这是样式里唯一的"选中"表达,不再用带勾选的深色分段控件。
 */
@Composable
fun AmberCapsule(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg = if (selected) AmberColors.Amber else Color.Transparent
    val border = if (selected) AmberColors.Amber else AmberColors.Keyline
    Box(
        modifier = modifier
            .height(AmberSizes.capsuleHeight)
            .clip(CircleShape)
            .background(bg)
            .border(AmberSizes.hairline, border, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = AmberSizes.capsulePadding),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = AmberType.capsuleLabel,
            color = AmberColors.Text,
        )
    }
}

@Composable
private fun StyleCapsule(
    style: DictationStyle,
    selected: DictationStyle,
    onSelect: (DictationStyle) -> Unit,
) {
    AmberCapsule(
        text = when (style) {
            DictationStyle.VERBATIM -> stringResource(R.string.style_verbatim)
            DictationStyle.NATURAL -> stringResource(R.string.style_natural)
            DictationStyle.CONCISE -> stringResource(R.string.style_concise)
            DictationStyle.NOTES -> stringResource(R.string.style_notes)
        },
        selected = selected == style,
        onClick = { onSelect(style) },
    )
}

private const val WAVE_BARS = 29

/** 按住按钮的测试标记:UI 测试据此断言"节点在 STARTING 阶段未被移出组合" */
internal const val HOLD_TO_TALK_TEST_TAG = "hold-to-talk-button"
