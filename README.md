# NCERT Pathshala AI

Learn. Practice. Listen. Revise. Succeed.

Android app (Kotlin, Jetpack Compose, Material 3, MVVM, Hilt) for government exam preparation on an NCERT foundation.

**Current state:** Phases 1 and 2 are verified. Phases 3 to 9 (accounts, content, learning, AI, audio, examinations, analytics) are written but **not yet built**. Study content is original development sample text, not NCERT material. See `PROJECT_STATUS.md`.

| Item | Value |
|---|---|
| Package | `com.ncertpathshala.ai` |
| Android | 7.0 (API 24) or newer |
| Toolchain | JDK 17+, Gradle 9.5.1 (wrapper), AGP 9.3.3, Kotlin 2.4.21, SDK platform 37.1 |

## Route A: GitHub Actions (nothing to install)

1. Use a **private** GitHub repository.
2. Commit your changes and push the branch with git (drag-and-drop upload can skip the hidden `.github` folder).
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

## Firebase setup (sign-in and profile)

The app builds and runs without this; the account screens then say that sign-in is not configured.

1. In the [Firebase console](https://console.firebase.google.com) create a project.
2. **Add app > Android**, package name `com.ncertpathshala.ai`. Download `google-services.json` and put it at `app/google-services.json`. It is listed in `.gitignore`.
3. **Authentication > Get started > Sign-in method > Email/Password**: enable it. Keep **Email enumeration protection** on (**Authentication > Settings > User actions**).
4. **Firestore Database > Create database**, in **production mode**. The location cannot be changed later; choose one close to your students.
5. Publish the rules: open **Firestore Database > Rules**, replace the text with the contents of `firestore.rules`, and click **Publish**. Or from a terminal (Node 22+):
   ```bash
   npx firebase-tools login
   npx firebase-tools deploy --only firestore:rules --project YOUR_PROJECT_ID
   ```
6. **So that the CI tester APK can sign in (optional):** in GitHub, **Settings > Secrets and variables > Actions > New repository secret**, name `GOOGLE_SERVICES_JSON`, value the whole file.

Never add a service account key to this repository; the app does not need one.

### App Check

Leave enforcement **off** until tokens show as verified in the console's App Check metrics.

- **Debug builds** use the debug provider. Run the app, find the debug token in Logcat (search for `DebugAppCheckProvider`), then add it under **App Check > Apps > Manage debug tokens**. Keep the token private.
- **Release builds** use Play Integrity. This needs release signing and a Play Console listing (Phase 10): link the Cloud project under **App integrity** and register the SHA-256 fingerprint in App Check.

### Account tests

CI runs them against local Firebase emulators with the project ID `demo-pathshala`, which needs no credentials. To run the rules tests yourself (Node 22+ and JDK 25+):

```bash
npm ci --prefix firestore-tests
firestore-tests/node_modules/.bin/firebase emulators:exec --project demo-pathshala --only firestore "npm --prefix firestore-tests test"
```

## AI assistant and audio

- AI setup, keys and question review: `docs/AI_SETUP.md`. Function tests (no key needed): `npm ci --prefix functions && npm test --prefix functions`.
- Audio uses the phone's own text-to-speech. For Tamil, install the Tamil voice: **Settings > Text-to-speech output** (the app also offers an **Install voice** button). Lessons are generated on the phone and then play offline.

## Language and theme

Open **Settings** from Home or Profile to choose System default, English or Tamil, and System, Light or Dark.

## Structure

```
app/src/main/java/com/ncertpathshala/ai/
  core/      common UI, navigation, theme, database, App Check
  data/      repository implementations, content import, Firebase access
  di/        Hilt modules
  domain/    models, repository interfaces and profile sync
  feature/   one package per screen group (onboarding, auth, home, ... profile)
```
Packages for network and other features are added by the phase that first needs them.

## Examinations and previous-year papers

Research, sources and reuse terms are in `docs/pyq/`. The app links to official papers and copies no questions. Publish `firestore.rules` again after this version: study sync needs the new rules.

## Study content

Content ships inside the app and works offline. To add approved material, see `docs/CONTENT_FORMAT.md`.

## Database

Room exports its schema to `app/schemas/` during a build. Commit those files. Any entity change needs a higher database version and a migration in `PathshalaDatabase`.
