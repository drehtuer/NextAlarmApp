# settings-screen Specification

## Purpose
Screen 3, Settings: the entry point to all configuration, ending with an About section that gives the release version and a link to the source code. Text in quotes is the exact wording; examples assume that the last check was at 19:58.

## Requirements

### Requirement: Top bar and rows
The settings screen SHALL have a top bar with a back button and the title "Settings", followed by the rows "Alarm calendars", "Alarm settings", "Diagnostics & history" and "Run setup again", each with a title, a secondary line and a chevron.

#### Scenario: Back
- **WHEN** the user taps the back button
- **THEN** home shows again

### Requirement: Rows open their screens
"Alarm calendars" SHALL open screen 4 (`calendar-selection-screen`), "Alarm settings" screen 5 (`alarm-settings-screen`), "Diagnostics & history" screen 7 (`diagnostics-screen`), and "Run setup again" the onboarding, screen 1 (`onboarding-screen`).

#### Scenario: Alarm calendars tapped
- **WHEN** the user taps "Alarm calendars"
- **THEN** screen 4 opens

#### Scenario: Run setup again tapped
- **WHEN** the user taps "Run setup again"
- **THEN** onboarding opens

### Requirement: Alarm calendars secondary line
The secondary line of "Alarm calendars" SHALL sum up the chosen calendars the same way as "Calendar" on screen 7: one calendar with its account ("NextAlarm · DAVx⁵"), or "None chosen. Nothing rings" when none is chosen.

#### Scenario: One calendar
- **WHEN** the only alarm calendar is "NextAlarm" of the account DAVx⁵
- **THEN** the secondary line is "NextAlarm · DAVx⁵"

#### Scenario: No calendar
- **WHEN** no alarm calendar is chosen
- **THEN** the secondary line is "None chosen. Nothing rings"

### Requirement: Several alarm calendars in the secondary line
With several chosen calendars, the secondary line SHALL name them sorted by name, "2 calendars: NextAlarm, Special cases", and SHALL name at most three: "5 calendars: A, B, C and 2 more".

#### Scenario: Two calendars
- **WHEN** "Special cases" and "NextAlarm" are chosen
- **THEN** the secondary line is "2 calendars: NextAlarm, Special cases"

#### Scenario: Five calendars
- **WHEN** the calendars A, B, C, D and E are chosen
- **THEN** the secondary line is "5 calendars: A, B, C and 2 more"

### Requirement: Fixed secondary lines
The secondary line of "Alarm settings" SHALL be "Sound, snooze, speech and news", and that of "Run setup again" SHALL be "Explanation, permissions and calendars".

#### Scenario: Settings opened
- **WHEN** the settings screen shows
- **THEN** "Alarm settings" reads "Sound, snooze, speech and news" and "Run setup again" reads "Explanation, permissions and calendars"

### Requirement: Diagnostics secondary line
The secondary line of "Diagnostics & history" SHALL be "Last check 19:58 · all good" after a successful check, with the time of the last check, "Last check failed" after a failed one, and "Not checked yet" before the first finished check.

#### Scenario: Last check succeeded
- **WHEN** the last check, at 19:58, succeeded
- **THEN** the secondary line is "Last check 19:58 · all good"

#### Scenario: Last check failed
- **WHEN** the last check failed
- **THEN** the secondary line is "Last check failed"

#### Scenario: Fresh install
- **WHEN** no check has finished yet
- **THEN** the secondary line is "Not checked yet"

### Requirement: About section
The settings screen SHALL always end with a divider and a section headed "About", with the rows "Version" and "Source code".

The project owner requested that the version and a link to the source code are always there.

#### Scenario: Any state
- **WHEN** the settings screen shows, whatever the planner state
- **THEN** it ends with the About section

### Requirement: Version row
The "Version" row SHALL have "Free software, GPL-3.0" underneath and, as its value on the right, the app's version name followed by its build number, as in "0.1.0 (build 1)".

#### Scenario: First release
- **WHEN** the version name is 0.1.0 and the build number 1
- **THEN** the value reads "0.1.0 (build 1)"

### Requirement: Source code row
The "Source code" row SHALL have the link text "github.com/drehtuer/NextAlarmApp" underneath, in `primary` and underlined, with an external-link icon, and tapping the row SHALL open https://github.com/drehtuer/NextAlarmApp in the browser (`Intent.ACTION_VIEW`).

#### Scenario: Source code tapped
- **WHEN** the user taps the "Source code" row
- **THEN** https://github.com/drehtuer/NextAlarmApp opens in the browser
