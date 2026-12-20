# Daysy — Design Document

**Date:** 2026-12-20
**Status:** Ready for approval (synced with Stitch project `9665574776300689166`)
**Repository:** Open-source / GitHub-ready generic countdown & count-up app

---

## 1. Intent & Why

Existing countdown and count-up apps tend to feel dated and produce cluttered or poorly designed home screen widgets. Most also lock each event into a single unit (such as days only), making it impossible to see the same milestone in weeks, months, or a custom breakdown at a glance.

**Daysy** is a generic, minimalist countdown and count-up app focused on **modern, native-feeling home screen widgets** that blend naturally with the user's wallpaper and OS theme. Users get deep flexibility over *what time information* a widget displays—including stacking multiple unit formats in the same widget—while keeping visual styling opinionated, clean, and cohesive through curated native defaults.

The app is Android-first for v1, architected with Kotlin Multiplatform so that adding iOS later (SwiftUI + WidgetKit or Compose Multiplatform + WidgetKit) reuses the entire core domain, data layer, and formatting engine without rewriting them.

---

## 2. Goals, Non-Goals, and Anti-Goals

### Goals
- Create, edit, and delete generic countdown and count-up events with an optional **start date** (to support milestone framing and a progress bar).
- Track durations in **hours, days, weeks, months, and years** (no seconds or minutes).
- Configure **multiple format slots** on a single widget (e.g., `WW:DD` as the hero line and `DD` or `MM:DD` stacked underneath), chosen from presets or custom patterns.
- Deliver clean, minimal, readable **native Android home screen widgets** using Jetpack Glance with curated surface styles (Material You dynamic color, light/dark, and translucent/glass-inspired surfaces) that blend with the home screen.
- Keep the project **generic and GitHub-ready** (clean structure, no personal or domain-specific copy).
- Share core logic, persistence, and in-app UI via **Kotlin Multiplatform + Compose Multiplatform**, leaving only home screen widgets native per platform (Glance on Android, WidgetKit on iOS later).

### Non-Goals (v1)
- No seconds or minutes precision (intentionally excluded to keep UI clean and widgets battery-friendly).
- No iOS app target or WidgetKit extension built in v1 (architecture is prepared for it; only Android ships in v1).
- No notifications, reminders, or alarms for reaching events.
- No recurring events (e.g., repeating annual birthdays/anniversaries).
- No accounts, cloud sync, or backend. Everything is local/offline.
- No multi-event list widgets in v1 (one event per widget, deeply configurable).

### Anti-Goals
- **No chaotic customization builders:** Users must *not* be given arbitrary background color pickers, hex inputs, or font pickers. Visual taste is enforced by curated native surfaces and system typography.
- **No fragile cross-platform widget bridges:** Widgets must not duplicate date/formatting math in separate languages or depend on JS/Dart serialization bridges.
- **No excessive battery drain:** Widgets must never wake frequently when their configured formats only need hourly or daily updates.

---

## 3. Constraints

- **Android home screen widget rendering:** Widgets run via `RemoteViews` (via Jetpack Glance). True live background blur (frosted glass blur over dynamic wallpaper) is not reliably supported across Android launchers; the "Glass" surface uses crisp translucent tinting, subtle border/stroke, and Material You / theme-aware alpha so it looks sharp and native across launchers.
- **Precision vs. battery:** Minimum supported unit is hours (`H`). Widgets displaying only `D`/`W`/`M`/`Y` only need to refresh once per local calendar day (at midnight) plus on event edits, timezone/date changes, and device boot. Widgets that include `H` refresh at the top of each hour.
- **Open-source readiness:** Keep all sample data, strings, docs, and README strictly generic.
- **Local-only:** Zero network permissions required in v1.

---

## 4. Approaches Considered

### Option 1: Kotlin Multiplatform (KMP) + Compose Multiplatform + Native Widgets *(Chosen)*
- **Shared (`shared`):** Event model, local database, date/duration math, format pattern parser/renderer, and Compose Multiplatform in-app UI.
- **Android (`androidApp`):** Thin Android entry point plus native **Jetpack Glance** widgets calling the shared Kotlin math & formatter directly.
- **Future iOS (`iosApp` + `WidgetKit`):** Consumes the compiled KMP framework directly; SwiftUI WidgetKit calls the exact same Kotlin formatter with zero logic rewrite.
- **Trade-off:** Slightly more Gradle project structure up front compared to a single-module Android app, in exchange for native widget quality *and* an iOS-ready core from day one.

### Option 2: Pure Native Android (Kotlin + Compose + Glance)
- Simplest initial setup with standard Google tooling.
- **Trade-off:** When adding iOS later, requires either rewriting the math/formatting/data layers in Swift or refactoring them into a KMP module afterward.

### Option 3: Flutter or React Native (+ Native Widgets)
- Single cross-platform UI from day one, aligning with existing JS/Dart familiarity.
- **Trade-off:** Home screen widgets still have to be written natively in Kotlin (Android) and Swift (iOS). That forces duplicating the date math and custom format engine across languages or maintaining brittle background sync bridges—fighting against the core priority of native widget flexibility.

**Decision:** Option 1.

---

## 5. Architecture & Module Layout

```
Daysy/
├── shared/                     # Kotlin Multiplatform module (Android + future iOS)
│   └── src/
│       ├── commonMain/
│       │   ├── domain/         # Event, WidgetConfig, FormatSlot, DurationMath, FormatEngine
│       │   ├── data/           # Local database schema, repositories, preferences
│       │   └── ui/             # Compose Multiplatform screens (Event list, editor, widget config/preview)
│       ├── androidMain/        # Platform drivers (DB driver, clock/timezone helpers)
│       └── commonTest/         # Unit tests for DurationMath, FormatEngine, edge cases
├── androidApp/                 # Android application module
│   └── src/main/
│       ├── MainActivity.kt     # Hosts shared Compose UI
│       ├── widget/             # Jetpack Glance widgets, surface themes, config activity
│       └── worker/             # Refresh scheduling (midnight/hourly + boot/time-change receivers)
└── docs/superpowers/specs/     # Design specs
```

*(When iOS is added later, an `iosApp/` Xcode project and `WidgetKit` extension plug directly into `shared` without altering `shared/src/commonMain`.)*

---

## 6. Domain Model

### Event
- `id`: unique identifier (UUID string)
- `title`: string (required, e.g., "Launch Day", "Trip to Japan")
- `subtitle`: optional string (e.g., "Q2 Milestone")
- `targetDateTime`: local date-time (date required; hour optional when tracking days/weeks/months/years only)
- `startDateTime`: optional local date-time (enables progress bar from `startDateTime` → `targetDateTime`)
- `directionMode`: enum
  - `COUNTDOWN` — counts down to a future `targetDateTime`. Form validation flags a past `targetDateTime` (no negative values). Once a saved countdown reaches its target in real time, it clamps at `0`.
  - `COUNT_UP` — counts up from a past/present `targetDateTime`. Form validation flags a future `targetDateTime` (no negative values).
  - `AUTO` — counts down before `targetDateTime`, automatically switches to counting up ("ago" / "since") after `targetDateTime` passes (default)
- `createdAt`, `updatedAt`: timestamps

### FormatSlot
Represents one rendered line inside a widget (or preview card).
- `id`: unique identifier
- `pattern`: format pattern string (e.g., `WW:DD`, `MM:DD`, `DD`, `YY:MM:DD`, `HH`)
- `displayStyle`: enum
  - `COMPACT_UNITS` — e.g., `20w 3d`, `4m 18d`, `143d`
  - `LONG_UNITS` — e.g., `20 weeks 3 days`, `143 days`
  - `NUMERIC` — e.g., `04:18` (uses the user's separator)
- `showDecimals`: boolean (only applies to single-unit total patterns like `MM`, `WW`, `YY`—e.g., `4.7 months` vs `4 months`; ignored for compound patterns)
- `order`: integer (position in the widget; index 0 is the primary/hero slot)

### WidgetConfig
- `appWidgetId`: Android widget instance ID (keyed per placed widget)
- `eventId`: reference to `Event.id` (nullable if event was deleted → shows clean placeholder prompting re-selection)
- `surfaceStyle`: enum (curated, no arbitrary color pickers)
  - `DYNAMIC` — Material You dynamic wallpaper palette, follows system light/dark *(default)*
  - `LIGHT` — clean neutral light card
  - `DARK` — clean neutral dark card
  - `GLASS` — translucent tinted surface with subtle stroke, follows system light/dark
- `showTitle`: boolean *(default: true)*
- `showTargetDate`: boolean *(default: true)*
- `showProgressBar`: boolean *(default: true if `startDateTime` is set, hidden otherwise)*
- `formatSlots`: ordered list of `FormatSlot` (at least 1 required; recommended cap of 3–4 visible slots depending on widget height)
- `alignment`: enum (`START`, `CENTER`) *(default: `START`)*

---

## 7. Duration Math & Format Engine (`shared/commonMain`)

This is the heart of Daysy and must be pure, deterministic, timezone-aware (`kotlinx-datetime`), and thoroughly unit-tested in `commonTest`.

### Supported Tokens
| Token | Unit | Notes |
|-------|------|-------|
| `Y` / `YY` | Years | Calendar years (`YY` zero-pads to 2 digits in `NUMERIC` mode) |
| `M` / `MM` / `MMM` | Months | Calendar months (distinct from minutes, which do not exist in Daysy). `MM` zero-pads to 2 digits in `NUMERIC` mode; `MMM` is accepted as an alias for `MM`. |
| `W` / `WW` | Weeks | 7-day weeks (`WW` zero-pads to 2 digits in `NUMERIC` mode) |
| `D` / `DD` | Days | Calendar days (`DD` zero-pads to 2 digits in `NUMERIC` mode) |
| `H` / `HH` | Hours | Clock hours (only meaningful when `targetDateTime` has an explicit hour; otherwise treats start of day `00:00`). `HH` zero-pads to 2 digits in `NUMERIC` mode. |

### Pattern Validation & Boundaries *(Builder calls)*
- **Ordering & duplicates:** Tokens must appear in strictly descending unit order (`Y` → `M` → `W` → `D` → `H`) with no duplicates. Out-of-order (e.g., `DD:MM`) or duplicate (e.g., `DD:DD`) patterns fail inline validation with a message suggesting the canonical order (e.g., `MM:DD`).
- **No negative numbers:** `COUNTDOWN` and `COUNT_UP` never render negative durations. Validation blocks saving a past target for `COUNTDOWN` or a future target for `COUNT_UP`; if a live `COUNTDOWN` passes its target, it clamps at `0`. `AUTO` flips seamlessly between `left` and `ago`.
- **Calendar-day vs. elapsed-hour math:** Date-only patterns (containing only `Y`/`M`/`W`/`D`) compute differences using `LocalDate` in the device timezone so "tomorrow" always reads `1 day` regardless of DST transitions. Patterns containing `H`/`HH` compute elapsed hours using `LocalDateTime`/`Instant` in the device timezone.
- **Decimal totals:** When `showDecimals = true` on a single-unit total `MM` or `YY` pattern, divide remaining calendar days by the actual length of the current partial calendar month or year (rather than fixed averages like `30.44` / `365.25`) so decimals progress smoothly from `.0` to `1.0` without jumping backward across month boundaries.

### Breakdown vs. Single-Unit Total
- **Single-unit pattern** (contains one unique unit, e.g. `DD`, `WW`, `MM`, `YY`, `HH`): computes the **total** duration in that single unit. If `showDecimals` is enabled, renders one decimal place (e.g., `20.4w`, `4.7m`); otherwise truncates/rounds down to whole units cleanly (`20w`, `143d`).
- **Compound pattern** (contains 2+ unique units, e.g. `MM:DD`, `WW:DD`, `YY:MM:DD`, `DD:HH`): decomposes the duration greedily from largest unit in the pattern down to smallest in the pattern using **calendar-aware arithmetic** for `Y`/`M` (so month lengths of 28/29/30/31 days and leap years behave intuitively) and exact 7-day / 24-hour math for `W`/`D`/`H`.
  - Example: If `pattern = "WW:DD"` and total is 143 days → `20w 3d` (compact) / `20 weeks 3 days` (long) / `20:03` (numeric).
  - Example: If `pattern = "MM:DD"` → calendar months between start and end, then remaining days.
- **Separators:** Preserves user-chosen separator characters between tokens in `NUMERIC` mode (e.g., `:`, `·`, `/`, space). In `COMPACT_UNITS` and `LONG_UNITS`, renders clean human-readable spacing (`4m 18d`, `4 months 18 days`).
- **Zero & Singular/Plural:** `1 day` vs `2 days`, `1 week` vs `2 weeks`.
- **Progress (`0f..1f`):** When `startDateTime` is set and `startDateTime < targetDateTime`, progress is elapsed / total span clamped to `[0f, 1f]`. When counting up past target, progress stays at `1f` (or hides gracefully depending on builder choice).
- **Direction labels:** Subtle prefix/suffix indicator (e.g., `left` / `remaining` vs `ago` / `elapsed`) when helpful; exact copy kept minimal.
- **Built-in human-readable presets** (shown as chips in the Add/Edit Format Slot sheets so users never have to memorize tokens):
  - `Days` (`DD`)
  - `Weeks` (`WW`)
  - `Weeks & days` (`WW:DD`)
  - `Months & days` (`MM:DD`)
  - `Years, months & days` (`YY:MM:DD`)
  - `Days & hours` (`DD:HH`)
  - **`Custom` unit builder:** Reveals multi-select unit chips (`Years`, `Months`, `Weeks`, `Days`, `Hours`) that always serialize to canonical descending order (`Y → M → W → D → H`) with no duplicates, preventing invalid patterns by construction. (The underlying `FormatEngine` still accepts and validates raw pattern strings for tests and future flexibility.)

---

## 8. Widget Design & Behavior (Android / Jetpack Glance)

### Visual Principles (aligned with Stitch design system)
- **Restraint & legibility:** System typography on Glance home screen widgets (keeping widgets native, fast, and lightweight) with tabular numerals (`tnum`) where supported so stacked numbers align cleanly. In-app Compose UI uses **Daysy Material You** (`Red Hat Display` for hero numerals/headings, `Instrument Sans` for UI/body, `Source Code Pro` for monospace pattern hints) with a warm terracotta fallback palette (`#B5492B`) and full Android 12+ dynamic wallpaper theming when available.
- **Blends with home screen:** No heavy shadows or saturated custom backgrounds. Default surface is `DYNAMIC` (Material You).
- **Curated surfaces:**
  - `DYNAMIC`: wallpaper-derived surface & on-surface colors.
  - `LIGHT` / `DARK`: neutral high-legibility cards.
  - `GLASS`: translucent tinted background (light/dark adaptive) with a thin 1dp subtle border so it reads cleanly on both busy and plain wallpapers.
- **Shapes & spacing:** `28dp` corner radius on widgets, `20dp` on in-app event cards, `16dp` on inputs, full pill on buttons/chips/progress bars.

### Hierarchy & Responsive Sizing
- **Hero slot** (`formatSlots[0]`): large, bold numeral(s).
- **Secondary slots** (`formatSlots[1..n]`): smaller muted lines stacked neatly beneath the hero slot (e.g., `143 days · 4.7 months` or separate lines).
- **Optional metadata:** Event title above/beside, target date label, thin rounded linear progress bar when `startDateTime` is set.
- **Sizing:** Supports `1×1` (badge), `2×1` (compact), `2×2` (square), and `4×2`/resizable layouts via Glance `SizeMode.Responsive`, automatically scaling typography and gracefully trimming overflow secondary lines as the widget shrinks. At `1×1`, renders only the hero value and short truncated title, automatically falling back to compact formatting (e.g., `143d` / `20w 3d`) so `Long` style labels never clip.

### Lifecycle & Updates
- Placing a widget launches the Daysy **Widget Configuration Screen** (showing a live rendered preview matching the selected surface style and format slots).
- **Zero-events flow *(Builder call)*:** If the user places a widget before creating any events, the Widget Configuration screen shows an inline empty state with a "Create Event" button that opens the Create Event screen in-flow and returns with the newly created event pre-selected.
- Tapping an existing placed widget opens the event detail / quick edit screen in the app (with a shortcut to reconfigure that widget).
- **Smart scheduling:**
  - Inspect placed widgets: if *any* widget uses `H`/`HH`, schedule an hourly refresh boundary.
  - Otherwise, schedule a single daily refresh shortly after local midnight (`00:00`).
  - Also refresh immediately on: event create/update/delete, widget config save, `ACTION_DATE_CHANGED`, `ACTION_TIMEZONE_CHANGED`, `ACTION_TIME_CHANGED`, and `ACTION_BOOT_COMPLETED`.
- Deleting an event updates any linked widget cleanly to a minimal "Event removed — tap to select" state rather than crashing or disappearing.

---

## 9. In-App UI (Compose Multiplatform in `shared`)

Aligned with the **Daysy Widget App** Stitch project (`9665574776300689166`), the app keeps v1 tight across 3 screens and 2 modal bottom sheets:
1. **Events Home:** Clean, minimal list of events matching the Stitch design—fixed default display (`WW:DD` hero line with `DD` days left/ago + target date underneath; no per-event format field, keeping all custom multi-slot formatting exclusive to widgets). Shows title, optional subtitle, date, and optional progress bar. FAB to add an event; top-bar shortcut to widget configuration. When zero events exist, shows the calm **Empty State** with a `Create first event` CTA.
2. **Create / Edit Event:** Title, optional subtitle, target date (with optional hour toggle), optional start date toggle (for progress tracking), direction mode (`Auto` / `Countdown` / `Count up`) with validation preventing past targets for `Countdown` and future targets for `Count up`, a **Configure widget** shortcut card (pin or customize a widget for this event), and delete action (when editing). Simple live duration preview at the top.
3. **Widget Configuration & Preview:** Reused both when placing a new widget on the home screen *and* when editing a placed widget from the app. Includes:
   - Event picker (with inline Create Event flow when zero events exist)
   - Live widget preview card on a subtle neutral/wallpaper-like backdrop with a **size preview switcher** (`4×2`, `2×2`, `2×1`, `1×1`) showing how the widget adapts when resized on the launcher
   - Surface selector (`Dynamic`, `Light`, `Dark`, `Glass`)
   - Display toggles (Title, Target date, Progress bar)
   - Alignment toggle (`Start`, `Center`)
   - Format slots list (reorderable; tapping a slot opens Edit, tapping "Add format slot" opens Add)
4. **Add Format Slot *(bottom sheet)*:** Live output preview, human-readable preset chips (`Days`, `Weeks`, `Weeks & days`, `Months & days`, `Years, months & days`, `Days & hours`, `Custom`), `Display style` segmented control (`Compact` / `Long` / `Numeric`), `Show decimals` toggle (enabled only for single-unit totals), and `Add slot` action.
5. **Format Slot Editor *(bottom sheet)*:** Same controls as Add, plus slot position subtitle (e.g., `Slot 1 · Hero line`), the **"Pick units to combine"** multi-select chips (`Years`, `Months`, `Weeks`, `Days`, `Hours`) shown when `Custom` is selected, and `Remove` + `Save slot` actions.

*(The Stitch `Widget Surface & Size Options` board serves as the visual reference for Glance's responsive `1×1`, `2×1`, `2×2`, `4×2` layouts, centered count-up layout, and deleted-event fallback state.)*

---

## 10. What's Left to the Builder

The builder is free to choose sensible, modern defaults for:
- Exact Kotlin, Gradle, Compose Multiplatform, Jetpack Glance, and `kotlinx-datetime` dependency versions.
- Local persistence implementation in `shared` (e.g., **SQLDelight** or **Room KMP**; recommend whichever integrates cleanly with current KMP tooling).
- Dependency injection approach (lightweight manual DI or Koin KMP).
- Exact spacing tokens, corner radii, alpha percentages for the `GLASS` surface, and Material 3 typography scale.
- Exact `WorkManager` / `AlarmManager` strategy for midnight/hourly widget refreshes on Android (favoring battery-friendly exactness without triggering unnecessary `SCHEDULE_EXACT_ALARM` permissions if avoidable).
- Package name / app icon placeholder / open-source license header (keep generic, e.g. `com.daysy.app` or similar placeholder until user confirms).
- Whether `shared` iOS targets are scaffolded as inactive/ready-to-enable Gradle targets in v1 or wired up cleanly only when iOS work begins.
