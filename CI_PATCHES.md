# CI source patch record

These patches are applied only to the extracted CI working copy. The original source archive remains immutable and is retained in the build artifact.

## Patch 0001 — Compose vertical scrolling import
- Target: `app/src/main/java/com/krypticslade/humzacareer/MainActivity.kt`
- Reason: The baseline file calls `Modifier.verticalScroll(rememberScrollState())` in two dialog layouts but omitted the `androidx.compose.foundation.verticalScroll` import.
- Change: Add `import androidx.compose.foundation.verticalScroll` immediately after the existing `horizontalScroll` import.
- Scope: Compile-only import correction; no runtime behavior or user data model changes.

## Patch 0002 — API 27 navigation-bar resource qualifier
- Target: `app/src/main/res/values/themes.xml` and `app/src/main/res/values-v27/themes.xml`
- Reason: `android:windowLightNavigationBar` was declared in the unqualified resource set while the app supports Android API 26. Android lint correctly rejected that API-level mismatch.
- Change: Keep the base theme compatible with API 26 and place the same navigation-bar setting in the API-27+ resource variant.
- Scope: Resource compatibility correction; intended appearance remains unchanged on API 27 and newer. API 26 uses the platform default for that flag.
