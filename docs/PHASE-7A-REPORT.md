# Phase 7A · Physical ticket design and presentation

[Debug APK](../app/build/outputs/apk/debug/app-debug.apk) · [Ticket design and future rules](TICKET-EXPERIENCE.md) · [Architecture](ARCHITECTURE.md) · [Project status](PROJECT-STATUS.md)

## Review

In the debug build, run `adb shell am start -n com.bloqade.app/.ui.debug.DebugActivity` when idle and choose **Design preview**. The **Paper** entries open the six review examples directly. **Tickets · 1** demonstrates the spring transition and one-time edge lift from the expanded timer. **Keep block active** and Android Back return to that same console.

[Android recording](phase7a/ticket.mp4) · [Perforation close-up](phase7a/standard-perforation.png) · [Paper close-up](phase7a/standard-texture.png) · [Mark close-up](phase7a/standard-brand.png)

| Viewport at 320 dpi | Complete | Stamped | Empty |
|---|---|---|---|
| 360 × 800 dp | [Unused](phase7a/compact-unused.png) | [Used](phase7a/compact-used.png) | [Zero](phase7a/compact-zero.png) |
| 393 × 851 dp | [Unused](phase7a/standard-unused.png) | [Used](phase7a/standard-used.png) | [Zero](phase7a/standard-zero.png) |
| 412 × 915 dp | [Unused](phase7a/large-unused.png) | [Used](phase7a/large-used.png) | [Zero](phase7a/large-zero.png) |

[Quick Block](phase7a/standard-quickTicket.png) · [Long routine name](phase7a/standard-routineTicket.png) · [Euro receipt](phase7a/standard-currency.png) · [Live Quick Block with no tickets](phase7a/live-zero.png)

The screenshots include native bars. The detail images enlarge captured pixels threefold. Paid and used data appear only in debug design examples. The production path uses the zero-ticket view because there is no balance provider. It shows live time remaining and estimated local completion, with no early exit.

## Reference comparison

The left image is the supplied file, the right is a render from the Android app. The test aligns the paper tops and widths, cropping surrounding black space for this comparison only. The supplied [unused](references/phase7/unused.png) and [used](references/phase7/used.png) copies were verified byte for byte against the two original PNGs in docs/references. The local used artwork has different copy from the inline mockup. Both files remain unchanged. The written Phase 7A instruction controls the used headline and supporting sentence.

![Unused ticket, original and implementation](phase7a/standard-unused-pair.png)

![Used ticket, original and implementation](phase7a/standard-used-pair.png)

The first [unused](phase7a/first-unused-pair.png) and [used](phase7a/first-used-pair.png) renders showed tighter type, high-contrast holes and a cleaner stamp. The refinement widened the printed faces and tracking, added a compressed and lightly weathered paper rim, gave the holes a sloped wall with a smaller transparent center and introduced more uneven ink pickup. A cached alpha mask avoids repeatedly drawing thousands of flecks during the hint.

The final comparison shows similar margins, line breaks, rule positions and stub proportions. The printed three-node mark replaces the staircase. True transparent punches look darker against black, the fibers are finer and more uniform, and the button keeps the app's slightly lighter brand orange. The long routine wraps onto two lines within the session row. The stamp uses the receipt offset and a narrower date face than the reference. The taller Android viewports retain extra black space above and below the ticket to preserve the paper's proportions.

## Verification

The dedicated BloqadePhase2 AVD used the Pixel 5 profile, Android 17 API 37 Google Play x86_64 and SwiftShader. Only the debug variant ran on the emulator. No physical phone was tested.

- Gradle completed debug and release assembly and both instrumentation APK builds. The debug unit report recorded 36 passing tests, zero failures and zero ignored. Four ticket cases cover historical price and currency, state and duration, live remaining time and matching punch order from either side.
- DeviceJourneyTest and SessionStorageTest passed. All four final capture runs passed. The three viewport batches exercised all three states, with Quick Block, longer name and alternate currency at 393 × 851 dp. The recording test opened the funded example from the actual Active Focus layout, waited for the hint, pressed Keep block active, verified the ticket count control returned, then separately checked opening and cancelling with Back.
- The separate probe passed the one-minute Quick Block journey after verifying the service was bound. A disallowed launch redirected, Clock stayed accessible, the zero-ticket sheet opened, cancellation returned to the console and the sheet reopened. With the sheet open, natural expiry returned to Quick Block. The formerly blocked app opened without a redirect. This used the restored 720 × 1600 px, 280 dpi fixture.
- The original diagnostic one-minute journey passed including launcher redirect, Active Home preview and return, allowed Clock, Home, dialer, Accessibility Settings, expiry and unrestricted launch.
- Route smoke tests verified a redirect request, a subsequent focus frame and an independently observed return within the 12-second test timeout. Each route ran once in this separate smoke run. The measure ends at the later of the focus frame and the visible return. All values below are milliseconds since the probe launch action on one monotonic clock.

| Route | Target resumed | Window event | Request | Visible result |
|---|---:|---:|---:|---:|
| Launcher | 523 | 1032 | 1038 | 2184 |
| Recents | 5198 | 5255 | 5277 | 6321 |
| Notification | 242 | 400 | 407 | 1443 |
| Deep link | 106 | 165 | 184 | 1027 |

Four out of four redirected, each with one request. None met one second. Recents spent most of the measured interval before the target resumed. These single observations cannot establish a change in reliability.

### Performance

Android gfxinfo on the recording run reported 15 of 16 frames janky (93.75%), p50 350 ms, p90 1,450 ms and p95 1,750 ms. The separate Quick Block start measured 18 of 19 janky, p50 85 ms and p95 750 ms. These are small samples from a software renderer with instrumentation overhead. The recording can skip intermediate spring and hint frames. The test verified the endpoints, without frame-by-frame validation of the lift. Review smoothness on physical hardware before approving motion. The Phase 2 redirect latency limitation remains open.

## Reproduction

Use an isolated English test AVD with gesture navigation. The external journey expects the Phase 2 fixture with Clock available. Reconnect through Android Accessibility Settings after in-process instrumentation if the service shows enabled but unbound. The separate probe checks the real binding and protection readiness. The first capture timed out while an Android System UI ANR dialog covered the app. Choosing Wait cleared the obstruction and the same capture passed.

```powershell
.\gradlew.bat test :app:assembleDebug :app:assembleDebugAndroidTest :app:assembleRelease :probe:assembleDebug :probe:assembleDebugAndroidTest --offline --max-workers=1 --daemon '-Dorg.gradle.jvmargs=-Xmx768m -XX:+UseSerialGC -XX:ActiveProcessorCount=2 -Dfile.encoding=UTF-8' '-Pkotlin.compiler.execution.strategy=in-process' --console=plain --no-configuration-cache
adb -s emulator-5560 install -r app/build/outputs/apk/debug/app-debug.apk
adb -s emulator-5560 install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb -s emulator-5560 install -r -g probe/build/outputs/apk/debug/probe-debug.apk
adb -s emulator-5560 install -r probe/build/outputs/apk/androidTest/debug/probe-debug-androidTest.apk
adb -s emulator-5560 shell am instrument -w -e class com.bloqade.app.DeviceJourneyTest,com.bloqade.app.SessionStorageTest com.bloqade.app.test/androidx.test.runner.AndroidJUnitRunner
adb -s emulator-5560 shell wm density 320
adb -s emulator-5560 shell wm size 786x1702
Start-Sleep -Seconds 3
adb -s emulator-5560 shell am instrument -w -e class com.bloqade.app.TicketCaptureTest -e tickets standard com.bloqade.app.test/androidx.test.runner.AndroidJUnitRunner
adb -s emulator-5560 shell am instrument -w -e class com.bloqade.app.TicketCaptureTest -e tickets video com.bloqade.app.test/androidx.test.runner.AndroidJUnitRunner
adb -s emulator-5560 shell wm size 720x1600
Start-Sleep -Seconds 3
adb -s emulator-5560 shell am instrument -w -e class com.bloqade.app.TicketCaptureTest -e tickets compact com.bloqade.app.test/androidx.test.runner.AndroidJUnitRunner
adb -s emulator-5560 shell wm size 824x1830
Start-Sleep -Seconds 3
adb -s emulator-5560 shell am instrument -w -e class com.bloqade.app.TicketCaptureTest -e tickets large com.bloqade.app.test/androidx.test.runner.AndroidJUnitRunner
adb -s emulator-5560 pull /sdcard/Android/data/com.bloqade.app/files/phase7a docs/
adb -s emulator-5560 pull /sdcard/ticket.mp4 docs/phase7a/
adb -s emulator-5560 shell wm size reset
adb -s emulator-5560 shell wm density reset
Start-Sleep -Seconds 4
adb -s emulator-5560 shell dumpsys accessibility | Select-String 'Bound services|Enabled services|Binding services|Crashed services'
# Verify the service binding in Accessibility Settings before the probe journeys.
adb -s emulator-5560 shell am instrument -w -e mode quickJourney -e ticket true -e video false com.bloqade.probe.test/androidx.test.runner.AndroidJUnitRunner
adb -s emulator-5560 pull /sdcard/Android/data/com.bloqade.probe/files/phase6b/live-zero.png docs/phase7a/
adb -s emulator-5560 shell am instrument -w -e mode journey -e homePreview true com.bloqade.probe.test/androidx.test.runner.AndroidJUnitRunner
adb -s emulator-5560 shell am instrument -w -e mode launcher,recents,notification,link -e count 1 com.bloqade.probe.test/androidx.test.runner.AndroidJUnitRunner
```

Interactive tearing, falling paper, audio, perforation haptics, redemption, balance persistence, analytics, purchases and account synchronization remain deferred. Await visual approval.
