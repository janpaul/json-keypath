package net.elidon.jsonkeypath

import com.intellij.json.psi.JsonArray
import com.intellij.json.psi.JsonFile
import com.intellij.json.psi.JsonObject
import com.intellij.json.psi.JsonProperty
import com.intellij.json.psi.JsonValue
import com.intellij.psi.PsiElement

internal sealed interface KeypathSegment {
    data class Property(val name: String) : KeypathSegment
    data class Index(val index: Int) : KeypathSegment
}

internal fun keypathAt(file: JsonFile, offset: Int): List<KeypathSegment>? {
    var current: PsiElement? = file.findElementAt(offset) ?: return null
    val parts = mutableListOf<KeypathSegment>()
    while (current != null && current !is JsonFile) {
        when {
            current is JsonProperty -> parts.add(KeypathSegment.Property(current.name))
            current is JsonValue && current.parent is JsonArray -> {
                val index = (current.parent as JsonArray).valueList.indexOf(current)
                if (index >= 0) parts.add(KeypathSegment.Index(index))
            }
        }
        current = current.parent
    }
    return parts.asReversed().takeIf { it.isNotEmpty() }
}

internal fun formatKeypath(parts: List<KeypathSegment>): String = parts.joinToString(".") {
    when (it) {
        is KeypathSegment.Property -> escapeKeypathSegment(it.name)
        is KeypathSegment.Index -> it.index.toString()
    }
}

internal fun findKeypath(file: JsonFile, parts: List<KeypathSegment>): PsiElement? {
    if (parts.isEmpty()) return null
    var current: PsiElement = file.topLevelValue ?: return null
    for ((index, part) in parts.withIndex()) {
        current = when (part) {
            is KeypathSegment.Property -> (current as? JsonObject)?.findProperty(part.name) ?: return null
            is KeypathSegment.Index -> (current as? JsonArray)?.valueList?.getOrNull(part.index) ?: return null
        }
        if (index < parts.lastIndex) {
            current = (current as? JsonProperty)?.value ?: current
        }
    }
    return current
}
