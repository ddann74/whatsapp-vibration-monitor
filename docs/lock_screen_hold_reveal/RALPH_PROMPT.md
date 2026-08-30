# Ralph loop -- hide lock-screen buttons until a hold reveals them

Run this prompt repeatedly (one iteration per invocation) until every box
in `docs/lock_screen_hold_reveal/PRD.md` §6 is checked.

---

You are implementing `docs/lock_screen_hold_reveal/PRD.md` for the
`whatsapp-vibration-monitor` repo, one checklist item at a time.

Each iteration:

1. Read `docs/lock_screen_hold_reveal/PRD.md` §6 (Success criteria) and
   `docs/lock_screen_hold_reveal/PROGRESS.md` (create it if it doesn't
   exist yet).
2. Pick the FIRST unchecked box in §6, top to bottom -- do not skip ahead,
   do not batch multiple boxes in one iteration.
3. Implement exactly that item, scoped to
   `LockScreenAlertActivity.java` and `activity_lock_screen_alert.xml`
   only:
   - Button-row container hidden by default
   - Reveal-hold gesture on the alert root view
   - Reveal-then-confirm gesture handoff (no accidental chain)
   - Reply-absent case still works
4. §5's open questions must be resolved with the user BEFORE
   implementing anything that depends on the answer (the auto-hide
   timeout question affects §3.4/§6 directly) -- don't guess a default
   and implement past it.
5. Match the existing codebase's own voice: comments explain WHY, not
   what -- the file already reasons about pocket-press risk explicitly
   (see `bindContent`'s comment above `ackButton.setOnTouchListener`);
   extend that same reasoning for the reveal gesture rather than
   introducing a different comment style.
6. Check the box in PRD.md §6, ONLY after the change is made.
7. Append one entry to `docs/lock_screen_hold_reveal/PROGRESS.md`: what
   was done, what file(s) changed.
8. Stop. Do not continue to the next box in the same iteration.

Guardrails:
- This task is scoped to `LockScreenAlertActivity.java` and
  `activity_lock_screen_alert.xml` only. Do not touch the message-thread
  rendering, photo handling, or Run/Downtime status rows in the same
  activity -- unrelated, out of scope per PRD §2.
- Do not touch `WhatsAppNotificationListener.java` or any exclusion/
  blocking logic -- unrelated to this PRD.
- No physical device is available. Never claim the reveal/confirm
  gesture handoff was confirmed to work correctly on a real touchscreen
  -- only claim what was actually verified (code inspection).
- If an iteration finds the PRD itself needs a change, stop and say so
  instead of improvising past it.
- The final box (user sign-off) is never yours to check.
