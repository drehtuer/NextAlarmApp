# app-navigation Specification

## Purpose
How the screens of NextAlarm connect, what each screen is for and which state machine event it sends. The app has a small number of screens: most of the time the user only sees the home screen and the alarm screen, and everything else is configuration.

## Requirements

### Requirement: Screen graph
The app's screens SHALL be connected as in this graph.

```mermaid
flowchart TD
    Start([App start]) --> Check{Setup complete?}
    Check -- no --> Onb[1 Onboarding & permissions]
    Check -- yes --> Home[2 Home: upcoming alarms]
    Onb --> Home
    Home --> Settings[3 Settings]
    Settings --> Cal[4 Alarm calendars]
    Settings --> AlarmSet[5 Alarm settings]
    AlarmSet --> News[6 News source]
    AlarmSet --> Weather[6b Weather]
    Settings --> Diag[7 Diagnostics & history]
    Settings --> Onb
    Home -- fail-safe banner --> Diag
    Warn([Fail-safe, late, missed or not answered notification]) --> Diag

    Notif([Alarm fires]) --> Alarm[8 Alarm screen]
    Alarm --> Wake[9 Wake-up screen]
    Alarm --> SnoozeN([Snooze notification])
    SnoozeN --> Alarm
    SnoozeN --> Wake
```

#### Scenario: Settings leads to configuration
- **WHEN** the user is on screen 3
- **THEN** they can open screens 4, 5 and 7, and run onboarding (screen 1) again

#### Scenario: Alarm settings lead to news and weather
- **WHEN** the user is on screen 5
- **THEN** they can open screen 6 (news) and screen 6b (weather)

#### Scenario: Fail-safe banner
- **WHEN** the user taps the fail-safe banner's button on home
- **THEN** screen 7 opens

#### Scenario: Warning notification
- **WHEN** the user taps a fail-safe, late, missed or not answered notification
- **THEN** screen 7 opens

#### Scenario: Snooze notification
- **WHEN** an alarm has been snoozed from screen 8
- **THEN** the snooze notification leads either back to screen 8 or on to screen 9

### Requirement: Start destination
At app start the app SHALL open screen 1 (`onboarding-screen`) while setup is not complete, and screen 2 (`home-screen`) once it is; finishing onboarding leads to home.

#### Scenario: First start
- **WHEN** the app starts and setup has never been completed
- **THEN** screen 1 opens

#### Scenario: Later start
- **WHEN** the app starts and setup is complete
- **THEN** home opens

#### Scenario: Onboarding finished
- **WHEN** the user finishes onboarding
- **THEN** home opens

### Requirement: English only
The UI SHALL be in English only.

#### Scenario: German phone
- **WHEN** the phone's language is German
- **THEN** every screen still shows its English text

### Requirement: Screen 1 Onboarding & permissions
Screen 1 SHALL explain the app, ask for calendar read access, notifications and full-screen alarms, and have the user choose at least one alarm calendar, and completing it SHALL send `SetupCompleted`.

See `onboarding-screen`.

#### Scenario: Onboarding completes
- **WHEN** onboarding is completed
- **THEN** it sends `SetupCompleted` to the planner

### Requirement: Screen 2 Home
Screen 2 SHALL show the next alarm prominently and the alarms of the next 48 hours, read-only, together with the planner state; alarms are changed in the calendar app.

See `home-screen`.

#### Scenario: Planner in fail-safe
- **WHEN** the planner is in `FailSafe`
- **THEN** home shows it with a banner

### Requirement: Screen 3 Settings
Screen 3 SHALL be the entry point to all configuration and SHALL send no event of its own.

See `settings-screen`.

#### Scenario: Moving through the settings
- **WHEN** the user only moves through screen 3
- **THEN** no event is sent

### Requirement: Screen 4 Alarm calendars
Screen 4 SHALL let the user tick any number of the phone's calendars as alarm calendars, and every change SHALL send `ReplanRequested`.

See `calendar-selection-screen`.

#### Scenario: Calendar ticked
- **WHEN** the user ticks or unticks a calendar on screen 4
- **THEN** the screen sends `ReplanRequested`

### Requirement: Screen 5 Alarm settings
Screen 5 SHALL hold the settings that apply to every alarm, and every change SHALL send `ReplanRequested`.

See `alarm-settings-screen`.

#### Scenario: Setting changed
- **WHEN** the user changes a setting on screen 5
- **THEN** the screen sends `ReplanRequested`

### Requirement: Screen 6 News source
Screen 6 SHALL choose the RSS or podcast feed that plays after an alarm is dismissed, and every change SHALL send `ReplanRequested`.

See `news-screen`.

#### Scenario: Feed changed
- **WHEN** the user stores a feed or turns off news on screen 6
- **THEN** the screen sends `ReplanRequested`

### Requirement: Screen 6b Weather
Screen 6b SHALL choose the weather forecast that plays after an alarm is dismissed, and every change SHALL send `ReplanRequested`.

See `weather-screen`.

#### Scenario: Weather changed
- **WHEN** the user changes the place, the language or turns off weather on screen 6b
- **THEN** the screen sends `ReplanRequested`

### Requirement: Screen 7 Diagnostics & history
Screen 7 SHALL show the planner state, the last planning run and its error and the past alarms, read-only, except that its test alarm creates an alarm instance.

See `diagnostics-screen`.

#### Scenario: Diagnostics viewed
- **WHEN** the user views screen 7 without starting a test alarm
- **THEN** no event is sent and nothing changes

#### Scenario: Test alarm
- **WHEN** the user starts a test alarm on screen 7
- **THEN** an alarm instance is created

### Requirement: Screen 8 Alarm screen
Screen 8 SHALL show, full screen over the lock screen, the time and the titles of all ringing alarms with the buttons Snooze and Dismiss, which send `Snooze` and `Dismiss`.

See `alarm-screen`.

#### Scenario: Dismiss on the alarm screen
- **WHEN** the user taps Dismiss on screen 8
- **THEN** screen 8 sends `Dismiss`

#### Scenario: Snooze on the alarm screen
- **WHEN** the user taps Snooze on screen 8
- **THEN** screen 8 sends `Snooze`

### Requirement: Screen 9 Wake-up screen
Screen 9 SHALL show the event title and what is playing, with a Stop button that sends `StopWakeUp`; the wake-up is also controllable through the media notification.

See `wake-up-screen`.

#### Scenario: Stop on the wake-up screen
- **WHEN** the user taps Stop on screen 9
- **THEN** screen 9 sends `StopWakeUp`

### Requirement: Night screens over the lock screen
Screens 8 and 9 SHALL be separate activities that can be shown over the lock screen, also before the first unlock after a reboot, and neither SHALL require unlocking the phone.

See `wake-up-automation` for how the wake-up automation runs on the lock screen.

#### Scenario: Alarm after a reboot
- **WHEN** an alarm rings after a reboot and before the first unlock
- **THEN** screen 8 shows over the lock screen and works without unlocking

#### Scenario: Wake-up screen on a locked phone
- **WHEN** screen 9 opens while the phone is locked
- **THEN** it shows over the lock screen and works without unlocking

### Requirement: Night screens are reached from notifications
Screens 8 and 9 SHALL be reached from notifications, not from the in-app navigation; screen 9 follows when Dismiss on screen 8 starts the wake-up automation, and after a Dismiss on a notification the media notification opens it.

#### Scenario: Dismiss on screen 8 with wake-up automation
- **WHEN** Dismiss on screen 8 starts the wake-up automation
- **THEN** screen 9 follows

#### Scenario: Dismiss on a notification
- **WHEN** the user dismisses an alarm from its notification and the wake-up automation starts
- **THEN** screen 9 opens from the media notification

#### Scenario: In-app navigation
- **WHEN** the user moves through screens 1 to 7
- **THEN** none of them offers a way to screens 8 or 9

### Requirement: No widget, a read-only tile
The app SHALL NOT offer a home screen widget; a read-only quick settings tile shows the next alarm, and tapping it opens home.

See `quick-settings-tile`.

#### Scenario: Tile tapped
- **WHEN** the user taps the quick settings tile
- **THEN** home opens

#### Scenario: Widget picker
- **WHEN** the user looks for NextAlarm in the launcher's widget picker
- **THEN** NextAlarm offers no widget
