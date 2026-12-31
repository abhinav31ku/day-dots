# Changelog

All notable changes to **Day Dots** are documented here.

## [2.0.0] - 2026-12-30

### Changed
- Generalized from a 2027-only tracker to **every year automatically**, including leap years (`365` days normal, `366` days leap).
- Updated `DotGridRenderer` to use `LocalDate.lengthOfYear()` and `LocalDate.getDayOfYear() - 1` dynamically.
- Renamed package and app from `Day Dots 2027` (`com.minimal.daydots2027`) to `Day Dots` (`com.minimal.daydots`).
- Isolated legacy API 26–29 `WindowInsets` fallback in `MainActivity` for zero compiler warnings.

### Added
- Standalone leap-year & century-rule test suite (`tests/AllYearsTest.java`).
- GitHub repository layout with CI workflow, preview screenshots, MIT license, build script, and documentation.

## [1.0.0] - 2026-12-30

### Added
- Initial Android 16 (API 36) compatible native home-screen widget targeting 2027.
- Minimalist `5×3` monochromatic `25×15` circular dot grid with pure-black background.
- Automatic local-midnight alarm, date/time/timezone/boot broadcast handling, and 1-tap widget pinning helper.
