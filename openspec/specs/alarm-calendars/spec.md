# alarm-calendars Specification

## Purpose
NextAlarm takes its alarms from dedicated alarm calendars instead of an alarm schedule of its own: alarms are set, moved and deleted in the user's calendar app, and the app rings them. This capability defines which calendars are read, which of their events are alarms, and how the calendar relates to the app's own alarm store.

## Requirements

### Requirement: Calendar provider as the only source
The app SHALL read calendar data only from the Android calendar provider (`CalendarContract`). The provider is a local database on the phone; sync adapters such as DAVx⁵ and calendar apps such as aCalendar keep their copy of the events there. Planning therefore needs no network access and works with whatever was synced last.

#### Scenario: Planning without network
- **WHEN** the phone has no network access and a planning run starts
- **THEN** the run reads the events from the calendar provider as they were last synced
- **AND** it plans alarms from them without trying to reach any server

### Requirement: Any number of alarm calendars
The user SHALL be able to tick any number of the phone's calendars as alarm calendars, for example one for regular alarms that is hidden in the calendar app and one for special cases that stays visible. Any calendar works: a local one (e.g. aCalendar's "phone" calendars, which are never synced) or a Nextcloud / CalDAV calendar via DAVx⁵. The events of all other calendars are never read.

#### Scenario: Two alarm calendars
- **WHEN** the user has ticked a calendar for regular alarms and a second calendar for special cases
- **THEN** the timed events of both calendars become alarms

#### Scenario: Unticked calendar is not read
- **WHEN** a calendar on the phone is not ticked as an alarm calendar
- **THEN** none of its events are read and none of them rings

### Requirement: Hidden and visible calendars work the same
An alarm calendar SHALL ring whether a calendar app shows it or hides it. Hiding an alarm calendar in a calendar app must not silence its alarms, and its alarms still appear in the 48 h preview on the home screen (see `home-screen`). How the events of hidden calendars are read is in `alarm-planning`.

#### Scenario: Calendar hidden in the calendar app
- **WHEN** the user hides an alarm calendar in the calendar app
- **THEN** its timed events still ring as alarms
- **AND** they still appear in the 48 h preview on the home screen

### Requirement: Independence from Google
The app SHALL schedule its own alarms and SHALL NOT depend on Google: it does not read or create alarms in the Google Clock app, does not use calendar reminders (`CalendarContract.Reminders`) and does not need Google Play Services or any other Google service.

#### Scenario: No Google Clock alarms
- **WHEN** NextAlarm plans an alarm
- **THEN** it schedules the alarm itself and creates nothing in the Google Clock app
- **AND** it neither reads nor writes calendar reminders

### Requirement: Every timed event is an alarm
Every timed event in the alarm calendars SHALL be an alarm at the event's start time, with no other criteria: there is no description format and there are no veto rules. There is no alarm schedule inside the app; regular alarms are recurring events in an alarm calendar. To set an alarm, the user creates an event in an alarm calendar at the desired wake-up time.

#### Scenario: New event becomes an alarm
- **WHEN** the user creates a timed event at 06:30 in an alarm calendar
- **THEN** an alarm rings at 06:30

#### Scenario: Recurring event as a regular alarm
- **WHEN** an alarm calendar holds a recurring timed event every weekday at 06:30
- **THEN** every instance of it is an alarm

### Requirement: No vetoes, alarms are dropped in the calendar app
The app SHALL NOT have veto rules or any other way to suppress an alarm event. To drop an alarm (holiday, vacation), the user deletes the event or the affected instances of a recurring event in the calendar app; aCalendar, for example, can delete instances of a recurring event automatically while a parallel event exists.

#### Scenario: Holiday
- **WHEN** a recurring alarm event has an instance on a holiday and the user deletes that instance in the calendar app
- **THEN** no alarm rings on that day
- **AND** the other instances still ring

#### Scenario: Parallel event does not veto
- **WHEN** another event, such as a vacation, overlaps an alarm event in the alarm calendars
- **THEN** the alarm still rings, unless the alarm event or its instance was deleted

### Requirement: All-day and cancelled events are ignored
All-day events and cancelled events in the alarm calendars SHALL be ignored. All-day events have no wake-up time and are ignored silently.

#### Scenario: All-day event
- **WHEN** an alarm calendar holds an all-day event
- **THEN** no alarm is planned for it and no warning is shown

#### Scenario: Cancelled event
- **WHEN** an alarm calendar holds an event with the status cancelled
- **THEN** no alarm is planned for it

### Requirement: The title is the alarm's reason
An event's title SHALL be the alarm's reason: it is shown on the alarm screen and spoken after the alarm. The description and all other event fields are ignored. Sound, vibration, snooze and the wake-up automation are configured once in the app and apply to every alarm (see `alarm-sound`, `alarm-ringing` and `wake-up-automation`); an event cannot change them.

#### Scenario: Title shown and spoken
- **WHEN** an alarm from the event `Flight to Hamburg, leave at 6:15` rings and the user dismisses it with the spoken title turned on
- **THEN** the alarm screen shows `Flight to Hamburg, leave at 6:15`
- **AND** the title is spoken after the alarm

#### Scenario: Description ignored
- **WHEN** an alarm event has a description, a location or any other field besides its title and time
- **THEN** those fields have no effect on the alarm

### Requirement: No staleness check
The app SHALL NOT check whether a sync adapter synced recently, and SHALL NOT warn automatically about stale calendars. Newly synced events simply show up in the 48 h preview on the home screen; sync problems show in the sync app (see `alarm-planning`).

#### Scenario: Calendar not synced for days
- **WHEN** an alarm calendar's sync adapter has not synced for several days
- **THEN** the app plans from the events the provider has and shows no staleness warning

### Requirement: The calendar is the source of truth
The calendar SHALL be the source of truth for which alarms exist. The alarm database is not a copy of the calendar: it only holds state the calendar cannot hold, and every planning run rebuilds it from the calendar. Once planned, alarms are stored in the app's own database, so they ring even if the calendar provider becomes unavailable later.

#### Scenario: Calendar provider unavailable after planning
- **WHEN** an alarm has been planned and the calendar provider later cannot be read
- **THEN** the alarm still rings from the app's own database

#### Scenario: Calendar edited
- **WHEN** the user changes an alarm event in the calendar app
- **THEN** the next planning run rebuilds the alarm database from the calendar

### Requirement: What the alarm database holds
The alarm database SHALL hold only:

- the alarms registered with `AlarmManager` in the 48 h horizon. Android loses them on reboot and offers no API to list them, so they are needed to restore alarms before unlock and to cancel or move them on re-plan;
- the state of each alarm (`Scheduled`, `Snoozed`, snooze count), which must survive process death;
- the snapshot needed to ring before unlock, when the calendar provider cannot be read;
- the history of past alarms for diagnostics.

#### Scenario: Reboot before unlock
- **WHEN** the phone reboots and has not been unlocked yet
- **THEN** the alarms in the 48 h horizon are restored from the alarm database, with their state and snapshot

#### Scenario: Re-plan moves an alarm
- **WHEN** a planning run has to cancel or move a registered alarm
- **THEN** it finds the alarm in the alarm database, since Android offers no API to list registered alarms

### Requirement: The database is stale only before the first unlock
The alarm database SHALL only be able to be stale before the first unlock after a reboot, when the calendar cannot be read anyway. Every calendar change triggers a re-plan (see `planning-triggers`), which brings it back in line.

#### Scenario: Before the first unlock
- **WHEN** the phone has rebooted and has not been unlocked yet
- **THEN** the alarms ring as last planned, because the calendar cannot be read

#### Scenario: Calendar change
- **WHEN** the calendar changes
- **THEN** a re-plan brings the alarm database back in line with it

### Requirement: The calendar is the only store for future alarms
The app SHALL keep no copy of alarm events beyond the 48 h planning horizon. Those events stay in the calendar until a later planning run picks them up (see `alarm-planning`).

#### Scenario: Event next week
- **WHEN** an alarm calendar holds an event a week from now
- **THEN** the app stores nothing about it yet
- **AND** a planning run within 48 hours of its start plans it
