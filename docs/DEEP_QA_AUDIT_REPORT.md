# PlumbArc — Deep QA Button, Screenshot & 13-Language Visual Audit Report

- **App / Package**: PlumbArc — `io.appfactory.plumbarc` (`foss`) / `com.plumbarc` (`play`)
- **Branch / PR**: `feat/deep-qa-button-i18n-audit` (PR #5 on `maansinghsidhu/plumb-arc`)
- **Final GitHub Actions Run**: [`https://github.com/maansinghsidhu/plumb-arc/actions/runs/47653565590`](https://github.com/maansinghsidhu/plumb-arc/actions/runs/47653565590) (**100% Green**)
  - **Stage 1 (`Fast Compile, Lint & Dual-Flavor Unit Tests`)**: `completed / success` (`spotlessCheck`, `detekt`, `lintFossDebug`, `testFossDebugUnitTest`, `testPlayDebugUnitTest`)
  - **Stage 2 (`R8 Release, FOSS Purity, 16KB Alignment & KVM Maestro E2E`)**: `completed / success` (Dual-flavor R8 APKs, FOSS Purity 0-GMS/Firebase check, 16 KB alignment check, API 33 KVM emulator Maestro E2E 4/4 flows passed in `maestro-report.xml`, 13-locale sweep 26 screenshots, 0 `FATAL EXCEPTION` / ANR in logcat)
- **Static i18n Validation**: `python scripts/validate_i18n.py --fix-percent plumb-arc` -> `[PASS] plumb-arc: all i18n checks passed`

---

## 1. Real-Execution KVM Emulator Button E2E Verification (71 Screenshots)

All 4 Maestro E2E test suites passed `0` failures (`4/4` `SUCCESS`) against the compiled `io.appfactory.plumbarc` APK on a real KVM API 33 Pixel 6 emulator:
- `.maestro/01-level-screen-full-audit.yaml` — `SUCCESS` (144.0s)
- `.maestro/02-carpentry-full-audit.yaml` — `SUCCESS` (111.2s)
- `.maestro/03-logbook-full-audit.yaml` — `SUCCESS` (98.8s)
- `.maestro/04-settings-auth-subscription-audit.yaml` — `SUCCESS` (130.8s)

All 71 screenshots were rendered into `maestro-artifacts/buttons/` and `maestro-artifacts/buttons_contact_sheet.png` and visually inspected:

| Flow | Screenshots | Verified Controls & Functional Outcomes |
|---|---|---|
| Level Screen (`01`) | `01_level_launch.png` – `21_level_quick_log_free_gate.png` | Cold launch (`primary_angle_readout`, `level_vial_canvas`), onboarding dismiss (`dismiss_onboarding_btn`), 3 level modes (`mode_horizontal`, `mode_vertical`, `mode_bullseye`), simulated tilt bench toggle & presets (`btn_toggle_sim`, `sim_preset_roof` -> `18.4°`, `sim_preset_45` -> `LOCK 45°`, `sim_preset_90`, `sim_preset_0`), all 4 slope units (`unit_pitch` -> `4.0:12`, `unit_percent` -> `33.3%`, `unit_mm` -> `333 mm/m`, `unit_degrees` -> `18.4°`), Tare Zero & Clear (`btn_tare`), Hold & Release (`btn_hold`), 2-point calibration Steps 1 & 2 (`btn_calibrate`), Free-tier Quick Log gate navigation (`btn_quick_log` -> Logbook Pro gate) |
| Carpentry Lab (`02`) | `22_carpentry_pro_gate.png` – `35_carpentry_ai_custom.png` | Free gate (`btn_unlock_pro_preview`), Compare Plans (`btn_unlock_pro_preview_plans` -> back via `btn_subscription_back`), Pro unlock (`miter_result_card`), Simple Miter (`miter_mode_simple`), corner angle preset (`corner_preset_120` -> `Saw Miter 30.0°`, presets `135`, `88`, `90`), Compound Crown (`miter_mode_crown` -> `Flat Cut: ...`), spring angle presets (`spring_preset_45` -> `Flat Cut: Miter 35.3°`, `52`, `38`), ADA Ramp (`planner_mode_ramp` -> `ramp_summary_text`), Stair Stringer (`planner_mode_stair` -> `stair_summary_text`), AI Troubleshooter quick audits (`ai_audit_crown_btn`, `ai_audit_stair_btn`, `ai_audit_ramp_btn`) and custom prompt (`ai_question_input` + `ai_ask_btn`) |
| Jobsite Logbook (`03`) | `36_logbook_pro_gate.png` – `46_logbook_delete_entry.png` | Logbook Free gate (`logbook_unlock_pro_btn` -> `logbook_empty_state`), Level Pro quick log (`nav_level` -> `btn_quick_log` -> `"Logged..."` snackbar + `logbook_entry_card`), custom entry form (`logbook_title_input`, `logbook_save_tag_roof`, `logbook_notes_input`, `logbook_save_btn` -> `"North Rafter · [Roof]"`), tag filters (`logbook_filter_stairs` empty state, `logbook_filter_roof`, `logbook_filter_all`), PDF spec sheet export (`btn_export_pdf` -> `"Exported PDF..."`), PNG spec sheet export (`btn_export_png` -> `"Exported PNG..."`), entry deletion (`logbook_delete_btn` -> `"Measurement removed."`) |
| Settings, Auth & Sub (`04`) | `47_settings_top.png` – `71_settings_tier_free.png` | Settings top (`nav_settings`), FOSS offline privacy auth view (`btn_open_auth` -> `btn_auth_continue_offline`), Subscription flow (`btn_open_subscription`, `plan_card_monthly`, `plan_card_lifetime`, `plan_card_yearly`, `btn_subscription_upgrade` -> `PreBillingActivationDialog` -> `btn_confirm_activate_preview` -> `"PLUMBARC PRO ACTIVE"`), legal dialogs (`btn_sub_terms`, `btn_sub_privacy`, `btn_oss_licenses` -> `btn_legal_close`), `btn_reset_calibration`, `settings_unit_roof_pitch`, haptic/audio/sim switches, Theme chips (`theme_dark`, `theme_light`, `theme_system`), `dynamic_color_switch`, 13-language picker (`language_settings_card` -> `Choose Language` -> `btn_lang_cancel`), `btn_export_json_backup`, `btn_clear_cache` -> `btn_confirm_clear_cache`, `dev_preview_section_toggle` & `pro_preview_switch` (`PRO` <-> `FREE`) |

---

## 2. 13-Language Visual & RTL Audit (`en, es, pt-BR, fr, de, it, ja, ko, zh-CN, hi, id, tr, ar`)

All 13 locales were applied via `adb shell cmd locale set-app-locales io.appfactory.plumbarc --locales <locale>` on API 33 KVM emulator, force-stopped and cleanly launched on both Home (`_01_home.png`) and Settings (`_02_settings.png`), with 0 crashes/ANRs and zero untranslated English strings across UI controls and formatted outputs (`i18n_contact_sheet.png`).

| Locale | Home Screenshot | Settings Screenshot | Visual / RTL / Overflow Verdict |
|---|---|---|---|
| `en` (English) | `i18n/en_01_home.png` | `i18n/en_02_settings.png` | Pass — Crisp anodized billet typography, clean 1-line bottom nav (`Level / Carpentry / Logbook / Settings`), 0 clipping. |
| `es` (Spanish) | `i18n/es_01_home.png` | `i18n/es_02_settings.png` | Pass — Long labels (`Carpintería`, `Suscripción y detalles del plan`, `Registrar (Pro)`) wrap/fit cleanly inside `heightIn(min=48.dp)` buttons with no truncation. |
| `pt-BR` (Portuguese BR) | `i18n/pt-BR_01_home.png` | `i18n/pt-BR_02_settings.png` | Pass — Bottom nav (`Nível / Carpintaria / Diário / Ajustes`), chips (`Olho de boi / % Incl. / Caimento`), and cards render cleanly with zero overflow. |
| `fr` (French) | `i18n/fr_01_home.png` | `i18n/fr_02_settings.png` | Pass — Bottom nav (`Niveau / Menuiserie / Carnet / Paramètres`), literal `%` strings (`% Pente`), and buttons render cleanly with zero clipping. |
| `de` (German) | `i18n/de_01_home.png` | `i18n/de_02_settings.png` | **Fixed & Pass** — Caught `"Einstellung..."` ellipsis on bottom tab 4 in initial capture; updated `nav_settings` to `Optionen`, verified clean 1-line fit (`Waage / Holzbau / Logbuch / Optionen`). |
| `it` (Italian) | `i18n/it_01_home.png` | `i18n/it_02_settings.png` | Pass — All 4 tabs (`Livella / Falegnameria / Registro / Impostazioni`), `% Pend.`, `Falda`, and cards fit cleanly with zero overlap. |
| `ja` (Japanese) | `i18n/ja_01_home.png` | `i18n/ja_02_settings.png` | Pass — Clean CJK font rendering (`プラムアーク`, `水準器 / 木工計算 / 記録帳 / 設定`) and balanced toggle cards. |
| `ko` (Korean) | `i18n/ko_01_home.png` | `i18n/ko_02_settings.png` | Pass — Clean Hangul rendering (`플럼아크`, `수평계 / 목공 / 기록장 / 설정`), clean unit chips (`도 / % 경사 / 경사비 / mm/m`). |
| `zh-CN` (Simplified Chinese) | `i18n/zh-CN_01_home.png` | `i18n/zh-CN_02_settings.png` | Pass — Clean CJK rendering (`铅锤弧`, `水平仪 / 木工 / 记录本 / 设置`) and clean spacing. |
| `hi` (Hindi) | `i18n/hi_01_home.png` | `i18n/hi_02_settings.png` | Pass — Clean Devanagari glyphs (`प्लम्बआर्क`, `लेवल / बढ़ईगीरी / लॉगबुक / सेटिंग्स`) with no clipped ascenders/matras. |
| `id` (Indonesian) | `i18n/id_01_home.png` | `i18n/id_02_settings.png` | Pass — All 4 bottom nav labels (`Waterpas / Pertukangan / Catatan / Pengaturan`) and long descriptions fit cleanly. |
| `tr` (Turkish) | `i18n/tr_01_home.png` | `i18n/tr_02_settings.png` | **Fixed & Pass** — Caught near-identical `% Eğim` vs `Eğim` unit chips; updated `slope_unit_pitch_short` to `Çatı` (`Der / % Eğim / Çatı / mm/m`), verified clean visual contrast. |
| `ar` (Arabic RTL) | `i18n/ar_01_home.png` | `i18n/ar_02_settings.png` | **Fixed & Pass** — Full RTL mirroring verified (`الميزان -> الإعدادات` bottom bar, switches aligned left, badges left-aligned, RTL mode/unit chip order). Updated `slope_unit_pitch_short` to `ميل السقف` for clear distinction from `% ميل`. |

---

## 3. Defects Found & Fixed During Audit

1. **Duplicate `testTag("logbook_entry_card")` on `SaveReadingFormCard` (`LogbookScreen.kt`)**:
   - `SaveReadingFormCard` shared `testTag("logbook_entry_card")` with saved `LogEntryCard` items, causing UI tests and Maestro selectors to falsely match the empty form before Room persistence completed. Disambiguated form card to `logbook_save_form_card`.
2. **Swallowed Intent Failure in Share & Play Subscription Buttons (`SettingsScreen.kt`, `SubscriptionScreen.kt`)**:
   - Wired error snackbar callbacks (`status_open_url_error`) instead of silently dropping intent-launch failures, and expanded button label `maxLines = 2` on long-locale buttons (`SettingsScreen.kt`, `LogbookScreen.kt`).
3. **Hardcoded English Domain/AI/Export/Snackbar Text (`CarpentryModels.kt`, `AiAdvisorModels.kt`, `CarpentryMathEngine.kt`, `OfflineCarpentryAdvisor.kt`, `PlumbArcViewModel.kt`, `SpecSheetExporter.kt`)**:
   - Introduced `UiText` + `CarpentryLocalization` and added 94 translated resource keys across all 13 `values*/strings.xml` files (plus `formatted="false"` fixes for literal `%` unit labels) so miter/stair/ramp readouts, AI troubleshooter steps, default log titles, and snackbar messages localize across all 13 languages.
4. **Fake-Green Test Assertion (`DataLayerAndEntitlementsTest.kt`)**:
   - Replaced weak `assertTrue(pdfResult.isSuccess || pdfResult.isFailure)` with real verification of PNG magic bytes (`89 50 4E 47`), JSON backup fields, PDF output size/MIME type (`application/pdf`), and explicit `: Unit` signature.
5. **Missing `testTag`s for Full UI/Maestro Coverage (`CarpentryScreen.kt`, `LogbookScreen.kt`, `SettingsScreen.kt`, `SettingsDialogs.kt`, `LegalDocumentType.kt`, `SubscriptionScreen.kt`)**:
   - Added explicit `testTag`s for sliders, save/filter chips, entry delete button, settings default unit chips, language dialog options, dialog cancel buttons, and legal close button.
6. **Robolectric Virtual Clock Starving `Dispatchers.IO` (`AppRootUiTest.kt`)**:
   - Fixed `waitUntil` polling on DataStore/Bitmap `Dispatchers.IO` operations by introducing `waitForUiOrIo` using real wall-clock deadline + `Thread.sleep(20)` + `composeRule.waitForIdle()`, and configured `TestExceptionFormat.FULL` in `app/build.gradle.kts`.
7. **Visual Localization Polishing (`values-de`, `values-tr`, `values-ar`) & Maestro Flow Precision (`.maestro/`, `scripts/run-maestro-e2e.sh`)**:
   - Fixed German bottom-bar clipping (`Optionen`), clarified Turkish (`Çatı`) & Arabic (`ميل السقف`) roof-pitch chip labels, fixed Maestro scroll/snackbar synchronization in `02-carpentry-full-audit.yaml` & `03-logbook-full-audit.yaml`, and configured `--test-output-dir maestro-artifacts/buttons` + `buttons_contact_sheet.png` + `i18n_contact_sheet.png` generation.
