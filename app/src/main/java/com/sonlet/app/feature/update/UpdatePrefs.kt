package com.sonlet.app.feature.update

import android.content.Context
import android.content.SharedPreferences

/** 自动检查更新的最小间隔:冷启动才查,且这个窗口内不重复查。 */
internal const val AUTO_CHECK_INTERVAL_MS = 6L * 60 * 60 * 1000

/** 用户按过「稍后」之后,隔多久再提醒一次同一个版本。 */
internal const val DISMISS_REMIND_AFTER_MS = 3L * 24 * 60 * 60 * 1000

/**
 * 这个版本要不要先压住不弹。
 *
 * 只压 [DISMISS_REMIND_AFTER_MS] 这么久,不是永久静默:用户点「稍后」往往只是
 * "现在不想装",不是"以后再也不想看到"。换版本号则立即重新提示。
 */
internal fun shouldSuppressPrompt(
    dismissedVersion: String?,
    dismissedAtMs: Long,
    currentVersion: String,
    nowMs: Long,
    remindAfterMs: Long = DISMISS_REMIND_AFTER_MS,
): Boolean {
    if (dismissedVersion == null || dismissedVersion != currentVersion) return false
    if (dismissedAtMs <= 0L || nowMs < dismissedAtMs) return false
    return nowMs - dismissedAtMs < remindAfterMs
}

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
        shouldSuppressPrompt(
            dismissedVersion = prefs.getString(KEY_DISMISSED, null),
            dismissedAtMs = prefs.getLong(KEY_DISMISSED_AT, 0L),
            currentVersion = versionName,
            nowMs = now(),
        )

    fun dismiss(versionName: String) {
        prefs.edit()
            .putString(KEY_DISMISSED, versionName)
            .putLong(KEY_DISMISSED_AT, now())
            .apply()
    }

    private companion object {
        const val KEY_LAST_CHECK = "last_auto_check_at"
        const val KEY_DISMISSED = "dismissed_version"
        const val KEY_DISMISSED_AT = "dismissed_at"
    }
}
