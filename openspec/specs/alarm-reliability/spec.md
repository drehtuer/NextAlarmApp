# alarm-reliability Specification

## Purpose
How alarms keep ringing and stay stoppable when things go wrong: a failing database, a reboot before the first unlock (direct boot), and a crash or reboot in the middle of an alarm, which the recovery sweep repairs. The worst failure of this app is an alarm that does not ring or cannot be stopped.

## Requirements

### Requirement: Ringing does not depend on the database
Ringing an alarm and stopping it SHALL NOT depend on the database working. A new alarm state SHALL still be stored first, so that a crash cannot lose it, but a failure to store it SHALL NOT keep an alarm from ringing or from being stopped.

#### Scenario: Database unavailable while an alarm fires
- **WHEN** an alarm fires and the database cannot be written
- **THEN** the alarm rings and can be stopped

### Requirement: Each alarm on its own
Every operation that handles several alarms (recovery, registering waiting alarms, sending alarms to ringing, the ring timeout, stopping the wake-up automation) SHALL handle every alarm it can, and each action of a transition SHALL run even if another one failed. The first failure SHALL be reported at the end, with the others attached to it. Only a cancellation SHALL end the loop at once.

#### Scenario: One alarm fails during recovery
- **WHEN** recovery handles three alarms and the second one fails
- **THEN** the first and the third alarm are still handled
- **AND** the failure is reported at the end

#### Scenario: One action of a transition fails
- **WHEN** one action of a transition fails
- **THEN** the other actions of that transition still run

#### Scenario: Several failures
- **WHEN** several alarms fail
- **THEN** the first failure is reported with the others attached to it

#### Scenario: Cancellation
- **WHEN** the operation is cancelled
- **THEN** it ends at once without handling the remaining alarms

### Requirement: Ringing alarms known without the database
The list of ringing alarms SHALL be kept in memory by the part that rings them, and alarm event handling SHALL go by that list before the stored state, so that an alarm rings and can be stopped whatever the database says. Sending alarms to ringing SHALL reach both the in-memory list and the stored state. The alarm screen SHALL go by the same list.

#### Scenario: Stored state disagrees
- **WHEN** an alarm rings but the database does not store it as `Ringing`
- **THEN** Dismiss and Snooze still stop it
- **AND** the alarm screen shows it

### Requirement: Failed write does not stop what the user asked for
If a new state cannot be stored, the actions of the transition SHALL still run, with two exceptions: `Remove` SHALL do nothing, so that a failure never removes an alarm; and `Dismiss` SHALL NOT start the wake-up automation, none of whose steps could be stored.

#### Scenario: Dismiss with a failing database
- **WHEN** the user dismisses a ringing alarm and the new state cannot be stored
- **THEN** the sound stops
- **AND** the wake-up automation does not start

#### Scenario: Remove with a failing database
- **WHEN** an alarm is to be removed and the new state cannot be stored
- **THEN** nothing happens and the alarm stays

### Requirement: Stored state behind after a failed write
After a failed write the stored state is behind, and the recovery sweep SHALL go by it: a dismissed alarm is then still stored as `Ringing`, so the sweep rings it again at the next process start if that is within 60 minutes. Ringing once too often is the better way round.

#### Scenario: Process restarts after the failed Dismiss
- **WHEN** the process starts again within 60 minutes of that alarm and it is still stored as `Ringing`
- **THEN** the recovery sweep rings it again

### Requirement: Emergency alarm when Fire fails
If handling an alarm's `Fire` throws, or has not finished after 10 seconds, and the alarm has not joined the ringing, the app SHALL ring an emergency alarm. It SHALL exist only in memory, under the alarm's id, and SHALL never be stored. It SHALL play the bundled sound at full level through the normal path, so the service comes first, and it SHALL vibrate.

#### Scenario: Fire throws
- **WHEN** handling `Fire` throws and the alarm has not joined the ringing
- **THEN** an emergency alarm rings the bundled sound at full level and vibrates
- **AND** nothing about it is stored

#### Scenario: Fire hangs
- **WHEN** handling `Fire` has not finished after 10 seconds and the alarm has not joined the ringing
- **THEN** an emergency alarm rings

#### Scenario: Fire fails after the alarm joined
- **WHEN** handling `Fire` throws but the alarm has already joined the ringing
- **THEN** no emergency alarm is started

### Requirement: Emergency alarm controls
An emergency alarm's notification and screen SHALL have the normal actions, which work without the database, as they go by the in-memory list of ringing alarms. Its one ring timeout SHALL end it. The wording of its notification is in `notifications`.

#### Scenario: Emergency alarm times out
- **WHEN** an emergency alarm reaches its ring timeout
- **THEN** it ends, without an automatic snooze

#### Scenario: Emergency alarm dismissed
- **WHEN** the user taps Dismiss on an emergency alarm while the database fails
- **THEN** it stops

### Requirement: Snoozing an emergency alarm
Snoozing an emergency alarm SHALL register the alarm with the system again and keep the snoozed alarm in memory, so that the Dismiss of its "Snoozed" notification cancels the registration and ends it, whatever the database says.

#### Scenario: Dismiss from the Snoozed notification
- **WHEN** an emergency alarm was snoozed and the user taps Dismiss on its "Snoozed" notification
- **THEN** the registration with the system is cancelled and the alarm ends, whatever the database says

### Requirement: End of an emergency snooze
At the end of an emergency alarm's snooze the stored alarm SHALL ring, as the database may work again. After a process restart the in-memory snoozed alarm is gone, and the alarm can be dismissed when it rings at the end of the snooze. The stored alarm stays as it was, so if the database works again by then, the recovery sweep rings it at the next process start, if that is within 60 minutes.

#### Scenario: End of the snooze
- **WHEN** the snooze of an emergency alarm ends
- **THEN** the stored alarm rings

#### Scenario: Process restarted during the snooze
- **WHEN** the process restarts while an emergency alarm is snoozed
- **THEN** the alarm rings at the end of the snooze and can be dismissed then

### Requirement: Hard limit on ringing
If alarms still ring 30 seconds after their ring timeout, for whichever reason, the ringing SHALL stop them on its own and post "An alarm was stopped". The limit SHALL be measured from the last alarm that joined, so that no alarm rings for less time than it should.

#### Scenario: Ring timeout not handled
- **WHEN** an alarm still rings 30 seconds after its ring timeout
- **THEN** it is stopped and "An alarm was stopped" is posted

#### Scenario: Another alarm joined
- **WHEN** a second alarm joined after the first one started
- **THEN** the 30 seconds are counted from the second alarm's ring timeout

### Requirement: Alarms ring before the first unlock
Alarms SHALL ring before the user first unlocks the phone after a reboot, because a Pixel installs system updates by rebooting at night, and until the unlock credential-encrypted storage and the calendar provider are not available. Every component on the alarm path SHALL therefore be `directBootAware`: the receivers of alarms and of alarm actions, the alarm service, the alarm screen, the wake-up service, the wake-up screen and a receiver of `LOCKED_BOOT_COMPLETED`.

#### Scenario: Reboot at night
- **WHEN** the phone reboots for a system update and is not unlocked before an alarm's time
- **THEN** the alarm rings and its alarm screen and wake-up automation work

### Requirement: Alarm data in device-protected storage
The alarm database SHALL live in device-protected storage, so that it can be read before the first unlock. The chosen alarm sound is a copy in device-protected storage, and the phone's default alarm sound, which is not readable before the first unlock, is played from its copy (see `alarm-sound`).

#### Scenario: Alarm database before the unlock
- **WHEN** the phone has rebooted and is not yet unlocked
- **THEN** the alarm database can be read and written

### Requirement: No WorkManager before the unlock
`WorkManager.getInstance` MUST NOT be called on any path that runs before the first unlock, because WorkManager keeps its database in credential-encrypted storage. Everything on the alarm path SHALL be built without WorkManager; planning SHALL build on the alarm path, never the other way round, and the application SHALL only hold a worker factory whose parts are created lazily.

#### Scenario: Alarm path before the unlock
- **WHEN** an alarm fires, rings, is snoozed or dismissed before the first unlock
- **THEN** WorkManager is never initialised

#### Scenario: Process start before the unlock
- **WHEN** the app's process starts before the first unlock
- **THEN** creating the application does not initialise WorkManager

### Requirement: Re-planning and the tile wait for the unlock
On `LOCKED_BOOT_COMPLETED` the recovery sweep SHALL run. Re-planning SHALL only start after `BOOT_COMPLETED`, when the user has unlocked. The quick settings tile SHALL NOT be `directBootAware`; it only shows up after the first unlock (see `quick-settings-tile`).

#### Scenario: Locked boot
- **WHEN** the phone has booted and is not yet unlocked
- **THEN** the recovery sweep has run, no re-planning has started and the tile is not shown

#### Scenario: First unlock
- **WHEN** the user unlocks the phone for the first time after the boot
- **THEN** re-planning starts

### Requirement: Recovery sweep
A recovery sweep SHALL run on `LOCKED_BOOT_COMPLETED` and at every process start, because a reboot or crash can interrupt an alarm at any point. The services run in the app's process, so at process start nothing is playing yet, and the persisted state says what should be.

#### Scenario: Process start
- **WHEN** the app's process starts for any reason
- **THEN** the recovery sweep runs

#### Scenario: Locked boot completed
- **WHEN** Android sends `LOCKED_BOOT_COMPLETED`
- **THEN** the recovery sweep runs

### Requirement: Sweep acts by persisted state
The recovery sweep SHALL act on each alarm by its persisted state:

| Persisted state | Sweep |
| --- | --- |
| `Scheduled`, `Snoozed` | Trigger in the future: register with `AlarmManager` again. Trigger reached: `Fire(lateBy)`. |
| `Ringing` | `Fire(lateBy)`: rings again, or becomes `Missed` if more than 60 minutes late. |
| `Announcing`, `NewsPlaying` | `StopWakeUp`: an interrupted wake-up automation is not resumed. |
| Terminal states | Nothing. |

#### Scenario: Scheduled alarm in the future
- **WHEN** the sweep finds a `Scheduled` or `Snoozed` alarm whose trigger is in the future
- **THEN** it registers the alarm with `AlarmManager` again

#### Scenario: Scheduled alarm whose trigger has passed
- **WHEN** the sweep finds a `Scheduled` or `Snoozed` alarm whose trigger has been reached
- **THEN** it sends `Fire(lateBy)`

#### Scenario: Ringing alarm within 60 minutes
- **WHEN** the sweep finds a `Ringing` alarm at most 60 minutes late
- **THEN** it sends `Fire(lateBy)` and the alarm rings again

#### Scenario: Ringing alarm more than 60 minutes late
- **WHEN** the sweep finds a `Ringing` alarm more than 60 minutes late
- **THEN** it sends `Fire(lateBy)` and the alarm becomes `Missed`

#### Scenario: Interrupted wake-up automation
- **WHEN** the sweep finds an alarm in `Announcing` or `NewsPlaying`
- **THEN** it sends `StopWakeUp` and the automation is not resumed

#### Scenario: Terminal state
- **WHEN** the sweep finds an alarm in a terminal state
- **THEN** it does nothing with it

### Requirement: Alarm service restarts after a crash
The alarm service SHALL be sticky, so that Android restarts the process after a crash during ringing. The wake-up service SHALL NOT be sticky, as an interrupted automation is not resumed.

#### Scenario: Crash while ringing
- **WHEN** the process crashes while an alarm rings
- **THEN** Android restarts the process and the recovery sweep rings the alarm again

#### Scenario: Crash during the wake-up automation
- **WHEN** the process crashes during the wake-up automation
- **THEN** the wake-up service is not restarted

### Requirement: Restarted service waits for the sweep
A restarted alarm service that comes up while the sweep is still running SHALL go into the foreground with its placeholder notification, as Android demands, but SHALL only stop if nothing rings once the sweep has finished. If the sweep rings an alarm, the running service SHALL take it over. Otherwise the sweep would have to start a service from the background, which is likely refused, and the sound would likely be silenced.

#### Scenario: Sweep rings an alarm
- **WHEN** the restarted service comes up during the sweep and the sweep rings an alarm
- **THEN** the running service takes the alarm over

#### Scenario: Sweep rings nothing
- **WHEN** the restarted service comes up during the sweep and nothing rings once the sweep has finished
- **THEN** the service stops

### Requirement: Raised alarm volume goes back
A phone alarm volume left raised SHALL go back at the end of the sweep, if nothing rings then, before the service can stop. After a crash, an alarm that rings again SHALL go on using the stored volume and store nothing new, so the user's volume stays the one that comes back.

#### Scenario: Crash with nothing ringing afterwards
- **WHEN** the sweep ends, nothing rings and a raised volume is stored
- **THEN** the stored volume is put back before the service can stop

#### Scenario: Crash and the alarm rings again
- **WHEN** an alarm rings again after a crash while a volume is stored
- **THEN** it does not store a new volume
- **AND** the volume from before the first ring comes back when it ends

### Requirement: Raised volume after a reboot
After a reboot the sweep has no service, so Android likely ignores putting the volume back; the stored volume SHALL then stay, and the next chance SHALL put it back: each time the app's main screen comes up, and at the end of the next alarm. Until then the alarm volume stays raised. Nothing else depends on it, and it is never lost.

#### Scenario: Restore ignored after a reboot
- **WHEN** the sweep after a reboot puts the volume back and Android ignores the change
- **THEN** the stored volume stays
- **AND** the app puts it back the next time its main screen comes up or the next alarm ends

### Requirement: Sweep is idempotent
Running the sweep twice SHALL be harmless, because every event is defined in every state (see `alarm-state-machine`).

#### Scenario: Sweep runs twice
- **WHEN** the sweep runs on `LOCKED_BOOT_COMPLETED` and again at the next process start
- **THEN** the second run does no harm, as every event it sends is defined in every state

### Requirement: Sweep reposts notifications
A reboot clears notifications as well, so the sweep SHALL also post the "Snoozed" notification of a snoozed alarm with a trigger in the future, as it is the only way to dismiss that alarm, and SHALL refresh the "Next alarm" notification.

#### Scenario: Reboot during a snooze
- **WHEN** the phone reboots while an alarm is snoozed until a time in the future
- **THEN** the sweep posts its "Snoozed" notification again
- **AND** refreshes the "Next alarm" notification
