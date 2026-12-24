# Phase 7C · Ticket redemption and history

[Debug APK](../app/build/outputs/apk/debug/app-debug.apk) · [Ticket behavior](TICKET-EXPERIENCE.md) · [Storage and migration](ARCHITECTURE.md) · [Test record](TEST-RESULTS.md) · [Limitations](KNOWN-ISSUES.md)

## Review materials

These are Android captures on the dedicated BloqadePhase2 AVD, Pixel 5 profile, Android 17 API 37, SwiftShader, 720 × 1600 px at 280 dpi. Android shell screen recordings are silent. The tests drove touch input and checked screen transitions and persisted counts. Individual animation frames were not verified in the videos.

| Journey | Screenshots | Recording |
|---|---|---|
| Start Quick Block, expand, cancel a partial pull, reopen, tear from the left | [999](phase7c/999-balance.png) · [FREE paper](phase7c/999-ticket.png) | [First redemption](phase7c/999.mp4) |
| Reinstall over existing data, start again and tear from the right | [998](phase7c/998-balance.png) · [Ticket](phase7c/998-ticket.png) | [Second redemption](phase7c/998.mp4) |
| View receipts after both blocks | [Analytics link](phase7c/analytics.png) · [Used tickets](phase7c/receipts.png) | [Open and scroll history](phase7c/history.mp4) |
| Simulated zero balance with real blocking | [Live empty ticket](phase7c/live-zero.png) · [Development balance afterward](phase7c/count.png) | [Zero through expiry](phase7c/0.mp4) |

The first two history screenshots from the automated driver caught only the header. The separate history pass allowed time for the list to render. The settled screenshot shows two 30-minute Quick Block receipts, both FREE, dated 21 Dec 2026 at 9:25 PM and 9:23 PM local emulator time, in that order. The emulator remains slow. Use the settled capture for visual review.

## Implementation

The live control displays the wallet count, with compact three-digit type. The original physical paper renderer, mesh, sound and haptic path serve both the preview and actual sessions. A full tear requests redemption once. The successful animation follows the database result. A failed request restores the stub. The zero state only shows the remaining time, expected finish and cancellation action.

Room schema 2 preserves the existing slot and DataStore. One wallet row represents a grant. A session-keyed receipt contains the original session information, completion reason, acquisition, exact decimal price and currency fields, time, offset and zone. Only the grant type and FREE label apply to current tickets. No production price is assumed. Analytics renders visible sheets in a lazy list with shared paper stock. There is no deletion UI.

Debug diagnostics offer isolated Sim 0, Sim 1 and Sim 999 controls. Live restores the normal development wallet. Release has its own single starter entitlement and excludes the development policy. The emulator's existing wallet should now show 997. Never reset that balance to reproduce the first two recordings. Use a fresh dedicated test installation or adapt the driver's expected balance.

## Tests

- Debug and release APK assembly succeeded. The debug APK installed over the previous version. The unit report shows 39 passed, zero failed or ignored.
- Five Android instrumentation tests passed. They include session storage and retry regressions, a version 1 upgrade with an active session, eight competing redemption calls, forced transaction failure, deadline crossing before commit, a zero balance, database reopening with a changed boot identifier and a second successful debit. The isolated 500-row test checked query order and exact paid formatting. It did not scroll 500 physical tickets.
- The first one-minute recording attempt returned to idle with no debit or receipt. It failed the expected 998 check. The harness then used 30 minutes and explicit movement to the opposite punch with a short hold. No completion rule changed. Both 30-minute sessions passed. Cancelling preserved 999. Full tears took the count to 998 and 997, including an intervening in-place APK reinstall. Back from receipts returned through Analytics to Quick Block.
- A simulated empty wallet permitted a new one-minute Quick Block, redirected the probe, allowed Clock, stayed active through cancellation and expired while the ticket was visible. The previously blocked app then opened without a redirect. Switching back to Live showed 997.
- The legacy one-minute diagnostic journey passed including Clock, Home, dialer, Settings, natural expiry and unrestricted reopening. Launcher took 3,584 ms. A separate route smoke run passed 4/4 with no misses and 0/4 within one second. From launch input to the later of the two focus visibility checks, Launcher took 3,884 ms, Recents 8,780 ms, notification 2,373 ms and deep link 2,058 ms. One sample each cannot establish a trend.
- After cold reboot, diagnostics showed 997 and no active block with protection connected. [Scrolled receipts](phase7c/scroll.png) retained the same timestamps and order.
- The [one-ticket simulation](phase7c/one.png) ended the diagnostic block with zero remaining. DND stayed off before and after redemption when the access prompt was cancelled. Cleanup of an enabled app-owned rule remains unverified. After selecting Live again, the unrestricted probe test passed.

## Reproduction

Run on an isolated English test device. Verify the accessibility service is actually bound after installing or running in-process tests. Reconnect via Settings if necessary. The redemption driver performs actual local debits. Use a dedicated fixture only.

```powershell
.\gradlew.bat test :app:assembleDebug :app:assembleDebugAndroidTest :app:assembleRelease :probe:assembleDebug :probe:assembleDebugAndroidTest --offline --max-workers=1 --daemon '-Dorg.gradle.jvmargs=-Xmx768m -XX:+UseSerialGC -XX:ActiveProcessorCount=2 -Dfile.encoding=UTF-8' '-Pkotlin.compiler.execution.strategy=in-process' --console=plain --no-configuration-cache
adb -s emulator-5560 install -r app/build/outputs/apk/debug/app-debug.apk
adb -s emulator-5560 install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb -s emulator-5560 install -r -g probe/build/outputs/apk/debug/probe-debug.apk
adb -s emulator-5560 install -r probe/build/outputs/apk/androidTest/debug/probe-debug-androidTest.apk
adb -s emulator-5560 shell am instrument -w -e class com.bloqade.app.DeviceJourneyTest,com.bloqade.app.SessionStorageTest,com.bloqade.app.RedemptionTest com.bloqade.app.test/androidx.test.runner.AndroidJUnitRunner
adb -s emulator-5560 shell am instrument -w -e mode redeem -e before 999 -e video true com.bloqade.probe.test/androidx.test.runner.AndroidJUnitRunner
adb -s emulator-5560 pull /sdcard/Android/data/com.bloqade.probe/files/phase7c docs/
adb -s emulator-5560 pull /sdcard/redeem.mp4 docs/phase7c/999.mp4
adb -s emulator-5560 install -r app/build/outputs/apk/debug/app-debug.apk
adb -s emulator-5560 shell am instrument -w -e mode redeem -e before 998 -e video true com.bloqade.probe.test/androidx.test.runner.AndroidJUnitRunner
adb -s emulator-5560 pull /sdcard/Android/data/com.bloqade.probe/files/phase7c docs/
adb -s emulator-5560 pull /sdcard/redeem.mp4 docs/phase7c/998.mp4
adb -s emulator-5560 shell am instrument -w -e mode quickJourney -e simulateZero true -e ticket true -e video true com.bloqade.probe.test/androidx.test.runner.AndroidJUnitRunner
adb -s emulator-5560 pull /sdcard/Android/data/com.bloqade.probe/files/phase6b/live-zero.png docs/phase7c/
adb -s emulator-5560 pull /sdcard/quickJourney.mp4 docs/phase7c/0.mp4
```

Additional route checks used the diagnostics screen with the one-ticket simulation. Run the last command after completing the test tear and returning to Live.

```powershell
adb -s emulator-5560 shell am instrument -w -e mode journey -e homePreview true com.bloqade.probe.test/androidx.test.runner.AndroidJUnitRunner
adb -s emulator-5560 shell am instrument -w -e mode launcher,recents,notification,link -e count 1 com.bloqade.probe.test/androidx.test.runner.AndroidJUnitRunner
adb -s emulator-5560 shell am instrument -w -e mode expired com.bloqade.probe.test/androidx.test.runner.AndroidJUnitRunner
```

## Outstanding verification

The dedicated API 37 SwiftShader emulator showed launcher and System UI stalls and a transient bloqade unresponsive dialog on cold start. The app recovered after waiting. Cause remains unresolved. History initially showed just the heading before both receipts rendered. Redirects remain slow. The 500-row test verified data ordering only. Check cold start, long-list rendering, animation, audio and haptics on hardware. Release was compiled only. The final deadline guard runs inside the transaction just before commit. No process kill was injected during SQLite commit. DND access was unavailable. Verify app-owned rule cleanup on redemption with policy access granted.

The release variant was compiled only. No physical phone, payment system, authentication, cloud restoration or cross-device synchronization was tested. The local clock is checked at the end of the transaction body. SQLite commit itself cannot be interrupted by an application clock check. The terminal state is recoverable, but a process kill at the exact commit boundary was not injected. Force-stop recovery and automatic blocking after a user disables accessibility remain outside the guarantees of this app.

Stopped at Phase 7C for review.
