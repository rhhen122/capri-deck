# CAPRI DECK — Cyberpunk AI Deck (beta)

A neon-soaked desktop assistant for **macOS** and **Windows**, written in Java 21 (Swing, Microsoft Build of OpenJDK) and built with Maven.

**Status: 0.1.0-beta.** Only the setup wizard exists so far: it connects Capri to an AI provider.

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
java -jar target/capri-deck-0.1.0-beta.jar
java -jar target/capri-deck-0.1.0-beta.jar --setup   # re-run setup
```

## Roadmap
- Chat window with the connected provider
- OS keychain storage
- Native installers (jpackage)
- Copilot device-flow login

MIT licensed.
