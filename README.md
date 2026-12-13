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
| Layout | Two-page mode with bigger keys (default), or a computer-style one-page layout |
| Terminal keys | Esc, Tab, Ctrl, Alt, arrows, Home, End, PgUp, PgDn, Del |
| Languages | English and Arabic with Arabic numerals, switched with one key |
| Suggestions | Your learned words, programming keywords and the 5000 most common English and Arabic words, with no autocorrect |
| Emoji | Every Unicode emoji in 9 groups, with a Recent tab; emoji your phone cannot draw are hidden |
| Next word | Suggests the next word from the order you write in |
| Learned words | A settings screen to view, edit, remove and add your own words |
| Clipboard | History with pinning; unpinned items expire after 72 hours; optional pinning of everything you copy |
| Password manager | Save platform, username or email, and password; fill them from the keyboard |
| Editing | Optional auto close for `(`, `[` and `{` |
| Appearance | Style Dark (default), Navy, Dark, Light and Matrix themes; height and text size from 80% to 200% |
| Feedback | A small bubble animation on long press, plus optional vibration |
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
| Type the Shift character on a key | Long press (a bubble confirms it), swipe down, or tap Shift first |
| Symbols, arrows, Esc and Tab | Tap **?123** (two-page mode) |
| F1-F12 | Tap **?123**, then **Fn** (two-page mode) |
| Change layout mode | Settings, then **Two pages** |
| Caps lock | Tap Caps (one-page mode) |
| Shortcut such as Ctrl+C | Tap Ctrl, then the letter (English layout) |
| Switch language | Tap the language key in the bottom row |
| Resize the keyboard | Tap **Size** (on the Fn page in two-page mode) |
| Clipboard history | Tap **Clip** |
| Delete a learned word | Long press its suggestion slot and confirm |
| Emoji | Tap **Emo** |
| Accept a suggestion | Tap it; a space is added after it (can be turned off in settings) |
| Edit learned words | Settings, then **Learned words** |
| Saved logins | Tap **Pass** |
| Settings | Tap the gear key |

Support for Ctrl and Alt shortcuts depends on the app you are typing in.

## Password manager

1. Set a screen lock on your device.
2. Tap **Pass**, unlock, and add an entry.
3. Return to the login field and tap **Pass** again to fill the username or password.

Entries are encrypted with a key held in Android Keystore, and the list stays unlocked for two minutes. This feature has not been independently security reviewed and has no backup. Uninstalling the app deletes all entries.

## Privacy

- The app does not request the internet permission.
- Clipboard history and learned words stay in the app's private storage. They are not encrypted by the app.
- Text that another app marks as sensitive is not saved. Not every app does this, so you can delete clips or turn history off.
- Learned words are stored only on the device, and you can edit or delete them at any time.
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
KEYSTORE_FILE=/path/to/key.p12 KEY_PASS=your-password gradle assembleRelease
```

## Project structure

```
app/src/main/java/com/rashadooz/board/
├── KeyboardService.java   Input method service: text, clipboard, suggestions
├── KeyboardView.java      Layouts, drawing and touch handling
├── MainActivity.java      Setup and settings screen
├── Clips.java             Clipboard history
├── Words.java             Word suggestions and learned words
├── WordsActivity.java     Learned words screen
├── Vault.java             Encrypted password storage
└── VaultActivity.java     Password manager screen

app/src/main/assets/
├── emoji.txt              All Unicode emoji, one line per group
├── words_en.txt           5000 common English words
└── words_ar.txt           5000 common Arabic words
```

## Roadmap

- Swipe on the space bar to move the cursor
- Code snippets

## Contributing

Issues and pull requests are welcome. Please keep the project small, offline and free of third-party libraries.

## License

Released under the [MIT License](LICENSE).

## Acknowledgements

The English and Arabic word lists are derived from [wordfreq](https://github.com/rspeer/wordfreq) by Robyn Speer, shared under CC BY-SA 4.0. See [NOTICE.md](NOTICE.md) for details.

The emoji list comes from [unicode-emoji-json](https://github.com/muan/unicode-emoji-json) (MIT). See [NOTICE.md](NOTICE.md).

## Author

**Omar** — [@omar-rashadooz](https://github.com/omar-rashadooz)
