---
name: bloqade-release-audit
description: Review bloqade release readiness, production safeguards, debug features, Play policy and regression evidence.
---

Work from the com.bloqade.app root. Consult HANDOVER.md and relevant docs, then verify actual source with rg. Prefer current user decisions over stale notes.

Inspect app build variants, merged release manifest, R8 rules, Room migrations, signing configuration without revealing secrets, exported components and permissions. Verify debug previews, probe tooling, sample analytics and 999 test grants cannot ship. Check production starter and account restore do not replenish spent tickets.

Review accessibility disclosures, DND access, calendar and widget consent against current official guidance. Collect available release build, lint, tests, upgrade, reboot, real-device redirect and frame timing evidence. Separate confirmed blockers, pending verification and accepted limitations. Give a release recommendation with evidence. Do not publish or change signing credentials as part of an audit.

For review, cite file and line, impact and reproduction conditions. Distinguish observed behavior from unverified risks. When fixes are requested, make targeted changes and report remaining gaps.
