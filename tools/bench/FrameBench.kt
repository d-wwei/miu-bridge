package dev.miubridge.bench

import android.graphics.Color
import android.graphics.PixelFormat
import android.media.ImageReader
import android.os.Handler
import android.os.Looper
import dev.miubridge.helper.VirtualScreen
import dev.miubridge.helper.await
import java.security.MessageDigest
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/** Exercises both APKs with actual Android images. No app or display on the phone is touched. */
fun main() {
    if (Looper.myLooper() == null) Looper.prepare()
    val screen = VirtualScreen(Handler(Looper.myLooper()!!))
    // Feed the same frame callback the display normally uses, including in the comparison APK.
    val type = VirtualScreen::class.java
    val frames = type.getDeclaredField("frames").apply { isAccessible = true }.get(screen) as Handler
    val onFrame = type.getDeclaredMethod("onFrame", ImageReader::class.java).apply { isAccessible = true }
    val reader = ImageReader.newInstance(1080, 2160, PixelFormat.RGBA_8888, 3)
    fun draw(color: Int) {
        val ready = CountDownLatch(1)
        reader.setOnImageAvailableListener({ onFrame.invoke(screen, it); ready.countDown() }, frames)
        val canvas = reader.surface.lockCanvas(null)
        canvas.drawColor(color)
        reader.surface.unlockCanvasAndPost(canvas)
        check(ready.await(5, TimeUnit.SECONDS))
    }
    fun digest(bytes: ByteArray) = MessageDigest.getInstance("SHA-256").digest(bytes)
    try {
        draw(Color.RED)
        val red = screen.screenshot(540, 80)
        check(red.width == 540 && red.height == 1080)
        val hash = digest(red.jpeg)
        repeat(4) { check(digest(screen.screenshot(540, 80).jpeg).contentEquals(hash)) }
        val times = List(31) {
            val start = System.nanoTime()
            val shot = screen.screenshot(540, 80)
            val elapsed = System.nanoTime() - start
            check(digest(shot.jpeg).contentEquals(hash))
            elapsed
        }.sorted()
        println("same-frame-jpeg ${times[15]} ${red.jpeg.contentHashCode()}")
        // A new source on every iteration forces a fresh encoding.
        val fresh = List(15) { i ->
            draw(if (i % 2 == 0) Color.RED else Color.BLUE)
            val start = System.nanoTime()
            val shot = screen.screenshot(540, 80)
            val elapsed = System.nanoTime() - start
            check(digest(shot.jpeg).contentEquals(hash) == (i % 2 == 0))
            elapsed
        }.sorted()
        println("new-frame-jpeg ${fresh[7]}")
        val small = screen.screenshot(270, 55)
        check(small.width == 270 && small.height == 540 && !digest(small.jpeg).contentEquals(hash))
        draw(Color.BLUE)
        check(!digest(screen.screenshot(540, 80).jpeg).contentEquals(hash))
    } finally {
        frames.await { reader.close() }
        frames.looper.quitSafely()
    }
}
