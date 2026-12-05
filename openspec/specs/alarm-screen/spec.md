# alarm-screen Specification

## Purpose
Screen 8, the alarm screen: the full-screen night screen that shows the time and the titles of all ringing alarms, with Snooze and Dismiss. It is reached from the alarm's notification, not from the in-app navigation; what Snooze and Dismiss do to an alarm is defined in `alarm-state-machine` and `alarm-ringing`.

## Requirements

### Requirement: Full-screen over the lock screen
The alarm screen SHALL be a separate full-screen activity that can be shown over the lock screen, also before the first unlock after a reboot, without unlocking the phone. It SHALL be reached from the alarm's notification, not from the in-app navigation (see `notifications`).

#### Scenario: Alarm fires on a locked phone
- **WHEN** an alarm fires while the phone is locked
- **THEN** the alarm screen is shown over the lock screen without unlocking

#### Scenario: Alarm fires before the first unlock
- **WHEN** an alarm fires after a reboot, before the phone is first unlocked
- **THEN** the alarm screen can be shown

### Requirement: Night look in portrait
The alarm screen SHALL always use the night colours, true black, whatever the system's light or dark setting (see `visual-design`). It SHALL stay in portrait, whatever the phone's rotation, so that no button can be cut off.

#### Scenario: Phone rotated
- **WHEN** the phone is turned to landscape while the alarm screen is shown
- **THEN** the screen stays in portrait

#### Scenario: Light system theme
- **WHEN** the system is set to the light theme
- **THEN** the alarm screen is still black with the night colours

### Requirement: Layout from top to bottom
The alarm screen SHALL show, from top to bottom, starting under the status-bar inset plus 48 dp: the date in `nightOnSurfaceVariant` and `titleMedium` ("Saturday 7 November"), the time, the titles centred in a scrollable area, the Snooze button and the Dismiss button.

#### Scenario: One alarm at 06:00
- **WHEN** one alarm rings on Saturday 7 November at 06:00
- **THEN** the screen shows "Saturday 7 November", "06:00", the title, "Snooze" and "Dismiss" in this order

### Requirement: Time size
The time SHALL be at most `displayLarge`. A time with seconds doesn't fit at 112 sp ("06:00:30" would be about 420 dp wide, and 363 dp are available), so the time SHALL shrink until it fits on one line (about 97 sp). Its line stays 120 sp high, so nothing else moves.

#### Scenario: Time with seconds
- **WHEN** an alarm rings at 06:00:30
- **THEN** the time "06:00:30" shrinks until it fits on one line
- **AND** its line stays 120 sp high

### Requirement: Titles
The titles SHALL be centred: one alarm's title in `headlineMedium` at weight 500; for several alarms a line "3 alarms" in `titleMedium`, then each title in `headlineSmall`. A long title, above 60 characters (about three lines at the size of a single title), is shown at 24 / 32 and never truncated. Only the titles scroll.

#### Scenario: Three alarms ring
- **WHEN** three alarms ring together
- **THEN** the line "3 alarms" is shown, then each of the three titles in `headlineSmall`

#### Scenario: Long title
- **WHEN** the one ringing alarm has a title of 80 characters
- **THEN** the title is shown at 24 / 32 in full, never truncated

### Requirement: Event without a title
An event without a title SHALL be shown as "Alarm (event has no title)" in italics, in `nightOnSurfaceVariant`.

#### Scenario: Untitled event
- **WHEN** the ringing alarm's event has no title
- **THEN** the screen shows "Alarm (event has no title)" in italics

### Requirement: Snooze button
Snooze SHALL be an outlined pill with the label "Snooze" in `headlineSmall` and, underneath inside the button, "Rings again at 06:10" in `bodyLarge`. The labels are larger than the `labelLarge` of other buttons, because this screen is read half asleep. "Rings again" gives the earliest time if the ringing alarms have different snooze lengths, and like every time shows seconds if they are not zero.

#### Scenario: Snooze length 10 min
- **WHEN** an alarm rings at 06:00 with a snooze length of 10 min
- **THEN** the Snooze button says "Rings again at 06:10"

#### Scenario: Different snooze lengths
- **WHEN** two alarms ring and one would ring again at 06:05 and the other at 06:10
- **THEN** the Snooze button says "Rings again at 06:05"

### Requirement: Dismiss button
Dismiss SHALL be a filled pill with a stop icon and the label "Dismiss" in `titleLarge` at weight 500. Dismiss SHALL stop the sound at once.

#### Scenario: Dismiss tapped
- **WHEN** the user taps Dismiss
- **THEN** the sound stops at once

### Requirement: Buttons act on every ringing alarm
Snooze and Dismiss SHALL both act on every ringing alarm, with no challenge. Snooze sends `Snooze` and Dismiss sends `Dismiss` to each ringing alarm (see `alarm-state-machine`).

#### Scenario: Snooze with two ringing alarms
- **WHEN** two alarms ring and the user taps Snooze
- **THEN** `Snooze` is sent to both alarms

#### Scenario: Dismiss with two ringing alarms
- **WHEN** two alarms ring and the user taps Dismiss
- **THEN** `Dismiss` is sent to both alarms, without any challenge

### Requirement: Buttons always on screen
The button heights SHALL be minimum heights: at a very large font size the buttons grow rather than cut off their labels. Dismiss SHALL end 24 dp above the bottom inset. The buttons are always on screen, and only the titles scroll.

#### Scenario: Very large font
- **WHEN** the phone's font size is at its largest
- **THEN** the buttons grow so that their labels are not cut off
- **AND** both buttons stay on screen while the titles scroll

### Requirement: Wake-up screen after Dismiss
When Dismiss on the alarm screen starts the wake-up automation, the wake-up screen SHALL follow (see `wake-up-screen`).

#### Scenario: Dismiss with news set
- **WHEN** the user taps Dismiss and the wake-up automation starts
- **THEN** the wake-up screen is shown
