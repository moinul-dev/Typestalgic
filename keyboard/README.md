# Typestalgic Keyboard

**⬇ [Download the Android keyboard APK](https://github.com/moinul-dev/typestalgic/releases/latest/download/Typestalgic-Keyboard-2.0.apk)**

A real Android keyboard (IME) with round typewriter keys and synthesised
clack sounds — usable in WhatsApp, Facebook, Messenger, everywhere.
Worldwide languages: English (word suggestions), Bangla phonetic (`ami valo achi` → আমি ভালো আছি), Hindi phonetic, Arabic, Spanish, French AZERTY, German QWERTZ. Toolbar + feature drawer: clipboard history, emoji, stickers, GIFs, text editing, one-handed, floating, resize, undo, voice typing, translate.
Backspace works normally: tap deletes one character, hold repeats, hold
longer deletes word by word.

## Install

1. Download and install `Typestalgic-Keyboard-2.0.apk` (allow "Install from
   this source" if Android asks).
2. Open the **Typestalgic Keyboard** app.
3. Tap **1 · Keyboard chalu koro** → turn on Typestalgic Keyboard in system
   settings. (Android shows a warning for every keyboard app — normal.)
4. Tap **2 · Keyboard bachai koro** → select Typestalgic Keyboard.
5. Open WhatsApp and type. Tap the language key to cycle languages, ⊞ for all features.

## Features

- Round cream typewriter keys on a dark metal body, press animation,
  key-preview bubble
- Synthesised clack / space thock / backspace clunk / margin bell sounds
  (no audio files), volume + mute, optional vibration
- English QWERTY, shift + caps lock (double-tap shift), numbers/symbols
  layer (with ৳ and ।), emoji panel, clipboard paste chip
- Bangla phonetic: Banglish → Bangla composing with live suggestion +
  alternate, common-word dictionary (tomar = তোমার, dhonnobad = ধন্যবাদ),
  capitals for ট ড ণ ড় ঈ ঊ (Ta = টা)
- Themes: Dark Metal, Cream Paper, Red Ribbon · key sizes S/M/L
- **No internet permission** — nothing you type can leave the phone.
  No account, no ads, no analytics.

## Build

Android Studio or Gradle: `gradle :app:assembleRelease :app:bundleRelease`
(minSdk 24, targetSdk 35, no third-party dependencies).
Release signing reads `signing/keystore.properties` if present (gitignored,
never commit a keystore).

Transliterator tests (plain JVM, no JUnit):

```sh
javac -encoding UTF-8 -d /tmp/tk-test \
  app/src/main/java/com/moinul/typestalgic/keyboard/BanglaTransliterator.java \
  app/src/test/java/com/moinul/typestalgic/keyboard/TransliteratorTest.java
java -cp /tmp/tk-test com.moinul.typestalgic.keyboard.TransliteratorTest
```

Part of [Typestalgic](https://typestalgic.pages.dev) by Moinul Islam ·
[Moinul Studio](https://moinul-studio.pages.dev).
