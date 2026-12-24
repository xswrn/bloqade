# Active Focus UI

Both Quick Block and scheduled sessions use one active screen. See [Design](design.md) for shared styling and [Product](product.md) for session rules.

| [Home reference](references/home.png) | [Open dock reference](references/dock.png) |
|---|---|
| ![Focus Home with closed dock](references/home.png) | ![Focus Home with open dock](references/dock.png) |

## Fixed layer

- Top left shows weekday, day number and month on separate lines in uppercase monospace.
- Top right holds an independent DND capsule with moon, visible state and ribbed thumb. Orange means on, muted grey means off. Reflect actual state. Never show a successful change if access is missing.
- Stack current hours above minutes with two orange dots between rows. Place AM/PM beside the lower row. Omit seconds. Keep the clock anchored through dock and panel transitions.

## Home controls

Integrate a curved charcoal notch into the right edge. A ribbed orange thumb rests at center for Home. Slide up toward the 2×2 grid for Widgets or down toward the suitcase for Allowed Apps. Use these icons in place of the photo’s profile and house. Keep a small orange dot outside the notch. Allowed Apps opens the session selection. Widgets browses horizontally through ambient sound and upcoming calendar events.

## Phase 5 interaction rules

[Current collapsed reference](references/phase5/active-home-collapsed.png) · [Current expanded reference](references/phase5/active-home-expanded.png)

The two older images above document Phase 4. The latest timer close-ups and Phase 5 instructions replace the mark, panel and blank dock rules. Drag only the orange grip to move the deck vertically. The upper stop shows a horizontally browsable sample deck. The lower stop launches only apps in the current session snapshot. The moon grip is manual. Drag down to request priority DND and up to release bloqade's contribution. Other modes can keep DND on.

| Input | Result |
|---|---|
| Tap the left notch | Expand the same edge to show HH:MM and LEFT. Round minutes upward. |
| Tap outside or Back | Retract the timer and separate ticket control. |
| Tap the ticket | Preview only. No redemption or extension. |
| Swipe the chevron up | Collapse the timer, raise its notch, retract the right slider and expose six sample tools. |
| Scroll tools horizontally | Browse within the dock. |
| Swipe down, tap outside or Back | Close the dock. |

The vertical pill and horizontal surface show the same completed fraction. The readout never changes expiry. The clock, date, grid and DND stay fixed through timer and dock transitions. Ambient, calculator, notes, calendar, flashlight and stopwatch are utility previews only. The blank dock in earlier product notes and mechanics describes the previous phase.

The following ticket cut is future scope.

## Ticket cut

1. Tap the ticket count to inspect a ticket. Show the cost and consequence before the gesture. Suggested copy is “Cut 1 ticket to end this block.”
2. Animate a short downward cue along the ticket edge. The hint cannot redeem a ticket.
3. Track the downward swipe from the edge. Reveal the cut in step with the finger. A partial swipe, cancellation or interrupted preview spends nothing.
4. Only a full cut to the bottom requests redemption. Ignore repeated input while the result is pending. Show a successful release only after the session and ticket operation succeeds.
5. At zero, show the balance and end time with no actionable cut. If the session expires during the gesture, close the view without charging.

The exact artwork, cut edge and motion timing have no supplied reference. Ask before fixing those details.

