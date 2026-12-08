# onboarding-screen Specification

## Purpose
Screen 1, Onboarding & permissions: explains that the calendar sets the alarms, asks for the permissions NextAlarm needs and has the user choose the alarm calendars, then sends `SetupCompleted`. Text in quotes is the exact wording.

## Requirements

### Requirement: Three steps with progress
Onboarding SHALL have three steps, Explanation, Permissions and Calendars, with a progress bar of three 4 dp segments at the top, the done and current ones in `primary` and the rest in `outlineVariant`.

#### Scenario: Second step
- **WHEN** the user is on step 2
- **THEN** the first two segments are `primary` and the third is `outlineVariant`

### Requirement: Bottom row
Each step SHALL have a bottom row with the step's main button on the right and, from step 2 on, a "Back" text button.

#### Scenario: First step
- **WHEN** the user is on step 1
- **THEN** the bottom row has no "Back" button

#### Scenario: Back from the third step
- **WHEN** the user taps "Back" on step 3
- **THEN** step 2 shows

### Requirement: Explanation step
Step 1 SHALL have the title "Your calendar sets the alarms", the lead "NextAlarm has no alarm editor. You plan alarms in your calendar app, and this phone rings them." and the main button "Get started".

#### Scenario: Get started
- **WHEN** the user taps "Get started"
- **THEN** step 2 shows

### Requirement: Explanation rows
Below the lead, step 1 SHALL show three rows, in this order, each with a 40 dp `primaryContainer` icon disc, a bold line and a secondary line.

#### Scenario: Reading step 1
- **WHEN** step 1 shows
- **THEN** the three rows appear in the order calendar, repeat, bin

### Requirement: Every event is an alarm row
The first row SHALL have the calendar icon, the bold line "Every event is an alarm" and the secondary line "Each timed event in the calendars you choose rings at its start time."

#### Scenario: First row
- **WHEN** step 1 shows
- **THEN** its first row reads "Every event is an alarm"

### Requirement: Regular alarms row
The second row SHALL have the repeat icon, the bold line "Regular alarms repeat" and the secondary line "For a weekday alarm, make a recurring event. Skip a day by deleting that one occurrence."

#### Scenario: Second row
- **WHEN** step 1 shows
- **THEN** its second row reads "Regular alarms repeat"

### Requirement: Change in the calendar row
The third row SHALL have the bin icon, the bold line "Change or delete in the calendar" and the secondary line "Move an event and its alarm moves. Delete it and the alarm is gone."

#### Scenario: Third row
- **WHEN** step 1 shows
- **THEN** its third row reads "Change or delete in the calendar"

### Requirement: Permissions step
Step 2 SHALL have the title "Allow three things", the lead "NextAlarm only reads the calendars you choose next. Nothing leaves your phone." and the main button "Continue".

#### Scenario: Step 2 opens
- **WHEN** step 2 shows
- **THEN** it has the title "Allow three things" and the main button "Continue"

### Requirement: Permission cards
Step 2 SHALL show one `surfaceContainer` card per permission, in the order calendar, notifications, full-screen alarms, each with its title, its description and, on the right, either an "Allow" button or, once granted, a green check with "Allowed".

#### Scenario: Allow tapped
- **WHEN** the user taps "Allow" on a card
- **THEN** the app asks Android for that permission

#### Scenario: Permission granted
- **WHEN** a permission is granted
- **THEN** its card shows a green check with "Allowed" in place of the "Allow" button

### Requirement: Denied permission notes
When a permission is denied, a note SHALL appear inside its card with an outlined "Open app settings" button.

#### Scenario: Open app settings
- **WHEN** the user taps "Open app settings"
- **THEN** the app's page in Android's settings opens

### Requirement: Calendar permission card
The calendar read access card SHALL have the title "Read your calendars" and the description "To see the events in your alarm calendars. Only those calendars are read."; when access is denied, its note is in `errorContainer`: "Calendar access was denied, so NextAlarm can't see any alarms and nothing will ring. Allow it in the app settings under Permissions."

#### Scenario: Calendar denied
- **WHEN** the user denies calendar access
- **THEN** the calendar card shows the `errorContainer` note and "Open app settings"

### Requirement: Notifications permission card
The notifications card SHALL have the title "Send notifications" and the description "To show the next alarm, and to ring when the phone is locked."; when notifications are denied, its note is in `errorContainer`: "Notifications were denied, so a ringing alarm can't show its screen or its Snooze and Dismiss buttons. Allow them in the app settings under Notifications."

#### Scenario: Notifications denied
- **WHEN** the user denies notifications
- **THEN** the notifications card shows the `errorContainer` note and "Open app settings"

### Requirement: Full-screen alarms permission card
The full-screen alarms (full-screen intent) card SHALL have the title "Show alarms full screen" and the description "So a ringing alarm fills the screen, even when the phone is locked."; when it is denied, its note is in `secondaryContainer`: "Alarms will still ring, but only as a notification at the top of the screen. Snooze and Dismiss are then small buttons in that notification."

#### Scenario: Full-screen alarms denied
- **WHEN** the user denies full-screen alarms
- **THEN** the card shows the `secondaryContainer` note and "Open app settings"

### Requirement: Required permissions
Calendar read access and notifications MUST both be granted before the user can continue past step 2, and full-screen alarms SHALL be optional.

Notifications are required because a full-screen alarm is itself delivered as a notification.

#### Scenario: Both required permissions granted
- **WHEN** calendar access and notifications are granted and full-screen alarms are denied
- **THEN** "Continue" leads to step 3

#### Scenario: Notifications missing
- **WHEN** calendar access is granted and notifications are not
- **THEN** the user cannot continue to step 3

#### Scenario: Calendar access missing
- **WHEN** notifications are granted and calendar access is not
- **THEN** the user cannot continue to step 3

### Requirement: Calendars step
Step 3 SHALL have the title "Choose the alarm calendars", the lead "Every timed event in the ticked calendars will ring. Don't tick a calendar you use for anything else: every meeting in it would ring too. Use calendars just for alarms. A calendar hidden in a calendar app still rings." and the same calendar list as screen 4 (see `calendar-selection-screen`).

#### Scenario: Step 3 opens
- **WHEN** step 3 shows
- **THEN** it lists the phone's calendars as screen 4 does

### Requirement: Finishing onboarding
The main button of step 3 SHALL be "Done", which MUST need at least one ticked calendar; it completes setup, which sends `SetupCompleted`, and home follows.

#### Scenario: No calendar ticked
- **WHEN** no calendar is ticked on step 3
- **THEN** "Done" cannot complete setup

#### Scenario: One calendar ticked
- **WHEN** at least one calendar is ticked and the user taps "Done"
- **THEN** `SetupCompleted` is sent and home opens

### Requirement: Run setup again
Onboarding SHALL be reachable again from the settings through "Run setup again" (see `settings-screen`).

#### Scenario: Setup run again
- **WHEN** the user taps "Run setup again" in the settings
- **THEN** onboarding opens
