# Phase 5 · Interactive Active Focus

[Debug APK](../app/build/outputs/apk/debug/app-debug.apk) · [Regression results](TEST-RESULTS.md) · [Architecture](ARCHITECTURE.md) · [Limitations](KNOWN-ISSUES.md)

## Try the controls

Install the debug APK over the previous debug build using `adb install -r app/build/outputs/apk/debug/app-debug.apk`. Select the intended device with `-s SERIAL` if multiple devices are connected. Open **Design preview** for deterministic time, balance, progress, application and simulated DND examples. For a real session, select allowed apps, start the test block, then choose **Open Active Home**. Back first closes transient layers or restores Home, then returns to the existing session diagnostics. The deadline keeps running.

- Tap the lower-left notch. The timer grows from the frame. Completion runs from the bottom upward or from right to left. The text is drawn at identical coordinates in two clipped passes. HH:MM always rounds upward. Tap outside to close. A ticket tap only shows a preview.
- Drag the right grip up for Widgets or down for Allowed Apps. Drag to the middle to return. Swipe the widget content sideways. Only snapshot entries can launch in a live session.
- Swipe the chevron up to reveal the six sample utilities. Scroll sideways, then swipe down, tap outside or press Back. These utilities do not launch external apps.
- During a live session drag the moon grip down to enable priority interruptions. If Android access is missing, read the disclosure before opening Settings. Return and drag again. Drag up to withdraw bloqade's contribution. Independent Android modes may keep the effective state on. Starting a block alone does not enable DND.

## Review materials

[Collapsed original](references/phase5/active-home-collapsed.png) · [Expanded original](references/phase5/active-home-expanded.png) · [Phase 4 baseline](PHASE-4-REPORT.md)

[Collapsed comparison](phase5/collapsed-pair.png) · [Expanded comparison](phase5/expanded-pair.png) · [Android screen recording](phase5/bloqade-demo.mp4)

Each comparison places the full supplied image on the left and the actual 393 × 851 dp emulator on the right. The 32-second recording uses an injected gesture sequence in the design preview with simulated DND. It includes reversal attempts. It does not verify real policy changes or tactile feedback.

| State | Samples |
|---|---|
| Collapsed | [0%](phase5/phase5-c0.png) · [25%](phase5/phase5-c25.png) · [50%](phase5/phase5-c50.png) · [75%](phase5/phase5-c75.png) |
| Expanded | [0%](phase5/phase5-e0.png) · [25%](phase5/phase5-e25.png) · [50%](phase5/phase5-e50.png) · [75%](phase5/phase5-e75.png) · [99%](phase5/phase5-e99.png) |
| Tickets | [0](phase5/phase5-ticket0.png) · [1](phase5/phase5-ticket1.png) · [3](phase5/phase5-ticket3.png) · [10](phase5/phase5-ticket10.png) |
| Allowed Apps | [0](phase5/phase5-apps0.png) · [1](phase5/phase5-apps1.png) · [4](phase5/phase5-apps4.png) · [8](phase5/phase5-apps8.png) |
| Other states | [Widgets](phase5/phase5-widgets.png) · [Utilities](phase5/phase5-dock.png) · [DND on](phase5/phase5-home.png) · [DND off](phase5/phase5-off.png) |
| 360 × 800 | [home](phase5/phase5compact-home.png) · [e50](phase5/phase5compact-e50.png) · [dock](phase5/phase5compact-dock.png) |
| 412 × 915 | [home](phase5/phase5large-home.png) · [e50](phase5/phase5large-e50.png) · [dock](phase5/phase5large-dock.png) |
| 360 × 800 at 150% text | [home](phase5/phase5font-home.png) · [e50](phase5/phase5font-e50.png) · [dock](phase5/phase5font-dock.png) |

## Visual pass

The [initial capture](phase5/phase5first-e50.png) showed a round DND grip, a faint grid and too little inset around the collapsed pill. The final pass restored an elongated active grip, raised the chevron, increased dot contrast, adjusted the rail and moved the indicator closer to the thumb. The frame uses 2.1% of viewport width with concentric corners. The timer center is at 79.7% of portrait height. Its right edge reaches 47.6% of the reference width. The ticket is a separate circle with symmetric cutouts.

The approved geometry uses native Android bars, the existing provisional monospace and flat #F47B20. The reference includes warmer photographed highlights. Examples show exact fractions, so the approved 01:45 example uses 25% of a 140-minute sample. Real sessions use the existing engine. Font weight, drag feel and physical haptics still need owner review.

## Verification and open issues

The final debug and release builds passed, as did 24 unit tests, Room and retry instrumentation, the existing one-minute journey, three additional interactive expiry journeys and four route smoke checks. The fixed comparison region had zero changed pixels between closed, expanded and dock states in all four tested configurations.

DND testing covered permission denial, manual enable and disable, an independently active mode, external changes, revocation and regrant, manual process relaunch and expiry. The OS retained DND during revocation. Cleanup succeeded after access was restored. Force-stop disabled accessibility and the first relaunch timed out. The app subsequently showed the recovered deadline and TIMER_ONLY until the service was reconnected.

Performance remains open. Only the deep link met one second. Recents took 6097 ms. Android reported 87.50% janky frames during the recording and 78.63% in a separate unrecorded run on the 60 Hz SwiftShader emulator. This does not establish smooth motion. Higher refresh rates, tactile feel, interrupted multi-touch, screen-lock stress and physical phone performance remain unverified. See the [full test log](TEST-RESULTS.md).

The account, ticket debit, extension workflow, utility integrations, production launcher and later phases remain outside this change.