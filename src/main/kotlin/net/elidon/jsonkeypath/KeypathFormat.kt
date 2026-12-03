package net.elidon.jsonkeypath

internal fun escapeKeypathSegment(name: String): String =
    name.replace("\\", "\\\\").replace(".", "\\.")
