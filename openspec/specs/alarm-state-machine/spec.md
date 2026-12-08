# alarm-state-machine Specification

## Purpose
The alarm state machine, one per alarm instance, tracks a single alarm from scheduling to the end of the wake-up automation: ringing, snoozing, dismissing, timing out, being missed or cancelled. Its transition table is the specification of every (state, event) pair.

## Requirements

### Requirement: No undefined transitions
Every (state, event) pair of the alarm state machine SHALL be defined. The transition requirements are the specification; the diagram only shows the transitions that change something.

- An entry "ignore" is a defined transition: the state stays the same, no action runs, and nothing is logged. It is used for events that are stale or not meaningful in that state.
- Guards (`[condition]`) always come with an `else` branch, so a guarded transition is also total.

#### Scenario: Ignored event
- **WHEN** an alarm machine receives an event whose entry for the current state is "ignore"
- **THEN** the state stays the same, no action runs, and nothing is logged

### Requirement: Persisted alarm state
The state of every alarm SHALL be persisted. After process death the state is read back and the machine continues; there is no implicit "unknown" state.

#### Scenario: Process death
- **WHEN** the app's process dies while an alarm is `Snoozed`
- **THEN** the alarm's state is read back as `Snoozed` and its machine continues from it

### Requirement: One alarm machine per alarm instance
Each alarm instance SHALL have its own alarm state machine, which tracks the alarm from scheduling to the end of the wake-up automation. Its states are `Scheduled`, `Ringing`, `Snoozed`, `Announcing`, `NewsPlaying`, `Done`, `Unanswered`, `Cancelled` and `Missed`; the last four are terminal. The machine runs the entry action of a state each time it enters it.

#### Scenario: Two alarm instances
- **WHEN** two alarms are planned
- **THEN** each has its own machine and state

### Requirement: Alarm and wake-up services
An alarm that rings SHALL join the alarm service, the one service that rings all ringing alarms together (see `alarm-ringing`); an alarm in the wake-up automation runs in the wake-up service (see `wake-up-automation`). Leaving a service means the alarm no longer takes part in it; the alarm service stops when no alarm rings.

#### Scenario: Last ringing alarm leaves
- **WHEN** the only ringing alarm leaves the alarm service
- **THEN** the alarm service stops

### Requirement: Scheduled state
`Scheduled` SHALL mean that the alarm waits for its trigger time. Its entry action registers the alarm with `AlarmManager.setAlarmClock()` at `triggerAt`.

#### Scenario: Entering Scheduled
- **WHEN** an alarm enters `Scheduled`
- **THEN** it is registered with `AlarmManager.setAlarmClock()` at its trigger time

### Requirement: Ringing state
`Ringing` SHALL mean that sound and vibration are active and the alarm screen is shown. Its entry action joins the alarm service (starting it if it is not running): it adds this alarm to the ringing alarms, posts its notification and restarts the shared ring timeout. If `lateBy > 1 min` and the alarm was not already ringing, it posts a "late alarm" notification.

#### Scenario: Ringing late
- **WHEN** an alarm enters `Ringing` from `Scheduled` with `lateBy` of 20 minutes
- **THEN** it joins the alarm service and posts its notification
- **AND** a "late alarm" notification is posted

#### Scenario: Ringing on time
- **WHEN** an alarm enters `Ringing` with `lateBy` of at most 1 minute
- **THEN** no "late alarm" notification is posted

### Requirement: Snoozed state
`Snoozed` SHALL mean that the alarm waits for the snooze to end. Its entry action leaves the alarm service, does `snoozeCount += 1`, sets `triggerAt` to the current minute + `snoozeMinutes`, so that it rings on the minute the screen announced, registers the alarm there, and shows the snooze notification.

#### Scenario: Snoozing at 06:00:40 with a 10 minute snooze
- **WHEN** an alarm enters `Snoozed` at 06:00:40 with `snoozeMinutes` of 10
- **THEN** its `snoozeCount` grows by one and its trigger becomes 06:10:00
- **AND** it is registered at 06:10 and the snooze notification is shown

### Requirement: Announcing state
`Announcing` SHALL mean that the event title is being spoken (TTS). Its entry action leaves the alarm service, cancels any snooze alarm, and joins the wake-up service with TTS.

#### Scenario: Entering Announcing from Snoozed
- **WHEN** a snoozed alarm is dismissed and enters `Announcing`
- **THEN** its snooze alarm is cancelled and the title is spoken in the wake-up service

### Requirement: NewsPlaying state
`NewsPlaying` SHALL mean that the news is being read or played. Its entry action leaves the alarm service, cancels any snooze alarm, and starts news playback in the wake-up service.

#### Scenario: Entering NewsPlaying
- **WHEN** an alarm enters `NewsPlaying`
- **THEN** any snooze alarm is cancelled and news playback starts in the wake-up service

### Requirement: Done state
`Done` SHALL mean that the alarm finished normally. It is terminal. Its entry action leaves all services, cancels the `AlarmManager` alarm and removes notifications.

#### Scenario: Entering Done
- **WHEN** an alarm enters `Done`
- **THEN** it leaves all services, its `AlarmManager` alarm is cancelled and its notifications are removed

### Requirement: Unanswered state
`Unanswered` SHALL mean that the alarm rang until the timeout twice in a row (once before and once after the automatic snooze). It is terminal. Its entry action leaves the alarm service, cancels the `AlarmManager` alarm, and posts an "alarm not answered" notification.

#### Scenario: Entering Unanswered
- **WHEN** an alarm enters `Unanswered`
- **THEN** it stops ringing, its `AlarmManager` alarm is cancelled and an "alarm not answered" notification is posted

### Requirement: Cancelled state
`Cancelled` SHALL mean that re-planning removed the alarm (event deleted in the calendar). It is terminal. Its entry action cancels the `AlarmManager` alarm and removes notifications.

#### Scenario: Entering Cancelled
- **WHEN** an alarm enters `Cancelled`
- **THEN** its `AlarmManager` alarm is cancelled and its notifications are removed

### Requirement: Missed state
`Missed` SHALL mean that the trigger time passed more than 60 min ago (the device was off). It is terminal. Its entry action leaves the alarm service, removes notifications, and posts a "missed alarm" notification.

#### Scenario: Entering Missed
- **WHEN** an alarm enters `Missed`
- **THEN** its notifications are removed and a "missed alarm" notification is posted

### Requirement: Retention of terminal alarms
Terminal alarm instances SHALL be kept for 7 days after their trigger time for the history view. The end of each successful planning run deletes the older ones (see `alarm-planning`). A non-terminal instance is never deleted, however old it is.

#### Scenario: Terminal alarm 8 days old
- **WHEN** a planning run succeeds and a `Missed` alarm's trigger was 8 days ago
- **THEN** the alarm instance is deleted

#### Scenario: Old non-terminal alarm
- **WHEN** a `Snoozed` alarm's trigger was more than 7 days ago
- **THEN** it is not deleted

### Requirement: Removing an alarm's notifications
"Remove notifications" in an entry action SHALL mean the alarm's "Alarm" and "Snoozed" notifications; the notifications reporting what happened stay. Leaving the alarm service removes the same two, and joining it removes "Snoozed", so an alarm that rings again or is dismissed while snoozed never keeps a stale one (see `notifications`).

#### Scenario: Snoozed alarm rings again
- **WHEN** a `Snoozed` alarm rings again
- **THEN** its "Snoozed" notification is removed

#### Scenario: Dismissed while snoozed
- **WHEN** a `Snoozed` alarm is dismissed from its snooze notification
- **THEN** its "Snoozed" notification is removed

#### Scenario: Missed alarm keeps its report
- **WHEN** an alarm enters `Missed`
- **THEN** its "Alarm" and "Snoozed" notifications are removed and the "missed alarm" notification stays

### Requirement: Next alarm notification and lateBy
Every change of an alarm's state SHALL refresh the "Next alarm" notification. The alarm's `lateBy` is stored when a `Fire` posts the "late alarm" notification, and left alone otherwise.

#### Scenario: Next alarm refreshed
- **WHEN** any alarm changes its state
- **THEN** the "Next alarm" notification is refreshed

#### Scenario: lateBy stored only with the late notification
- **WHEN** a `Fire` posts the "late alarm" notification
- **THEN** the alarm's `lateBy` is stored
- **AND** a `Fire` that posts no "late alarm" notification leaves the stored `lateBy` as it is

### Requirement: Events from planning and AlarmManager
The alarm state machine SHALL react to these events from planning and from the alarm clock:

| Event | Source |
| --- | --- |
| `Create` | Planner commits a new plan entry (only creates the instance in `Scheduled`) |
| `Fire(lateBy)` | `AlarmManager` alarm, or the recovery sweep at boot / process start (see `alarm-reliability`) |
| `Refresh(snapshot)` | Re-planning found a different snapshot (event title or settings changed) |
| `Remove` | Re-planning no longer contains this entry |

#### Scenario: Recovery sweep fires an alarm
- **WHEN** the recovery sweep at process start finds an alarm whose trigger was reached
- **THEN** the alarm receives `Fire(lateBy)`

### Requirement: Events from the user and the ring timeout
The alarm machine SHALL react to these user and timeout events:

| Event | Source |
| --- | --- |
| `Snooze` | User taps "Snooze" on the alarm screen or an alarm's notification (sent to every ringing alarm) |
| `Dismiss` | User taps "Dismiss" on the alarm screen or an alarm's notification (sent to every ringing alarm), or on a snooze notification (sent to that alarm) |
| `RingTimeout` | The ringing alarms rang for `ringTimeoutMinutes` without interaction (sent to every ringing alarm) |

#### Scenario: Snooze on the alarm screen
- **WHEN** two alarms ring and the user taps "Snooze" on the alarm screen
- **THEN** `Snooze` is sent to both ringing alarms

#### Scenario: Dismiss on a snooze notification
- **WHEN** the user taps "Dismiss" on the snooze notification of one snoozed alarm
- **THEN** `Dismiss` is sent to that alarm only

### Requirement: Events from the wake-up automation
The alarm state machine SHALL react to these events from the wake-up automation:

| Event | Source |
| --- | --- |
| `AnnouncementDone` | TTS finished (or failed) |
| `NewsDone` | The news step finished (or failed, e.g. no network): the feed, then the weather |
| `StopWakeUp` | User stops the wake-up automation or starts other audio (sent to every alarm in it), or the recovery sweep ends an interrupted one |

#### Scenario: TTS fails
- **WHEN** the text-to-speech of the title fails
- **THEN** the alarm receives `AnnouncementDone` as if it had finished

#### Scenario: No network for the news
- **WHEN** the news step fails because there is no network
- **THEN** the alarm receives `NewsDone`

### Requirement: Instance data used by the guards
The guards SHALL use the instance data `lateBy` (from `Fire`), `autoSnoozed` (the current snooze was started by `RingTimeout`, not by the user) and the snapshot (`snoozeMinutes`, `ringTimeoutMinutes`, `speakReason`, `news`, `weather`). `Snooze` sets `autoSnoozed = false`; `RingTimeout` → `Snoozed` sets `autoSnoozed = true`.

#### Scenario: autoSnoozed set by the timeout
- **WHEN** a ringing alarm with `autoSnoozed = false` receives `RingTimeout`
- **THEN** it enters `Snoozed` with `autoSnoozed = true`

#### Scenario: autoSnoozed reset by a manual snooze
- **WHEN** a ringing alarm receives `Snooze`
- **THEN** it enters `Snoozed` with `autoSnoozed = false`

### Requirement: Guards G1 and G2
The guards G1 and G2 SHALL be:

- G1 (on time): `lateBy <= 60 min`.
- G2 (first timeout): `!autoSnoozed`.

#### Scenario: G1 at exactly 60 minutes
- **WHEN** a `Scheduled` alarm receives `Fire` with `lateBy` of exactly 60 minutes
- **THEN** it enters `Ringing`

#### Scenario: G1 over 60 minutes
- **WHEN** a `Scheduled` alarm receives `Fire` with `lateBy` of 61 minutes
- **THEN** it enters `Missed`

### Requirement: Guards G3 and G4
The wake-up guards SHALL be:

- G3 (wake-up routing): if `speakReason && reason != null` → `Announcing`; else if `news != null || weather != null` → `NewsPlaying`; else → `Done`.
- G4 (news): `news != null || weather != null` → `NewsPlaying`; else → `Done`.

#### Scenario: G3 with spoken title
- **WHEN** a ringing alarm is dismissed, `speakReason` is on and the alarm has a title
- **THEN** it enters `Announcing`

#### Scenario: G3 with spoken title but no title
- **WHEN** a ringing alarm without a title is dismissed, `speakReason` is on, and a news source is set
- **THEN** it enters `NewsPlaying`

#### Scenario: G3 with weather only
- **WHEN** a ringing alarm is dismissed, `speakReason` is off, no news source is set and a weather source is set
- **THEN** it enters `NewsPlaying`

#### Scenario: G3 with nothing to do
- **WHEN** a ringing alarm is dismissed, `speakReason` is off and neither news nor weather is set
- **THEN** it enters `Done`

#### Scenario: G4 after the title
- **WHEN** an `Announcing` alarm receives `AnnouncementDone` and news or weather is set
- **THEN** it enters `NewsPlaying`, else it enters `Done`

### Requirement: The news step includes the weather
`NewsPlaying` SHALL be the news step, which plays the feed and then says the weather, whichever of them is set. The weather has no state of its own: it is one sentence, and the step ends with one `NewsDone` either way.

#### Scenario: Feed and weather
- **WHEN** an alarm with a news source and a weather source enters `NewsPlaying`
- **THEN** the feed plays, then the weather is said, and the step ends with one `NewsDone`

### Requirement: Alarm transitions
The alarm state machine SHALL make exactly the transitions in the following per-state requirements and no others. The diagram shows those that change something.

```mermaid
stateDiagram-v2
    [*] --> Scheduled: Create
    Scheduled --> Scheduled: Refresh
    Scheduled --> Ringing: Fire [on time]
    Scheduled --> Missed: Fire [too late]
    Scheduled --> Cancelled: Remove
    Ringing --> Ringing: Fire [on time]
    Ringing --> Missed: Fire [too late]
    Ringing --> Snoozed: Snooze
    Ringing --> Snoozed: RingTimeout [first timeout]
    Ringing --> Unanswered: RingTimeout [after auto-snooze]
    Ringing --> WakeUp: Dismiss
    Snoozed --> Ringing: Fire [on time]
    Snoozed --> Missed: Fire [too late]
    Snoozed --> WakeUp: Dismiss
    state WakeUp <<choice>>
    WakeUp --> Announcing: speak title
    WakeUp --> NewsPlaying: news only
    WakeUp --> Done: nothing to do
    Announcing --> NewsPlaying: AnnouncementDone [news]
    Announcing --> Done: AnnouncementDone [no news]
    Announcing --> Done: StopWakeUp
    NewsPlaying --> Done: NewsDone / StopWakeUp
    Done --> [*]
    Unanswered --> [*]
    Cancelled --> [*]
    Missed --> [*]
```

#### Scenario: Create
- **WHEN** the planner commits a new plan entry
- **THEN** a new alarm instance is created in `Scheduled`

### Requirement: Create only creates
`Create` SHALL only exist as the initial transition (`[*] → Scheduled`). On an existing instance it is ignored in every state.

#### Scenario: Create on an existing instance
- **WHEN** an existing alarm instance receives `Create`, in any state
- **THEN** it ignores the event

### Requirement: Transitions from Scheduled
In `Scheduled`, the alarm SHALL transition as follows:

| Event | Result |
| --- | --- |
| `Fire(lateBy)` | [G1] → `Ringing`; [else] → `Missed` |
| `Refresh(s)` | → `Scheduled` (new snapshot, not registered again) |
| `Remove` | → `Cancelled` |
| `Create`, `Snooze`, `Dismiss`, `RingTimeout`, `AnnouncementDone`, `NewsDone`, `StopWakeUp` | ignore |

#### Scenario: Scheduled + Fire
- **WHEN** a `Scheduled` alarm receives `Fire(lateBy)`
- **THEN** it enters `Ringing` if G1 holds, else `Missed`

#### Scenario: Scheduled + Refresh
- **WHEN** a `Scheduled` alarm receives `Refresh(s)`
- **THEN** it stays `Scheduled` with the new snapshot and is not registered again

#### Scenario: Scheduled + Remove
- **WHEN** a `Scheduled` alarm receives `Remove`
- **THEN** it enters `Cancelled`

#### Scenario: Scheduled ignores the other events
- **WHEN** a `Scheduled` alarm receives `Create`, `Snooze`, `Dismiss`, `RingTimeout`, `AnnouncementDone`, `NewsDone` or `StopWakeUp`
- **THEN** it ignores the event

### Requirement: Transitions from Ringing
In `Ringing`, the alarm SHALL transition as follows:

| Event | Result |
| --- | --- |
| `Fire(lateBy)` | [G1] → `Ringing` (rejoin service); [else] → `Missed` |
| `Snooze` | → `Snoozed` |
| `Dismiss` | [G3] |
| `RingTimeout` | [G2] → `Snoozed`; [else] → `Unanswered` |
| `Create`, `Refresh(s)`, `Remove`, `AnnouncementDone`, `NewsDone`, `StopWakeUp` | ignore |

#### Scenario: Ringing + Fire
- **WHEN** a `Ringing` alarm receives `Fire(lateBy)`
- **THEN** it enters `Ringing` again and rejoins the alarm service if G1 holds, else it enters `Missed`

#### Scenario: Ringing + Snooze
- **WHEN** a `Ringing` alarm receives `Snooze`
- **THEN** it enters `Snoozed`

#### Scenario: Ringing + Dismiss
- **WHEN** a `Ringing` alarm receives `Dismiss`
- **THEN** it enters `Announcing`, `NewsPlaying` or `Done` as G3 decides

#### Scenario: Ringing + RingTimeout
- **WHEN** a `Ringing` alarm receives `RingTimeout`
- **THEN** it enters `Snoozed` if G2 holds, else `Unanswered`

#### Scenario: Ringing ignores the other events
- **WHEN** a `Ringing` alarm receives `Create`, `Refresh(s)`, `Remove`, `AnnouncementDone`, `NewsDone` or `StopWakeUp`
- **THEN** it ignores the event

### Requirement: Transitions from Snoozed
In `Snoozed`, the alarm SHALL transition as follows:

| Event | Result |
| --- | --- |
| `Fire(lateBy)` | [G1] → `Ringing`; [else] → `Missed` |
| `Dismiss` | [G3] |
| `Create`, `Snooze`, `RingTimeout`, `Refresh(s)`, `Remove`, `AnnouncementDone`, `NewsDone`, `StopWakeUp` | ignore |

#### Scenario: Snoozed + Fire
- **WHEN** a `Snoozed` alarm receives `Fire(lateBy)`
- **THEN** it enters `Ringing` if G1 holds, else `Missed`

#### Scenario: Snoozed + Dismiss
- **WHEN** a `Snoozed` alarm receives `Dismiss`
- **THEN** it enters `Announcing`, `NewsPlaying` or `Done` as G3 decides

#### Scenario: Snoozed ignores the other events
- **WHEN** a `Snoozed` alarm receives `Create`, `Snooze`, `RingTimeout`, `Refresh(s)`, `Remove`, `AnnouncementDone`, `NewsDone` or `StopWakeUp`
- **THEN** it ignores the event

### Requirement: Transitions from Announcing
In `Announcing`, the alarm SHALL transition as follows:

| Event | Result |
| --- | --- |
| `AnnouncementDone` | [G4] |
| `StopWakeUp` | → `Done` |
| `Create`, `Fire(lateBy)`, `Snooze`, `Dismiss`, `RingTimeout`, `Refresh(s)`, `Remove`, `NewsDone` | ignore |

#### Scenario: Announcing + AnnouncementDone
- **WHEN** an `Announcing` alarm receives `AnnouncementDone`
- **THEN** it enters `NewsPlaying` or `Done` as G4 decides

#### Scenario: Announcing + StopWakeUp
- **WHEN** an `Announcing` alarm receives `StopWakeUp`
- **THEN** it enters `Done`

#### Scenario: Announcing ignores the other events
- **WHEN** an `Announcing` alarm receives `Create`, `Fire(lateBy)`, `Snooze`, `Dismiss`, `RingTimeout`, `Refresh(s)`, `Remove` or `NewsDone`
- **THEN** it ignores the event

### Requirement: Transitions from NewsPlaying
In `NewsPlaying`, the alarm SHALL transition as follows:

| Event | Result |
| --- | --- |
| `NewsDone` | → `Done` |
| `StopWakeUp` | → `Done` |
| `Create`, `Fire(lateBy)`, `Snooze`, `Dismiss`, `RingTimeout`, `Refresh(s)`, `Remove`, `AnnouncementDone` | ignore |

#### Scenario: NewsPlaying + NewsDone or StopWakeUp
- **WHEN** a `NewsPlaying` alarm receives `NewsDone` or `StopWakeUp`
- **THEN** it enters `Done`

#### Scenario: NewsPlaying ignores the other events
- **WHEN** a `NewsPlaying` alarm receives `Create`, `Fire(lateBy)`, `Snooze`, `Dismiss`, `RingTimeout`, `Refresh(s)`, `Remove` or `AnnouncementDone`
- **THEN** it ignores the event

### Requirement: Transitions from the terminal states
In `Done`, `Unanswered`, `Cancelled` and `Missed`, the alarm SHALL ignore every event: `Create`, `Fire(lateBy)`, `Snooze`, `Dismiss`, `RingTimeout`, `Refresh(s)`, `Remove`, `AnnouncementDone`, `NewsDone` and `StopWakeUp`.

#### Scenario: Terminal states ignore every event
- **WHEN** a `Done`, `Unanswered`, `Cancelled` or `Missed` alarm receives any event
- **THEN** it ignores the event and stays in its state

### Requirement: Recovery while ringing
A `Ringing` alarm that receives `Fire` SHALL rejoin the alarm service without posting a "late alarm" notification. This happens when the process died or the phone rebooted while ringing and the recovery sweep picks the alarm up (see `alarm-reliability`). If the phone stayed off for more than 60 minutes, the alarm becomes `Missed` like any other late alarm.

#### Scenario: Process died while ringing
- **WHEN** the process dies while an alarm rings and the recovery sweep sends `Fire` 2 minutes later
- **THEN** the alarm rings again and no "late alarm" notification is posted

#### Scenario: Phone off for two hours while ringing
- **WHEN** the phone was switched off while an alarm rang and comes back two hours later
- **THEN** the alarm becomes `Missed`

### Requirement: Refresh changes only the snapshot
A `Refresh` of a `Scheduled` alarm SHALL change only its snapshot. The time cannot change, because it is part of the alarm's key: a moved event is a new alarm (`Remove` + `Create`, see `alarm-planning`).

#### Scenario: Event title changed
- **WHEN** the title of a scheduled alarm's event changes in the calendar
- **THEN** the alarm keeps its trigger time and gets the new snapshot

### Requirement: Started alarms ignore calendar changes
A started alarm SHALL ignore `Refresh` and `Remove`: changes have no effect once an alarm has started, and this includes the snooze phase and the wake-up automation. A calendar change never stops a started alarm (fail-safe). The user can still dismiss it. If the event was moved, the started alarm carries on and the new time is an additional alarm.

#### Scenario: Event deleted while snoozed
- **WHEN** the event of a `Snoozed` alarm is deleted in the calendar
- **THEN** the alarm stays `Snoozed` and rings when the snooze ends

#### Scenario: Event moved while ringing
- **WHEN** the event of a `Ringing` alarm is moved to a later time
- **THEN** the ringing alarm carries on
- **AND** the new time is an additional alarm

### Requirement: Unlimited snooze and automatic give-up
Snoozing SHALL be unlimited. Only an unanswered alarm ends on its own: the first `RingTimeout` snoozes automatically, and a second one in a row gives up (`Unanswered`). A manual snooze resets this.

#### Scenario: Many manual snoozes
- **WHEN** the user snoozes the same alarm five times
- **THEN** it rings again after each snooze

#### Scenario: Two timeouts in a row
- **WHEN** an alarm rings until the timeout, snoozes automatically, and rings until the timeout again
- **THEN** it enters `Unanswered`

#### Scenario: Manual snooze between timeouts
- **WHEN** an alarm was snoozed automatically by a timeout, then rings and the user snoozes it, and then it rings until the timeout
- **THEN** it snoozes automatically again instead of giving up

### Requirement: Dismissing a snoozed alarm starts the wake-up automation
Dismissing an alarm from its snooze notification SHALL start the wake-up automation, the same as dismissing a ringing alarm.

#### Scenario: Dismiss from the snooze notification
- **WHEN** the user taps "Dismiss" on the snooze notification and the spoken title is on
- **THEN** the alarm enters `Announcing`

### Requirement: Missed alarms are never rung more than 60 minutes late
A missed alarm SHALL be reported but never rung more than 60 minutes late, because ringing hours later is more harmful than useful. An alarm that rings more than 1 minute late (and at most 60 minutes late) also gets a "late alarm" notification. `Missed` itself is terminal, but if the clock jumped and was corrected, the plan diff creates a new instance for an alarm whose time is still to come (see `alarm-planning`).

#### Scenario: Phone off over the alarm time
- **WHEN** the phone was off and comes back on 3 hours after an alarm's trigger
- **THEN** the alarm becomes `Missed` and a "missed alarm" notification is posted
- **AND** it does not ring

#### Scenario: Rings 30 minutes late
- **WHEN** an alarm fires 30 minutes after its trigger time
- **THEN** it rings and a "late alarm" notification is posted

### Requirement: Several alarms at once
A second alarm that fires while another one rings SHALL join the running alarm service instead of being delayed, because all alarms use the same sound. It gets its own notification, is listed on the alarm screen and restarts the shared ring timeout. `Snooze`, `Dismiss` and `RingTimeout` are sent to every ringing alarm, and each machine transitions on its own (see `alarm-ringing`).

#### Scenario: Second alarm while one rings
- **WHEN** an alarm fires while another alarm is ringing
- **THEN** both ring together with one sound
- **AND** the second alarm gets its own notification, is listed on the alarm screen and restarts the ring timeout

#### Scenario: Dismissing two ringing alarms
- **WHEN** two alarms ring and the user taps "Dismiss"
- **THEN** both machines receive `Dismiss` and each transitions on its own

### Requirement: Several alarms share one wake-up automation
Alarms dismissed together SHALL share one wake-up automation, in which each still gets its own `AnnouncementDone` and `NewsDone` (see `wake-up-automation`).

#### Scenario: Two alarms dismissed together
- **WHEN** two ringing alarms are dismissed together and both have the spoken title on
- **THEN** they share one wake-up automation
- **AND** each alarm receives its own `AnnouncementDone` and `NewsDone`
