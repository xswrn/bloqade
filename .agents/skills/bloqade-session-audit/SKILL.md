---
name: bloqade-session-audit
description: Audit bloqade session timing, routine conflicts, Room recovery, DND cleanup and streak calculations.
---

Work from the com.bloqade.app root. Consult HANDOVER.md and relevant docs, then verify actual source with rg. Prefer current user decisions over stale notes.

Locate both SessionEngine definitions and trace Room state through RoutineScheduler, Weekly, SessionDnd, Analytics and Streaks. Verify elapsed deadlines through sleep, wall-clock changes, reboot, duplicate wakeups and expired starts. Check 1–720 minutes, confirmation over 180, confirmed extension bounded by next schedule, overnight conflicts, maximum three schedules, immutable active suitcase snapshot and essentials fallback.

Check one final outcome, cancelled retries, DND restoration only if still app-controlled. Split actual focus across local midnights without duplicating session identity. Count ticket-ended minutes in focus totals only, never toward a streak. Sum naturally completed minutes to 15 per local day. Preserve yesterday’s streak through today until midnight. Flag unresolved DST behavior.

For review, cite file and line, impact and reproduction conditions. Distinguish observed behavior from unverified risks. When fixes are requested, make targeted changes and report remaining gaps.
