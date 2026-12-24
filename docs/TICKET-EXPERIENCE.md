# The bloqade ticket

## Phase 7C · Live tickets

Active Focus takes its count from Room. Open the expanded timer and tap the ticket count. Grab either punched edge and drag across the perforation. Releasing short of the opposite punch restores the stub. Only a complete traversal submits a request. Keep block active and Back dismiss an uncommitted sheet. Natural expiry can remove an unfinished gesture without a debit.

The live request uses the same paper, motion, tactile ticks and sonification as the playground. On rejection the paper springs back. Only a committed receipt permits the final rip, recoil, fall and USED impression. Blocking ends before the animation. The retained display is discarded after retraction. Recreating the process returns to the durable state without replaying a debit.

Analytics → Used Tickets shows receipts newest first with the original local date and time, amount, currency and session details. No user deletion or aggregate metrics. Receipt data stays on this installation. Removing the app or clearing app data can remove the local ledger.

Debug starts with 999 FREE tickets. Release starts with one FREE ticket under a different key. The controls **Sim 0**, **Sim 1** and **Sim 999** in idle debug diagnostics select a fresh isolated simulated wallet. **Live** or restarting the process returns to the normal allocation. The paper playground remains a separate simulation.

Older notes below describe previous milestones. Live behavior above supersedes the preview-only limitations.

## Phase 7B · Isolated interaction review

Open **Design preview → Paper · Tear playground** in debug diagnostics. One sample ticket is available on every reset. Each percentage control holds the registered left tear at the chosen stage. The 100% control freezes separation before flight. Reset before trying another gesture. Back leaves the playground. The simulated receipt has no connection to a session, balance, billing or Analytics.

Grab either punched edge and drag across the paper. A 56 dp target surrounds each edge. Direction locks on touch. Progress only advances and returns under spring tension on an incomplete release. Completion requires physical traversal into the opposite cutout. Speed only affects the detached paper's flight. Secondary pointers, cancellation and losing foreground cancel an unfinished attempt.

The printed session top and stub are cached as separate transparent layers with matching coordinates. The debug renderer reuses a 60 × 10 vertex grid with position and color buffers. The attached portion stays registered. Bent columns carry both the paper and ink. The exposed edge uses the original perforation and deterministic strands. A gravity curve, decaying curl, directional rotation and flutter drive the fall. The confirmed sample receipt supplies its own stamp and exits upward.

### Audio and touch

[Sample 1](../app/src/debug/res/raw/fibre0.b64) · [2](../app/src/debug/res/raw/fibre1.b64) · [3](../app/src/debug/res/raw/fibre2.b64) · [4](../app/src/debug/res/raw/fibre3.b64) · [Final separation](../app/src/debug/res/raw/fibre4.b64)

Original synthetic effects made for bloqade, without third-party samples or attribution requirements. The five Base64 files contain mono 24 kHz 16-bit PCM WAV. Seed 771 drives filtered noise bursts, short decaying resonances and overlapping cracks. The longer final sample has a denser burst. These are synthesized effects, with realism still subject to listening review. SoundPool preloads the cache copies as assistance sonification. No volume, routing or interruption-policy changes. The enabled flag allows a later preference. Punch crossings select a grain and playback speed. Short grains decay during a pause. Cancellation stops active streams. The existing view feedback path observes system settings. Fast ticks are spaced by at least 48 ms.

The completion callback executes on traversal before the visual sequence. Only debug can supply a simulated confirmation. Future live use needs an asynchronous confirmed result, expiry arbitration and the transaction described below. No real redemption is implemented.

## Phase 7A presentation

[Review and device evidence](PHASE-7A-REPORT.md) · [Unused reference](references/phase7/unused.png) · [Used reference](references/phase7/used.png)

## Presentation contract

Tap the left timer, then the orange ticket count. Active Focus recedes while the ticket grows out of the count control toward the center of the safe area. The paper and dark surround share one spring progress value. A short localized lift runs once on a complete unused ticket. Reduced motion follows Android's animator duration scale and skips the hint when animations are disabled. Back or **Keep block active** reverses the transition. Natural expiry removes the session UI, including its preview. The ticket never owns a session timer, issues a release request or debits a balance.

The release app has no ticket inventory yet. Live sessions therefore show the faded torn **NO TICKETS LEFT** view. The countdown derives from the engine's sampled remaining milliseconds. Expected finish uses the local wall clock plus that same remaining interval. The launcher, protection policy, cleanup and DND observer retain their original responsibilities.

For design review, launch the debug-only diagnostics with `adb shell am start -n com.bloqade.app/.ui.debug.DebugActivity`. Choose **Design preview** and a **Paper** entry. **Tickets · 1** starts on the expanded console for testing the actual opening motion. Paid and used examples exist only in the debug source set. The used sheet is a receipt, so Back returns from it without offering another action.

## Data and artwork

- TicketData takes the session name and original planned duration. The current session model has no extension operation. When extension arrives, preserve the original planned duration independently of its effective deadline. Future routines pass their captured names.
- Each TicketIssue holds a stable ID, acquisition type, immutable decimal amount, ISO currency and optional redemption time with offset. Formatting reads the stored amount and locale, never a current price. Starter tickets can carry no paid amount. A missing issue means zero. A present redemption timestamp selects the used design and supplies its local date and time.
- The user-specified used wording supersedes the question visible in the second image. The three-node geometry is shared with the original bloqade mark. The circle is omitted in print. The orange node ink and red-orange receipt ink have independent distressed masks.
- The physical coordinate space is 1000 × 1540 units. The perforation lies at y = 1005 with 28 holes and two edge punches. Upper and lower paths intersect and subtract the same irregular contour. Stock, registration and holes use the same origin. A used sheet exposes the upper remnants and frayed edge. Live sessions do not expose interactive tearing.
- The procedural stock uses a fixed seed, a smoothly varying grain field, small light and dark fibers, occasional colored threads, punched openings and relief at the cut. One application cache prepares the stock and typefaces off the UI thread. Live values, logo, text, stub, stamp and surface are drawn independently. The guidance mesh deforms a small registered patch across the left punch. It never advances a tear.
- The app bundles [Outfit](https://github.com/google/fonts/tree/main/ofl/outfit) and [IBM Plex Mono](https://github.com/google/fonts/tree/main/ofl/ibmplexmono) locally as lossless Base64 font resources with their original [Outfit license](../app/src/main/assets/licenses/outfit/OFL.txt) and [Plex license](../app/src/main/assets/licenses/ibmplexmono/OFL.txt). No runtime download. The app's everyday clock typography is unchanged.

## Future interaction contract · deferred

The latest horizontal perforation replaces the earlier proposed downward cut. Permit starting from either the left or the right edge. Use the corresponding order of the same physical holes. Deform both matching edges with progressive paper resistance, realistic tearing sound and one tactile tick per crossed perforation. Cancellation, interruption and an incomplete tear consume nothing. Zero tickets offers no tearing, purchase, gift or free exit.

A full tear immediately requests one atomic, idempotent redemption for the active session and specific ticket. Recheck expiry, session identity and balance. Natural expiry wins without a debit. Only a successful commitment may release the block, drop the bottom stub, stamp the upper piece USED with the redemption time and retain it in Analytics. Session cleanup must never wait for decorative motion. Future work must resolve the account and offline policy in the product specification. No part of this transaction or history is implemented in Phase 7A.
