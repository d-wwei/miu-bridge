package dev.miubridge.helper

import kotlin.random.Random
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class CapturedFrameTest {
    @Test fun packedRgbaPreservesRowsAndLeavesTheImageBufferPositionAlone() {
        val random = Random(127)
        repeat(700) {
            val width = random.nextInt(1, 17)
            val height = random.nextInt(1, 17)
            val stride = width * 4 + if (random.nextBoolean()) 0 else random.nextInt(1, 9) * 4
            // The last row need not include its trailing padding.
            val raw = random.nextBytes((height - 1) * stride + width * 4)
            val buffer = java.nio.ByteBuffer.allocateDirect(raw.size).put(raw)
            val position = random.nextInt(raw.size)
            buffer.position(position)
            val packed = packedRgba(buffer, width, height, stride)
            assertEquals(position, buffer.position())
            val actual = ByteArray(packed.remaining()).also { packed.get(it) }
            val expected = ByteArray(width * height * 4) { i -> raw[(i / (width * 4)) * stride + i % (width * 4)] }
            assertArrayEquals(expected, actual)
        }
    }

    @Test fun onlyTheLastSuccessfulEncodingOfTheSameFrameAndOptionsIsReused() {
        val random = Random(4542759)
        var frame = CapturedFrame(0)
        var previous: Pair<Int, Int>? = null
        var encodes = 0
        repeat(4000) { index ->
            if (random.nextInt(5) == 0) {
                frame = CapturedFrame(index)
                previous = null
            }
            val options = if (previous != null && random.nextBoolean()) previous!!
                else random.nextInt(1, 12) to random.nextInt(30, 96)
            val fail = random.nextInt(5) == 0
            val hit = previous == options
            val before = encodes
            val result = runCatching {
                frame.screenshot(options.first, options.second) { source, width, quality ->
                    encodes++
                    check(!fail)
                    VirtualScreen.Shot(byteArrayOf(source.toByte(), width.toByte(), quality.toByte()), width, 1)
                }
            }
            assertEquals(before + if (hit) 0 else 1, encodes)
            assertEquals(hit || !fail, result.isSuccess)
            if (result.isSuccess) {
                assertArrayEquals(byteArrayOf(frame.source.toByte(), options.first.toByte(), options.second.toByte()), result.getOrThrow().jpeg)
                previous = options
            }
        }
    }
}
