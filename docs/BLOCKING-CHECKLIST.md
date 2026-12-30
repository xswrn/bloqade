# Android blocking checklist

These are acceptance tests. No pass is implied. Record device, Android version, route, timing and outcome. Keep personal data and screen contents out of diagnostics.

## Protection

- [ ] Explain each permission before requesting it. Verify service connection independently of the Settings toggle.
- [ ] Report Ready, Degraded or Off accurately. Label timer-only operation explicitly. Test service disconnect, revocation and reconnect.
- [ ] Check current foreground app, session validity and saved allowed apps before each redirect. Ignore keyboards, transient dialogs and unknown focus. Verify success before any bounded retry. Stop on focus change, release or expiry.
- [ ] Test allowed and blocked launches from Home, Recents, notifications and deep links. Include split screen and picture-in-picture where supported. Check for redirect loops.
- [ ] Verify access to calling, essential system screens, the focus app and normal disable and removal controls. Test emergency dialer access without placing a call.
- [ ] Test notification access independently. Missing notification access must leave app blocking intact. Check sounds and banners as well as notification removal.

## Session integrity

- [ ] Persist timing and app selection before enforcement. Test process death, sleep, Battery Saver, reboot and forward/backward clock changes. Never restart a full duration on recovery. Document gaps after force-stop.
- [ ] Test expiry while asleep and during a pending redirect. Clear pending actions and session UI. No subsequent redirect is allowed.
- [ ] Test empty selection, edits during a block, new installs and uninstalls. Preserve the starting selection through recovery.
- [ ] Verify first-use credit exactly once. Test zero-ticket starts, viewing balance, cancellation, double confirmation, process death during redemption and redemption racing expiry. A successful early end spends exactly one. All other paths spend zero.
- [ ] Confirm an ended scheduled occurrence stays ended after reopening. Test late wake, reboot and clock changes. Skip expired windows.
- [ ] Check Quick Block wheel movement never starts a session. Check both active screen states against [the UI spec](active-focus-ui.md).

## Suggested release evidence

On each supported phone, repeat each supported launch route 20 times. Target 20/20 redirects within one second, zero false redirects and zero redirects after release. Repeat 20 ticket releases with zero balance discrepancies. Record failures separately from untested cases.

## Product-specific cases

- [ ] Verify all seven presets and 1, 180, 181 and 720 minute boundaries. Reject 721. Test cancelled extension, confirmed extension, restart and a next schedule that limits the extension.
- [ ] Reject a fourth suitcase, ninth selected app and fourth schedule. Delete a linked suitcase during a block. Verify current access persists and the next run allows essentials only.
- [ ] Test a Sunday overnight weekly schedule against a Monday weekly start. Reject overlapping Quick Blocks and schedules. Verify a locked routine cannot be disabled or changed through its linked suitcase. Enable during the lock window and verify the next eligible start.
- [ ] Restore the same account on another device before and after spending. Verify no duplicate grant. Test simultaneous redemption, partial cuts, hint animation and expiry during a cut.
- [ ] Verify DND restoration on both exit paths and preservation of independent user changes. Deny calendar access and test ambient sound and blocking separately.
- [ ] Verify Home keeps the installed launcher. Check slider destinations, blank dock dismissal by both gestures and stable clock position.

## Evidence carried forward

The prior rebuild notes report APK signature verification and 22 Java mechanics checks. Emulator runs timed out waiting for Clock blocking and a permission prompt. Blocking, expiry and early release were not fully verified on that build. No physical-phone results were supplied. This pack contains specifications only.

