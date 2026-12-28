# NCERT Pathshala AI

Learn. Practice. Listen. Revise. Succeed.

Android app (Kotlin, Jetpack Compose, Material 3, MVVM, Hilt) for government exam preparation on an NCERT foundation.

**Current state:** Phase 1 (foundation) source is written but **has never been built or run**. See `PROJECT_STATUS.md`. There is no APK yet; use one of the routes below to create it.

| Item | Value |
|---|---|
| Package | `com.ncertpathshala.ai` |
| Android | 7.0 (API 24) or newer |
| Toolchain | JDK 17+, Gradle 9.5.1 (wrapper), AGP 9.3.3, Kotlin 2.4.21, SDK platform 37.1 |

## Route A: GitHub Actions (nothing to install)

1. Create a **private** GitHub repository.
2. From this folder:
   ```bash
   git init
   git add .
   git update-index --chmod=+x gradlew
   git commit -m "Phase 1 foundation"
   git branch -M main
   git remote add origin https://github.com/<your-account>/<your-repo>.git
   git push -u origin main
   ```
   Upload with git rather than the web page: drag-and-drop can skip the hidden `.github` folder.
3. Open the repository's **Actions** tab and the **Android CI** run.
4. Wait for all jobs to pass, then download the `ncert-pathshala-ai-debug-apk` artifact from the run page and unzip it to get `app-debug.apk`.
5. The tester APK is published only when the build, unit tests, lint and all emulator jobs pass. The `unverified-debug-apk` artifact is for developers only.

If a step fails, keep the log: it is the first real build feedback for this project.

## Route B: Android Studio on Windows

1. Install an Android Studio release that supports API 37.1 and AGP 9.3 (Quail 4, 2026.1.4, or newer).
2. **File > Open** and select the `ncert-pathshala-ai` folder.
3. In **Tools > SDK Manager**, install **Android SDK Platform 37.1** and **Build-Tools 36.0.0**.
4. Wait for Gradle sync to finish. Internet access to Google Maven and Maven Central is required.
5. **Build > Build APK(s)** (menu wording varies slightly between versions).
6. The APK is at `app\build\outputs\apk\debug\app-debug.apk`.

## Route C: VS Code or a terminal on Windows

1. Install **JDK 17** (for example Eclipse Temurin) and set `JAVA_HOME`.
2. Download the Android **Command line tools** from the Android developer site and unzip them so that `sdkmanager.bat` is at `C:\Android\cmdline-tools\latest\bin\`.
3. In PowerShell:
   ```powershell
   $env:ANDROID_HOME = "C:\Android"
   & "$env:ANDROID_HOME\cmdline-tools\latest\bin\sdkmanager.bat" --licenses
   & "$env:ANDROID_HOME\cmdline-tools\latest\bin\sdkmanager.bat" "platform-tools" "platforms;android-37.1" "build-tools;36.0.0"
   ```
4. Open the project folder in VS Code and create `local.properties` containing `sdk.dir=C\:\\Android`.
5. In the VS Code terminal:
   ```powershell
   .\gradlew.bat assembleDebug
   .\gradlew.bat testDebugUnitTest lintDebug
   .\gradlew.bat connectedDebugAndroidTest   # needs a connected phone or running emulator
   ```

## Install on a phone

**Copy the file:** send `app-debug.apk` to the phone, tap it in the Files app, allow "Install unknown apps" for that app when asked, then tap **Install**. A managed work phone may block this.

**Or with adb:** enable **Developer options > USB debugging**, connect the phone, then run `adb install -r app-debug.apk`.

A debug APK is for testing only. Each build machine (including each CI run) may sign with a different debug key, so uninstall the old version if Android refuses an update.

## See the app in Tamil

Set the phone language to Tamil, or on Android 13+ use **Settings > Apps > NCERT Pathshala AI > Language**. An in-app language switch is Phase 2 work.

## Structure

```
app/src/main/java/com/ncertpathshala/ai/
  core/      common UI, navigation, theme
  data/      repository implementations
  di/        Hilt modules
  domain/    models and repository interfaces
  feature/   home, learning, audio, practice, profile
```
Packages for database, network and other features are added by the phase that first needs them.
