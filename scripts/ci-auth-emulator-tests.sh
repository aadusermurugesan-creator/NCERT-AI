#!/usr/bin/env bash
# Runs the account tests on a running Android emulator against the Firebase emulators.
# Call it through "firebase emulators:exec --project demo-pathshala".
set -euo pipefail

RUNNER=com.ncertpathshala.ai.test/androidx.test.runner.AndroidJUnitRunner
PACKAGE=com.ncertpathshala.ai.firebase

./gradlew installDebug installDebugAndroidTest --stacktrace
mkdir -p build/emulator-tests

# "am instrument" exits with 0 even when tests fail, so check its report.
instrument() {
  local report="build/emulator-tests/$1.txt"
  shift
  adb shell am instrument -w -e firebaseEmulator true "$@" "$RUNNER" | tee "$report"
  grep -q '^OK (' "$report"
}

instrument accounts -e class "$PACKAGE.FirebaseAccountTest"

# Each call starts a new app process, so these prove that the session survives a restart.
for step in sign_in verify_then_sign_out verify_signed_out; do
  adb shell am force-stop com.ncertpathshala.ai
  instrument "session-$step" -e sessionStep "$step" -e class "$PACKAGE.SessionPersistenceTest"
done
