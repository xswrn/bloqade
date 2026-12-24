# Phase 7C test results

[Phase 7C report](PHASE-7C-REPORT.md) · [Debug APK](../app/build/outputs/apk/debug/app-debug.apk) · [Receipts](phase7c/receipts.png)

Room schema version 2 adds a one-time debug grant of 999, a separate release starter policy of one and immutable receipts. A full tear commits the guarded session release, debit and receipt together. The successful animation follows commit. Analytics → Used Tickets renders newest first. Use isolated Sim 0, 1 or 999 in diagnostics for repeatable tests and Live to return to the persistent wallet. No payments, accounts or cloud sync.

Debug and release assembled. 39 unit and five app instrumentation tests passed. Two real Quick Blocks reduced 999 → 998 → 997 across an in-place reinstall. Cancellation, simulated zero with expiry, and history after reboot passed. The [post-reboot capture](phase7c/scroll.png) shows both original receipts. Awaiting review.

- The legacy one-minute diagnostic journey passed including Clock, Home, dialer, Settings, natural expiry and unrestricted reopening. Launcher took 3,584 ms. A separate route smoke run passed 4/4 with no misses and 0/4 within one second. From launch input to the later of the two focus visibility checks, Launcher took 3,884 ms, Recents 8,780 ms, notification 2,373 ms and deep link 2,058 ms. One sample each cannot establish a trend.
- After cold reboot, diagnostics showed 997 and no active block with protection connected. [Scrolled receipts](phase7c/scroll.png) retained the same timestamps and order.
- The [one-ticket simulation](phase7c/one.png) ended the diagnostic block with zero remaining. DND stayed off before and after redemption when the access prompt was cancelled. Cleanup of an enabled app-owned rule remains unverified. After selecting Live again, the unrestricted probe test passed.

# Phase 7B test results

[Phase 7B report](PHASE-7B-REPORT.md) · [Recording](phase7b/tear.mp4) · [Debug APK](../app/build/outputs/apk/debug/app-debug.apk)

Debug and release built. All 39 debug unit tests and two Android regressions passed. The protected one-minute Quick Block passed after rebinding accessibility through Settings. Blocking, allowed Clock, [live zero](phase7b/live-zero.png), Keep, reopening and natural expiry with the sheet visible all worked. The previously blocked probe opened without a redirect afterward.

The repeated 2,340-frame benchmark exceeded 16.67 ms on 2,337 frames. The smaller gfxinfo capture reported 30/37 janky compared with 15/16 in Phase 7A. These are different metrics. Physical interaction review is pending.

# Phase 6B test results

[Report, emulator media and exact commands](PHASE-6B-REPORT.md) · [Debug APK](../app/build/outputs/apk/debug/app-debug.apk)

The device was the dedicated BloqadePhase2 emulator-5560, Pixel 5 profile with Google Play x86_64, Android 17 API 37, 720 × 1600 px at 280 dpi, gesture navigation, SwiftShader. No physical phone was used.

| Test | Observed result |
|---|---|
| Gradle | Debug, release and instrumentation builds succeeded in 3 min 2 s. 208 tasks, 25 executed. |
| JVM | [32 passed](../app/build/reports/tests/testDebugUnitTest/index.html), zero failures or skips in 2.520 s. Tests cover valid 1, 29, 30, 59, 60, 61, 179, 180, 181, 719, 720 and invalid 0 and 721. Confirmed extended blocks, invalid TEST limits, eight-app cap, snapshot copying, readiness, concurrent starts, restart, speed gain, interrupted coast, clamps, fractional adjustment, Custom retention, dismissal, incomplete release and cancellation are included. |
| Android instrumentation | 2/2 passed in 1.415 s including the Android retry delay and Room round trips for TEST, expiry and a confirmed 720-minute QUICK_BLOCK. The existing standard idle journey passed in 29.184 s, including all dock destinations and unchanged settled upper pixels. |
| Quick Block wheel and review | Passed without recording (25.303 s) and with recording (51.316 s). Verified 180 → 181, accelerated adjustment, Back, outside tap, incomplete slide, extended review, cancel retaining 720 and 706 minutes respectively, and reset to the fixed 30-minute preset. The driver injected a reversal during coast. Exact tactile response and stop latency require hardware testing. |
| One-minute Quick Block | Passed on the final build in 79.198 s including setup. The external probe checked the real main activity, Clock selection, wheel minimum, incomplete and complete slides, the live timer, a deep-link redirect, Allowed Apps, Clock launch and re-entry. The idle screenshot followed active detection by 60.487 s. A new link opened the probe and the test observed no further request over three seconds. |
| Existing diagnostic regressions | The original diagnostic journey passed in 68.923 s including launcher redirect, Active Home, Clock, Home, dialer, Settings and natural release. The separate smoke run passed in 26.649 s with one request each. Launcher 1966 ms, Recents 5828 ms, notification 1719 ms, deep link 788 ms. Only 1/4 met one second. Times measure launch to the later of the committed frame and visible heading. Recents spent 5267 ms before the accessibility event. These are single attempts using TEST sessions. Retain the Phase 2 baseline. |

### Frame timing

Android gfxinfo was reset immediately before wheel movement and separately before the completed one-minute slide. The wheel sample includes a slow swipe, a precision screenshot, fast gestures, a reversal and settling. The start sample includes the slide, persistence, first Active Home drawing and screenshot. These figures include emulator overhead. Timings are frame percentiles in milliseconds, not total start times.

| Renderer and sample | Janky / total | p50 | p90 | p95 | p99 |
|---|---:|---:|---:|---:|---:|
| Initial wheel, recording | 40 / 44 | 101 | 150 | 250 | 350 |
| Initial wheel, unrecorded | 63 / 77 | 73 | 117 | 150 | 200 |
| Initial start, recording | 17 / 19 | 85 | 150 | 750 | 750 |
| Initial start, unrecorded | 19 / 22 | 69 | 101 | 113 | 200 |
| Cached wheel, first unrecorded | 68 / 90 | 65 | 97 | 101 | 150 |
| Final wheel, unrecorded | 63 / 93 | 53 | 85 | 97 | 121 |
| Final wheel, recording | 77 / 95 | 65 | 93 | 101 | 109 |
| Final start, recording | 18 / 19 | 69 | 150 | 750 | 750 |

The first implementation changed text layout on every whole-minute change. Fixed glyph cells now cache paint and draw incoming and outgoing numbers directly. Unrecorded wheel p50 went from 73 to 53 ms and p95 from 150 to 97 ms. There is still substantial jank. Individual emulator samples cannot predict physical phone performance.

One intermediate recorded run [remained idle after the attempted full slide](phase6b/slide-check.png) at 720 minutes, while the unrecorded test passed. The old gesture summed MOVE events relative to a moving thumb and omitted final displacement at release. The revised control checks the thumb at touch-down, tracks in stationary coordinates and includes the up event. Both final wheel runs reached the confirmation dialog. A short slide never committed in either. Screen recording affects timing and a passing retest cannot rule out all input races.

## Setup notes

In-process instrumentation left the service enabled but unbound on the test AVD. Toggling bloqade via the system Accessibility screen restored a live binding. The external probe used FLAG_DONT_SUPPRESS_ACCESSIBILITY_SERVICES and checked connected and READY before each journey. Setup was separate from measured redirects. The dedicated test emulator was closed afterward. The other emulator was untouched.

# Phase 5 test results · 18 December 2026

[Report and Android captures](PHASE-5-REPORT.md) · [Debug APK](../app/build/outputs/apk/debug/app-debug.apk)

Dedicated BloqadePhase2 emulator-5560, Pixel 5 profile, Android 17 API 37 Google Play x86_64, SwiftShader, gesture navigation. The separate Pixel 9 was left unchanged.

- Gradle built debug, release and instrumentation APKs. The final build ran 208 tasks in 4 minutes. The [JUnit report](../app/build/reports/tests/testDebugUnitTest/index.html) showed 24 passed, 0 failed and 0 skipped in 2.228 seconds. New cases cover fraction bounds, extended totals, upward minute rounding, velocity and distance thresholds and ownership cleanup.
- Room persistence and the retry guard both passed in 1.436 s. App instrumentation again disrupted service binding. The test used Android Settings to reconnect, verified the live service and ran the external fixture separately.
- Two initial captures stopped on a System UI ANR. Choosing Wait cleared it. The first unobscured set passed in 15.337 s. Final capture runs passed in 71.590 s at 393 × 851 dp, 14.931 s at 360 × 800, 16.082 s at 412 × 915 (all 320 dpi), and 16.383 s at 360 × 800 with 150% text at 480 dpi. Each compared Home against the half-filled timer and open dock in the fixed region, 8–51% of height excluding the outer right 18% below 45%. No pixel differences. Original display overrides were reset.
- The 32-second Android recording uses deterministic examples. Android gfxinfo reported 272 rendered frames, 238 janky (87.50%), p50 73 ms, p90 150 ms, p95 300 ms and p99 850 ms. GPU percentiles all returned a suspect 4950 ms and are excluded. This measures the debug app with software rendering and recording overhead. The gesture driver sends inputs without asserting every intermediate video frame.
- External one-minute journey passed in 76.136 s, including a 1,784 ms launcher return, optional Home, debug controls, allowed Clock, Home, dialer, Settings, expiry and unrestricted probe with no late request.
- Three more real sessions passed. Opening the disclosure, canceling and staying expanded until expiry took 62.317 s. Dragging to Widgets and Allowed Apps, launching Clock and expiring on return took 61.281 s. Manual DND off → on → off → on, opening utilities, scrolling to Stopwatch and expiring with the dock open took 61.204 s. Android returned to filter ALL after expiry.
- A separate five-minute run began with priority mode already on. An upward drag preserved it. An external change to off was reflected in the [live capsule](phase5/snapexternal.png). A downward drag [enabled priority mode](phase5/snapmanual.png). Revoking policy access left the [effective filter on](phase5/snaprevoked.png). Access was restored before expiry. Cleanup while permanently revoked is unverified.
- Explicitly stopping and relaunching the process changed PID 5622 to 6482. The first activity launch wait timed out after 15.305 seconds. Later logs showed the identical deadline 1797570799396 with 109 s left and [TIMER_ONLY](phase5/restored5.png). Accessibility was off after force-stop. Normal Settings setup restored the binding. After expiry zen_mode read 0. Policy access was returned to its original ungranted state.
- Route smoke passed in 27.496 s. Launch to later of frame and observed heading was 1820 ms for Launcher, 6097 ms for Recents, 1285 ms for notification and 929 ms for deep link. Each used one request. Only one met one second. Recents spent 5221 ms before the event. This is one sample per route. Phase 2's 35/80 within one second remains the full baseline.
- The only advertised display mode was 60 Hz. A separate unrecorded live sequence using ADB input had 117 frames, 92 janky (78.63%), p50 61 ms, p90 200 ms, p95 450 ms and p99 800 ms. Different workloads prevent an isolated estimate of recording overhead. No physical phone or higher refresh rate was tested.

### Reproduction

Use the [empty emulator setup](PHASE-2-TESTING.md) with the original AVD configuration, English UI and Clock selected. Run the app-targeted tests before the external driver. The screenshot and recording tests are opt-in and capture the display. Use a clean test emulator only. The first screenshots used phase5first on the first build after dismissing a system dialog. The refined commands follow.

```powershell
.\gradlew.bat test :app:assembleDebug :app:assembleDebugAndroidTest :app:assembleRelease :probe:assembleDebug :probe:assembleDebugAndroidTest --offline --max-workers=1 --no-daemon '-Dorg.gradle.jvmargs=-Xmx768m -XX:+UseSerialGC -XX:ActiveProcessorCount=2 -Dfile.encoding=UTF-8' '-Pkotlin.compiler.execution.strategy=in-process' --console=plain --no-configuration-cache
adb -s emulator-5560 shell wm density 320
adb -s emulator-5560 shell wm size 786x1702
adb -s emulator-5560 install -r app/build/outputs/apk/debug/app-debug.apk
adb -s emulator-5560 install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb -s emulator-5560 install -r -g probe/build/outputs/apk/debug/probe-debug.apk
adb -s emulator-5560 install -r probe/build/outputs/apk/androidTest/debug/probe-debug-androidTest.apk
adb -s emulator-5560 shell am instrument -w -e class com.bloqade.app.DeviceJourneyTest,com.bloqade.app.SessionStorageTest com.bloqade.app.test/androidx.test.runner.AndroidJUnitRunner
adb -s emulator-5560 shell am instrument -w -e class com.bloqade.app.DesignCaptureTest -e capture phase5 com.bloqade.app.test/androidx.test.runner.AndroidJUnitRunner
adb -s emulator-5560 shell wm size 720x1600
adb -s emulator-5560 shell am instrument -w -e class com.bloqade.app.DesignCaptureTest -e capture phase5compact com.bloqade.app.test/androidx.test.runner.AndroidJUnitRunner
adb -s emulator-5560 shell wm size 824x1830
adb -s emulator-5560 shell am instrument -w -e class com.bloqade.app.DesignCaptureTest -e capture phase5large com.bloqade.app.test/androidx.test.runner.AndroidJUnitRunner
adb -s emulator-5560 shell wm size 1080x2400
adb -s emulator-5560 shell wm density 480
adb -s emulator-5560 shell settings put system font_scale 1.5
adb -s emulator-5560 shell am instrument -w -e class com.bloqade.app.DesignCaptureTest -e capture phase5font com.bloqade.app.test/androidx.test.runner.AndroidJUnitRunner
adb -s emulator-5560 shell settings put system font_scale 1.0
adb -s emulator-5560 shell wm density 320
adb -s emulator-5560 shell wm size 786x1702
adb -s emulator-5560 pull /sdcard/Android/data/com.bloqade.app/files/phase5 docs/
adb -s emulator-5560 shell dumpsys display | Select-String 'mActiveMode|mSupportedModes' | Select-Object -First 2
adb -s emulator-5560 shell am instrument -w -e class com.bloqade.app.ConsoleDemo -e demo yes com.bloqade.app.test/androidx.test.runner.AndroidJUnitRunner
adb -s emulator-5560 pull /sdcard/bloqade-demo.mp4 docs/phase5/
adb -s emulator-5560 shell wm size reset
adb -s emulator-5560 shell wm density reset
adb -s emulator-5560 shell settings get global zen_mode
adb -s emulator-5560 shell dumpsys accessibility | Select-String 'Bound services|Enabled services|Binding services|Crashed services'
```

Reconnect through Settings. Check the service is bound and DND initially off. These policy commands change the dedicated test device. They are not part of the app. The external tests require 720 × 1600 at 280 dpi.

```powershell
adb -s emulator-5560 shell am instrument -w -e mode journey -e homePreview true com.bloqade.probe.test/androidx.test.runner.AndroidJUnitRunner
adb -s emulator-5560 shell am instrument -w -e mode expanded com.bloqade.probe.test/androidx.test.runner.AndroidJUnitRunner
adb -s emulator-5560 shell am instrument -w -e mode destinations com.bloqade.probe.test/androidx.test.runner.AndroidJUnitRunner
adb -s emulator-5560 shell dumpsys display | Select-String "mSupportedModes=" -Context 0,4 | Select-Object -First 1
adb -s emulator-5560 shell cmd notification allow_dnd com.bloqade.app
adb -s emulator-5560 shell settings get global zen_mode
adb -s emulator-5560 shell am instrument -w -e mode utilities com.bloqade.probe.test/androidx.test.runner.AndroidJUnitRunner
adb -s emulator-5560 shell settings get global zen_mode
adb -s emulator-5560 shell cmd notification set_dnd priority
adb -s emulator-5560 shell settings get global zen_mode
adb -s emulator-5560 shell am instrument -w -e mode start -e minutes 5 com.bloqade.probe.test/androidx.test.runner.AndroidJUnitRunner
adb -s emulator-5560 shell settings get global zen_mode
adb -s emulator-5560 shell pidof com.bloqade.app
adb -s emulator-5560 shell input tap 151 590
Start-Sleep -Seconds 3
adb -s emulator-5560 shell input swipe 626 316 626 220 450
Start-Sleep -Seconds 3
adb -s emulator-5560 shell settings get global zen_mode
adb -s emulator-5560 shell screencap -p /sdcard/Android/data/com.bloqade.app/files/phase5/snapindependent.png
adb -s emulator-5560 shell cmd notification set_dnd off
Start-Sleep -Seconds 3
adb -s emulator-5560 shell settings get global zen_mode
adb -s emulator-5560 shell screencap -p /sdcard/Android/data/com.bloqade.app/files/phase5/snapexternal.png
adb -s emulator-5560 shell input swipe 626 283 626 370 450
Start-Sleep -Seconds 3
adb -s emulator-5560 shell settings get global zen_mode
adb -s emulator-5560 shell screencap -p /sdcard/Android/data/com.bloqade.app/files/phase5/snapmanual.png
adb -s emulator-5560 shell cmd notification disallow_dnd com.bloqade.app
Start-Sleep -Seconds 4
adb -s emulator-5560 shell settings get global zen_mode
adb -s emulator-5560 shell screencap -p /sdcard/Android/data/com.bloqade.app/files/phase5/snaprevoked.png
adb -s emulator-5560 shell cmd notification allow_dnd com.bloqade.app
Start-Sleep -Seconds 3
adb -s emulator-5560 shell input swipe 626 283 626 370 450
Start-Sleep -Seconds 3
adb -s emulator-5560 shell settings get global zen_mode
adb -s emulator-5560 shell pidof com.bloqade.app
adb -s emulator-5560 shell am force-stop com.bloqade.app
adb -s emulator-5560 shell am start -W -n com.bloqade.app/.ui.debug.DebugActivity
Start-Sleep -Seconds 4
adb -s emulator-5560 shell pidof com.bloqade.app
adb -s emulator-5560 shell settings get global zen_mode
adb -s emulator-5560 shell screencap -p /sdcard/Android/data/com.bloqade.app/files/phase5/snaprecovered.png
adb -s emulator-5560 pull /sdcard/Android/data/com.bloqade.app/files/phase5 docs/
```

The last sequence deliberately stops the process. Wait for manual relaunch to finish, check the unchanged deadline, reconnect accessibility through Settings if needed and wait for natural expiry before the final smoke run.

```powershell
adb -s emulator-5560 shell settings get global zen_mode
adb -s emulator-5560 shell cmd notification disallow_dnd com.bloqade.app
adb -s emulator-5560 shell am instrument -w -e mode launcher,recents,notification,link -e count 1 com.bloqade.probe.test/androidx.test.runner.AndroidJUnitRunner
```

Second frame sample during the route session on the same emulator

```powershell
adb -s emulator-5560 shell input tap 156 587
Start-Sleep -Seconds 3
adb -s emulator-5560 shell dumpsys gfxinfo com.bloqade.app reset | Select-Object -First 1
adb -s emulator-5560 shell input tap 40 1276
Start-Sleep -Seconds 1
adb -s emulator-5560 shell input tap 370 908
Start-Sleep -Seconds 1
adb -s emulator-5560 shell input swipe 665 1011 665 850 450
Start-Sleep -Seconds 1
adb -s emulator-5560 shell input swipe 665 900 665 1200 450
Start-Sleep -Seconds 1
adb -s emulator-5560 shell input swipe 665 1124 665 993 450
Start-Sleep -Seconds 1
adb -s emulator-5560 shell input swipe 355 1475 355 1210 480
Start-Sleep -Seconds 1
adb -s emulator-5560 shell input swipe 603 1490 104 1490 450
Start-Sleep -Seconds 1
adb -s emulator-5560 shell input keyevent BACK
Start-Sleep -Seconds 1
adb -s emulator-5560 shell dumpsys gfxinfo com.bloqade.app | Select-String 'Total frames rendered|Janky frames|percentile' | Select-Object -First 7
```

---

# Phase 4 test results · 18 December 2026

[Visual report and screenshots](PHASE-4-REPORT.md) · [Debug APK](../app/build/outputs/apk/debug/app-debug.apk)

BloqadePhase2, emulator-5560, Pixel 5 profile, Google Play x86_64 Android 17 API 37, SwiftShader and gesture navigation. Physical-device verification remains pending.

- The final Gradle run built debug, release and test APKs in 4m 19s. Of 208 tasks, 33 executed and 175 were up to date. All 20 unit tests passed in 3.024 s with zero skipped. An earlier D8 failure involving a labeled return inside the debug preview was resolved by using conditional branches.
- Room persistence and the retry expiry guard both passed on device in 2.905 s. The session engine, blocking policy and service were unchanged.
- The capture test passed at 786 × 1702 px (320 dpi, 25.663 s), 720 × 1600 (320 dpi, 15.651 s), 824 × 1830 (320 dpi, 12.301 s) and 1080 × 2400 (480 dpi, 150% text, 14.538 s). Size, density and font scale were restored. The initial comparison included the retracting notch shoulder. After inspecting the images, the assertion excludes that moving area and still covers the entire date, clock and DND. All four pairs matched exactly in the measured area.
- Android System UI stalled during cold boot. Selecting Wait cleared the dialog before captures. After app-targeted instrumentation Android listed the service as enabled and crashed with no live binding. The first automated Settings sequence left it disconnected. Toggling bloqade off and on from its service detail page restored a live binding. The external test confirmed connection before starting. This was a setup issue.
- One-minute journey passed in 74.622 s with app PID 5547 before and after. The launcher redirect took 1,878 ms. The new opt-in preview appeared and Back restored the debug focus controls. Allowed Clock, Home, dialer and Settings remained accessible. After natural expiry the disallowed probe opened freely and the test saw no late redirect.

### Route smoke test

Each sample measures elapsed realtime in milliseconds from the launch action to the later of the focus frame and visible heading. The observation includes OS transitions and the test driver's detection delay.

| Route | Launch to event | Event to request | Request to visible | Phase 4 total | Phase 3 total | Change |
|---|---:|---:|---:|---:|---:|---:|
| Launcher | 920 | 10 | 1114 | 2044 | 1946 | +98 |
| Recents | 5244 | 11 | 646 | 5901 | 6224 | −323 |
| Notification | 318 | 61 | 1263 | 1642 | 1616 | +26 |
| Deep link | 191 | 23 | 761 | 975 | 561 | +414 |

The run passed in 26.13 s with four verified returns, one request each, zero misses and one within one second. Recents was slowest, mostly before the event. Launcher, notification and deep link each took longer in this sample. One attempt per route cannot establish a persistent performance regression. Phase 2's 80-attempt matrix and physical-device limitations still apply.

### Reproduction on the test AVD

Use the [Phase 2 fixture setup](PHASE-2-TESTING.md) on an unlocked, empty emulator. The opt-in capture test saves full screen images, so keep personal devices out of this run. The original font scale was 1.0. Use the actual initial value when restoring other devices. The first visual pass used the homeFirst argument on the first APK. The final commands were

```powershell
.\gradlew.bat test :app:assembleDebug :app:assembleDebugAndroidTest :app:assembleRelease :probe:assembleDebug :probe:assembleDebugAndroidTest --offline --max-workers=1 --no-daemon '-Dorg.gradle.jvmargs=-Xmx768m -XX:+UseSerialGC -XX:ActiveProcessorCount=2 -Dfile.encoding=UTF-8' '-Pkotlin.compiler.execution.strategy=in-process' --console=plain --no-configuration-cache
adb -s emulator-5560 shell wm density 320
adb -s emulator-5560 shell wm size 786x1702
adb -s emulator-5560 install -r app/build/outputs/apk/debug/app-debug.apk
adb -s emulator-5560 install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb -s emulator-5560 install -r -g probe/build/outputs/apk/debug/probe-debug.apk
adb -s emulator-5560 install -r probe/build/outputs/apk/androidTest/debug/probe-debug-androidTest.apk
adb -s emulator-5560 shell am instrument -w -e class com.bloqade.app.DeviceJourneyTest,com.bloqade.app.SessionStorageTest com.bloqade.app.test/androidx.test.runner.AndroidJUnitRunner
adb -s emulator-5560 shell am instrument -w -e class com.bloqade.app.DesignCaptureTest -e capture standard com.bloqade.app.test/androidx.test.runner.AndroidJUnitRunner
adb -s emulator-5560 shell wm size 720x1600
adb -s emulator-5560 shell am instrument -w -e class com.bloqade.app.DesignCaptureTest -e capture phone360 com.bloqade.app.test/androidx.test.runner.AndroidJUnitRunner
adb -s emulator-5560 shell wm size 824x1830
adb -s emulator-5560 shell am instrument -w -e class com.bloqade.app.DesignCaptureTest -e capture phone412 com.bloqade.app.test/androidx.test.runner.AndroidJUnitRunner
adb -s emulator-5560 shell wm size 1080x2400
adb -s emulator-5560 shell wm density 480
adb -s emulator-5560 shell settings put system font_scale 1.5
adb -s emulator-5560 shell am instrument -w -e class com.bloqade.app.DesignCaptureTest -e capture font150 com.bloqade.app.test/androidx.test.runner.AndroidJUnitRunner
adb -s emulator-5560 shell settings put system font_scale 1.0
adb -s emulator-5560 shell wm size reset
adb -s emulator-5560 shell wm density reset
adb -s emulator-5560 pull /sdcard/Android/data/com.bloqade.app/files/phase4 docs/
adb -s emulator-5560 shell dumpsys accessibility | Select-String 'Bound services|Enabled services|Binding services|Crashed services'
```

Restore the accessibility connection through Android Settings if interrupted by instrumentation. Check for a live binding before running the external driver.

```powershell
adb -s emulator-5560 shell dumpsys accessibility | Select-String 'Bound services|Enabled services|Binding services|Crashed services'
adb -s emulator-5560 shell am instrument -w -e mode journey -e homePreview true com.bloqade.probe.test/androidx.test.runner.AndroidJUnitRunner
adb -s emulator-5560 shell am instrument -w -e mode launcher,recents,notification,link -e count 1 com.bloqade.probe.test/androidx.test.runner.AndroidJUnitRunner
```


---

# Phase 3 test results · 18 December 2026

[Visual report and full-resolution screenshots](PHASE-3-REPORT.md). Android 17 API 37, Pixel 5 profile BloqadePhase2 on emulator-5560, Google Play x86_64, SwiftShader, gesture navigation. No phone connected.

- Gradle debug and release builds succeeded in 1m 6s on the final run (208 tasks, 5 executed). The test report recorded 20 passed, zero failed and zero skipped. The four new tests cover all 1,440 minutes, fixed times, midnight/date rollover and glyph bounds. No dependency changes.
- The first compile caught a shadowed size in the grid builder. This was fixed before capturing. The existing expiredRecoveryAndRollback case initially passed, then failed twice at the assertion after simulated reboot. Its old engine could still act on the fake store after changing boots. The fixture now cancels and joins the old process job before recovery and additionally asserts the stored expired status. All original assertions remain. No production timing or storage changes.
- Room round trip and real-delay expiry guard passed on device (2 tests, 1.513 s). The full screenshot batch passed in 37.739 s, compact in 8.245 s, large in 7.509 s and 150% text in 9.367 s. Two first-pass attempts were obstructed by emulator launcher and System UI ANR dialogs. After clearing the dialogs, the first-pass capture succeeded in 12.172 s. The capture test requires activity focus. No blocked-app or user-content screen is included in these samples.
- Opened the menu from the original debug screen. Using the Android CLI on the live preview, verified a separate spoken date and a single time node changing from 04:40 AM to 04:41 AM with bounds [135,425][584,792] both times. This establishes a live minute transition and stable accessibility bounds. Manual time and time-zone changes, unlock, physical panels, alternate cutout profiles and TalkBack speech were not exercised separately.
- Cleared the emulator viewport overrides and restored font scale 1.0. Android reported the service enabled but unbound after app instrumentation. Reconnected using Android Settings and checked the binding before starting the external driver.
- The first external run hit an already registered UiAutomationService left by Android CLI layout inspection. This was a setup error. Stopping the inspector package freed the connection. The one-minute test passed in 69.162 s, with PID 6058 throughout. Verified the focus return, Clock, Home, dialer, Accessibility Settings, expiry and continued access to the probe with no late request.
- All four route checks passed once each in 25.965 s total. Visible returns took 1946 ms for Launcher, 6224 ms for Recents, 1616 ms for notification and 561 ms for deep link. Each logged one request. This smoke check does not repeat or supersede the 80-attempt Phase 2 measurements. Phase 2 performance limits remain open.

### Reproduction

Use an unlocked, empty test emulator with the Phase 2 setup. The opt-in screenshot runner captures the complete native display, including system bars. Do not run it on a personal phone. This run began at font scale 1.0. Restore the actual initial settings on other devices.

```powershell
.\gradlew.bat test :app:assembleDebug :app:assembleDebugAndroidTest :app:assembleRelease :probe:assembleDebug :probe:assembleDebugAndroidTest --offline --max-workers=1 --no-daemon '-Dorg.gradle.jvmargs=-Xmx768m -XX:+UseSerialGC -XX:ActiveProcessorCount=2 -Dfile.encoding=UTF-8' '-Pkotlin.compiler.execution.strategy=in-process' --console=plain --no-configuration-cache
adb -s emulator-5560 shell wm density 320
adb -s emulator-5560 shell wm size 786x1702
adb -s emulator-5560 install -r app/build/outputs/apk/debug/app-debug.apk
adb -s emulator-5560 install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb -s emulator-5560 shell am instrument -w -e class com.bloqade.app.DeviceJourneyTest,com.bloqade.app.SessionStorageTest com.bloqade.app.test/androidx.test.runner.AndroidJUnitRunner
adb -s emulator-5560 shell am instrument -w -e class com.bloqade.app.DesignCaptureTest -e capture full com.bloqade.app.test/androidx.test.runner.AndroidJUnitRunner
adb -s emulator-5560 shell wm size 720x1600
adb -s emulator-5560 shell am instrument -w -e class com.bloqade.app.DesignCaptureTest -e capture compact com.bloqade.app.test/androidx.test.runner.AndroidJUnitRunner
adb -s emulator-5560 shell wm size 824x1830
adb -s emulator-5560 shell am instrument -w -e class com.bloqade.app.DesignCaptureTest -e capture large com.bloqade.app.test/androidx.test.runner.AndroidJUnitRunner
adb -s emulator-5560 shell settings get system font_scale
adb -s emulator-5560 shell wm size 1080x2400
adb -s emulator-5560 shell wm density 480
adb -s emulator-5560 shell settings put system font_scale 1.5
adb -s emulator-5560 shell am instrument -w -e class com.bloqade.app.DesignCaptureTest -e capture scaled com.bloqade.app.test/androidx.test.runner.AndroidJUnitRunner
adb -s emulator-5560 shell settings put system font_scale 1.0
adb -s emulator-5560 shell wm size reset
adb -s emulator-5560 shell wm density reset
adb -s emulator-5560 pull /sdcard/Android/data/com.bloqade.app/files/phase3 docs/
adb -s emulator-5560 shell dumpsys accessibility | Select-String 'Bound services|Enabled services|Binding services|Crashed services'
```

The first-pass APK used the same capture command with `-e capture first` at 393 × 851 dp. Running that on a later APK captures its current design. Preserve the archived images when comparing revisions.

For the external regression checks, install the probe APKs using the [Phase 2 instructions](PHASE-2-TESTING.md) and connect the service through Settings. On this emulator the commands following the CLI inspection were

```powershell
adb -s emulator-5560 shell am force-stop com.android.cli.interact.instrumentation
adb -s emulator-5560 shell am instrument -w -e mode journey com.bloqade.probe.test/androidx.test.runner.AndroidJUnitRunner
adb -s emulator-5560 shell am instrument -w -e mode launcher,recents,notification,link -e count 1 com.bloqade.probe.test/androidx.test.runner.AndroidJUnitRunner
```

---

# Phase 2 test results · 17–18 December 2026

**Device** — BloqadePhase2 (emulator-5560), Pixel 5 profile, Android 17 API 37 Google Play x86_64, Pixel Launcher, 720×1600 at 280 dpi, SwiftShader. No physical phone connected. See [exact setup, commands, timing definitions and phone checks](PHASE-2-TESTING.md).

**Build** — The first revised Gradle build succeeded in 10m 44s, 208 tasks executed. The app unit task ran the existing 16 JUnit cases. Both app variants, both debug test APKs and the fixture assembled. Gradle packaged the graphics path and DataStore counter native libraries without stripping symbols. Debug APK at `app/build/outputs/apk/debug/app-debug.apk`. All four debug APK installs succeeded. Before changes Room passed in 1.801 s. On the first revision Room and the real-delay expiry test passed together (2 tests, 1.457 s). One initial request was allowed with 500 ms left, then the retry predicate rejected the expired session. Android reported enabled, unbound and crashed after app instrumentation. Restored the connection from Settings before the journey.

The final build succeeded in 4m 27s (29 executed, 179 up-to-date). The unit task executed again. Reinstalled the app and its test APK, leaving the unchanged probe APKs installed. Both Android tests passed again in 1.463 s. The service was again enabled but unbound until restored in Settings.

## Redirect matrix

[Baseline samples](phase-2-baseline.csv), [first revision](phase-2-intermediate.csv) and [final retest samples](phase-2-retest.csv). Milliseconds from tap injection or VIEW dispatch through the later of a committed focused frame and visible active heading. Device elapsed realtime throughout. Each route has 20 scored attempts. Median and worst cover verified returns only. A missing return by 12,000 ms counts as a failure and misses the one-second target. Multi counts trials with more than one request. Heading checks include driver overhead.

| Build | Route | Attempts | Verified | Missed | ≤1000 ms | Median ms | Worst ms | Multi |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| Baseline | launcher | 20 | 20 | 0 | 5 | 1219 | 5105 | 2 |
| Baseline | recents | 20 | 19 | 1 | 0 | 6904 | 9049 | 0 |
| Baseline | notification | 20 | 20 | 0 | 4 | 1138.5 | 2791 | 1 |
| Baseline | link | 20 | 20 | 0 | 18 | 719 | 1578 | 1 |
| Baseline | all | 80 | 79 | 1 | 27 | 1156 | 9049 | 4 |
| First | launcher | 20 | 20 | 0 | 1 | 1329 | 2126 | 4 |
| First | recents | 20 | 20 | 0 | 0 | 6227.5 | 8224 | 9 |
| First | notification | 20 | 20 | 0 | 4 | 1150.5 | 3490 | 0 |
| First | link | 20 | 20 | 0 | 20 | 822 | 929 | 1 |
| First | all | 80 | 80 | 0 | 25 | 1211.5 | 8224 | 14 |
| Final | launcher | 20 | 20 | 0 | 5 | 1244.5 | 2243 | 0 |
| Final | recents | 20 | 20 | 0 | 0 | 6095.5 | 6607 | 0 |
| Final | notification | 20 | 20 | 0 | 11 | 975.5 | 1279 | 0 |
| Final | link | 20 | 20 | 0 | 19 | 790 | 1115 | 0 |
| Final | all | 80 | 80 | 0 | 35 | 1071.5 | 6607 | 0 |

### Where time elapsed

Independent medians for successful trials, in ms. Component medians need not add up to total latency.

| Build | Route | Start → resume | Start → event | Event → request | Request → visible | Start → frame |
|---|---|---:|---:|---:|---:|---:|
| Baseline | launcher | 193.5 | 298.5 | 61.5 | 879 | 1080.5 |
| Baseline | recents | 5373 | 5611 | 60 | 1133 | 6610 |
| Baseline | notification | 151 | 256 | 36 | 806 | 970 |
| Baseline | link | 75 | 142 | 45.5 | 537.5 | 717 |
| Baseline | all | 187 | 297 | 47 | 812 | 1063 |
| First | launcher | 223 | 344.5 | 38 | 927 | 1213.5 |
| First | recents | 5201.5 | 5279 | 25.5 | 863 | 5851 |
| First | notification | 159.5 | 259 | 23 | 862.5 | 986 |
| First | link | 104.5 | 183.5 | 25 | 603 | 822 |
| First | all | 189.5 | 285 | 25 | 835.5 | 1081.5 |
| Final | launcher | 205 | 358 | 47.5 | 814 | 1095.5 |
| Final | recents | 5202.5 | 5258 | 18.5 | 812 | 5715.5 |
| Final | notification | 148 | 210 | 26 | 699 | 847.5 |
| Final | link | 101.5 | 168 | 27.5 | 577 | 717 |
| Final | all | 184.5 | 266 | 26 | 716 | 967 |

Before changing the service, the longest Recents delay was already present before probe resume (median 5373 ms). Overall event-to-request was 47 ms versus 812 ms from request to verified visibility. The revised service asks Android to skip the return animation, caches its own launch intent per connection and keeps the external launchability check. The debug UI avoids rescanning launcher labels on warm active resumes. The driver also separates connection and readiness errors and checks both visibility timestamps against the same 12 s limit. No baseline success crossed that limit.

Baseline Recents #11 timed out. Probe resume was 1231031, first event 1232592 and no request was observed. The next setup check stopped the batch because protection was DEGRADED even though Android still showed a live binding. One unscored link launch restored READY. Kept the timeout, resumed with nine Recents trials and excluded the index-0 seed. Then ran the last two routes. Additional commands after the interruption were

```powershell
adb shell am start -a android.intent.action.VIEW -d bloqade-probe://open -p com.bloqade.probe
adb shell am instrument -w -e mode recents -e count 9 com.bloqade.probe.test/androidx.test.runner.AndroidJUnitRunner
adb shell am instrument -w -e mode notification,link -e count 20 com.bloqade.probe.test/androidx.test.runner.AndroidJUnitRunner
```

The first revision completed 80/80 in one instrumentation run (454.77 s), but 14 attempts recorded two requests, versus four at baseline. For example, link trial 17 had events at 7077727 and 7078089 and requests at 7077744 and 7078129, before frame 7078391. The 385 ms interval is shorter than the 1100 ms retry delay. A second event could begin a new attempt during return. The final revision tracks whether the destination activity is resumed, ignores external events in that state and checks it again before launch. Pausing reopens detection immediately without a cooldown. The existing retry delay and deadline checks are unchanged.

The final run finished in 439.012 s with 80 verified returns, no timeouts and exactly one request per launch. Compared with baseline, median overall latency fell by 84.5 ms, worst verified latency by 2442 ms, and one-second completions rose from 27 to 35. Request-to-visibility improved from 812 to 716 ms overall. Launcher and link medians increased by 25.5 and 71 ms respectively. No route met 20/20 within one second. The Recents median includes 5258 ms before the service received the event. A faster response in the service alone cannot remove that wait. These are single emulator batches under varying host load, so the timing changes cannot be attributed to a specific code change or generalized to phones.

## Binding and journey

Before the fix the app process was 3283, enabled, bound and READY. The original blocked journey failed waiting for READY after about 62 s. Android's am_kill at 22:26:13.882 IST on 17 December reported starting instrumentation. PID 5787 replaced 3283. The enabled service was listed as crashed and unbound and the UI showed DEGRADED. This was a setup failure. Running the following command on the **old** test APK reproduced it.

```powershell
adb shell am instrument -w -e class com.bloqade.app.DeviceJourneyTest -e journey blocked com.bloqade.app.test/androidx.test.runner.AndroidJUnitRunner
```

Restored binding through Accessibility Settings. The new driver targets a separate test app. An initial Compose label lookup and a drawer gesture failed before timed taps. Matching visible test controls and adjusting the swipe fixed setup. The service does not have window-content access. No secure-setting writes or replacement launcher.

The first successful external one-minute journey took 69.742 s. The bound process stayed 6128. Device elapsed ms were active 869609, launcher tap 872714, target resume 873317, event 873651, request 873715, visible heading 874688, frame 874875, allowed Clock 880747, Home 882662, empty dialer 888625, Accessibility Settings 892128, idle 929413 and unrestricted probe 935284. No call was placed. The driver checks the focus screen again before waiting for natural expiry, then requires the probe to stay in front for three seconds with no redirect request.

The first revised journey passed in 76.426 s. Bloqade PID 5782 was unchanged before and after. The visible checkpoints in elapsed ms were connected 6433011, active 6435084, launcher tap 6439950, target resume 6440638, event 6440943, request 6440966, frame 6442130, heading 6442134, allowed Clock 6449241, Home 6450988, dialer 6456961, Accessibility Settings 6460638, idle 6494697 and unrestricted probe 6500498. This separate journey was excluded from the matrix. It verifies the full flow, including the three-second check for late requests. The app-side retry test exercises the pending action across expiry separately.

The final one-minute journey passed in 77.02 s. PID 8085 remained unchanged. In elapsed ms the driver confirmed connected 8888850, active 8890825, launcher tap 8893844, target resume 8894486, event 8894775, request 8894796, frame 8896108, heading 8896154, allowed Clock 8902127, Home 8903773, dialer 8907653, Accessibility Settings 8911026, idle 8950485 and unrestricted probe 8956202. This cold launcher return took 2310 ms. It is separate from the repeated-launch matrix.

## Two consecutive reboot checks

Tested on the instrumented baseline with the same session engine and recovery rules as the revised build. The 15-minute matrix session had an effective wall deadline of **1797528079450 ms**. Elapsed time resets on reboot.

| Boot | Device evidence | Observed outcome |
|---|---|---|
| 2 → 3 | Reboot at epoch second 1797527827, unlocked by 1797527903 | About 252 s left before reboot. At wall 1797527931254 the app restored the same deadline with 149 s displayed, DEGRADED. At 1797527931438 it reported READY, still 149 s. Active assertion passed. |
| 3 | Bound PID 1825, event 149028, request 149142, frame 150967 elapsed ms | The extra unscored link check initially still showed the probe. A later check confirmed a return to the active screen, 106 s displayed, original deadline unchanged. |
| 3 → 4 | Reboot at epoch second 1797528058 with about 21 s left. Device returned at 1797528130 | At wall 1797528159350 the UI showed deadline 0, idle, DEGRADED while binding. READY at 1797528160930, still idle. The expired journey confirmed the probe stayed open. |

Cold app starts timed out while the emulator was loading. On the second boot a System UI ANR dialog obscured the activity and the first expired check failed at openApp. After choosing Wait the expired check passed in 10.727 s. These startup issues are outside the scored matrix. No guarantee of immediate binding or force-stop recovery.

### Final APK reboot repeat

After the final matrix the device clock read epoch second 1797538561 before reboot. After unlocking, wall 1797538724757 showed a recovered deadline of 1797538966676 and 243 s remaining, DEGRADED. At wall 1797538724935 health was READY and Android listed bloqade as bound. At 1797538733130 there were 235 s left. The final repeat did not capture an independent pre-reboot deadline marker. Exact deadline equality was verified on the baseline pair above. The cold start command timed out and the external active check failed at openApp after 30.256 s. The timer and connection are confirmed by diagnostics, but this extra visible active check remains unverified.

The next pre-reboot reading was epoch second 1797538920, about 47 s before that recorded deadline. Boot count reached 6. At wall 1797539112019 the state was idle with zero deadline and READY. Again the cold launch timed out. Android reported a System UI ANR over the activity. After selecting Wait, the final expired journey passed in 8.062 s. It verified connection, idle state and the reopened probe remaining visible.

---

## Archived Phase 1 results

The following commands and failures refer to the earlier app-targeted driver. Use the Phase 2 protocol above with current APKs.

### Test results · 17 December 2026

The starter project had only example JUnit and Android tests. Replaced those with 16 local JUnit cases and an in-memory Room instrumentation test. Added an optional UI Automator journey. No mocks, external backend, production screenshot suite or coverage plugin required.

## First build

Gradle 9.6.0 and AGP 9.5.3 succeeded for testDebugUnitTest, assembleDebug, assembleDebugAndroidTest and assembleRelease (136 tasks, 9m16s). 16 declared JUnit tests cover write failure before enforcement, duration validation, concurrent starts, snapshot safety, elapsed time, exact expiry, expired recovery, wall jumps in both directions, small drift, reboot bounds, package policy, permission state, and bounded/cancelled retries. IDE output exclusions prevented directly reading the generated XML. The Gradle task completed successfully.

Room round trip, tombstone and replacement passed on Android 17. Default AndroidJUnitRunner reported OK (2 tests), including the opt-in journey that skipped by assumption. The explicit blocked journey timed out waiting for READY after instrumentation restarted the app. Android showed enabled and binding but no bound service. Turning the emulator service off and on restored binding. This run is a failure, not evidence of blocking.

## Direct device run before retry adjustment

Read-only FocusTimerCleanTest, Android 17 / API 37 Google APIs Play Store x86_64, 1080×2400. ADB inputs, Android activity events and visual checks on the test emulator. Five minutes, Calendar selected. Times are emulator local time. No physical device was connected.

| Case | Observed outcome |
| --- | --- |
| Home launcher → disallowed timer app | Launcher request 21:37:20.065, bloqade request 21:37:22.382. Focus screen visible at 04:36. Redirect succeeded, missed one-second target. Counter initially read zero. |
| Recents → Clock | Clock resumed 21:38:57.312. bloqade resumed 21:38:58.420. Three intents during the transition prompted the retry change. |
| Allowed Calendar | Shortcut led to Google account setup, still visible after seven seconds. No account interaction. Calendar content was not tested. |
| Home | Original Nexus Launcher resumed. |
| Sleep and unlock | Sleep key, four-second wait, wake and dismiss keyguard. Active screen retained. No secure PIN tested. |
| Close UI | Swiped the card away and returned Home. With accessibility off, used am kill on the background app. |
| Reopen | Cold start with a different process ID, same Calendar snapshot, 02:00 remaining. |
| Natural expiry | At 21:42:20 setup returned with No active session. |
| After expiry | Clock stayed top-resumed six seconds after relaunch. |
| Permission loss and reconnect | ADB on disposable emulator. TIMER_ONLY and disconnected at 02:52. READY on reconnect with system binding confirmed. Clock redirected again. Settings consent UI not automated. |

The original Pixel emulator was offline. Initial test AVD graphics crashes and host memory pressure interrupted earlier attempts. A temporary API 37 descriptor, fresh read-only boot and releasing idle build resources allowed testing. No user AVD data was wiped. Results are individual observations. The 20-run checklist threshold, actual reboot, OEM variants, secure lock screen, emergency dialer, multi-window, PiP, notifications, deep links and on-device clock edits remain unverified.

## Final build and regression run

The first attempt to pass an in-process compiler property failed at task selection because PowerShell split the argument. Quoting it resolved the issue. The final command succeeded in 2m54s.

```powershell
.\gradlew.bat test assembleDebug assembleDebugAndroidTest assembleRelease --max-workers=2 --no-daemon '-Pkotlin.compiler.execution.strategy=in-process' --no-configuration-cache
```

Gradle ran testDebugUnitTest. No separate release unit task was reported. Both APK variants and the instrumentation APK assembled. The isolated SessionStorageTest passed again (OK, 1 test, 2.628s).

A fresh read-only Android 17 run used the revised APK. A one-minute session with no selections redirected Clock. Android recorded one return intent at 21:59:54.946 and bloqade resumed at 21:59:55.575. The screen showed READY, 00:15 remaining and one verified redirect. Clock had entered the resumed state at 21:59:47.390 and took 8.611 seconds to display. This is a slow run, not evidence for sub-second blocking. After expiry Clock stayed top-resumed for the five-second check. In another one-minute session, selected Clock opened directly from the allowed shortcut and remained top-resumed after six seconds. The earlier five-minute matrix was not repeated in full after the retry change.

**Optional UI automation remains failing.** A blocked retry without the runner's wait flag received a null UiAutomation connection. The allowed journey with the normal waiting runner timed out after 60 seconds waiting for READY. Android reported enabled but unbound after instrumentation. Direct checks ran separately with a confirmed bind. Use the manual steps in [the report](PHASE-1-REPORT.md) for system acceptance until the harness can maintain a connection through runner startup.

To reproduce the optional tests, use a disposable English emulator with Clock, no saved selection, no running session and bloqade already enabled. Install both APKs. Run each separately, restoring the preconditions between attempts.

```powershell
adb install -r app\build\outputs\apk\androidTest\debug\app-debug-androidTest.apk
adb shell am instrument -w -e class com.bloqade.app.SessionStorageTest com.bloqade.app.test/androidx.test.runner.AndroidJUnitRunner
adb shell am instrument -w -e class com.bloqade.app.DeviceJourneyTest -e journey blocked com.bloqade.app.test/androidx.test.runner.AndroidJUnitRunner
adb shell am instrument -w -e class com.bloqade.app.DeviceJourneyTest -e journey allowed com.bloqade.app.test/androidx.test.runner.AndroidJUnitRunner
```
