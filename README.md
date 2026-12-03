# JSON Keypath Navigator

![Build](https://github.com/janpaul/json-keypath/workflows/Build/badge.svg)
[![Version](https://img.shields.io/jetbrains/plugin/v/30577.svg)](https://plugins.jetbrains.com/plugin/30577-json-keypath-navigator)
[![Downloads](https://img.shields.io/jetbrains/plugin/d/30577.svg)](https://plugins.jetbrains.com/plugin/30577-json-keypath-navigator)

Navigate deeply nested JSON files with ease using dot-separated keypaths.

Requires IntelliJ Platform 2026.3 or later.

<!-- Plugin description -->
Navigate to any element in a JSON file using a dot-separated keypath like `foo.bar.baz` — think XPath, but for JSON.

### Features

- **Navigate by keypath** — open the keypath dialog via `⌘+Shift+J` on macOS, `Ctrl+Alt+Shift+Y` on Windows/Linux, or `Navigate → Go to JSON Keypath`; type to filter the list, then select a result to navigate to it. Shortcuts can be customized in IDE keymap settings
- **Jump between JSON files** — put the caret on a key or value and use `Navigate → Same JSON Keypath in Another File` to find the corresponding path in another file; search project JSON files by name or path, with files in the same directory first. If the full path is missing, jump to its closest existing parent (or the file root) instead. Assign a shortcut in IDE keymap settings if desired
- **Autocomplete** — the dialog shows all available keypaths in the current file with live filtering as you type
- **Array support** — navigate into arrays, including nested and top-level arrays, using numeric indices, e.g. `foo.items.0.name`
- **Keys with dots** — escape dots and backslashes in property names: `first\.name` refers to the key `first.name`, and `a\\b` to the key `a\b`
- **Status bar widget** — shows the keypath of the JSON element under your cursor when available
- **Copy to clipboard** — click the status bar widget to copy the current keypath, or select a keypath in the dialog and click **Copy Keypath**
- **History** — the dialog remembers your last 10 navigations

<!-- Plugin description end -->

## Installation

- Using the IDE built-in plugin system:

  <kbd>Settings/Preferences</kbd> > <kbd>Plugins</kbd> > <kbd>Marketplace</kbd> > <kbd>Search for "JSON Keypath Navigator"</kbd> > <kbd>Install</kbd>

- Manually:

  Download the [latest release](https://github.com/janpaul/json-keypath/releases/latest) and install via
  <kbd>Settings/Preferences</kbd> > <kbd>Plugins</kbd> > <kbd>⚙️</kbd> > <kbd>Install plugin from disk...</kbd>

---
Plugin based on the [IntelliJ Platform Plugin Template](https://github.com/JetBrains/intellij-platform-plugin-template).