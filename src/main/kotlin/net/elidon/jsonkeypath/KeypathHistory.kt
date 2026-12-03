package net.elidon.jsonkeypath

import com.intellij.ide.util.PropertiesComponent
import com.intellij.openapi.project.Project
import java.util.Base64

class KeypathHistory(private val project: Project) {

    companion object {
        private const val KEY = "net.elidon.jsonkeypath.history.v2"
        private const val MAX_SIZE = 10
        private const val SEPARATOR = "|||"
    }

    fun add(keypath: String) {
        val current = getAll().toMutableList()
        current.remove(keypath) // de-duplicate
        current.add(0, keypath) // most recent item at the top
        val trimmed = current.take(MAX_SIZE)
        PropertiesComponent.getInstance(project)
            .setValue(KEY, trimmed.joinToString(SEPARATOR) {
                Base64.getEncoder().encodeToString(it.toByteArray(Charsets.UTF_8))
            })
    }

    fun getAll(): List<String> {
        val raw = PropertiesComponent.getInstance(project).getValue(KEY) ?: return emptyList()
        if (raw.isEmpty()) return emptyList()
        return raw.split(SEPARATOR).map {
            String(Base64.getDecoder().decode(it), Charsets.UTF_8)
        }
    }
}