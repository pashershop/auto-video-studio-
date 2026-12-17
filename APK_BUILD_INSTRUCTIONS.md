# Islamic Auto Video Studio — APK Build & Signing Guide

## 1. Debug APK Build
The project is pre-configured with `debugConfig` signing in `app/build.gradle.kts`.
Run from the project root:
```bash
./gradlew assembleDebug
```
Output APK path:
`app/build/outputs/apk/debug/app-debug.apk`

To install directly via Android Studio, open the project and click **Run** (or **Build > Build Bundle(s) / APK(s) > Build APK(s)**).

## 2. Release APK Signing Instructions
`app/build.gradle.kts` reads release signing credentials from environment variables (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`) with key alias `upload`:

1. Generate an upload keystore (one-time):
   ```bash
   keytool -genkey -v -keystore my-upload-key.jks -keyalg RSA -keysize 2048 -validity 10000 -alias upload
   ```
2. Export environment variables (do not commit passwords or keystores to Git):
   ```bash
   export KEYSTORE_PATH="$(pwd)/my-upload-key.jks"
   export STORE_PASSWORD="your_keystore_password"
   export KEY_PASSWORD="your_key_password"
   ```
3. Build the signed release APK or Play Store AAB:
   ```bash
   ./gradlew assembleRelease
   # or for Play Store bundle:
   ./gradlew bundleRelease
   ```
Outputs:
- Release APK: `app/build/outputs/apk/release/app-release.apk`
- Release AAB: `app/build/outputs/bundle/release/app-release.aab`
