# alarm-ringing Specification

## Purpose
How a planned alarm reaches the user: how it is registered with Android, how its notification, screen, sound, vibration and volume come up and go away, how long it rings, and how it behaves with several alarms, late alarms, background audio limits and phone calls. Which sound plays is in `alarm-sound`; failures and restarts are in `alarm-reliability`; the states themselves are in `alarm-state-machine`.

## Requirements

### Requirement: Exact alarms with setAlarmClock
Every alarm SHALL be registered with `AlarmManager.setAlarmClock()`, which is exact, works in Doze and shows the alarm in the system UI. The app SHALL hold `USE_EXACT_ALARM`, which is allowed for alarm clock apps and cannot be revoked by the user.

#### Scenario: Alarm registered while the phone dozes
- **WHEN** an alarm is registered and the phone is in Doze at its trigger time
- **THEN** the alarm fires at its exact time
- **AND** the system UI shows it as the next alarm clock

#### Scenario: No exact alarm permission to ask for
- **WHEN** the app is installed
- **THEN** it holds `USE_EXACT_ALARM` without asking the user, and the user cannot revoke it

### Requirement: Foreground services for ringing and wake-up audio
The service that rings alarms SHALL be a foreground service of type `systemExempted`, which is allowed for apps holding `USE_EXACT_ALARM`. The service that plays the wake-up automation SHALL be a foreground service of type `mediaPlayback` with a `MediaSession`, so that the news can be controlled from the lock screen.

#### Scenario: Alarm service type
- **WHEN** an alarm rings
- **THEN** its foreground service runs with type `systemExempted`

#### Scenario: News controlled from the lock screen
- **WHEN** the wake-up automation plays the news while the phone is locked
- **THEN** its `mediaPlayback` service exposes a `MediaSession` whose controls work from the lock screen

### Requirement: Full-screen alarm with heads-up fallback
A ringing alarm SHALL show its alarm screen through a full-screen intent notification, which requires `USE_FULL_SCREEN_INTENT`. Onboarding checks `NotificationManager.canUseFullScreenIntent()` (see `onboarding-screen`). If full-screen intents are denied, the alarm SHALL still ring, shown as a heads-up notification.

#### Scenario: Full-screen intent allowed
- **WHEN** an alarm starts ringing and the app may use full-screen intents
- **THEN** the alarm screen opens through the full-screen intent of its notification

#### Scenario: Full-screen intent denied
- **WHEN** an alarm starts ringing and full-screen intents are denied
- **THEN** the alarm rings as usual
- **AND** it is shown as a heads-up notification

### Requirement: Ringing alarm reachable with notifications off
While an alarm rings, opening the app SHALL show the alarm screen, and the home and diagnostics screens SHALL warn while notifications are off. Without notifications a ringing alarm is invisible and has no buttons, as its screen is delivered by a notification and Android does not let an app in the background open an activity; the user can turn notifications off at any time, also after setup.

#### Scenario: App opened during a ringing alarm
- **WHEN** an alarm rings and the user opens the app
- **THEN** the app shows the alarm screen

#### Scenario: Notifications turned off after setup
- **WHEN** the user turns off the app's notifications after onboarding
- **THEN** the home screen and the diagnostics screen warn about it while they stay off

### Requirement: Swiped alarm notification comes back
The notification of a ringing alarm SHALL be posted again whenever the user swipes it away, for as long as the alarm rings. `setOngoing` does not stop the user from swiping away the notification of a foreground service while the phone is unlocked (Android 14 and later), so the notification has a delete intent that posts it again.

#### Scenario: User swipes the alarm notification
- **WHEN** an alarm rings, the phone is unlocked and the user swipes its notification away
- **THEN** the notification is posted again

### Requirement: Alarm service and wake lock while alarms ring
While any alarm rings, the alarm foreground service SHALL keep the app's process alive and hold the first ringing alarm's notification; the other ringing alarms' notifications SHALL be posted as usual. A partial wake lock SHALL be held while alarms ring, so that the ramp and the ring timeout run with the screen off. The sound, the vibration and the shared ring timeout run in the app's process.

#### Scenario: Screen off while ringing
- **WHEN** an alarm with a ramp rings and the screen is off
- **THEN** the ramp and the ring timeout keep running, because a partial wake lock is held

#### Scenario: Second alarm's notification
- **WHEN** a second alarm starts ringing while the first one rings
- **THEN** the service keeps holding the first alarm's notification
- **AND** the second alarm's notification is posted as usual

### Requirement: Order when an alarm starts
When an alarm starts ringing, the app SHALL first take the wake lock, start the ring timeout and the vibration; then post the notification at once and start the service, which takes the notification over; the sound SHALL come last. Preparing a sound blocks and can hang on a content provider, so nothing about the sound SHALL hold up what comes before it or the handling of other alarm events. Each sound source is prepared on a thread of its own (time limit in `alarm-sound`).

#### Scenario: Sound provider hangs
- **WHEN** an alarm starts and preparing its sound hangs
- **THEN** the wake lock, ring timeout, vibration, notification and service are already in place
- **AND** Dismiss and Snooze still work

### Requirement: Alarm audio passes Do Not Disturb
Alarm audio SHALL use `AudioAttributes.USAGE_ALARM`, so that it passes Do Not Disturb.

#### Scenario: Do Not Disturb on
- **WHEN** an alarm rings while Do Not Disturb is on
- **THEN** its sound is heard

### Requirement: Player gain and volume ramp
The player's own gain SHALL be 1. Without a ramp (the default) that gain SHALL apply straight away. With a ramp, the gain SHALL rise from 0 to 1 over the configured ramp duration, or over the ring timeout if that is shorter, so that the alarm reaches its full level while it rings. The stored settings stay as they are; only the duration used while ringing is shortened.

#### Scenario: No ramp
- **WHEN** an alarm without a ramp starts its sound
- **THEN** it plays at gain 1 at once

#### Scenario: Ramp shorter than the ring timeout
- **WHEN** an alarm with a 60 second ramp and a 3 minute ring timeout starts its sound
- **THEN** the gain rises from 0 to 1 over 60 seconds

#### Scenario: Ramp longer than the ring timeout
- **WHEN** an alarm's ramp is longer than its ring timeout
- **THEN** the gain rises from 0 to 1 over the ring timeout
- **AND** the stored ramp setting is not changed

### Requirement: Maximum volume sets the phone's alarm volume
A maximum volume SHALL set the phone's alarm volume (`STREAM_ALARM`) while the alarm rings, so it can make an alarm louder as well as quieter. It SHALL be set just before the sound starts, rounded to a step of the stream, and at least the stream's lowest step that can be heard.

#### Scenario: Maximum volume set
- **WHEN** an alarm with a maximum volume starts its sound
- **THEN** the alarm stream is set to that volume, rounded to a step of the stream and at least its lowest audible step

### Requirement: Maximum volume not set or 0
A maximum volume of "Not set" (`maxVolume = null`) SHALL never touch the phone's alarm stream. A maximum volume of 0 SHALL never touch the stream either, and the player's gain SHALL then be 0. No setting offers 0; it is how the silent device tests stay silent with someone asleep next to the phone, so it must not change the phone's volume.

#### Scenario: Maximum volume not set
- **WHEN** an alarm whose maximum volume is "Not set" rings
- **THEN** the alarm stream keeps the level the user set

#### Scenario: Maximum volume 0
- **WHEN** an alarm with `maxVolume = 0` rings
- **THEN** the alarm stream is not touched
- **AND** the player's gain is 0

### Requirement: User's alarm volume comes back
When no alarm rings any more, however it ended (Dismiss, Snooze, timeout, hard limit or emergency), the phone's alarm volume from before the alarm SHALL be put back. That volume SHALL be stored in device-protected storage before the stream changes, and only if none is stored yet, so that an alarm that joins, or one rung again after a crash, does not store the raised level as the user's. How a volume left raised is put back after a reboot or a failed restore is in `alarm-reliability`.

#### Scenario: Alarm dismissed
- **WHEN** an alarm with a maximum volume rang and the user dismisses it
- **THEN** the alarm stream goes back to the stored volume from before the alarm

#### Scenario: Second alarm joins
- **WHEN** a second alarm joins a ringing alarm that already raised the stream
- **THEN** the stored volume is not overwritten

### Requirement: Volume changes while alarms ring
If the user changes the alarm volume while an alarm rings, the volume from before the alarm SHALL still come back. If the volume settings differ between several ringing alarms, the first alarm's level SHALL stay, as with its sound. A volume that cannot be set or stored SHALL be logged, and the alarm SHALL ring anyway.

#### Scenario: Different maximum volumes
- **WHEN** a second alarm with another maximum volume joins a ringing alarm
- **THEN** the first alarm's level stays

#### Scenario: User changes the volume while ringing
- **WHEN** the user changes the alarm volume while an alarm rings and the alarm then ends
- **THEN** the volume from before the alarm comes back

#### Scenario: Volume cannot be set or stored
- **WHEN** setting or storing the volume fails, for example with a `SecurityException`
- **THEN** the failure is logged
- **AND** the alarm rings anyway

### Requirement: One alarm event at a time
Alarm events SHALL be handled one at a time, so that events from the system, the user, the ring timeout, the recovery sweep and the planner cannot overwrite each other's state. The effects of an event run while it is handled; anything that reports back as a new event (such as the wake-up automation) SHALL do so after that handling, never from within it.

#### Scenario: Dismiss and ring timeout at the same moment
- **WHEN** the user taps Dismiss while the ring timeout of the same alarm expires
- **THEN** one event is handled completely before the other starts
- **AND** neither overwrites the state the other one stored

### Requirement: Ring timeout and automatic snooze
An alarm SHALL ring for the ring timeout (`ringTimeoutMinutes`, default 3) and SHALL then be snoozed automatically. If it times out again after that automatic snooze, the app SHALL give up and post an "alarm not answered" notification. The user SHALL be able to snooze any number of times; the snooze length is `snoozeMinutes` (default 10). Both are configurable (see `alarm-settings-screen`).

#### Scenario: First timeout
- **WHEN** an alarm rings for its ring timeout without an answer
- **THEN** it is snoozed for the snooze length

#### Scenario: Timeout after the automatic snooze
- **WHEN** an alarm that was snoozed automatically times out again
- **THEN** it stops ringing for good
- **AND** an "alarm not answered" notification is posted

#### Scenario: Repeated user snoozes
- **WHEN** the user snoozes the same alarm several times
- **THEN** each snooze lasts the snooze length and the alarm rings again after it

### Requirement: Dismiss means stop
Dismiss SHALL stop the sound immediately. There SHALL be no dismiss challenge (puzzle, shake).

#### Scenario: Dismiss tapped
- **WHEN** the user taps Dismiss on a ringing alarm
- **THEN** the sound stops at once, without any challenge

### Requirement: Several alarms at once
Alarms SHALL never be delayed. All alarms use the same sound, so an alarm that fires while another one rings SHALL join the running alarm service: the sound simply continues, the ring timeout restarts, the new alarm gets its own notification and is listed on the alarm screen. Snooze and Dismiss on the alarm screen and on an alarm's notification SHALL apply to all ringing alarms, and the wake-up automation speaks all their titles.

#### Scenario: Alarm fires during another
- **WHEN** an alarm fires while another alarm rings
- **THEN** the sound continues without a break
- **AND** the ring timeout restarts
- **AND** the new alarm gets its own notification and appears on the alarm screen

#### Scenario: Dismiss with two ringing alarms
- **WHEN** two alarms ring and the user taps Dismiss on one alarm's notification
- **THEN** both alarms are dismissed
- **AND** the wake-up automation speaks both titles

### Requirement: Several alarms with different snapshots
If the settings changed between two ringing alarms, so that their snapshots differ, the sound and its volume SHALL stay those of the alarm that started it, the phone SHALL vibrate while any ringing alarm asks for it, and the ring timeout SHALL be the longest one.

#### Scenario: Different snapshots
- **WHEN** a second alarm with a different sound, volume, vibration and ring timeout joins a ringing alarm
- **THEN** the first alarm's sound and volume stay
- **AND** the phone vibrates if either alarm asks for vibration
- **AND** the longer ring timeout applies

### Requirement: Late alarms
If the phone was off at the alarm time, the alarm SHALL be detected as overdue at boot. If it is at most 60 minutes late, it SHALL ring, with a "late alarm" notification if it is more than 1 minute late; otherwise it SHALL NOT ring and a "missed alarm" notification SHALL be posted. The transitions are in `alarm-state-machine`.

#### Scenario: Phone back on within 60 minutes
- **WHEN** the phone boots 20 minutes after an alarm's time
- **THEN** the alarm rings
- **AND** a "late alarm" notification is posted

#### Scenario: Phone back on after more than 60 minutes
- **WHEN** the phone boots more than 60 minutes after an alarm's time
- **THEN** the alarm does not ring
- **AND** a "missed alarm" notification is posted

#### Scenario: Less than a minute late
- **WHEN** an alarm starts 40 seconds after its time
- **THEN** the alarm rings without a "late alarm" notification

### Requirement: Lateness recorded for the history
How late an alarm rang SHALL be stored in `lateBy` for the history. Only a start that gets the "late alarm" notification SHALL record it, so an alarm that rang late stays late through an on-time snooze, and an alarm rung again after a crash does not seem late.

#### Scenario: Late start recorded
- **WHEN** an alarm starts late and gets the "late alarm" notification
- **THEN** how late it rang is stored in `lateBy`

#### Scenario: Late alarm snoozed
- **WHEN** an alarm that rang late is snoozed and rings on time at the end of the snooze
- **THEN** its stored `lateBy` stays as it was

#### Scenario: Alarm rung again after a crash
- **WHEN** an alarm is rung again after a crash
- **THEN** its `lateBy` is not changed, so it does not seem late

### Requirement: Reporting notifications stay
When an alarm ends, its "Alarm" and "Snoozed" notifications SHALL go, but "late alarm", "missed alarm" and "alarm not answered" SHALL remain until the user clears them. Their "Open history" action SHALL open the app until the history (screen 7) exists. "Missed alarm" and "alarm not answered" SHALL name the time of the event, taken from the alarm's own key, because a snooze moves the trigger time. The wording of all notifications is in `notifications`.

#### Scenario: Alarm ends after ringing late
- **WHEN** an alarm that rang late is dismissed
- **THEN** its "Alarm" notification goes
- **AND** its "late alarm" notification stays until the user clears it

#### Scenario: Unanswered after a snooze
- **WHEN** an alarm for 06:30 is snoozed automatically and then not answered
- **THEN** the "alarm not answered" notification names 06:30, not the time the snooze ended

#### Scenario: Open history
- **WHEN** the user taps "Open history" on a reporting notification while the history screen does not exist
- **THEN** the app opens

### Requirement: Alarm sound needs a running foreground service
Alarm sound SHALL be played while the alarm foreground service runs. Android 17 hardens background audio: audio is silenced with no error of any kind unless the app has a visible activity or runs a foreground service. An app targeting API 37 also needs that service to have while-in-use capability, which a service started from the background usually does not get; this is waived for `USAGE_ALARM` streams if the app holds the exact alarm permission, which `USE_EXACT_ALARM` gives.

#### Scenario: Alarm rings with the screen off
- **WHEN** an alarm rings while no activity of the app is visible
- **THEN** its sound plays while the alarm foreground service runs, so Android does not silence it

### Requirement: Alarm service stops only when no alarm is left
The alarm foreground service SHALL stop only when no alarm is left, so that it runs for as long as the sound plays.

#### Scenario: Last alarm ends
- **WHEN** the last ringing alarm is dismissed, snoozed or ends
- **THEN** the sound stops and only then does the alarm service stop

#### Scenario: One of two alarms ends
- **WHEN** two alarms ring and only one of them leaves the ringing
- **THEN** the alarm service keeps running

### Requirement: Other audio does not rely on the alarm waiver
Audio other than alarms SHALL NOT rely on the waiver for `USAGE_ALARM`. The wake-up automation is media, without the waiver (see `wake-up-automation`). Test playback on the news screen only runs while that screen can be seen, so the visible activity covers it (see `news-screen`); the same holds for the sound preview (see `alarm-sound`).

#### Scenario: Test playback on the news screen
- **WHEN** the user tests a feed on the news screen
- **THEN** it plays while the screen is visible, without a foreground service

### Requirement: Sound waits for the foreground service
The sound SHALL wait for the alarm service to be in the foreground, for at most 3 seconds. After that it SHALL play anyway, as a chance of sound beats none, and this SHALL be logged.

#### Scenario: Service settles quickly
- **WHEN** the service goes into the foreground within 3 seconds
- **THEN** the sound starts right after that

#### Scenario: Service slow to settle
- **WHEN** the service is not in the foreground after 3 seconds
- **THEN** the sound plays anyway
- **AND** the delay is logged

### Requirement: Alarm rings when Android refuses the service
If Android refuses to start the alarm service, the sound SHALL play anyway, although it is likely silenced. There is no way to tell, so this SHALL be logged, the alarm's notifications SHALL be posted as usual, and so SHALL the "This alarm may be silent" notification, which goes when a service does come up. The alarm screen SHALL try to start the service again when it comes up.

#### Scenario: Service refused
- **WHEN** an alarm starts and Android refuses its foreground service
- **THEN** the sound plays anyway and this is logged
- **AND** the alarm's notifications and the "This alarm may be silent" notification are posted

#### Scenario: Alarm screen brings the service up
- **WHEN** the service was refused and the alarm screen then comes up
- **THEN** the alarm screen starts the service again
- **AND** once the service is up, the "This alarm may be silent" notification goes

### Requirement: Alarm volume changes need the service
The alarm stream volume SHALL be set once the service has settled in the foreground and SHALL be put back before the service stops, because without a foreground service Android ignores a change of the stream volume with no error. After each change the stream SHALL be read back, and a change that had no effect SHALL be logged. If putting the volume back had no effect, the stored volume SHALL be kept and putting it back tried again (see `alarm-reliability`).

#### Scenario: Volume change ignored
- **WHEN** the alarm stream is set and reading it back shows no change
- **THEN** this is logged and the alarm rings anyway

#### Scenario: Restore ignored
- **WHEN** putting the user's volume back has no effect
- **THEN** the stored volume is kept for a later attempt

### Requirement: Audio focus for alarms
An alarm SHALL take the audio focus for a moment (`USAGE_ALARM`, `AUDIOFOCUS_GAIN_TRANSIENT`), asked for just before the sound starts, so that other audio pauses and goes on by itself afterwards, and SHALL give it up when no alarm rings any more. Without a service Android answers `AUDIOFOCUS_REQUEST_FAILED`, which is why the request waits for the service. A focus request that fails, is denied or is lost SHALL never stop the sound; without focus the alarm plays anyway and other audio goes on.

#### Scenario: Music playing when an alarm rings
- **WHEN** music plays and an alarm starts its sound
- **THEN** the alarm takes transient focus and the music pauses
- **AND** the music goes on by itself after the last alarm stops ringing

#### Scenario: Focus refused
- **WHEN** the focus request fails or is denied
- **THEN** the alarm sound plays anyway and the other audio goes on

#### Scenario: Focus lost
- **WHEN** another app takes the focus while an alarm rings
- **THEN** the alarm sound keeps playing

### Requirement: What counts as a call
A call SHALL be detected from the audio mode: `MODE_IN_CALL` and `MODE_IN_COMMUNICATION` count as a call. This needs no permission and covers internet calls too, so the app SHALL NOT ask for `READ_PHONE_STATE`. The same rule applies to wake-up audio (see `wake-up-automation`) and the sound preview (see `alarm-sound`).

#### Scenario: Phone call in progress
- **WHEN** the audio mode is `MODE_IN_CALL` or `MODE_IN_COMMUNICATION`
- **THEN** a call is active

### Requirement: Audio modes that are no call
A phone that only rings (`MODE_RINGTONE`) SHALL NOT count as a call, as nobody talks yet and a call that nobody answers must not keep an alarm quiet; if the call is answered, the mode changes. `MODE_CALL_SCREENING` SHALL NOT count either, as Android lets other audio go on during it.

#### Scenario: Incoming call ringing
- **WHEN** the audio mode is `MODE_RINGTONE`
- **THEN** no call is active

#### Scenario: Call screening
- **WHEN** the audio mode is `MODE_CALL_SCREENING`
- **THEN** no call is active

### Requirement: Unknown audio mode means no call
If the audio mode is unknown or the check throws, there SHALL be no call, so that the alarm rings. A mode that an app leaves set after its call ends, which would be that app's bug, keeps alarms without sound until that app's process ends.

#### Scenario: Mode unknown
- **WHEN** the audio mode is unknown or reading it throws
- **THEN** no call is active

### Requirement: Alarms during a call
An alarm SHALL NOT talk over a call: during a call it SHALL make no sound and SHALL vibrate, even with vibration off in the settings. The timeout and everything else work as normal. An alarm that rings through a whole call has not changed the stream and asked for no focus.

#### Scenario: Alarm starts during a call
- **WHEN** an alarm with vibration off starts ringing during a call
- **THEN** it makes no sound and vibrates
- **AND** it neither changes the stream nor asks for focus

#### Scenario: Timeout during a call
- **WHEN** the ring timeout expires while the alarm vibrates during a call
- **THEN** the alarm is snoozed or given up as without a call

#### Scenario: Whole ring during a call
- **WHEN** an alarm rings and ends entirely during a call
- **THEN** it never changed the alarm stream and never asked for focus

### Requirement: Call starts or ends while an alarm rings
When a call starts while an alarm sounds, the sound SHALL stop and the focus SHALL go. When the call ends, the sound SHALL start from the beginning, with its ramp if it has one, and the vibration SHALL follow the setting again. The stream SHALL keep its level until no alarm rings.

```mermaid
stateDiagram-v2
    [*] --> Sounding: rings, no call
    [*] --> Vibrating: rings, in a call
    Sounding --> Vibrating: call starts
    Vibrating --> Sounding: call ends
    Sounding --> [*]: Dismiss, Snooze, timeout, hard limit
    Vibrating --> [*]: Dismiss, Snooze, timeout, hard limit
```

#### Scenario: Call starts while sounding
- **WHEN** a call starts while an alarm sounds
- **THEN** the sound stops, the focus goes and the alarm vibrates
- **AND** the stream keeps its level

#### Scenario: Call ends
- **WHEN** the call ends while the alarm still rings
- **THEN** the sound starts from the beginning, with its ramp if it has one
- **AND** the vibration follows the setting again

### Requirement: Missed call end is caught
While the sound waits for a call to end, the app SHALL react to Android's reports of mode changes and SHALL also check the mode itself every 5 seconds, because a missed end would be an alarm without sound.

#### Scenario: Mode change not reported
- **WHEN** a call ends and Android's report of the mode change is missed
- **THEN** the alarm's sound starts within 5 seconds

### Requirement: Silent alarm asks for no focus
A silent alarm (`maxVolume = 0`) SHALL ask for no audio focus. If it also says no vibration, it SHALL never vibrate, not even during a call, as the silent device tests run with someone asleep next to the phone.

#### Scenario: Silent alarm without vibration during a call
- **WHEN** an alarm with `maxVolume = 0` and vibration off rings during a call
- **THEN** it neither vibrates nor asks for focus

#### Scenario: Silent alarm without a call
- **WHEN** an alarm with `maxVolume = 0` rings with no call
- **THEN** it asks for no focus
