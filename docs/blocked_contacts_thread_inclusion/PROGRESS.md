# Progress log -- stop suppressing unblocked senders' messages on mention

## Investigation + open question raised (2026-08-30)

Read `WhatsAppNotificationListener.onNotificationPosted`'s three-check
suppression chain and README's own worked "Mom: hey John" example.
Confirmed the mention-based check (a plain substring search of the
message BODY against excluded names, regardless of sender) was the real
source of the driver's complaint -- an accepted contact's message was
being silently dropped for merely mentioning a blocked name. Wrote
`docs/blocked_contacts_thread_inclusion/PRD.md` with §5 marked BLOCKING,
since removing that check entirely versus some narrower alternative was
a genuine judgment call, not resolvable from the code alone.

## Open question resolved (2026-08-30)

Driver confirmed via a general rule that resolved this cleanly: "if
there are multiple messages I want to see all of them in full even if
they are blocked. I only want to be notified if they are not blocked."
Also revealed, by code search prompted by that same message, that thread
display (`extractThreadMessages`) never filtered by blocked status in
the first place -- only the trigger decision did. So the "notified only
if not blocked" half maps onto §3.1's design (sender/group suppression
stays, mention-suppression goes); the "see all in full" half needed no
code change here at all, just a regression-guard note in
`docs/full_size_photos/PRD.md` (separate PRD, cross-linked).

## Implementation (2026-08-30)

Made the code changes for PRD §6 items 2-6 in one pass (item 1 was the
open question, resolved above):

- `WhatsAppNotificationListener.java`: removed
  `messageContainsAnyContact(messageBody, excludedContacts)` from the
  suppression `||` chain, leaving only `matchesAnyContact(effectiveSender,
  excludedContacts) || matchesAnyContact(groupName, excludedContacts)`.
  The `messageBody` local (only ever used by the removed check) was
  removed along with it, rather than left as dead computation on every
  message. `messageContainsAnyContact` itself deleted -- confirmed via a
  repo-wide search that its one call site was the one just removed, no
  other reference anywhere (including this repo's own docs, which only
  reference it in the PRD/RALPH_PROMPT planning text, not in code).
- Confirmed by diff review: the sender-match and group-name-match checks
  are byte-for-byte unchanged, just no longer joined by a third
  condition. `extractThreadMessages` untouched, confirmed still
  unfiltered by blocked status (already true before this PRD existed).
- `README.md`: rewrote the "Excluded contacts" paragraph. Repurposed
  rather than deleted the "Mom: hey John" example -- it's still a good,
  concrete illustration, now correctly describing the message alerting
  normally (since Mom is accepted) despite mentioning John, instead of
  being wrongly suppressed.

Verified by direct review (not a build -- no Android SDK available in
this sandbox): brace balance confirmed correct, confirmed no remaining
reference to `messageContainsAnyContact` or `messageBody` anywhere in
the file.

**Not done, and can't be from here**: on-device confirmation that a real
"accepted contact mentions a blocked name" message now correctly alerts
-- no Android emulator/device available in this environment, and this
specific scenario also requires an actual incoming WhatsApp notification
to test against. Final user sign-off is the only remaining PRD §6 box.
