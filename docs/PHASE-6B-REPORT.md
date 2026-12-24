# Phase 6B · Quick Block to Active Focus

[Debug APK](../app/build/outputs/apk/debug/app-debug.apk) · [Project status](PROJECT-STATUS.md) · [Architecture](ARCHITECTURE.md) · [Tests](TEST-RESULTS.md) · [Known issues](KNOWN-ISSUES.md)

## Review on a test phone

Install with `adb install -r app/build/outputs/apk/debug/app-debug.apk`. Launch bloqade normally. If protection is unavailable, complete a slide, read the disclosure, open Android Accessibility Settings and enable bloqade. Return and slide again. Access alone never starts a session. The separate debug task opens with `adb shell am start -n com.bloqade.app/.ui.debug.DebugActivity`.

1. Start at 30 MIN. Select 1 HR, then Custom. Move right slowly for one-minute increments. Swipe rapidly to move across hours. Touch during coast and reverse. Back and outside taps should restore navigation without losing Custom.
2. Select 3 HRS, then Custom. Move one minute to the right, complete the slide and review duration, local finish, allowed apps and ticket warning. Cancel and verify 03 hr 01 min remains. Only confirm if prepared to wait for natural expiry.
3. Choose the suitcase, select Clock and use the selection. Select Custom and swipe left to 00 hr 01 min. Try a tap and partial slide, then release a full slide. Open a nonessential disallowed app. In Active Focus, drag the orange right thumb down and open Clock. Reopen bloqade, wait for Quick Block to return and retry the blocked app.
4. Check tick weight, boundary detents and start feedback with system haptics on and off. Check the accessible confirmation using TalkBack. Test without recording on hardware before tuning the motion.

## Implementation

[Wheel](../app/src/main/java/com/bloqade/app/ui/idle/Wheel.kt) uses the 6A tick spacing, velocity in dp/s, a smooth gain from 1× to 9×, exponential coast capped at 115 additional minutes, elastic edge displacement and spring settlement. Fractional displacement is transient. New touches invalidate previous motion. The stationary orange marker overlays the moving scale. Numeric layers follow displacement while unit labels stay still. The vertical neighboring numbers are indicators only.

[Start controls](../app/src/main/java/com/bloqade/app/ui/idle/QuickControls.kt) accept a thumb release at 93% travel. TalkBack activation goes through explicit review. Preset and wheel interaction never write to Room. [QuickViewModel](../app/src/main/java/com/bloqade/app/ui/QuickViewModel.kt) captures the allowed packages and selected minutes, and rechecks readiness through [SessionEngine](../app/src/main/java/com/bloqade/app/blocking/engine/SessionEngine.kt). A failed save cannot publish a new block. The existing session owns the deadline and all cleanup. The manual DND contribution, launcher, exceptions and zero-ticket rule are unchanged.

The suitcase picker uses the existing saved package selection, including the eight-app cap and removal of unavailable packages. Choosing No suitcase uses essentials only without deleting the list. Named suitcase management and ticket operations remain outside this phase.

## Captured Android media

| Actual recording | Actions |
|---|---|
| [Wheel, presets and review](phase6b/quickDemo.mp4) | Fixed presets, Custom, slow movement from 180 to 181, fast movement, touch and reverse, Back and outside dismissal, incomplete slide, extended slide, cancel and preset reset |
| [Quick Block to Active Focus](phase6b/quickJourney.mp4) | Existing Clock selection, minimum duration, partial and completed slide, blocked launch, Allowed Apps, Clock and active re-entry |

These are Android screenrecord captures of the actual UI on the test emulator. The recorder is time-limited to 48 seconds per clip. The second test continues after recording stops to check natural expiry and unrestricted relaunch. Touch points and tactile responses are not recorded.

| Setup | Active and recovery |
|---|---|
| [Default](phase6b/default.png) · [One-minute detent above three hours](phase6b/precision.png) · [Fast adjustment](phase6b/wheel.png) | [Active Home](phase6b/active.png) |
| [Extended confirmation](phase6b/extended.png) · [Suitcase](phase6b/suitcase.png) | [Allowed Apps](phase6b/allowed.png) |
| [One minute](phase6b/minute.png) | [Idle after expiry](phase6b/expired.png) |

## Verification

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

## Reproduction on the dedicated emulator

Use the [Phase 2 English Pixel fixture](PHASE-2-TESTING.md) with Clock as the only allowed app and the probe installed. Connect the service through Settings after app instrumentation. Verify the bound service and READY before each external journey. Commands below assume a running AVD.

```powershell
.\gradlew.bat test :app:assembleDebug :app:assembleDebugAndroidTest :app:assembleRelease :probe:assembleDebug :probe:assembleDebugAndroidTest --offline --max-workers=1 --daemon '-Dorg.gradle.jvmargs=-Xmx768m -XX:+UseSerialGC -XX:ActiveProcessorCount=2 -Dfile.encoding=UTF-8' '-Pkotlin.compiler.execution.strategy=in-process' --console=plain --no-configuration-cache
adb -s emulator-5560 install -r app/build/outputs/apk/debug/app-debug.apk
adb -s emulator-5560 install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb -s emulator-5560 install -r -g probe/build/outputs/apk/debug/probe-debug.apk
adb -s emulator-5560 install -r probe/build/outputs/apk/androidTest/debug/probe-debug-androidTest.apk
adb -s emulator-5560 shell am instrument -w -e class com.bloqade.app.DeviceJourneyTest,com.bloqade.app.SessionStorageTest com.bloqade.app.test/androidx.test.runner.AndroidJUnitRunner
adb -s emulator-5560 shell am instrument -w -e class com.bloqade.app.IdleCaptureTest -e idle standard com.bloqade.app.test/androidx.test.runner.AndroidJUnitRunner
adb -s emulator-5560 shell dumpsys accessibility | Select-String 'Bound services|Enabled services|Binding services|Crashed services'
# If enabled but unbound, reconnect bloqade in Android Accessibility Settings and check binding again.
adb -s emulator-5560 shell am instrument -w -e mode quickDemo -e video false com.bloqade.probe.test/androidx.test.runner.AndroidJUnitRunner
adb -s emulator-5560 shell am instrument -w -e mode quickDemo -e video true com.bloqade.probe.test/androidx.test.runner.AndroidJUnitRunner
adb -s emulator-5560 shell am instrument -w -e mode quickJourney -e video true com.bloqade.probe.test/androidx.test.runner.AndroidJUnitRunner
adb -s emulator-5560 pull /sdcard/Android/data/com.bloqade.probe/files/phase6b docs/
adb -s emulator-5560 pull /sdcard/quickDemo.mp4 docs/phase6b/
adb -s emulator-5560 pull /sdcard/quickJourney.mp4 docs/phase6b/
adb -s emulator-5560 shell am instrument -w -e mode journey -e homePreview true com.bloqade.probe.test/androidx.test.runner.AndroidJUnitRunner
adb -s emulator-5560 shell am instrument -w -e mode launcher,recents,notification,link -e count 1 com.bloqade.probe.test/androidx.test.runner.AndroidJUnitRunner
```
