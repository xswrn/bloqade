# bloqade · Project status

Owner confirmed lower-case bloqade and permanent ID com.bloqade.app. The Android Studio root directory remains bloq. Keep the provided [product specification](product.md) authoritative and read [mechanics](mechanics.json), [checklist](BLOCKING-CHECKLIST.md), [design](design.md), [active UI](active-focus-ui.md) and both reference images before further work.

## Phase 7C · Awaiting review

[Phase 7C report](PHASE-7C-REPORT.md) · [Debug APK](../app/build/outputs/apk/debug/app-debug.apk) · [Receipts](phase7c/receipts.png)

Room schema version 2 adds a one-time debug grant of 999, a separate release starter policy of one and immutable receipts. A full tear commits the guarded session release, debit and receipt together. The successful animation follows commit. Analytics → Used Tickets renders newest first. Use isolated Sim 0, 1 or 999 in diagnostics for repeatable tests and Live to return to the persistent wallet. No payments, accounts or cloud sync.

Debug and release assembled. 39 unit and five app instrumentation tests passed. Two real Quick Blocks reduced 999 → 998 → 997 across an in-place reinstall. Cancellation, simulated zero with expiry, and history after reboot passed. The [post-reboot capture](phase7c/scroll.png) shows both original receipts. Awaiting review.

## Phase 7B · Tear playground

[Phase 7B report](PHASE-7B-REPORT.md) · [Recording](phase7b/tear.mp4) · [Debug APK](../app/build/outputs/apk/debug/app-debug.apk)

Debug and release built. All 39 debug unit tests and two Android regressions passed. The protected one-minute Quick Block passed after rebinding accessibility through Settings. Blocking, allowed Clock, [live zero](phase7b/live-zero.png), Keep, reopening and natural expiry with the sheet visible all worked. The previously blocked probe opened without a redirect afterward.

The repeated 2,340-frame benchmark exceeded 16.67 ms on 2,337 frames. The smaller gfxinfo capture reported 30/37 janky compared with 15/16 in Phase 7A. These are different metrics. Physical interaction review is pending.

Debug diagnostics → Design preview → Paper · Tear playground. The sample uses cached print layers, a deforming stub, a one-shot simulated confirmation and local sound and haptics. See [ticket contract and asset sources](TICKET-EXPERIENCE.md). Real sessions remain protected. No redemption, inventory or history. Wait for explicit authorization before any Phase 7C work.

## Phase 7A · Physical presentation

[Report and Android evidence](PHASE-7A-REPORT.md) · [Ticket experience](TICKET-EXPERIENCE.md) · [Debug APK](../app/build/outputs/apk/debug/app-debug.apk)

Tap the count beside the expanded timer. Live sessions show the faded, previously torn zero-ticket sheet, with actual remaining time and estimated finish. Keep block active and Back cancel. Natural expiry dismisses the sheet. Debug design previews contain the unused, priced and used specimens and a one-ticket Active Focus example. No purchase amount or balance is assumed in live use.

The ticket package owns the paper, matching perforation edges, independent print layers, receipt formatting and reversible presentation. Outfit and IBM Plex Mono are locally bundled under OFL. Dependencies, session storage, permissions and blocking logic remain unchanged.

Debug and release built. All 36 debug unit tests, two device regressions, four capture batches, both one-minute journeys and four route smoke checks passed on the dedicated API 37 emulator. No route met one second. The recording run showed 15 janky frames out of 16 on SwiftShader. Physical performance and visual approval remain pending.

Do not start further work without explicit scope. Tearing, redemption, balance persistence, billing and Analytics are deferred. Zero tickets means no in-app early exit. Older phase notes below describe their respective milestones.

## Phase 6B · Quick Block and session integration

[Report with screenshots and recordings](PHASE-6B-REPORT.md) · [Debug APK](../app/build/outputs/apk/debug/app-debug.apk) · [Results](TEST-RESULTS.md) · [Limitations](KNOWN-ISSUES.md)

Both variants register the normal MainActivity launcher and accessibility service. Opening the app shows Quick Block or the existing Active Focus console according to the persisted session. Debug diagnostics are a separate task via `adb shell am start -n com.bloqade.app/.ui.debug.DebugActivity`. The standalone design preview cannot start a session.

Use 30, 60 or 180 minutes, or open Custom for the 1–720 minute velocity-sensitive horizontal wheel. Only a full slide or the accessible review action can request a block. Durations over 180 require confirmation. No protection means no Quick Block. The picker uses the existing DataStore selection or essentials only and copies at most eight packages at commitment. TEST retains its historical maximum. Room version 1, clock correction, reboot bounds, DND ownership, native launcher and expiry policy are unchanged. No dependency additions.

Debug and release builds, 32 JVM tests, Room and retry tests, the idle UI regression, recorded and unrecorded wheel tests, the one-minute Quick Block and original diagnostic journey all passed. All four launch routes redirected. Only the deep link met one second. Final unrecorded wheel p50 was 53 ms, with 63 of 93 frames janky. A missed full slide in an intermediate recording led to measuring release on the fixed track. Both retests passed. Physical-device motion, haptics and TalkBack remain pending. The prior latency limits still apply. No ticket spending or in-app early exit. The named suitcase editor, future schedules and ticket redemption require separate scope. Stop here for owner review.

## Historical Phase 6A handoff

[Visual report, comparison pairs and screenshots](PHASE-6A-REPORT.md) · [Debug APK](../app/build/outputs/apk/debug/app-debug.apk) · [Quick Block reference](references/quick-block.png)

From the idle debug interface choose **Design preview → Quick Block · Idle navigation**. Quick Block starts at 30 MIN. The 1 HR and 3 HRS tiles also set the single minute value. Custom retains the value and stays selected after Back or an outside tap restores the five-icon dock. The remaining destinations are visual placeholders. The idle canvas uses the shared frame without side notches. The wheel, Slide to Start and suitcase are visual only. Session enforcement, Active Focus behavior, production routing, dependencies and storage are unchanged.

Debug and release built. All 27 JVM tests, Room, retry expiry, four emulator viewport runs including 150% text, and the standard Active Focus capture passed. The one-minute blocking journey passed and all four launch routes redirected, with 0/4 within one second on the software emulator. Physical-device checks and the previous latency and frame timing issues remain open. Review type scaling, geometry and icons before authorizing Phase 6B. Do not start wheel input, haptics, inertia, start actions, extension confirmation, suitcase selection or production routing without explicit scope.

Earlier [Phase 5 report, screenshots and video](PHASE-5-REPORT.md) · [Earlier tests](TEST-RESULTS.md)

## Phase 5 handoff

Choose Design preview for the simulated console, or Open Active Home in a running debug session for real snapshot launches, engine progress and manual DND. Use Android Back to return to diagnostics. No production launcher or ticket operations. The latest [collapsed](references/phase5/active-home-collapsed.png) and [expanded](references/phase5/active-home-expanded.png) references supersede the old three-dot mark and blank dock. Shared motion state drives the rail and destinations, bottom utilities, countdown edge and separate sample ticket. SessionDnd owns only a session-specific priority rule. No new dependencies or schema changes.

Both builds, 24 unit tests, Room, retry, four one-minute journeys and four launch samples passed. Only one launch met a second. Frame timing is poor on the software emulator. A manual relaunch recovered the deadline with TIMER_ONLY after force-stop. Automatic DND cleanup needs access and an executing process. Physical-device validation remains pending. Preserve zero tickets = no early exit. The Phase 6A update above supersedes this handoff.

The sections below describe earlier phases.

## Phase 4 handoff

The shared ActiveFocusScreen composes the existing clock, date and grid with a DND capsule, ribbed thumbs, an edge-attached curved notch, grid and suitcase icons, an orange indicator, the three-node mark and an upward chevron. The dock is a blank charcoal band beneath a rounded black canvas. Both states use full-height coordinates. No new dependencies. The font remains provisional. The samples show simulated DND and static controls. No DND permission, gesture navigation inside the app, animation, early exit or blocking changes were added.

Debug and release builds, 20 unit tests, Room and retry instrumentation, the one-minute preview journey and all four route checks passed. Only one route met one second. Dock comparisons found zero changed pixels in the fixed artwork at all three requested sizes and 150% text. See [test results](TEST-RESULTS.md). Phase 2 latency and physical-device checks remain open. Await owner review of the notch, dock, typography and controls and explicit authorization before Phase 5.

## Phase 3 handoff

The shared main UI package provides explicit dark and light themes, reusable typography and size values, cached circular grid, stacked date and a supplied-time Canvas clock with two sets of ten numerals. A separate local minute source listens to protected Android broadcasts only while resumed. The debug-only activity owns sample controls. Phase 4 moved common viewport positioning into the shared time layer. The existing debug focus surface, blocking rules and production session implementation remain separate. No new dependencies or changes to the approved source references.

Review the hour and minute forms, platform type samples and provisional neutral colors before integrating. The reference font is unidentified. No permanent font has been selected. The remaining phase scope needs owner direction.


## Implemented

- One product app module plus an isolated :probe fixture APK and its instrumentation for device testing. Kotlin, Hilt, Compose Material 3, MVVM, coroutines and StateFlow. [Architecture](ARCHITECTURE.md) maps packages to responsibilities.
- Serialized session start, Room single-slot commit before enforcement, expired tombstone, fixed package snapshot and DataStore draft. Elapsed realtime plus 5-second wall correction and bounded boot recovery. Monotonic time controls enforcement and display rounds independently.
- Event-only accessibility service, essential exceptions, session-aware bounded redirects and connection health. No reading screen contents or replacing the launcher.
- Debug-only 1/5/15 minute controls, disclosure, app choices, basic local diagnostics and black focus view. No release launcher or registered release service yet. No session reset or early exit.
- Local debug timing, a separate one-minute UI journey and a four-route latency driver. See [commands and phone checks](PHASE-2-TESTING.md).
- Cache the focus intent for a binding, request a return without animation and reuse loaded app labels while active. Keep all policy, expiry, recovery and cancellation checks.

## Build versions

Gradle 9.6.0, AGP 9.5.3 with built-in Kotlin, Kotlin Compose plugin 2.2.10, KSP 2.3.6, Java bytecode 17, min SDK 29, compile/target 37. Hilt 2.59.2, Room 2.8.4, DataStore Preferences 1.2.0, coroutines 1.10.2, Compose BOM 2025.10.01, Activity Compose 1.11.0, Lifecycle 2.9.4. JUnit 4.13.2, AndroidX JUnit 1.3.0, Runner 1.7.0 and platform UiAutomation. See [catalog](../gradle/libs.versions.toml).

## Phase 3 verification

Final debug and release builds passed. All 20 unit tests passed after isolating the simulated old process in the existing rollback test and adding an expired-state assertion. Room, retry expiry, the one-minute journey and four route smoke checks passed. Captures verified 360 × 800, 393 × 851 and 412 × 915 dp including a separate 150% font check. Android reported a single clock node updating from 04:40 AM to 04:41 AM. See [results and exact commands](TEST-RESULTS.md). Physical verification and Phase 2 latency limitations remain open.

## Phase 2 verification and limits

Unit tests, Room, Android retry test and debug/release builds passed. The updated debug APK is app/build/outputs/apk/debug/app-debug.apk. Run app instrumentation first. It restarts the process and can leave accessibility enabled but unbound. Use Settings to reconnect, check the binding and use the separate probe target for journeys.

The external one-minute journey passed, including allowed Clock, Home, dialer, Settings, expiry and unrestricted relaunch. Final emulator matrix verified 80/80 returns with one request each, compared with 79/80 at baseline. Only 35/80 met one second, up from 27/80. Recents remained slow (6095.5 ms median, 5258 ms before the event). The focus activity now suppresses outgoing events while resumed. Verify split-screen behavior separately.

Reboot preserved the original deadline with 149 seconds remaining. Rebooting again across expiry left the session idle and the probe accessible. A repeat on the final APK confirmed 243 s left and a live binding in diagnostics, but the extra visible active check timed out during setup. The final expired check passed after the System UI dialog was dismissed. Checks ran on an Android 17 API 37 emulator. Physical verification is pending. See [measured results and raw data](TEST-RESULTS.md) and [known issues](KNOWN-ISSUES.md).

## Handoff

Wait for explicit instructions before starting another phase. Keep the debug launcher separate. A production entry point and service registration will be needed when that scope is approved. Preserve zero tickets = no early exit. Reuse the engine, add Room migrations before changing schema and verify app switching on target phones. Do not assume a system lock or automatic recovery after force-stop.

Next scope must come from the owner. Consult the product's open decisions only when relevant, including account and offline policies, schedule limits and daylight-saving behavior, travel conflicts and ticket artwork. Provider, billing, scheduling and redemption decisions remain open.
