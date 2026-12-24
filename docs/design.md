# Design

## Phase 5 visual priority

The approved collapsed and expanded close-ups supersede the earlier lower-left logo and blank dock. Keep the original Phase 4 images for the clock and upper layout. Use a dark-only charcoal perimeter about 2.1% of viewport width with generous concentric corners. The pure black grid stays fixed beneath the edge hardware. Both slider shoulders meet the perimeter tangentially.

At about 80% height a short left notch carries a narrow vertical pill. Its completed area grows upward. Expansion extends to about 48% width. The completed region grows from the right, with dark glyph fragments over orange and warm white elsewhere. Place a separate round ticket control beside it, with the balance inside the orange cutout shape. Keep native Android system bars. No additional branding on Active Home.

Read [Product](product.md) for behavior and [Active Focus UI](active-focus-ui.md) for state changes. The supplied images show Active Focus only.

## Visual language

Use a quiet, matte hardware-console aesthetic. The clock dominates the active screen. Leave the open space around it clear. Use ribbing on draggable thumbs, fine outlines on icons and smooth continuous curves where the canvas meets the edge controls. Avoid gradients, glow, heavy shadows and stacks of cards.

| Element | Dark | Light |
|---|---|---|
| Canvas | Pure black #000000 | Warm off-white |
| Edge, notch and dock | Matte charcoal near #141414 | Black wraparound edge, notch and dock |
| Type | Warm white | Dark on the light canvas |
| Grid | Faint, low-contrast dots | Subtle grey dots |
| Accent | #F47B20 | #F47B20 |

Reserve orange for active controls, progress and small indicators. Pair color with a label, icon or position. Use monospace text for the stacked date and compact readouts. Render clock digits as regularly spaced circles with stable digit positions. Keep the background grid visibly quieter than the clock.

## Layout and interaction

Use the app viewport in portrait with real Android system bars. Omit the reference phone frame, camera island and simulated status icons. Keep the dock chevron clear of system navigation. Check compact and tall displays, cutouts and enlarged text. Give small visual controls generous touch areas and descriptive accessibility labels. Expose the clock as a single time value and sliders as adjustable controls.

## Quick Block

The large readout represents the selected duration. Visually distinguish the selected preset among large tiles. Keep the readout, presets and separate **Slide to start** control above the shallow dock. The dock contains only the horizontal tactile wheel. Drag right to increase and left to decrease, updating the readout continuously. Wheel movement cannot commit a session. Omit DND here.

## Other surfaces

Keep Allowed Apps focused on the active selection. Use a compact horizontal deck for Widgets. Ambient sound and upcoming events are examples. Keep widgets off the main clock surface. The two references do not define the schedule editor, ticket management or Quick Block geometry.

