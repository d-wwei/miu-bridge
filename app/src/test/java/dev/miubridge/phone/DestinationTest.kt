package dev.miubridge.phone

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Test

class DestinationTest {
    @Test fun earlyReturnRequiresANewMarkerInTheSameReadableApp() {
        val random = Random(201)
        fun screen() = UiSnapshot("page", listOf("app", "other", null).random(random),
            (0 until random.nextInt(6)).associate { "e$it" to UiRef(it, 0, null, id = listOf("mark", "other").random(random)) },
            unreadable = random.nextInt(5) == 0, busy = random.nextBoolean())
        repeat(5000) {
            val before = screen()
            val after = screen()
            val n = random.nextInt(3)
            val selector = Selector.parse("id=mark >> nth=$n")
            val expected = before.packageName != null && before.packageName == after.packageName &&
                !before.unreadable && !after.unreadable && !after.busy &&
                before.refs.values.count { it.id == "mark" } <= n && after.refs.values.count { it.id == "mark" } > n
            assertEquals(expected, selector.confirmsAppearance(before, after))
        }
    }

    @Test fun aQuietObservationOnlyCreditsTimeThatHasAlreadyElapsed() {
        val random = Random(203)
        repeat(10000) {
            val seen = random.nextLong(-2, 2000)
            val age = random.nextLong(-30, 350)
            val event = seen + random.nextLong(-300, 50)
            val wait = remainingStableWait(seen, seen + age, event)
            if (seen <= 0 || age !in 0..240 || event >= seen) assertEquals(120L, wait)
            else assertEquals(maxOf(120L, age), age + wait)
        }
    }

    @Test fun aDetachedOrContinuouslyMovingRefNeverProducesATapPoint() = kotlinx.coroutines.runBlocking {
        val random = Random(205)
        val examples = listOf(listOf(null), (1..8).toList(), listOf(1, 1), listOf(1, null))
        val traces = examples + List(3000) { List(8) { random.nextInt(6).takeIf { it != 5 } } }
        for (samples in traces) {
            val expected = (listOf(0) + samples.takeWhile { it != null }).zipWithNext()
                .firstOrNull { (a, b) -> a == b }?.second
            val firstWait = random.nextLong(121)
            val waits = mutableListOf<Long>()
            val it = samples.iterator()
            val result = stableBounds(0, firstWait, { waits.add(it) }) { it.next() }
            assertEquals(expected, result)
            assertEquals(firstWait, waits.first())
            assertEquals(true, waits.drop(1).all { it == 120L })
        }
    }
}
