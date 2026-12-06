# PlumbArc — Complete Button, Feature & Screen Audit Matrix

- **Package ID**: `io.appfactory.plumbarc` (`foss`) / `com.plumbarc` (`play`)
- **Stack**: Native Kotlin + Jetpack Compose + Material 3
- **Audit Scope**: All 6 UI destinations (`Level`, `Carpentry`, `Logbook`, `Settings`, `Auth`, `Subscription`), Bottom Navigation Bar, all Modal Dialogs, and all Native Android Superpowers.

---

## 1. Bottom Navigation Bar (`AppRoot.kt`)

| Control / Button | `testTag` | Expected Real Function | Audit Status |
|---|---|---|---|
| Level Tab | `nav_level` | Navigates to `LevelScreen` (`level` route) preserving state | Verified |
| Carpentry Tab | `nav_carpentry` | Navigates to `CarpentryScreen` (`carpentry` route) preserving state | Verified |
| Logbook Tab | `nav_logbook` | Navigates to `LogbookScreen` (`logbook` route) preserving state | Verified |
| Settings Tab | `nav_settings` | Navigates to `SettingsScreen` (`settings` route) preserving state | Verified |

---

## 2. Level Screen (`LevelScreen.kt`)

| Control / Button | `testTag` | Expected Real Function | Audit Status |
|---|---|---|---|
| Sim Toggle Chip | `btn_toggle_sim` | Toggles `simulationModeEnabled` in DataStore and shows/hides Simulation Bench card | Verified |
| Dismiss Onboarding Tip | `dismiss_onboarding_btn` | Persists `onboardingDismissed = true` and hides tip card | Verified |
| 360° Bullseye Mode Chip | `mode_bullseye` | Switches gauge to 360° dual-axis bullseye mode (`hypot(roll, pitch)`) | Verified |
| Horizontal Vial Mode Chip | `mode_horizontal` | Switches gauge to horizontal roll vial mode | Verified |
| Vertical Plumb Mode Chip | `mode_vertical` | Switches gauge to vertical pitch plumb mode | Verified |
| Degrees Unit Chip | `unit_degrees` | Converts readout to `°` and clears active Hold | Verified |
| % Grade Unit Chip | `unit_percent` | Converts readout to `%` slope (`tan(θ) * 100`) | Verified |
| Roof Pitch Unit Chip | `unit_pitch` | Converts readout to `X:12` roof pitch | Verified |
| mm/m Unit Chip | `unit_mm` | Converts readout to `mm/m` (`tan(θ) * 1000`) | Verified |
| Hold / Held Button | `btn_hold` | Freezes/unfreezes displayed reading and shows `HOLD` badge | Verified |
| Tare Zero / Clear Tare Button | `btn_tare` | Locks/clears relative zero offset and shows `TARE ACTIVE` badge | Verified |
| Calibrate / Flip 180° Button | `btn_calibrate` | Captures Step 1/2 then averages Step 2/2 to persist 2-point calibration offset | Verified |
| Quick Log Button | `btn_quick_log` | When Pro: inserts live reading into Room DB + shows snackbar; When Free: navigates to Logbook Pro Gate | Verified |
| Sim Preset 0° Level | `sim_preset_0` | Sets simulated angles `(0.0°, 0.0°)` | Verified |
| Sim Preset 4:12 Roof | `sim_preset_roof` | Sets simulated angles `(18.4°, 0.0°)` | Verified |
| Sim Preset 45° Miter | `sim_preset_45` | Sets simulated angles `(45.0°, 0.0°)` | Verified |
| Sim Preset 90° Plumb | `sim_preset_90` | Sets simulated angles `(0.0°, 90.0°)` | Verified |
| Sim Roll Slider | `sim_roll_slider` | Continuously updates simulated roll `-90°..90°` | Verified |
| Sim Pitch Slider | `sim_pitch_slider` | Continuously updates simulated pitch `-90°..90°` | Verified |

---

## 3. Carpentry & Saw Lab Screen (`CarpentryScreen.kt`)

| Control / Button | `testTag` | Expected Real Function | Audit Status |
|---|---|---|---|
| Preview Pro Features (Gate) | `btn_unlock_pro_preview` | Activates `AppTier.PRO` preview (`BuildConfig.DEBUG`) and reveals Carpentry tools | Verified |
| Compare Plans (Gate) | `btn_unlock_pro_preview_plans` | Opens `SubscriptionScreen` to compare Free vs Pro capabilities | Verified |
| Simple Miter Chip | `miter_mode_simple` | Switches Miter Calculator to simple miter math (`90 - corner/2`, bevel `0°`) | Verified |
| Compound Crown Chip | `miter_mode_crown` | Switches Miter Calculator to compound crown math and reveals spring angle presets | Verified |
| Wall Corner Slider | `wall_corner_slider` | Adjusts wall corner angle `45°..170°` and updates diagram + saw table settings | Verified |
| Corner Presets (88.5°, 90°, 120°, 135°) | `corner_preset_88`, `corner_preset_90`, `corner_preset_120`, `corner_preset_135` | Sets exact wall corner angle and recalculates miter/bevel | Verified |
| Spring Presets (38°, 45°, 52°) | `spring_preset_38`, `spring_preset_45`, `spring_preset_52` | Sets crown spring angle and recalculates compound miter/bevel | Verified |
| Stair Stringer Mode Chip | `planner_mode_stair` | Switches planner to IRC R311.7 Stair Stringer layout & blueprint | Verified |
| ADA Ramp Mode Chip | `planner_mode_ramp` | Switches planner to ADA 405 Ramp layout & blueprint | Verified |
| Stair Total Rise Slider | `stair_rise_slider` | Adjusts stair rise `24"..168"` and updates riser count/stringer/IRC notes | Verified (added `testTag`) |
| Stair Tread Run Slider | `stair_tread_slider` | Adjusts tread run `8.5"..14"` and updates IRC compliance | Verified (added `testTag`) |
| Ramp Total Rise Slider | `ramp_rise_slider` | Adjusts ramp rise `4"..96"` and updates required landings/handrails | Verified (added `testTag`) |
| Ramp Target Ratio Slider | `ramp_ratio_slider` | Adjusts target ratio `1:6..1:16` and updates ADA compliance | Verified (added `testTag`) |
| Explain Crown Cut Chip | `ai_audit_crown_btn` | Runs AI / Offline Heuristic Troubleshooter for active miter/crown setup | Verified (localized output) |
| Audit Stair Code Chip | `ai_audit_stair_btn` | Runs AI / Offline Heuristic Troubleshooter for IRC R311.7 stair layout | Verified (localized output) |
| Audit ADA Ramp Chip | `ai_audit_ramp_btn` | Runs AI / Offline Heuristic Troubleshooter for ADA 405 ramp layout | Verified (localized output) |
| AI Question Input | `ai_question_input` | Captures custom carpentry/slope question text | Verified |
| Run Troubleshooter Button | `ai_ask_btn` | Evaluates custom question and displays `ai_response_card` | Verified (localized output) |

---

## 4. Jobsite Angle Logbook Screen (`LogbookScreen.kt`)

| Control / Button | `testTag` | Expected Real Function | Audit Status |
|---|---|---|---|
| Preview Pro Features (Gate) | `logbook_unlock_pro_btn` | Activates `AppTier.PRO` preview and unlocks Logbook | Verified |
| Compare Plans (Gate) | `logbook_unlock_pro_btn_plans` | Opens `SubscriptionScreen` | Verified |
| Surface Label Input | `logbook_title_input` | Sets measurement title (defaults to localized `logbook_default_title` if blank) | Verified (localized default) |
| Save Tag Chips (Roof/Stairs/Trim/Deck/General) | `logbook_save_tag_roof`, `_stairs`, `_trim`, `_deck`, `_general` | Selects project category tag for the new log entry | Verified (added `testTag`) |
| Jobsite Note Input | `logbook_notes_input` | Sets optional note text | Verified (added `testTag`) |
| Save Surface Angle Button | `logbook_save_btn` | Inserts reading into Room `SurfaceLogDao`, clears inputs, posts localized snackbar | Verified |
| Export PDF Button | `btn_export_pdf` | Generates PDF spec sheet via `PdfDocument`, posts snackbar with Share action | Verified |
| Export PNG Button | `btn_export_png` | Generates 1080×1520 PNG spec sheet via Canvas, posts snackbar with Share action | Verified |
| Filter Tag Chips (All/Roof/Stairs/Trim/Deck/General) | `logbook_filter_all`, `_roof`, `_stairs`, `_trim`, `_deck`, `_general` | Filters displayed Room log entries by tag | Verified (added `testTag`) |
| Delete Entry IconButton | `logbook_delete_btn` | Deletes entry from Room DB by ID and posts localized snackbar | Verified (added `testTag`) |

---

## 5. Instrument Settings Screen & Dialogs (`SettingsScreen.kt`, `SettingsDialogs.kt`, `LegalDocumentType.kt`)

| Control / Button | `testTag` | Expected Real Function | Audit Status |
|---|---|---|---|
| Open Auth / Offline Privacy Button | `btn_open_auth` | Navigates to `AuthScreen` | Verified |
| Sync Now Button (Play Signed-In) | `btn_sync_now` | Syncs Room logs & prefs to isolated Firestore `/users/{uid}/...` | Verified (unit/VM) |
| Log Out Button (Play Signed-In) | `btn_account_sign_out` | Opens `LogoutConfirmationDialog` (`btn_confirm_logout`, `btn_cancel_logout`) | Verified |
| Delete Account Button (Play Signed-In) | `btn_delete_account` | Opens 2-step deletion confirmation (`btn_delete_step_one_continue` -> `btn_confirm_delete_account`) | Verified |
| Web Account Deletion Link (Play) | `btn_delete_account_web` | Opens Studio Hub account deletion page in browser | Verified |
| Subscription & Plan Details Button | `btn_open_subscription` | Navigates to `SubscriptionScreen` | Verified |
| Reset Calibration Button | `btn_reset_calibration` | Resets 2-point calibration offset to `(0.0°, 0.0°)` in DataStore | Verified |
| Default Slope Unit Chips | `settings_unit_degrees`, `_percent_grade`, `_roof_pitch`, `_mm_per_meter` | Updates default `SlopeUnit` in DataStore | Verified (added `testTag`) |
| Haptic Detents Switch | `haptic_switch` | Toggles `hapticDetentsEnabled` in DataStore | Verified |
| Audio Detent Chirp Switch | `audio_switch` | Toggles `audioToneEnabled` in DataStore | Verified |
| Simulated Tilt Bench Switch | `sim_mode_switch` | Toggles `simulationModeEnabled` in DataStore | Verified |
| Theme Mode Chips (System/Light/Dark) | `theme_system`, `theme_light`, `theme_dark` | Switches `ThemeMode` and updates system bars | Verified |
| Material You Dynamic Color Switch | `dynamic_color_switch` | Toggles `dynamicColorEnabled` in DataStore | Verified |
| Language Card & Picker Dialog | `language_settings_card`, `lang_option_<tag>`, `btn_lang_cancel` | Opens 13-language picker (`LocaleManager` API 33+ / `ConfigurationContext` fallback) | Verified (added `testTag`) |
| Backup JSON Button | `btn_export_json_backup` | Exports full Room logbook & calibration JSON backup to cache + Share snackbar | Verified |
| Clear Cache Button & Dialog | `btn_clear_cache`, `btn_confirm_clear_cache`, `btn_cancel_clear_cache` | Clears exported PDF/PNG/JSON cache files and reports count | Verified (fixed duplicate dialog tag) |
| Privacy Policy Dialog Button | `btn_privacy_policy` | Opens `LegalDocumentDialog(PRIVACY_POLICY)` with `btn_dialog_privacy_web` & `btn_legal_close` | Verified |
| Terms of Service Dialog Button | `btn_terms_of_service` | Opens `LegalDocumentDialog(TERMS_OF_SERVICE)` with `btn_legal_close` | Verified |
| Studio Hub Privacy Policy Web Link | `btn_privacy_policy_web` | Opens external privacy policy URL in browser (reports friendly snackbar if no browser) | Verified |
| Rate Button | `btn_rate_app` | Opens GitHub repo (FOSS) or Play Store listing (Play) | Verified |
| Share Button | `btn_share_app` | Launches `Intent.createChooser` to share PlumbArc (now surfaces friendly error if unavailable) | Fixed & Verified |
| Send Feedback Button | `btn_send_feedback` | Opens GitHub Issues URL in browser | Verified |
| Licenses Dialog Button | `btn_oss_licenses` | Opens `LegalDocumentDialog(OPEN_SOURCE_LICENSES)` with `btn_legal_close` | Verified |
| Developer & Preview Expand Toggle | `dev_preview_section_toggle` | Expands/collapses Developer & Preview card (`BuildConfig.DEBUG`) | Verified |
| Preview Pro Tier Switch | `pro_preview_switch` | Toggles `AppTier.FREE <-> AppTier.PRO` at runtime | Verified |

---

## 6. Auth Screen (`AuthScreen.kt`) & Subscription Screen (`SubscriptionScreen.kt`)

| Control / Button | `testTag` | Expected Real Function | Audit Status |
|---|---|---|---|
| Auth Back Button | `btn_auth_back` | Clears auth messages and pops back stack | Verified |
| Continue Offline Button | `btn_auth_continue_offline` | Returns to Settings in offline mode | Verified |
| Continue with Google (Play) | `btn_auth_google` | Launches Credential Manager Google OAuth (or local preview fallback) | Verified |
| Sign In / Create Account Mode Chips (Play) | `auth_mode_signin`, `auth_mode_signup` | Toggles email auth form mode and clears messages | Verified |
| Name / Email / Password Inputs & Toggle (Play) | `auth_name_input`, `auth_email_input`, `auth_password_input`, `auth_toggle_password` | Captures credentials and toggles password visibility | Verified |
| Forgot Password & Reset Dialog (Play) | `btn_forgot_password`, `reset_email_input`, `btn_send_reset` | Sends Firebase password reset email | Verified |
| Email Auth Submit Button (Play) | `btn_auth_submit` | Signs in or creates Firebase / preview account | Verified |
| Subscription Back Button | `btn_subscription_back` | Pops back stack to previous screen | Verified |
| Plan Cards (Monthly/Yearly/Lifetime) | `plan_card_monthly`, `plan_card_yearly`, `plan_card_lifetime` | Selects billing plan option and updates CTA label | Verified |
| Upgrade / Switch Free CTA | `btn_subscription_upgrade` | Opens `PreBillingActivationDialog` (when Free) or switches back to Free (when Pro) | Verified |
| Activate Pro Preview Dialog Buttons | `btn_confirm_activate_preview`, `btn_dismiss_activate_preview` | Confirms or cancels Pro Preview activation | Verified (added dismiss `testTag`) |
| Restore Purchases (Play) | `btn_restore_purchases` | Calls `RefreshEntitlements` and posts localized status | Verified |
| Manage on Play (Play) | `btn_manage_play_subscription` | Opens Play Store subscriptions URL (now reports friendly snackbar on failure) | Fixed & Verified |
| Subscription Terms & Privacy Links | `btn_sub_terms`, `btn_sub_privacy` | Opens `LegalDocumentDialog` for Terms / Privacy | Verified |

---

## 7. Native Android Superpowers

| Feature | Component | Expected Real Function | Audit Status |
|---|---|---|---|
| Quick Settings Tile | `InstantLevelTileService` | Displays active tile ("Bubble Level") and launches `MainActivity` to `level` route | Verified |
| Glance Home Screen Widget | `PlumbArcGlanceWidget` | Reads latest `SurfaceLogDao` entry, formats angle + roof pitch, provides deep-link buttons to Level & Carpentry | Verified |
| App Shortcuts | `res/xml/shortcuts.xml` (`main` & `play`) | 3 static shortcuts (`spirit_level`, `roof_pitch`, `miter_calc`) targeting `plumbarc://` URI & `MainActivity` | Verified |
