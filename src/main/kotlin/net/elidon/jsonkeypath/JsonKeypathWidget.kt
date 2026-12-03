package net.elidon.jsonkeypath

import com.intellij.json.psi.JsonFile
import com.intellij.openapi.editor.event.CaretEvent
import com.intellij.openapi.editor.event.CaretListener
import com.intellij.openapi.fileEditor.FileEditorManager
import com.intellij.openapi.fileEditor.FileEditorManagerEvent
import com.intellij.openapi.fileEditor.FileEditorManagerListener
import com.intellij.openapi.project.Project
import com.intellij.openapi.wm.StatusBar
import com.intellij.openapi.wm.StatusBarWidget
import com.intellij.openapi.wm.StatusBarWidgetFactory
import com.intellij.psi.PsiDocumentManager
import java.awt.Component
import java.awt.event.MouseEvent

class JsonKeypathWidgetFactory : StatusBarWidgetFactory {
    override fun getId() = "JsonKeypathWidget"
    override fun getDisplayName() = "JSON Keypath"
    override fun createWidget(project: Project) = JsonKeypathWidget(project)
    override fun disposeWidget(widget: StatusBarWidget) = widget.dispose()
    override fun isAvailable(project: Project) = true
    override fun canBeEnabledOn(statusBar: StatusBar) = true
}

class JsonKeypathWidget(private val project: Project) :
    StatusBarWidget, StatusBarWidget.TextPresentation {

    private var statusBar: StatusBar? = null
    private var currentKeypath: String = ""
    private var caretListener: CaretListener? = null

    override fun ID() = "JsonKeypathWidget"
    override fun getPresentation() = this
    override fun getText() = currentKeypath
    override fun getTooltipText() = "JSON Keypath at cursor"
    override fun getAlignment() = Component.LEFT_ALIGNMENT

    override fun getClickConsumer() = com.intellij.util.Consumer<MouseEvent> {
        if (currentKeypath.isNotEmpty()) {
            val clipboard = java.awt.Toolkit.getDefaultToolkit().systemClipboard
            val selection = java.awt.datatransfer.StringSelection(currentKeypath)
            clipboard.setContents(selection, selection)

            com.intellij.notification.NotificationGroupManager.getInstance()
                .getNotificationGroup("JSON Keypath")
                .createNotification("Copied: <b>$currentKeypath</b>", com.intellij.notification.NotificationType.INFORMATION)
                .notify(project)
        }
    }

    override fun install(statusBar: StatusBar) {
        this.statusBar = statusBar

        val listener = object : CaretListener {
            override fun caretPositionChanged(event: CaretEvent) = onCaretMoved(event)
        }
        caretListener = listener

        // Listen to editor tab switches
        project.messageBus.connect().subscribe(
            FileEditorManagerListener.FILE_EDITOR_MANAGER,
            object : FileEditorManagerListener {
                override fun selectionChanged(event: FileEditorManagerEvent) {
                    updateFromCurrentEditor()
                }
            }
        )

        updateFromCurrentEditor()
    }

    private fun onCaretMoved(event: CaretEvent) {
        val editor = event.editor
        val psiFile = PsiDocumentManager.getInstance(project)
            .getPsiFile(editor.document) as? JsonFile ?: run {
            currentKeypath = ""
            statusBar?.updateWidget(ID())
            return
        }
        val offset = event.caret?.offset ?: return
        currentKeypath = resolveKeypath(psiFile, offset)
        statusBar?.updateWidget(ID())
    }

    private fun updateFromCurrentEditor() {
        val editor = FileEditorManager.getInstance(project).selectedTextEditor ?: run {
            currentKeypath = ""
            statusBar?.updateWidget(ID())
            return
        }

        // Attach caret listener to current editor
        caretListener?.let { editor.caretModel.addCaretListener(it) }

        val psiFile = PsiDocumentManager.getInstance(project)
            .getPsiFile(editor.document) as? JsonFile ?: run {
            currentKeypath = ""
            statusBar?.updateWidget(ID())
            return
        }

        currentKeypath = resolveKeypath(psiFile, editor.caretModel.offset)
        statusBar?.updateWidget(ID())
    }

    internal fun resolveKeypath(file: JsonFile, offset: Int): String {
        return keypathAt(file, offset)?.let(::formatKeypath) ?: ""
    }

    override fun dispose() {
        caretListener?.let {
            FileEditorManager.getInstance(project).selectedTextEditor
                ?.caretModel?.removeCaretListener(it)
        }
        statusBar = null
    }
}