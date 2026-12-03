package net.elidon.jsonkeypath

import com.intellij.json.psi.JsonFile
import com.intellij.openapi.ide.CopyPasteManager
import com.intellij.openapi.ui.DialogWrapper
import com.intellij.testFramework.fixtures.BasePlatformTestCase
import java.awt.BorderLayout
import java.awt.datatransfer.DataFlavor
import javax.swing.JButton
import javax.swing.JLabel
import javax.swing.JList
import javax.swing.JPanel
import javax.swing.JScrollPane
import javax.swing.JTextField

class JsonKeypathDialogCopyTest : BasePlatformTestCase() {
    fun testCopySelectedKeypathAndHistoryWithoutNavigating() {
        val file = myFixture.configureByText("test.json", """{"a.b": 1, "other": 2}""") as JsonFile
        val editor = myFixture.editor
        val history = KeypathHistory(project)
        history.add("""a\.b""")
        val dialog = JsonKeypathDialog(file, editor)
        try {
            val panel = dialog.preferredFocusedComponent.parent as JPanel
            val layout = panel.layout as BorderLayout
            val list = (layout.getLayoutComponent(BorderLayout.CENTER) as JScrollPane).viewport.view as JList<*>
            val copyPanel = layout.getLayoutComponent(BorderLayout.SOUTH) as JPanel
            val copyLayout = copyPanel.layout as BorderLayout
            val button = copyLayout.getLayoutComponent(BorderLayout.WEST) as JButton
            val status = copyLayout.getLayoutComponent(BorderLayout.CENTER) as JLabel

            assertTrue(button.isEnabled)
            assertTrue(list.selectedValue.toString().startsWith("▸ "))
            val initialOffset = editor.caretModel.offset
            button.doClick()
            assertEquals("""a\.b""", CopyPasteManager.getInstance().getContents(DataFlavor.stringFlavor))
            assertEquals("Copied", status.text)
            assertEquals(initialOffset, editor.caretModel.offset)

            (dialog.preferredFocusedComponent as JTextField).text = "other"
            assertEquals(" ", status.text)
            button.doClick()
            assertEquals("other", CopyPasteManager.getInstance().getContents(DataFlavor.stringFlavor))
            assertEquals(initialOffset, editor.caretModel.offset)

            (dialog.preferredFocusedComponent as JTextField).text = "not present"
            assertFalse(button.isEnabled)
            assertEquals(" ", status.text)
        } finally {
            dialog.close(DialogWrapper.CANCEL_EXIT_CODE)
        }
    }
}
