package dev.miubridge.phone

import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.random.Random

class VisiblePixelTest {
    @Test fun evenAJitteredTapStaysInTheVisibleHalfOpenInterval() {
        for (limit in 0..6) for (start in -5..9) for (end in -5..9) {
            val pixels = (0 until limit).filter { it in start until end }
            for (offset in -3..3) {
                val expected = if (pixels.isEmpty()) null else pixels[(pixels.size / 2 + offset).coerceIn(pixels.indices)]
                assertEquals(expected, visiblePixel(start, end, limit, offset))
            }
        }
        assertEquals(Int.MAX_VALUE - 1, visiblePixel(0, Int.MAX_VALUE, Int.MAX_VALUE, Int.MAX_VALUE))
    }

    @Test fun theSnapshotNamesExactlyTheNodesThatIntersectTheDisplay() {
        val random = Random(5041)
        repeat(3000) { i ->
            val width = random.nextInt(1, 60)
            val height = random.nextInt(1, 60)
            val node = UiNode(clickable = true, left = random.nextInt(-60, 60), top = random.nextInt(-60, 60),
                right = random.nextInt(-60, 120), bottom = random.nextInt(-60, 120))
            val xs = (0 until width).filter { it in node.left until node.right }
            val ys = (0 until height).filter { it in node.top until node.bottom }
            val snap = SnapshotFormatter.format("", null, listOf(UiWindow(null, node)), width, height)
            val ref = snap.refs["e1"]
            assertEquals("case $i: $node on ${width}x$height", xs.isNotEmpty() && ys.isNotEmpty(), ref != null)
            if (ref != null) {
                assertEquals(xs[xs.size / 2], ref.x)
                assertEquals(ys[ys.size / 2], ref.y)
            }
        }
    }
}
