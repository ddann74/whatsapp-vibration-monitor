# Ralph loop -- show messages and photos in full, not thumbnails

Run this prompt repeatedly (one iteration per invocation) until every box
in `docs/full_size_photos/PRD.md` §6 is checked.

---

You are implementing `docs/full_size_photos/PRD.md` for the
`whatsapp-vibration-monitor` repo, one checklist item at a time.

Each iteration:

1. Read `docs/full_size_photos/PRD.md` §6 (Success criteria) and
   `docs/full_size_photos/PROGRESS.md` (create it if it doesn't exist
   yet).
2. Pick the FIRST unchecked box in §6, top to bottom -- do not skip
   ahead, do not batch multiple boxes in one iteration.
3. Implement exactly that item, scoped to
   `LockScreenAlertActivity.java` and `item_lock_alert_message.xml`
   only:
   - Raise `MAX_PHOTO_DECODE_DIMENSION_PX`
   - Layout height/scaleType change on `msgItemPhoto`
   - Crash-safety and auto-scroll review (code changes only if actually
     needed, not speculative)
4. Match the existing codebase's own voice: comments explain WHY, not
   what -- reference the specific real constraint being relaxed (the
   720px cap existed for a fixed 92dp crop that no longer exists), the
   way the code's own existing comments already do.
5. Check the box in PRD.md §6, ONLY after the change is made.
6. Append one entry to `docs/full_size_photos/PROGRESS.md`: what was
   done, what file(s) changed.
7. Stop. Do not continue to the next box in the same iteration.

Guardrails:
- This task is scoped to `LockScreenAlertActivity.java`'s photo-decoding
  path and `item_lock_alert_message.xml` only. Do not touch
  `WhatsAppNotificationListener.copyPhotoToCache` (already
  full-resolution, out of scope per PRD §2) or the message-text
  rendering (already correct, out of scope).
- Do not touch the lock-screen button reveal/hide behavior or the
  blocked-contacts exclusion logic -- separate PRDs, unrelated.
- No physical device is available. Never claim photo rendering or
  auto-scroll behavior was confirmed correct on a real screen -- only
  claim what was actually verified (code inspection).
- If an iteration finds the PRD itself needs a change, stop and say so
  instead of improvising past it.
- The final box (user sign-off) is never yours to check.
