# Ralph loop -- stop suppressing unblocked senders' messages on mention

Run this prompt repeatedly (one iteration per invocation) until every box
in `docs/blocked_contacts_thread_inclusion/PRD.md` §6 is checked.

**Do not start on box 2 onward until §5's open question has been
answered by the driver.** The PRD's own status line says the same thing.
If you're picking this up and §5 is still unresolved, your only job this
iteration is to surface that question, not to guess and proceed.

---

You are implementing `docs/blocked_contacts_thread_inclusion/PRD.md` for
the `whatsapp-vibration-monitor` repo, one checklist item at a time.

Each iteration:

1. Read `docs/blocked_contacts_thread_inclusion/PRD.md` §6 (Success
   criteria) and `docs/blocked_contacts_thread_inclusion/PROGRESS.md`
   (create it if it doesn't exist yet).
2. Pick the FIRST unchecked box in §6, top to bottom -- do not skip
   ahead, do not batch multiple boxes in one iteration.
3. Implement exactly that item, scoped to
   `WhatsAppNotificationListener.java` and `README.md` only:
   - Remove the message-body substring suppression check
   - Remove the now-unused `messageContainsAnyContact` method (confirm
     unused first, repo-wide)
   - README correction
4. Match the existing codebase's own voice: comments explain WHY, not
   what -- name the specific behavior change (mention-based suppression
   removed per driver request, sender/group-name suppression unchanged),
   the way this file's existing comments already document intent.
5. Check the box in PRD.md §6, ONLY after the change is made.
6. Append one entry to `docs/blocked_contacts_thread_inclusion/PROGRESS.md`:
   what was done, what file(s) changed.
7. Stop. Do not continue to the next box in the same iteration.

Guardrails:
- This task is scoped to `WhatsAppNotificationListener.java`'s
  suppression logic and `README.md`'s "Excluded contacts" section only.
  Do not touch target-contact/target-group matching, the Pick/Recent
  dropdown flow, or anything in `LockScreenAlertActivity.java` -- all
  unrelated, out of scope per PRD §2.
- Do not silently pick an answer to §5's open question. If it's still
  unresolved, stop and ask -- don't implement §3.1 based on a guess.
- No physical device is available. Never claim the new suppression
  behavior was confirmed against a real incoming WhatsApp notification --
  only claim what was actually verified (code inspection).
- If an iteration finds the PRD itself needs a change, stop and say so
  instead of improvising past it.
- The final box (user sign-off) is never yours to check.
