# calendar-selection-screen Specification

## Purpose
Screen 4, "Alarm calendars": the screen, reached from the settings, on which the user ticks the device calendars whose timed events ring as alarms. Onboarding offers the same choice (see `onboarding-screen`); which events become alarms is defined in `alarm-calendars`.

## Requirements

### Requirement: Calendar list with checkboxes
The screen SHALL show the top bar "Alarm calendars" and list the device calendars with checkboxes, so that any number of them can be ticked as alarm calendars, whether they are visible or hidden in a calendar app.

#### Scenario: Several calendars ticked
- **WHEN** the user ticks two calendars on the screen
- **THEN** both are alarm calendars
- **AND** each ticked row has a `surfaceContainer` background

#### Scenario: Calendar hidden in a calendar app
- **WHEN** a calendar is hidden in the user's calendar app
- **THEN** it is still listed and can be ticked

### Requirement: Warning lead text
The screen SHALL warn, under the top bar, that every timed event in a ticked calendar rings, with the lead "Every timed event in the ticked calendars rings at its start time. Don't tick a calendar you use for anything else: every meeting in it would ring too. A calendar hidden in a calendar app still rings. No other calendar is read."

#### Scenario: Screen opened
- **WHEN** the user opens "Alarm calendars"
- **THEN** the lead text is shown above the calendars

### Requirement: Calendars grouped by account
The calendars SHALL be grouped by account, each group under the account name as a header in `primary` (for example "DAVx⁵ · me@cloud.example" or "On this phone"). Each row SHALL be a checkbox, the calendar's own colour as a 12 dp square, and the calendar's name.

A calendar without a colour leaves the square's place empty, so that the names line up.

#### Scenario: Calendar with a colour
- **WHEN** a calendar has a colour
- **THEN** its row shows that colour as a 12 dp square between the checkbox and the name

#### Scenario: Calendar without a colour
- **WHEN** a calendar has no colour
- **THEN** its row leaves the square's place empty
- **AND** its name lines up with the names of the other rows

### Requirement: Chosen calendars that are gone
A chosen calendar that is no longer on the phone SHALL be listed, so that it can be unticked: after the other groups, under the header "No longer on this phone", one ticked row each with the text "Missing calendar. Untick it to carry on". Their names are not known any more.

The group SHALL NOT be shown while there are no calendars to list, because a missing permission looks the same.

#### Scenario: A chosen calendar was removed
- **WHEN** a ticked calendar is no longer on the phone and other calendars are listed
- **THEN** a group "No longer on this phone" follows the other groups
- **AND** it has one ticked row "Missing calendar. Untick it to carry on" for that calendar

#### Scenario: Unticking a missing calendar
- **WHEN** the user unticks a row "Missing calendar. Untick it to carry on"
- **THEN** that calendar is no longer one of the chosen alarm calendars

#### Scenario: Nothing to list
- **WHEN** there are no calendars to list, for example because the calendar permission is missing
- **THEN** the group "No longer on this phone" is not shown

### Requirement: No calendar chosen banner
While no calendar is ticked, the screen SHALL show an `errorContainer` banner: "No calendar chosen. Until you choose one, no alarm rings.", with "No calendar chosen." in bold.

#### Scenario: Last calendar unticked
- **WHEN** the user unticks the last ticked calendar
- **THEN** the banner "No calendar chosen. Until you choose one, no alarm rings." is shown

### Requirement: No calendars on the phone
When the phone has no calendars, the screen SHALL show the title "No calendars on this phone" and the body "Sync one from your Nextcloud with an app such as DAVx⁵, or create a local calendar in your calendar app. Then come back here."

#### Scenario: Phone without calendars
- **WHEN** the screen is opened on a phone without calendars
- **THEN** it shows "No calendars on this phone" with the body that explains how to add one

### Requirement: A change asks for a new plan
Every change of the ticked calendars SHALL send `ReplanRequested` to the planner (see `planner-state-machine`).

#### Scenario: Calendar ticked
- **WHEN** the user ticks or unticks a calendar
- **THEN** `ReplanRequested` is sent
