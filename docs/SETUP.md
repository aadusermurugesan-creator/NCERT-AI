# Setup instructions (Windows PowerShell)

## Prerequisites
Git, Node.js 22, JDK 17 (JDK 25 for the Firebase emulators), Android SDK with `platforms;android-37.1` and `build-tools;36.0.0`. See `../README.md` for the SDK installation.

## 1. Push the repository and run the first build
Extract the delivered ZIP into a **new** folder, not over your existing clone, then:
```powershell
cd C:\path\to\extracted\NCERT-AI
git status                      # commit first if files are listed
git log --oneline -8
git branch --show-current       # expected: full-build
git remote -v                   # your GitHub repository
git push -u origin full-build
```
If `git status` lists changes: `git add -A; git commit -m "Phase 10 QA documents"`. Check the list first: no `google-services.json`, keystore or `.env`.

The push starts GitHub Actions. This is the **first real build** of Phases 3 to 9, so expect errors. If a job fails, copy the first error from its log. When the jobs pass, download `ncert-pathshala-ai-debug-apk` from the run's Artifacts.

To build locally (create `local.properties` first):
```powershell
.\gradlew.bat assembleDebug testDebugUnitTest lintDebug --stacktrace
```
The debug APK appears at `app\build\outputs\apk\debug\app-debug.apk`. Commit the files that Room writes to `app\schemas\`.

## 2. Firebase
1. Create a project in the Firebase console and add an Android app with package `com.ncertpathshala.ai`.
2. Save `google-services.json` as `app\google-services.json`. Git ignores it.
3. **Authentication > Sign-in method > Email/Password**: the app's accounts use this provider. You can skip it only if you do not need sign-in yet: study, practice and audio work as a guest, while registration, sync and the AI assistant do not work.
4. Create a Firestore database in production mode.
5. Deploy the rules:
   ```powershell
   npx firebase-tools login
   npx firebase-tools deploy --only firestore:rules --project YOUR_PROJECT_ID
   ```
6. Optional, for CI builds that can sign in: add the repository secret `GOOGLE_SERVICES_JSON` with the file's contents.
7. App Check: see "App Check" in `../README.md`.

## 3. Cloud Functions and the AI key
Requires the Blaze plan. Set a budget alert and a Claude monthly spend limit first.
```powershell
npm ci --prefix functions
npm test --prefix functions
Copy-Item functions\.env.example functions\.env
npx firebase-tools functions:secrets:set ANTHROPIC_API_KEY --project YOUR_PROJECT_ID   # paste at the prompt only
npx firebase-tools deploy --only functions --project YOUR_PROJECT_ID
```
Upload approved material (needs the Google Cloud CLI):
```powershell
gcloud auth application-default login
$env:GCLOUD_PROJECT = "YOUR_PROJECT_ID"
cd functions
node scripts/admin.js seed ..\app\src\main\assets\content\sample_pack.json
cd ..
```
The server ignores sample material unless `ALLOW_SAMPLE_SOURCES=true` in `functions\.env`; use that only for testing. See `AI_SETUP.md` for review commands.

## 4. Sign a release APK and AAB
Keep the keystore and passwords **outside the repository**, back them up, and never paste them into chat or source files.

**Android Studio (simplest):** Build > Generate Signed App Bundle or APK, create a keystore in a folder outside the project, choose `release`.

**Command line:** the tools prompt for passwords, so none is stored in a file or command history. Run after CI passes.
```powershell
keytool -genkeypair -v -keystore $HOME\keys\pathshala.jks -alias pathshala -keyalg RSA -keysize 4096 -validity 10000
.\gradlew.bat assembleRelease bundleRelease
$bt = "$env:ANDROID_HOME\build-tools\36.0.0"
& "$bt\zipalign.exe" -P 16 -f 4 app\build\outputs\apk\release\app-release-unsigned.apk app\build\outputs\apk\release\app-release-aligned.apk
& "$bt\apksigner.bat" sign --ks $HOME\keys\pathshala.jks --out app\build\outputs\apk\release\app-release.apk app\build\outputs\apk\release\app-release-aligned.apk
& "$bt\apksigner.bat" verify --print-certs app\build\outputs\apk\release\app-release.apk
jarsigner -keystore $HOME\keys\pathshala.jks app\build\outputs\bundle\release\app-release.aab pathshala
```
Create the `$HOME\keys` folder before the first command. For Play distribution, enrol in Play App Signing and register both SHA-256 fingerprints (upload and Play signing) in Firebase.
