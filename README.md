<div align="center">

<img src="docs/icon.jpeg" alt="RASHADOOZ BOARD logo" width="180">

# RASHADOOZ BOARD

**A fast, lightweight, offline Android keyboard built for developers.**

[![Build APK](https://github.com/omar-rashadooz/rashadooz-board/actions/workflows/build.yml/badge.svg)](https://github.com/omar-rashadooz/rashadooz-board/actions/workflows/build.yml)
![Platform](https://img.shields.io/badge/platform-Android%207.0%2B-blue)
![Language](https://img.shields.io/badge/language-Java-orange)
![License](https://img.shields.io/badge/license-MIT-green)

[Download](https://github.com/omar-rashadooz/rashadooz-board/releases) · [Report a bug](https://github.com/omar-rashadooz/rashadooz-board/issues)

</div>

---

## Why

Most phone keyboards are made for chatting. Writing code or using a terminal on them means constantly switching pages to find a brace, a pipe or an arrow key. RASHADOOZ BOARD keeps those keys one touch away, and it never rewrites what you type.

## Features

| Area | What you get |
|---|---|
| Developer keys | Symbol row, number row, long press or swipe down for extra symbols |
| Terminal keys | Esc, Tab, Ctrl, Alt, arrows, Home, End, PgUp, PgDn, Del |
| Languages | English and Arabic, switched with one key |
| Suggestions | Programming keywords and your own words, with no autocorrect |
| Clipboard | History with pinning; unpinned items expire after 72 hours |
| Editing | Optional auto close for `(`, `[` and `{` |
| Appearance | Navy, Dark, Light and Matrix themes; adjustable height and text size |
| Lightweight | Plain Java, no third-party libraries |

## Installation

1. Download the APK from the [Releases](https://github.com/omar-rashadooz/rashadooz-board/releases) page.
2. Install it, allowing installation from your browser or file manager if Android asks.
3. Open **RASHADOOZ BOARD** and tap **Enable keyboard**.
4. Tap **Choose keyboard** and select it.

Android shows a standard warning when you enable any third-party keyboard.

## Usage

| Action | How |
|---|---|
| Type the small symbol on a key | Long press, or swipe down |
| Caps lock | Tap Shift twice |
| Shortcut such as Ctrl+C | Tap Ctrl, then the letter (English layout) |
| Switch language | Tap the language key in the bottom row |
| Resize the keyboard | Tap **Size** |
| Clipboard history | Tap **Clip** |
| Settings | Tap the gear key |

Support for Ctrl and Alt shortcuts depends on the app you are typing in.

## Privacy

- The app does not request the internet permission.
- Clipboard history and learned words stay in the app's private storage. They are not encrypted by the app.
- Text that another app marks as sensitive is not saved. Not every app does this, so you can delete clips or turn history off.
- Suggestions and learning are disabled in password fields. Some terminals identify themselves the same way.

## Building

The APK is built by GitHub Actions, so Android Studio is not required.

To build your own fork, add two repository secrets under **Settings > Secrets and variables > Actions**:

| Secret | Value |
|---|---|
| `KEYSTORE_B64` | Your PKCS12 keystore (key alias `board`), Base64 encoded |
| `KEY_PASS` | The keystore password |

Then push a commit and download the APK from the workflow run.

To build locally you need JDK 17, Android SDK 35 and Gradle 8.9:

```bash
gradle assembleDebug
```

## Project structure

```
app/src/main/java/com/rashadooz/board/
├── KeyboardService.java   Input method service: text, clipboard, suggestions
├── KeyboardView.java      Layouts, drawing and touch handling
├── MainActivity.java      Setup and settings screen
├── Clips.java             Clipboard history
└── Words.java             Word suggestions
```

## Roadmap

- Swipe on the space bar to move the cursor
- Code snippets
- Release build

## Contributing

Issues and pull requests are welcome. Please keep the project small, offline and free of third-party libraries.

## License

Released under the [MIT License](LICENSE).

## Author

**Omar** — [@omar-rashadooz](https://github.com/omar-rashadooz)
