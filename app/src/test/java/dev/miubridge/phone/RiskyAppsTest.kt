package dev.miubridge.phone

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RiskyAppsTest {
    private val risky = setOf("bank", "pay")

    @Test fun firstStartBlocksEveryRiskyAppAndKeepsTheOwnersList() {
        val (blocked, offered) = RiskyApps.addNew(setOf("game"), emptySet(), risky)!!
        assertEquals(setOf("game", "bank", "pay"), blocked)
        assertEquals(risky, offered)
    }

    @Test fun anAppTheOwnerTookOffStaysOff() {
        assertNull(RiskyApps.addNew(setOf("pay"), risky, risky))
    }

    @Test fun aPackageAddedLaterIsBlockedOnce() {
        val (blocked, offered) = RiskyApps.addNew(setOf("pay"), risky, risky + "broker")!!
        assertEquals(setOf("pay", "broker"), blocked)
        assertEquals(risky + "broker", offered)
    }

    @Test fun migrationsAreIdempotentAndPreserveEveryPreviousChoice() {
        val names = listOf("one", "two", "three")
        val sets = (0 until (1 shl names.size)).map { bits ->
            names.filterIndexed { i, _ -> bits and (1 shl i) != 0 }.toSet()
        }
        for (blocked in sets) for (offered in sets) for (current in sets) {
            val (after, seen) = RiskyApps.addNew(blocked, offered, current) ?: (blocked to offered)
            for (name in names) {
                assertEquals(name in blocked || (name in current && name !in offered), name in after)
                assertEquals(name in offered || name in current, name in seen)
            }
            assertNull(RiskyApps.addNew(after, seen, current))
        }
    }
}
