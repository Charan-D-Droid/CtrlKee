<p align="center"><img src="art/ctrlkee_logo.svg" alt="CtrlKee" width="520"></p>

**Swipe fast. Fill safe.**

## Features
- Swipe typing (load the gesture library: Settings → Text correction / Gesture typing → load library)
- Next-word prediction and autocorrect
- Clipboard history
- Emoji
- Themes
- One-handed and split modes
- Ctrl key in the bottom row
- KeePassDX login suggestions above the keys
- No internet permission

## Password suggestions setup
1. Install KeePassDX from its [releases page](https://github.com/Kunzisoft/KeePassDX/releases).
2. Open your `.kdbx` database. It's the same file KeePassXC uses, so sync it with Syncthing or a cloud drive.
3. In KeePassDX: Settings → Form filling → set it as the autofill / credential provider service.
4. In Chrome: Settings → Autofill services → "Autofill using another service" (Firefox works natively).
5. Give each entry a `URL` (websites) or `AndroidApp` field (apps) so it is matched automatically.

Chips need Android 11+. Older Android shows KeePassDX's popup. CtrlKee never reads your database or holds secrets.

## Build
```
./gradlew :app:assembleDebug
```

## Credits and license
CtrlKee is a fork of [HeliBoard](https://github.com/HeliBorg/HeliBoard) (GPL-3.0), itself based on AOSP LatinIME. Licensed GPL-3.0-only. See the `LICENSE*` files.
