<p align="center"><img src="art/ctrlkee_logo.svg" alt="CtrlKee" width="520"></p>

**Swipe fast. Fill safe.**

## Features
- Swipe typing (needs a one-time step, see "Turn on swipe typing" below)
- Telugu in English letters ("Tenglish"): add the language "Telugu (English letters)" in Languages & Layouts
- One-time codes (OTP) from SMS and email shown as a tappable chip above the keys (in the separate `-otp` build, see below)
- Next-word prediction and autocorrect
- Clipboard history: the last 100 copied texts and images, kept after pasting; pin the ones you want to keep forever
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

## Turn on swipe typing
Google's gesture library can't be bundled in an open-source app, so load it once: CtrlKee Settings → **Advanced** → **Load gesture typing library** → pick the library file for your phone (arm64 libraries are in the [OpenBoard project](https://github.com/erkserkserks/openboard)). After that a **Gesture Typing** entry appears in the main settings list and swipe typing works.

## Telugu in English letters
Settings → Languages & Layouts → search "Telugu" → switch on **Telugu (English letters)**. It uses a QWERTY layout and a bundled dictionary of Romanized Telugu, so "em chestunnav", "bagunnava", "ela unnav" are suggested and not auto-corrected. To also type English words in the same language, open that language and set **Multilingual typing** to English. The keyboard learns the words you type.

## Which APK do I install?
Each release has two APKs:
- **`CtrlKee-x.y.z.apk` (default).** Everything except the OTP chip. It declares no SMS or notification permissions, so it installs from anywhere (browser, WhatsApp, file manager). **Pick this one if you just want the keyboard, or if you send the APK to a friend.**
- **`CtrlKee-x.y.z-otp.apk`.** The same keyboard plus the OTP chip. It declares `RECEIVE_SMS` and a notification listener. Google Play Protect blocks apps with those permissions when they are installed from a browser, WhatsApp or a file manager in some countries (India included): "App blocked to protect your device". Install it over adb instead (`adb install CtrlKee-x.y.z-otp.apk`) or from a store. Both builds use the same signing key, so you can switch between them without losing data.

Neither build has the INTERNET permission.

## One-time codes (OTP)
Only in the `-otp` build. A chip with the code and where it came from appears first in the suggestion row. Tap it to type the code, long-press to copy it. Codes stay on the chip for 5 minutes. Message text is never saved or logged. The code itself is also added to the clipboard history as a pinned entry (so it is never cleared); turn this off with *Keep OTP codes in clipboard history*.
- **SMS (recommended):** Settings → Text correction → *Allow SMS access*. CtrlKee only asks for permission to *receive* SMS. It cannot read your inbox or send messages.
- **Email and other apps:** Settings → Text correction → *Allow notification access*. Android 15+ hides OTP text in notifications from apps like this, so use SMS access for text messages.
- **Sideloaded APK?** If Android greys these settings out: Settings → Apps → CtrlKee → ⋮ (top right) → **Allow restricted settings**, then try again.
- Turn it off any time with *OTP codes in suggestion bar*.

## Build
```
./gradlew :app:assembleDebug
```

## Credits and license
CtrlKee is a fork of [HeliBoard](https://github.com/HeliBorg/HeliBoard) (GPL-3.0), itself based on AOSP LatinIME. Licensed GPL-3.0-only. See the `LICENSE*` files.

The Telugu (English letters) dictionary is built from the [Dakshina dataset](https://github.com/google-research-datasets/dakshina) (Google Research, CC BY-SA 4.0) plus a hand-written list of chat phrases. The build scripts are in `tools/build_tenglish.py` and `tools/seed_tenglish.txt`. The `.dict` is made with `dicttool_aosp.jar` from [aosp-dictionaries](https://codeberg.org/Helium314/aosp-dictionaries).
