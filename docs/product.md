# Android focus app

Start here. This document defines product behavior. [Design](design.md) covers visual rules, [Active Focus UI](active-focus-ui.md) defines screen states, [mechanics.json](mechanics.json) mirrors the rules for implementation and [the checklist](BLOCKING-CHECKLIST.md) defines verification. If the files disagree, ask before implementing the disputed behavior.

## What a block does

Quick Block starts now. A schedule starts later. Both use one active session and the same focus screen. Show it on start and redirect blocked launches there. Keep the existing Android launcher. Going Home or leaving the screen does not end the session. Never claim an unbreakable system lock. Leave Android permission controls, normal removal, calling, essential system surfaces, the launcher and this app accessible.

## Quick Block

Open Quick Block when idle and Active Focus during a block. Default to 30 minutes. Offer 30 MIN, 1 HR and 3 HRS. Custom preserves the duration and opens the horizontal wheel. Drag right to increase and left to decrease across 1–720 whole minutes. Back or an outside tap dismisses the wheel. Back and outside dismissal retain the Custom highlight. Tapping Custom again while the wheel is open deselects it and restores navigation without changing the duration. Choose essentials only or up to nine allowed apps.

Slide to start requires a complete release. Provide equivalent accessible confirmation. Require connected, ready protection and check for another session before committing. Standard duration is 1–180 minutes. At 181–720 minutes review duration, expected finish, suitcase and the early-exit ticket requirement before confirming. Cancellation retains the duration. Zero tickets permits starting. In Phase 7C only a complete horizontal ticket tear can redeem a ticket. Persist the immutable allowed-app snapshot before enforcing the session. Reject starts during a scheduled block and durations that would overlap an upcoming schedule once scheduling exists. Recheck at commitment.

## Schedules

Save three weekly routines. All start disabled, including previously saved previews. Each has a name, local start time, duration from 1 to 1439 minutes, optional suitcase, enabled state and weekly start days. Overnight runs belong to their starting day. Reject overlaps between enabled routines or with Quick Block, including across midnight and week boundaries. Adjacent blocks are allowed. Never run two sessions at once.

Lock before start can be off or set to 2, 4 or 8 hours. Freeze routine edits, disabling and linked suitcase changes at the cutoff. Blocking starts at the scheduled time. Enabling at or after the cutoff skips that occurrence. When clocks change, advance nonexistent times by the gap and use the first occurrence of repeated times. Retry when protection reconnects within the window.

Edits and disabling affect future occurrences only. Future starts follow local time. Recalculate after reboot, update, clock or time zone changes. Reconcile on app open as well as scheduled wake. If late, start only for the remaining window. Skip expired or already released occurrences. Keep the current session independent of later schedule edits.

## Suitcases

Quick Block offers only the three saved suitcases and None. Tapping a choice applies it immediately. An empty suitcase remains selected until changed. Edit apps only in Suitcases + Tickets. Choose a numbered folder to use it for Quick Block. Slot 01 retains the original selection. Tap the name to rename or reset the slot, + to add a phone app and an occupied position to remove it. Save up to three named sets of nine selected apps each. Snapshot the selected package IDs at start. Empty or absent means essentials only. New installations outside that snapshot stay blocked. Editing or deleting a suitcase cannot change an active block. Deletion clears its future schedule references. Those schedules remain enabled if previously enabled and run with essentials only.

## Timing and extension

Persist session identity, source occurrence, start, duration, effective deadline, elapsed-time and boot anchors and allowed apps before enforcement. Use elapsed time within a boot, including sleep. The original Android notes use a 5-second drift threshold to reconcile the stored wall deadline. Never let wall-clock changes alter live remaining time. Across reboot, bound recovery by the saved effective duration and deadline. Never restart an expired session.

Show remaining seconds rounded to nearest, with a minimum of one until actual expiry. Check expiry before every redirect and release. Display rounding never controls enforcement.

Tap the expanded countdown to choose extra minutes. Confirm before applying. Limit the new end to the earlier of 12 hours from session start and the next scheduled start. Recheck at confirmation. Never shorten a running session. Persist the new deadline and recovery bounds together. Extension costs no ticket.

## Tickets and completion

Phase 7C uses local storage until accounts exist. Allocate 999 development tickets just once in debug, including upgrades from the placeholder. Release uses an independent single starter ticket. Both display FREE. Never refill on launch or update. Store exact paid amounts and currency when purchases become available. Show permanent receipts newest first under Analytics → Used Tickets, without totals or deletion.

Future account policy. Grant one non-expiring starter ticket once per new account. Restore balance by account, including a spent balance of zero. No purchase interface, billing or automatic replenishment in this build.

With zero tickets there is no in-app early exit. With a ticket, only a completed [horizontal tear from either edge](TICKET-EXPERIENCE.md) can end a session early. No free exit or grace period. Recheck the same active session, deadline and balance at completion. Treat debit and release as one recoverable operation keyed by session. Prevent duplicate spending across retries and devices. Natural expiry always costs zero.

On release or expiry, stop redirects, clear pending retries and session alarms, dismiss the active surface and restore eligible DND changes. Preserve future schedules. Record the finished occurrence so reconciliation cannot restart it.

## Settings and focus goals

Use a device-local profile with an editable name, geometric avatars and a photo picker. Haptics and feedback sounds have independent switches. The daily goal is 0–12 hours in five-minute steps. Default to two hours. Zero disables the goal. Count elapsed Quick Block and Routine time, including time before a ticket release, split at local midnight. Opt-in reminders default to 8 PM local time and only fire below goal.

## DND, notifications and widgets

DND is manual by default. Optionally request priority interruptions at each block start. Remember the prior state before changing it. Restore it on either exit path only if the app changed it and the user has not independently changed it since. Maintain a separate global notification allowlist in Settings during blocks, independent of suitcases. Report missing notification access separately. Verify actual alert behavior before promising silence.

Show only user-added Android widgets in a vertical list. One side drag moves one stop. Switch destinations instantly. Display allowed apps in three columns. DND uses a fixed pill with a grey moon below when off and an orange moon above when on. Keep app blocking independent of optional access.

## Decisions still requiring owner input

Ask before selecting an account provider, sign-in timing, offline redemption policy or cross-device conflict handling. Ask before changing the handling of conflicts introduced by travel. Add phone widgets through idle Settings only. Settings → Widgets controls dock visibility and order. Ambient sound uses generated noise, Next events reads the local calendar with permission, and Quick toggles opens Android controls. Group installed Android widgets by app. Keep up to four in Active Focus, with replacement after successful configuration only. Debug offers confirmed simulated packs of 1, 3 and 10 test tickets at illustrative prices of ₹99, ₹249 and ₹699. No payment occurs. The persistent development wallet remains separate from production.
