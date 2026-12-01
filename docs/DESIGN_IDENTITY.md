# Design Identity — PlumbArc (`io.appfactory.plumbarc`)

## 1. Visual Archetype & Brand Mood
- **Archetype**: *Tactile Instrument* — **Anodized Machinist & Laser-Etched Brass Level**
- **Brand Mood**: Precision workshop metrology meets CNC-milled billet aluminum and dark anodized gunmetal. High-visibility fluorescent spirit-vial chartreuse cuts cleanly against machined metallic surfaces, paired with laser-line cyan plumb indicators and brass hairline reticle marks. Zero decorative fluff, zero purple Material defaults — every pixel looks like a calibrated Mitutoyo/Stabila bench instrument.

## 2. Color System (`ui/theme/Color.kt`)
- **Material You Dynamic Color**: Optional toggle in Settings (`false` by default so the signature machined billet + chartreuse-vial identity is unmistakable on first launch and screenshots).

### Light Mode ("Brushed Aluminum Billet")
| Token | Hex | Role |
|---|---|---|
| `primary` | `#3F6B00` | High-contrast milled chartreuse-olive for buttons & active states (≥ 5.6:1 on `#FFFFFF`) |
| `onPrimary` | `#FFFFFF` | Crisp white label on primary CTAs |
| `primaryContainer` | `#D7F29E` | Spirit-vial wash for active pills, lock badges, and level-locked highlights |
| `onPrimaryContainer` | `#182B00` | Deep olive ink on primaryContainer |
| `secondary` | `#00677B` | Laser plumb-line cyan (darkened for ≥ 5.8:1 light-mode contrast) |
| `onSecondary` | `#FFFFFF` | White label on secondary badges |
| `secondaryContainer` | `#C7F0F9` | Soft plumb-line wash for pitch/unit callouts |
| `onSecondaryContainer` | `#002630` | Deep petrol ink |
| `tertiary` | `#8C5E14` | Laser-etched brass accent for miter/crown-molding reticles |
| `onTertiary` | `#FFFFFF` | White on brass |
| `tertiaryContainer` | `#FBE6BE` | Warm brass highlight chip |
| `onTertiaryContainer` | `#2F1D00` | Deep bronze ink |
| `background` | `#EEF0F2` | Brushed aluminum workbench surface |
| `onBackground` | `#12161A` | Anodized steel ink |
| `surface` | `#F6F8FA` | Milled instrument deck |
| `onSurface` | `#12161A` | High-contrast instrument ink |
| `surfaceVariant` | `#DFE4EA` | Recessed aluminum gauge wells |
| `onSurfaceVariant` | `#3E4852` | Etched secondary scale markings (≥ 7.5:1) |
| `surfaceContainerLowest` | `#FFFFFF` | Elevated spec cards |
| `surfaceContainerLow` | `#F1F3F6` | Subtle grouped sections |
| `surfaceContainer` | `#E7EBF0` | Nav bar & gauge bezels |
| `surfaceContainerHigh` | `#DCE1E8` | Pressed/recessed controls |
| `outline` | `#6D7884` | Hairline bezel borders |
| `outlineVariant` | `#C5CDD6` | Tick dividers & card borders |
| `error` | `#BA1A1A` | Code violation / out-of-spec warning (e.g., ADA ramp > 1:12 or stair rise > 7.75") |

### Dark Mode ("CNC Gunmetal")
| Token | Hex | Role |
|---|---|---|
| `primary` | `#84CC16` | Fluorescent spirit-vial chartreuse |
| `onPrimary` | `#132200` | Deep gunmetal-olive ink (≥ 9.2:1) |
| `primaryContainer` | `#243A04` | Illuminated vial housing |
| `onPrimaryContainer` | `#D7F29E` | Bright chartreuse ink |
| `secondary` | `#06B6D4` | Laser plumb-line cyan |
| `onSecondary` | `#002830` | Deep cyan-black ink |
| `secondaryContainer` | `#063B47` | Cyan laser chamber |
| `onSecondaryContainer` | `#A5F3FC` | Luminous cyan ink |
| `tertiary` | `#E0A94F` | Laser-etched brushed brass |
| `onTertiary` | `#2A1A00` | Deep bronze ink |
| `tertiaryContainer` | `#47310A` | Machined brass housing |
| `onTertiaryContainer` | `#FCE5BC` | Warm brass highlight |
| `background` | `#101316` | CNC gunmetal chassis |
| `onBackground` | `#E8EDF2` | Machined silver ink |
| `surface` | `#151A1F` | Instrument deck |
| `onSurface` | `#E8EDF2` | High-contrast readout ink |
| `surfaceVariant` | `#1E252C` | Recessed vial channels |
| `onSurfaceVariant` | `#A6B3C0` | Etched reticle ticks (≥ 7.2:1) |
| `surfaceContainerLowest` | `#0B0E11` | Deepest recessed well |
| `surfaceContainerLow` | `#171C22` | Spec cards |
| `surfaceContainer` | `#1C2229` | Nav bar & toolbar wells |
| `surfaceContainerHigh` | `#242C35` | Elevated dial rings |
| `outline` | `#5E6B78` | Hairline anodized borders |
| `outlineVariant` | `#2E3842` | Precision dividers |
| `error` | `#FFB4AB` | High-contrast dark-mode code alert |

## 3. Typography Pairing (Bundled SIL OFL in `res/font/`)
- **Display & Industrial Headers**: `Chakra Petch` (`chakra_petch_medium`, `chakra_petch_semibold`, `chakra_petch_bold`) — chamfered geometric engineering letterforms for screen headers, mode titles, and hero angle callouts.
- **Precision Numeric Readouts**: `JetBrains Mono` (`jetbrains_mono_regular`, `jetbrains_mono_medium`) with `fontFeatureSettings = "tnum"` — zero jitter on live 0.1° tilt, % grade, X:12 roof pitch, mm/m slope, and saw-angle tables.
- **Body & Controls**: `IBM Plex Sans` (`ibm_plex_sans_regular`, `ibm_plex_sans_medium`, `ibm_plex_sans_semibold`, `ibm_plex_sans_bold`) — ultra-legible technical prose, code-compliance checklists, and form labels.

## 4. Signature Interactive Canvas & Tactile Haptics
1. **Dual-Axis Liquid Vial & 360° Bullseye Tilt Gauge (`LevelVialCanvas.kt`)**:
   - Real-time spring-damped bubble physics (`animateFloatAsState` with `Spring.DampingRatioMediumBouncy`) rendered in a brushed anodized bezel with meniscus highlight, double hairline center-zone reticles, degree tick ring, and plumb-line cyan crosshair.
   - Switches seamlessly between **360° Bullseye**, **Horizontal Vial**, and **Vertical Plumb** modes.
   - **Detent Lock-In**: Within ±0.3° of `0°`, `45°`, or `90°`, the vial reticle glows spirit-vial chartreuse, fires `HapticFeedbackType.LongPress` (or `TextHandleMove` when crossing a cardinal detent), and optionally emits a short synthesized `ToneGenerator` confirmation chirp.
2. **Compound Miter & Stair Stringer Cut-Angle Diagram (`CarpentryDiagramCanvas.kt`)**:
   - Interactive blueprint Canvas showing the miter saw blade kerf angle, bevel tilt arc, wall-corner bisector, or stepped stair stringer profile with live rise/run/heel-cut dimension callouts.

## 5. Native Android Superpowers
- **Quick Settings Tile** (`InstantLevelTileService`): 1-tap "Instant Bubble Level" from Android Quick Settings that launches straight into the live Spirit Level screen.
- **Jetpack Glance Home Screen Widget** (`PlumbArcGlanceWidget`): Displays the most recent saved surface angle, roof pitch, and quick-launch deep links to Level and Miter Calc.
- **Static App Shortcuts** (`res/xml/shortcuts.xml`): 3 shortcuts — **Spirit Level** (`plumbarc://level`), **Roof Pitch** (`plumbarc://level?unit=pitch`), and **Miter Calc** (`plumbarc://carpentry`).

## 6. Layout, Accessibility & Resilience Standards
- **Edge-to-Edge**: `enableEdgeToEdge()`, `Scaffold` with `WindowInsets.safeDrawing` / `navigationBarsPadding()`.
- **4-Destination Navigation**: `Level` (Free core), `Carpentry` (Pro Miter/Bevel/Crown + Stair/ADA Ramp + AI Troubleshooter), `Logbook` (Pro Room-backed surface angle logbook & PDF/PNG spec export), `Settings` (Calibration, Detents/Audio, Simulation/Test Tilt Controls, Theme, `Free <-> Pro Preview` switcher, Optional Account).
- **150% Font-Scale & Rotation Resilience**: All chips, tab labels, and metric cards use `maxLines = 1` or `2` with `TextOverflow.Ellipsis`, `verticalScroll` on all screens, `minHeight = 48.dp` on interactive targets, and responsive layouts that never clip in landscape or narrow 360dp viewports.
- **Instant Value**: Opens directly to the live calibrated Spirit Level with a non-blocking, dismissible 1-card calibration quick-tip on first run (never a blocking multi-page onboarding carousel or login wall).
