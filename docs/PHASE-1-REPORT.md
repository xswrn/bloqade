# Phase 1 · bloqade

Application ID `com.bloqade.app`. The objective is a local blocking proof of concept. Read [results](TEST-RESULTS.md) for actual evidence and [limitations](KNOWN-ISSUES.md) before relying on it.

The seven files from Android-Focus.zip are preserved in this directory, including both reference PNGs under references. [Product](product.md) governs behavior. No Phase 1 conflict required changing it. Test buttons and the simple countdown belong only to development. Production Quick Block still requires a slide. No early exit, extension, ticket, account, schedule, suitcase management, final UI or optional integration was added.

## Build and install

Open the project root in Android Studio. Use SDK platform 37, the checked-in wrapper and a compatible Gradle JVM. Use an Android 10 or newer test phone. On Windows with one USB-debugging device authorized, run from the project root in PowerShell.

```powershell
.\gradlew.bat testDebugUnitTest assembleDebug assembleDebugAndroidTest
adb install -r app\build\outputs\apk\debug\app-debug.apk
adb shell am start -n com.bloqade.app/.ui.debug.DebugActivity
```

Use `adb -s SERIAL` if several devices are attached. On a dedicated test device run `.\gradlew.bat connectedDebugAndroidTest` for the database test. The optional journeys require explicit arguments and an English test emulator. They skip in the default suite. Installing or running instrumentation can restart the app. Run it outside manual measurements.

## Manual acceptance run

Record model, Android version, route, session duration, time to redirect, count and outcome. Exclude personal data. Do not place emergency calls.

1. With access off, expect OFF. Read the disclosure. Open Accessibility Settings and enable bloqade under downloaded or installed apps. Return and wait for enabled, connected and READY. If Android restricts sideloaded services, use a trusted debug build on a dedicated test device. Record any restriction.
2. Choose an ordinary app A, for example Calculator. Leave a different ordinary app B, for example Clock, unselected. Avoid testing with system exceptions. Open B once before the test to populate Recents.
3. Choose 5 min and start. Check the black active screen, countdown, selection and READY. Press Home. Confirm the original launcher remains usable. Tap B from the app drawer. Check for one return to the active screen, a verified redirect and no repeated launches.
4. Open Recents and tap B's card. Record the same checks. Open A through Home and via the focus shortcut. It should remain usable. Test Settings, keyboard, system dialogs and emergency dialer access without dialing.
5. Lock for 15 seconds and unlock. Confirm time continued. Swipe bloqade away from Recents, then open B. Check redirection. Reopen bloqade and confirm the same deadline and selection. No start or stop control should be present.
6. Disable accessibility in Android Settings. Confirm TIMER_ONLY, with the timer still running, and that B is unrestricted. Re-enable, wait for READY, and try B again. Record disconnect, reconnect and redirect outcomes separately.
7. Wait through natural expiry. Verify the setup screen returns, B stays open and there are no delayed redirects. Repeat with a 1 min session, attempting B near zero. Repeat with screen off across expiry.
8. Test 15 min with an empty selection. Check forward and backward wall changes, process recreation and reboot individually. Compare against an independent stopwatch. After unlock, inspect protection and remaining time. Never use force-stop to simulate normal process eviction.
9. For release evidence follow [the supplied checklist](BLOCKING-CHECKLIST.md), including 20 repetitions per supported route. Mark future features out of scope. Leave the service disabled when testing is complete.

See [architecture](ARCHITECTURE.md) and [handoff](PROJECT-STATUS.md).
