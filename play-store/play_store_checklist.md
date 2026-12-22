# Google Play Store Publishing Checklist — Lumen Widgets

## 1. Visual Assets (Ready in `play-store/assets/`)
- [x] **App Icon** — `assets/app_icon_512.png` (512×512 PNG, 32-bit, no clipping)
- [x] **Feature Graphic** — `assets/feature_graphic_1024x500.png` (1024×500 PNG)
- [x] **Adaptive Icon Preview** — `assets/adaptive_icon_preview.png` (circle, squircle, rounded square, monochrome check)
- [x] **Phone Screenshots (8×)** — `assets/phone_screenshots/01..08_*.png` (1080×1920, 9:16)
- [x] **Tablet Screenshots (2×)** — `assets/tablet_screenshots/01..02_*.png` (1920×1200, 16:10)

## 2. Store Listing Metadata (Ready in `play-store/metadata/en-US/`)
- [x] `title.txt` (≤ 30 chars)
- [x] `short_description.txt` (≤ 80 chars)
- [x] `full_description.txt` (≤ 4,000 chars)
- [x] `changelogs/1.txt` (≤ 500 chars)
- [x] Privacy Policy hosted URL (host `play-store/legal/PRIVACY_POLICY.md` on GitHub Pages or repo raw URL)

## 3. Data Safety Form Answers (Play Console)
| Category | Answer |
|---|---|
| Does your app collect or share user data with **the developer**? | **No** (no developer servers, no analytics, no ad SDKs) |
| Data transmitted off-device by user configuration | **Optional user-initiated BYOK** to Google Gemini API (`generativelanguage.googleapis.com`) and user-configured REST API URLs |
| Encrypted in transit? | **Yes** (HTTPS/TLS enforced via `network_security_config.xml`) |
| Can users request data deletion? | **Yes** (instant local clear buttons + key removal + uninstall) |
| Independent security review / OTP protection | Local OTP/2FA/card scrubber runs prior to buffering and transmission |

## 4. Prominent Disclosure & Special Permissions
- **`NotificationListenerService`** (`android.permission.BIND_NOTIFICATION_LISTENER_SERVICE`):
  - Justification: Core widget feature enabling user-prompted summarization of active notifications and Now Playing media metadata. Never requested automatically on launch; enabled explicitly via Android Settings with clear explanation card inside **Sources**.
- **`READ_CALENDAR`**:
  - Justification: Optional calendar briefing & next-meeting countdown cards (runtime prompt only when user taps **Grant**).
- **`PACKAGE_USAGE_STATS`**:
  - Justification: Optional daily screen-time and top-app balance metrics for Focus widgets. Opened via Usage Access Settings only on user tap.
- **`QUERY_ALL_PACKAGES`**:
  - **Not used!** Lumen uses scoped `<queries>` intent filters (`MAIN/LAUNCHER`, `VIEW/https`, `MediaBrowserService`, Tasker) to remain fully Play Store policy compliant.

## 5. Content Rating & Target API
- Category: **Personalization** (or **Productivity**)
- Target Audience: **18+** (or **13+** general audience; no child-directed content)
- IARC Questionnaire: No violence, no gambling, no user-generated public content, no ads, optional BYOK AI.
- Target SDK: **API 35** (compliant with 2025/2026 Play Store requirements)
- Package Type: **Android App Bundle (`.aab`)** with ABI/density/language splits enabled

## 6. Generating Upload Keystore & Signed AAB
```bash
# 1. Create upload keystore (store safely — NEVER commit!)
keytool -genkey -v -keystore ~/lumen-upload.jks \
  -keyalg RSA -keysize 2048 -validity 10000 -alias lumen

# 2. Export env vars (or create gitignored keystore.properties)
export LUMEN_KEYSTORE_PATH=~/lumen-upload.jks
export LUMEN_KEYSTORE_PASSWORD='<password>'
export LUMEN_KEY_ALIAS=lumen
export LUMEN_KEY_PASSWORD='<password>'

# 3. Build signed release App Bundle
gradle bundleRelease
# Output: app/build/outputs/bundle/release/app-release.aab

# 4. (Optional) Upload via Fastlane
fastlane supply --aab app/build/outputs/bundle/release/app-release.aab \
  --metadata_path play-store/metadata \
  --track internal
```
