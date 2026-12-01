# CAPRI DECK — Cyberpunk AI Deck (beta)

A neon-soaked desktop assistant for **macOS** and **Windows**, written in Java 21 (Swing, Microsoft Build of OpenJDK) and built with Maven.

**Status: 0.5.1-beta.** Only the setup wizard exists so far: it connects Capri to an AI provider.

## Capri on your desktop
After setup, Capri appears in the bottom-right corner of your screen: a transparent, always-on-top, gently animated character. Click her to open the console, right-click for the menu (open console / quit), drag to move her. Run the jar again any time to bring her back.

### Voice and personality
Capri speaks her replies aloud using your OS's built-in text-to-speech (macOS Samantha, Windows system voice) and shows a speech bubble. She chats (hello, jokes, small talk) and runs basic commands; "Hey Capri" is always listening while she is on screen. Right-click her to mute or **Choose voice** from any voice installed on your computer (on macOS, add more under System Settings > Accessibility > Spoken Content > System Voice > Manage Voices; Premium/Enhanced voices sound much more natural). Capri does not imitate any real person's voice.

### Using your own Capri art
The built-in Capri is an original drawing. This repo does not include official *Cyberpunk: Edgerunners* artwork (it is copyrighted by Studio Trigger / CD Projekt). To use art you have the right to use, right-click Capri and choose **Change Capri art...** to upload a PNG/JPG/GIF (transparent PNG works best). It's copied to `~/.capri/capri.png` (`%APPDATA%\Capri\capri.png` on Windows) and stays on your machine. **Reset to default art** brings back the built-in character.

*Capri Deck is an unofficial fan project, not affiliated with or endorsed by CD Projekt or Studio Trigger.*

## AI disclosure
This project was built with the assistance of AI (an AI coding agent), directed and published by Roky Henderson. It is beta software: review the code before trusting it with credentials.

## Basic mode (no AI)
Capri works without any AI provider. Choose "Skip" in setup, or just run:
```
java -jar target/capri-deck-0.5.1-beta.jar --shell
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
java -jar target/capri-deck-0.5.1-beta.jar
java -jar target/capri-deck-0.5.1-beta.jar --setup   # re-run setup
java -jar target/capri-deck-0.5.1-beta.jar --cli     # text-only mode, no UI (auto if headless)
java -jar target/capri-deck-0.5.1-beta.jar --voice   # say "Hey Capri" + a command
java -jar target/capri-deck-0.5.1-beta.jar --help
```

## Voice ("Hey Capri")
`--voice` listens on your microphone, fully offline, using [Vosk](https://alphacephei.com/vosk/) (Apache-2.0). The ~40 MB English model downloads on first run. Say **"Hey Capri, <command>"** and the command is printed. Grant microphone access to your terminal/Java on first use. Beta: commands are recognised but not yet sent to the connected AI.

## Roadmap
- Chat window with the connected provider
- OS keychain storage
- Native installers (jpackage)
- Copilot device-flow login

MIT licensed.
