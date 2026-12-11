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
        val directory = Files.createTempDirectory("pair-test-owner")
        val supplied = directory.resolve("original.pk8").toFile()
        try {
            for (original in listOf(null, false, true)) for (fail in listOf(true, false)) {
                repeat(16) {
                    val bytes = random.nextBytes(random.nextInt(1, 256))
                    if (original == true) supplied.writeBytes(bytes) else Files.deleteIfExists(supplied.toPath())
                    lateinit var used: File
                    val outcome = runCatching {
                        withPairingTestKey(if (original == null) null else supplied.path) { key ->
                            used = key
                            assertEquals(original == true, key.exists())
                            if (original == true) assertArrayEquals(bytes, key.readBytes())
                            key.writeBytes(random.nextBytes(32))
                            File(key.parentFile, key.name + ".tmp").writeBytes(bytes)
                            if (fail) throw IllegalStateException("fixture failure")
                        }
                    }
                    assertEquals(if (fail) IllegalStateException::class.java else null, outcome.exceptionOrNull()?.javaClass)
                    assertEquals(original == true, supplied.exists())
                    if (original == true) assertArrayEquals(bytes, supplied.readBytes())
                    assertFalse(used.parentFile.exists())
                }
            }
        } finally {
            Files.deleteIfExists(supplied.toPath())
            Files.delete(directory)
        }
    }
}
