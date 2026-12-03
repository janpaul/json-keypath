package net.elidon.jsonkeypath

import com.intellij.json.psi.JsonFile
import com.intellij.testFramework.fixtures.BasePlatformTestCase

class JsonKeypathEscapingTest : BasePlatformTestCase() {
    fun testEscapedPathsAreDistinctAndMatchWidget() {
        val text = """{"a.b": 1, "a": {"b": 2}, "a\\b": 3, "a\\.b": 4, "x.y": [{"z.w": 5}], "": {"p.q": 6}}"""
        val file = myFixture.configureByText("test.json", text) as JsonFile
        val entries = collectJsonKeypaths(file)
        val widget = JsonKeypathWidget(project)

        assertEquals(
            listOf(
                """a\.b""", "a", "a.b", """a\\b""", """a\\\.b""",
                """x\.y""", """x\.y.0""", """x\.y.0.z\.w""", "", """.p\.q"""
            ),
            entries.map { it.keypath }
        )
        entries.forEach { entry ->
            assertEquals(entry.keypath, widget.resolveKeypath(file, entry.offset))
        }
        assertEquals(text.indexOf(""""a.b""""), entries.first { it.keypath == """a\.b""" }.offset)
        assertEquals(text.indexOf(""""b": 2"""), entries.first { it.keypath == "a.b" }.offset)
    }

    fun testEscapedHistoryRoundTripsSpecialCharacters() {
        val history = KeypathHistory(project)
        val paths = listOf("""a\.b""", """a\\\.b""", """x|||y\.z""", """café\.name""")

        paths.forEach(history::add)

        assertEquals(paths.reversed(), history.getAll())
        history.add(paths[0])
        assertEquals(listOf(paths[0]) + paths.drop(1).reversed(), history.getAll())
    }

    fun testJsonUnicodeEscapesAreDecodedBeforeKeypathEscaping() {
        val text = """{"first\u002ename": 1, "slash\u005cname": 2}"""
        val file = myFixture.configureByText("test.json", text) as JsonFile
        val entries = collectJsonKeypaths(file)
        val widget = JsonKeypathWidget(project)

        assertEquals(listOf("""first\.name""", """slash\\name"""), entries.map { it.keypath })
        entries.forEach { entry ->
            assertEquals(entry.keypath, widget.resolveKeypath(file, entry.offset))
        }
    }
}
