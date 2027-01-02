package com.github.mytv.android.ui.utils

import android.app.Activity
import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import android.view.WindowManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * 电视播放防忘关机与空闲息屏守卫：
 * - 仅在正常播放/缓冲且无报错时持有 `FLAG_KEEP_SCREEN_ON`；
 * - 停止播放或报错时立即释放；
 * - 无任何用户输入连续播放同一频道超过 12 小时后释放并提示，收到任意输入后重置。
 */
object IdlePlaybackSleepGuard {
    fun idleLimitMs(minutes: Int = Configs.playbackIdleSleepMinutes): Long =
        if (minutes <= 0) Long.MAX_VALUE else minutes.toLong() * 60_000L

    fun formatDurationLabel(minutes: Int): String = when {
        minutes <= 0 -> "关闭"
        minutes >= 60 && minutes % 60 == 0 -> "${minutes / 60} 小时"
        else -> "$minutes 分钟"
    }

    /** 读取系统屏保超时（小米为 screen_saver_timeout，通常 4 分钟），未配置时兜底 5 分钟。 */
    fun systemScreensaverIdleLimitMs(context: Context): Long {
        val sysSaver = runCatching {
            Settings.System.getLong(context.contentResolver, "screen_saver_timeout")
        }.getOrNull()?.takeIf { it > 0L }
        if (sysSaver != null) return sysSaver
        val screenOff = runCatching {
            Settings.System.getLong(context.contentResolver, Settings.System.SCREEN_OFF_TIMEOUT)
        }.getOrNull()?.takeIf { it in 1L until 24L * 60L * 60L * 1000L }
        return screenOff?.coerceAtMost(5L * 60L * 1000L) ?: (5L * 60L * 1000L)
    }

    var lastUserInputElapsedMs by mutableLongStateOf(SystemClock.elapsedRealtime())
        private set

    var idleSleepWarningActive by mutableStateOf(false)

    fun recordUserInput() {
        lastUserInputElapsedMs = SystemClock.elapsedRealtime()
        if (idleSleepWarningActive) {
            idleSleepWarningActive = false
        }
    }

    fun applyKeepScreenOn(activity: Activity?, keepOn: Boolean) {
        val window = activity?.window ?: return
        val currentlyHeld =
            (window.attributes.flags and WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) != 0
        if (keepOn && !currentlyHeld) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else if (!keepOn && currentlyHeld) {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }
}
