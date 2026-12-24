# Phase 2 test protocol

Use only an unlocked, dedicated English test device. RouteTest uses UI Automation in an independent APK with FLAG_DONT_SUPPRESS_ACCESSIBILITY_SERVICES. The service itself never reads windows or typed text. No test or benchmark code grants accessibility. No personal apps, accounts or incoming notifications are needed. Logs are local and numeric. Neither app exports diagnostics over the network.

## Build and install

PowerShell from the repo root. The host used Gradle 9.6, AGP 9.5.3 and the existing project toolchain. Always run Room instrumentation **before** enabling the accessibility service. Its target is the app process.

```powershell
.\gradlew.bat test :app:assembleDebug :app:assembleDebugAndroidTest :app:assembleRelease :probe:assembleDebug :probe:assembleDebugAndroidTest --offline --max-workers=1 --no-daemon '-Dorg.gradle.jvmargs=-Xmx768m -XX:+UseSerialGC -XX:ActiveProcessorCount=2 -Dfile.encoding=UTF-8' '-Pkotlin.compiler.execution.strategy=in-process' --console=plain --no-configuration-cache
$env:ANDROID_SERIAL="emulator-5560"
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb install -r -g probe/build/outputs/apk/debug/probe-debug.apk
adb install -r probe/build/outputs/apk/androidTest/debug/probe-debug-androidTest.apk
adb shell am instrument -w com.bloqade.app.test/androidx.test.runner.AndroidJUnitRunner
adb shell am start -W -n com.bloqade.app/.ui.debug.DebugActivity
```

The -g option grants the fixture its notification permission only. On bloqade's debug screen read the disclosure, open Accessibility Settings, select bloqade, enable Use bloqade and confirm Allow. Return to the app. Check enabled, connected, READY and the system binding before proceeding.

```powershell
adb shell pidof com.bloqade.app
adb shell dumpsys accessibility | Select-String 'Bound services|Enabled services|Binding services|Crashed services'
```

## Measurement

The fixture com.bloqade.probe is also the instrumentation target. Its singleTask activity is the same across all four routes. Each trial begins with the active screen, connected and READY. Launcher uses the Pixel app drawer. Recents selects the previous task from Pixel Overview after the launcher trials have seeded it. Notification opens a persistent fixture notification. Link launches the registered bloqade-probe://open URI through Android's VIEW action with package scope. Allow only Clock, never the probe.

Every timing column uses device SystemClock.elapsedRealtime in milliseconds. The clock resets on reboot. Do not compare raw elapsed values across boots. Start is immediately before injecting the tap or dispatching the deep-link shell command. It includes input handling or shell dispatch and is not an internal ActivityTaskManager timestamp. Target is the fixture's onResume. Event is service callback arrival for the event that caused the first redirect. Request is immediately before startActivity. Frame is a hardware-renderer frame commit with the focus activity shown, focused and a live session. A separate UI check confirms the active heading. This is a software visibility boundary, not physical panel scanout. The UI observation and frame callbacks can arrive in either order.

Use the later of the two observations (frame and visible heading) as the conservative visible result. The frame alone is a submitted frame, not proof of presentation. Keep the separate frame statistic for comparison.

Record timeouts in the denominator. A 12 s timeout or missing required evidence fails the attempt. Zero in a timing column means unavailable. Latency statistics use verified completions only. For even samples average the two middle values. A route hits the target only with 20 verified returns at or below 1000 ms. Service startup, permission and navigation failures before a tap are reported separately.

## Driver commands

```powershell
adb shell am instrument -w -e mode journey com.bloqade.probe.test/androidx.test.runner.AndroidJUnitRunner
adb shell am instrument -w -e mode launcher,recents,notification,link -e count 20 com.bloqade.probe.test/androidx.test.runner.AndroidJUnitRunner
```

The journey uses one minute. It selects Clock on a clean installation, then checks a launcher redirect, Clock, Home, the dialer without a number, Accessibility Settings, return, expiry and a subsequent probe launch. It waits longer than the retry window after release. The app-side DeviceJourneyTest covers the Android delay with an unacknowledged action spanning expiry. Neither test changes session rules.

The route command starts a 15-minute debug session when idle and reuses a valid existing session otherwise. Every row has the format below.

```text
ROW,route,index,start,targetResume,event,request,frame,heading,requestCount,driverSuccess
```

Use -e mode launcher, recents, notification or link for a single route and -e count N for a smaller run. A standalone Recents run uses an unscored deep link (index 0) to seed its prior task. If the driver fails before emitting a row, inspect the explicit setup assertion and the service binding. Do not use a test runner targeting bloqade to test cross-app behavior.

## APIs used

[Android frame commit callback](https://developer.android.com/reference/android/view/ViewTreeObserver#registerFrameCommitCallback(java.lang.Runnable)), [UI Automation](https://developer.android.com/reference/android/app/UiAutomation) and [activity transition flag](https://developer.android.com/reference/android/content/Intent#FLAG_ACTIVITY_NO_ANIMATION).

## Device and reboot checks

The measured emulator was BloqadePhase2 on emulator-5560, Android Emulator 37.3.10, Pixel 5 profile, Android 17 API 37 Google Play x86_64 (sdk_gphone64_x86_64), English Pixel Launcher, 720×1600 at 280 dpi, 4 cores, 4 GiB RAM, 4 GiB data and SwiftShader. No snapshots. The existing test AVD on this host was started with the following PowerShell commands. For another machine substitute a local AVD and serial.

```powershell
$env:ANDROID_AVD_HOME="$env:LOCALAPPDATA\Temp\bloqade-phase1-avd"
Start-Process -FilePath "$env:LOCALAPPDATA\Android\Sdk\emulator\emulator.exe" -ArgumentList '-avd BloqadePhase2 -no-snapshot -no-window -no-audio -port 5560 -gpu swiftshader -no-boot-anim'
adb devices -l
$env:ANDROID_SERIAL="emulator-5560"
adb shell svc power stayon true
```

Use the remainder of the 15-minute session or start a fresh one with the first command if idle. Check the state marker for the epoch deadline and protection. Reboot with several minutes left. Wait for boot completion (repeat getprop until 1), unlock and check the same deadline and a shorter timer. Check binding and launch the probe. Repeat the reboot with about 20 s left. Run expired instead of active on the second boot. Only use dismiss-keyguard on an unsecured emulator.

```powershell
adb shell am instrument -w -e mode start -e minutes 15 com.bloqade.probe.test/androidx.test.runner.AndroidJUnitRunner
adb shell am start -W -n com.bloqade.app/.ui.debug.DebugActivity
adb shell logcat -d -v raw -s BloqBench:I | Select-Object -Last 14
adb shell settings get global boot_count
adb shell date +%s
adb reboot
adb wait-for-device
adb shell getprop sys.boot_completed
adb shell input keyevent KEYCODE_WAKEUP
adb shell wm dismiss-keyguard
adb shell settings get global boot_count
adb shell date +%s
adb shell am start -W -n com.bloqade.app/.ui.debug.DebugActivity
adb shell dumpsys accessibility | Select-String 'Bound services|Enabled services|Binding services|Crashed services'
adb shell am instrument -w -e mode active com.bloqade.probe.test/androidx.test.runner.AndroidJUnitRunner
adb shell am start -a android.intent.action.VIEW -d bloqade-probe://open -p com.bloqade.probe
adb shell logcat -d -v raw -s BloqBench:I | Select-Object -Last 14
# After repeating the reboot sequence near expiry
adb shell am instrument -w -e mode expired com.bloqade.probe.test/androidx.test.runner.AndroidJUnitRunner
```

A state marker reports elapsed ms, wall ms, effective epoch deadline ms (0 when idle), displayed seconds and health. Use wall time only for reboot reconciliation. Never reset a session or change device time to accelerate the checks.

## Physical phone smoke test

1. Use a spare phone and select its serial. Install the debug app and probe from the build section. Read the disclosure and enable bloqade manually in Accessibility. Verify connected and READY. Leave the existing launcher in place.
2. Select only Clock. Start one minute. Open A Probe from the app drawer and Recents. Check for the black active screen each time. Open Clock from the shortcut, Home, dialer without placing a call and Accessibility Settings. Each must remain usable.
3. Let the countdown finish naturally. Reopen A Probe and wait at least three seconds. Check that it stays open. Repeat with a longer session for notification, link and the two reboot checks above. Unlock manually on phones.
4. Record model, OS, binding, missed returns and timings. Pixel Overview gestures, launcher and Clock packages in the driver are device-specific. Adapt these before automated runs on other launchers. Disable the test service in Settings after testing.
