<div align="center">
  <img src="docs/assets/banner.jpg" alt="Daysy — Countdown & count-up widgets, distilled." width="100%" />

  <br /><br />

  <h1>
    <img src="docs/assets/logo.jpg" alt="Daysy logo" width="32" align="absmiddle" />
    Daysy
  </h1>

  <p>
    <strong>Minimalist, native Android countdown &amp; count-up widgets powered by Kotlin Multiplatform.</strong><br />
    Stack multiple time formats in one widget. Scale cleanly across every launcher grid. Stay offline and battery-friendly.
  </p>

  <!-- GitHub Widgets & Status Badges -->
  <p>
    <a href="https://github.com/manojvignesh/Daysy/actions/workflows/ci.yml">
      <img src="https://img.shields.io/github/actions/workflow/status/manojvignesh/Daysy/ci.yml?branch=main&style=for-the-badge&logo=githubactions&label=CI&labelColor=1B110E" alt="CI status" />
    </a>
    <a href="https://github.com/manojvignesh/Daysy/releases/latest">
      <img src="https://img.shields.io/github/v/release/manojvignesh/Daysy?style=for-the-badge&logo=github&color=B5492B&labelColor=1B110E" alt="Latest release" />
    </a>
    <a href="https://github.com/manojvignesh/Daysy/stargazers">
      <img src="https://img.shields.io/github/stars/manojvignesh/Daysy?style=for-the-badge&logo=github&color=B5492B&labelColor=1B110E" alt="GitHub stars" />
    </a>
    <a href="https://github.com/manojvignesh/Daysy/network/members">
      <img src="https://img.shields.io/github/forks/manojvignesh/Daysy?style=for-the-badge&logo=github&color=005C6E&labelColor=1B110E" alt="GitHub forks" />
    </a>
    <a href="https://github.com/manojvignesh/Daysy/issues">
      <img src="https://img.shields.io/github/issues/manojvignesh/Daysy?style=for-the-badge&color=D97706&labelColor=1B110E" alt="GitHub issues" />
    </a>
    <a href="https://github.com/manojvignesh/Daysy/commits/main">
      <img src="https://img.shields.io/github/last-commit/manojvignesh/Daysy?style=for-the-badge&color=77574E&labelColor=1B110E" alt="Last commit" />
    </a>
    <img src="https://img.shields.io/github/repo-size/manojvignesh/Daysy?style=for-the-badge&color=53433F&labelColor=1B110E" alt="Repo size" />
  </p>

  <!-- Tech Stack Badges -->
  <p>
    <img src="https://img.shields.io/badge/Kotlin_Multiplatform-2.1-7F52FF?style=flat-square&logo=kotlin&logoColor=white" alt="Kotlin Multiplatform" />
    <img src="https://img.shields.io/badge/Compose_Multiplatform-1.7-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white" alt="Compose Multiplatform" />
    <img src="https://img.shields.io/badge/Jetpack_Glance-1.1-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Jetpack Glance" />
    <img src="https://img.shields.io/badge/SQLDelight-2.0-005C6E?style=flat-square&logo=sqlite&logoColor=white" alt="SQLDelight" />
    <img src="https://img.shields.io/badge/Android-API_26%2B-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Android API 26+" />
    <img src="https://img.shields.io/badge/100%25_Offline-No_Tracking-B5492B?style=flat-square" alt="100% Offline" />
  </p>

  <p>
    <a href="https://manojvignesh.github.io/Daysy/">Website</a> •
    <a href="#why-daysy">Why Daysy?</a> •
    <a href="#widget-showcase">Widgets</a> •
    <a href="#app-experience">App UI</a> •
    <a href="#format-engine">Format Engine</a> •
    <a href="#architecture">Architecture</a> •
    <a href="#getting-started">Getting Started</a> •
    <a href="#roadmap">Roadmap</a>
  </p>
</div>

---

## Why Daysy?

Most countdown apps are cluttered, dated, and lock every widget into a single rigid unit — forcing you to choose between *days* **or** *weeks* **or** *months*. Worse, they drown you in chaotic color pickers that look out of place on a modern home screen.

**Daysy** flips that around:

| | Traditional Countdown Apps | **Daysy** |
| :--- | :--- | :--- |
| **Time Formats** | One fixed unit per widget | **Stack multiple custom format slots** (`141 days`, `20w 1d`, `4m 20d`) in one widget |
| **Sizing & Grids** | Breaks or pads excessively across launchers | **`SizeMode.Exact` responsive scaling** for any device & grid (1×1 → 4×2+) |
| **Unit Labels** | Always cramped or always truncated | **`Auto` style** expands `141d` → `141 days` automatically as you resize wider |
| **Visual Taste** | Chaotic hex pickers & jarring fonts | **4 curated native surfaces**: Material You Dynamic, Light, Dark, and Glass |
| **Privacy** | Accounts, ads, cloud sync | **100% local & offline** — zero network permissions |
| **Battery** | Constant polling every minute | **Smart scheduling** — refreshes once at midnight (or hourly only when using `H`) |
| **Cross-Platform** | Rewritten per OS | **KMP core** ready for iOS + WidgetKit with zero duplicated math |

---

## Widget Showcase

<div align="center">
  <img src="docs/assets/widget-showcase.jpg" alt="Daysy widgets across 1x1 Dark, 2x1 Light, 2x2 Glass, and 4x2 Dynamic surfaces" width="100%" />
</div>

### Curated Native Surfaces

Every widget blends naturally with your wallpaper and OS theme without manual color-tweaking:

| Surface | Description | Best For |
| :--- | :--- | :--- |
| **Dynamic** | Pulls live Material You `GlanceTheme` colors directly from your wallpaper | Android 12+ cohesive home screens |
| **Light** | Crisp warm alabaster (`#FFF8F6`) with terracotta accents | Bright or minimalist wallpapers |
| **Dark** | Deep warm espresso (`#1B110E`) with soft peach & teal accents | AMOLED / dark home screens |
| **Glass** | Translucent tint with a crisp 1dp border stroke (launcher-safe) | Rich photography wallpapers |

### True Responsive Sizing

Instead of rigid device-specific buckets, Daysy uses **`SizeMode.Exact`** and a shared **`WidgetLayoutCalculator`** so padding, typography, line count, and unit verbosity adapt dynamically to the *actual* `dp` dimensions your launcher provides.

| Widget Size | Layout Behavior | `Auto` Unit Style | Secondary Lines |
| :--- | :--- | :--- | :--- |
| **1×1** | Compact badge, tight padding, bold hero number | Compact (`141d`) | Hidden |
| **2×1** | Horizontal hero + direction label (`left` / `ago`) | Compact (`141d left`) | Up to 1 |
| **2×2** | Full vertical stack with title, date & progress bar | Compact (`20w 1d left`) | All slots |
| **3×1 / 4×1 / 4×2** | Wide header row, expanded typography, full units | **Full (`141 days left`)** | All slots |

---

## App Experience

<div align="center">
  <img src="docs/assets/app-screens.jpg" alt="Daysy Material 3 UI — Events Home, Widget Configuration with Live Preview, and Format Slot Editor" width="100%" />
</div>

Built with **Compose Multiplatform** and Material 3, synced with the **Daysy Stitch Design System**:

- **Events Home** — Clean list of countdown, count-up, and auto-switching events with milestone progress bars.
- **Create / Edit Event** — Optional start date (enables progress bar) and optional hour (unlocks `HH` precision).
- **Configure Widget & Live Preview** — Resize preview (`4×2`, `2×2`, `2×1`, `1×1`) powered by the **exact same `WidgetLayoutCalculator`** as the real home screen widget — what you see in preview is what lands on your launcher.
- **Format Slot Editor** — Pick presets or build custom unit combinations, toggle decimals for single-unit totals, and switch between **`Auto` | `Short` | `Full` | `Num`**.

### Brand Palette

| Role | Color | Hex |
| :--- | :--- | :--- |
| Seed / Primary | ![#B5492B](https://img.shields.io/badge/-%23B5492B-B5492B?style=flat-square) | `#B5492B` |
| Deep Surface (Dark) | ![#1B110E](https://img.shields.io/badge/-%231B110E-1B110E?style=flat-square) | `#1B110E` |
| Warm Canvas (Light) | ![#FFF8F6](https://img.shields.io/badge/-%23FFF8F6-FFF8F6?style=flat-square) | `#FFF8F6` |
| Tertiary Accent (Teal) | ![#005C6E](https://img.shields.io/badge/-%23005C6E-005C6E?style=flat-square) | `#005C6E` |
| Highlight (Amber) | ![#D97706](https://img.shields.io/badge/-%23D97706-D97706?style=flat-square) | `#D97706` |

---

## Shortcuts & Quick Actions

You don't always have to open Daysy and tap through menus to add an event or set up a widget:

- **App shortcuts** — Long-press the Daysy icon on your home screen to jump straight into **New Event** or **Add Widget**.
- **Links & automation** — Daysy supports simple links (`daysy://...`) so shortcuts, automation apps, and AI assistants can open a pre-filled event, create one right away, or prompt you to add a widget for it.
- **Always in your control** — Android asks for your confirmation before placing a new widget on your home screen.

---

## Format Engine

Each widget holds an ordered list of **format slots**. Slot `0` renders as the bold hero metric; subsequent slots stack cleanly beneath it.

### Display Styles

| UI Label | Enum | `< 260dp` (1×1 / 2×1 / 2×2) | `>= 260dp` (3×1 / 4×1 / 4×2) |
| :--- | :--- | :--- | :--- |
| **Auto** *(default)* | `DisplayStyle.AUTO` | `141d` · `20w 1d` | `141 days` · `20 weeks 1 day` |
| **Short** | `DisplayStyle.COMPACT_UNITS` | `141d` · `20w 1d` | `141d` · `20w 1d` |
| **Full** | `DisplayStyle.LONG_UNITS` | `141d` *(on 1×1)* / `141 days` | `141 days` · `20 weeks 1 day` |
| **Num** | `DisplayStyle.NUMERIC` | `141` · `20:01` | `141` · `20:01` |

### Supported Units & Direction Modes

- **Units:** Years (`Y`), Months (`M`), Weeks (`W`), Days (`D`), Hours (`H`) — *no seconds or minutes by design*.
- **Decimals:** Optional 1-decimal totals for single-unit `Y`, `M`, `W` (e.g. `4.6 months`, `20.1 weeks`).
- **Directions:**
  - `AUTO` — counts down until the target passes, then seamlessly switches to counting up (`ago`).
  - `COUNTDOWN` — counts down to a future target (clamps at `0` when reached).
  - `COUNT_UP` — counts up from a past milestone.

---

## Architecture

Daysy separates platform-agnostic domain math, persistence, layout specs, and in-app UI inside `:shared` so the Android app stays thin — and a future **iOS + WidgetKit** target plugs directly into the same compiled KMP framework.

### Module & Platform Overview

```mermaid
flowchart LR
    subgraph Shared[":shared (Kotlin Multiplatform)"]
        direction TB
        Domain["domain/\nDurationMath • FormatEngine\nPatternParser • WidgetLayoutSpec"]
        Data["data/\nSQLDelight Schema\nEvent & WidgetConfig Repos"]
        UI["ui/\nCompose Multiplatform\nHome • Editor • Config & Preview"]
        UI --> Data
        UI --> Domain
        Data --> Domain
    end

    subgraph Android[":androidApp (Ships Today)"]
        direction TB
        Main["MainActivity\n(Hosts Compose UI)"]
        Glance["DaysyWidget\n(Jetpack Glance • SizeMode.Exact)"]
        Worker["WidgetRefreshScheduler\n(WorkManager + System Receivers)"]
    end

    subgraph FutureIOS["iosApp (Roadmap)"]
        direction TB
        SwiftUI["SwiftUI Host"]
        WidgetKit["WidgetKit Extension"]
    end

    Main --> UI
    Glance --> Domain
    Glance --> Data
    Worker --> Data
    SwiftUI -.-> Shared
    WidgetKit -.-> Domain
```

### Live Preview & Widget Parity

Both the in-app Compose live preview and the real Jetpack Glance home screen widget consume the **single source of truth** in `WidgetLayoutCalculator`:

```mermaid
flowchart TD
    Size["Actual Width × Height (dp)"] --> Calc["WidgetLayoutCalculator.layoutFor()"]
    Calc --> Spec["WidgetLayoutSpec\n(is1x1, isCompactHeight, isWide,\npreferLongUnits, padding, maxLines)"]
    Spec --> Engine["FormatEngine.format()\n(AUTO expands when width >= 260dp)"]
    Spec --> Type["WidgetLayoutCalculator.typographyFor()\n(Dynamic hero / direction / secondary sp)"]
    Engine --> Glance["DaysyWidget (Glance)"]
    Type --> Glance
    Engine --> Preview["WidgetLivePreviewSection (Compose)"]
    Type --> Preview
```

### Battery-Friendly Refresh Flow

```mermaid
sequenceDiagram
    participant User
    participant App as Daysy App / Config
    participant Scheduler as WidgetRefreshScheduler
    participant WM as WorkManager
    participant Widget as DaysyWidget

    User->>App: Save event or widget config
    App->>Widget: Immediate update
    App->>Scheduler: Evaluate format slots
    alt Any slot uses Hours (H)
        Scheduler->>WM: Schedule next top-of-hour refresh
    else Date-only slots (Y / M / W / D)
        Scheduler->>WM: Schedule next local midnight refresh
    end
    Note over WM,Widget: Also triggered on BOOT_COMPLETED,<br/>TIME_SET, TIMEZONE_CHANGED & DATE_CHANGED
    WM->>Widget: Render updated RemoteViews
```

---

## Project Structure

```text
Daysy/
├── shared/
│   └── src/
│       ├── commonMain/
│       │   ├── kotlin/com/daysy/app/
│       │   │   ├── domain/       # Models, DurationMath, PatternParser, FormatEngine, WidgetLayoutSpec
│       │   │   ├── data/         # SQLDelight repositories & driver factory
│       │   │   └── ui/           # Compose Multiplatform screens, theme & components
│       │   └── sqldelight/       # Database schema (.sq)
│       ├── androidMain/          # Android SQLite driver
│       ├── commonTest/           # Domain, formatter, parser, theme & state-holder tests
│       └── androidUnitTest/      # Repository tests
├── androidApp/
│   └── src/
│       ├── main/
│       │   ├── kotlin/com/daysy/app/
│       │   │   ├── widget/       # DaysyWidget, Receiver, RefreshWorker, Policy & Scheduler
│       │   │   ├── MainActivity.kt
│       │   │   └── WidgetConfigActivity.kt
│       │   └── res/              # Glass drawables, widget metadata, launcher icons
│       └── test/                 # WidgetRefreshPolicy unit tests
├── docs/
│   ├── assets/                   # README banner, logo & showcases
│   └── superpowers/              # Design specs & MVP implementation plan
└── AGENTS.md                     # Contributor & coding agent guidelines
```

---

## Getting Started

### Prerequisites
- **JDK 21** (e.g., `brew install openjdk@21`)
- **Android SDK** (`compileSdk 36`, `minSdk 26`)
- **Android Studio** (or CLI tools + emulator/device)

### Build & Run

```bash
# Clone the repository
git clone https://github.com/manojvignesh/Daysy.git
cd Daysy

# Run all unit tests & build the debug APK
./scripts/verify.sh

# Install on a connected device or emulator
adb install -r androidApp/build/outputs/apk/debug/androidApp-debug.apk
```

---

## Roadmap

- [x] Core KMP domain layer (`DurationMath`, `PatternParser`, `FormatEngine`)
- [x] SQLDelight local persistence for events & stacked widget configs
- [x] Compose Multiplatform UI (Home, Editor, Widget Config, Format Slot Sheets)
- [x] Jetpack Glance widgets with Dynamic, Light, Dark & Glass surfaces
- [x] Smart midnight / hourly refresh scheduling + system time-change receivers
- [x] `SizeMode.Exact` responsive scaling & live preview parity via `WidgetLayoutCalculator`
- [x] `DisplayStyle.AUTO` (compact on small widgets, full units on wide widgets)
- [x] App shortcuts, quick links & one-tap widget pinning prompts
- [x] **GitHub Actions CI/CD** — PR verification (`ci.yml`) & automated tagged APK releases (`release.yml`)
- [ ] **iOS target (`iosApp` + `WidgetKit`)** — reusing `:shared` directly
- [ ] Optional bundled display typography (`Red Hat Display`, `Instrument Sans`, `Source Code Pro`)

---

## Contributing & Releases

`main` is protected as **PR-only**:

1. Branch off `main`, make your changes, and run `./scripts/verify.sh`.
2. Open a Pull Request — `.github/workflows/ci.yml` automatically runs unit tests, builds the debug APK, and uploads it as a PR artifact.
3. Bump `versionName` / `versionCode` in `androidApp/build.gradle.kts` when cutting a release (or run `./scripts/bump_version.sh vX.Y.Z`). Merging into `main` triggers `.github/workflows/release.yml` only when `versionName` is new, builds and signs `Daysy-<tag>-release.apk` (using repository signing secrets), and publishes a GitHub Release with auto-generated release notes.

Before sending a PR, please review [AGENTS.md](AGENTS.md) — especially the **Widget & Live Preview Parity** rule (always update `DaysyWidget.kt` and `WidgetConfigScreen.kt` together through `WidgetLayoutCalculator`).

---

<div align="center">
  <img src="docs/assets/logo.jpg" alt="Daysy logo" width="48" />
  <br />
  <p>
    Built with Kotlin Multiplatform, Compose &amp; Jetpack Glance.<br />
    If you like <strong>Daysy</strong>, consider giving the repo a ⭐!
  </p>
  <a href="https://github.com/manojvignesh/Daysy/stargazers">
    <img src="https://img.shields.io/github/stars/manojvignesh/Daysy?style=social" alt="Star Daysy on GitHub" />
  </a>
</div>
