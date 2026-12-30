/*
 * Omni Browser - A premium, private, and secure web browser.
 * Copyright (C) 2026 RebelRoot Ltd
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.rebelroot.omni.media

/**
 * Repairs timestamp resets at HLS segment boundaries without compressing the
 * media between boundaries. Some MPEG-TS HLS playlists restart PTS at zero for
 * each segment (or after EXT-X-DISCONTINUITY). Simply adding 1 ms to every
 * regressing sample collapses whole segments into a burst of frames.
 *
 * This normalizer maintains a per-track offset. When a timestamp goes backwards
 * or repeats, it shifts the current and subsequent timestamps by the amount
 * needed to continue after the previous sample, using the last plausible sample
 * interval as the step. Normal forward timestamps are left unchanged apart
 * from the persistent offset.
 */
internal class MediaTimestampNormalizer(
    fallbackSampleDurationUs: Long
) {
    private val fallbackDurationUs = fallbackSampleDurationUs.coerceAtLeast(1L)
    private var timestampOffsetUs = 0L
    private var lastSourceTimeUs: Long? = null
    private var lastOutputTimeUs: Long? = null
    private var lastGoodDeltaUs = fallbackDurationUs

    fun normalize(sourceTimeUs: Long): Long {
        val previousOutput = lastOutputTimeUs
        if (sourceTimeUs < 0L) {
            val next = if (previousOutput == null) 0L else safeAdd(previousOutput, lastGoodDeltaUs)
            lastOutputTimeUs = next
            return next
        }

        val previousSource = lastSourceTimeUs
        if (previousSource != null) {
            val sourceDelta = sourceTimeUs - previousSource
            // Ignore tiny deltas: they are commonly artifacts of a reset or a
            // broken demuxer clock, not a real frame/sample cadence.
            if (sourceDelta in MIN_PLAUSIBLE_DELTA_US..MAX_PLAUSIBLE_DELTA_US) {
                lastGoodDeltaUs = sourceDelta
            }
        }

        var outputTimeUs = safeAdd(sourceTimeUs, timestampOffsetUs)
        if (previousOutput != null && outputTimeUs <= previousOutput) {
            val nextExpected = safeAdd(previousOutput, lastGoodDeltaUs)
            val correction = nextExpected - outputTimeUs
            timestampOffsetUs = safeAdd(timestampOffsetUs, correction)
            outputTimeUs = nextExpected
        }

        lastSourceTimeUs = sourceTimeUs
        lastOutputTimeUs = outputTimeUs
        return outputTimeUs
    }

    private fun safeAdd(left: Long, right: Long): Long {
        return if (right > 0L && left > Long.MAX_VALUE - right) Long.MAX_VALUE else left + right
    }

    private companion object {
        const val MIN_PLAUSIBLE_DELTA_US = 2_000L
        const val MAX_PLAUSIBLE_DELTA_US = 1_000_000L
    }
}
