# home-screen Specification

## Purpose
Screen 2, Home: shows the next alarm prominently and every alarm of the next 48 hours with its time and event title ("06:30 Flight to Hamburg"), and the planner state. Text in quotes is the exact wording; all examples assume that "now" is Friday 6 November, 20:00.

## Requirements

### Requirement: Read-only alarm list
Home SHALL be read-only: it SHALL NOT offer a way to add, change or delete an alarm, because alarms are changed in the calendar app.

#### Scenario: User wants to move an alarm
- **WHEN** the user looks for a way to change an alarm on home
- **THEN** there is none, and the alarm is changed by moving its event in the calendar app

### Requirement: Top bar
The top bar SHALL show the title "NextAlarm" and two icon buttons: Sync (refresh icon, content description "Sync now") and Settings (sliders icon, content description "Settings"), which opens screen 3 (`settings-screen`).

#### Scenario: Settings tapped
- **WHEN** the user taps the Settings button
- **THEN** screen 3 opens

### Requirement: Sync now
Tapping "Sync now" SHALL ask the accounts of the alarm calendars, such as DAVx⁵, to sync, and SHALL plan again at once (see `planning-triggers`).

#### Scenario: Sync tapped
- **WHEN** the user taps "Sync now"
- **THEN** the accounts of the alarm calendars are asked to sync
- **AND** a new planning run is asked for at once

### Requirement: Sync button off until the re-plan is asked for
The Sync button SHALL be off from the tap until the re-plan has been asked for, so that a second tap does not ask twice.

#### Scenario: Double tap
- **WHEN** the user taps "Sync now" twice in quick succession
- **THEN** the second tap does nothing, as the button is off until the re-plan has been asked for

#### Scenario: Re-plan asked for
- **WHEN** the re-plan has been asked for
- **THEN** the Sync button is on again

### Requirement: Account chooser for sync
The first time an account is to be synced, Android's account chooser SHALL open with only that account in it, with the text "Tap the account to let NextAlarm ask it to sync your alarm calendars."

Android only lets the app ask accounts it may see.

#### Scenario: Account picked
- **WHEN** the chooser is open and the user taps the account
- **THEN** that account is asked to sync

#### Scenario: Chooser left
- **WHEN** the user leaves the chooser without tapping the account
- **THEN** nothing is synced
- **AND** the chooser opens again at the next tap on "Sync now"

### Requirement: Fail-safe banner
While the planner is in `FailSafe`, home SHALL show an `errorContainer` banner with a warning icon, the title "New alarms aren't being added", a body by the failure, and an outlined button "See what went wrong", which opens screen 7 (`diagnostics-screen`).

In the bodies below, 19:58 stands for the time of the failed check.

#### Scenario: Planner fails
- **WHEN** the planner enters `FailSafe`
- **THEN** home shows the fail-safe banner

#### Scenario: Planner recovers
- **WHEN** the planner leaves `FailSafe`
- **THEN** the banner goes

#### Scenario: See what went wrong
- **WHEN** the user taps "See what went wrong"
- **THEN** screen 7 opens

### Requirement: Fail-safe banner body for a failed read
For a failed read of the calendar, the banner body SHALL be "NextAlarm couldn't read your calendar at 19:58. The alarms below will still ring. Anything you add or change in the calendar won't, and if this lasts 48 hours, nothing rings."

#### Scenario: Calendar can't be read
- **WHEN** the planner is in `FailSafe` because the calendar could not be read at 19:58
- **THEN** the banner body begins "NextAlarm couldn't read your calendar at 19:58."

### Requirement: Fail-safe banner body for a calendar that is gone
For the failure `CALENDAR_GONE`, the banner body SHALL be "An alarm calendar was no longer on this phone at 19:58. The alarms below will still ring, but nothing new is added, and after 48 hours nothing rings. Untick it under Alarm calendars in the settings."

#### Scenario: Alarm calendar deleted
- **WHEN** the planner is in `FailSafe` with `CALENDAR_GONE`
- **THEN** the banner body says to untick the calendar under Alarm calendars in the settings

### Requirement: Fail-safe banner body for no calendar
For the failure `NO_CALENDAR`, the banner body SHALL be "No alarm calendar was chosen at 19:58. The alarms below will still ring, but nothing new is added, and after 48 hours nothing rings. Choose one in the settings."

#### Scenario: Every calendar unticked
- **WHEN** the planner is in `FailSafe` with `NO_CALENDAR`
- **THEN** the banner body says to choose a calendar in the settings

### Requirement: Notifications-off banner
While the app's notifications or its "Alarm" channel are off, home SHALL show an `errorContainer` banner with a warning icon above the fail-safe banner, titled "Notifications are off", with the body "A ringing alarm can't show its screen or its Snooze and Dismiss buttons. Open NextAlarm to stop it. Allow notifications in the app settings to fix this."

#### Scenario: Alarm channel turned off
- **WHEN** the user turns off the "Alarm" channel while the app's notifications are on
- **THEN** home shows the notifications-off banner

#### Scenario: Both banners
- **WHEN** notifications are off and the planner is in `FailSafe`
- **THEN** the notifications-off banner is shown above the fail-safe banner

#### Scenario: Notifications turned on again
- **WHEN** the app's notifications and its "Alarm" channel are both on
- **THEN** the notifications-off banner is not shown

### Requirement: Opening the app while an alarm rings
While an alarm rings, opening the app SHALL lead straight to screen 8 (`alarm-screen`), whatever screen was open.

#### Scenario: App opened from the launcher during ringing
- **WHEN** an alarm rings and the user opens the app while screen 5 was the last one open
- **THEN** screen 8 shows

### Requirement: Hero card
The next alarm SHALL be shown in a hero card in `primaryContainer` with 28 dp corners and 24 dp padding, showing a label, the time in `displayMedium`, the relative day, and the title in at most three lines.

#### Scenario: Next alarm tomorrow
- **WHEN** the next alarm is on Saturday at 06:00 with the title "Flight to Hamburg"
- **THEN** the hero card shows the label "Next alarm", "06:00", "Tomorrow, Saturday · in 10 h" and "Flight to Hamburg"

### Requirement: Hero card label
The hero card's label SHALL be "Next alarm", "Next alarm · 2 alarms at 06:00" when several alarms share the next time, or "Snoozed" when the next alarm is snoozed.

Showing a snoozed alarm lets the user see that an alarm is still pending.

#### Scenario: Two alarms at the same minute
- **WHEN** the next two alarms are at 06:00 and 06:00:30
- **THEN** the label is "Next alarm · 2 alarms at 06:00"

#### Scenario: Snoozed alarm
- **WHEN** the next alarm is snoozed
- **THEN** the label is "Snoozed"

### Requirement: Hero card relative day
The hero card SHALL say when the alarm rings relative to now, as in "Today · in 2 h 30 min", "Tomorrow, Saturday · in 10 h", or "Rings again in 10 min" for a snoozed alarm.

#### Scenario: Alarm later today
- **WHEN** the next alarm is today at 22:30
- **THEN** the hero card says "Today · in 2 h 30 min"

#### Scenario: Snoozed alarm rings again
- **WHEN** the next alarm is snoozed and rings again in 10 minutes
- **THEN** the hero card says "Rings again in 10 min"

### Requirement: Day groups
Below the hero card, the alarms SHALL be grouped by day, each group a `labelLarge` header in `primary` followed by one `surfaceContainer` list with 16 dp corners and `outlineVariant` dividers.

#### Scenario: Alarms on three days
- **WHEN** alarms are planned today, tomorrow and the day after
- **THEN** home shows three groups, one per day

### Requirement: Day headers
Day headers SHALL read like "Today · Friday 6 November", "Tomorrow · Saturday 7 November", and then "Sunday 8 November".

This makes the list easy to scan for a missing alarm.

#### Scenario: Day after tomorrow
- **WHEN** an alarm is planned on Sunday 8 November
- **THEN** its group header is "Sunday 8 November"

### Requirement: Alarm rows
Each row SHALL show the time, 100 dp wide so that a time with seconds fits, and the title in at most two lines, on one baseline.

#### Scenario: Long title
- **WHEN** an alarm's title needs more than two lines
- **THEN** the row shows the first two lines of it

### Requirement: Close alarms are never merged
Two alarms that are seconds apart SHALL be shown as two rows, never merged, and a time with non-zero seconds SHALL show them ("06:00:30").

The product requires that close alarms are never merged (see `alarm-planning`).

#### Scenario: Two alarms 30 seconds apart
- **WHEN** alarms are planned at 06:00:00 and 06:00:30
- **THEN** home shows two rows, "06:00" and "06:00:30"

### Requirement: Snoozed row
The row of a snoozed alarm SHALL add a `primaryContainer` chip "Snoozed until 06:10", with the time it rings again.

The user can see that an alarm is still pending.

#### Scenario: Alarm snoozed until 06:10
- **WHEN** an alarm is snoozed until 06:10
- **THEN** its row shows the chip "Snoozed until 06:10"

### Requirement: Event without a title
An alarm whose event has no title SHALL show "No title" in italics in `onSurfaceVariant`.

#### Scenario: Untitled event
- **WHEN** an alarm's event has no title
- **THEN** its row shows "No title" in italics

### Requirement: Empty state
When the alarm calendars have no event in the 48-hour window, home SHALL show a `surfaceContainer` card with a calendar icon, the title "No alarms in the next 48 hours" and a body that names the end of the window and where to add an alarm.

#### Scenario: Nothing planned
- **WHEN** no alarm is planned in the next 48 hours
- **THEN** home shows the empty state

### Requirement: Empty state body for one calendar
With one alarm calendar, the empty state body SHALL be "Nothing is planned until Sunday 20:00. To set one, add a timed event to the NextAlarm calendar in your calendar app.", with the end of the window and the calendar's name.

#### Scenario: One calendar called NextAlarm
- **WHEN** the only alarm calendar is "NextAlarm" and nothing is planned
- **THEN** the body says "add a timed event to the NextAlarm calendar in your calendar app."

### Requirement: Empty state body for several or no known calendars
With several alarm calendars the body SHALL end "... to one of your alarm calendars in your calendar app.", and if no calendar is known it SHALL end "... to an alarm calendar in your calendar app."

#### Scenario: Several calendars
- **WHEN** two alarm calendars are chosen and nothing is planned
- **THEN** the body is "Nothing is planned until Sunday 20:00. To set one, add a timed event to one of your alarm calendars in your calendar app."

#### Scenario: No calendar known
- **WHEN** no alarm calendar is known and nothing is planned
- **THEN** the body is "Nothing is planned until Sunday 20:00. To set one, add a timed event to an alarm calendar in your calendar app."

### Requirement: Footer
Home SHALL end with a footer in `bodySmall` and `onSurfaceVariant` that names the chosen calendars that are on this phone and says when the planner last read the calendar: "From the calendar “NextAlarm” (DAVx⁵). Checked today at 19:58."

#### Scenario: One calendar
- **WHEN** the only alarm calendar is “NextAlarm” of DAVx⁵ and the planner last read the calendar at 19:58 today
- **THEN** the footer is "From the calendar “NextAlarm” (DAVx⁵). Checked today at 19:58."

#### Scenario: Chosen calendar no longer on the phone
- **WHEN** a chosen calendar is no longer on this phone
- **THEN** the footer does not name it

### Requirement: Footer with several calendars
With several calendars, the footer SHALL name them sorted by name, "From the calendars “NextAlarm” (DAVx⁵) and “Special cases”.", and SHALL name at most three: "From the calendars “A”, “B”, “C” and 2 more."

#### Scenario: Two calendars
- **WHEN** “Special cases” and “NextAlarm” (DAVx⁵) are chosen
- **THEN** the footer begins "From the calendars “NextAlarm” (DAVx⁵) and “Special cases”."

#### Scenario: Five calendars
- **WHEN** the calendars “A”, “B”, “C”, “D” and “E” are chosen
- **THEN** the footer begins "From the calendars “A”, “B”, “C” and 2 more."
