# Contributing

Thank you for helping keep **Day Dots** simple, accurate, and minimal!

## Guiding Principle

**Strict minimalism.** Changes to the home-screen widget itself must not add text, labels, dates, percentages, icons, borders, shadows, buttons, or animations. The widget should remain pure dots on a pure-black (or transparent) background.

## Before Opening a Pull Request

1. Run the standalone logic tests:
   ```bash
   javac tests/AllYearsTest.java && java -cp tests AllYearsTest
   ```
2. Verify the Android build succeeds with zero external dependencies and API 26–36 compatibility.
3. Never commit signing keys, `keystore.properties`, `local.properties`, or IDE files.
4. Keep changes focused and describe what you tested in your PR.
