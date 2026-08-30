# PRD: Don't suppress an unblocked contact's message just because it mentions a blocked contact

Status: DRAFT -- awaiting sign-off before implementation begins. This
PRD's core design decision (§3) is a genuine judgment call, not something
code inspection alone can resolve -- see §5.
Scope: this one feature only. Not a general codebase pass.

## 0. What this is / isn't

This is a targeted change to one of three independent suppression checks
in `WhatsAppNotificationListener`'s exclusion logic. It is **not** a
change to the "excluded sender" or "excluded group/chat name" checks --
both stay exactly as they are. Only the third check (a plain substring
match of an excluded contact's name against the message *body*) is in
scope.

Driver-reported: "Specify blocked contacts to include messages to and
from unblocked contacts to and from the blocked contact."

## 1. Why (root-cause investigation, code-verified)

Read `WhatsAppNotificationListener.onNotificationPosted`'s matching logic
(L92-124) and `messageContainsAnyContact` (L249-265) in full, plus
README's own "Excluded contacts" section (which documents this exact
behavior as intentional, with a worked example).

Today, a message is suppressed (never triggers an alert) if **any** of
three independent checks match an excluded-contacts entry:

1. `effectiveSender` (the actual sender -- direct-chat title, or the
   "Name: " prefix WhatsApp adds inside a group) matches an excluded
   name.
2. `groupName` (the chat/group's own title) matches an excluded name.
3. `messageContainsAnyContact(messageBody, excludedContacts)` -- a
   **plain case-insensitive substring search of the message TEXT
   itself** for any excluded name, regardless of who actually sent it.

README's own worked example for check 3: `"Mom: hey John, check this
out"` is suppressed if `John` is excluded, **even though Mom -- the
actual sender -- is an accepted contact**, because her message merely
mentions John by name. This is precisely the behavior the driver's
request describes wanting changed: a message genuinely sent **by** an
unblocked contact is currently discarded, not because of who sent it,
but because of what it happens to say.

Checks 1 and 2 are a different, more direct kind of blocking (the
message actually came from the blocked person, or is in a chat named
after them) and are not implicated by the driver's wording -- "to and
from unblocked contacts" describes the sender, which checks 1/2 already
handle correctly today (an unblocked sender's message isn't suppressed
by checks 1/2 at all).

## 2. Definition of "functional" for this task

- [ ] A message actually **sent by** an excluded/blocked contact is
      still suppressed -- unchanged, this is the core point of the
      feature and must not regress.
- [ ] A message in a chat whose **group/chat name itself** matches an
      excluded entry is still suppressed -- unchanged, separate from
      per-contact blocking.
- [ ] A message sent by an **unblocked** contact is no longer suppressed
      merely because its text happens to mention a blocked contact's
      name -- this is the actual behavior change requested.
- [ ] The Log tab / diagnostic logging (if any exists for suppression
      decisions) reflects the new behavior honestly -- no stale log text
      claiming a message was excluded "for mentioning X" once that check
      no longer runs.
- [ ] README's "Excluded contacts" section (including its own worked
      "Mom: hey John" example) is updated to match the new behavior,
      since it currently documents the exact thing being removed as a
      permanent design decision.

Non-goals (explicitly out of scope for this task):
- Any change to how excluded contacts are added/removed (Pick/Recent
  dropdown flow) -- unrelated UI, not touched.
- Any change to target-contact or target-group matching -- separate
  logic, not touched.
- Introducing a NEW, different mention-suppression rule (e.g. "only
  suppress a mention if it's the first word") -- not requested; the
  request is to stop suppressing on mention, not to refine when it
  triggers.

## 3. Design

### 3.1 Remove the message-body substring check from suppression

In `onNotificationPosted`, remove
`messageContainsAnyContact(messageBody, excludedContacts)` from the `||`
chain at L99-100, leaving only the sender-match and group-name-match
checks. Delete `messageContainsAnyContact` itself if nothing else in the
codebase calls it (confirm via a repo-wide search before deleting, not
assumed).

### 3.2 README correction

Rewrite the "Excluded contacts" paragraph to remove the "this also
covers a message that mentions an excluded name" sentence and its "Mom:
hey John" example, replacing it with a plain statement that exclusion is
based on who sent the message or which chat it's in, not what the
message says -- matching the new, narrower behavior honestly rather than
leaving stale documentation.

## 4. Testing / verification approach

No JVM/instrumented test source set in this repo. Verification is by
code inspection. On-device confirmation that a real "Mom: hey John"
-style message now correctly triggers an alert (with John excluded, Mom
not) is **flagged as unverifiable in this environment** -- no Android
device/emulator available, and this specific scenario also requires
receiving an actual WhatsApp notification, not just running the app.

## 5. Open questions -- RESOLVED (2026-08-30)

**Was removing the mention-based suppression entirely the right read of
"include messages to and from unblocked contacts to and from the blocked
contact"?** Confirmed by the driver, stated as a general rule that
resolves this cleanly: "if there are multiple messages I want to see all
of them in full even if they are blocked. I only want to be notified if
they are not blocked."

This confirms the §3.1 design as originally proposed, and also confirms
something this PRD hadn't needed to change at all: **thread display
(`extractThreadMessages`) never filtered by blocked status in the first
place** -- confirmed by code search, `excludedContacts` is referenced
exactly once in `WhatsAppNotificationListener.java`, at the trigger
-decision point (L94-100); nothing inside `extractThreadMessages` reads
it. So "see all of them in full even if they are blocked" already holds
for the displayed thread today -- WhatsApp's own attached history is
shown unfiltered by sender. The driver's rule maps directly onto the
two halves of this codebase's existing architecture:

- **"Notified only if not blocked"** = the trigger-decision checks in
  `onNotificationPosted` (sender-match, group-name-match). These stay.
  Only the third, mention-based check is removed (§3.1) -- it was
  suppressing the *trigger* based on message *content*, not sender,
  which is the one part of "notified only if blocked" that was actually
  wrong today.
- **"See all of them in full even if blocked"** = the thread-display
  path, `extractThreadMessages`. Already correct, unfiltered, confirmed
  by code search -- no code change needed here, only this explicit
  confirmation that it must **stay** unfiltered (added to §6 as a
  regression guard, not a new feature).

One edge case worth stating explicitly, not assumed: if the message that
actually *arrives* (the one that would trigger the alert) is itself sent
BY a blocked contact, no alert fires at all (sender-match still
suppresses it, per "notified only if not blocked") -- even if the same
conversation's thread contains earlier messages from an unblocked
sender. This matches "notified only if they are not blocked" read as
being about the actual sender of the triggering message, not about
whether *anyone* unblocked has ever posted in that conversation.

## 6. Success criteria (implementation-phase checklist)

- [x] §5's open question resolved with the driver
- [x] `messageContainsAnyContact` check removed from the suppression
      chain in `onNotificationPosted`
- [x] `messageContainsAnyContact` method itself removed -- confirmed
      unused elsewhere (repo-wide search, single call site)
- [x] Sender-match and group-name-match suppression confirmed unchanged
      by diff review
- [x] `extractThreadMessages` confirmed to remain unfiltered by blocked
      status (regression guard, not a new change -- already correct)
- [x] README's "Excluded contacts" section updated to match -- the "Mom:
      hey John" example is REPURPOSED rather than deleted (now
      demonstrates the message correctly alerting despite the mention,
      instead of being suppressed), since it's still a concrete,
      illustrative case worth keeping once accurate
- [ ] On-device confirmation of the new suppression behavior --
      **blocked**: no Android emulator/device available in this
      environment
- [ ] User sign-off
