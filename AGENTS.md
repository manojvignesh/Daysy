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

## Code & Testing
- Keep platform-agnostic logic (domain math, formatting, layout specs, state holders, Compose UI) in `:shared/src/commonMain`.
- Verify changes before finishing:
  ```bash
  export JAVA_HOME="/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home"
  ./gradlew :shared:testDebugUnitTest :androidApp:assembleDebug :androidApp:testDebugUnitTest
  ```
- Make the smallest clean change that solves the task. Avoid unnecessary abstractions or unrelated edits.
- Commit all changes after verification with a clear, concise commit message.
