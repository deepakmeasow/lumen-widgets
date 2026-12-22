# Privacy Policy — Lumen Widgets

**Effective Date:** December 22, 2026  
**App Package:** `app.lumen.widgets`  
**Contact:** See repository issues or developer contact listed on Google Play.

## 1. Overview
Lumen Widgets ("the App") is a privacy-first Android home-screen widget studio that optionally uses Google's Gemini API (via your own API key) to distill your device context into glanceable widgets. **We do not operate any backend servers, do not collect analytics, do not sell data, and display zero ads.**

## 2. Data Accessed (All Opt-In & User-Controlled)
Depending on the permissions and sources you enable, the App may read:
- **Notifications & Active Media (`NotificationListenerService`)**: Titles, text, app labels, categories, and media metadata from notifications you allow. Processed locally into a bounded ring buffer (max 50 entries).
- **System Settings & Telemetry**: Battery percentage, charging status, temperature, connectivity type, DND/ringer state, volume, brightness, next alarm, free storage, RAM, uptime, and time/date.
- **Calendar (`READ_CALENDAR`)**: Upcoming 24-hour event titles, start/end times, and locations.
- **Usage Stats (`PACKAGE_USAGE_STATS`)**: Aggregate daily screen time and top foreground app labels.
- **Custom REST / App APIs & Intent Bridge**: URLs you configure explicitly and broadcasts sent to `app.lumen.widgets.ACTION_PUSH_CONTEXT`.

## 3. Built-In Privacy Protections
- **Local OTP & Sensitive Data Scrubber**: Notifications matching 2FA/OTP/verification/security-code patterns are dropped locally before storage. Card numbers, bearer tokens, and email addresses are redacted before synthesis.
- **Android Keystore Encryption**: Your Gemini API key and optional REST connector tokens are encrypted at rest with hardware-backed AES-256-GCM and excluded from Android cloud backups.
- **Zero Server Retention by Default**: Gemini API requests send `store: false` by default so prompts and context are not retained as stored interactions.
- **Full Transparency**: Use **Sources → Inspect** inside the App to view the exact JSON payload before anything is sent to Gemini.

## 4. Third-Party Services
When you configure a Gemini API key, scrubbed context snapshots for enabled widget sources are transmitted directly from your device to `https://generativelanguage.googleapis.com/v1/interactions` under Google's Gemini API Terms and Privacy Policy. When you configure custom REST API connectors, requests go directly to the endpoint URLs you specify.

## 5. Data Retention & Deletion
All buffered notifications, intent payloads, cached widget outputs, and settings reside strictly on your device. You may clear buffered notifications, clear intent payloads, remove your API key, delete custom connectors, or uninstall the App at any time to erase all local data immediately.

## 6. Children's Privacy
Lumen Widgets is not directed at children under 13 and does not knowingly collect personal information from children.

## 7. Changes to This Policy
Updates will be published alongside new versions of the App in this repository and linked on Google Play.
