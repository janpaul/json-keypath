package net.elidon.jsonkeypath

import com.intellij.json.psi.JsonFile
import com.intellij.notification.NotificationGroupManager
import com.intellij.notification.NotificationType
import com.intellij.openapi.actionSystem.ActionUpdateThread
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.application.ReadAction
import com.intellij.openapi.fileEditor.OpenFileDescriptor
import com.intellij.openapi.progress.ProgressManager
import com.intellij.openapi.project.DumbService
import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.DialogWrapper
import com.intellij.openapi.ui.Messages
import com.intellij.openapi.util.text.StringUtil
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.psi.PsiDocumentManager
import com.intellij.psi.PsiManager
import com.intellij.psi.search.FilenameIndex
import com.intellij.psi.search.GlobalSearchScope
import com.intellij.ui.SimpleListCellRenderer
import com.intellij.ui.components.JBList
import com.intellij.ui.components.JBScrollPane
import com.intellij.ui.components.JBTextField
import java.awt.BorderLayout
import java.awt.Dimension
import java.awt.event.KeyAdapter
import java.awt.event.KeyEvent
import javax.swing.DefaultListModel
import javax.swing.JComponent
import javax.swing.JLabel
import javax.swing.JList
import javax.swing.JPanel
import javax.swing.ListSelectionModel
import javax.swing.event.DocumentEvent
import javax.swing.event.DocumentListener

class GoToKeypathInAnotherFileAction : AnAction() {
    override fun update(event: AnActionEvent) {
        event.presentation.isEnabled = event.project != null &&
            event.getData(CommonDataKeys.EDITOR) != null &&
            event.getData(CommonDataKeys.PSI_FILE) is JsonFile
    }

    override fun getActionUpdateThread() = ActionUpdateThread.BGT

    override fun actionPerformed(event: AnActionEvent) {
        val project = event.project ?: return
        val editor = event.getData(CommonDataKeys.EDITOR) ?: return
        val file = event.getData(CommonDataKeys.PSI_FILE) as? JsonFile ?: return
        val source = file.virtualFile ?: return
        PsiDocumentManager.getInstance(project).commitAllDocuments()
        val path = keypathAt(file, editor.caretModel.offset)
        if (path == null) {
            Messages.showInfoMessage(project, "Place the caret on a JSON key or value first.", "Same JSON Keypath")
            return
        }

        if (DumbService.isDumb(project)) {
            Messages.showInfoMessage(project, "Wait for indexing to finish before searching for JSON files.", "Same JSON Keypath")
            return
        }
        var files: List<VirtualFile> = emptyList()
        val completed = ProgressManager.getInstance().runProcessWithProgressSynchronously({
            files = findTargetJsonFiles(project, source)
        }, "Finding JSON Files", true, project)
        if (!completed || project.isDisposed) return
        if (files.isEmpty()) {
            Messages.showInfoMessage(project, "No other JSON files were found.", "Same JSON Keypath")
            return
        }
        val dialog = JsonTargetFileDialog(project, files, formatKeypath(path))
        if (!dialog.showAndGet()) return
        val target = dialog.selectedFile ?: return
        PsiDocumentManager.getInstance(project).commitAllDocuments()
        val targetFile = if (target.isValid) PsiManager.getInstance(project).findFile(target) as? JsonFile else null
        if (targetFile == null) {
            Messages.showErrorDialog(project, "The selected file is no longer available as a JSON file.", "Same JSON Keypath")
            return
        }
        val match = findKeypath(targetFile, path)
        OpenFileDescriptor(project, target, match.element.textOffset).navigate(true)
        if (match.matchedSegments < path.size) {
            val requested = StringUtil.escapeXmlEntities(formatKeypath(path))
            val fileName = StringUtil.escapeXmlEntities(target.name)
            val destination = if (match.matchedSegments == 0) {
                "the root"
            } else {
                "the closest parent <code>${StringUtil.escapeXmlEntities(formatKeypath(path.take(match.matchedSegments)))}</code>"
            }
            NotificationGroupManager.getInstance().getNotificationGroup("JSON Keypath")
                .createNotification(
                    "Keypath <code>$requested</code> was not found in $fileName. Navigated to $destination.",
                    NotificationType.INFORMATION
                ).notify(project)
        }
    }
}

internal fun findTargetJsonFiles(project: Project, source: VirtualFile): List<VirtualFile> {
    val readAction = ReadAction.nonBlocking<List<VirtualFile>> {
        val siblings = source.parent?.children?.asSequence()
            ?.filter { !it.isDirectory && it.extension.equals("json", ignoreCase = true) }
            ?.toList().orEmpty()
        val indexed = FilenameIndex.getAllFilesByExt(project, "json", GlobalSearchScope.projectScope(project))
        (siblings + indexed).asSequence()
            .filter {
                ProgressManager.checkCanceled()
                it != source && it.isValid
            }
            .distinct()
            .sortedWith(compareBy<VirtualFile> { it.parent != source.parent }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.path })
            .toList()
    }.inSmartMode(project)
    val indicator = ProgressManager.getInstance().progressIndicator
    return (if (indicator == null) readAction else readAction.wrapProgress(indicator)).executeSynchronously()
}

internal class JsonTargetFileDialog(project: Project, private val files: List<VirtualFile>, keypath: String) :
    DialogWrapper(project) {

    private val search = JBTextField()
    private val model = DefaultListModel<VirtualFile>()
    private val list = JBList(model)
    private val pathLabel = JLabel("Keypath: $keypath")
    val selectedFile: VirtualFile? get() = list.selectedValue

    init {
        title = "Same JSON Keypath in Another File"
        search.emptyText.text = "Filter by filename or path"
        init()
        updateList("")
    }

    override fun createCenterPanel(): JComponent {
        val panel = JPanel(BorderLayout(0, 8))
        panel.preferredSize = Dimension(600, 350)
        val top = JPanel(BorderLayout(0, 8))
        top.add(pathLabel, BorderLayout.NORTH)
        top.add(search, BorderLayout.CENTER)
        panel.add(top, BorderLayout.NORTH)
        list.selectionMode = ListSelectionModel.SINGLE_SELECTION
        list.cellRenderer = object : SimpleListCellRenderer<VirtualFile>() {
            override fun customize(list: JList<out VirtualFile>, value: VirtualFile, index: Int, selected: Boolean, hasFocus: Boolean) {
                text = value.path
            }
        }
        list.addListSelectionListener { isOKActionEnabled = selectedFile != null }
        panel.add(JBScrollPane(list), BorderLayout.CENTER)
        search.document.addDocumentListener(object : DocumentListener {
            override fun insertUpdate(e: DocumentEvent) = updateList(search.text)
            override fun removeUpdate(e: DocumentEvent) = updateList(search.text)
            override fun changedUpdate(e: DocumentEvent) = updateList(search.text)
        })
        search.addKeyListener(object : KeyAdapter() {
            override fun keyPressed(e: KeyEvent) {
                if (e.keyCode == KeyEvent.VK_DOWN && selectedFile != null) {
                    list.requestFocusInWindow()
                    e.consume()
                }
            }
        })
        list.addMouseListener(object : java.awt.event.MouseAdapter() {
            override fun mouseClicked(e: java.awt.event.MouseEvent) {
                val index = list.locationToIndex(e.point)
                if (e.clickCount == 2 && index >= 0 && list.getCellBounds(index, index).contains(e.point)) {
                    doOKAction()
                }
            }
        })
        return panel
    }

    override fun getPreferredFocusedComponent(): JComponent = search

    private fun updateList(filter: String) {
        model.clear()
        files.filter { it.path.contains(filter, ignoreCase = true) }.forEach(model::addElement)
        if (!model.isEmpty) list.selectedIndex = 0
        isOKActionEnabled = selectedFile != null
    }
}
