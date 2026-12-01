# PlumbArc (`io.appfactory.plumbarc`) — Product & Engineering Spec

- **Slug**: `plumb-arc`
- **Cluster**: Precision Sensor Carpentry & Leveling Instruments
- **Tagline**: Calibrated dual-axis bubble level, digital inclinometer, roof-pitch gauge & miter angle calculator with zero ads.
- **Primary ASO Keyword**: `bubble level inclinometer no ads`
- **Secondary ASO Keywords**: `digital spirit level offline android`, `roof pitch calculator angle finder`, `miter saw angle stair stringer calculator`, `clinometer degree slope meter`

## Design Archetype & Visual Identity
Anodized Machinist & Laser-Etched Brass Level — brushed aluminum (#EEF0F2) / CNC gunmetal (#101316) surfaces, spirit-vial chartreuse (#84CC16) & plumb-line cyan (#06B6D4), Chakra Petch industrial numerals + JetBrains Mono 0.1° precision readouts, and an interactive Canvas Dual-Axis Liquid Vial & 360° Bullseye Tilt Gauge with spring-damped bubble physics and haptic 0°/45°/90° detents.

## Native Android Superpower
Quick Settings Tile ('Instant Bubble Level') + Glance Widget ('Saved Surface Angles & Pitch Reference') + App Shortcuts ('Spirit Level', 'Roof Pitch', 'Miter Calc').

## Core Hardware / Algorithmic Engine
Android TYPE_ROTATION_VECTOR / TYPE_ACCELEROMETER low-pass complementary filter with 2-point user surface calibration & relative-zero tare mode, multi-unit slope engine (degrees, % grade, X:12 roof pitch, mm/m), miter/bevel/compound-crown/stair-stringer trigonometry engine + deterministic simulated tilt mode for emulator/CI testing, Room DB (exportSchema = true).

## Free Tier Features (Generous, 100% Offline, Zero Ads)
- Calibrated horizontal, vertical, and 360° bullseye bubble level with oversized high-contrast digital readout (zero ads)
- Instant unit switcher: Degrees (0.1°), Percent Grade (%), Roof Pitch (X:12), and mm/m slope
- Relative Zero (Tare) mode to measure angle difference between two surfaces + Hold/Lock reading button
- Haptic detent and optional audio tone lock-in at 0°, 45°, and 90° for hands-free alignment
- Quick Settings Tile for 1-tap instant leveling from anywhere

## Pro Tier Features (Local `Free <-> Pro Preview` Toggle via `EntitlementRepository`)
- Miter, Bevel & Compound Crown-Molding Saw Angle Calculator with visual cut-angle Canvas diagram
- Stair Stringer & Ramp ADA Slope Layout Planner (rise, run, tread count, stringer length & heel cut)
- Saved Surface Angle & Jobsite Measurement Logbook (Room DB with room/project tags & delta comparisons)
- Printable Jobsite Angle & Stair Spec Sheet PDF/PNG Export
- AI Carpentry & Slope Troubleshooter (Gemini via Firebase AI Logic in src/play/, offline rule engine in src/foss/): validates stair/ramp code compliance and explains compound miter/crown-molding saw setup.

## PRO Tier AI Feature (Firebase AI Logic / Gemini in `src/play/`, Offline Heuristic in `src/foss/`)
AI Carpentry & Slope Troubleshooter (Gemini via Firebase AI Logic in src/play/, offline rule engine in src/foss/): validates stair/ramp code compliance and explains compound miter/crown-molding saw setup.

## Required Maestro E2E Flows
- `.maestro/launch-and-level-calibration.yaml`
- `.maestro/unit-switch-and-relative-tare.yaml`
- `.maestro/pro-preview-and-miter-calc.yaml`
