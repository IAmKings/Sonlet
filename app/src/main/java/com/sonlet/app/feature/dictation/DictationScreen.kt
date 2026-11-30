package com.sonlet.app.feature.dictation

import android.Manifest
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sonlet.app.R
import com.sonlet.app.audio.capture.AudioInterruptionObserver
import com.sonlet.app.dictation.core.DictationErrorCode
import com.sonlet.app.dictation.core.DictationPhase
import com.sonlet.app.dictation.core.HOLD_PHASES
import com.sonlet.app.dictation.core.canRetrySession
import com.sonlet.app.dictation.core.isModelError
import com.sonlet.app.dictation.core.holdButtonVisible
import com.sonlet.app.dictation.core.DictationStyle
import com.sonlet.app.dictation.core.DictationUiState
import com.sonlet.app.feature.settings.ModelSettingsDialog
import java.util.Locale

/**
 * P0 主页面 DictationEditorScreen(PRD §5.1、DESIGN.md §5)。
 * 从上到下:页头 → 可伸缩编辑器 → 状态与语音操作区;所有阶段编辑器可编辑(AC-P0-021)。
 */
@Composable
fun DictationScreen(viewModel: DictationViewModel, onCheckUpdate: () -> Unit = {}) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showModelSettings by remember { mutableStateOf(false) }
    var storageDialogVisible by remember { mutableStateOf(false) }
    val modelInspection = viewModel.modelSettings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val permission = rememberMicPermissionState()
    val resources by rememberUpdatedState(LocalResources.current)
    val original by viewModel.latestOriginal.collectAsStateWithLifecycle()
    val installState by viewModel.modelInstall.collectAsStateWithLifecycle()
    var showOriginal by remember { mutableStateOf(false) }

    // 编辑器状态:组合内即时渲染,真值同步到 VM 供交付使用(CC-04)。
    // 刻意不用 rememberSaveable:听写正文属敏感内容,不得进入 saved state(Bundle/系统快照)。
    // 转屏/深色切换靠 VM 存活保留草稿;进程被杀即丢弃,这是隐私取舍而非缺陷。
    var editorValue by remember(viewModel) { mutableStateOf(viewModel.editorValue) }
    LaunchedEffect(viewModel) {
        viewModel.onEditorChanged = { editorValue = it }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.toastFlow.collect { toast ->
            val message = when (toast) {
                is DictationViewModel.Toast.Res -> resources.getString(toast.id)
            }
            snackbarHostState.showSnackbar(message)
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        permission.startAfterGrant = false
        viewModel.onAppBackgrounded()
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        permission.refresh()
        if (permission.granted && state.errorCode.isMicPermissionError()) {
            viewModel.dismissError()
        }
    }

    // AC-P0-015:输入设备被移除(蓝牙断连/拔线)时主动终止会话,
    // 而不是等读取失败兜底(那是 AUDIO_READ_FAILED,语义不同)
    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }
    DisposableEffect(viewModel, audioManager) {
        if (audioManager == null) {
            onDispose { }
        } else {
            val observer = AudioInterruptionObserver(audioManager) {
                viewModel.onAudioRouteInterrupted()
            }
            observer.register()
            onDispose { observer.unregister() }
        }
    }

    // 共享目录要靠系统选择器拿持久授权;拿到后记下选择并重试下载
    val pickModelDirectory = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                )
            }
            viewModel.chooseSharedStorage(uri.toString())
        }
    }

    val requestPermission =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            val showRationale = (context as? android.app.Activity)
                ?.shouldShowRequestPermissionRationale(Manifest.permission.RECORD_AUDIO) ?: true
            if (permission.onPermissionResult(granted, showRationale)) {
                viewModel.startDictation()
            }
        }

    val requestStart: (Boolean) -> Unit = { startAfterGrant ->
        if (permission.granted) {
            viewModel.startDictation()
        } else {
            permission.startAfterGrant = startAfterGrant
            requestPermission.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    // P1:交互模式与风格(DESIGN.md P1 边界:经验证的能力才展示入口)
    // 模式是纯 UI 偏好,rememberSaveable 足够;风格是交付参数,真值只在 VM(避免副本失同步)
    var holdMode by rememberSaveable { mutableStateOf(false) }
    val style by viewModel.styleFlow.collectAsStateWithLifecycle()

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val compact = maxWidth < 600.dp
        val horizontalPadding = if (compact) 16.dp else 24.dp
        val contentMaxWidth = if (compact) null else 720.dp

        val contentModifier = if (contentMaxWidth != null) {
            Modifier.widthIn(max = contentMaxWidth).fillMaxWidth()
        } else {
            Modifier.fillMaxWidth()
        }

        // 200% 字体下固定区块会撑破一屏,整页可滚动;导航栏内边距放在滚动容器外,
        // 否则内容滚到底部时会盖住手势条
        val scrollState = rememberScrollState()
        // 编辑面按"一屏减去固定区块"给高度:固定区块(页头/风格/控制面/模式行)在默认字号下
        // 约 470dp,超出部分由滚动兜底,不再用 weight(滚动容器的测量高度是无限的)
        // 横屏只有 ~356dp 高,固定下限 200dp 会把控制面整个顶出屏幕,短屏时收到 96dp
        val editorMinHeight = if (maxHeight < 600.dp) 96.dp else 200.dp
        val editorHeight = (maxHeight - 470.dp).coerceAtLeast(editorMinHeight)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(scrollState)
                .padding(horizontal = horizontalPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(modifier = contentModifier) {
                Header(
                    onCheckUpdate = onCheckUpdate,
                    onOpenSettings = { showModelSettings = true },
                )
                Editor(
                    value = editorValue,
                    onValueChange = {
                        editorValue = it
                        viewModel.updateEditor(it)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(editorHeight),
                )
                if (permission.deniedOnce && !permission.granted) {
                    Spacer(Modifier.height(4.dp))
                    PermissionRationaleSurface(
                        state = permission,
                        onRequest = {
                            requestPermission.launch(Manifest.permission.RECORD_AUDIO)
                        },
                        onOpenSettings = { openAppSettings(context) },
                        onKeepEditing = { permission.dismissRationale() },
                    )
                }
                if (state.phase == DictationPhase.READY) {
                    StyleSelector(
                        selected = style,
                        onSelect = viewModel::setStyle,
                    )
                    if (original != null) {
                        TextButton(onClick = { showOriginal = true }) {
                            Text(stringResource(R.string.btn_view_original))
                        }
                    }
                }
                ControlPanel(
                    state = state,
                    holdMode = holdMode,
                    limitMs = viewModel.captureOptions.maxDurationMs,
                    onHoldModeChange = { holdMode = it },
                    modifier = Modifier.fillMaxWidth(),
                    onStart = { requestStart(true) },
                    onHoldStart = { requestStart(false) },
                    onFinish = viewModel::finishDictation,
                    onCancel = viewModel::cancelDictation,
                    onRetryModel = viewModel::retryModel,
                    onDismissError = viewModel::dismissError,
                    onOpenSettings = { openAppSettings(context) },
                    installState = installState,
                    onInstallModel = viewModel::installModel,
                    onInstallModelMetered = { viewModel.installModel(allowMeteredNetwork = true) },
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .imePadding(),
        ) { data ->
            Snackbar(
                snackbarData = data,
                containerColor = MaterialTheme.colorScheme.inverseSurface,
                contentColor = MaterialTheme.colorScheme.inverseOnSurface,
            )
        }
    }
    if (storageDialogVisible || installState is ModelInstallState.NeedsStorage) {
        com.sonlet.app.feature.settings.ModelStorageDialog(
            onChooseShared = {
                storageDialogVisible = false
                // 默认落在 Documents/ModelLibrary;没有 externalstorage 提供方时退回默认位置
                val initial = runCatching {
                    com.sonlet.app.asr.model.SuggestedModelDirectory.documentUri()
                }.getOrNull()
                pickModelDirectory.launch(initial)
            },
            onChoosePrivate = {
                storageDialogVisible = false
                viewModel.choosePrivateStorage()
            },
            onDismiss = {
                storageDialogVisible = false
                viewModel.dismissStorageChoice()
            },
        )
    }

    if (showModelSettings) {
        LaunchedEffect(Unit) { viewModel.loadModelSettings() }
        val settings by modelInspection
        ModelSettingsDialog(
            inspection = settings.inspection,
            verifying = settings.verifying,
            verification = settings.verification,
            storage = settings.storage,
            hasSharedTree = settings.hasSharedTree,
            onVerify = viewModel::verifyModelFiles,
            onChangeStorage = {
                showModelSettings = false
                storageDialogVisible = true
            },
            onDismiss = { showModelSettings = false },
        )
    }

    val originalText = original
    if (showOriginal && originalText != null) {
        AlertDialog(
            onDismissRequest = { showOriginal = false },
            title = { Text(stringResource(R.string.original_transcript_title)) },
            text = {
                SelectionContainer(Modifier.verticalScroll(rememberScrollState())) {
                    Text(originalText)
                }
            },
            confirmButton = {
                TextButton(onClick = { showOriginal = false }) {
                    Text(stringResource(android.R.string.ok))
                }
            },
        )
    }
}

private fun DictationErrorCode?.isMicPermissionError(): Boolean =
    this == DictationErrorCode.MIC_PERMISSION_DENIED || this == DictationErrorCode.MIC_PERMISSION_REVOKED

@Composable
private fun Header(onCheckUpdate: () -> Unit, onOpenSettings: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = "· " + stringResource(R.string.header_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.weight(1f))
        IconButton(onClick = onOpenSettings) {
            Icon(
                imageVector = SonletIcons.Settings,
                contentDescription = stringResource(R.string.action_settings),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        TextButton(
            onClick = onCheckUpdate,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
        ) {
            Text(
                text = stringResource(R.string.action_check_update),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

/** 编辑面(DESIGN.md §7):surface 底 16dp 圆角;正常 outline、聚焦 primary 边界 */
@Composable
private fun Editor(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isFocused by remember { mutableStateOf(false) }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isFocused) 2.dp else 1.dp,
            color = if (isFocused) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outline
            },
        ),
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
                .onFocusChanged { isFocused = it.isFocused },
            textStyle = TextStyle(
                fontSize = 16.sp,
                lineHeight = 24.sp,
                color = MaterialTheme.colorScheme.onSurface,
            ),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            decorationBox = { innerTextField ->
                Box {
                    if (value.text.isEmpty()) {
                        Text(
                            text = stringResource(R.string.editor_placeholder),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    innerTextField()
                }
            },
        )
    }
}

/** 语音控制面(DESIGN.md §7):文字在前,操作在后;按钮位置稳定 */
@Composable
private fun ControlPanel(
    state: DictationUiState,
    holdMode: Boolean,
    limitMs: Long,
    onHoldModeChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    onStart: () -> Unit,
    onHoldStart: () -> Unit,
    onFinish: () -> Unit,
    onCancel: () -> Unit,
    onRetryModel: () -> Unit,
    onDismissError: () -> Unit,
    onOpenSettings: () -> Unit,
    installState: ModelInstallState,
    onInstallModel: () -> Unit,
    onInstallModelMetered: () -> Unit,
) {
    // DESIGN.md §4:平面表面 + 1dp 边界;不用 tonalElevation —— M3 会拿 primary
    // 当地面色叠加,把控制面染成品牌色,抢走主按钮的强调。
    Surface(
        modifier = modifier.padding(vertical = 8.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            StatusRow(state, limitMs)
            if (state.phase == DictationPhase.RECORDING) {
                val waveformDescription = stringResource(R.string.a11y_waveform)
                RecordingSurface(
                    volumeLevel = state.volumeLevel,
                    recording = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics {
                            contentDescription = waveformDescription
                        },
                )
            }
            ActionRow(
                state = state,
                holdMode = holdMode,
                onStart = onStart,
                onHoldStart = onHoldStart,
                onFinish = onFinish,
                onCancel = onCancel,
                onRetryModel = onRetryModel,
                onDismissError = onDismissError,
                onOpenSettings = onOpenSettings,
                installState = installState,
                onInstallModel = onInstallModel,
                onInstallModelMetered = onInstallModelMetered,
            )
            ModeToggleRow(
                state = state,
                holdMode = holdMode,
                onHoldModeChange = onHoldModeChange,
            )
        }
    }
}

/** 中性文字按钮(DESIGN.md §7:取消不用品牌主色,避免与主动作混淆) */
@Composable
private fun NeutralTextButton(text: String, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        colors = ButtonDefaults.textButtonColors(
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
        modifier = Modifier.heightIn(min = 48.dp),
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun StatusRow(state: DictationUiState, limitMs: Long) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        when (state.phase) {
            DictationPhase.PREPARING ->
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary,
                )
            DictationPhase.RECORDING ->
                Icon(
                    imageVector = SonletIcons.Mic,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            else ->
                Icon(
                    imageVector = SonletIcons.Mic,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
        }
        // READY 时状态行是"背景说明",不该和主按钮的"开始语音输入"等重;
        // 降一档字号与颜色,把视觉重心让给按钮(DESIGN.md §7 文字在前、动作在后)。
        Text(
            text = statusText(state),
            style = if (state.phase == DictationPhase.READY) {
                MaterialTheme.typography.bodyMedium
            } else {
                MaterialTheme.typography.bodyLarge
            },
            color = when (state.phase) {
                DictationPhase.ERROR -> MaterialTheme.colorScheme.error
                DictationPhase.READY -> MaterialTheme.colorScheme.onSurfaceVariant
                else -> MaterialTheme.colorScheme.onSurface
            },
            modifier = Modifier
                .weight(1f)
                .semantics { liveRegion = LiveRegionMode.Polite },
        )
        // 计时仅在录音中展示;STARTING 不显示已录时长(DESIGN.md §6)
        if (state.phase == DictationPhase.RECORDING) {
            Text(
                text = formatTimer(state.durationMs, limitMs),
                style = TextStyle(
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    fontFeatureSettings = "tnum",
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
internal fun ActionRow(
    state: DictationUiState,
    holdMode: Boolean,
    onStart: () -> Unit,
    onFinish: () -> Unit,
    onCancel: () -> Unit,
    onRetryModel: () -> Unit,
    onDismissError: () -> Unit,
    onOpenSettings: () -> Unit,
    installState: ModelInstallState,
    onInstallModel: () -> Unit,
    onInstallModelMetered: () -> Unit,
    onHoldStart: () -> Unit,
) {
    // 手势存活态:按住期间即使交互模式被切换,也必须保住按钮节点,否则松手事件丢失
    var gestureInProgress by remember { mutableStateOf(false) }
    LaunchedEffect(state.phase) {
        if (state.phase !in HOLD_PHASES) gestureInProgress = false
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 按住说话模式(FR-101):READY/STARTING/RECORDING 阶段由手势组件接管主按钮。
        // STARTING 必须保留——按下会立刻推进到 STARTING,此刻移出组合会丢掉松手事件。
        if (holdButtonVisible(state.phase, holdMode, gestureInProgress)) {
            if (state.phase != DictationPhase.READY) {
                NeutralTextButton(text = stringResource(R.string.btn_cancel), onClick = onCancel)
            }
            HoldToTalkButton(
                state = state,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 56.dp),
                onPressStart = {
                    gestureInProgress = true
                    onHoldStart()
                },
                onPressRelease = {
                    gestureInProgress = false
                    onFinish()
                },
                onPressCancel = {
                    gestureInProgress = false
                    onCancel()
                },
            )
            return@Row
        }
        when (state.phase) {
            DictationPhase.READY -> PrimaryButton(
                text = stringResource(R.string.btn_start),
                icon = SonletIcons.Mic,
                enabled = true,
                onClick = onStart,
                modifier = Modifier.weight(1f),
            )
            DictationPhase.RECORDING -> {
                NeutralTextButton(text = stringResource(R.string.btn_cancel), onClick = onCancel)
                PrimaryButton(
                    text = stringResource(R.string.btn_finish),
                    icon = SonletIcons.Stop,
                    enabled = true,
                    onClick = onFinish,
                    modifier = Modifier.weight(1f),
                )
            }
            DictationPhase.STARTING -> {
                NeutralTextButton(text = stringResource(R.string.btn_cancel), onClick = onCancel)
                PrimaryButton(
                    text = stringResource(R.string.btn_state_starting),
                    icon = null,
                    enabled = false,
                    onClick = {},
                    modifier = Modifier.weight(1f),
                )
            }
            DictationPhase.TRANSCRIBING -> {
                NeutralTextButton(text = stringResource(R.string.btn_cancel), onClick = onCancel)
                PrimaryButton(
                    text = stringResource(R.string.btn_state_transcribing),
                    icon = null,
                    enabled = false,
                    onClick = {},
                    modifier = Modifier.weight(1f),
                )
            }
            DictationPhase.PREPARING -> PrimaryButton(
                text = stringResource(R.string.btn_state_preparing),
                icon = null,
                enabled = false,
                onClick = {},
                modifier = Modifier.weight(1f),
            )
            DictationPhase.CANCELLING -> PrimaryButton(
                text = stringResource(R.string.btn_state_stopping),
                icon = null,
                enabled = false,
                onClick = {},
                modifier = Modifier.weight(1f),
            )
            DictationPhase.ERROR -> {
                if (!state.errorCode.isModelError()) {
                    NeutralTextButton(
                        text = stringResource(R.string.btn_back_to_edit),
                        onClick = onDismissError,
                    )
                }
                if (state.errorCode.isMicPermissionError()) {
                    PrimaryButton(
                        text = stringResource(R.string.btn_open_settings),
                        icon = null,
                        enabled = true,
                        onClick = onOpenSettings,
                        modifier = Modifier.weight(1f),
                    )
                } else if (state.errorCode == DictationErrorCode.MODEL_NOT_FOUND) {
                    val downloading = installState as? ModelInstallState.Downloading
                    val failed = installState as? ModelInstallState.Failed
                    Column(modifier = Modifier.weight(1f)) {
                        PrimaryButton(
                            text = when {
                                downloading != null -> stringResource(
                                    R.string.btn_install_model_progress,
                                    (downloading.progress * 100).toInt(),
                                )
                                failed != null -> stringResource(R.string.btn_install_model_retry)
                                else -> stringResource(R.string.btn_install_model)
                            },
                            icon = null,
                            enabled = downloading == null,
                            onClick = onInstallModel,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        // 失败必须可见:否则按钮回到初始态,用户会以为点击没反应
                        if (failed != null) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = stringResource(R.string.model_install_failed, failed.reason),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                            // 默认策略不允许计费网络;连的是"Wi-Fi 之上走蜂窝的 VPN"时
                            // 系统会判成 metered,这里给一次显式选择,而不是让用户以为没网
                            if (com.sonlet.app.asr.model.isMeteredDownloadBlocked(failed.reason)) {
                                Spacer(Modifier.height(8.dp))
                                PrimaryButton(
                                    text = stringResource(R.string.btn_install_model_metered),
                                    icon = null,
                                    enabled = true,
                                    onClick = onInstallModelMetered,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                } else if (state.errorCode.isModelError() || state.errorCode.canRetrySession()) {
                    PrimaryButton(
                        text = stringResource(R.string.btn_retry),
                        icon = SonletIcons.Mic,
                        enabled = true,
                        onClick = if (state.errorCode.isModelError()) onRetryModel else onStart,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

/** 主按钮(DESIGN.md §7):primary 底、最小高 56dp;禁用时保留语义文案 */
@Composable
private fun PrimaryButton(
    text: String,
    icon: ImageVector?,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 56.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
        ),
    ) {
        if (icon != null) {
            Icon(imageVector = icon, contentDescription = null)
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun statusText(state: DictationUiState): String = when (state.phase) {
    DictationPhase.PREPARING -> stringResource(R.string.status_preparing)
    DictationPhase.READY -> stringResource(R.string.status_ready)
    DictationPhase.STARTING -> stringResource(R.string.status_starting)
    DictationPhase.RECORDING -> stringResource(R.string.status_recording)
    DictationPhase.TRANSCRIBING -> stringResource(R.string.status_transcribing)
    DictationPhase.CANCELLING -> stringResource(R.string.status_cancelling)
    DictationPhase.ERROR -> stringResource(
        R.string.status_error,
        stringResource(errorTextRes(state.errorCode)),
    )
}

fun errorTextRes(code: DictationErrorCode?): Int = when (code) {
    DictationErrorCode.MIC_PERMISSION_DENIED -> R.string.err_MIC_PERMISSION_DENIED
    DictationErrorCode.MIC_PERMISSION_REVOKED -> R.string.err_MIC_PERMISSION_REVOKED
    DictationErrorCode.MIC_BUSY -> R.string.err_MIC_BUSY
    DictationErrorCode.AUDIO_INIT_FAILED -> R.string.err_AUDIO_INIT_FAILED
    DictationErrorCode.AUDIO_READ_FAILED -> R.string.err_AUDIO_READ_FAILED
    DictationErrorCode.MODEL_NOT_FOUND -> R.string.err_MODEL_NOT_FOUND
    DictationErrorCode.MODEL_CORRUPTED -> R.string.err_MODEL_CORRUPTED
    DictationErrorCode.MODEL_LOAD_FAILED -> R.string.err_MODEL_LOAD_FAILED
    DictationErrorCode.ASR_DECODE_FAILED -> R.string.err_ASR_DECODE_FAILED
    DictationErrorCode.UNSUPPORTED_AUDIO_FORMAT -> R.string.err_UNSUPPORTED_AUDIO_FORMAT
    null -> R.string.err_ASR_DECODE_FAILED
}

/**
 * 等宽数字计时(DESIGN.md §4):不每秒改变布局宽度。
 * 上限由调用方传入(来自 [com.sonlet.app.audio.capture.CaptureOptions.maxDurationMs]),
 * 硬编码会让改上限的那天 UI 开始撒谎。
 */
internal fun formatTimer(durationMs: Long, limitMs: Long): String {
    val totalSeconds = durationMs / 1000
    val limitSeconds = limitMs / 1000
    return String.format(
        Locale.US,
        "%02d:%02d / %02d:%02d",
        totalSeconds / 60,
        totalSeconds % 60,
        limitSeconds / 60,
        limitSeconds % 60,
    )
}

/** P1 交互模式切换:仅 READY/RECORDING 展示;随时可切,行为对当前会话安全 */
/** 选中标记:除了填充色再给一个勾,色觉障碍与高对比度下也能分辨(DESIGN.md §3) */
@Composable
private fun SegmentCheck() {
    Icon(
        imageVector = SonletIcons.Check,
        contentDescription = null,
        modifier = Modifier.size(18.dp),
    )
}

@Composable
private fun ModeToggleRow(
    state: DictationUiState,
    holdMode: Boolean,
    onHoldModeChange: (Boolean) -> Unit,
) {
    val toggleVisible = state.phase == DictationPhase.READY ||
        state.phase == DictationPhase.RECORDING
    if (!toggleVisible) return
    // 用 selected 表达"当前选中的是哪个",而不是拿 enabled 冒充选中:
    // 旧写法把当前模式画成禁用灰、另一项画成品牌橙,读起来恰好相反。
    // 深色下 primaryContainer 是 #582516 的深红实心块,紧贴主按钮上方,两块暖色抢主次
    // (DESIGN.md §1「录音状态必须比品牌装饰更明确」)。深色改中性容器 + 品牌色文字,
    // 让主按钮独占暖色;浅色 primaryContainer 本就是淡橙,保持原样。
    val dark = isSystemInDarkTheme()
    val scheme = MaterialTheme.colorScheme
    val segColors = SegmentedButtonDefaults.colors(
        // 深色下 primaryContainer 是 #6E2E1B 的深红实心块,紧贴主按钮上方,两块暖色抢主次;
        // surfaceContainerHighest 未在主题里定义,会落回 M3 基线的紫灰。故用品牌色低透明度叠加,
        // 既留在暖色调里,又不与主按钮争面积。浅色 primaryContainer 本就是淡橙,保持原样。
        activeContainerColor = if (dark) scheme.primary.copy(alpha = 0.18f) else scheme.primaryContainer,
        activeContentColor = if (dark) scheme.onSurface else scheme.onPrimaryContainer,
        activeBorderColor = if (dark) scheme.primary.copy(alpha = 0.55f) else scheme.primary,
        inactiveContainerColor = scheme.surface,
        inactiveContentColor = scheme.onSurfaceVariant,
        inactiveBorderColor = scheme.outlineVariant,
    )
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        SegmentedButton(
            selected = !holdMode,
            onClick = { onHoldModeChange(false) },
            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
            colors = segColors,
            icon = { if (!holdMode) SegmentCheck() },
        ) {
            Text(
                stringResource(R.string.mode_toggle_tap),
                style = MaterialTheme.typography.labelLarge,
            )
        }
        SegmentedButton(
            selected = holdMode,
            onClick = { onHoldModeChange(true) },
            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
            colors = segColors,
            icon = { if (holdMode) SegmentCheck() },
        ) {
            Text(
                stringResource(R.string.mode_toggle_hold),
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

/** 界面图标:不把 Split S 当作功能图标(DESIGN.md §2);标准麦克风/停止形状 */
object SonletIcons {

    val Mic: ImageVector by lazy {
        ImageVector.Builder(
            name = "SonletMic",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            addPath(
                pathData = androidx.compose.ui.graphics.vector.PathData {
                    moveTo(12f, 14f)
                    arcToRelative(3f, 3f, 0f, false, false, 3f, -3f)
                    verticalLineTo(5f)
                    arcToRelative(3f, 3f, 0f, false, false, -6f, 0f)
                    verticalLineTo(11f)
                    arcToRelative(3f, 3f, 0f, false, false, 3f, 3f)
                    close()
                    moveTo(19f, 11f)
                    arcTo(7f, 7f, 0f, false, true, 5f, 11f)
                    horizontalLineTo(3f)
                    arcTo(9f, 9f, 0f, false, false, 11f, 19.94f)
                    verticalLineTo(22f)
                    horizontalLineToRelative(2f)
                    verticalLineToRelative(-2.06f)
                    arcTo(9f, 9f, 0f, false, false, 21f, 11f)
                    close()
                },
                fill = SolidColor(Color.Black),
            )
        }.build()
    }

    val Settings: ImageVector by lazy {
        ImageVector.Builder(
            name = "SonletSettings",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            addPath(
                pathData = androidx.compose.ui.graphics.vector.PathData {
                    moveTo(19.14f, 12.94f)
                    curveToRelative(0.04f, -0.3f, 0.06f, -0.61f, 0.06f, -0.94f)
                    curveToRelative(0f, -0.32f, -0.02f, -0.64f, -0.07f, -0.94f)
                    lineToRelative(2.03f, -1.58f)
                    curveToRelative(0.18f, -0.14f, 0.23f, -0.41f, 0.12f, -0.61f)
                    lineToRelative(-1.92f, -3.32f)
                    curveToRelative(-0.12f, -0.22f, -0.37f, -0.29f, -0.59f, -0.22f)
                    lineToRelative(-2.39f, 0.96f)
                    curveToRelative(-0.5f, -0.38f, -1.03f, -0.7f, -1.62f, -0.94f)
                    lineToRelative(-0.36f, -2.54f)
                    curveToRelative(-0.04f, -0.24f, -0.24f, -0.41f, -0.48f, -0.41f)
                    horizontalLineToRelative(-3.84f)
                    curveToRelative(-0.24f, 0f, -0.43f, 0.17f, -0.47f, 0.41f)
                    lineToRelative(-0.36f, 2.54f)
                    curveToRelative(-0.59f, 0.24f, -1.13f, 0.57f, -1.62f, 0.94f)
                    lineToRelative(-2.39f, -0.96f)
                    curveToRelative(-0.22f, -0.08f, -0.47f, 0f, -0.59f, 0.22f)
                    lineToRelative(-1.92f, 3.32f)
                    curveToRelative(-0.12f, 0.21f, -0.08f, 0.47f, 0.12f, 0.61f)
                    lineToRelative(2.03f, 1.58f)
                    curveToRelative(-0.05f, 0.3f, -0.09f, 0.63f, -0.09f, 0.94f)
                    curveToRelative(0f, 0.31f, 0.02f, 0.64f, 0.07f, 0.94f)
                    lineToRelative(-2.03f, 1.58f)
                    curveToRelative(-0.18f, 0.14f, -0.23f, 0.41f, -0.12f, 0.61f)
                    lineToRelative(1.92f, 3.32f)
                    curveToRelative(0.12f, 0.22f, 0.37f, 0.29f, 0.59f, 0.22f)
                    lineToRelative(2.39f, -0.96f)
                    curveToRelative(0.5f, 0.38f, 1.03f, 0.7f, 1.62f, 0.94f)
                    lineToRelative(0.36f, 2.54f)
                    curveToRelative(0.05f, 0.24f, 0.24f, 0.41f, 0.48f, 0.41f)
                    horizontalLineToRelative(3.84f)
                    curveToRelative(0.24f, 0f, 0.44f, -0.17f, 0.47f, -0.41f)
                    lineToRelative(0.36f, -2.54f)
                    curveToRelative(0.59f, -0.24f, 1.13f, -0.56f, 1.62f, -0.94f)
                    lineToRelative(2.39f, 0.96f)
                    curveToRelative(0.22f, 0.08f, 0.47f, 0f, 0.59f, -0.22f)
                    lineToRelative(1.92f, -3.32f)
                    curveToRelative(0.12f, -0.22f, 0.07f, -0.47f, -0.12f, -0.61f)
                    close()
                    moveTo(12f, 15.6f)
                    curveToRelative(-1.98f, 0f, -3.6f, -1.62f, -3.6f, -3.6f)
                    reflectiveCurveToRelative(1.62f, -3.6f, 3.6f, -3.6f)
                    reflectiveCurveToRelative(3.6f, 1.62f, 3.6f, 3.6f)
                    reflectiveCurveToRelative(-1.62f, 3.6f, -3.6f, 3.6f)
                    close()
                },
                fill = SolidColor(Color.Black),
            )
        }.build()
    }

    val Check: ImageVector by lazy {
        ImageVector.Builder(
            name = "SonletCheck",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            addPath(
                pathData = androidx.compose.ui.graphics.vector.PathData {
                    moveTo(9f, 16.17f)
                    lineTo(4.83f, 12f)
                    lineTo(3.41f, 13.41f)
                    lineTo(9f, 19f)
                    lineTo(21f, 7f)
                    lineTo(19.59f, 5.59f)
                    close()
                },
                fill = SolidColor(Color.Black),
            )
        }.build()
    }

    val Stop: ImageVector by lazy {
        ImageVector.Builder(
            name = "SonletStop",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            addPath(
                pathData = androidx.compose.ui.graphics.vector.PathData {
                    moveTo(6f, 6f)
                    horizontalLineToRelative(12f)
                    verticalLineToRelative(12f)
                    horizontalLineTo(6f)
                    close()
                },
                fill = SolidColor(Color.Black),
            )
        }.build()
    }
}
