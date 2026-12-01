# CAPRI DECK — Cyberpunk AI Deck (beta)

A neon-soaked desktop assistant for **macOS** and **Windows**, written in Java 21 (Swing, Microsoft Build of OpenJDK) and built with Maven.

**Status: 0.8.1-beta.** Only the setup wizard exists so far: it connects Capri to an AI provider.

## Capri on your desktop
After setup, Capri appears in the bottom-right corner of your screen: a transparent, always-on-top, gently animated character. Click her to open the console, right-click for the menu (open console / quit), drag to move her. Run the jar again any time to bring her back.

### Text box + blips (no voice)
Capri "talks" like a visual-novel / Undertale character: her replies type out in a neon text box, each letter plays a short synthesized blip (generated in code, no audio files), and she bounces while she talks. She chats (hello, jokes, small talk) and runs basic commands. "Hey Capri" is listened for while she's on screen. Right-click her to mute the blips.

### Using your own Capri art (poses + animations)
The built-in Capri is an original drawing. This repo does not include official *Cyberpunk: Edgerunners* artwork (copyrighted by Studio Trigger / CD Projekt). Add art you have the right to use:

Set images for each pose in the setup window (**Customize art** on the last screen) or any time via right-click Capri > **Capri art**:

| Pose | Shown when |
|---|---|
| Idle | standing around (also the fallback for any missing pose) |
| Talking | her text box is typing |
| Being dragged | you drag her around the screen |
| Happy | right after you click her |

Accepted formats: PNG, JPG, GIF (first frame only), WebP (animated WebP plays all its frames). Select **several images** for a pose to make a flipbook animation, or pick **one wide sprite sheet** and enter how many equal-width frames it holds and she'll cut it up for you (~6 fps, played in filename order). Images are copied to `~/.capri/poses/` (`%APPDATA%\Capri\poses\` on Windows) as `idle_1.png`, `idle_2.png`, ... and never leave your machine. **Reset all art to default** restores the built-in character. Transparent PNGs look best.

*Capri Deck is an unofficial fan project, not affiliated with or endorsed by CD Projekt or Studio Trigger.*

## AI disclosure
This project was built with the assistance of AI (an AI coding agent), directed and published by Roky Henderson. It is beta software: review the code before trusting it with credentials.

## Basic mode (no AI)
Capri works without any AI provider. Choose "Skip" in setup, or just run:
```
java -jar target/capri-deck-0.8.1-beta.jar --shell
```
Commands: `help`, `time`, `date`, `open <app or url>`, `search <text>`, `about`, `quit`. The same commands work by voice: "Hey Capri, open calculator".

## Providers
| Provider | Credential | Verified via |
|---|---|---|
| Claude (Anthropic) | API key | `GET /v1/models` |
| ChatGPT (OpenAI) | API key | `GET /v1/models` |
| GitHub Copilot | GitHub token | `GET /user` |

> Beta note: credentials are saved to `~/.capri/config.properties` (`%APPDATA%\Capri` on Windows), chmod 600 on macOS. OS keychain storage is planned. For Copilot, the token is only validated as a GitHub token; chat support comes later.

## Run
Requires JDK 21 (Microsoft Build of OpenJDK recommended).

```
mvn package
java -jar target/capri-deck-0.8.1-beta.jar
java -jar target/capri-deck-0.8.1-beta.jar --setup   # re-run setup
java -jar target/capri-deck-0.8.1-beta.jar --cli     # text-only mode, no UI (auto if headless)
java -jar target/capri-deck-0.8.1-beta.jar --voice   # say "Hey Capri" + a command
java -jar target/capri-deck-0.8.1-beta.jar --help
```

## Voice ("Hey Capri")
`--voice` listens on your microphone, fully offline, using [Vosk](https://alphacephei.com/vosk/) (Apache-2.0). The ~40 MB English model downloads on first run. Say **"Hey Capri, <command>"** and the command is printed. Grant microphone access to your terminal/Java on first use. Beta: commands are recognised but not yet sent to the connected AI.

## Roadmap
- Chat window with the connected provider
- OS keychain storage
- Native installers (jpackage)
- Copilot device-flow login

MIT licensed.
