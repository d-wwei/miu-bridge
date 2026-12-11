package dev.miubridge.bench

import dev.miubridge.core.CommandResult
import dev.miubridge.phone.PublishedScreen
import dev.miubridge.phone.Selector
import dev.miubridge.phone.UiRef
import dev.miubridge.phone.UiSnapshot
import dev.miubridge.server.ToolAnswer
import kotlin.random.Random
import org.json.JSONArray
import org.json.JSONObject

/** Run with each APK on the same ART runtime. Each output is median nanoseconds per operation. */
fun main(args: Array<String>) {
    val old = args.single() == "old"
    fun measure(label: String, batch: Int, expected: Int, action: () -> Int) {
        repeat(12) { check(action() == expected) }
        val times = List(21) {
            var sum = 0
            val start = System.nanoTime()
            repeat(batch) { sum += action() }
            val elapsed = System.nanoTime() - start
            check(sum == batch * expected)
            elapsed / batch
        }.sorted()
        println("$label ${times[times.size / 2]}")
    }
    for (size in listOf(16, 1499)) {
        val snapshot = UiSnapshot("header", null, (0 until size).associate { "e$it" to UiRef(it, 0, null, name = "yes") })
        val screen = PublishedScreen()
        for (index in listOf(0, size - 1)) {
            val selector = Selector.parse("text=yes >> nth=$index")
            measure("nth/$size/$index", 40, index) { selector.matches(snapshot).single().value.x }
            measure("wait/$size/$index", 40, 1) { if (screen.finishWait(snapshot, selector, false)) 1 else 0 }
        }
    }
    for (size in listOf(0, 128_000)) {
        val bytes = Random(12).nextBytes(size)
        val result = CommandResult.Ok(JSONObject().put("count", size), listOf(bytes))
        // 4542759 stores a mutable envelope and round-trips it through JSON on every replay.
        val legacy = JSONObject().put("content", JSONArray()
            .put(JSONObject().put("type", "text").put("text", result.payload.toString()))
            .put(JSONObject().put("type", "image").put("mimeType", "image/jpeg")
                .put("data", android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP))))
        val pack = if (old) ({ JSONObject(legacy.toString()) }) else {
            val answer = ToolAnswer.from(result)
            answer::toJson
        }
        measure("replay-envelope/$size", if (size == 0) 32 else 3, ((size + 2) / 3) * 4) {
            pack().put("_meta", JSONObject().put("replayed", true))
                .getJSONArray("content").getJSONObject(1).getString("data").length
        }
    }
}
