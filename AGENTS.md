# Daysy — Agent Guidelines

## Widget & Live Preview Parity
- **Always update both the actual widget and the in-app live preview together** whenever changing layout, padding, typography, alignment, visibility rules, colors, or formatting:
  - Actual widget (Glance): `androidApp/src/main/kotlin/com/daysy/app/widget/DaysyWidget.kt`
  - Live preview (Compose): `shared/src/commonMain/kotlin/com/daysy/app/ui/widgetconfig/WidgetConfigScreen.kt`
  - Shared sizing & layout rules: `shared/src/commonMain/kotlin/com/daysy/app/domain/WidgetLayoutSpec.kt`
- Keep shared sizing, padding, typography, and `preferLongUnits` thresholds in `WidgetLayoutCalculator` instead of duplicating numbers in Glance and Compose.

## Responsive Sizing
- Use `SizeMode.Exact` on `DaysyWidget` and derive padding/font sizes from the widget's real `dp` bounds — do not hardcode sizes for a single device or launcher grid.
- Use `DisplayStyle.AUTO` as the default for new format slots so compact/full units adapt to widget width while preserving explicit `COMPACT_UNITS`, `LONG_UNITS`, and `NUMERIC` choices.

## Git, PR & Release Workflow
- **`main` is PR-only**: never push directly to `main`. Create a feature/fix branch, commit changes, and open a Pull Request into `main`.
- **CI check**: every PR to `main` runs `.github/workflows/ci.yml` (`./scripts/verify.sh`). Wait for it to pass before merging.
- **Automated releases**: `androidApp/build.gradle.kts` is the single source of truth for `versionName` and `versionCode`. `.github/workflows/release.yml` triggers only when `androidApp/build.gradle.kts` changes on `main` (or via `workflow_dispatch`), reads `versionName`, skips if tag `v<versionName>` already exists, otherwise runs `./scripts/build_release.sh`, attaches the release APK (`Daysy-<tag>-release.apk` when signing secrets are set, or `Daysy-<tag>-release-unsigned.apk`), and publishes a GitHub Release with auto-generated release notes. Never publish debug APKs in releases.

## Code & Testing
- Keep platform-agnostic logic (domain math, formatting, layout specs, state holders, Compose UI) in `:shared/src/commonMain`.
- Verify changes before committing:
  ```bash
  ./scripts/verify.sh
  ```
- Make the smallest clean change that solves the task. Avoid unnecessary abstractions or unrelated edits.
- Commit all changes after verification with a clear, concise commit message.
