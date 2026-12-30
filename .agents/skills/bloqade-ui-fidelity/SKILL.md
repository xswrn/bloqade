---
name: bloqade-ui-fidelity
description: Compare bloqade Android renders with approved mockups, audit gestures, accessibility and visual regressions.
---

Work from the com.bloqade.app root. Consult HANDOVER.md and relevant docs, then verify actual source with rg. Prefer current user decisions over stale notes.

Use latest user-approved references before historical docs/phase* captures. Match theme, time, progress, density and insets. When requested capture 360×800, 393×851 and 412×915 dp plus 150% text. Compare content bounds after excluding system bars, record offsets in dp and separate expected dynamic regions.

Check fixed Active Focus clock/date during dock motion, edge notches only during blocks, Quick Block wheel, ticket perforations and widget previews. Analytics uses solid time, plain black, three knob positions, stable stats, connected rolling streak and Used tickets. Check touch targets, TalkBack alternatives and reduced motion. Report reference and capture paths with ranked differences.

For review, cite file and line, impact and reproduction conditions. Distinguish observed behavior from unverified risks. When fixes are requested, make targeted changes and report remaining gaps.
