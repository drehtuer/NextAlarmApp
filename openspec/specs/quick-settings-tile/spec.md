# quick-settings-tile Specification

## Purpose
A read-only quick settings tile that answers "when does it ring?" from the notification shade by showing the next alarm. It offers nothing to switch; there is no home screen widget.

## Requirements

### Requirement: Read-only tile
The tile SHALL only show the next alarm and SHALL offer nothing to switch. It only reads the stored alarms and never changes them.

#### Scenario: Tile in the panel
- **WHEN** the user opens the quick settings panel
- **THEN** the tile shows the next alarm and has no on/off function

### Requirement: Tile states
The tile SHALL have two states:

| State | Label | Subtitle | Tile state |
| --- | --- | --- | --- |
| An alarm is waiting | "Next alarm" | The day and time of the "Next alarm" notification: "tomorrow 06:00" | Active |
| No alarm is waiting | "Next alarm" | "None in 48 hours" | Inactive |

#### Scenario: Alarm tomorrow
- **WHEN** the next alarm is tomorrow at 06:00
- **THEN** the tile is active with the label "Next alarm" and the subtitle "tomorrow 06:00"

#### Scenario: No alarm
- **WHEN** no alarm is waiting in the next 48 hours
- **THEN** the tile is inactive with the label "Next alarm" and the subtitle "None in 48 hours"

### Requirement: Subtitle wording
The subtitle SHALL use the same words as the title of the "Next alarm" notification, without its "Next alarm: " prefix: "today", "tomorrow" or the weekday, and a time with seconds only if they are not zero ("tomorrow 06:00:30"). A snoozed alarm counts, as it does for the notification. The event title SHALL be left out: a tile has no room for it, and it could be private.

#### Scenario: Time with seconds
- **WHEN** the next alarm is tomorrow at 06:00:30
- **THEN** the subtitle says "tomorrow 06:00:30"

#### Scenario: Snoozed alarm
- **WHEN** the only alarm is snoozed until 06:10 today
- **THEN** the tile is active and its subtitle says "today 06:10"

#### Scenario: No title
- **WHEN** the next alarm is "Flight to Hamburg" tomorrow at 06:00
- **THEN** the subtitle says "tomorrow 06:00", without the title

### Requirement: Tapping the tile
Tapping the tile SHALL open the app at home and close the panel, whichever state the tile is in.

#### Scenario: Tap without an alarm
- **WHEN** the tile says "None in 48 hours" and the user taps it
- **THEN** the app opens and the panel closes

### Requirement: Tile icon
The tile's icon SHALL be `ic_stat_alarm`. Android colours it for the tile state, so the tile has no colour of its own.

#### Scenario: Inactive tile
- **WHEN** the tile is inactive
- **THEN** Android colours `ic_stat_alarm` as for an inactive tile

### Requirement: Active tile
The tile SHALL be declared as an active tile (`android.service.quicksettings.ACTIVE_TILE`), because asking for a refresh (`TileService.requestListeningState`) has no effect on any other kind. Android then binds it when it is added, tapped or asked to refresh, and not each time the panel opens.

#### Scenario: Panel opened
- **WHEN** the user opens the panel and nothing has asked for a refresh
- **THEN** the tile shows what it showed before, without reading the alarms again

### Requirement: Refresh whenever the next alarm can change
Every path that can change the next alarm SHALL ask the tile to refresh, at the same point where the "Next alarm" notification is posted or removed. This includes planning runs, so the daily re-plan just after midnight and the re-plan after a clock or time zone change also bring "tomorrow" up to date.

```mermaid
sequenceDiagram
    participant E as Alarm or planner engine
    participant N as Next alarm notification
    participant S as System UI
    participant T as Tile
    E->>N: show the next alarm
    N->>N: post or remove the notification
    N->>S: ask the tile to refresh
    S->>T: start listening
    T->>T: read the alarms, decide what to say
    T->>S: update the tile
```

#### Scenario: Alarm dismissed
- **WHEN** the next alarm is dismissed
- **THEN** the tile is asked to refresh and shows the alarm after it, or "None in 48 hours"

#### Scenario: After midnight
- **WHEN** the daily re-plan runs just after midnight
- **THEN** an alarm that the tile showed as "tomorrow" is shown as "today"

#### Scenario: Time zone changed
- **WHEN** the phone's time zone changes and the re-plan runs
- **THEN** the tile is brought up to date

### Requirement: What can stay old
The tile's relative day SHALL only change when the tile is refreshed. So between midnight and the daily re-plan, or while planning runs fail, the tile can say "tomorrow" for an alarm that is now today. The time is still right, and the notification says the same.

#### Scenario: Planning fails after midnight
- **WHEN** planning runs fail after midnight and the next alarm is today at 06:00
- **THEN** the tile may still say "tomorrow 06:00", the same as the notification

### Requirement: Refresh on the alarm path
Asking the tile to refresh also runs on the alarm path, before the first unlock too. There it SHALL only make a call to the system that touches neither WorkManager nor storage, and SHALL catch any failure, so that it can never keep an alarm from ringing or from being stopped.

#### Scenario: Refresh fails while ringing
- **WHEN** an alarm starts to ring and the request to refresh the tile fails
- **THEN** the failure is caught and the alarm rings as normal

#### Scenario: Before the first unlock
- **WHEN** an alarm rings after a reboot before the first unlock
- **THEN** asking the tile to refresh uses neither WorkManager nor storage

### Requirement: Tile before the first unlock
The tile SHALL NOT be direct-boot aware: before the first unlock after a reboot it cannot start and does not show up. It is brought up to date by the re-plan after `BOOT_COMPLETED`.

#### Scenario: Reboot, then unlock
- **WHEN** the phone reboots and the user unlocks it
- **THEN** the tile shows up and is brought up to date by the re-plan after `BOOT_COMPLETED`

### Requirement: A failed read changes nothing
The tile runs in the process that rings alarms. A failure while it reads the alarms SHALL be caught, so that none reaches the main thread, and SHALL leave the tile showing what it did. The tile SHALL never say "None in 48 hours" because a read failed.

#### Scenario: Database read fails
- **WHEN** the tile shows "tomorrow 06:00" and the next read of the alarms fails
- **THEN** the tile keeps showing "tomorrow 06:00"
- **AND** the process that rings alarms keeps running

### Requirement: Binding can start the process
When binding the tile starts the process that rings alarms, that process SHALL run the recovery sweep as any process start does (see `alarm-reliability`), and the sweep asks for one more refresh of the tile.

#### Scenario: Process started by the tile
- **WHEN** the system binds the tile while the app's process is not running
- **THEN** the process starts, the recovery sweep runs, and the tile is asked to refresh once more
