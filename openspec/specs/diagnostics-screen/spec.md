# diagnostics-screen Specification

## Purpose
Screen 7, "Diagnostics & history": shows the planner's state, the last planning run and its error, the facts that decide whether alarms can ring, and the past alarms with their outcome; it rings a test alarm and exports a log. It is reached from the settings, the home screen's fail-safe banner and the warning notifications.

## Requirements

### Requirement: Read-only diagnostics
The screen SHALL show the top bar "Diagnostics & history" and SHALL only read: it changes neither the planner nor any alarm. The one exception is the test alarm, which creates an alarm instance.

#### Scenario: Screen opened
- **WHEN** the user opens "Diagnostics & history"
- **THEN** the status card, the facts, the buttons and "Past alarms" are shown, and no alarm or planner state changes

### Requirement: Status card when planned
In the planner state `Planned`, the status card SHALL be `successContainer` with a check icon: "Alarms are planned" / "Last check today at 19:58 took 0.4 s and found 4 alarms in the next 48 hours."

#### Scenario: Planned
- **WHEN** the planner is in `Planned` and the last check at 19:58 took 0.4 s and found 4 alarms
- **THEN** the card says "Alarms are planned" and "Last check today at 19:58 took 0.4 s and found 4 alarms in the next 48 hours."

### Requirement: Status card while planning
In the planner state `Planning`, the status card SHALL be `primaryContainer` with a refresh icon and an indeterminate progress bar: "Checking the calendar…" / "Alarms already planned stay in place." It doesn't say when the check started, because the planner doesn't store that.

#### Scenario: Planning
- **WHEN** the planner is in `Planning`
- **THEN** the card says "Checking the calendar…" and "Alarms already planned stay in place." with a moving progress bar

### Requirement: Status card in fail-safe
In the planner state `FailSafe`, the status card SHALL be `errorContainer` with a warning icon: "Last check failed" / "Today at 19:58: calendar permission was removed. The 4 alarms already planned will still ring, but changes in the calendar are not picked up." The failure line after the time depends on the failure, and the text is followed by the matching fix, for example "Allow calendar access again to fix it."

#### Scenario: Permission removed
- **WHEN** the planner is in `FailSafe` because the calendar permission was removed at 19:58, and 4 alarms are planned
- **THEN** the card says "Last check failed" and "Today at 19:58: calendar permission was removed. The 4 alarms already planned will still ring, but changes in the calendar are not picked up. Allow calendar access again to fix it."

### Requirement: Nothing waiting in fail-safe
When no alarm is waiting, the fail-safe card SHALL say "No alarms are planned, and changes in the calendar are not picked up." in place of the sentence about what still rings.

#### Scenario: Fail-safe without alarms
- **WHEN** the planner is in `FailSafe` because no alarm calendar is chosen, and no alarm is waiting
- **THEN** the card says "Today at 19:58: no alarm calendar is chosen. No alarms are planned, and changes in the calendar are not picked up. Choose an alarm calendar in the settings to fix it."

### Requirement: Failure lines and fixes
Each `PlanningFailure` SHALL have its own line and fix in the fail-safe card:

| Failure | Line | Fix |
| --- | --- | --- |
| `NO_PERMISSION` | "calendar permission was removed" | "Allow calendar access again to fix it." |
| `NO_CALENDAR` | "no alarm calendar is chosen" | "Choose an alarm calendar in the settings to fix it." |
| `CALENDAR_GONE` | "an alarm calendar is no longer on this phone" | "Untick it under Alarm calendars in the settings to fix it." |

#### Scenario: Calendar gone
- **WHEN** the planner is in `FailSafe` with `CALENDAR_GONE`
- **THEN** the card names "an alarm calendar is no longer on this phone" and ends with "Untick it under Alarm calendars in the settings to fix it."

### Requirement: Failures that NextAlarm keeps trying
The failures that NextAlarm retries by itself SHALL have their own line and fix in the fail-safe card:

| Failure | Line | Fix |
| --- | --- | --- |
| `READ_FAILED` | "the calendar couldn't be read" | "NextAlarm keeps trying. If this lasts, check that the calendar is still on this phone." |
| `APPLY_FAILED` | "the alarms couldn't be updated" | "NextAlarm keeps trying. If this lasts, restart the phone." |

#### Scenario: Read failed
- **WHEN** the planner is in `FailSafe` with `READ_FAILED`
- **THEN** the card names "the calendar couldn't be read" and ends with "NextAlarm keeps trying. If this lasts, check that the calendar is still on this phone."

#### Scenario: Apply failed
- **WHEN** the planner is in `FailSafe` with `APPLY_FAILED`
- **THEN** the card names "the alarms couldn't be updated" and ends with "NextAlarm keeps trying. If this lasts, restart the phone."

### Requirement: Status card before setup
In the planner state `Unconfigured`, the status card SHALL be neutral (`surfaceContainer`, settings icon): "Not set up yet" / "Finish setup to plan alarms." The app shows setup first, so it should not normally be seen.

#### Scenario: Unconfigured
- **WHEN** the screen is shown while the planner is `Unconfigured`
- **THEN** the card says "Not set up yet" and "Finish setup to plan alarms."

### Requirement: Notifications-off banner
The screen SHALL show the notifications-off banner of the home screen above the status card, the same as on home and under the same condition (see `home-screen`).

#### Scenario: Notifications off
- **WHEN** the app's notifications are off
- **THEN** the banner "Notifications are off" is shown above the status card

### Requirement: Facts
The screen SHALL show label–value rows: "Calendar", "Next check" ("When the calendar changes, and at least once a day"), "Full-screen alarms" ("Allowed" or "Not allowed: alarms ring as a notification") and "Notifications" ("On" or "Off: alarms can't show their screen or their buttons").

#### Scenario: Full-screen intent not allowed
- **WHEN** the app may not show full-screen alarms
- **THEN** "Full-screen alarms" says "Not allowed: alarms ring as a notification"

#### Scenario: Notifications off
- **WHEN** the app's notifications are off
- **THEN** "Notifications" says "Off: alarms can't show their screen or their buttons"

### Requirement: Calendar fact
"Calendar" SHALL sum up the chosen calendars as the "Alarm calendars" row of `settings-screen` does. It SHALL say "Can't be read right now" if none of them can be found, for example without the permission, and "No longer on this phone. Untick and choose again" if the last check found that they are gone. If only some are gone, it says so after the others: "NextAlarm · DAVx⁵. 1 no longer on this phone".

#### Scenario: Without the permission
- **WHEN** the calendar permission is missing
- **THEN** "Calendar" says "Can't be read right now"

#### Scenario: All gone
- **WHEN** the last check found that the chosen calendars are gone
- **THEN** "Calendar" says "No longer on this phone. Untick and choose again"

#### Scenario: One of two gone
- **WHEN** the calendars "NextAlarm" of DAVx⁵ and one other are chosen, and the other is gone
- **THEN** "Calendar" says "NextAlarm · DAVx⁵. 1 no longer on this phone"

### Requirement: Buttons
The screen SHALL have the buttons "Ring a test alarm" (tonal, bell icon) and "Export log" (outlined).

#### Scenario: Buttons shown
- **WHEN** the screen is shown
- **THEN** "Ring a test alarm" and "Export log" are shown

### Requirement: Test alarm
"Ring a test alarm" SHALL create an alarm titled "Test alarm", with the current settings, 5 seconds ahead. Until it rings, the button SHALL be disabled and a line below it SHALL say "“Test alarm” rings in about 5 seconds, with your current settings."

#### Scenario: Test alarm started
- **WHEN** the user taps "Ring a test alarm"
- **THEN** an alarm titled "Test alarm" rings about 5 seconds later with the current settings
- **AND** until then the button is disabled and the line "“Test alarm” rings in about 5 seconds, with your current settings." is shown

### Requirement: Export log
"Export log" SHALL save a plain text file, with the suggested name `nextalarm-log-2026-11-06.txt` (the date of the export). It has the planner state, the failures in a row, the last check and the past alarms. Calendar, account and sound names stay out. Under the button, and at the top of the file: "The log includes the titles of your alarms, and nothing else personal."

#### Scenario: Log exported
- **WHEN** the user exports the log on 6 November 2026
- **THEN** the suggested file name is `nextalarm-log-2026-11-06.txt`
- **AND** the file starts with "The log includes the titles of your alarms, and nothing else personal." and has no calendar, account or sound names

### Requirement: Result of the export
After an export, a second line under "Export log" SHALL say "Log saved." or "The log couldn't be saved. Try again."

#### Scenario: Export saved
- **WHEN** the log was saved
- **THEN** the line "Log saved." is shown under the button

#### Scenario: Export failed
- **WHEN** the log couldn't be saved
- **THEN** the line "The log couldn't be saved. Try again." is shown under the button

### Requirement: Past alarms
Under "Past alarms" the screen SHALL list one row per ended alarm with the time ("Thu 07:00"), the title and an outcome chip, the newest first. A past alarm is listed at the time of its event, not of its last snooze; a test alarm has no event and shows its own time with its seconds. An empty list says "No alarms have ended yet."

#### Scenario: Snoozed alarm
- **WHEN** an alarm for Thursday 07:00 was snoozed twice and then dismissed
- **THEN** its row shows "Thu 07:00"

#### Scenario: Test alarm in the list
- **WHEN** a test alarm has ended
- **THEN** its row shows its own time with its seconds

#### Scenario: Nothing ended yet
- **WHEN** no alarm has ended
- **THEN** the list says "No alarms have ended yet."

### Requirement: Outcome chips of dismissed alarms
Each past alarm SHALL show an outcome chip for its final state. For a dismissed alarm:

| Final state | Chip text | Colour |
| --- | --- | --- |
| `Done` | "Dismissed", or "Dismissed after 2 snoozes" | `successContainer`, check icon |
| `Done`, rang late | "Rang 7 min late (phone was off)" | `secondaryContainer`, clock icon |

A `Done` alarm that rang late shows that rather than its snoozes.

#### Scenario: Dismissed after snoozes
- **WHEN** a `Done` alarm was snoozed twice and rang on time
- **THEN** its chip says "Dismissed after 2 snoozes" on `successContainer` with a check icon

#### Scenario: Late and snoozed
- **WHEN** a `Done` alarm rang 7 min late and was snoozed twice
- **THEN** its chip says "Rang 7 min late (phone was off)"

### Requirement: Outcome chips of other final states
A past alarm that was not dismissed SHALL show the outcome chip of its final state:

| Final state | Chip text | Colour |
| --- | --- | --- |
| `Unanswered` | "Not answered (rang twice)" | `secondaryContainer`, warning icon |
| `Cancelled` | "Event moved or deleted before it rang" | `surfaceVariant`, cross icon |
| `Missed` | "Missed: phone was off" | `errorContainer`, cross icon |

#### Scenario: Missed
- **WHEN** an alarm ended as `Missed`
- **THEN** its chip says "Missed: phone was off" on `errorContainer` with a cross icon

#### Scenario: Cancelled
- **WHEN** an alarm ended as `Cancelled`
- **THEN** its chip says "Event moved or deleted before it rang" on `surfaceVariant` with a cross icon

### Requirement: Time of a past alarm
The time of a past alarm SHALL be `bodyMedium` with tabular figures, on one baseline with the title. It is not the 20 / 28 of other times in lists, because "Thu 07:00" would not fit its 88 dp column at that size, even without seconds.

#### Scenario: Row layout
- **WHEN** a past alarm is listed
- **THEN** its time is `bodyMedium` with tabular figures in an 88 dp column, on one baseline with the title

### Requirement: Diagnostics row in the settings
In the settings, the row "Diagnostics & history" SHALL say "Not checked yet" before the first finished check (see `settings-screen`).

#### Scenario: Before the first check
- **WHEN** no planning run has finished yet
- **THEN** the "Diagnostics & history" row says "Not checked yet"
