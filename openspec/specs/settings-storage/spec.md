# settings-storage Specification

## Purpose
This capability defines the principles every part of NextAlarm follows (fail-safe first, calendar only, self-contained alarms) and how the app stores its settings and alarm instances: what they hold, their defaults, where they live, and how stored data survives schema changes and app updates.

## Requirements

### Requirement: Fail-safe first
A failure, such as an unreadable calendar or a crash in planning, SHALL never remove an alarm; it can only keep the existing ones. If the calendar can't be read or planning fails, the alarms that are already planned ring anyway.

#### Scenario: Planning crashes
- **WHEN** a planning run crashes
- **THEN** every alarm that was planned before still rings

#### Scenario: Calendar unreadable
- **WHEN** the calendar cannot be read
- **THEN** no planned alarm is removed

### Requirement: Calendar only
Every timed event in the alarm calendars SHALL be an alarm, with no other criteria (no description format, no veto rules). The app has no alarm schedule of its own; regular alarms are recurring events. Alarms are set, moved and deleted only in the calendar app, and the app never adds or removes alarms on its own (see `alarm-calendars`).

#### Scenario: No alarm without an event
- **WHEN** the alarm calendars hold no timed event
- **THEN** the app has no alarm, and it offers no way to add one of its own

#### Scenario: Alarm removed only through the calendar
- **WHEN** an alarm is planned and its event stays in the calendar
- **THEN** the app does not remove the alarm on its own

### Requirement: Self-contained alarm snapshots
Every scheduled alarm SHALL store a snapshot of everything needed to ring: time, title, sound, vibration, snooze and wake-up settings. Ringing never depends on the calendar or the settings.

#### Scenario: Ringing before the first unlock
- **WHEN** an alarm fires after a reboot before the phone was unlocked, when the calendar provider cannot be read
- **THEN** it rings with the title, sound, vibration, snooze and wake-up settings of its snapshot

#### Scenario: Ringing reads only the snapshot
- **WHEN** an alarm rings
- **THEN** its title, sound, vibration, snooze and wake-up settings come from its snapshot, not from the calendar or the settings

### Requirement: Storage in device-protected storage
The settings, the alarm instances and the planner record SHALL be stored in one database in device-protected storage. The copies of chosen sound files are files and the saved alarm volume is a preference, both in device-protected storage too. This lets alarms ring and be restored before the first unlock after a reboot.

#### Scenario: Reboot before unlock
- **WHEN** the phone reboots and an alarm is due before the user unlocks it
- **THEN** the settings, the alarm instances, the copied sound file and the saved alarm volume can all be read

### Requirement: No backup
The app SHALL NOT take part in Android backup (`android:allowBackup="false"`): the alarms live in the calendar, and the few settings are quickly set again.

#### Scenario: Restoring a backup
- **WHEN** the user restores an Android backup onto a phone
- **THEN** NextAlarm's settings and alarm instances are not restored from it

### Requirement: No proprietary dependencies
The app SHALL use no proprietary dependencies, such as Google Play Services or Firebase. There is no app store distribution yet; if the app is published later, it will be on F-Droid, which this keeps possible.

#### Scenario: Dependencies
- **WHEN** a dependency is added to the app
- **THEN** it is not proprietary, so neither Google Play Services nor Firebase is used

### Requirement: English only
The user interface SHALL be in English only, with no translations.

#### Scenario: Phone in German
- **WHEN** the phone's language is German
- **THEN** the app's texts are in English

### Requirement: Stored data
The app SHALL store the settings and the alarm instances, each alarm instance with its own snapshot, as in this model. A plan entry is what a planning run makes before it creates or updates an alarm instance; it holds a key, a trigger time and a snapshot.

```mermaid
classDiagram
    class Settings {
        alarmCalendars: Set~CalendarId~
        sound: SoundRef
        vibrate: Boolean
        volumeRampSeconds: Int
        maxVolume: Float?
        ringTimeoutMinutes: Int
        snoozeMinutes: Int
        speakReason: Boolean
        news: NewsSource?
        weather: WeatherSource?
    }
    class PlanEntry {
        key: AlarmKey
        triggerAt: Instant
        snapshot: AlarmSnapshot
    }
    class AlarmInstance {
        id: Long
        key: AlarmKey
        triggerAt: Instant
        state: AlarmState
        snoozeCount: Int
        autoSnoozed: Boolean
        snapshot: AlarmSnapshot
        lateBy: Duration?
    }
    class AlarmSnapshot {
        reason: String?
        sound: SoundRef
        vibrate: Boolean
        volumeRampSeconds: Int
        maxVolume: Float?
        ringTimeoutMinutes: Int
        snoozeMinutes: Int
        speakReason: Boolean
        news: NewsSource?
        weather: WeatherSource?
    }
    class WeatherSource {
        placeName: String
        latitude: Double
        longitude: Double
        useCurrentLocation: Boolean
        language: String?
    }
    class NewsSource {
        type: NewsType
        url: String
        maxMinutes: Int
        title: String?
        pauseMillis: Int
        language: String?
    }
    AlarmInstance "1" *-- "1" AlarmSnapshot
    PlanEntry "1" *-- "1" AlarmSnapshot
    Settings "1" *-- "0..1" NewsSource
    AlarmSnapshot "1" *-- "0..1" NewsSource
    Settings "1" *-- "0..1" WeatherSource
    AlarmSnapshot "1" *-- "0..1" WeatherSource
    PlanEntry ..> AlarmInstance : creates / updates
```

#### Scenario: Snapshot taken from the settings
- **WHEN** a plan entry is made for an event titled "Gym"
- **THEN** its snapshot holds the reason "Gym" and the current sound, vibration, volume ramp, maximum volume, ring timeout, snooze length, spoken-title setting, news source and weather source

### Requirement: Stored settings
The settings SHALL hold the alarm calendars (any number), the sound, vibration, the volume ramp in seconds, an optional maximum volume, the ring timeout and the snooze length in minutes, whether the title is spoken (`speakReason`), an optional news source and an optional weather source.

#### Scenario: News turned off
- **WHEN** the user turns off the news
- **THEN** the settings hold no news source

### Requirement: Alarm snapshot
An alarm's snapshot SHALL hold its reason (the event title, if any) and a copy of every setting except the alarm calendars: sound, vibration, volume ramp, maximum volume, ring timeout, snooze length, `speakReason`, news source and weather source.

#### Scenario: Event without a title
- **WHEN** an alarm event has no title
- **THEN** the alarm's snapshot holds no reason

### Requirement: Stored alarm instance
An alarm instance SHALL hold its id, key, trigger time, state, snooze count, whether the current snooze was started by the ring timeout (`autoSnoozed`), its snapshot, and how late it rang (`lateBy`, stored when it rang late).

#### Scenario: Alarm rang late
- **WHEN** an alarm rang 20 minutes late
- **THEN** its stored instance holds a `lateBy` of 20 minutes

### Requirement: News and weather sources
A news source SHALL hold its type, its URL, its maximum duration in minutes, its optional title, the pause in milliseconds and an optional language. A weather source SHALL hold the place name, its latitude and longitude, whether the current location is used, and an optional language.

#### Scenario: Weather for the current location
- **WHEN** the user chooses the weather for the current location
- **THEN** the weather source holds `useCurrentLocation` as true

### Requirement: Default settings
Until the user changes them, the settings SHALL be: no alarm calendars, the phone's default alarm sound, no vibration, no volume ramp, the phone's alarm volume left as it is, a ring timeout of 3 minutes, a snooze of 10 minutes, no spoken title and no news.

#### Scenario: Fresh install
- **WHEN** the app is installed and nothing has been changed yet
- **THEN** no alarm calendar is chosen, the sound is the phone's default alarm sound, vibration is off, there is no volume ramp and no maximum volume
- **AND** the ring timeout is 3 minutes, the snooze is 10 minutes, the title is not spoken and there is no news source

### Requirement: Schema changes keep the stored data
Every version of the database schema SHALL be kept as the basis for migrations. Phones hold real data, so a schema change gets a new version with a real migration, never a destructive fallback.

#### Scenario: App update with a new schema
- **WHEN** the app is updated to a version with a new database schema
- **THEN** the stored settings and alarm instances are migrated and kept
- **AND** no stored data is dropped

### Requirement: Schema version 2
Version 2 of the schema SHALL add the nullable column `lateBy` (in milliseconds) to `alarm_instance`.

#### Scenario: Instance from before version 2
- **WHEN** an alarm instance stored before version 2 is migrated
- **THEN** its `lateBy` is empty

### Requirement: Schema version 3
Version 3 of the schema SHALL replace `alarmCalendarId` of `settings` with `alarmCalendarIds`, the sorted ids separated by commas (`3,9`), and empty if none is chosen. They stay in the single row of the settings, so that a choice is saved as one write. The migration keeps the chosen calendar.

#### Scenario: Migration to version 3
- **WHEN** a database of version 2 with the alarm calendar 3 is migrated
- **THEN** `alarmCalendarIds` is `3`

#### Scenario: Calendar choice saved as one write
- **WHEN** the user ticks the calendars 9 and 3
- **THEN** `alarmCalendarIds` in the single settings row becomes `3,9` in one write

#### Scenario: No calendar chosen
- **WHEN** no alarm calendar is chosen
- **THEN** `alarmCalendarIds` is empty

### Requirement: Schema version 4
Version 4 of the schema SHALL add the nullable columns `news_title`, `news_pauseMillis` and `news_language` to `settings` and `alarm_instance`. A news source stored before has none of them: no title, the default pause of 1 second, and the feed's own language.

#### Scenario: News source from before version 4
- **WHEN** a news source stored before version 4 is read
- **THEN** it has no title, a pause of 1 second and the feed's own language

### Requirement: Schema version 5
Version 5 of the schema SHALL add the nullable weather columns `weather_placeName`, `weather_latitude`, `weather_longitude`, `weather_useCurrentLocation` and `weather_language` to both tables (`settings` and `alarm_instance`). Nothing stored before has weather.

#### Scenario: Data from before version 5
- **WHEN** settings or alarm instances stored before version 5 are read
- **THEN** they have no weather source
