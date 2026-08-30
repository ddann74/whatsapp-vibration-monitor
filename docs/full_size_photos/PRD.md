# PRD: Show messages and photos in full on the lock screen, not thumbnails

Status: DRAFT -- awaiting sign-off before implementation begins.
Scope: this one feature only. Not a general codebase pass.

## 0. What this is / isn't

This is a rendering change to how `LockScreenAlertActivity` displays the
message thread it already shows on the lock screen. It is **not** a
change to what data is available to show -- the full message text and
the full photo are both already captured; this only changes how the
photo is decoded and laid out. Message *text* already renders in full
today (see §1) -- only the photo half of this request describes a real
gap.

Driver-reported: "Show all messages in full including full size photos."

## 1. Why (root-cause investigation, code-verified)

Read `LockScreenAlertActivity.java` (`bindMessageThread`,
`decodeBitmapSafely`) and `item_lock_alert_message.xml`. Findings:

1. **Message text already shows in full -- not a gap.** `msgItemText`
   (`item_lock_alert_message.xml` L37-43) has no `maxLines` or
   `ellipsize`; the surrounding `lockAlertMessageScroll` container
   auto-scrolls for content too long to fit on screen (README's "If the
   message (or the thread) is too long to fit, it scrolls itself"
   section, `LockScreenAlertActivity.setupAutoScroll`). Confirmed
   correct as-is.
2. **Real gap: photos are deliberately downscaled and cropped, not shown
   full-size.** `decodeBitmapSafely` (L254-273) caps decode dimensions at
   `MAX_PHOTO_DECODE_DIMENSION_PX = 720` (L244), and the `ImageView`
   itself is fixed at `92dp` height with `scaleType="centerCrop"`
   (`item_lock_alert_message.xml` L45-54) -- both dimensions and crop
   are sized specifically for a small thumbnail, per the code's own
   comment (L239-243: "this row's ImageView is only ever 92dp tall
   (centerCrop), so decoding at full size wastes memory for no visible
   benefit"). README confirms this is the current, intentional design:
   "any photo attached to a message renders inline as a **thumbnail**."
3. **The underlying photo data is already full-resolution.**
   `WhatsAppNotificationListener.copyPhotoToCache` copies the original
   photo bytes from WhatsApp's notification `Uri` verbatim, with no
   resizing at copy time -- the downscaling only happens later, at
   *decode* time in `LockScreenAlertActivity`. So showing the real,
   full-size image requires no change to capture/storage, only to how
   it's decoded and displayed.
4. **Confirmed by the driver (2026-08-30), and by code search:** "if
   there are multiple messages I want to see all of them in full even if
   they are blocked" -- checked `WhatsAppNotificationListener.java` for
   any filtering of thread messages by excluded-contact status;
   `excludedContacts` is referenced exactly once, at the trigger-decision
   point in `onNotificationPosted`, never inside `extractThreadMessages`.
   The thread this feature is making full-size already shows every
   message WhatsApp attached, regardless of sender's blocked status --
   this PRD's job is only to stop cropping/shrinking that existing
   content, not to add any new inclusion logic. See
   `docs/blocked_contacts_thread_inclusion/PRD.md` §5 for the
   notification-trigger half of this same driver rule.

## 2. Definition of "functional" for this task

- [ ] A message's photo is decoded and displayed at (or very close to)
      its original resolution, not artificially capped at 720px, subject
      only to a sane upper bound protecting against out-of-memory on an
      extreme source image (see §3.1 -- "full size" cannot mean
      "unbounded" without risking a crash on a genuinely huge photo).
- [ ] The photo's full content is visible -- no `centerCrop`-style
      cropping that hides part of the image to fill a fixed box.
- [ ] The photo's displayed size scales with its own aspect ratio
      (portrait photos taller, landscape photos wider), not squeezed
      into every message's identical fixed height.
- [ ] The existing crash-safety guarantee is preserved: one unusually
      large or corrupt photo must still not crash the thread render or
      drop every message queued after it (README's fix #1 in "Three
      failure modes...", already shipped -- must not regress).
- [ ] The existing auto-scroll behavior still works with taller,
      variable-height photo rows -- a thread with several full-size
      photos is now taller than before, and the scroll math must account
      for that, not assume the old fixed-92dp row height.
- [ ] Message text rendering is unchanged (already correct per §1).

Non-goals (explicitly out of scope for this task):
- Any change to what's captured/copied to cache in
  `WhatsAppNotificationListener.copyPhotoToCache` -- already
  full-resolution, not touched here.
- The lock-screen button reveal/hide behavior --
  `docs/lock_screen_hold_reveal/PRD.md`, separate feature.
- The 60-message thread cap or photo-directory pruning -- unrelated
  safety limits, not touched.

## 3. Design

### 3.1 Bounded "full size," not literally unbounded

Raise `MAX_PHOTO_DECODE_DIMENSION_PX` from `720` to a value large enough
that essentially no real WhatsApp-compressed photo is actually
downscaled in practice (WhatsApp itself compresses photos before
sending, typically well under 2000px on the long edge), while still
capping decode memory against a pathological input. This keeps the
existing `inSampleSize`-doubling downscale loop (L261-265) as the
crash-safety mechanism it already is -- only the threshold changes, the
mechanism (and the try/catch around `BitmapFactory.decodeFile` that
already prevents a bad photo from crashing the thread) stays.

### 3.2 Layout: no fixed height, no crop

Change `msgItemPhoto`'s `layout_height` from a fixed `92dp` to
`wrap_content`, and `scaleType` from `centerCrop` to `fitCenter` (shows
the whole image, letterboxed rather than cropped, scaled down only as
much as needed to fit the row's width). `layout_width` stays
`match_parent` so every photo is bounded by screen width regardless of
its source resolution.

### 3.3 Auto-scroll math

`setupAutoScroll` (or wherever scroll extent is computed) must not
assume a fixed per-row height now that photo rows vary -- confirm it
already measures actual content height at scroll-time (likely does,
since text rows are already variable-height per §1) rather than
estimating from a row count. If it does already measure real height,
this needs no code change, only a comment-review confirming photo rows
don't break an assumption elsewhere in that logic.

## 4. Testing / verification approach

No JVM/instrumented test source set in this repo. Verification is by
code inspection. Real-device confirmation that photos actually render
at a good size/quality and that auto-scroll still behaves correctly with
taller rows is **flagged as unverifiable in this environment** -- no
Android device/emulator available.

## 5. Open questions

None blocking. Unlike the hold-reveal PRD, this request has one clear
reading once the code is understood: "full size" means "not cropped,
not artificially shrunk," bounded only by the same crash-safety pattern
already in place, and the design in §3 follows directly from the
existing code rather than requiring a driver judgment call.

## 6. Success criteria (implementation-phase checklist)

- [x] `MAX_PHOTO_DECODE_DIMENSION_PX` raised to a value that keeps real
      WhatsApp photos undownscaled in practice while still bounding
      decode memory
- [x] `msgItemPhoto` layout changed to `wrap_content` height,
      `fitCenter` scale type
- [x] Existing crash-safety (bad/corrupt photo can't take down the rest
      of the thread) confirmed unchanged by diff review
- [x] Auto-scroll confirmed to correctly handle variable-height photo
      rows (code-inspection only, or a code change if it turns out
      needed) -- confirmed no change needed, `runAutoScrollStep` already
      re-reads `content.getHeight()` per tick for exactly this reason
- [x] Message text rendering confirmed unchanged (already correct)
- [x] Thread display confirmed to remain unfiltered by blocked-contact
      status (regression guard per §1.4 -- already correct today, no
      code change; do not introduce filtering here)
- [ ] On-device confirmation of actual photo rendering and scroll
      behavior -- **blocked**: no Android emulator/device available in
      this environment
- [ ] User sign-off
