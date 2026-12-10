package dev.miubridge.phone

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Test

class BorrowedLabelTest {
    private fun node(text: String? = null) = UiNode(text = text, right = 20, bottom = 20)

    @Test fun buttonNamesMatchTheOrderedDistinctVisibleLabelsAfterTruncation() {
        val random = Random(71090)
        val labels = listOf("a", "b", "中文", "a".repeat(76), "b".repeat(79), "c".repeat(80), "d".repeat(81))
        fun cut(s: String) = if (s.length <= 80) s else s.take(79) + "…"
        repeat(1000) {
            val children = List(random.nextInt(30)) {
                val text = labels.random(random)
                val child = node(text).copy(visible = random.nextBoolean(), clickable = random.nextInt(4) == 0)
                node().copy(children = listOf(child))
            }
            val root = node().copy(clickable = true, children = children)
            val expected = children.map { it.children.single() }.filter { it.visible && !it.clickable }
                .map { cut(it.text!!) }.distinct().joinToString(" · ").takeIf { it.isNotEmpty() }?.let(::cut)
            val snap = SnapshotFormatter.format("header", null, listOf(UiWindow(null, root)), 20, 20)
            assertEquals(expected, snap.refs.getValue("e1").name)
        }
    }
}
