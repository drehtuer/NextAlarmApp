# planning-triggers Specification

## Purpose
Planning is re-run whenever something may have changed the alarms, so that calendar edits, sync updates, settings changes and the passing of time are picked up automatically. This capability defines the re-planning triggers, how concurrent runs collapse, how a run's result is applied, and the "Sync now" action.

## Requirements

### Requirement: Re-planning triggers
Every re-planning trigger SHALL send `ReplanRequested` to the planner state machine (see `planner-state-machine`), except `LOCKED_BOOT_COMPLETED`, which only runs the recovery sweep (see `alarm-reliability`). The following requirements list the triggers and their mechanisms.

#### Scenario: Boot before unlock
- **WHEN** the phone boots and `LOCKED_BOOT_COMPLETED` arrives
- **THEN** only the recovery sweep runs and no `ReplanRequested` is sent

### Requirement: Calendar changes trigger re-planning
A change of calendar data (sync, edit) SHALL trigger re-planning through a WorkManager content-URI trigger on `CalendarContract.CONTENT_URI`, re-armed at the start of each run, before it reads the calendar.

#### Scenario: Calendar synced
- **WHEN** a sync app or a calendar app changes data in the calendar provider
- **THEN** a planning run starts

#### Scenario: Calendar trigger re-armed
- **WHEN** a planning run starts
- **THEN** the calendar trigger is re-armed before the run reads the calendar

### Requirement: The app triggers re-planning directly
The UI SHALL trigger re-planning by a direct call in these cases:

| Trigger | Mechanism |
| --- | --- |
| Settings changed in the app | Direct call from the UI (alarm calendars or alarm settings changed) |
| "Sync now" on home | Direct call from the UI, after asking Android to sync the accounts of the chosen alarm calendars |
| App comes to the front | Direct call from the UI, each time the app is resumed |

#### Scenario: Settings changed
- **WHEN** the user changes the alarm calendars or the alarm settings in the app
- **THEN** a planning run starts

#### Scenario: Sync now
- **WHEN** the user taps "Sync now" on home
- **THEN** a planning run starts after Android was asked to sync the accounts of the chosen alarm calendars

### Requirement: Resuming the app re-plans
The app SHALL re-plan each time it is resumed, also after the user granted the calendar permission in the system settings, so that home shows the real state.

#### Scenario: App resumed
- **WHEN** the app comes to the front, also after the user granted the calendar permission in the system settings
- **THEN** a planning run starts, so that home shows the real state

### Requirement: System events trigger re-planning
These system broadcasts SHALL trigger re-planning or restore alarms:

| Trigger | Mechanism |
| --- | --- |
| Device boot / user unlock | `LOCKED_BOOT_COMPLETED` (restore alarms), `BOOT_COMPLETED` (re-plan) |
| Time or time zone changed | `TIME_SET`, `TIMEZONE_CHANGED` |
| App updated | `MY_PACKAGE_REPLACED` |

#### Scenario: Boot completed
- **WHEN** `BOOT_COMPLETED` arrives
- **THEN** a planning run starts

#### Scenario: Time or time zone changed
- **WHEN** `TIME_SET` or `TIMEZONE_CHANGED` arrives
- **THEN** a planning run starts

#### Scenario: App updated
- **WHEN** `MY_PACKAGE_REPLACED` arrives
- **THEN** a planning run starts

### Requirement: Daily re-planning
A periodic job SHALL re-plan once a day, 5 minutes after local midnight, which moves the 48 h window forward.

#### Scenario: Day rollover
- **WHEN** it is 5 minutes after local midnight
- **THEN** a planning run starts and moves the 48 h window forward

### Requirement: Retry after failure
While the planner is in `FailSafe`, re-planning SHALL be retried with exponential backoff: one minute, doubling, up to one hour.

#### Scenario: Repeated failures
- **WHEN** planning keeps failing
- **THEN** the retries come after 1, 2, 4, 8, 16, 32 and then every 60 minutes

### Requirement: Concurrent triggers collapse into one run
Planning SHALL run as a unique WorkManager job with the `REPLACE` policy, so that concurrent triggers collapse into one run. The daily job is unique too, with the `KEEP` policy, so that it is not moved by every run.

#### Scenario: Several triggers at once
- **WHEN** a calendar change and a time zone change trigger re-planning at the same moment
- **THEN** only one planning run applies its result

#### Scenario: Daily job not moved
- **WHEN** a planning run happens in the afternoon
- **THEN** the daily job still runs 5 minutes after the next local midnight

### Requirement: Only the current run applies its result
A planning run SHALL read the calendar first and apply the result only if it is still the current run. A failed read or a failed apply leads to `FailSafe` and keeps the planned alarms; a run replaced by a newer one is not a failure.

#### Scenario: Run replaced by a newer one
- **WHEN** a newer run starts while an older one is still reading the calendar
- **THEN** the older run applies nothing
- **AND** it does not lead to `FailSafe`

#### Scenario: Apply fails
- **WHEN** applying a run's result fails
- **THEN** the planner goes to `FailSafe` and the planned alarms stay

### Requirement: Each command is applied on its own
Each command of the diff SHALL be applied on its own, so that a command that fails does not hold up the others. The run then still counts as failed, and the retry applies the failed command again.

#### Scenario: One command fails
- **WHEN** a run has three commands and the second one fails to apply
- **THEN** the first and the third are applied
- **AND** the run counts as failed, and the retry applies the second command again

### Requirement: Every successful run registers all waiting alarms again
Every successful planning run SHALL register all waiting alarms with `AlarmManager` again. This also repairs an alarm whose registration a replaced run interrupted.

#### Scenario: Registration interrupted by a replaced run
- **WHEN** a run was replaced while it registered an alarm and the next run succeeds
- **THEN** that alarm is registered with `AlarmManager` again

### Requirement: Planner record for diagnostics
The planner record SHALL keep the last run's time, duration, alarm count and failure reason, for the diagnostics screen (see `diagnostics-screen`).

#### Scenario: Run fails
- **WHEN** a planning run fails because an alarm calendar is gone
- **THEN** the planner record holds the run's time, duration, alarm count and the failure reason `CALENDAR_GONE`

### Requirement: Sync now asks the alarm calendars' accounts
"Sync now" on the home screen SHALL ask for a manual, expedited sync (`ContentResolver.requestSync` with the authority `CalendarContract.AUTHORITY`) of each account of a chosen alarm calendar, as a calendar app's refresh does, and then re-plan at once from what the phone has. No other account is asked, and calendars that only live on the phone (`LOCAL`) have nothing to sync.

#### Scenario: Sync now with a CalDAV calendar
- **WHEN** the user taps "Sync now" and a chosen alarm calendar belongs to a DAVx⁵ account
- **THEN** a manual, expedited sync of that account is requested
- **AND** a planning run starts at once

#### Scenario: Only local calendars
- **WHEN** the user taps "Sync now" and every chosen alarm calendar is a `LOCAL` calendar
- **THEN** no sync is requested and a planning run starts

#### Scenario: Other accounts
- **WHEN** the user taps "Sync now" and the phone has calendar accounts with no chosen alarm calendar
- **THEN** those accounts are not asked to sync

### Requirement: Sync now does not wait for the sync
The sync request SHALL NOT wait for the sync: when the sync app, such as DAVx⁵, writes new events, the calendar trigger starts another re-plan. An account that refuses the request is skipped, and logged.

#### Scenario: New events arrive later
- **WHEN** DAVx⁵ writes new events some time after "Sync now"
- **THEN** the calendar trigger starts another planning run

#### Scenario: Account refuses
- **WHEN** an account refuses the sync request
- **THEN** it is skipped and logged, and the other accounts are still asked

### Requirement: The sync app must be visible
The app SHALL make every sync app visible to itself by listing the `android.content.SyncAdapter` action in the manifest's `<queries>`. Android drops a sync request without a word, and without an exception, unless the app can see both the sync app and the account (the authority and account access checks of `ContentService.requestSync`, for apps that target API 33 or newer). This was found on the phone, where every request was dropped.

#### Scenario: Sync app such as DAVx⁵
- **WHEN** "Sync now" asks for the sync of a DAVx⁵ account the app can see
- **THEN** the request reaches DAVx⁵ because DAVx⁵ is visible to the app

### Requirement: Only visible accounts are asked
"Sync now" SHALL ask only the accounts that `AccountManager.getAccountsByType` returns. Another app's account is only visible once the user picks it in Android's account chooser (`AccountManager.newChooseAccountIntent`), which stores it as visible to NextAlarm.

#### Scenario: Account not visible
- **WHEN** a chosen alarm calendar belongs to an account that `AccountManager.getAccountsByType` does not return
- **THEN** no sync is requested for that account

### Requirement: Account chooser one account at a time
For the first account of a chosen alarm calendar that the app can't see, home SHALL show the account chooser with only that account in it. Once the user has picked it, the sync is asked for again, which also offers the next such account. An account already offered since the tap is not offered again, so a pick that did not take cannot bring the chooser back. If the user leaves the chooser, nothing more is asked until the next tap.

#### Scenario: Two accounts not visible yet
- **WHEN** the user taps "Sync now" and the chosen alarm calendars belong to two accounts the app cannot see
- **THEN** home shows the account chooser with only the first account
- **AND** after the user picks it, the sync is asked for again and the chooser offers only the second account

#### Scenario: Pick did not take
- **WHEN** the user picked an account in the chooser but the app still cannot see it
- **THEN** the chooser is not shown for that account again until the next tap on "Sync now"

#### Scenario: User leaves the chooser
- **WHEN** the user leaves the account chooser without picking
- **THEN** nothing more is asked until the next tap on "Sync now"

### Requirement: No pre-alarm check
The app SHALL NOT re-check the calendar shortly before an alarm. If Doze delays the content-URI trigger, an edit made shortly before an alarm may not be picked up in time, and the alarm rings as last planned.

#### Scenario: Edit just before the alarm under Doze
- **WHEN** the user deletes an alarm event a minute before it rings and Doze delays the calendar trigger
- **THEN** the alarm rings as last planned
