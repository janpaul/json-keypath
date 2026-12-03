<!-- Keep a Changelog guide -> https://keepachangelog.com -->

# JSON Keypath Navigator Changelog

## [Unreleased]

## [1.1.8] - 2026-12-03
### Changed
- Set the keypath navigation shortcut to Command+Shift+J on macOS and Ctrl+Alt+Shift+Y on Windows/Linux

## [1.1.7] - 2026-12-03
### Changed
- Replace a deprecated file-picker renderer factory scheduled for removal
- Replace deprecated smart-mode read action usage during JSON file search
- Avoid generating a call to the deprecated status bar presentation overload

## [1.1.6] - 2026-12-03
### Changed
- Correct Marketplace badge links and clarify navigation and status bar behavior in the documentation

## [1.1.5] - 2026-12-03
### Changed
- Remove unused template files and the deprecated DynamicBundle constructor usage

## [1.1.4] - 2026-12-03
### Added
- Navigate to the closest existing parent when a keypath is missing in the target JSON file
- Navigate to the same keypath in another JSON file, such as a translation for a different language

## [1.1.3] - 2026-12-03
### Added
- Copy the selected keypath directly from the navigation dialog

## [1.1.2] - 2026-12-03
### Added
- Escape dots and backslashes in property names to distinguish them from keypath separators

### Changed
- Reset navigation history when upgrading to avoid interpreting older ambiguous keypaths incorrectly

## [1.1.1] - 2026-12-03
### Fixed
- Show correct status bar keypaths for array elements, including nested arrays and primitive values
- Allow navigation through top-level JSON arrays

## [1.1.0] - 2026-12-03
### Changed
- Updated the minimum supported IntelliJ Platform version to 2026.3

## [1.0.0] - 2026-03-09
### Changed
- First stable release following successful private beta
- Dependency updates through Dependabot

## [0.0.1] - 2026-03-07
### Added
- Navigate to any JSON element by keypath using `Ctrl+Shift+K`
- Autocomplete dialog with live filtering of all keypaths in the current file
- Array support using numeric indices (e.g. `foo.items.0.name`)
- Status bar widget showing the keypath of the element under the cursor
- Click the status bar widget to copy the current keypath to the clipboard
- Navigation history — dialog remembers the last 10 used keypaths