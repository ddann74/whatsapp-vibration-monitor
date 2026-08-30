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

## 5. Open questions -- BLOCKING, needs driver confirmation before implementation

**Is removing the mention-based suppression entirely the right read of
"include messages to and from unblocked contacts to and from the blocked
contact"?** This PRD's design (§3.1) assumes yes -- that the driver wants
to see any message from an unblocked sender, even one that discusses or
references a blocked contact, and that only messages actually **sent
by** the blocked contact (or posted in a chat named after them) should
still be suppressed. That's the most direct reading grounded in the
code's own documented example, and README currently frames the
mention-suppression as the source of exactly the kind of message this
request wants un-suppressed.

But there's a real alternative reading worth ruling out explicitly rather
than assuming: the driver might want the blocked contact's name to
**stay** unlocatable in some contexts (e.g. if blocking someone is meant
to hide a whole *topic*, not just messages literally sent by that
person) -- in which case removing check 3 entirely would show more than
intended. Nothing in the request or the codebase points toward this
second reading, but it's the kind of judgment call that shouldn't be
guessed silently, especially since it can't be un-shown after the fact
(a suppressed alert never fires at all -- there's no history to review
and reconsider later, unlike a UI change you can just look at and
revert).

**This PRD will not proceed to implementation until this is confirmed.**

## 6. Success criteria (implementation-phase checklist)

- [ ] §5's open question resolved with the driver
- [ ] `messageContainsAnyContact` check removed from the suppression
      chain in `onNotificationPosted`
- [ ] `messageContainsAnyContact` method itself removed, if confirmed
      unused elsewhere
- [ ] Sender-match and group-name-match suppression confirmed unchanged
      by diff review
- [ ] README's "Excluded contacts" section updated to match, including
      removing the now-inaccurate "Mom: hey John" example
- [ ] On-device confirmation of the new suppression behavior --
      **blocked**: no Android emulator/device available in this
      environment
- [ ] User sign-off
