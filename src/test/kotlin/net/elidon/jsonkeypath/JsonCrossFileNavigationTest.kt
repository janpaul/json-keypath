package net.elidon.jsonkeypath

import com.intellij.json.psi.JsonFile
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.ui.DialogWrapper
import com.intellij.testFramework.fixtures.BasePlatformTestCase
import javax.swing.JTextField

class JsonCrossFileNavigationTest : BasePlatformTestCase() {
    fun testMatchingPathsIncludingEscapedKeysAndArrays() {
        val source = myFixture.configureByText(
            "en.json", """{"a.b": [{"name": "English"}, {"name": "Other"}], "a": {"b": "nested"}, "0": "zero"}"""
        ) as JsonFile
        val target = myFixture.configureByText(
            "nl.json", """{"0": "nul", "a": {"b": "genest"}, "a.b": [{"name": "Nederlands"}, {"name": "Anders"}]}"""
        ) as JsonFile

        fun check(sourceToken: String, expectedPath: String, targetToken: String) {
            val path = keypathAt(source, source.text.indexOf(sourceToken))!!
            assertEquals(expectedPath, formatKeypath(path))
            assertEquals(target.text.indexOf(targetToken), findKeypath(target, path)?.textOffset)
        }
        check("\"English\"", """a\.b.0.name""", """"name": "Nederlands"""")
        check("\"Other\"", """a\.b.1.name""", """"name": "Anders"""")
        check("\"nested\"", "a.b", """"b": "genest"""")
        check("\"zero\"", "0", """"0": "nul"""")
    }

    fun testMissingOrIncompatiblePathsAndEmptyKey() {
        val source = myFixture.configureByText("en.json", """{"": {"a\\b": [1, 2]}, "array": [0]}""") as JsonFile
        val target = myFixture.configureByText("nl.json", """{"": {"a\\b": [3]}, "array": {"0": 9}}""") as JsonFile
        val first = keypathAt(source, source.text.indexOf("[1"))!!
        assertEquals(""".a\\b""", formatKeypath(first))
        assertNotNull(findKeypath(target, first))
        val second = keypathAt(source, source.text.indexOf("2]"))!!
        assertNull(findKeypath(target, second))
        val index = keypathAt(source, source.text.indexOf("[0") + 1)!!
        assertNull(findKeypath(target, index))
        assertNull(keypathAt(source, source.text.indexOf("{")))
    }

    fun testRootArrayAndUnsavedTargetChanges() {
        val source = myFixture.configureByText("en.json", """[{"title": "Hello"}]""") as JsonFile
        val path = keypathAt(source, source.text.indexOf("\"Hello\""))!!
        assertEquals("0.title", formatKeypath(path))

        val target = myFixture.configureByText("fr.json", """[{"title": "Bonjour"}]""") as JsonFile
        ApplicationManager.getApplication().runWriteAction {
            myFixture.editor.document.setText("""[{"title": "Salut"}]""")
        }
        com.intellij.psi.PsiDocumentManager.getInstance(project).commitAllDocuments()
        val match = findKeypath(target, path)
        assertEquals(""""title": "Salut"""", match?.text)
    }

    fun testFilePickerFiltersAndDisablesEmptySelection() {
        val first = myFixture.addFileToProject("translations/nl.json", "{}").virtualFile
        val second = myFixture.addFileToProject("other/nl.json", "{}").virtualFile
        val dialog = JsonTargetFileDialog(project, listOf(first, second), "greeting")
        try {
            assertEquals(first, dialog.selectedFile)
            val search = dialog.preferredFocusedComponent as JTextField
            search.text = "other/nl"
            assertEquals(second, dialog.selectedFile)
            search.text = "missing"
            assertNull(dialog.selectedFile)
        } finally {
            dialog.close(DialogWrapper.CANCEL_EXIT_CODE)
        }
    }
}
