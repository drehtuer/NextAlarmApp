# Tasks

## 1. Calendar sources

- [ ] 1.1 (device) Tick a local aCalendar calendar (never synced) as an alarm calendar, add a timed event and a recurring one, and delete one occurrence; verify the alarms appear in the 48 h preview on home, ring, and the deleted occurrence does not (`alarm-calendars`)

## 2. Quick settings tile

- [ ] 2.1 (device) Add the tile to the quick settings panel; verify it shows the next alarm as specified in `quick-settings-tile`, follows a planning run and a snooze, and opens the app when tapped

## 3. Weather

- [ ] 3.1 (device) Ring an alarm with a feed and the weather on; verify the pause set on screen 6 is heard between the feed and the weather sentence (`wake-up-automation`, `weather`)

## 4. Everyday use

- [ ] 4.1 (device) Use NextAlarm as the only alarm clock over several real mornings, including one after a night-time system update; verify every alarm rang on time, and record any fault as a change of its own

## Workflow follow-up

- Archive the change once every check is done (`openspec archive verify-on-device --skip-specs`).
