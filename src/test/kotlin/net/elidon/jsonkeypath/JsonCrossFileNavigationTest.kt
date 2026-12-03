package net.elidon.jsonkeypath

import com.intellij.json.psi.JsonFile
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.progress.EmptyProgressIndicator
import com.intellij.openapi.progress.ProcessCanceledException
import com.intellij.openapi.progress.ProgressManager
import com.intellij.openapi.ui.DialogWrapper
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.testFramework.fixtures.BasePlatformTestCase
import java.awt.BorderLayout
import javax.swing.JLabel
import javax.swing.JList
import javax.swing.JPanel
import javax.swing.JScrollPane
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
            val match = findKeypath(target, path)
            assertEquals(path.size, match.matchedSegments)
            assertEquals(target.text.indexOf(targetToken), match.element.textOffset)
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
        assertEquals(first.size, findKeypath(target, first).matchedSegments)
        val second = keypathAt(source, source.text.indexOf("2]"))!!
        val arrayParent = findKeypath(target, second)
        assertEquals(second.size - 1, arrayParent.matchedSegments)
        assertEquals(""""a\\b": [3]""", arrayParent.element.text)
        val index = keypathAt(source, source.text.indexOf("[0") + 1)!!
        val typeMismatch = findKeypath(target, index)
        assertEquals(1, typeMismatch.matchedSegments)
        assertEquals(""""array": {"0": 9}""", typeMismatch.element.text)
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
        assertEquals(""""title": "Salut"""", match.element.text)
    }

    fun testClosestParentAndRootFallback() {
        val source = myFixture.configureByText(
            "en.json", """{"a.b": [{"child": {"leaf": 1}}], "missing": 2}"""
        ) as JsonFile
        val target = myFixture.configureByText(
            "nl.json", """{"a.b": [{"child": "text"}]}"""
        ) as JsonFile
        val nested = keypathAt(source, source.text.indexOf("1"))!!
        val match = findKeypath(target, nested)
        assertEquals(3, match.matchedSegments)
        assertEquals(""""child": "text"""", match.element.text)
        assertEquals("""a\.b.0.child""", formatKeypath(nested.take(match.matchedSegments)))

        val missing = keypathAt(source, source.text.indexOf("\"missing\""))!!
        val root = findKeypath(target, missing)
        assertEquals(0, root.matchedSegments)
        assertEquals(target.topLevelValue, root.element)

        val empty = myFixture.configureByText("empty.json", "") as JsonFile
        val emptyMatch = findKeypath(empty, missing)
        assertEquals(0, emptyMatch.matchedSegments)
        assertEquals(empty, emptyMatch.element)
        assertEquals(0, emptyMatch.element.textOffset)
    }

    fun testFilePickerFiltersAndDisablesEmptySelection() {
        val first = myFixture.addFileToProject("translations/nl.json", "{}").virtualFile
        val second = myFixture.addFileToProject("other/nl.json", "{}").virtualFile
        val dialog = JsonTargetFileDialog(project, listOf(first, second), "greeting")
        try {
            assertEquals(first, dialog.selectedFile)
            val search = dialog.preferredFocusedComponent as JTextField
            val top = search.parent as JPanel
            val panel = top.parent as JPanel
            @Suppress("UNCHECKED_CAST")
            val list = ((panel.layout as BorderLayout).getLayoutComponent(BorderLayout.CENTER) as JScrollPane)
                .viewport.view as JList<VirtualFile>
            val rendered = list.cellRenderer.getListCellRendererComponent(list, first, 0, true, true) as JLabel
            assertEquals(first.path, rendered.text)
            search.text = "other/nl"
            assertEquals(second, dialog.selectedFile)
            search.text = "missing"
            assertNull(dialog.selectedFile)
        } finally {
            dialog.close(DialogWrapper.CANCEL_EXIT_CODE)
        }

        fun testFileSearchIncludesSiblingsFirstAndExcludesSource() {
            val source = myFixture.addFileToProject("translations/en.json", "{}").virtualFile
            val sibling = myFixture.addFileToProject("translations/nl.json", "{}").virtualFile
            val other = myFixture.addFileToProject("other/fr.json", "{}").virtualFile
            myFixture.addFileToProject("translations/ignore.txt", "")
            val files = findTargetJsonFiles(project, source)
            assertEquals(listOf(sibling, other), files)
        }

        fun testFileSearchHonorsCancellation() {
            val source = myFixture.addFileToProject("translations/en.json", "{}").virtualFile
            val indicator = EmptyProgressIndicator()
            try {
                ProgressManager.getInstance().runProcess({
                    indicator.cancel()
                    findTargetJsonFiles(project, source)
                    fail("Expected the file search to be cancelled")
                }, indicator)
            } catch (_: ProcessCanceledException) {
                assertTrue(indicator.isCanceled)
            }
        }
    }
}
