package com.sonlet.app

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sonlet.app.feature.update.UpdateDialog
import com.sonlet.app.feature.update.UpdateToast
import com.sonlet.app.feature.update.failureOrNull
import com.sonlet.app.feature.update.logName
import com.sonlet.app.feature.update.toastOrNull
import com.sonlet.app.feature.dictation.DictationScreen
import com.sonlet.app.feature.dictation.DictationViewModel
import com.sonlet.app.ui.theme.SonletTheme
import io.github.releasekite.ReleaseKite
import io.github.releasekite.core.UpdatePhase

/**
 * 应用入口:承载 DictationEditorScreen(PRD §5.1)。
 */
class MainActivity : ComponentActivity() {

    override fun onStart() {
        super.onStart()
        if (ReleaseKite.isInitialized()) ReleaseKite.onForeground()
    }

    override fun onStop() {
        // 引用计数:后台完成下载时据此改发通知而不是直接拉起安装器
        if (ReleaseKite.isInitialized()) ReleaseKite.onBackground()
        super.onStop()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SonletTheme {
                val viewModel: DictationViewModel = viewModel()
                // 页面底色走主题 background:此前没人铺底,深色模式下会露出
                // Activity 主题的浅色 window background,整页变成浅灰配深色卡片。
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    DictationScreen(viewModel, onCheckUpdate = { ReleaseKite.manager.checkNow() })
                    UpdateHost()
                }
            }
        }
    }
}

/**
 * 更新检查的宿主:进入页面时按 24h 节流检查一次,回到前台时续装已下载的包。
 *
 * 弹窗由 [UpdateDialog] 自绘,不用 ReleaseKite 自带 UI,以对齐 DESIGN.md 的平面版式。
 */
@androidx.compose.runtime.Composable
private fun UpdateHost() {
    val manager = remember { ReleaseKite.manager }
    val state by manager.state.collectAsStateWithLifecycle()
    val contextForPrefs = LocalContext.current
    val updatePrefs = remember(contextForPrefs) { com.sonlet.app.feature.update.UpdatePrefs(contextForPrefs) }
    val context = LocalContext.current
    // 资源值在组合期取,避免 LocalContext 拿到的 Configuration 过期
    val upToDateMessage = stringResource(R.string.update_up_to_date)
    val checkFailedMessage = stringResource(R.string.update_check_failed)
    val installNotCompletedMessage = stringResource(R.string.update_install_not_completed)

    // 记录状态迁移，失败原因只留在本机日志，便于用户反馈时定位
    LaunchedEffect(state) {
        val phase = state.phase
        val failure = phase.failureOrNull()
        android.util.Log.d(
            "SonletUpdate",
            buildString {
                append("phase=").append(phase.logName())
                if (failure != null) append(" failure=").append(failure)
            },
        )
        // 只给用户主动触发的检查结果、以及需要处理的安装中断弹 Toast;
        // 冷启动自动检查无更新时保持安静
        val message = when (phase.toastOrNull()) {
            UpdateToast.UpToDate -> upToDateMessage
            UpdateToast.CheckFailed -> checkFailedMessage
            UpdateToast.InstallNotCompleted -> installNotCompletedMessage
            else -> null
        }
        if (message != null) Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }

    // 冷启动且过了窗口才自动查;每次启动都查会让用户反复看到同一个提示
    LaunchedEffect(manager) {
        if (updatePrefs.shouldAutoCheck()) {
            updatePrefs.markChecked()
            manager.onAppEntered()
        } else {
            manager.onAppResumed()
        }
    }
    LifecycleResumeEffect(manager) {
        manager.onAppResumed()
        onPauseOrDispose { }
    }

    val availableVersion = (state.phase as? UpdatePhase.Available)?.info?.versionName
    UpdateDialog(
        state = state,
        // 同一版本用户按过「稍后」就不再自动弹,换新版本才重新提示
        visible = availableVersion == null || !updatePrefs.isDismissed(availableVersion),
        onUpdate = { manager.startDownload() },
        onLater = {
            availableVersion?.let(updatePrefs::dismiss)
            manager.dismiss()
        },
        onRetry = { manager.retry() },
        onOpenInstallPermission = { manager.openInstallPermissionSettings() },
    )
}
