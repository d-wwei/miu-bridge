package dev.miubridge.bench

import dev.miubridge.phone.SnapshotFormatter
import dev.miubridge.phone.UiNode
import dev.miubridge.phone.UiWindow

/** Measures rendering only. The tree is already in memory, as it is after the accessibility read. */
fun main() {
    for (count in listOf(16, 128, 1499)) for (grouped in listOf(false, true)) {
        val children = List(count) {
            UiNode(text = "Entry $it", right = 1080, top = it, bottom = it + 1)
        }
        val windows = listOf(UiWindow(null, UiNode(right = 1080, bottom = 2400, clickable = grouped, children = children)))
        fun render() = SnapshotFormatter.format("display", null, windows, 1080, 2400).text
        val expected = render()
        repeat(20) { check(render() == expected) }
        val times = List(31) {
            val started = System.nanoTime()
            val output = render()
            val elapsed = System.nanoTime() - started
            check(output == expected)
            elapsed
        }.sorted()
        println("$count $grouped ${times[15]} ${expected.hashCode()}")
    }
}
