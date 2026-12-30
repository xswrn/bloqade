# Current verification notes

The phase reports below are historical snapshots. Their references to missing destinations, a single saved list, zero tickets and debug-only sessions describe earlier builds. The current app includes weekly routines, Analytics, Settings, live ticket redemption and a local starter per installation. Paid packs remain debug simulations. No account sync is enabled.

Current verification still needs a physical-device pass for redirect deadlines, screen-off expiry, interruption rules, animation pacing, accessibility and power use. Android may delay alarms, interrupt service binding or display a target before the redirect. There is no guarantee of zero exposure. The monthly calendar and permission screens should remain fullscreen.

Database v5 preserves recoverable historical sessions before replacing the live slot. Previously overwritten records cannot be reconstructed. Recovery after a reboot uses the last persisted remaining budget. Focus uses the current local time zone. The in-app data notice requires review before publication along with the hosted privacy policy and Play declarations.

# Phase 7C limits

The dedicated API 37 SwiftShader emulator showed launcher and System UI stalls and a transient bloqade unresponsive dialog on cold start. The app recovered after waiting. Cause remains unresolved. History initially showed just the heading before both receipts rendered. Redirects remain slow. The 500-row test verified data ordering only. Check cold start, long-list rendering, animation, audio and haptics on hardware. Release was compiled only. The final deadline guard runs inside the transaction just before commit. No process kill was injected during SQLite commit. See the [Phase 7C report](PHASE-7C-REPORT.md). DND access was unavailable. Verify app-owned rule cleanup on redemption with policy access granted.

# Phase 7B limits

- [Ticket performance and recording](PHASE-7B-REPORT.md) show severe SwiftShader jank. The repeated benchmark uses timed windows. Delayed frames may cross phase boundaries. Confirm smoothness, pressure cues, sound realism and haptic strength on hardware. The emulator MP4 is silent.
- The test AVD encountered a cold-boot System UI ANR. Wait until boot completes and check for dialogs before starting instrumentation. The original baseline also had two failed control lookups after a successful run.
- The playground is a debug simulation. Fixed tear positions are for visual checks. Live sessions have zero tickets. Billing, redemption, balance changes and history remain unavailable.
- Phase 2 redirect latency remains unresolved. No performance result here measures physical-device protection.

# Phase 6B limits

- Android marked 63/93 wheel frames janky without recording and 77/95 with recording. The recorded start sample had 18/19 janky frames. No smoothness claim. All four TEST routes returned but only one within a second. An intermediate build missed an extended slide under load. Both final runs passed after using stationary track coordinates and including finger-up. Retest interrupted slides and multi-touch on hardware. Software-emulator timings include the driver and Android system. No physical device, tactile feedback, TalkBack, high-refresh or OEM battery-management checks were performed.
- The dedicated test AVD can leave accessibility enabled but unbound after app instrumentation. Use the system Accessibility Settings switch, then verify the bound service before testing. Quick Block checks actual readiness every time. Losing permission after commitment still leaves the countdown running. The system can always revoke access.
- A saved selection is the single existing DataStore list. No suitcase bypasses it for the current setup without erasing it. A fresh task defaults to the saved list. Named sets, scheduling and ticket redemption are still future work. The four other idle destinations remain placeholders. Open debug diagnostics by explicit activity name.
- The external driver tested extended review and cancellation. Domain and Room tests covered committed extended durations. No 12-hour real-time wait was performed. A release build was produced, while all device evidence uses the debug variant. Earlier redirect latency and DND cleanup constraints remain in effect.

# Phase 5 limits (historical)

- The 60 Hz SwiftShader debug recording showed 238 janky frames of 272, with a 73 ms median. A separate unrecorded sequence showed 92 janky frames out of 117. The host also produced a System UI ANR during startup. Retest without recording on physical hardware before judging motion quality. No physical, higher refresh, TalkBack, multi-pointer stress, physical haptics or alternate cutout validation.
- The system combines modes. DND ON represents the effective filter, including rules outside bloqade. The app can withdraw only its own rule. Granting permission never triggers automatic activation. After revocation Android can retain an active rule. If access stays revoked, automatic removal cannot be guaranteed. Use Android Modes to inspect active rules. Regranting allows cleanup. No audio or notification-delivery guarantee. Test API 29–34 separately.
- Force-stop on the API 37 emulator disabled accessibility. A manual relaunch recovered the unchanged deadline with TIMER_ONLY. Reconnect in Android Settings and confirm READY. Process death or sleep may delay rule cleanup until Android runs the app again.
- The interactive surface is an option within the debug session. The default diagnostics, including protection status, remain available with Back. Ticket balance is provisional and no ticket can be spent. Utility interactions are samples. The reference and app differ slightly in grid intensity, type, rib contrast and the Android gesture area.

# Known issues after Phase 2

- Android controls service binding and foreground activity launches. A blocked window may appear briefly. A live connection cannot guarantee every redirect. READY describes current service health, not a lock. Users can always disable or remove the app.
- The service deliberately has no window content capability. It infers the active package from recent window state events and observes the return to bloqade. There is no independent continuous foreground query. A missed or ambiguous event, split screen, picture-in-picture, a notification, a deep link or a vendor overlay can cause missed detections. A return without a matching class may go uncounted. Retries stop when evidence is stale. No polling fallback.
- Apps without visible launcher entries and unknown windows are left alone. System safeguards include whole packages such as Settings and dialer. Home, keyboard and calling implementations vary by manufacturer. Changing defaults mid-session may require a service reconnect. Validate emergency access on each target device without making a call.
- Sleep, app process death and device restart may defer database cleanup until the next lifecycle or window event. Every enforcement check uses the live deadline. Recovery cannot establish true time across a reboot combined with arbitrary wall-clock tampering. If BOOT_COUNT is unavailable, lower elapsed time indicates reboot, but a higher elapsed reading may be ambiguous. No guarantee after force-stop, user data deletion or vendor background restrictions.
- No Play distribution or physical device reliability claim. The debug app has no production UI or release launcher. Account, ticket, scheduling, DND, notification filtering and related checklist items remain outside Phase 2.

## Verification limits

- App-targeted instrumentation restarts bloqade and may leave the enabled service unbound. Run Room and retry tests first. Restore the service through Android Accessibility Settings if necessary. The [separate driver](PHASE-2-TESTING.md) checks connection and READY before timing.
- Final emulator matrix verified 80/80 returns with one request each, compared with 79/80 at baseline. Only 35/80 met one second, up from 27/80. Recents remained slow (6095.5 ms median, 5258 ms before the event). The focus activity now suppresses outgoing events while resumed. Verify split-screen behavior separately.
- Recents can take several seconds to resume a task before the first usable event. Diagnostics measure a committed focused frame plus a visible test heading. These are software observations with polling overhead. Emulator rendering, machine load and cold starts vary.
- On reboot the emulator produced app launch timeouts and one obstructing System UI ANR. Allow Android to bind after unlock and verify the actual connection. An enabled switch by itself is insufficient.
- Physical phones, vendor-specific launchers and emergency dialers remain unverified. The test opened the ordinary dialer without dialing. The probe driver uses an English Pixel layout. No split-screen, picture-in-picture or notification filtering claim.
