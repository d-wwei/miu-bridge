package dev.miubridge.phone

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class PublishedScreenTest {
    @Test fun pollingOnlyPublishesTheScreenThatMeetsTheWaitCondition() {
        fun screen(label: String) = UiSnapshot(label, "app", mapOf("e1" to UiRef(5, 5, null, name = label)))
        val selector = Selector.parse("text=\"wanted\"")
        val random = Random(5101)
        for (gone in listOf(false, true)) repeat(200) {
            val original = screen("shown to caller")
            val state = PublishedScreen().apply { last = original }
            val timesOut = random.nextBoolean()
            repeat(random.nextInt(1, 12)) { i ->
                val poll = screen(if (gone) "wanted" else "unrelated $i")
                assertEquals(false, state.finishWait(poll, selector, gone))
                assertSame(original, state.last)
            }
            if (!timesOut) {
                val poll = screen(if (gone) "gone" else "wanted")
                assertEquals(true, state.finishWait(poll, selector, gone))
                assertSame(poll, state.last)
            }
        }
    }
}
