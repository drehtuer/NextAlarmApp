# alarm-planning Specification

## Purpose
Planning turns the event instances of the alarm calendars in a rolling 48 hour window into planned alarms and decides, per alarm, what to send to the alarm state machines. This capability defines the plan, the planning horizon, how events are read, how failures differ from empty results, and the diff against the existing alarm instances.

## Requirements

### Requirement: Plan and diff
Each planning run SHALL build a plan with one entry per event instance of the alarm calendars in the planning horizon, and SHALL then compare the plan with the existing alarm instances (the diff), which yields `Create`, `Refresh` and `Remove` events for the alarm state machines (see `alarm-state-machine`). Each plan entry holds the alarm's key, its trigger time (the event's start in UTC) and its snapshot, whose reason is the event title (see `settings-storage`).

```mermaid
flowchart TD
    A[Read event instances in now .. now + 48 h<br/>from the alarm calendars] --> B[Drop cancelled and all-day events]
    B --> N[Plan: one entry per event instance<br/>trigger = start in UTC, reason = title]
    N --> O[Diff against existing alarm instances]
    O --> P[Create / Refresh / Remove events<br/>to alarm state machines]
```

#### Scenario: New event in the horizon
- **WHEN** a planning run finds an event instance in the horizon that has no alarm instance yet
- **THEN** the plan holds an entry for it and the diff sends `Create`

### Requirement: Rolling 48 hour horizon
The planning horizon SHALL be a rolling window of 48 hours from the time of the run. Alarms further ahead are picked up by later runs; the daily re-planning trigger (see `planning-triggers`) guarantees that every alarm is planned at least 24 hours in advance.

#### Scenario: Event beyond the horizon
- **WHEN** an event starts 50 hours after the run
- **THEN** it is not in the plan
- **AND** a later run plans it once it is less than 48 hours ahead

### Requirement: The horizon is applied to the start time
The planner SHALL keep only instances with `now <= start < now + 48 h`, whatever the calendar query returns. The Android documentation does not say whether `Instances` also returns events that started earlier and are still running; the planner is correct either way.

#### Scenario: Event that started before the run
- **WHEN** the calendar query returns an event that started before the run and is still running
- **THEN** it is not in the plan

#### Scenario: Event exactly at the end of the horizon
- **WHEN** an event starts exactly 48 hours after the run
- **THEN** it is not in the plan

#### Scenario: Event exactly at the start of the run
- **WHEN** an event starts at the time of the run
- **THEN** it is in the plan

### Requirement: Reading the event instances of all alarm calendars
Events SHALL be read via `CalendarContract.Instances`, which expands recurring events. One query reads all the alarm calendars: the app queries the instances URI directly with the selection `calendar_id IN (?, ...)` and the calendar ids as selection arguments, because `Instances.query()` only returns calendars marked as visible, and hiding an alarm calendar in a calendar app must not silence its alarms. The alarms of a hidden calendar still appear in the 48 h preview on the home screen.

#### Scenario: Hidden alarm calendar
- **WHEN** an alarm calendar is marked as not visible by a calendar app
- **THEN** its event instances in the horizon are read and planned like those of a visible one

#### Scenario: Recurring event
- **WHEN** an alarm calendar holds a recurring event with two instances in the horizon
- **THEN** the plan holds one entry per instance

### Requirement: Every event instance becomes an alarm
Every event instance in the horizon SHALL become an alarm at its start time. The title is the alarm's reason; the description and all other fields are ignored. If no event lies in the horizon, the plan is empty and no alarm rings; there is no default schedule.

#### Scenario: Description ignored
- **WHEN** two events in the horizon differ only in their description
- **THEN** their alarms have the same reason and the same settings

#### Scenario: Nothing in the horizon
- **WHEN** the alarm calendars have no timed event in the horizon
- **THEN** the plan is empty and no alarm rings

### Requirement: All-day and cancelled events are not planned
The planner SHALL drop all-day events and cancelled events. All-day events have no wake-up time and are ignored silently. Cancelled events (`STATUS_CANCELED`) are ignored as well.

#### Scenario: All-day event in the horizon
- **WHEN** an alarm calendar has an all-day event in the horizon
- **THEN** it gets no plan entry and nothing reports it

#### Scenario: Cancelled event in the horizon
- **WHEN** an alarm calendar has an event with `STATUS_CANCELED` in the horizon
- **THEN** it gets no plan entry

### Requirement: No vetoes
The planner SHALL apply no veto rules. Holidays and vacations are handled in the calendar app by deleting the alarm event or the affected instances of a recurring one (aCalendar can do this automatically while a parallel event exists).

#### Scenario: Vacation event in the alarm calendar
- **WHEN** another calendar holds a vacation event that overlaps a timed alarm event
- **THEN** the alarm event is still planned

### Requirement: Stable alarm keys
Each plan entry SHALL have a stable key of the form `event:<eventId>:<instanceBegin>`, which holds the event id and the start time. Event ids are unique across calendars, so the key needs no calendar, and the alarms planned from one calendar kept their keys when several alarm calendars became possible. A moved event therefore gets a new key and is a new alarm. A recurring instance has no other stable identity, because moving a single instance creates a new exception event in the provider.

#### Scenario: Event moved
- **WHEN** the user moves a planned alarm event that has not started from 06:00 to 06:30
- **THEN** the alarm with the old key is removed
- **AND** a new alarm with a new key is created for 06:30

### Requirement: An empty result is valid
An empty read SHALL be treated as a valid result. If an alarm calendar has no events in the horizon, its planned alarms that have not started are removed. The same goes for unticking a calendar, through the normal diff: its alarms that have not started are removed, and one that has started goes on. The app does not try to tell this apart from a sync problem: missing alarms show in the 48 h preview, and sync problems show in the sync app (DAVx⁵).

#### Scenario: Events deleted in the calendar
- **WHEN** all events of an alarm calendar in the horizon were deleted
- **THEN** its planned alarms that have not started are removed

#### Scenario: Calendar unticked while one of its alarms rings
- **WHEN** the user unticks an alarm calendar while one of its alarms is ringing and another one is still waiting
- **THEN** the waiting alarm is removed
- **AND** the ringing alarm goes on

### Requirement: A failed read keeps the planned alarms
A failed read SHALL be treated differently from an empty result. If the provider returns no result or the calendar permission was revoked, the run ends with `PlanFailed` and the planned alarms stay (fail-safe, see `planner-state-machine`).

#### Scenario: Calendar permission revoked
- **WHEN** a planning run starts after the calendar permission was revoked
- **THEN** the run ends with `PlanFailed`
- **AND** every planned alarm stays and still rings

#### Scenario: Provider returns no result
- **WHEN** the calendar provider returns no result for the query
- **THEN** the run ends with `PlanFailed` and no planned alarm is removed

### Requirement: A calendar that is gone is a failed read
A chosen alarm calendar that no longer exists SHALL make the run fail with `PlanFailed` and the failure `CALENDAR_GONE`, not count as an empty result. `Instances` selects by calendar id, so a calendar deleted or re-created under a new id gives an empty result, like one without events; the app therefore checks in `CalendarContract.Calendars` that every chosen id exists before it reads the events.

#### Scenario: Alarm calendar deleted
- **WHEN** one of two chosen alarm calendars was deleted from the phone and a planning run starts
- **THEN** the run ends with `PlanFailed` and the failure `CALENDAR_GONE`

#### Scenario: Calendar re-created under a new id
- **WHEN** a sync app re-created a chosen alarm calendar under a new id
- **THEN** the run ends with `PlanFailed` and the failure `CALENDAR_GONE` instead of removing the calendar's alarms

### Requirement: A gone calendar keeps every planned alarm
When a run fails with `CALENDAR_GONE`, all planned alarms SHALL stay, also those of the calendars that are still there, and the home banner, the diagnostics and the fail-safe notification say to untick the calendar (see `home-screen`, `diagnostics-screen` and `notifications`).

#### Scenario: Alarms of the other calendar
- **WHEN** one of two chosen alarm calendars is gone and the run fails with `CALENDAR_GONE`
- **THEN** the planned alarms of both calendars stay
- **AND** the home banner, the diagnostics and the notification say to untick it

### Requirement: A gone calendar can be unticked
The alarm calendar screen SHALL list a chosen calendar that is gone, so that it can be unticked (see `calendar-selection-screen`): it would otherwise stay chosen for good, and every run would fail. Without any calendars to list, which is also how a missing permission looks, it does not.

#### Scenario: Gone calendar listed
- **WHEN** a chosen alarm calendar is gone and the user opens the alarm calendar screen
- **THEN** the calendar that is gone is listed as chosen, so that the user can untick it

#### Scenario: No calendars to list
- **WHEN** the phone returns no calendars at all, as with a missing calendar permission
- **THEN** the alarm calendar screen lists no chosen calendar that is gone

### Requirement: No calendar chosen is a failed run
A planning run with no alarm calendar chosen SHALL end with `PlanFailed` and the failure `NO_CALENDAR`, without reading anything. The planned alarms stay, so that a moment between unticking one calendar and ticking another costs nothing, and the home banner, the diagnostics and the fail-safe notification say that none is chosen.

#### Scenario: Every calendar unticked
- **WHEN** the user unticks every alarm calendar
- **THEN** the next run ends with `PlanFailed` and the failure `NO_CALENDAR` without reading the calendar
- **AND** every planned alarm stays

#### Scenario: Switching calendars
- **WHEN** the user unticks the only alarm calendar and then ticks another one
- **THEN** no planned alarm is lost in between

### Requirement: UTC basis
An alarm's trigger SHALL be the event's absolute start time in UTC (`Instances.BEGIN`). The device time zone is only used to display times; the app shows times in the phone's time zone. A time zone change therefore never moves an alarm, and travelling doesn't move it either: an event at 07:00 in `Europe/Berlin` rings at 01:00 local time in New York. To wake up at 07:00 after travelling, the user moves the event in the calendar app.

#### Scenario: Travelling to New York
- **WHEN** an alarm event is at 07:00 `Europe/Berlin` and the phone's time zone changes to New York
- **THEN** the alarm rings at 01:00 local time in New York
- **AND** the app shows it at 01:00

### Requirement: Close events are not merged
Every event instance SHALL get its own alarm, even if two of them are only seconds apart or start at the same time (see the several alarms at once rules in `alarm-ringing` and `alarm-state-machine`).

#### Scenario: Two events at the same time
- **WHEN** two alarm events start at 06:00
- **THEN** the plan holds two entries and two alarms are created

#### Scenario: Events seconds apart
- **WHEN** one alarm event starts at 06:00:00 and another at 06:00:30
- **THEN** each gets its own alarm

### Requirement: Diff per key
The diff SHALL decide per key, from the existing alarm instance with that key and whether the key is in the plan. For new and waiting alarms:

| Existing instance | In the plan | Not in the plan |
| --- | --- | --- |
| None | `Create` | -- |
| `Scheduled`, trigger in the future | `Refresh` if the snapshot differs, else nothing | `Remove` |
| `Scheduled`, trigger reached | Cannot happen (outside the horizon) | Nothing: overdue, it receives `Fire` |

#### Scenario: New plan entry
- **WHEN** a key is in the plan and no alarm instance has it
- **THEN** the diff sends `Create`

#### Scenario: Title changed
- **WHEN** a `Scheduled` alarm with a trigger in the future is in the plan with a different snapshot, for example a changed event title or changed settings
- **THEN** the diff sends `Refresh`

#### Scenario: Nothing changed
- **WHEN** a `Scheduled` alarm with a trigger in the future is in the plan with the same snapshot
- **THEN** the diff sends nothing for it

#### Scenario: Event deleted
- **WHEN** a `Scheduled` alarm with a trigger in the future is no longer in the plan
- **THEN** the diff sends `Remove`

#### Scenario: Overdue alarm
- **WHEN** a `Scheduled` alarm whose trigger was reached is not in the plan
- **THEN** the diff sends nothing, and the alarm receives `Fire`

### Requirement: Diff for started and finished alarms
The diff SHALL send nothing for a started or finished alarm:

| Existing instance | In the plan | Not in the plan |
| --- | --- | --- |
| `Ringing`, `Snoozed`, `Announcing`, `NewsPlaying` | Nothing: changes have no effect once started | Nothing |
| `Done`, `Unanswered` | Nothing: never rings twice, e.g. if the clock is set back | Nothing |

#### Scenario: Started alarm
- **WHEN** an alarm is `Ringing`, `Snoozed`, `Announcing` or `NewsPlaying`, whether or not its key is in the plan
- **THEN** the diff sends nothing for it

#### Scenario: Clock set back after the alarm
- **WHEN** an alarm is `Done` or `Unanswered` and its key is in the plan again because the clock was set back
- **THEN** the diff sends nothing, so it never rings twice

#### Scenario: Finished alarm not in the plan
- **WHEN** an alarm is `Done` or `Unanswered` and its key is not in the plan
- **THEN** the diff sends nothing for it

### Requirement: Diff for missed and cancelled alarms
The diff SHALL create a missed or cancelled alarm again only in these cases:

| Existing instance | In the plan | Not in the plan |
| --- | --- | --- |
| `Missed`, trigger in the future, never snoozed | `Create`: it has not rung, and the clock was corrected | Nothing |
| `Missed`, otherwise | Nothing: its time has passed, or it rang before it was snoozed | Nothing |
| `Cancelled` | `Create`: the event was restored | Nothing |

#### Scenario: Missed by a clock jump that was corrected
- **WHEN** an alarm is `Missed`, its trigger is in the future, it was never snoozed, and its key is in the plan
- **THEN** the diff sends `Create`

#### Scenario: Missed after snoozing
- **WHEN** an alarm is `Missed` and it was snoozed before, or its trigger has passed
- **THEN** the diff sends nothing for it

#### Scenario: Event restored
- **WHEN** an alarm is `Cancelled` and its key is in the plan again
- **THEN** the diff sends `Create`

#### Scenario: Missed or cancelled alarm not in the plan
- **WHEN** an alarm is `Missed` or `Cancelled` and its key is not in the plan
- **THEN** the diff sends nothing for it

### Requirement: Alarms that do not come from the calendar
Stored alarm instances that do not come from the calendar SHALL be left out of the diff. The only such stored instance is the test alarm (key `test:<id>`). An emergency alarm (`emergency:<id>`) exists only in memory (see `alarm-reliability`). The test alarm is created 5 seconds ahead and with the current settings, so it rings the normal way.

#### Scenario: Planning run while a test alarm waits
- **WHEN** a planning run happens while a test alarm is waiting
- **THEN** the diff neither removes nor changes the test alarm
- **AND** it rings 5 seconds after it was created, with the current settings

### Requirement: Clock jumps
A forward jump of the clock by more than 60 minutes SHALL make waiting alarms `Missed`. If that was a mistake and the clock is corrected, `TIME_SET` starts a planning run (see `planning-triggers`), and the `Create` in the diff table brings the alarms back as new instances. The old `Missed` instance stays in the history.

#### Scenario: Clock jumped forward and back
- **WHEN** the clock jumps forward by two hours past a waiting alarm and is then set back to the right time before the alarm's trigger
- **THEN** the alarm first becomes `Missed`
- **AND** the planning run started by `TIME_SET` creates a new instance of it, which rings at its time
- **AND** the `Missed` instance stays in the history

### Requirement: Pruning of old alarm instances
At the end of a successful planning run, the app SHALL delete terminal alarm instances whose trigger time is more than 7 days ago. A failure to delete does not fail the run; the next run tries again. An event that old is outside the plan, so its alarm cannot come back. Non-terminal instances are never deleted (see `alarm-state-machine`).

#### Scenario: Old history
- **WHEN** a planning run succeeds and a `Done` alarm's trigger was 8 days ago
- **THEN** that alarm instance is deleted

#### Scenario: Deletion fails
- **WHEN** deleting the old alarm instances fails at the end of a run
- **THEN** the run still counts as successful
- **AND** the next run tries to delete them again
