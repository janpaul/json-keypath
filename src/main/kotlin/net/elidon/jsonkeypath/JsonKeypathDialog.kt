package net.elidon.jsonkeypath

import com.intellij.json.psi.JsonArray
import com.intellij.json.psi.JsonFile
import com.intellij.json.psi.JsonObject
import com.intellij.openapi.ide.CopyPasteManager
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.editor.ScrollType
import com.intellij.openapi.ui.DialogWrapper
import com.intellij.ui.components.JBList
import com.intellij.ui.components.JBScrollPane
import com.intellij.ui.components.JBTextField
import java.awt.BorderLayout
import java.awt.Dimension
import java.awt.datatransfer.StringSelection
import java.awt.event.KeyAdapter
import java.awt.event.KeyEvent
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import javax.swing.DefaultListModel
import javax.swing.JButton
import javax.swing.JComponent
import javax.swing.JLabel
import javax.swing.JPanel
import javax.swing.ListSelectionModel
import javax.swing.event.DocumentEvent
import javax.swing.event.DocumentListener

class JsonKeypathDialog(
    private val filevent: JsonFile,
    private val editor: Editor
) : DialogWrapper(editor.project) {

    private val project = editor.project!!
    private val history = KeypathHistory(project)
    private val allKeypaths = collectJsonKeypaths(filevent)
    private val listModel = DefaultListModel<KeypathListItem>()
    private val list = JBList(listModel)
    private val searchField = JBTextField()
    private val copyButton = JButton("Copy Keypath")
    private val copyStatus = JLabel(" ")

    data class KeypathEntry(val keypath: String, val offset: Int)

    private data class KeypathListItem(val keypath: String, val fromHistory: Boolean = false) {
        override fun toString() = if (fromHistory) "▸ $keypath" else keypath
    }

    init {
        title = "Go to JSON Keypath"
        init()
    }

    override fun createCenterPanel(): JComponent {
        val panel = JPanel(BorderLayout(0, 8))
        panel.preferredSize = Dimension(500, 300)

        // Search field
        searchField.emptyText.text = "Type keypath, e.g. foo.bar.baz"
        panel.add(searchField, BorderLayout.NORTH)

        // List
        list.selectionMode = ListSelectionModel.SINGLE_SELECTION
        list.visibleRowCount = 10
        refreshList("")
        if (listModel.size() > 0) list.selectedIndex = 0

        val scrollPane = JBScrollPane(list)
        panel.add(scrollPane, BorderLayout.CENTER)

        copyButton.isEnabled = list.selectedValue != null
        copyButton.addActionListener {
            val selected = list.selectedValue
            if (selected != null) {
                CopyPasteManager.getInstance().setContents(StringSelection(selected.keypath))
                copyStatus.text = "Copied"
            }
        }
        list.addListSelectionListener {
            copyButton.isEnabled = list.selectedValue != null
            copyStatus.text = " "
        }
        val copyPanel = JPanel(BorderLayout(8, 0))
        copyPanel.add(copyButton, BorderLayout.WEST)
        copyPanel.add(copyStatus, BorderLayout.CENTER)
        panel.add(copyPanel, BorderLayout.SOUTH)

        // Live filter while typing
        searchField.document.addDocumentListener(object : DocumentListener {
            override fun insertUpdate(event: DocumentEvent) = refreshList(searchField.text)
            override fun removeUpdate(event: DocumentEvent) = refreshList(searchField.text)
            override fun changedUpdate(event: DocumentEvent) = refreshList(searchField.text)
        })

        // Keyboard navigation from search field into list
        searchField.addKeyListener(object : KeyAdapter() {
            override fun keyPressed(event: KeyEvent) {
                when (event.keyCode) {
                    KeyEvent.VK_DOWN -> {
                        if (listModel.size() > 0) {
                            list.requestFocus()
                            list.selectedIndex = 0
                        }
                    }
                    KeyEvent.VK_ENTER -> navigateToSelected()
                    KeyEvent.VK_ESCAPE -> doCancelAction()
                }
            }
        })

        // Enter in list navigates
        list.addKeyListener(object : KeyAdapter() {
            override fun keyPressed(event: KeyEvent) {
                when (event.keyCode) {
                    KeyEvent.VK_ENTER -> navigateToSelected()
                    KeyEvent.VK_ESCAPE -> doCancelAction()
                }
            }
        })

        // Double click navigates
        list.addMouseListener(object : MouseAdapter() {
            override fun mouseClicked(event: MouseEvent) {
                if (event.clickCount == 2) navigateToSelected()
            }
        })

        return panel
    }

    override fun getPreferredFocusedComponent() = searchField

    private fun refreshList(filter: String) {
        listModel.clear()
        if (filter.isEmpty()) {
            // History bovenaan
            history.getAll().forEach { listModel.addElement(KeypathListItem(it, fromHistory = true)) }
            // Dan alle keypaden
            allKeypaths.forEach { listModel.addElement(KeypathListItem(it.keypath)) }
        } else {
            allKeypaths
                .filter { it.keypath.contains(filter, ignoreCase = true) }
                .forEach { listModel.addElement(KeypathListItem(it.keypath)) }
        }
        if (listModel.size() > 0) list.selectedIndex = 0
    }

    private fun navigateToSelected() {
        val keypath = list.selectedValue?.keypath ?: return
        val entry = allKeypaths.find { it.keypath == keypath } ?: return
        history.add(keypath)
        editor.caretModel.moveToOffset(entry.offset)
        editor.scrollingModel.scrollToCaret(ScrollType.CENTER)
        close(OK_EXIT_CODE)
    }
}

internal fun collectJsonKeypaths(file: JsonFile): List<JsonKeypathDialog.KeypathEntry> =
    JsonKeypathCollector().collect(file)

private class JsonKeypathCollector {
    private val keypaths = mutableListOf<JsonKeypathDialog.KeypathEntry>()

    fun collect(file: JsonFile): List<JsonKeypathDialog.KeypathEntry> {
        when (val root = file.topLevelValue) {
            is JsonObject -> collectKeypaths(root, null)
            is JsonArray -> collectArrayKeypaths(root, null)
        }
        return keypaths
    }

    private fun collectKeypaths(obj: JsonObject, prefix: String?) {
        for (property in obj.propertyList) {
            val name = escapeKeypathSegment(property.name)
            val keypath = if (prefix == null) name else "$prefix.$name"
            keypaths.add(JsonKeypathDialog.KeypathEntry(keypath, property.textOffset))
            when (val value = property.value) {
                is JsonObject -> collectKeypaths(value, keypath)
                is JsonArray -> collectArrayKeypaths(value, keypath)
                else -> {}
            }
        }
    }

    private fun collectArrayKeypaths(array: JsonArray, prefix: String?) {
        array.valueList.forEachIndexed { index, value ->
            val keypath = if (prefix == null) "$index" else "$prefix.$index"
            keypaths.add(JsonKeypathDialog.KeypathEntry(keypath, value.textOffset))
            when (value) {
                is JsonObject -> collectKeypaths(value, keypath)
                is JsonArray -> collectArrayKeypaths(value, keypath)
                else -> {}
            }
        }
    }
}