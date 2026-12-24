# Phase 4 · Active Focus Home

[Debug APK](../app/build/outputs/apk/debug/app-debug.apk) · [Test log](TEST-RESULTS.md) · [Architecture](ARCHITECTURE.md)

Open **Design preview** on the idle development screen. The first six entries show Home with DND on or off, an open dock, compact and large sizes, and a live clock. Android Back returns to the menu. Active Home always uses the dark palette. The Phase 3 light clock studies remain available separately.

During an actual debug session, choose **Preview Active Home · simulated DND OFF**. Android Back reveals the running countdown, health and allowed apps. This path does not change the session deadline, grant a ticket or end the block. The DND label represents sample data only. No device DND setting or policy permission is used.

## Original and Android side by side

The test APK alone includes the original artwork. Each comparison shows the cropped reference viewport on the left, then the actual installed Android app on the right. The reference crop excludes the outer phone body, retains its own status area and is scaled to the Android screenshot height. The Android screenshot is unmodified. Native status icons and gesture navigation are expected to differ.

### Home

![Home comparison](phase4/standard-home-pair.png)

### Open dock

![Dock comparison](phase4/standard-dock-pair.png)

## Screenshots

| Phone | Closed | Open |
|---|---|---|
| 360 × 800 dp | [Home](phase4/phone360-home.png) | [Dock](phase4/phone360-dock.png) |
| 393 × 851 dp | [Home](phase4/standard-home.png) | [Dock](phase4/standard-dock.png) |
| 412 × 915 dp | [Home](phase4/phone412-home.png) | [Dock](phase4/phone412-dock.png) |
| 360 × 800 dp at 150% text | [Home](phase4/font150-home.png) | [Dock](phase4/font150-dock.png) |

[DND off](phase4/standard-off.png) · [Live time](phase4/standard-liveHome.png) · [First Home comparison](phase4/homeFirst-home-pair.png) · [First dock rendering](phase4/homeFirst-dock.png)

## Visual findings

The first comparison showed a low, slightly wide DND capsule, strong grip lines and connectors visible through the brand nodes. On the 393 × 851 dp viewport the second pass raised the capsule top by about 8 px and reduced its width from 14.5% to 14.3% of the screen. Lighter recesses, slightly larger outline icons and opaque grey nodes over dimmer links preserve the small details. The existing grid, numeral geometry and placement were retained.

The notch meets the screen edge at both shoulders. Opening the dock retracts the notch, keeps its orange indicator and raises the mark above the rounded lower edge. The date, DND capsule and clock had zero changed pixels in the comparison region on all four configurations. The region spans 8–51% of screen height, excluding the rightmost 18% below 45% where the notch changes. Large text remained clear of the clock in the 150% sample. Live Home showed Friday 18 December at 08:39 AM, matching the time in Android's status bar.

The chevron sits about 21 px higher than the scaled reference at standard size for gesture clearance. The flat #F47B20 appears a little more saturated than the photographed controls. Native bars, type weight and the fixed indicator position remain visible differences for review.

## Regression results

Debug and release builds passed. All 20 unit tests, the Room and retry tests, four capture runs and the external one-minute session passed on Android 17. The session test opened Home, restored the working debug controls with Back and confirmed unrestricted access after natural expiry.

All four launch routes returned to focus with a single request each. Only the deep link met one second. Recents took 5,901 ms, including 5,244 ms before the accessibility event. The sample size is one per route. Physical testing and the Phase 2 latency issue remain open. See [test results and reproduction commands](TEST-RESULTS.md).

## Boundaries

The grid and suitcase use the written design, replacing the source photo's profile and house. The orange indicator stays level with the resting thumb in both states. The blank charcoal dock has no navigation or wheel. The system gesture area has priority over matching the source's chevron height exactly. The font is still provisional. DND, thumb travel, the session panel and dock gestures are static artwork with no actions. No production entry point or new blocking rules were added.
