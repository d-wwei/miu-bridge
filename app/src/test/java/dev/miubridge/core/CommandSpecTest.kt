package dev.miubridge.core

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Test

class CommandSpecTest {
    @Test fun localAndRemoteSchemasPreserveDescriptionsTypesAndRequiredOrder() {
        val random = Random(318)
        fun parameters() = List(random.nextInt(9)) {
            "arg${random.nextInt(12)}" to Param(listOf("string", "integer", "boolean").random(random), "field ${random.nextInt()}")
        }.toMap()
        repeat(200) {
            val spec = CommandSpec("description", parameters(), parameters())
            for (key in listOf("parameters", "inputSchema")) {
                val outer = spec.schema("test", key)
                assertEquals(setOf("name", "description", key), outer.keys().asSequence().toSet())
                assertEquals("test", outer.getString("name"))
                assertEquals(spec.description, outer.getString("description"))
                val schema = outer.getJSONObject(key)
                assertEquals("object", schema.getString("type"))
                val required = schema.getJSONArray("required")
                assertEquals(spec.required.keys.toList(), (0 until required.length()).map(required::getString))
                val properties = schema.getJSONObject("properties")
                val expected = spec.required + spec.optional
                assertEquals(expected.keys, properties.keys().asSequence().toSet())
                for ((name, param) in expected) {
                    val field = properties.getJSONObject(name)
                    assertEquals(param.type, field.getString("type"))
                    assertEquals(param.description, field.getString("description"))
                }
            }
        }
    }
}
