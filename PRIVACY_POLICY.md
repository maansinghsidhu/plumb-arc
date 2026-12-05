# PlumbArc — Privacy Policy

**Last Updated:** 2026-12-03 · **Package IDs:** `com.plumbarc` (Google Play) · `io.appfactory.plumbarc` (FOSS)

> **Languages:** English | [Español](docs/i18n/PRIVACY_POLICY.es.md) | [Português (Brasil)](docs/i18n/PRIVACY_POLICY.pt-BR.md) | [Français](docs/i18n/PRIVACY_POLICY.fr.md) | [Deutsch](docs/i18n/PRIVACY_POLICY.de.md) | [Italiano](docs/i18n/PRIVACY_POLICY.it.md) | [日本語](docs/i18n/PRIVACY_POLICY.ja.md) | [한국어](docs/i18n/PRIVACY_POLICY.ko.md) | [简体中文](docs/i18n/PRIVACY_POLICY.zh-CN.md) | [हिन्दी](docs/i18n/PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](docs/i18n/PRIVACY_POLICY.id.md) | [Türkçe](docs/i18n/PRIVACY_POLICY.tr.md) | [العربية](docs/i18n/PRIVACY_POLICY.ar.md)

## 1. Offline-First Instrument
All accelerometer tilt readings, 2-point calibrations, relative tare offsets, miter/stair/ADA ramp calculations, and surface logbook entries run **100% locally on your device**.

## 2. Zero Ads & Zero Trackers
PlumbArc contains **no advertising SDKs**, **no behavioral analytics**, and **no third-party tracking libraries**.

## 3. Open-Source Offline Mode (`foss` Flavor)
The open-source `foss` build (distributed on F-Droid, IzzyOnDroid, and GitHub Releases) declares **zero `INTERNET` permission**. Saved surface logs, calibration offsets, and JSON backups stay exclusively in local device storage.

## 4. Optional Cloud Sync & AI (`play` Flavor)
Account sign-in is strictly optional. If you choose to sign in with Google or Email & Password in the Google Play build, only your surface logbook and calibration offsets are synced to your isolated PlumbArc cloud workspace (`plumb-arc` Firestore database). You can log out with one tap or permanently delete your cloud account and synced data anytime from **Settings**. Optional Gemini AI troubleshooting in the Play build only sends your carpentry query parameters when you explicitly invoke the troubleshooter.

## 5. Local Storage Control & Data Portability
You have full control over your data at all times:
- Export your surface logs and calibration as a local JSON backup or printable PDF/PNG spec sheet directly from the app.
- Clear temporary export cache files with one tap in **Settings**.
- Permanently delete your cloud account directly inside the app.

## 6. Workshop & Code Disclaimer
PlumbArc is a workshop and jobsite layout reference tool. Always verify sensor calibration against a physical reference level and confirm local IRC/ADA building codes before making structural cuts or permanent installations.
