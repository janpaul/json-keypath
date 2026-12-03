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

internal data class KeypathMatch(val element: PsiElement, val matchedSegments: Int)

internal fun findKeypath(file: JsonFile, parts: List<KeypathSegment>): KeypathMatch {
    var closest: PsiElement = file.topLevelValue ?: file
    for ((index, part) in parts.withIndex()) {
        val container = if (closest is JsonProperty) closest.value else closest
        closest = when (part) {
            is KeypathSegment.Property -> (container as? JsonObject)?.findProperty(part.name)
            is KeypathSegment.Index -> (container as? JsonArray)?.valueList?.getOrNull(part.index)
        } ?: return KeypathMatch(closest, index)
    }
    return KeypathMatch(closest, parts.size)
}
