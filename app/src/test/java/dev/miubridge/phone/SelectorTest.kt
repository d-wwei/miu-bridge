package dev.miubridge.phone

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SelectorTest {
    private fun node(cls: String, text: String? = null, id: String? = null, clickable: Boolean = true, top: Int = 0) =
        UiNode(className = cls, text = text, viewId = id?.let { "com.app:id/$it" }, left = 0, top = top, right = 100, bottom = top + 50, clickable = clickable)

    private val snapshot = SnapshotFormatter.format(
        "display", "com.app",
        listOf(UiWindow(null, UiNode(className = "android.widget.FrameLayout", right = 100, bottom = 500, children = listOf(
            node("android.widget.Button", "Send", "send_btn"),
            node("android.widget.Button", "Add", "add", top = 60),
            node("android.widget.Button", "Add", "add", top = 120),
            node("android.widget.TextView", "Send later", clickable = false, top = 180),
            node("android.widget.EditText", "hello", "input", top = 240),
        )))),
        100, 500,
    )

    private fun keys(selector: String) = Selector.parse(selector).matches(snapshot).map { it.key }

    @Test fun refsAreRecognised() {
        assertEquals("e5", Selector.refKey("e5"))
        assertEquals("e5", Selector.refKey("[e5]"))
        assertEquals("e5", Selector.refKey("5"))
        assertNull(Selector.refKey("text=5"))
    }

    @Test fun textContainsAndExact() {
        assertEquals(listOf("e1", "e4"), keys("text=send"))
        assertEquals(listOf("e1"), keys("text=\"Send\""))
        assertTrue(keys("text=\"send\"").isEmpty())
    }

    @Test fun idAndRole() {
        assertEquals(listOf("e1"), keys("id=send_btn"))
        assertEquals(listOf("e2", "e3"), keys("role=button[name=\"Add\"]"))
        assertEquals(listOf("e1"), keys("role=button[name*=\"sen\"]"))
        assertEquals(listOf("e5"), keys("role=input"))
    }

    @Test fun nthPicksOne() {
        assertEquals(listOf("e3"), keys("id=add >> nth=1"))
        assertEquals(listOf("e3"), keys("role=button[name=\"Add\"] >> nth=-1"))
        assertTrue(keys("id=add >> nth=5").isEmpty())
    }

    @Test fun alikeElementsAreToldApartOnlyByPosition() {
        val (a, b) = snapshot.refs.getValue("e2") to snapshot.refs.getValue("e3")
        assertTrue(a.sameElementAs(b))
        assertTrue(a.x != b.x || a.y != b.y)
    }

    @Test(expected = IllegalArgumentException::class) fun rejectsUnknownForms() { Selector.parse("css=.btn") }

    @Test fun nthIndexesTheFilteredScreenInOrderFromEitherEnd() {
        for (size in 0..30) {
            val refs = (0 until size).associate { "e${it + 1}" to UiRef(it, 0, null, name = if (it % 2 == 0) "yes" else "no") }
            val snapshot = UiSnapshot("header", null, refs)
            val matches = refs.filterValues { it.name == "yes" }.keys.toList()
            for (n in (-size - 1)..(size + 1)) {
                val expected = if (n < 0) matches.asReversed().getOrNull(-1 - n) else matches.getOrNull(n)
                val result = Selector.parse("text=yes >> nth=$n").matches(snapshot).map { it.key }
                assertEquals(listOfNotNull(expected), result)
            }
        }
    }

    @Test fun presenceAndIndexedResultsAgreeWithFilteringEveryRef() {
        val random = kotlin.random.Random(4542759)
        repeat(700) {
            val refs = (0 until random.nextInt(70)).associate { i ->
                "e$i" to UiRef(i, i, null, name = if (random.nextBoolean()) "yes" else "no")
            }
            val snapshot = UiSnapshot("header", null, refs)
            val hits = refs.filterValues { it.name == "yes" }.keys.toList()
            for (n in listOf(null, Int.MIN_VALUE, -hits.size, -2, -1, 0, 1, hits.size - 1, hits.size, Int.MAX_VALUE)) {
                val selector = Selector.parse("text=yes" + (n?.let { " >> nth=$it" } ?: ""))
                val expected = if (n == null) hits else listOfNotNull(hits.getOrNull(if (n < 0) hits.size + n else n))
                assertEquals(expected, selector.matches(snapshot).map { it.key })
                assertEquals(expected.isNotEmpty(), selector.isPresent(snapshot))
            }
        }
    }
}
