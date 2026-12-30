package com.rebelroot.omni.media

import org.junit.Assert.assertEquals
import org.junit.Test

class MediaTimestampNormalizerTest {
    @Test
    fun `segment timestamp reset preserves frame intervals`() {
        val normalizer = MediaTimestampNormalizer(fallbackSampleDurationUs = 40_000L)

        val output = listOf(0L, 40_000L, 80_000L, 120_000L, 0L, 40_000L, 80_000L)
            .map(normalizer::normalize)

        assertEquals(
            listOf(0L, 40_000L, 80_000L, 120_000L, 160_000L, 200_000L, 240_000L),
            output
        )
    }

    @Test
    fun `duplicate timestamps are advanced by the last valid sample interval`() {
        val normalizer = MediaTimestampNormalizer(fallbackSampleDurationUs = 21_333L)

        val output = listOf(0L, 21_333L, 21_333L, 42_666L, 63_999L)
            .map(normalizer::normalize)

        assertEquals(
            listOf(0L, 21_333L, 42_666L, 63_999L, 85_332L),
            output
        )
    }

    @Test
    fun `forward timestamps and real gaps are preserved`() {
        val normalizer = MediaTimestampNormalizer(fallbackSampleDurationUs = 33_333L)

        val output = listOf(0L, 33_333L, 66_666L, 500_000L, 533_333L)
            .map(normalizer::normalize)

        assertEquals(listOf(0L, 33_333L, 66_666L, 500_000L, 533_333L), output)
    }
}
