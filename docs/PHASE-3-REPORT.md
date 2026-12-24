# Phase 3 · Design system and dot-matrix clock

## Visual review

Install [app-debug.apk](../app/build/outputs/apk/debug/app-debug.apk). From the idle debug session interface open **Design preview**, choose Dark or Light, then select a sample. Android Back returns to the menu. The fixed sample is Monday 1 May 2023 at 10:42 AM. The live sample uses the local date and time. The native status bar continues to show the device time even on a fixed sample.

| Dark, 393 × 851 dp | Light, 393 × 851 dp |
|---|---|
| ![Dark reference](phase3/full-reference.png) | ![Light reference](phase3/full-light.png) |

| Numerals, hour and minute forms | Platform type samples |
|---|---|
| ![All digits](phase3/full-numerals.png) | ![Type candidates](phase3/full-type.png) |

[01:11 AM](phase3/full-0111.png) · [08:08 AM](phase3/full-0808.png) · [10:42 AM](phase3/full-reference.png) · [11:59 AM](phase3/full-1159.png) · [12:00 PM](phase3/full-noon.png) · [12:00 AM](phase3/full-midnight.png) · [Live](phase3/full-live.png)

## Measured design decisions

Both approved references place the date and clock at the same anchors. The sample deliberately leaves room for future controls. Only the actual Android system bars appear. The phone frame and all other controls are omitted. See [source artwork](references/home.png) and [alternate state](references/dock.png).

- The date begins near 12.8% from the left and 13% from the top. The clock center sits at 38% of viewport height, constrained by the safe area and date height. Artwork uses a 22 by 18 unit box including the label gutter. Its nominal width is 62.3% of the screen, including empty side space. The visible minute digits span roughly 31%.
- The reference 1 and 0 have six rows and a shorter height than the seven-row 4 and 2. Two related numeral sets preserve that difference. A unit is the horizontal dot pitch. The vertical pitch is 1.05 units, the main diameter 0.81 and the orange diameter 0.96. The flag of 1 and shoulders of 0 use fractional positions. The other numerals are interpretations pending approval.
- The background pitch is 21.5 dp in both directions with 0.85 dp circles. Grid origins are independent of time and text. The renderer never animates the separators. Hour and minute changes reuse the same bounds and the meridiem is separate.
- [First pass](phase3/first-reference.png) compared with [refined pass](phase3/full-reference.png). The first flag looked crowded, AM sat low and the tiny grid points sometimes looked cross-shaped. The second pass reduced the diagonal dot by 20%, shifted the first hour cell 0.13 units, raised AM by 0.18 units, narrowed the date glyphs and replaced point strokes with cached circular paths.

## Provisional tokens and typography

The fixed colors are black, #141414 and #F47B20. Provisional dark text is #FAF8F5 with #AAAAA6 secondary text and white grid at 26% opacity. The light canvas is #F6F4EF with #171715 text, #62625E secondary, black edge surfaces and a black grid at 17%. Review grid contrast on physical OLED and LCD displays.

The preview uses Android's local Monospace with a slightly narrowed date at 14 sp and 16 sp line height. It has the most regular character advances of the three platform samples. Condensed Light tests narrower shapes, and Sans Light tests a lighter stroke. The latter two are proportional comparisons. The exact reference face is unknown. No typeface was permanently chosen or redistributed. Platform substitutions may differ across devices. [Android Typeface API](https://developer.android.com/reference/android/graphics/Typeface).

## Verification

On the dedicated Android 17 emulator the fixed and live surfaces, both palettes, the two numeral sets and the platform samples were captured from the installed app. The live capture reads 04:29 AM on Friday 18 December, matching the status bar time. The refined reference shows a more distinct flag on the 1, cleaner dot edges and a suffix aligned with the first minute row. Native bars remain visible.

| Viewport | Screenshot | Finding |
|---|---|---|
| 360 × 800 dp, 320 dpi | [Compact](phase3/compact-reference.png) | Date clears the top inset. No digit or suffix clipping. |
| 393 × 851 dp, 320 dpi | [Standard](phase3/full-reference.png) | Clock center stays near 38% with the area below left open. |
| 412 × 915 dp, 320 dpi | [Large](phase3/large-reference.png) | Same upper placement, larger circular dots. |
| 360 × 800 dp, 480 dpi, 150% font | [Enlarged](phase3/scaled-reference.png) | Larger date and AM fit clear of the digits. |

The clock stays aligned across the narrow 01:11 and rounded 08:08 samples. The midnight and noon images differ in the suffix. Pure black and the specified orange are intentional even though the source photo shows slightly different colors. The reference's exact typeface, grid opacity and optical proportions are not specified. Android's local monospace has a heavier stroke than the reference. Physical panel, alternate cutouts and manufacturer font rendering remain unverified. See [test results](TEST-RESULTS.md) for commands and regression scope.

Approval is pending for the digits, spacing, provisional palette and type direction. No production focus-screen integration or changes to blocking behavior are included.
