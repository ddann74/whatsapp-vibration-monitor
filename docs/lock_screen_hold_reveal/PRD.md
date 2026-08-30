# PRD: Hide the lock-screen buttons until a hold reveals them

Status: DRAFT -- awaiting sign-off before implementation begins.
Scope: this one feature only. Not a general codebase pass.

## 0. What this is / isn't

This is a UI-behavior change to `LockScreenAlertActivity`'s existing
Acknowledge / Hold to Reply buttons. It is **not** a change to the
hold-to-confirm mechanism those buttons already use (900ms sustained
hold, `ACKNOWLEDGE_HOLD_MILLIS`) -- that stays exactly as-is. What
changes is whether the buttons are visible *at all* before that hold
happens.

Driver-reported: "I want to see the message appear in the lock screen
with an acknowledge and reply button, hold to access both buttons."

## 1. Why (root-cause investigation, code-verified)

Read `LockScreenAlertActivity.java` (`bindContent`, `bindReplyButton`)
and `activity_lock_screen_alert.xml`. Findings:

1. **Acknowledge and Reply already exist and already require a hold** --
   confirmed working, not the gap. `bindContent()` wires
   `lockAlertAcknowledgeButton` to a 900ms `ACTION_DOWN`-then-hold
   gesture (L162-184); `bindReplyButton()` does the same for
   `lockAlertReplyButton` when the source notification carried a Reply
   action (L351-393). README's own "Hold to Reply" section documents
   this as already shipped.
2. **The actual gap: both buttons are visible immediately, all the
   time.** `bindReplyButton()` calls `replyButton.setVisibility(View.VISIBLE)`
   (L366) as soon as a reply action exists -- there is no hidden state
   before that. The Acknowledge button has no visibility logic at all;
   it's `wrap_content`/always-shown in the layout
   (`activity_lock_screen_alert.xml` L138-169). So today: alert fires,
   both buttons are on screen from the first frame, each individually
   needs a 900ms hold to actually fire. The driver's ask is a stronger
   version of the same accidental-touch protection this file's own
   comments already reason about for the buttons themselves (L156-161:
   "this button is effectively the entire touch target... a pocket
   press") -- applied one layer earlier, to whether the buttons are even
   visible to be pressed.
3. **The two buttons already share one container.** They're both direct
   children of one `LinearLayout` (`activity_lock_screen_alert.xml`
   L138-169, currently with no `android:id` of its own) -- convenient:
   hiding/revealing that one container hides/reveals both buttons
   together, matching "hold to access **both** buttons" exactly as
   phrased.

## 2. Definition of "functional" for this task

- [ ] On alert, the button row (Acknowledge, and Reply when present) is
      hidden, not just faded or moved off-frame -- nothing there to
      accidentally tap.
- [ ] A sustained hold somewhere on the alert screen reveals the button
      row (both buttons, when both apply).
- [ ] Once revealed, the existing hold-to-confirm behavior on each
      button is completely unchanged -- this feature only gates
      *visibility*, not the confirm gesture itself.
- [ ] The reveal gesture and the confirm gesture don't fight each other
      -- releasing the reveal-hold before the buttons appear must not
      accidentally register as the start of a confirm-hold on whatever's
      now underneath the finger.
- [ ] If the alert has no Reply action (single Acknowledge-only case,
      already handled today), the reveal gesture still shows just
      Acknowledge, same layout behavior as today once revealed.
- [ ] The notification shade's own single-tap Acknowledge action
      (separate from the lock-screen activity, per README: "a deliberate
      pull-down first") is untouched -- out of scope, already a different
      interaction with its own justification.

Non-goals (explicitly out of scope for this task):
- Any change to the 900ms confirm-hold duration or its cancel-on-release
  behavior -- unchanged.
- The message thread / photo rendering above the buttons -- separate
  feature (`docs/full_size_photos/PRD.md`), not touched here.
- Run/Downtime status rows -- unrelated, not touched.

## 3. Design

### 3.1 Reveal gesture surface

Attach the reveal-hold `OnTouchListener` to the alert's root view (or a
dedicated full-bleed transparent overlay at the top of the view stack) --
holding down **anywhere** on the alert screen reveals the button row,
mirroring how the buttons themselves already treat "anywhere on this
control" as the target (per the file's own reasoning about pocket
presses). A fixed duration is used for the reveal too, most naturally
reusing `ACKNOWLEDGE_HOLD_MILLIS` (900ms) rather than inventing a second
tuning constant with no basis to pick a different value.

### 3.2 Container visibility

Give the existing button-row `LinearLayout`
(`activity_lock_screen_alert.xml` L138-169) an `android:id` (e.g.
`lockAlertButtonRow`) and default it to `android:visibility="gone"`. On a
successful reveal-hold, set it to `View.VISIBLE`.

### 3.3 Gesture handoff

On `ACTION_UP` of the *reveal* hold (the moment the button row becomes
visible), do not immediately start listening for a confirm-hold on
whatever button now sits under the same finger position -- the user's
finger is still down from the reveal gesture, and Android won't
naturally deliver a fresh `ACTION_DOWN` to the newly-visible button
underneath it. Require the finger to actually lift and press down again
on a button to start that button's own confirm-hold, so revealing and
confirming are two deliberate touches, not one continuous press that
silently chains into an acknowledge.

### 3.4 Auto-hide after reveal (open question, see §5)

Whether the button row should re-hide itself after some idle period, or
stay visible once revealed until the alert is acknowledged/dismissed, is
not specified by the original request. Default design: stays visible
once revealed, for the lifetime of that alert screen -- simplest, and
avoids the row disappearing mid-decision if the user paused before
actually tapping either button. Flagged for confirmation at sign-off,
not assumed silently.

## 4. Testing / verification approach

No JVM/instrumented test source set in this repo (`build.gradle` has no
`test`/`androidTest` config). Verification is by code inspection. The
touch-gesture interaction (reveal-hold, then a separate confirm-hold) is
**flagged as unverifiable in this environment** -- no Android
device/emulator available in this sandbox to physically test the
handoff described in §3.3, which is exactly the kind of thing that reads
fine in code but can behave surprisingly on real touch hardware.

## 5. Open questions

- **Does the button row stay revealed once shown, or re-hide after a
  timeout?** Default per §3.4 is "stays revealed." If a re-hide timeout
  is actually wanted (e.g. to re-protect against a later pocket press
  once the alert's been on screen a while unattended), that needs a
  duration decided by the driver -- not guessed.
- **Does the reveal-hold need its own distinct visual feedback** (e.g. a
  progress indicator), the same way the confirm-hold changes button text
  to "Keep holding..."? Not specified in the original request; default
  design has no feedback during the reveal-hold itself, matching "hold
  to access" as a simple gate rather than a second confirm-style
  interaction. Flagged for confirmation, not assumed.

## 6. Success criteria (implementation-phase checklist)

- [ ] Button-row container hidden by default (`android:visibility="gone"`)
- [ ] Reveal-hold gesture wired to the alert root view, reusing
      `ACKNOWLEDGE_HOLD_MILLIS`
- [ ] Reveal sets the button row visible; releasing the reveal-hold does
      not chain into a confirm-hold on the now-visible button underneath
- [ ] Existing per-button confirm-hold behavior confirmed unchanged by
      diff review
- [ ] Reply-button-absent case (Acknowledge-only) still works correctly
      through the reveal gate
- [ ] Open questions in §5 resolved with the driver before this box is
      checked
- [ ] On-device confirmation of the full reveal -> confirm gesture
      sequence -- **blocked**: no Android emulator/device available in
      this environment
- [ ] User sign-off
