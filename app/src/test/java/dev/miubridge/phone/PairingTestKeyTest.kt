package dev.miubridge.phone

import java.io.File
import java.nio.file.Files
import kotlin.random.Random
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class PairingTestKeyTest {
    @Test fun cleanupDependsOnOwnershipEvenWhenThePairingAttemptFails() {
        val random = Random(127)
        val supplied = Files.createTempFile("pair-test-owner", ".pk8").toFile()
        try {
            for (ownedByCaller in listOf(true, false)) for (fail in listOf(true, false)) {
                repeat(16) {
                    val bytes = random.nextBytes(random.nextInt(1, 256))
                    if (ownedByCaller) supplied.writeBytes(bytes)
                    lateinit var used: File
                    val outcome = runCatching {
                        withPairingTestKey(if (ownedByCaller) supplied.path else null) { key ->
                            used = key
                            if (ownedByCaller) assertArrayEquals(bytes, key.readBytes())
                            else key.writeBytes(bytes)
                            if (fail) throw IllegalStateException("fixture failure")
                        }
                    }
                    assertEquals(if (fail) IllegalStateException::class.java else null, outcome.exceptionOrNull()?.javaClass)
                    if (ownedByCaller) assertArrayEquals(bytes, supplied.readBytes())
                    else {
                        assertFalse(used.exists())
                        assertFalse(used.parentFile.exists())
                    }
                }
            }
        } finally {
            Files.delete(supplied.toPath())
        }
    }
}
