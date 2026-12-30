/*
 * Omni Browser - A premium, private, and secure web browser.
 * Copyright (C) 2026 RebelRoot Ltd
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package com.rebelroot.omni.media

import android.util.Log

class FFmpegBridge(private val loader: FFmpegLoader) {

    private var isNativeLoaded = false

    init {
        isNativeLoaded = loader.isInstalled()
    }

    /**
     * Executes a real FFmpeg command only when the native libraries and JNI
     * bridge have loaded successfully. A byte-concatenation fallback is not a
     * valid substitute for FFmpeg: it cannot mux, transcode, or repair timestamps.
     */
    fun isNativeActive(): Boolean = loader.isJniLoaded()

    @Suppress("UNUSED_PARAMETER")
    fun execute(vararg args: String, onProgress: ((Int) -> Unit)? = null): Int {
        isNativeLoaded = loader.isInstalled()
        if (!isNativeLoaded || !isNativeActive()) {
            Log.e("FFmpegBridge", "FFmpeg JNI is unavailable; refusing to create a potentially invalid media file.")
            return -1
        }

        return try {
            executeNative(*args)
        } catch (e: UnsatisfiedLinkError) {
            Log.e("FFmpegBridge", "FFmpeg JNI execution failed", e)
            -1
        }
    }

    fun cancel() {
        if (isNativeLoaded) {
            try {
                cancelNative()
            } catch (e: UnsatisfiedLinkError) {
                Log.e("FFmpegBridge", "JNI cancel call failed")
            }
        }
    }

    private external fun executeNative(vararg args: String): Int
    private external fun cancelNative(): Unit
}
