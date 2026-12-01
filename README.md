<div align="center">

# CAPRI DECK

**A neon cyberpunk desktop companion for macOS and Windows.**
She lives in the corner of your screen, talks in a text box with chirpy blips, listens for "Hey Capri", and can be wired up to Claude, ChatGPT or GitHub Copilot.

[![build](https://github.com/rhhen122/capri-deck/actions/workflows/build.yml/badge.svg)](https://github.com/rhhen122/capri-deck/actions)
[![release](https://img.shields.io/github/v/release/rhhen122/capri-deck?include_prereleases&color=ff2a6d)](https://github.com/rhhen122/capri-deck/releases)
![java](https://img.shields.io/badge/Java-21-05d9e8)
![platforms](https://img.shields.io/badge/macOS%20%7C%20Windows-1b1d21)

[**Download**](https://github.com/rhhen122/capri-deck/releases/latest) · [Features](#features) · [Custom art](#custom-art) · [Build from source](#build-from-source)

<img src="docs/setup-art.png" alt="The Capri Look screen in the setup window, with eight pose slots" width="560">

</div>

> **Beta.** Expect rough edges. Capri Deck is an unofficial fan project, not affiliated with or endorsed by CD Projekt or Studio Trigger.

## Download

Get the latest from the [Releases page](https://github.com/rhhen122/capri-deck/releases/latest):

| Platform | File | Notes |
|---|---|---|
| macOS | `Capri-Deck-<version>-macOS.zip` | Unzip, drag **Capri Deck.app** to Applications. Not signed or notarised, so the first time: right-click the app, choose **Open**, then **Open** again. |
| Windows | `Capri-Deck-<version>-Setup.exe` | Installer with Start menu entry. If Windows SmartScreen warns, choose **More info > Run anyway** (the app isn't code-signed). |
| Windows | `Capri-Deck-<version>-Windows.zip` | Portable: unzip and run `Capri Deck.exe`. |
| Any | `capri-deck-<version>.jar` | Needs JDK 21. Run `java -jar capri-deck-<version>.jar`. |

The app bundles and the installer include their own Java, so you don't need to install anything else.

## Features

- **Setup wizard** with a custom neon top bar. Connect **Claude**, **ChatGPT** or **GitHub Copilot** (the key is tested before it's saved), or skip it for basic mode.
- **Desktop mascot.** Capri sits in the bottom-right corner: transparent, always on top, draggable. Click for the console, right-click for the menu.
- **Text box + blips.** Replies type out one letter at a time with a short synthesized chirp, like a visual novel, and she bounces while she talks. No audio files and no system voice. Mute it from the right-click menu.
- **"Hey Capri" voice commands**, fully offline via [Vosk](https://alphacephei.com/vosk/) (~40 MB model downloaded on first run).
- **Basic mode (no AI):** `help`, `time`, `date`, `open <app or url>`, `search <text>`, `about`, `quit`.
- **Eight poses you can customise**, with animation (below).
- **Text-only CLI** for terminals and headless machines.

## Custom art

The built-in Capri is an original drawing. This repo ships **no** official *Cyberpunk: Edgerunners* artwork, because it's copyrighted by Studio Trigger and CD Projekt. Bring images you have the right to use.

Set them in the setup window (**Customize art** on the last screen) or any time from right-click Capri > **Capri art**.

| Pose | When it shows |
|---|---|
| Hanging out | idle, and the fallback for any pose you haven't set |
| Talking | while her text box is typing |
| Getting tossed | while you drag her |
| Glitching | a brief glitch every 25-60 seconds |
| Napping | after 90 seconds of nobody interacting |
| Perching on your window | right-click > **Perch on a window (pose)** |
| Listening to your music | right-click > **Listening to music (pose)** |
| Happy | a moment after you click her |

- **Formats:** PNG, JPG, GIF (first frame only), and WebP, including animated WebP (every frame is used).
- **Animation:** select several files for one pose and they play in filename order at about 6 fps (up to 99 frames).
- **Sprite sheets:** pick one wide image and enter how many equal-width frames it holds, and she cuts it up.
- **Transparent PNGs** look best. Images scale to fit and keep their proportions.
- **Storage:** copied to `~/.capri/poses/` (`%APPDATA%\Capri\poses\` on Windows) and never leave your computer. **Reset all** restores the built-in character.

Perching and music are manual toggles for now. She doesn't yet detect your windows or what's playing.

## Providers

| Provider | Credential | Verified with |
|---|---|---|
| Claude (Anthropic) | API key | `GET /v1/models` |
| ChatGPT (OpenAI) | API key | `GET /v1/models` |
| GitHub Copilot | GitHub token | `GET /user` (token check only, chat comes later) |

Credentials are saved in `~/.capri/config.properties` (`%APPDATA%\Capri` on Windows) as a **plain file**, restricted to your user on macOS. OS keychain storage is planned.

## Command line

```
java -jar capri-deck.jar               # launch Capri (runs setup the first time)
java -jar capri-deck.jar --setup       # re-run setup
java -jar capri-deck.jar --shell       # basic mode, no AI, text only
java -jar capri-deck.jar --cli         # text-only mode (automatic when headless)
java -jar capri-deck.jar --voice       # say "Hey Capri" + a command
java -jar capri-deck.jar --about
java -jar capri-deck.jar --help
```

Voice needs microphone permission for Capri Deck (or your terminal). In this beta, recognised commands run as basic commands but aren't yet sent to the connected AI.

## Build from source

Requires JDK 21 (the [Microsoft Build of OpenJDK](https://learn.microsoft.com/java/openjdk/) is what it's developed with) and Maven.

```
mvn package
java -jar target/capri-deck-*.jar
```

Releases are built by GitHub Actions: pushing a tag like `v0.9.0-beta` builds the macOS app, the Windows installer and zip, and the jar, and attaches them to a pre-release.

## Known limitations

- Windows builds are produced by CI and haven't been tested by hand. Please report problems.
- The app isn't code-signed, so macOS Gatekeeper and Windows SmartScreen will warn.
- The mascot flicker fix (off-screen drawing, no window shadow) is confirmed on screenshots only. Tell me if she still flickers.
- Live microphone voice, the blip sound and some poses (dragged, happy) haven't been exercised on every machine.

## AI disclosure

This project was built with the assistance of an AI coding agent, directed and published by Roky Henderson. Review the code before trusting it with credentials.

## Roadmap

Chat window with the connected provider, keychain storage, Copilot device-flow login, automatic window perching and music detection.

## License

MIT. Capri is a character from *Cyberpunk: Edgerunners*; all rights belong to their owners.
