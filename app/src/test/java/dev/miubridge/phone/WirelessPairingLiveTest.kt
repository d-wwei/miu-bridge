package dev.miubridge.phone

import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

/**
 * Pairs a brand-new key with a real adbd and then opens a shell over TLS. Skipped unless
 * PB_PAIR_PORT, PB_PAIR_CODE and PB_TLS_PORT point at a device's wireless debugging (e.g. through
 * `adb forward`).
 */
class WirelessPairingLiveTest {
    @Test fun pairsThenConnectsOverTls() {
        val pairPort = System.getenv("PB_PAIR_PORT")?.toIntOrNull()
        val code = System.getenv("PB_PAIR_CODE")
        val tlsPort = System.getenv("PB_TLS_PORT")?.toIntOrNull()
        assumeTrue(pairPort != null && code != null && tlsPort != null)
        withPairingTestKey(System.getenv("PB_KEY_FILE")) { file ->
            val key = AdbKey.loadOrCreate(file)

            try {
                AdbShell.connect("127.0.0.1", tlsPort!!, key, "pb-jvm-test") {}.close()
                fail("an unpaired key must not be accepted")
            } catch (e: ShellNotAuthorizedException) {
                println("before pairing: refused as expected")
            }

            AdbPairing.pair("127.0.0.1", pairPort!!, code!!, key, "pb-jvm-test")
            println("paired")

            // Android stores the newly paired key a moment after pairing finishes.
            val shell = (1..10).firstNotNullOfOrNull {
                Thread.sleep(1_000)
                runCatching { AdbShell.connect("127.0.0.1", tlsPort!!, key, "pb-jvm-test") {} }
                    .onFailure { e -> println("connect attempt $it: ${e.message}") }.getOrNull()
            } ?: throw AssertionError("never accepted after pairing")
            shell.use { shell ->
                val out = shell.exec("id -u; getprop ro.build.version.sdk")
                println("shell says: ${out.trim().replace('\n', ' ')}")
                assertTrue(out.startsWith("2000"))
            }
        }
    }
}

/** Run the key loader on a private copy, including its temporary file during key generation. */
internal fun <T> withPairingTestKey(path: String?, block: (File) -> T): T {
    val supplied = path?.let(::File)
    val directory = Files.createTempDirectory("miu-pair-test")
    val key = directory.resolve("key.pk8")
    try {
        if (supplied?.exists() == true) Files.copy(supplied.toPath(), key)
        return block(key.toFile())
    } finally {
        Files.deleteIfExists(directory.resolve("key.pk8.tmp"))
        Files.deleteIfExists(key)
        Files.delete(directory)
    }
}
