# Phase 7B · Interactive perforation review

[Debug APK](../app/build/outputs/apk/debug/app-debug.apk) · [Gesture recording](phase7b/tear.mp4) · [Interaction and sound sources](TICKET-EXPERIENCE.md)

## Review

On a debug build, launch diagnostics and select **Design preview → Paper · Tear playground**. Grab either end of the horizontal perforation. Pause, release halfway, try again from the other side, then traverse to the opposite punch. After the receipt retracts the playground remains open. **Reset preview** restores one sample. The percentage buttons freeze the following left-to-right examples.

[0%](phase7b/tear-0.png) · [25%](phase7b/tear-25.png) · [50%](phase7b/tear-50.png) · [75%](phase7b/tear-75.png) · [100%](phase7b/tear-100.png)

The 32-second Android screenrecord run exercises a paused partial pull with release, a slow left start, a slow right start and a fast complete pull. The simulated completions allow time for falling paper, recoil, stamping and retraction. Android shell screenrecord produced silent video. The harness drove real input and recorded frames. It did not validate each video frame or actual sound output. Physical speaker, haptic quality, lock interruption and multi-finger device testing remain pending.

## Boundaries

The playground and its sample confirmation, interactions and sound bank compile only into debug. The production app still presents the protected empty ticket. There is no redemption, inventory, early exit, account change or history. A single callback receives the completion opportunity before the fall. A missing confirmation restores the stub. A future server or database flow will need an asynchronous result and session checks. No live ticket may be inferred from this demo.

## Profiling

BloqadePhase2, Android 17 API 37, Pixel 5 profile, SwiftShader, 786 × 1702 px at 320 dpi, debug. The older presentation test uses Android gfxinfo during opening, hint and cancellation while recording.

| Presentation run | Frames | Janky | p50 ms | p95 ms |
|---|---:|---:|---:|---:|
| Phase 7A report | 16 | 15 (93.75%) | 350 | 1750 |
| Installed 7A before change | 15 | 15 (100%) | 750 | 4000 |
| Updated build | 37 | 30 (81.08%) | 69 | 1850 |

The original build's cold boot attempts encountered unavailable window services and a System UI ANR. After choosing Wait, one comparison run passed and two more failed to locate the initial ticket control. No failed attempt contributed timing data. The recorded samples suggest a lower median, but the latest p95 is still higher than the historical Phase 7A result. The tiny samples, load and recording overhead prevent attribution to the cache alone.

Inspection found that stock generation and paths were already cached. The one-time edge hint still measured and drew type and both clipped paper surfaces repeatedly. The updated unused sheet caches printed layers off the UI thread. The new renderer uses a fixed vertex buffer and deforms the printed stub rather than measuring glyphs during motion. Motion values are read during drawing. Preexisting opening alpha layers and the additional mesh shadow still incur compositing work. No CPU or allocation trace was collected.

### Repeated measurements without recording

Android Window FrameMetrics TOTAL_DURATION in ms. Eight opening cycles and six rounds each of partial, slow left, slow right and fast input. Nearest-rank percentiles. The last column counts durations above a 60 Hz budget of 16.67 ms. This definition differs from gfxinfo's jank classification. Input and timed observation windows label callbacks, so delayed frames can land in adjacent stages. The stamp window includes the transition into the receipt.

| Stage | Frames | Median ms | p95 ms | Over budget |
|---|---:|---:|---:|---:|
| open | 143 | 61.2 | 1036.3 | 142 (99.30%) |
| slow | 1469 | 116.7 | 171.6 | 1467 (99.86%) |
| restore | 84 | 109.6 | 187.8 | 84 (100.00%) |
| fall | 264 | 113.5 | 174.1 | 264 (100.00%) |
| stamp | 261 | 94.8 | 161.5 | 261 (100.00%) |
| fast | 119 | 93.9 | 175.7 | 119 (100.00%) |

The software emulator missed the frame budget on almost every frame. Smoothness is unresolved. Check physical hardware before signing off. The blocking engine does not depend on this renderer.

## Regression

Gradle test and debug and release builds succeeded. The debug report recorded 39 tests, zero failures and zero skipped. New stroke cases exercise invalid grabs, both directions, threshold crossing, reversal, cancellation and a fresh grab. The Room and device regression tests passed. The opt-in capture, measurement and presentation runs passed after installation. The protected one-minute Quick Block passed after rebinding accessibility through Settings. Blocking, allowed Clock, [live zero](phase7b/live-zero.png), Keep, reopening and natural expiry with the sheet visible all worked. The previously blocked probe opened without a redirect afterward.

## Reproduce on the dedicated fixture

The active session test expects the existing English Phase 2 fixture. After instrumentation, check the bound service and reconnect in Accessibility Settings if needed.

```powershell
.\gradlew.bat test :app:assembleDebug :app:assembleDebugAndroidTest :app:assembleRelease :probe:assembleDebug :probe:assembleDebugAndroidTest --offline --max-workers=1 --daemon '-Dorg.gradle.jvmargs=-Xmx768m -XX:+UseSerialGC -XX:ActiveProcessorCount=2 -Dfile.encoding=UTF-8' '-Pkotlin.compiler.execution.strategy=in-process' --console=plain --no-configuration-cache
adb -s emulator-5560 install -r app/build/outputs/apk/debug/app-debug.apk
adb -s emulator-5560 install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb -s emulator-5560 install -r -g probe/build/outputs/apk/debug/probe-debug.apk
adb -s emulator-5560 install -r probe/build/outputs/apk/androidTest/debug/probe-debug-androidTest.apk
adb -s emulator-5560 shell am instrument -w -e class com.bloqade.app.DeviceJourneyTest,com.bloqade.app.SessionStorageTest com.bloqade.app.test/androidx.test.runner.AndroidJUnitRunner
adb -s emulator-5560 shell wm density 320
adb -s emulator-5560 shell wm size 786x1702
adb -s emulator-5560 shell am instrument -w -e class com.bloqade.app.TicketCaptureTest -e tickets tear com.bloqade.app.test/androidx.test.runner.AndroidJUnitRunner
adb -s emulator-5560 pull /sdcard/Android/data/com.bloqade.app/files/phase7b docs/
adb -s emulator-5560 pull /sdcard/tear.mp4 docs/phase7b/
adb -s emulator-5560 shell am instrument -w -e class com.bloqade.app.TicketCaptureTest -e tickets measure com.bloqade.app.test/androidx.test.runner.AndroidJUnitRunner
adb -s emulator-5560 shell am instrument -w -e class com.bloqade.app.TicketCaptureTest -e tickets video com.bloqade.app.test/androidx.test.runner.AndroidJUnitRunner
adb -s emulator-5560 shell wm size reset
adb -s emulator-5560 shell wm density reset
Start-Sleep -Seconds 4
adb -s emulator-5560 shell dumpsys accessibility | Select-String 'Bound services|Enabled services|Binding services|Crashed services'
adb -s emulator-5560 shell am instrument -w -e mode quickJourney -e ticket true -e video false com.bloqade.probe.test/androidx.test.runner.AndroidJUnitRunner
```

Stop for interaction review. All Phase 7C functionality remains deferred.
