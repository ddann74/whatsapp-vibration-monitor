# Progress log -- show messages and photos in full, not thumbnails

## Investigation (2026-08-30)

Read `LockScreenAlertActivity.java` (`bindMessageThread`,
`decodeBitmapSafely`, `setupAutoScroll`/`runAutoScrollStep`) and
`item_lock_alert_message.xml`. Confirmed message text already renders in
full with no truncation -- not a real gap. Photos were the actual gap:
hard-capped at 720px and cropped to a fixed 92dp row height, both sized
specifically for a thumbnail per the code's own comment. Wrote
`docs/full_size_photos/PRD.md`; no open questions, the request had one
clear reading once the code was understood.

Cross-linked with `docs/blocked_contacts_thread_inclusion/PRD.md` after
the driver's later clarification ("see all of them in full even if they
are blocked") -- confirmed by code search that thread display never
filtered by blocked-contact status in the first place, added as a
regression guard rather than new work.

## Implementation (2026-08-30)

Made the code changes for PRD §6 items 1-2, confirmed items 3-6 needed
no code change:

- `MAX_PHOTO_DECODE_DIMENSION_PX` raised from `720` to `2000` -- well
  above WhatsApp's own typical compression ceiling (~1600px on the long
  edge for sent photos), so a real photo is essentially never downscaled
  by this cap in practice. The cap itself still exists, unchanged in
  role, purely as decode-memory protection against a pathological/corrupt
  source file -- same `inSampleSize`-doubling loop, same try/catch around
  `BitmapFactory.decodeFile`, neither touched.
- `item_lock_alert_message.xml`: `msgItemPhoto`'s `layout_height` changed
  from fixed `92dp` to `wrap_content`, `scaleType` from `centerCrop` to
  `fitCenter`, and added `android:adjustViewBounds="true"` -- without
  that flag, `wrap_content` height on an ImageView doesn't actually
  compute the aspect-ratio-correct scaled height when width is
  constrained (a real Android gotcha, not optional here); with it, the
  row's height correctly follows the photo's own aspect ratio scaled to
  fit the row's width.
- Confirmed by code review, no change needed: crash-safety
  (`decodeBitmapSafely`'s try/catch, unrelated to the threshold value)
  is untouched; `runAutoScrollStep` already re-reads
  `content.getHeight()` on every tick specifically because "a photo can
  finish decoding and grow the thread's height after the loop already
  started" (its own existing comment) -- already correctly handles
  variable-height photo rows, nothing to add; message text rendering
  untouched.
- Found and fixed one real bug introduced while writing this: my first
  attempt at the XML comment for `msgItemPhoto` used the Java-style " -- "
  em-dash convention this codebase uses throughout its Java comments --
  which is invalid inside an XML comment (XML forbids `--` anywhere in a
  comment body, not just as a closing delimiter). Caught by validating
  the XML directly (`xml.etree.ElementTree.parse`) before committing,
  not left for a build to catch. Fixed to single-hyphen style, matching
  the (already-correct) XML comment added in the same repo's earlier
  `lock_screen_hold_reveal` commit.

Verified by direct review (not a build -- no Android SDK available in
this sandbox): both changed XML files re-validated as well-formed after
the fix above, brace balance confirmed unchanged/correct in the Java
file.

**Not done, and can't be from here**: on-device confirmation that photos
actually render at full size with correct aspect ratio, and that
auto-scroll behaves correctly with taller rows -- no Android
emulator/device available in this environment. Final user sign-off is
the only remaining PRD §6 box.
