# notifications Specification

## Purpose
The notifications NextAlarm posts: the next alarm, the ringing and snoozed alarms, the wake-up media notification, and the warnings about planning, late, missed, unanswered, unreadable or silent alarms. This defines when each appears, its wording and its actions; the states it follows are defined in `planner-state-machine` and `alarm-state-machine`.

## Requirements

### Requirement: Common look
All notifications SHALL use the standard Android layouts, the small icon `ic_stat_alarm`, and `primary` (`#00639B`) as the accent colour (`setColor`).

#### Scenario: Any notification
- **WHEN** NextAlarm posts a notification
- **THEN** it uses a standard Android layout, the small icon `ic_stat_alarm` and the accent colour `#00639B`

### Requirement: Next alarm notification
Whenever an alarm lies in the 48 h window, a silent, ongoing "Next alarm" notification SHALL show the next one, with the title "Next alarm: tomorrow 06:00" and the event title as its text, and no actions. A snoozed alarm counts. It SHALL be updated after every planning run and whenever an alarm's state changes, and removed when none is left.

#### Scenario: Alarm tomorrow
- **WHEN** the next alarm is tomorrow at 06:00
- **THEN** the notification's title is "Next alarm: tomorrow 06:00" and its text is the event title
- **AND** it makes no sound and has no actions

#### Scenario: Last alarm ends
- **WHEN** the last alarm in the 48 h window ends
- **THEN** the "Next alarm" notification is removed

#### Scenario: Alarm state changes
- **WHEN** the next alarm is snoozed
- **THEN** the notification is updated

### Requirement: Relative day of the next alarm
The relative day in "Next alarm" SHALL follow the home screen: "today", "tomorrow", or the weekday (see `home-screen`).

#### Scenario: Alarm the day after tomorrow
- **WHEN** it is Friday and the next alarm is on Sunday at 08:00
- **THEN** the title says "Next alarm: Sunday 08:00"

### Requirement: Alarm notification
While an alarm is `Ringing`, it SHALL have its own full-screen "Alarm" notification, one per ringing alarm, with the event title as the title ("Flight to Hamburg, leave at 6:15"), the text "Ringing now" and the actions "Snooze" and "Dismiss". The full-screen notification is what brings up the alarm screen (see `alarm-screen`).

#### Scenario: Two alarms ring
- **WHEN** two alarms are `Ringing`
- **THEN** there are two "Alarm" notifications, each with "Ringing now", "Snooze" and "Dismiss"

#### Scenario: Dismiss from the notification
- **WHEN** the user taps "Dismiss" on an "Alarm" notification
- **THEN** the alarm is dismissed

### Requirement: Alarm notification comes back
The "Alarm" notification SHALL be ongoing. From Android 14 the user can still swipe it away while the phone is unlocked, and no app can prevent that, so it SHALL come straight back for as long as the alarm rings.

#### Scenario: Swiped away while ringing
- **WHEN** the user swipes the "Alarm" notification away while the alarm still rings
- **THEN** the notification comes straight back

### Requirement: Snoozed notification
While an alarm is `Snoozed`, a notification SHALL show the title "Snoozed until 06:10", the event title as its text, and the action "Dismiss".

#### Scenario: Alarm snoozed at 06:00
- **WHEN** an alarm is snoozed at 06:00 with a snooze length of 10 min
- **THEN** the notification says "Snoozed until 06:10" with the event title and a "Dismiss" action

#### Scenario: Dismiss while snoozed
- **WHEN** the user taps "Dismiss" on the snoozed notification
- **THEN** the alarm is dismissed

### Requirement: Wake-up media notification
While an alarm is `Announcing` or `NewsPlaying`, a media notification SHALL show what plays, with the action "Stop". While nothing plays yet, it greets the way the wake-up screen does (see `wake-up-screen`). After a Dismiss on a notification, the media notification opens the wake-up screen.

#### Scenario: Stop from the notification
- **WHEN** the user taps "Stop" on the media notification
- **THEN** the wake-up automation stops

#### Scenario: Opening the wake-up screen
- **WHEN** the user dismissed the alarm from its notification and taps the media notification
- **THEN** the wake-up screen opens

### Requirement: Wording of the media notification while it plays
The media notification SHALL use this wording while something plays:

| Playing | Title | Text |
| --- | --- | --- |
| Podcast | "Playing: Der Tag" | "Deutschlandfunk podcast · stops by 06:16 at the latest" |
| RSS | "Playing: tagesschau.de" | "Reading the news · stops by 06:16 at the latest" |
| Speech | "Speaking the title" (or "Speaking the titles") | The title being spoken |

#### Scenario: Podcast plays
- **WHEN** the podcast "Der Tag" of Deutschlandfunk plays and must stop by 06:16
- **THEN** the title is "Playing: Der Tag" and the text "Deutschlandfunk podcast · stops by 06:16 at the latest"

#### Scenario: Several titles spoken
- **WHEN** the titles of two alarms are spoken
- **THEN** the title is "Speaking the titles" and the text the title being spoken

### Requirement: Wording of the media notification between and after the feed
The media notification SHALL use this wording while the feed is on its way, when it is unavailable, and for the weather:

| Step | Title | Text |
| --- | --- | --- |
| Feed on its way | "Getting the news" | "tagesschau.de · stops by 06:16 at the latest" |
| Feed unavailable | "The feed isn't available" | The feed's title ("Der Tag") |
| Weather | "The weather" | The place ("Berlin") |

#### Scenario: Feed being fetched
- **WHEN** the feed of tagesschau.de is being fetched
- **THEN** the title is "Getting the news" and the text "tagesschau.de · stops by 06:16 at the latest"

#### Scenario: Weather
- **WHEN** the forecast for Berlin is got or said
- **THEN** the title is "The weather" and the text "Berlin"

### Requirement: Feed unavailable notification
When a feed couldn't be loaded after an alarm, a notification SHALL say "The feed isn't available" / "“Der Tag” couldn't be loaded after the alarm. Check the phone's connection, or test the feed in NextAlarm's settings.", with the action "Open history". Only one is shown at a time.

#### Scenario: Feed fails twice
- **WHEN** the feed "Der Tag" couldn't be loaded after two alarms
- **THEN** only one "The feed isn't available" notification is shown

### Requirement: Fail-safe warning
While the planner is in `FailSafe`, a notification SHALL say "New alarms aren't being added", with "Open diagnostics" and a text by failure:

- In general: "NextAlarm can't read your calendar. Alarms already planned will still ring."
- Calendar gone: "An alarm calendar is no longer on this phone. Alarms already planned will still ring. Untick it under Alarm calendars."
- None chosen: "No alarm calendar is chosen. Alarms already planned will still ring. Choose one in the settings."

#### Scenario: Permission removed
- **WHEN** the planner enters `FailSafe` because the calendar permission was removed
- **THEN** the notification says "New alarms aren't being added" / "NextAlarm can't read your calendar. Alarms already planned will still ring."

#### Scenario: No calendar chosen
- **WHEN** the planner is in `FailSafe` because no alarm calendar is chosen
- **THEN** the text says "No alarm calendar is chosen. Alarms already planned will still ring. Choose one in the settings."

### Requirement: Late alarm notification
When an alarm rang more than 1 min late because the phone was off, a notification SHALL say "An alarm rang 7 min late" / "“Train to Cologne” was due at 06:45, but the phone was off.", with the action "Open history".

#### Scenario: Seven minutes late
- **WHEN** the alarm "Train to Cologne" due at 06:45 rang 7 min late because the phone was off
- **THEN** the notification says "An alarm rang 7 min late" / "“Train to Cologne” was due at 06:45, but the phone was off."

#### Scenario: One minute late
- **WHEN** an alarm rang exactly 1 min late
- **THEN** no late alarm notification is shown

### Requirement: Missed alarm notification
When an alarm enters `Missed` (more than 60 min late), a notification SHALL say "An alarm didn't ring" / "“Brunch with Lea” at 09:00 was missed because the phone was off.", with the action "Open history".

#### Scenario: Phone off for two hours
- **WHEN** the alarm "Brunch with Lea" at 09:00 enters `Missed`
- **THEN** the notification says "An alarm didn't ring" / "“Brunch with Lea” at 09:00 was missed because the phone was off."

### Requirement: Alarm not answered notification
When an alarm enters `Unanswered`, a notification SHALL say "An alarm wasn't answered" / "“Gym” at 06:30 rang twice with no response. It won't ring again.", with the action "Open history".

#### Scenario: Gym not answered
- **WHEN** the alarm "Gym" at 06:30 enters `Unanswered`
- **THEN** the notification says "An alarm wasn't answered" / "“Gym” at 06:30 rang twice with no response. It won't ring again."

### Requirement: Alarm that could not be read
When an alarm fires but its stored alarm can't be read (an emergency alarm), a notification SHALL say "Alarm (its details couldn't be read)" / "Ringing now", with the actions "Snooze" and "Dismiss". It rings the bundled sound at full level, as nothing else about it is known.

#### Scenario: Unreadable alarm fires
- **WHEN** an alarm fires and its stored alarm can't be read
- **THEN** the notification "Alarm (its details couldn't be read)" with "Snooze" and "Dismiss" is shown and the bundled sound rings at full level

### Requirement: Alarm may be silent
When Android refused the alarm's foreground service, a notification SHALL say "This alarm may be silent" / "Android didn't let NextAlarm run in the background, so its sound may not be heard. Tap to open the alarm.", with no actions. Tapping it opens the alarm. It SHALL go when the service comes up.

#### Scenario: Service refused, then up
- **WHEN** Android refused the alarm's foreground service and the service comes up later
- **THEN** "This alarm may be silent" is shown until the service comes up, and then goes

### Requirement: No sound could be played
When no sound source would play, a notification SHALL say "An alarm couldn't play a sound" / "NextAlarm tried all its sounds and none would play. Tap to open the alarm.", with no actions. Tapping it opens the alarm. It SHALL stay after the alarm.

#### Scenario: All sounds fail
- **WHEN** none of the sound sources would play while an alarm rings
- **THEN** "An alarm couldn't play a sound" is shown and stays after the alarm has ended

### Requirement: Alarm stopped by the limit
When the ringing passed the hard limit after the ring timeout, a notification SHALL say "An alarm was stopped" / "“Gym” at 06:30 rang past its time and NextAlarm couldn't end it the normal way.", with the action "Open history".

#### Scenario: Hard limit reached
- **WHEN** the alarm "Gym" at 06:30 is still ringing at the hard limit after its ring timeout
- **THEN** the notification "An alarm was stopped" is shown

### Requirement: Open history and Open diagnostics
The actions "Open history" and "Open diagnostics" SHALL open the diagnostics and history screen (see `diagnostics-screen`).

#### Scenario: Open history
- **WHEN** the user taps "Open history" on the missed alarm notification
- **THEN** "Diagnostics & history" opens

#### Scenario: Open diagnostics
- **WHEN** the user taps "Open diagnostics" on the fail-safe warning
- **THEN** "Diagnostics & history" opens

### Requirement: Launcher icon while an alarm rings
While an alarm rings, opening the app from its launcher icon SHALL lead to the alarm screen (see `alarm-screen`).

#### Scenario: App opened while ringing
- **WHEN** an alarm rings and the user taps NextAlarm's launcher icon
- **THEN** the alarm screen is shown
