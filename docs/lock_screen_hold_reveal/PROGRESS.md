# Progress log -- hide lock-screen buttons until a hold reveals them

## Investigation + open questions resolved (2026-08-30)

Read `LockScreenAlertActivity.java` and `activity_lock_screen_alert.xml`.
Confirmed Acknowledge and Reply already exist with a 900ms hold-to-confirm
each -- the actual gap was that both are visible immediately, with no
hidden-until-revealed state. Wrote `docs/lock_screen_hold_reveal/PRD.md`
scoped to that gap only.

Two open questions raised, both resolved by the driver:
- Auto-hide after reveal, or stays revealed? -> stays revealed, no
  timeout ("give me the option to acknowledge and reply without auto
  hiding").
- Reveal-hold visual feedback? -> left as the PRD's own stated default
  (none) -- not re-raised by the driver, not blocking.

## Implementation (2026-08-30)

Made the code changes for PRD §6 items 1-5 in one pass:

- `activity_lock_screen_alert.xml`: gave the existing button-row
  `LinearLayout` (already wrapping both Reply and Acknowledge) an id,
  `lockAlertButtonRow`, defaulted to `android:visibility="gone"`.
- `LockScreenAlertActivity.java`: added a `dispatchTouchEvent` override
  that tracks a 900ms hold (reusing `ACKNOWLEDGE_HOLD_MILLIS`, no new
  duration constant) anywhere on the alert screen, cancelled on real
  finger movement (`ViewConfiguration`'s touch slop) so an in-progress
  scroll-drag on the message thread doesn't also silently reveal the
  buttons. Every path through the override ends with
  `super.dispatchTouchEvent(ev)` -- the event is never consumed, so the
  scroll view's own drag-to-pause and (once revealed) each button's own
  confirm-hold both keep working completely unaffected. Gesture handoff
  (§3.3) turned out to need no extra logic: since `lockAlertButtonRow` is
  `GONE` at the moment a reveal-hold's `ACTION_DOWN` lands, Android never
  delivers that touch stream to it even once it becomes visible
  mid-gesture -- the existing platform behavior already prevents the
  reveal-hold from chaining into a confirm-hold on the same finger-down.
  `bindContent()` re-hides the row and cancels any pending reveal at the
  top, so a second alert arriving via `onNewIntent` on a reused Activity
  instance starts hidden again, not still revealed from a prior alert.
- Cached `buttonRow` as a field (set once in `onCreate` after
  `setContentView`) rather than calling `findViewById` inside
  `dispatchTouchEvent` itself -- that method fires on every `ACTION_MOVE`
  during a drag, so re-resolving the view on every touch event would
  have been a real, avoidable inefficiency, not just a style nit.

Verified by direct review (not a build -- no Android SDK available in
this sandbox): brace balance, XML validity, and confirmed every touch
path returns `super.dispatchTouchEvent(ev)` (no accidental early
`return true`/`false` that would swallow an event).

**Not done, and can't be from here**: on-device confirmation of the
actual reveal -> confirm gesture sequence on a real touchscreen -- no
Android emulator/device available in this environment. Final user
sign-off is the only remaining PRD §6 box.
