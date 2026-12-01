package com.sonlet.app.feature.update

import android.content.Context
import android.content.SharedPreferences

/** 自动检查更新的最小间隔:冷启动才查,且这个窗口内不重复查。 */
internal const val AUTO_CHECK_INTERVAL_MS = 6L * 60 * 60 * 1000

/** 是否到了该自动检查的时刻。0 表示从未查过。 */
internal fun shouldAutoCheck(nowMs: Long, lastCheckMs: Long, intervalMs: Long): Boolean =
    lastCheckMs <= 0L || nowMs - lastCheckMs >= intervalMs || nowMs < lastCheckMs

/**
 * 更新检查的本地状态。
 *
 * `dismissed_version` 记的是"用户按过稍后"的那个版本:同一个版本不再自动弹,
 * 换新版本才重新提示。只靠库内存里的 dismiss 状态,进程一重启就会重新弹。
 */
internal class UpdatePrefs(
    context: Context,
    private val now: () -> Long = System::currentTimeMillis,
) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("sonlet_update", Context.MODE_PRIVATE)

    fun shouldAutoCheck(): Boolean =
        shouldAutoCheck(now(), prefs.getLong(KEY_LAST_CHECK, 0L), AUTO_CHECK_INTERVAL_MS)

    fun markChecked() {
        prefs.edit().putLong(KEY_LAST_CHECK, now()).apply()
    }

    fun isDismissed(versionName: String): Boolean =
        versionName == prefs.getString(KEY_DISMISSED, null)

    fun dismiss(versionName: String) {
        prefs.edit().putString(KEY_DISMISSED, versionName).apply()
    }

    private companion object {
        const val KEY_LAST_CHECK = "last_auto_check_at"
        const val KEY_DISMISSED = "dismissed_version"
    }
}
