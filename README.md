# PlumbArc: Bubble Level, Pitch & Angle Pro

[![Google Play](https://img.shields.io/badge/Google%2520Play-Coming%2520Soon-blue)](https://play.google.com/store/apps/details?id=io.appfactory.plumbarc)
[![F-Droid](https://img.shields.io/badge/F--Droid-Ready-green)](https://f-droid.org/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-Supported-orange)](https://apt.izzysoft.de/)
[![GitHub Release](https://img.shields.io/github/v/release/maansinghsidhu/plumb-arc)](https://github.com/maansinghsidhu/plumb-arc/releases)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

**PlumbArc** is a professional-grade, open-source bubble level, inclinometer, roof pitch finder, and miter saw calculator designed for carpenters, builders, DIYers, and engineers. Built with Jetpack Compose and Material 3, PlumbArc provides instant, sub-degree surface leveling and angle calculation without intrusive ads, telemetry, or cloud bloat.

---

## 📐 Key Features

- **Precision Digital & Bullseye Spirit Level**: Real-time roll, pitch, and cross-axis calibration with acoustic and haptic leveling alerts.
- **Inclinometer & Slope Meter**: Measure angles in degrees, percentages (`%`), rise-over-run (`in/ft`), and millimeters per meter (`mm/m`).
- **Roof Pitch & Stair Stringer Calculator**: Instantly compute roof slopes, rafter lengths, and stair angle measurements.
- **Miter Saw & Crown Molding Calculator**: Precise compound miter angles for seamless trim work and woodworking joints.
- **Surface Logbook**: Save, tag, and export leveling and site measurements with local Room persistence.
- **Glance Home Screen Widgets**: Quick-launch bubble levels and live inclinometer widgets right from your home screen.

---

## ⚖️ Free vs Pro Tier

| Feature | Free Tier | Pro Tier (One-Time Unlock) |
| :--- | :---: | :---: |
| **Bubble Level & Inclinometer** | ✅ Full Access | ✅ Full Access |
| **Basic Angle Units (Deg, %)** | ✅ Included | ✅ Included |
| **Advanced Pitch & Rise/Run** | ❌ Locked | ✅ Included |
| **Miter & Crown Molding Calc** | ❌ Locked | ✅ Included |
| **Surface Logs & History Export** | ❌ 10 entries max | ✅ Unlimited & CSV/JSON Export |
| **Glance Widgets & Quick Tiles** | ❌ Locked | ✅ Included |
| **FOSS / Zero Trackers / Offline** | ✅ 100% | ✅ 100% |

---

## 🔒 Privacy & FOSS Guarantee

- **Zero Ads, Zero Trackers**: PlumbArc contains zero third-party analytics, telemetry, or ad networks.
- **No Internet Permission (`foss` flavor)**: The open-source F-Droid build operates completely offline with no network permissions requested or used.
- **Local-First**: All your surface logs and calibration profiles stay strictly on your device in an encrypted Room database.

---

## 🛠️ Building From Source

Prerequisites: JDK 17, Android SDK (compileSdk 35).

```bash
# Clone repository
git clone https://github.com/maansinghsidhu/plumb-arc.git
cd plumb-arc

# Assemble 100% FOSS Debug APK (zero Google Play services)
./gradlew assembleFossDebug

# Assemble Google Play Release AAB
./gradlew assemblePlayRelease
```

---

## 📄 License

Distributed under the MIT License. See [LICENSE](LICENSE) for details.
