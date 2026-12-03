package net.elidon.jsonkeypath

import com.intellij.json.psi.JsonFile
import com.intellij.testFramework.fixtures.BasePlatformTestCase

class JsonKeypathArrayTest : BasePlatformTestCase() {
    fun testStatusBarKeypathsForArrayValues() {
        val text = """{"items": ["first", 42, true, null, {"name": "nested"}, [10, [{"value": "deep"}]]]}"""
        val file = myFixture.configureByText("test.json", text) as JsonFile
        val widget = JsonKeypathWidget(project)

        fun assertPath(expected: String, token: String) {
            assertEquals(expected, widget.resolveKeypath(file, text.indexOf(token)))
        }

        assertPath("items", "\"items\"")
        assertPath("items.0", "\"first\"")
        assertPath("items.1", "42")
        assertPath("items.2", "true")
        assertPath("items.3", "null")
        assertPath("items.4", "{\"name\"")
        assertPath("items.4.name", "\"nested\"")
        assertPath("items.5", "[10")
        assertPath("items.5.0", "10")
        assertPath("items.5.1", "[{\"value\"")
        assertPath("items.5.1.0.value", "\"deep\"")
    }

    fun testTopLevelArrayPathsMatchNavigationEntries() {
        val text = """[1, ["two", {"name": true}], {"items": [null]}]"""
        val file = myFixture.configureByText("test.json", text) as JsonFile
        val widget = JsonKeypathWidget(project)
        val entries = collectJsonKeypaths(file)

        assertEquals(
            listOf("0", "1", "1.0", "1.1", "1.1.name", "2", "2.items", "2.items.0"),
            entries.map { it.keypath }
        )
        entries.forEach { entry ->
            assertEquals(entry.keypath, widget.resolveKeypath(file, entry.offset))
        }
    }

    fun testObjectRootNavigationEntriesMatchWidget() {
        val text = """{"items": [false, {"name": "x"}, [5]], "other": 2}"""
        val file = myFixture.configureByText("test.json", text) as JsonFile
        val widget = JsonKeypathWidget(project)
        val entries = collectJsonKeypaths(file)

        assertEquals(
            listOf("items", "items.0", "items.1", "items.1.name", "items.2", "items.2.0", "other"),
            entries.map { it.keypath }
        )
        entries.forEach { entry ->
            assertEquals(entry.keypath, widget.resolveKeypath(file, entry.offset))
        }
    }
}
