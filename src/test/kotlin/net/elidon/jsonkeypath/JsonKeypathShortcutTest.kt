package net.elidon.jsonkeypath

import com.intellij.openapi.actionSystem.KeyboardShortcut
import com.intellij.openapi.keymap.KeymapManager
import com.intellij.testFramework.fixtures.BasePlatformTestCase
import javax.swing.KeyStroke

class JsonKeypathShortcutTest : BasePlatformTestCase() {
    fun testDefaultAndMacKeymaps() {
        val manager = KeymapManager.getInstance()
        val actionId = "JsonKeypath.Navigate"
        val defaultShortcut = KeyboardShortcut(KeyStroke.getKeyStroke("control alt shift Y"), null)
        val macShortcut = KeyboardShortcut(KeyStroke.getKeyStroke("shift meta J"), null)

        assertTrue(manager.getKeymap("\$default")!!.getShortcuts(actionId).contains(defaultShortcut))
        for (name in listOf("Mac OS X", "Mac OS X 10.5+")) {
            val shortcuts = manager.getKeymap(name)!!.getShortcuts(actionId)
            assertTrue("$name should include the macOS shortcut", shortcuts.contains(macShortcut))
            assertFalse("$name should not inherit the Windows/Linux shortcut", shortcuts.contains(defaultShortcut))
        }
    }
}
