package dev.miubridge.server

import dev.miubridge.core.CommandResult
import java.util.Base64
import org.json.JSONArray
import org.json.JSONObject

/** Keeps immutable text and encoded image data. Each caller gets its own mutable JSON envelope. */
internal class ToolAnswer private constructor(
    private val text: String, private val images: List<String>, private val errorCode: String?,
) {
    fun toJson(): JSONObject {
        val message = if (errorCode == null) text else "$text [code: $errorCode]"
        val content = JSONArray().put(JSONObject().put("type", "text").put("text", message))
        for (image in images) {
            content.put(JSONObject().put("type", "image").put("mimeType", "image/jpeg").put("data", image))
        }
        val reply = JSONObject().put("content", content)
        if (errorCode != null) {
            reply.put("isError", true)
            reply.put("structuredContent", JSONObject().put("code", errorCode).put("message", text))
        }
        return reply
    }

    companion object {
        fun from(result: CommandResult): ToolAnswer = when (result) {
            is CommandResult.Ok -> ToolAnswer(result.payload.toString(), result.images.map(Base64.getEncoder()::encodeToString), null)
            is CommandResult.Error -> ToolAnswer(result.message, emptyList(), result.code)
        }
    }
}
