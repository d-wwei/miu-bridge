package dev.miubridge.server

import dev.miubridge.core.CommandResult
import java.util.Base64
import kotlin.random.Random
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class ToolAnswerTest {
    @Test fun firstAndRepeatedRepliesIsolateMutableObjectsAndPreserveContent() {
        val random = Random(4542759)
        repeat(160) { i ->
            val label = "屏幕 $i\n\"😀"
            val payload = JSONObject().put("label", label)
            val bytes = List(i % 5) { random.nextBytes(random.nextInt(2048)) }
            val encoded = bytes.map(Base64.getEncoder()::encodeToString)
            val answer = ToolAnswer.from(CommandResult.Ok(payload, bytes))
            val expected = payload.toString()
            payload.put("label", "changed")
            bytes.forEach { it.fill(0) }
            val first = answer.toJson()
            first.put("_meta", JSONObject()).getJSONArray("content").getJSONObject(0).put("text", "changed")
            first.put("content", JSONArray())
            val repeated = answer.toJson()
            assertFalse(repeated.has("_meta"))
            val content = repeated.getJSONArray("content")
            assertEquals(expected, content.getJSONObject(0).getString("text"))
            assertEquals(bytes.size + 1, content.length())
            for ((index, image) in encoded.withIndex()) {
                assertEquals("image/jpeg", content.getJSONObject(index + 1).getString("mimeType"))
                assertEquals(image, content.getJSONObject(index + 1).getString("data"))
            }
            val error = ToolAnswer.from(CommandResult.Error(label, "code$i"))
            error.toJson().getJSONObject("structuredContent").put("code", "changed")
            val reply = error.toJson()
            assertEquals(true, reply.getBoolean("isError"))
            assertEquals(label, reply.getJSONObject("structuredContent").getString("message"))
            assertEquals("code$i", reply.getJSONObject("structuredContent").getString("code"))
            assertEquals("$label [code: code$i]", reply.getJSONArray("content").getJSONObject(0).getString("text"))
        }
    }
}
