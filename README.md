# WhatsApp Vibration Monitor

This is a real, ready-to-open Android Studio project - clone the repo and
open this folder directly (**File → Open**, select the folder containing
this README). No separate generation step needed. `gradlew`/`gradlew.bat`
are the genuine Gradle wrapper (not a stub), so a plain `./gradlew build`
from a terminal works too, without needing Gradle installed separately.

## Layout
Six tabs along the bottom: **Monitor**, **Setup**, **Run**, **Downtime**,
**Message**, **Log**.

- **Monitor** is the landing tab - Start/Stop, Acknowledge, and an
  at-a-glance summary of messaging targets, whether a run is active, and
  whether downtime is active (with live elapsed time on both).
- **Setup** holds everything configured occasionally: target group,
  Individual/Excluded Contacts, and both vibration patterns.
- **Run** and **Downtime** are the two operator workflows from below,
  each on its own tab since both can be active independently at once.
- **Message** covers composing/sending a WhatsApp message and the
  Production Reports section.
- **Log** is the diagnostic log, with its own Clear button.

Tapping a message alert, or a quick-reply from one, jumps straight to the
Message tab with the compose box focused - you don't need to navigate
there manually.

## What it actually does
Reads notifications posted by WhatsApp **on this device** (via Android's
standard NotificationListenerService) and vibrates persistently until you
tap Acknowledge, whenever a message matches your configured targets:

- **Target group**: every message in the one group chat you name triggers
  the alert, regardless of who sent it or what it says.
- **Individual contacts**: a list of names, managed through a dropdown
  (see below). A match fires if one of them messages you directly (a 1:1
  chat), or if one of them posts inside *any* group chat (including the
  target group, or a different one) - WhatsApp includes the sender's
  name in group notifications, which is how this is detected.
- **Excluded contacts**: a list of names, also dropdown-managed, that are
  *never* allowed to trigger an alert, even inside the target group or
  as a matched individual contact. Checked first, so exclusion always
  wins. Exclusion is based on who actually sent the message, or which
  chat it's in - the sender's name, or the group/chat title - never on
  what the message itself says. A message from an accepted contact still
  triggers an alert normally even if it mentions someone excluded by
  name (e.g. "Mom: hey John, check this out" still alerts if Mom is an
  accepted contact, even with John excluded) - blocking a contact only
  ever suppresses messages actually sent by them, or posted in a chat
  named after them, not messages merely about them.

Individual Contacts, Excluded Contacts, and Downtime Categories (further
below) are all managed the same way - **a dropdown, not typed text**:
- The dropdown always shows every current entry. Tapping one asks to
  remove it - there's no separate Remove button anymore, and no Save
  step either: adding or removing an entry saves immediately.
- **Pick** opens Android's normal contact picker (Individual/Excluded
  Contacts only - the app has no permission to write to your Contacts
  app, it can only ever read a contact once via the picker's one-time
  grant).
- **Recent** opens a list of names actually seen in WhatsApp
  notifications on this device (built automatically as they arrive,
  regardless of whether they're already a target) - useful when someone's
  WhatsApp display name differs from how they're saved in your contacts.

Nothing is simulated, and nothing works until you personally grant
Notification Access. Messages leave the device only when you tap
**Summarise in Claude** (see below).

## What did I miss?
The app keeps a copy of every WhatsApp message it sees in a notification,
whether or not that chat is set to vibrate. **Monitor** shows a one-line
count, and the blue button opens a digest of everything new.

- **The digest uses no AI and never leaves the phone.** It splits each chat
  into conversations, scores the messages, and quotes the ones that best stand
  for the rest. It also lists messages that might need a reply and days still
  ahead. It can't explain a conversation in its own words, and it can pick the
  wrong message (see `Digest.java`).
- **Priority messages** come first: any message with one of your priority words
  (word endings and single typos still match, "not urgent" doesn't) or from a
  priority person or chat.
- **Colours**: every message has a stripe and tag in the colour of its area (set
  by the words or chat names you list) or, if it is in none, of its chat. Each
  person's name keeps its own colour. Either can be switched off. Report
  notifications use matching coloured squares on Android 10 and later.
- **I'm caught up** starts the next digest after this point.
- **Daily and weekly reports**: a notification at the report time (07:00 unless
  changed) covers the last day, and on Sundays a second one covers the week.
- **Summarise in Claude** is optional: it opens the Claude app with the messages
  on screen and a request for a written summary.
- Untick a chat under **Chats to include** to leave it out. Tick **Clear its notifications** to dismiss
  them once collected; chats that can raise an alert are never cleared.
- Muted chats post no notifications, so they can't be collected. Unmute the
  chat in WhatsApp and set its notification tone to None instead.
- Messages that arrive while that chat is open aren't seen. Long ones may be
  cut short, and photos and voice notes can't be read.
- Copies stay in the app's private no-backup storage for 30 days.

## Required one-time setup on the phone
1. Install and open the app.
2. Tap "Enable Notification Access" - this opens Android Settings.
3. Find "WhatsApp Vibration Monitor" in the list and switch it on.
4. Return to the app; the button should read "Notification Access: Granted".
5. Tap "Disable Battery Optimization" and confirm. **This is the single most
   important step for the alarm to actually be reliable.** Without it, OEM
   background-killing (Oppo/ColorOS especially, but Samsung/Xiaomi/Huawei
   all have their own equivalents) can kill the background listener
   process entirely - meaning WhatsApp messages are never even seen, not
   just a vibration that stops early. The button reads "Battery
   Optimization: Disabled (good)" once granted.
6. In "Target Group Chat Name", type the **exact** group name as it appears
   in WhatsApp notifications (usually the group's display name, shown as
   the notification title). Leave blank if you only want contact-based
   alerts.
7. Add "Individual Contacts" via "Pick" or "Recent" - each one saves
   immediately, no separate step needed.
8. Add any "Excluded Contacts" the same way whose messages should never
   trigger an alert, no matter what else matches.
9. Optionally set a custom "Vibration Pattern" - comma-separated
   milliseconds, alternating initial delay/on/off/on/off... (e.g.
   `0,800,400` is the default: no delay, vibrate 800ms, pause 400ms,
   repeat). Invalid patterns are rejected and the previous one is kept.
10. Tap "Save Settings" to apply the Target Group and vibration pattern.
11. Send a test message; the phone should vibrate continuously until you
    tap Acknowledge (either in the app or on the alert notification
    itself).

Start/Stop in the app only pauses or resumes whether matched messages
trigger a vibration - notification access itself stays granted until you
revoke it in Settings.

## Changing targets, exclusions, or the vibration pattern
Contacts and Downtime Categories update immediately through their
dropdowns - no Save step. Target Group and the vibration patterns still
need "Save Settings" tapped again after editing.

## Sending a message
The "Send a Message" section lets you compose a message, pick a recipient
from your phone contacts, and open WhatsApp with that message pre-filled
in the chat - using WhatsApp's own official "Click to Chat" link
(wa.me). It does **not** send automatically: WhatsApp still requires you
to tap Send yourself, exactly as if you'd typed the message there.

- **Pick Recipient** opens the contact picker scoped to phone numbers
  (sending requires a number, not just a saved name).
- **Send via WhatsApp** opens the chat with your message pre-filled.
- **Save as Template** saves whatever's currently in the message box for
  future reuse - independent of whether you send it.
- **Use Saved Message** loads a previously saved message back into the
  box so you can send it again (or edit it first).
- **Manage Saved** lets you delete messages you no longer want kept.

## Quick Reply from an alert
Tapping the alert notification body (not the Acknowledge action) opens
the app straight into the message compose box, acknowledges the alert
for you, and sets the recipient to whoever triggered it - if a phone
number for that name was learned before (via any of the contact
pickers elsewhere in the app), it's filled in automatically; otherwise
you'll see their name with a note to tap Pick Recipient once. After
that, the number is remembered for next time.

## Alerts on the lock screen
Every alert - a matched message, a run-check, an estimated-completion, or
a downtime reminder - draws its title, its message/reason text, and its
own Acknowledge button directly over the lock screen, so you don't have
to unlock the phone just to see what fired and stop the vibration. This
uses a full-screen notification intent, the same mechanism alarm-clock
and incoming-call apps use; it never unlocks or bypasses the lock screen
itself, it only displays on top of it. Acknowledging it - there, in the
notification shade, or in the app - all do the same thing and stay in
sync. On Android 14+, if alerts stop showing over the lock screen, check
Settings -> Apps -> WhatsApp Vibration -> "Full screen notifications" is
allowed.

The alert also hides the status bar, so it's the only thing on screen -
no other app's notification icons peeking through up top. Swiping down
from the top edge still works exactly as normal and reveals the full
notification shade underneath; it's just hidden by default rather than
competing for attention with whatever else has posted a notification.

The on-screen button is **Hold to Acknowledge**, not a tap - while the
phone is locked this button is effectively the whole screen, exactly
what a pocket press lands on, and a single accidental tap would
silently kill the alert with nothing to tell you it happened. Holding
it for under a second confirms you meant it; letting go early cancels
and the label resets. The Acknowledge action in the notification shade
itself is unaffected and still a single tap - that one's a deliberate
pull-down first, so it isn't at the same accidental-touch risk.

If a Production Run and/or Downtime is active when an alert fires, the
alert screen also shows it - green for the Run, red for the Downtime,
each labeled with when it started and a live-ticking timer, same as the
lock screen's own status notifications (see below). So whatever alert
brought the screen up, you're also seeing everything else that matters
at the same time, not just the one thing that triggered it. Whichever
of the two isn't active is simply not shown, rather than displayed
empty.

### The full message thread, with photos, on the lock screen
When WhatsApp attaches a message history to its notification (it does
this once more than one message is queued for the same chat), the alert
screen shows every recent message in order - sender, time, and text -
instead of just the single line that triggered the vibration, and any
photo attached to a message renders inline as a thumbnail right in that
message's bubble. This needs no extra permission: each photo is copied
into this app's own storage the moment the notification arrives, since
the original image is only reachable for as long as WhatsApp's own
notification stays posted. A plain single-message alert, or a run-check/
downtime alarm (neither of which has a thread to read), still shows the
single title/text line exactly as before.

If the message (or the thread) is too long to fit, it **scrolls itself**
- a locked phone on a factory floor isn't always free to swipe by hand.
It scrolls down slowly, pauses on the newest content at the bottom
longer than anywhere else, then returns to the top, pauses briefly, and
repeats for as long as the alert is on screen. Touching and dragging it
yourself still works at any time - that pauses the auto-scroll rather
than fighting your finger, and it picks back up on its own a few
seconds after you let go. Content that already fits on screen doesn't
scroll at all, whether it's a single short message or a short thread.

**What bounds "every recent message":** this app can only show whatever
WhatsApp itself attached to the triggering notification - `Notification
Listener Service` never has access to the chat itself, only to what's
been posted. If WhatsApp's own notification caps how much history it
carries as an unread count grows, anything older than that ceiling never
reached this app at all; there's no way to recover it from here. Each
alert's own thread size is written to the Log tab (`"[N in thread]"`),
specifically so this is checkable - compare it against the unread count
shown inside WhatsApp itself for the same streak.

Three failure modes in this feature were found and fixed without a real
device to test against (none is available in this dev environment - see
the auto-scroll note below): (1) a single unusually large or corrupt
photo used to crash the thread render entirely via an uncaught
`BitmapFactory.decodeFile`, silently dropping every message queued after
it in the list - decoding is now downsampled and wrapped so one bad
photo can't take the rest of the thread down with it; (2) the photo
cache directory used to be cleared and reused on every single
notification update, which could delete or overwrite a file the lock
screen was still mid-read on if two messages arrived close together -
each alert now gets its own subdirectory, pruned by age rather than by
guessing when it's safe; (3) if a notification update in the middle of
an unread streak ever arrived without a MessagingStyle (a collapsed or
rate-limited update), the lock screen used to regress all the way back
to a single line, discarding a longer thread it had already shown - it
now keeps the last full thread until the alert is actually acknowledged.
There's also a hard cap (60 messages) on how many ride along in the
alert's Intent extras, as a last-resort guard against the Binder
transaction-size limit on an extreme thread.

The auto-scroll behavior itself remains genuinely unverified on a real
device (see its own code comment) - if the full thread is present but
some of it never scrolls into view, that's the next thing to check on
real hardware, separately from the three fixes above.

### Hold to Reply
When WhatsApp's notification carries its own Reply action - the same one
Android's built-in notification quick-reply uses - a second button,
**Hold to Reply**, appears next to Hold to Acknowledge. Holding it (same
sustained-hold requirement, same reason: this button sits where a pocket
press lands) sends a short preset text through that action, exactly as
if you'd typed into WhatsApp's own quick-reply field, then acknowledges
the alert - no unlocking required. The preset text is editable in Setup
under **Lock Screen Hold to Reply Text** ("On my way" until changed).
This only ever fires WhatsApp's own existing reply action; it doesn't
add a messaging path of its own. If a given notification didn't carry a
Reply action, the button stays hidden and Acknowledge takes the full
width, same as before this feature existed.

## Production Run tracking
Enter a product description and tap **Start Run**. Two things happen:
- A **run-check alarm** fires 10 minutes after start, reminding you to do
  the start-of-run check - fixed, regardless of product.
- If you've filled in **Est. Duration (h)** yourself, or a **Target Qty
  (kg)** and this exact product has run before, an **estimated-completion
  alarm** also gets scheduled - manual duration always wins if you give
  one; otherwise the estimate comes from that product's historical
  average rate (kg/h), once there's at least one past run of it logged.
  With no manual duration and no history yet, no completion alarm is
  scheduled - there's nothing to estimate from.

Both alarms use the **Alarm/Reminder Vibration Pattern** (Setup section),
not the message pattern - deliberately a different shape (two short
pulses, then a longer gap) so you can tell an alarm from an incoming
message by feel, without looking at the phone. Each has its own
Acknowledge action on its notification.

**Start Run** also posts a silent, ongoing "Run active" notification with
the started time and a live-ticking elapsed-time counter in **green** -
visible on the lock screen the entire time the run is going, not just
when one of the two alarms above fires. It's an Android chronometer
widget inside a small custom notification layout (the color is what
needs the custom layout - a plain notification's text color isn't
something an app gets to pick), so it keeps ticking on its own without
the app doing anything once it's posted. Downtime gets the same
treatment in **red**, from its own Start/Stop buttons, as a separate
notification so a Run and a Downtime showing at once read apart at a
glance rather than blurring together. Both survive the app being closed
(they're independent of whether MainActivity is open) but not a phone
reboot - reopen the app once after a restart and whichever was still
active reappears, since the underlying state was never lost, only the
notification.

Tapping **Stop Run** (or **Stop Downtime**) doesn't just clear the
notification - it replaces the ticking one with a dismissible summary
showing both the started and stopped times plus the total elapsed, in
the same color, so you can glance at the lock screen right after
stopping and see exactly when it ran without having to open the app or
go looking in Run History. It stays until you swipe it away or it's
naturally cleared, unlike the ongoing version, which can't be dismissed
while active.

**The green Run timer pauses itself for downtime.** Tap **Start
Downtime** while a run is going and the Run timer freezes right where
it is - it doesn't keep counting time the line was actually down as
production time. Tap **Stop Downtime** and it picks back up from
exactly where it froze, so the green timer always reflects genuine
production time, not just wall-clock time since Start Run. The
notification's subtitle says "paused for downtime" while it's frozen so
it's obvious at a glance why it stopped moving, rather than looking
like it's stuck. This uses the same downtime-overlap math as the Run
tab's own Actual Run Time readout, so the two always agree - stopping
and starting a run is still its own separate action (**Stop Run**),
unaffected by any of this; downtime only ever pauses the timer, never
ends the run.

Enter the **Final Quantity (kg)** produced and tap **Stop Run** to finish
- the app computes kg/hour for that run and adds it to Run History, which
also feeds future estimated-completion calculations for the same product.

Run History is a monospace table with column headings (Product, Qty,
Rate, Date, Start, Finish) at the top, most recent run first. Product
names longer than the column width are truncated with "..." to keep the
columns aligned - the full name is always still shown in Run Reports.

Alarms are scheduled with `AlarmManager.setAndAllowWhileIdle` (fires even
under Doze), not a foreground service - these are one-off scheduled
reminders, not continuous tracking, so a persistent service + wake lock
would be a heavier tool than the job needs. This also means no exact-alarm
permission prompt: that API needs a separate "Alarms & reminders" grant in
system Settings on Android 12+, unnecessary friction for something that
doesn't need to fire to the second.

## Downtime tracking
Downtime Categories is the same dropdown-managed list as Individual/
Excluded Contacts, minus Pick/Recent (there's no external source of
category names to pull from) - type a new one into the box next to "Add"
and tap it, or tap an existing entry in the dropdown to remove it. Tap
**Start Downtime**, choose a category from a dialog, and a **recurring
reminder** fires every 10 minutes for as long as it's active - using the
same distinct alarm vibration pattern - so a downtime period never just
gets forgotten about. Tap **Stop Downtime** to log the category and
duration to Downtime History.

## Live timers and Actual Run Time
While a run or downtime period is active, its status line ticks a live
elapsed-time readout (HH:MM:SS) once a second, alongside the date and
start time it began - this only runs while the app is in the foreground
(the underlying start time and active flag are what actually persist in
SharedPreferences, so nothing is lost by backgrounding the app).

**Actual Run Time**, shown below the Start/Stop Run buttons, is
production time minus whatever downtime has happened during the run's
window so far - live, updating the same way. It counts downtime that's
already been logged (stopped) during this run, plus - if downtime is
still active right now - the portion of its ongoing span that overlaps
the run too, even though it hasn't been logged yet. This is the same
window-overlap approach Run Reports use, just computed live instead of
from history.

## Sending production reports
The **Production Reports** section (below Send a Message) lets you send a
report of a run - or of the whole day - to a chosen subset of your
Individual Contacts. There's no way to read WhatsApp group membership
from a notification, so **Choose Report Recipients** gives you a filtered,
checkbox picker over your existing Target Contacts list instead - the
closest available stand-in for "the group chat, but just the accepted
contacts".

- **Send Run Report** sends a report for the most recently finished run -
  available right after you tap Stop Run, or any time afterward.
- **Send Past Run** lets you pick any earlier run from history instead.
- **Send Daily Report** is manual - tap it whenever you're ready to send a
  summary of every run finished today, plus today's total downtime.
- The **comments** box (optional) gets appended to whichever report you
  send next.

Every report includes product, date, start time, finish time, production
time, downtime, **actual run time** (production time minus that downtime),
rate (kg/h), and quantity - for a Run Report, downtime is whatever
overlaps that run's start/finish window, even though Start/Stop Run and
Start/Stop Downtime are tracked independently and can overlap in either
direction; for a Daily Report, it's the day's totals. Run History and
Downtime History also show each entry's start/finish date and time
alongside its figures, and the Diagnostic Log records the same dates,
start/stop times, and (for runs) actual run time as each one happens -
so nothing shown live is lost once it scrolls past.

Since each wa.me link only opens one WhatsApp chat at a time - there's no
bulk-send API - sending to multiple recipients queues them one by one.
After the report opens in WhatsApp and you tap Send there, tap
**Continue Sending** in the app to move to the next recipient; the queue
status line shows how many are left.

## Build
1. Open in Android Studio
2. Sync Gradle
3. Run on device (minSdk 21)

## Permissions
- VIBRATE
- WAKE_LOCK (holds a partial wake lock for the duration of an active alert,
  so Doze can't put the CPU to sleep mid-vibration)
- POST_NOTIFICATIONS (Android 13+, for the alert notification itself)
- FOREGROUND_SERVICE / USE_FULL_SCREEN_INTENT (for the lock-screen alert)
- REQUEST_IGNORE_BATTERY_OPTIMIZATIONS - requested via the in-app "Disable
  Battery Optimization" button, not a runtime prompt. **This is the most
  important one for reliability** - without it, an OEM battery manager can
  kill the background notification listener entirely.
- Notification access (granted manually in Settings, not a manifest permission)

## Installation on Oppo
1. Enable Developer Options
2. Enable USB Debugging
3. Connect phone
4. Run app, then complete the notification-access, battery-optimization, and
   target-group setup above - the battery-optimization step matters more on
   ColorOS than most other Android skins, since it's known to be especially
   aggressive about killing background apps.
