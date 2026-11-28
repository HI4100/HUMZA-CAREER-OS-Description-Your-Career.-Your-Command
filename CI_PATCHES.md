# CI source patch record

## Patch 0001 — Compose vertical scrolling import
- Target: `app/src/main/java/com/krypticslade/humzacareer/MainActivity.kt`
- Reason: The baseline file calls `Modifier.verticalScroll(rememberScrollState())` in two dialog layouts but omitted the `androidx.compose.foundation.verticalScroll` import.
- Change: Add `import androidx.compose.foundation.verticalScroll` immediately after the existing `horizontalScroll` import.
- Scope: Compile-only import correction; no runtime behavior or user data model changes.
- Applied to the extracted CI working copy after the original archive has passed SHA-256 and ZIP checks.
- CI artifact must include both the original archive and a patched full-source ZIP so the source corresponding to the compiled APK is available.
