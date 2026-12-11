package dev.miubridge.server

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Test

class RelayLinkTest {
    @Test fun failedRetriesPreserveTheRunningServiceAndReturnTheirOriginalError() {
        val random = Random(200034)
        repeat(500) {
            val outcomes = List(random.nextInt(1, 60)) {
                when (random.nextInt(4)) {
                    0 -> null
                    1 -> ""
                    else -> "中转连接失败 ${random.nextInt()}"
                }
            }
            val changes = mutableListOf<Int>()
            outcomes.forEachIndexed { attempt, error ->
                val displayed = error.onRelayLinked { changes.add(attempt) }
                assertEquals(error, displayed)
            }
            assertEquals(outcomes.indices.filter { outcomes[it] == null }, changes)
        }
    }
}
