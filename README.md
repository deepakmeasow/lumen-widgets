# Lumen Widgets — AI Context Widgets for Android

**Lumen Widgets** blends the aesthetic craft of top paid Android widget packs (Material You, Frosted Glass, Obsidian Mono, Editorial Paper, Aurora Glow, and AMOLED Stealth) with **Gemini Interactions API v1** synthesis.

Describe what you want in plain English — Lumen reads your **opt-in notifications, system settings, Calendar Provider, MediaSession, Usage Stats, custom REST/App JSON APIs, and public Tasker/MacroDroid Intent Bridge** to populate crisp, responsive **Jetpack Glance** home-screen widgets.

## Highlights

- **5 Responsive Jetpack Glance Widgets**: `4×1 Smart Pill`, `2×2 Hero Square`, `4×2 Daily Brief`, `4×3 Bento Command Hub`, and `4×2 Focus Stack`.
- **6 Paid-Grade Design Themes**: Material You, Frosted Glass, Obsidian Mono, Editorial Paper, Aurora Glow, and AMOLED Stealth.
- **10 Curated Starter Presets**: Morning Executive Brief, Bento Command Hub, Deep Focus Radar, At a Glance Pill, Nightstand Companion, Editorial Paper Digest, DevOps & Build Monitor, Creator Media Studio, Smart Home & Automation, and Tactile Device Diagnostics.
- **Gemini Interactions API v1 (`store: false`)**:
  - Endpoint: `https://generativelanguage.googleapis.com/v1/interactions`
  - Default model: `gemini-4-hydrogen` (selectable: `gemini-3.5-flash-lite`, `gemini-3.1-flash-lite`, `gemini-4-neon`)
  - Structured JSON output via `response_format` (`type: "text"`, `mime_type: "application/json"`)
  - Hardware-backed **Android Keystore AES-256-GCM** API key storage (BYOK)
  - Full **on-device local context synthesizer** fallback so widgets work immediately without an API key
- **Privacy First by Design**:
  - Built-in local **OTP / 2FA / card / bearer token / email scrubber** before storage or transmission
  - **Context JSON Inspector** inside the **Sources** tab to inspect exact payloads sent to Gemini
  - Zero ads, zero trackers, zero developer backend
- **Smart Token & Battery Guardrails**:
  - SHA-256 context diff hashing skips redundant Gemini requests when nothing changed
  - Battery-aware WorkManager scheduling (15m / 30m / 1h / 3h / 6h)
  - Portable JSON preset export/import (secrets excluded)

## Public Intent Bridge (Tasker / MacroDroid / Automate / ADB)

Third-party apps and automation tools can push structured context straight into Lumen and trigger a refresh:

```bash
adb shell am broadcast \
  -a app.lumen.widgets.ACTION_PUSH_CONTEXT \
  --es source "HomeAssistant" \
  --es tag "office" \
  --es payload "AC 22C, Desk Lamp On" \
  --ez refresh true
```

## Architecture

```
app/src/main/java/app/lumen/widgets/
├── ai/
│   ├── GeminiClient.kt              # Gemini Interactions API v1 REST client (store=false, JSON schema)
│   ├── LocalContextSynthesizer.kt   # Deterministic on-device fallback synthesizer
│   └── WidgetRefreshEngine.kt       # SHA-256 diff gating, Gemini orchestration & Glance updates
├── data/
│   ├── collectors/
│   │   ├── SystemContextCollector.kt    # Battery, thermal, Wi-Fi, DND, ringer, alarm, RAM, storage
│   │   ├── ExternalAppApiCollector.kt   # Calendar, UsageStats, exported app discovery, REST JSON
│   │   ├── LumenNotificationListener.kt # Opt-in NotificationListenerService + MediaSession
│   │   ├── LumenIntentBridgeReceiver.kt # Public Tasker/MacroDroid broadcast API
│   │   └── ContextAggregator.kt         # Unified JSON snapshot & SHA-256 diff hash
│   ├── model/                           # Serializable configs, themes, context & payloads
│   ├── security/                        # Android Keystore AES-256-GCM + PrivacyScrubber
│   ├── store/                           # DataStore preferences, caches & JSON export/import
│   └── templates/                       # 10 curated paid-grade widget presets
├── widgets/                             # 5 Jetpack Glance AppWidgets + 6 XML theme backgrounds
├── worker/                              # WorkManager periodic/one-shot worker + BootReceiver
└── ui/                                  # Material 3 Expressive Compose Studio, Editor, Sources, Settings
```

## Build & Test

Requires JDK 21, Gradle 8.8+, and Android SDK API 35.

```bash
gradle testDebugUnitTest
gradle assembleDebug
gradle bundleRelease   # Signed AAB when LUMEN_KEYSTORE_* env vars or keystore.properties are set
```

## Google Play Store Assets & Publishing

All store-ready publishing deliverables live in [`play-store/`](play-store/):
- `play-store/assets/app_icon_512.png` (512×512 PNG)
- `play-store/assets/feature_graphic_1024x500.png` (1024×500 PNG)
- `play-store/assets/adaptive_icon_preview.png`
- `play-store/assets/phone_screenshots/01..08_*.png` (1080×1920)
- `play-store/assets/tablet_screenshots/01..02_*.png` (1920×1200)
- `play-store/metadata/en-US/` (title, short description, full description, changelog)
- `play-store/legal/` (`PRIVACY_POLICY.md`, `TERMS_OF_SERVICE.md`)
- `play-store/play_store_checklist.md` (Data Safety, permissions, signing, and Fastlane guide)
- `fastlane/` (ready-to-use Play Console deployment lanes)

Regenerate store assets anytime with:

```bash
python3 scripts/generate_play_store_assets.py
```
