package com.github.mytv.android.ui.utils

import android.app.Activity
import android.os.SystemClock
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
    const val IDLE_LIMIT_MS: Long = 12L * 60L * 60L * 1000L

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
