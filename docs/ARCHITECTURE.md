# bloqade · Architecture

## Phase 7C · Local redemption

Room schema 2 adds wallet and redemptions in an additive 1→2 migration. The existing session slot and DataStore stay intact. The initial wallet insert ignores conflicts, including a fully spent balance. TicketPolicy lives in variant sources. Debug uses local:development:v1. Release uses local:starter:v1. No grant is represented as hundreds of individual records. Scoped simulation wallets are debug-only and are never merged into the normal history.

SessionEngine serializes refresh, creation and redemption with the same mutex. It reconciles time and rejects an unrelated ID. Room checks the deadline again, conditionally decrements a positive wallet, closes the matching ACTIVE slot as REDEEMED and inserts a receipt with sessionId as primary key. A last clock check before returning from the transaction rolls all three writes back if expired. SQLite owns the final commit. The app cannot sample elapsed time inside the filesystem commit itself. Recovery treats both expired and redeemed records as terminal.

A committed result publishes an empty session immediately. This cancels expiry work, causes the service to invalidate pending redirects and causes SessionDnd to reconcile its owned rule. No new alarm is used. A presentation snapshot is held by the UI during the commit and successful animation. It cannot authorize enforcement. The receipt carries a UUID, source, start, original duration, label, completion reason, grant type, decimal text and ISO currency when paid, epoch milliseconds, zone and offset. Rendering uses that offset. The lazy list composes visible sheets with shared stock. The Room stream currently reads the structured rows for this wallet as a list.

When accounts arrive, provision a stable account key and an idempotent starter entitlement on the account side. Import at most eligible starter and purchased records under an explicitly approved merge policy. Never convert development or simulation quantities into production credit. Never grant again because the stored value is zero. Preserve original amounts as exact decimals. A future scheduler must give each occurrence a unique durable ID and consult completed occurrences before restarting one. No scheduling or account logic ships here.

## Phase 7A architecture

## Presentation within Active Focus

The [ticket experience](TICKET-EXPERIENCE.md) lives under [ui/ticket](../app/src/main/java/com/bloqade/app/ui/ticket/). SessionHome supplies the session name and planned duration. ActiveFocusScreen retains the console, expanded panel and live leftMs while the ticket is visible. A local presentation flag and animation progress drive both the origin and destination. The modal surface owns Back and shields the previous layer from touch and accessibility actions. Removing a session destroys the entire presentation. Nothing in the ticket package depends on Room, policy management, service binding or a redemption API.

TicketData derives unused, used or empty from the presence of a ticket and an offset timestamp. TicketStock builds a fixed nonrepeating texture, cached masks, typefaces and a small mesh patch once on Dispatchers.Default. TicketGeometry supplies matching paper pieces and reversible punch indexing. TicketContent handles editorial baselines and formatting. TicketPaper composes the cut sheet, separately rendered body, stamp and stub. TicketScreen coordinates safe sizing, the spring transition, the one-shot hint and cancellation. The preview catalogue and fake receipts live in src/debug. Reference images remain test assets only.

## Phase 6B architecture

## Normal application flow

MainActivity is the single-task launcher for both variants. FocusService is registered in main with BIND_ACCESSIBILITY_SERVICE and window state events only. The platform launcher stays unchanged. The debug-only diagnostic task remains addressable explicitly. A TEST redirect in a debug build targets that task so the existing probe can observe its heading. Quick Blocks redirect to the launcher activity. [Phase 6B evidence](PHASE-6B-REPORT.md).

SessionViewModel shares the engine subscription, resume reconciliation, health, app discovery, saved selection and launch checks. SessionHome renders the Phase 5 console and manual DND for both activities. The entry activity observes the live session and returns to idle on natural expiry. An allowed launch requires the same live session and package membership. A missing package reports an unavailable app.

QuickViewModel captures an immutable BlockRequest before review. The review action consumes the pending request once. A busy guard protects asynchronous saves and starts. The engine serializes TEST and QUICK_BLOCK through the same mutex, reconciles any current row, checks protection for Quick Block, validates limits, persists and only then publishes. TEST remains limited to 180 minutes. QUICK_BLOCK requires explicit confirmation above 180, caps duration at 720 and caps selection at eight. Room continues to store the source enum by name in the existing version 1 slot. No destructive migration. AllowedPreferences retains the existing test_selection DataStore and allowed key. The enabled selection for the next start is separate from the live Room snapshot.

QuickSelection stores totalMinutes, Custom and dock visibility in saveable UI state. Wheel owns transient displacement, velocity and a cancellable settle job. Slow movement uses one tick per minute. Accelerated movement uses a smooth gain and bounded exponential decay. A new pointer cancels motion. The stationary marker and 35 moving ticks share a cached drawing surface. Neighbor offsets read fractional state in graphics layers. No app enumeration or persistence runs on drag. The slide starts only on a complete release, with a separate accessible review action. The debug design preview supplies no start callback.

## Historical notes through Phase 5

## Phase 5 · Interactive console

ActiveFocusScreen owns transient visual state. Axis maps drag distance and projected release velocity to spring settlement. The destination layer, grip and marker share the same displacement. Dock displacement drives the frame opening, panel position and rail withdrawal. Compose animator duration scale and Android view haptics respect system preferences. TimerEdge clips two passes of the same glyphs at the progress boundary. Both fills derive from Session.duration and the raw remaining milliseconds already sampled by DebugViewModel. Future extensions must update effective duration and deadline together. No gesture writes session state.

The debug session uses an immutable ID snapshot with a final live membership check before launch. DesignPreviewActivity supplies independent demonstration balances and applications. Widgets and utilities have no privileged actions. Back unwinds transient layers before returning to the existing diagnostics.

SessionDnd runs in application scope after Room recovery. It serializes policy calls on IO, records prior filter and session before activation and uses a session-specific condition URI. Android combines the explicit priority rule with other modes. Releasing this contribution leaves independent policies intact. Effective state comes from NotificationManager, refreshed through broadcasts and resume. Loss of policy access defers cleanup until permitted. Blocking never depends on DND. The exported rule information activity displays static explanatory text and does not process intent data.

References include [Android 15 policy changes](https://developer.android.com/about/versions/15/behavior-changes-15#dnd), [AutomaticZenRule](https://developer.android.com/reference/android/app/AutomaticZenRule) and [NotificationManager](https://developer.android.com/reference/android/app/NotificationManager#setAutomaticZenRuleState(java.lang.String,%20android.service.notification.Condition)). The Phase 4 section below describes the previous static version.

The bloqade application module uses AGP built-in Kotlin, Hilt/KSP and Compose Material 3. The product specification remains [product.md](product.md). Through Phase 5 the launcher and service registration were debug-only. Phase 6B supersedes that routing. The normal launcher now hosts Quick Block and Active Focus. There is no reset or ticket redemption API.

## Session lifecycle

- The Hilt singleton SessionEngine serializes start and recovery under a coroutine mutex. It exposes read-only StateFlow and the current live session. The service and ViewModel use the same instance. No screen owns a timer.
- RoomSessionStore persists one slot atomically with Room upsert. Unique IDs distinguish runs. The slot contains either the current session or the last expired tombstone. Each commit precedes activation. A failed initial load prevents starting over an unread session. Storage errors are reported. Android backup is disabled.
- TestPreferences uses Preferences DataStore for the next selection only. Session.start copies the package IDs into an unmodifiable set. New installations never implicitly join that set.
- The domain Clock supplies wall time, elapsedRealtime and BOOT_COUNT. Same boot remaining = end minus anchor wall minus elapsed since anchor. Drift of at least 5,000 ms rewrites both anchors and end together, without changing live remaining. After reboot take the nonnegative minimum of wall time left and saved bound minus new uptime. This relies on the session predating this boot. Persist the reduced bound. Never revive an expired row.
- An application-scope delay checks the deadline once. Application creation, service bind, activity resume, screen-on, unlock, time changes and app events reconcile. Sleep may defer cleanup until wake. Every action checks actual time independently. The lifecycle-subscribed UI rounds to nearest seconds with a floor of one until expiry. It does not write per tick.
- No foreground service, wake lock, exact alarm or boot receiver. Android reconnecting the service or starting the app triggers recovery after boot/unlock. Reconciliation occurs on the next opportunity when the process is absent.

## Enforcement

FocusService receives only window state changes. It uses package, class and event time, never window trees, text or screenshots. Package visibility queries are scoped. A system binding permission protects the exported service. No incoming intent extras can start or release a session. The launcher stays installed.

BlockingPolicy evaluates the snapshot plus system exceptions. The service resolves the home app, dialer, settings handlers and enabled keyboards, and exempts common Android system packages. It avoids known dialogs, unknown targets, a locked screen and stale events. The service opens the singleTask launcher activity, which renders the current engine state. A matching return window event or actual activity window focus confirms success. Intent delivery or resume suppresses duplicate starts during a slow transition. Retry at most once after 1.1 seconds if the original window evidence is still fresh. Recheck the session ID, time, permission, device and latest window before each attempt. Losing focus, a disconnect or session end cancels work.

ProtectionMonitor observes the enabled-service setting and service callbacks independently. Disabled means OFF while idle or TIMER_ONLY during a session. Enabled but disconnected or a detected redirect failure means DEGRADED. READY requires a live connection. Local diagnostics include the number of confirmed redirects for the process. No foreground app history is saved.

## Source map

- main/java/com/bloqade/app/domain contains session data, clock and store contracts.
- blocking contains the policy, session engine and Android service adapter.
- core/permissions tracks protection. data/local and di provide persistence and bindings.
- debug/java/com/bloqade/app contains the temporary UI, ViewModel and draft preferences.
- test and androidTest contain deterministic clock tests, a Room round trip and a real-delay retry test.
- The separate :probe fixture has no dependency from :app. Its instrumentation runs the opt-in cross-app journeys without restarting bloqade. See [measurement protocol](PHASE-2-TESTING.md).

## Phase 2 redirect path

The service resolves its own launcher intent once per binding and asks Android to skip the return transition. It still checks that the external package is launchable. During a session the debug ViewModel reuses loaded app labels on resume and refreshes the list when the session ends. An activity resume suppresses further launches from outgoing events until the activity pauses. This signal cannot confirm a redirect by itself. The deadline, snapshot and retry checks are unchanged. Debug timing markers use elapsed realtime. Only the fixture generates package-specific timing samples. The driver requires both a focused frame commit and a visible active heading. No window-content capability was added to the service.

## Phase 4 · Static Active Focus

[ActiveFocusScreen](../app/src/main/java/com/bloqade/app/ui/focus/ActiveFocusScreen.kt) accepts a supplied local date/time and explicit DND and dock state. It selects the existing dark palette and draws the Phase 3 grid, shared [time layer](../app/src/main/java/com/bloqade/app/ui/focus/FocusTimeLayer.kt), then the controls. The previous debug-only placement calculation moved unchanged into the shared layer. The existing clock samples reuse it. The full viewport remains the measurement basis in either dock state.

- [DndCapsule](../app/src/main/java/com/bloqade/app/ui/focus/DndCapsule.kt) renders the moon, label and grip. DND is sample data on debug surfaces. There is no policy access, permission request, production registration or system state change.
- [FocusNavigationNotch](../app/src/main/java/com/bloqade/app/ui/focus/FocusNavigationNotch.kt) draws mirrored cubic shoulders to the physical right edge. Safe insets move the content inward while the extension stays connected to the edge. The grid and suitcase share an axis with the grip. The separate position dot and axis share the same vertical anchor.
- [FocusHardware](../app/src/main/java/com/bloqade/app/ui/components/FocusHardware.kt) supplies the two grip sizes, custom icons, three-node mark and chevron. The mark and chevron have at least 48 dp layout space. The closed-state chevron clears the native navigation inset. The dock covers only the bottom and corner areas, raises the mark and hides the notch and chevron.
- [DesignPreviewActivity](../app/src/debug/java/com/bloqade/app/ui/preview/DesignPreviewActivity.kt) provides static, scaled and live samples. [DebugActivity](../app/src/debug/java/com/bloqade/app/ui/debug/DebugActivity.kt) offers an explicit session-only view. Its saved flag is scoped to the active session. Android Back clears that flag and expiry removes the preview with the session. Standard enforcement and the existing debug countdown and allowed apps remain the default.
- The Android test APK includes the unmodified reference PNGs as test assets for local comparison sheets. They are not app assets. The external probe can opt into checking the session preview using the homePreview argument.

## Phase 3 visual components

- The main source set contains the two explicit palettes, typography, dimensions and shape in [ui/theme](../app/src/main/java/com/bloqade/app/ui/theme/). The design does not use Material dynamic color. Both palettes use the same renderer.
- [BloqadeDotGridBackground](../app/src/main/java/com/bloqade/app/ui/components/background/BloqadeDotGridBackground.kt) caches a path of circular subpaths relative to the canvas origin. It needs no per-dot layout or animation.
- [BloqadeClock](../app/src/main/java/com/bloqade/app/ui/components/clock/BloqadeClock.kt) accepts LocalTime and draws four fixed cells on one Canvas. The hour and minute forms are defined once in [Numerals](../app/src/main/java/com/bloqade/app/ui/components/clock/Numerals.kt). AM/PM has an independent gutter. The whole clock exposes one time description. [BloqadeDate](../app/src/main/java/com/bloqade/app/ui/components/date/BloqadeDate.kt) accepts LocalDate and exposes a spoken date.
- [rememberLocalMinute](../app/src/main/java/com/bloqade/app/ui/components/clock/LocalMinute.kt) samples the device's local date and time on resume. While resumed a system receiver resamples on TIME_TICK, TIME_SET, time-zone and date changes, screen-on and unlock. It unregisters on pause or disposal. No timer job, second ticker, wakeup or session dependency.
- [DesignPreviewActivity](../app/src/debug/java/com/bloqade/app/ui/preview/DesignPreviewActivity.kt) is private to the debug APK. The idle debug page launches the menu. Back leaves each clean sample. The shared time layer uses viewport proportions, safe drawing insets and measured date height to position the clock. Explicit native bar styles follow the selected sample palette.
- Optional [capture test](../app/src/androidTest/java/com/bloqade/app/DesignCaptureTest.kt) runs on a dedicated emulator with an explicit capture argument. It requires focus before taking a full display screenshot. This test runner is separate from accessibility enforcement. As in Phase 2, app-targeted instrumentation can interrupt accessibility binding.

## Dependency references

See the [version catalog](../gradle/libs.versions.toml), [AGP compatibility](https://developer.android.com/build/releases/agp-9-5-0-release-notes), [built-in Kotlin](https://developer.android.com/build/migrate-to-built-in-kotlin), [KSP](https://github.com/google/ksp/releases/tag/2.3.6), [Hilt](https://github.com/google/dagger/releases/tag/dagger-2.59.2), [Room](https://developer.android.com/jetpack/androidx/releases/room), [DataStore](https://developer.android.com/jetpack/androidx/releases/datastore) and [Compose BOM](https://developer.android.com/develop/ui/compose/bom). Android's [service API](https://developer.android.com/reference/android/accessibilityservice/AccessibilityService) and [activity start restrictions](https://developer.android.com/guide/components/activities/background-starts) govern redirects.
