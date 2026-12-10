# Build APK with GitHub Actions

1. Open the repository's **Actions** tab.
2. Select **Build Android APK** and run **Run workflow** (or push to main).
3. Download the `RenderDragonLauncher-debug` artifact from the workflow summary.

Uses JDK 17, Android SDK 35, NDK 27.0.12077973, and Gradle 8.7. The workflow builds the Android project; native MBL2/CustomBuffers binaries are intentionally not included in this public repository.
