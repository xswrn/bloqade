# Phase 6A · Quick Block and idle navigation

[Debug APK](../app/build/outputs/apk/debug/app-debug.apk) · [Reference](references/quick-block.png) · [Project status](PROJECT-STATUS.md)

From an idle debug session, open **Design preview → Quick Block · Idle navigation**. The five dock icons lead to Quick Block, Routines, Suitcases + Tickets, Analytics and Settings. The four unfinished pages show their headings. The developer menu and production entry routing are unchanged in purpose.

## Visual review

The source shows a selected 1 HR tile together with the measuring wheel. Phase 6A explicitly assigns the wheel to Custom and keeps Custom selected after dismissal. The two pairs below show the same 01 hr 00 min duration, first with 1 HR selected, then after tapping Custom. The source is on the left and a native Android capture is on the right. The comparison scales the source to equal height while preserving aspect ratio and includes each image's own system bars.

![Selected one-hour preset](phase6a/standard-hour-comparison.png)

![Custom at one hour](phase6a/standard-wheel-comparison.png)

The [first wheel comparison](phase6a/initial-wheel-comparison.png) showed a low header and readout, excessive number-to-unit gaps, a prominent grid, a low center marker and a narrow 1 without a foot. The next pass adjusted the inset calculation and spacing, softened the idle grid, moved the ruler upward and gave 1 a drawn foot. The panel proportions are based on the full black canvas. Both columns share their top and bottom, with 39.4% and 63.7% upper tiles after subtracting the gap. The marker sits halfway across 35 positions with a long grey stroke every seventh position on either side.

In the 786 × 1702 capture, the title starts near y=139, the tiles span roughly y=605–1267, the bottom controls span y=1292–1426 and the black surface ends near y=1487. The updated comparison shows the title, tile edges and lower controls close to the reference. Android's native bars, rounder perimeter and grip ends, more angular 1 and slightly tighter HR spacing remain visible differences. Typography is provisional. The design uses the specified flat #F47B20 and matte surfaces even where the mockup has a warmer hue and softer edges.

The compact, standard, large and enlarged-text checks showed no visible collisions. The fixed instrument lettering limits growth to about 12% for labels and 6% for digits, so 150% system text does not produce 150% glyphs everywhere. Review that compromise on a phone before production.

## Android screenshots

| Configuration | Default / navigation | One hour | Three hours | Custom / wheel | Custom / dismissed |
|---|---|---|---|---|---|
| 393 × 851 dp | [30 MIN](phase6a/standard-default.png) | [1 HR](phase6a/standard-hour.png) | [3 HRS](phase6a/standard-three-hours.png) | [Wheel](phase6a/standard-wheel.png) | [Back](phase6a/standard-dismissed.png) |
| 360 × 800 dp | [30 MIN](phase6a/compact-default.png) | [1 HR](phase6a/compact-hour.png) | [3 HRS](phase6a/compact-three-hours.png) | [Wheel](phase6a/compact-wheel.png) | [Back](phase6a/compact-dismissed.png) |
| 412 × 915 dp | [30 MIN](phase6a/large-default.png) | [1 HR](phase6a/large-hour.png) | [3 HRS](phase6a/large-three-hours.png) | [Wheel](phase6a/large-wheel.png) | [Back](phase6a/large-dismissed.png) |
| 360 × 800 dp, 150% text | [30 MIN](phase6a/font150-default.png) | [1 HR](phase6a/font150-hour.png) | [3 HRS](phase6a/font150-three-hours.png) | [Wheel](phase6a/font150-wheel.png) | [Back](phase6a/font150-dismissed.png) |

| Destination | Standard | 150% text |
|---|---|---|
| Quick Block | [View](phase6a/standard-default.png) | [View](phase6a/font150-default.png) |
| Routines | [View](phase6a/standard-routines.png) | [View](phase6a/font150-routines.png) |
| Suitcases + Tickets | [View](phase6a/standard-suitcases.png) | [View](phase6a/font150-suitcases.png) |
| Analytics | [View](phase6a/standard-analytics.png) | [View](phase6a/font150-analytics.png) |
| Settings | [View](phase6a/standard-settings.png) | [View](phase6a/font150-settings.png) |

## State and scope

- [QuickSelection](../app/src/main/java/com/bloqade/app/ui/idle/QuickSelection.kt) stores one total minute value. Fixed presets select 30, 60 or 180. Custom keeps that value. Back or an outside tap restores the navigation row without clearing Custom. Only another preset changes the selection. The muted hour examples wrap within 00–03 and minute examples within 00–59. These visual neighbors do not constrain a future editor.
- [IdleScreen](../app/src/main/java/com/bloqade/app/ui/idle/IdleScreen.kt) saves destination and selection across recreation. A 175 ms transition replaces only [the dock contents](../app/src/main/java/com/bloqade/app/ui/idle/IdleDock.kt). The existing grid, typography, ribbed grip and [shared perimeter](../app/src/main/java/com/bloqade/app/ui/components/ConsoleFrame.kt) supply the visual foundation. No side notch, DND, decorative phone hardware or secondary navigation is present.
- This UI uses the current brief's 30-minute default and three fixed tiles. The prior product defaults do not affect this preview. No changes to session limits, enforcement, storage, DND or ticket policy. No new libraries. The ruler, start track and suitcase button are visual only. Wheel input, haptics, inertia, start logic, extension confirmation, suitcase selection and production routing are deferred.

## Verification

Pixel 5 profile, BloqadePhase2 AVD, Android 17 API 37, Google Play x86_64, SwiftShader, gesture navigation, emulator-5560. A cold-start System UI timeout cleared after choosing Wait. The emulator was restored to 720 × 1600, 280 dpi and font scale 1.0 before the external journey.

| Check | Actual result |
|---|---|
| Gradle offline | Debug, release and debug instrumentation APKs built. 208 tasks, 5 min 20 s. |
| JVM | 27 passed, 0 failed, 0 skipped, including QuickSelectionTest. |
| Room storage and retry at expiry | 2 passed in 1.982 s. |
| IdleCaptureTest | 4 final runs passed. Standard 46.462 s, compact 38.433 s, large 37.374 s, compact with enlarged text 59.337 s. |
| Presets and dismissal | Each run checked default, 1 HR, Custom, Back, Custom, outside tap, 3 HRS, Custom, then 30 MIN. All five destinations checked at standard and enlarged text. |
| Layout stability | Wheel open versus Back dismissal at the same Custom selection showed 0 changed pixels across the full width from 7% to 85% height in each of the four runs. This checks settled frames. |
| Active Focus | Standard DesignCaptureTest passed in 32.988 s including home, dock, DND off and live preview. |

The external one-minute journey passed in 75.433 s. It checked accessibility binding, a blocked launch, the Active Home preview and return to diagnostics, an allowed launch, Home, dialer, Settings, expiry and unrestricted launch. The four-route test passed in 37.158 s. Each used one redirect request. All four returned to focus, but **0 of 4 met one second**. Each route had one attempt. The elapsed realtime boundary runs from tap injection or link dispatch to the later of a focused frame commit and the visible heading check. It includes emulator and driver delays.

| Route | Launch to event (ms) | Event to request (ms) | Launch to visible result (ms) |
|---|---:|---:|---:|
| Launcher | 1214 | 25 | 2360 |
| Recents | 5283 | 8 | 6309 |
| Notification | 1110 | 27 | 3031 |
| Deep link | 326 | 36 | 1699 |

Recents spent most of its time before the accessibility callback. These four samples were slower than the prior Phase 5 smoke results. The broader Phase 2 measurement remains the baseline.

No physical phone was tested. The historical Phase 2 redirect latency and Phase 5 software-rendering limitations remain open. The smoke sample is too small to establish a performance trend.

## Reproduction

Use a dedicated, unlocked English test AVD and the [existing fixture instructions](PHASE-2-TESTING.md). The capture test records the entire native display. The initial pass used the initial argument. The final commands run from the project root.

```powershell
.\gradlew.bat test :app:assembleDebug :app:assembleDebugAndroidTest :app:assembleRelease :probe:assembleDebug :probe:assembleDebugAndroidTest --offline --max-workers=1 --daemon '-Dorg.gradle.jvmargs=-Xmx768m -XX:+UseSerialGC -XX:ActiveProcessorCount=2 -Dfile.encoding=UTF-8' '-Pkotlin.compiler.execution.strategy=in-process' --console=plain --no-configuration-cache
adb -s emulator-5560 shell wm density 320
adb -s emulator-5560 shell wm size 786x1702
adb -s emulator-5560 install -r app/build/outputs/apk/debug/app-debug.apk
adb -s emulator-5560 install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb -s emulator-5560 install -r -g probe/build/outputs/apk/debug/probe-debug.apk
adb -s emulator-5560 install -r probe/build/outputs/apk/androidTest/debug/probe-debug-androidTest.apk
adb -s emulator-5560 shell am instrument -w -e class com.bloqade.app.DeviceJourneyTest,com.bloqade.app.SessionStorageTest com.bloqade.app.test/androidx.test.runner.AndroidJUnitRunner
adb -s emulator-5560 shell am instrument -w -e class com.bloqade.app.IdleCaptureTest -e idle standard com.bloqade.app.test/androidx.test.runner.AndroidJUnitRunner
adb -s emulator-5560 shell wm size 720x1600
adb -s emulator-5560 shell am instrument -w -e class com.bloqade.app.IdleCaptureTest -e idle compact com.bloqade.app.test/androidx.test.runner.AndroidJUnitRunner
adb -s emulator-5560 shell wm size 824x1830
adb -s emulator-5560 shell am instrument -w -e class com.bloqade.app.IdleCaptureTest -e idle large com.bloqade.app.test/androidx.test.runner.AndroidJUnitRunner
adb -s emulator-5560 shell wm size 1080x2400
adb -s emulator-5560 shell wm density 480
adb -s emulator-5560 shell settings put system font_scale 1.5
adb -s emulator-5560 shell am instrument -w -e class com.bloqade.app.IdleCaptureTest -e idle font150 com.bloqade.app.test/androidx.test.runner.AndroidJUnitRunner
adb -s emulator-5560 shell settings put system font_scale 1.0
adb -s emulator-5560 shell wm density 320
adb -s emulator-5560 shell wm size 786x1702
adb -s emulator-5560 shell am instrument -w -e class com.bloqade.app.DesignCaptureTest -e capture standard com.bloqade.app.test/androidx.test.runner.AndroidJUnitRunner
adb -s emulator-5560 pull /sdcard/Android/data/com.bloqade.app/files/phase6a docs/
adb -s emulator-5560 shell wm size reset
adb -s emulator-5560 shell wm density reset
adb -s emulator-5560 shell dumpsys accessibility | Select-String 'Bound services|Enabled services|Crashed services'
```

After in-process instrumentation the service was enabled but unbound. Reconnect bloqade through Android Accessibility Settings on the test device and confirm it appears under Bound services before running the external probe. The reconnect succeeded before both probe tests. Allow the first session to expire naturally as part of the journey.

```powershell
adb -s emulator-5560 shell am instrument -w -e mode journey -e homePreview true com.bloqade.probe.test/androidx.test.runner.AndroidJUnitRunner
adb -s emulator-5560 shell am instrument -w -e mode launcher,recents,notification,link -e count 1 com.bloqade.probe.test/androidx.test.runner.AndroidJUnitRunner
```

Await visual approval before starting Phase 6B.
