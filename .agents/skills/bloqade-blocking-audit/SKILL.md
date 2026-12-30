---
name: bloqade-blocking-audit
description: Audit bloqade blocked launches, accessibility service recovery, redirect latency and essential app exceptions.
---

Work from the com.bloqade.app root. Consult HANDOVER.md and relevant docs, then verify actual source with rg. Prefer current user decisions over stale notes.

Trace FocusService, BlockingPolicy and ProtectionMonitor from foreground event to visible SessionHome. Check launcher, Recents, notifications and deep links separately. Verify immutable allowlist, dialer, system controls, Home, permission loss, bounded retries and expiry while a redirect is pending. Preserve access to accessibility settings and avoid reading screen content.

Use the separate probe harness per docs/PHASE-2-TESTING.md for requested journeys. Separate input-to-event latency from event-to-visible-frame time using a monotonic clock. Report median, worst, under-one-second count, misses and duplicates per route. Separate emulator and device evidence.

For review, cite file and line, impact and reproduction conditions. Distinguish observed behavior from unverified risks. When fixes are requested, make targeted changes and report remaining gaps.
