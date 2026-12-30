---
name: bloqade-ticket-audit
description: Audit bloqade ticket tearing, early release, debit consistency and used-ticket history.
---

Work from the com.bloqade.app root. Consult HANDOVER.md and relevant docs, then verify actual source with rg. Prefer current user decisions over stale notes.

Trace TearStroke through TicketScreen, TicketLedger, SessionDatabase and UsedTickets. Compare docs/TICKET-EXPERIENCE.md with current behavior. Cover both tear directions, interrupted drag, cancellation, rotation, repeated completion, zero balance and expiry racing the final tear. Never spend real tickets during checks.

Require an active matching unexpired session and positive balance at commit. Check atomic or recoverable single debit, single release and one archived stub keyed by session across process death. Check Free versus historical paid price, redemption time, torn upper half and USED stamp. Separate temporary 999 testing grants from the one-time production starter.

For review, cite file and line, impact and reproduction conditions. Distinguish observed behavior from unverified risks. When fixes are requested, make targeted changes and report remaining gaps.
