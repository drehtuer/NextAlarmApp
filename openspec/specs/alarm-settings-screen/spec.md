# alarm-settings-screen Specification

## Purpose
Screen 5, "Alarm settings": the settings that apply to every alarm (sound, vibration, volume ramp, maximum volume, ring timeout, snooze length, speaking the title, news and weather), reached from the settings. How the chosen values are used while an alarm rings is defined in `alarm-ringing` and `alarm-sound`; their storage in `settings-storage`.

## Requirements

### Requirement: One set of settings for every alarm
The screen SHALL show the top bar "Alarm settings" and the lead "These apply to every alarm.", and its settings SHALL apply to every alarm. Its rows are grouped in the sections "Sound", "Ringing" and "After you dismiss", in this order.

#### Scenario: Screen opened
- **WHEN** the user opens "Alarm settings"
- **THEN** the top bar says "Alarm settings" and the lead says "These apply to every alarm."
- **AND** the sections "Sound", "Ringing" and "After you dismiss" follow

### Requirement: Sound section
The section "Sound" SHALL have these rows, each with its secondary line or value:

- "Alarm sound": "Phone default (<sound name>)", the phone sound's name or the file name.
- "Volume ramp" / "Rises from silent", with the value on the right: "None" or a duration.
- "Maximum volume" / "Sets the phone's alarm volume while ringing. Not set: leaves it as it is", with the value "Not set" or a percentage.
- "Vibration", with a switch.

#### Scenario: Sound section with the defaults
- **WHEN** the phone's default sound is set, there is no ramp and no maximum volume
- **THEN** "Volume ramp" shows "None" and "Maximum volume" shows "Not set"

### Requirement: Ringing section
The section "Ringing" SHALL have the rows "Ring for" / "Then it snoozes on its own" (the ring timeout, default "3 min") and "Snooze length" (default "10 min"), each with its value on the right.

#### Scenario: Screen opened with the defaults
- **WHEN** the user opens "Alarm settings" before changing anything
- **THEN** "Ring for" shows "3 min" and "Snooze length" shows "10 min"

### Requirement: After you dismiss section
The section "After you dismiss" SHALL have these rows:

- "Speak the title" / "Reads the event title aloud", with a switch.
- "News" / "Off", "RSS · tagesschau.de" or "Podcast · example.org", with a chevron that opens screen 6.
- "Weather" / "Off", "Berlin" or "Current location, else Berlin", with a chevron that opens screen 6b.

#### Scenario: News row opens the news screen
- **WHEN** the user taps the "News" row
- **THEN** screen 6 opens (see `news-screen`)

#### Scenario: Weather row opens the weather screen
- **WHEN** the user taps the "Weather" row
- **THEN** screen 6b opens (see `weather-screen`)

### Requirement: A change asks for a new plan
Every change on the screen SHALL send `ReplanRequested` to the planner (see `planner-state-machine`).

#### Scenario: Snooze length changed
- **WHEN** the user picks a new snooze length
- **THEN** `ReplanRequested` is sent

### Requirement: Value pickers
A value SHALL open a standard Material 3 picker: a dialog with one radio button per value, and "Cancel".

| Row | Values |
| --- | --- |
| "Volume ramp" | "None", 15 s, 30 s, 1, 2 or 5 min |
| "Maximum volume" | "Not set", then 100% down to 10% in steps of 10 |
| "Ring for" | 1, 2, 3, 5, 10 or 15 min |
| "Snooze length" | 1, 5, 10, 15, 20 or 30 min |

#### Scenario: Picking a value
- **WHEN** the user taps "Snooze length" and picks 15 min
- **THEN** the row shows the new value

#### Scenario: Cancelling a picker
- **WHEN** the user taps "Cancel" in a picker
- **THEN** the value is not changed

### Requirement: Volume ramp longer than the ring timeout
A ramp longer than "Ring for" SHALL be cut to that length when the alarm rings, so that it reaches its full level. The picker keeps showing the chosen value.

#### Scenario: Ramp of 5 min with a ring timeout of 2 min
- **WHEN** the volume ramp is 5 min and "Ring for" is 2 min, and an alarm rings
- **THEN** the ramp takes 2 min and reaches its full level
- **AND** the "Volume ramp" row and its picker still show 5 min

### Requirement: Maximum volume
The maximum volume SHALL be optional: "Not set" leaves the system's alarm volume as it is, and a percentage sets the phone's alarm volume to that level while an alarm rings, so it can also make an alarm louder. There SHALL be no 0%, because an alarm must not be silent. 100% is not the same as "Not set": it sets the phone's alarm volume to its top while the alarm rings.

"Maximum volume" keeps its secondary line also when a value is set.

#### Scenario: Not set
- **WHEN** "Maximum volume" is "Not set" and an alarm rings
- **THEN** the phone's alarm volume is left as it is

#### Scenario: 100%
- **WHEN** "Maximum volume" is 100% and an alarm rings
- **THEN** the phone's alarm volume is set to its top while the alarm rings

#### Scenario: Value set
- **WHEN** "Maximum volume" is 40%
- **THEN** the row shows "40%" and still shows its secondary line "Sets the phone's alarm volume while ringing. Not set: leaves it as it is"

### Requirement: Vibration
The "Vibration" switch SHALL decide whether an alarm vibrates outside a call. During a call an alarm has no sound and vibrates even if this is off (see `alarm-ringing`).

#### Scenario: Vibration off during a call
- **WHEN** "Vibration" is off and an alarm rings during a call
- **THEN** the alarm has no sound and vibrates

### Requirement: Low alarm volume banner
The screen SHALL show a banner (`secondaryContainer`, muted-speaker icon) while the phone's alarm stream volume (`STREAM_ALARM`) is at or below 2 of its steps: "Your phone's alarm volume is low (1 of 7). Alarms may be too quiet to wake you. Turn it up in the phone's sound settings, or set a maximum volume below.", with the first sentence in bold and the current and highest step in the brackets. A very quiet phone volume is the most likely reason an alarm fails to wake someone.

#### Scenario: Volume at 2 steps
- **WHEN** the phone's alarm volume is at step 2 of 7
- **THEN** the banner is shown with "(2 of 7)"

#### Scenario: Volume at 3 steps
- **WHEN** the phone's alarm volume is at step 3 of 7
- **THEN** no banner is shown

### Requirement: Sources of the alarm sound
The alarm sound SHALL be one of: the phone's default alarm sound, one of the phone's own alarm sounds chosen with Android's sound picker, or an audio file chosen with the Android file picker (MP3, WAV, OGG, M4A). Unselecting a sound deletes the app's copy of it.

#### Scenario: Copy deleted
- **WHEN** a file is the alarm sound and the user chooses another sound
- **THEN** the app's copy of the first file is deleted

### Requirement: Sound buttons
Two outlined buttons SHALL sit below the "Alarm sound" row: "Phone sounds" opens Android's own picker of alarm sounds (titled "Alarm sound"), and "Choose file" opens the file picker. When a file or a phone sound is set, a text button "Use the phone's default sound" SHALL appear below them.

"Phone sounds" is there because the file picker doesn't show the sounds that come with the phone. Its buttons sit below the sound's name, as two buttons beside it would leave the name too little room.

#### Scenario: File chosen
- **WHEN** the user chooses an MP3 file with "Choose file"
- **THEN** the file becomes the alarm sound and the row shows its name
- **AND** the text button "Use the phone's default sound" appears

#### Scenario: Back to the default
- **WHEN** a file is the alarm sound and the user taps "Use the phone's default sound"
- **THEN** the phone's default alarm sound is the alarm sound
- **AND** the app's copy of the file is deleted

### Requirement: Phone sounds picker
The "Phone sounds" picker SHALL offer the phone's alarm sounds and a "Default" entry, and no "None", as an alarm must not be silent. While the phone's default is the sound, "Default" SHALL be marked. Choosing "Default" SHALL be the same as "Use the phone's default sound". Leaving the picker SHALL change nothing, and a rejection that is shown stays.

#### Scenario: Picker opened with the default sound
- **WHEN** the phone's default is the sound and the user taps "Phone sounds"
- **THEN** Android's picker titled "Alarm sound" opens with "Default" marked and no "None" entry

#### Scenario: Default chosen
- **WHEN** a file is the alarm sound and the user chooses "Default" in the picker
- **THEN** the result is the same as tapping "Use the phone's default sound"

#### Scenario: Picker left
- **WHEN** the user leaves the picker without choosing, while a rejection is shown
- **THEN** the sound is unchanged and the rejection stays

### Requirement: Name of the alarm sound
The "Alarm sound" row SHALL name the sound: "Phone default (<sound name>)" for the phone's default, or "Phone default" if the phone doesn't say what its default sound is called; otherwise the phone sound's name or the file name. A phone sound is named by its title in the media store ("Oxygen"), or else the way a file is. It is kept like a picked file, and from then on shown like one: the row doesn't say that it came with the phone.

#### Scenario: Phone default with a known name
- **WHEN** the phone's default alarm sound is set and the phone names it
- **THEN** the row says "Phone default (<sound name>)" with that name

#### Scenario: Phone default without a name
- **WHEN** the phone doesn't say what its default sound is called
- **THEN** the row says "Phone default"

#### Scenario: Phone sound chosen
- **WHEN** the user chooses "Oxygen" in the "Phone sounds" picker
- **THEN** the row says "Oxygen", without saying that it came with the phone

### Requirement: Name of a picked file
The file's own name SHALL be kept in the name of the app's copy (`sound-<unique id>-<file name>`), because the settings only store that one name. At most 64 characters of the file name are shown.

#### Scenario: File with a long name
- **WHEN** the user chooses a file whose name has 80 characters
- **THEN** at most 64 characters of its name are shown

### Requirement: Rejected sound
When a file or a phone sound is rejected, a line in `error` with an error icon SHALL appear below the sound row. Phone sounds use the same messages, with the sound's name in place of the file name:

- Unsupported type: "“Notes.pdf” isn't a sound file. Choose an MP3, WAV, OGG or M4A file."
- Can't be read: "“morning.mp3” can't be opened. It may have been moved or deleted. Choose it again."
- No playable audio: "“silence.m4a” has no sound NextAlarm can play. Choose another file."

#### Scenario: PDF chosen
- **WHEN** the user chooses "Notes.pdf" with "Choose file"
- **THEN** the line "“Notes.pdf” isn't a sound file. Choose an MP3, WAV, OGG or M4A file." appears below the sound row

#### Scenario: File without audio
- **WHEN** the user chooses "silence.m4a", which has no sound that can be played
- **THEN** the line "“silence.m4a” has no sound NextAlarm can play. Choose another file." appears

### Requirement: No copy of the default sound
While the phone's default sound is set and no copy of it could be kept, a line in `onSurfaceVariant` (`bodyMedium`) below the two buttons SHALL say: "NextAlarm couldn't keep a copy of this sound. Right after a restart, until the phone is first unlocked, NextAlarm's own alarm sound may ring instead."

#### Scenario: Copy failed
- **WHEN** the phone's default sound is set and no copy of it could be kept
- **THEN** the line about the missing copy is shown below "Phone sounds" and "Choose file"

### Requirement: Play button
The "Alarm sound" row SHALL end with a play icon button (content description "Play the alarm sound", `primary` tint), which becomes a stop icon button ("Stop the alarm sound") while the sound plays. The name keeps the rest of the row and wraps beside the 48 dp button.

It is an icon button, not a labelled one: a third labelled button beside "Phone sounds" and "Choose file" would not fit 411 dp at a larger font size, and the end of the name's row is where the other rows have their value.

#### Scenario: Play tapped
- **WHEN** the user taps "Play the alarm sound"
- **THEN** the sound plays and the button becomes "Stop the alarm sound"

#### Scenario: Stop tapped
- **WHEN** the user taps "Stop the alarm sound"
- **THEN** the sound stops and the button becomes "Play the alarm sound" again

### Requirement: Playing the sound as an alarm would
The play button SHALL play the sound the way an alarm plays it: the same sources in the same order, with the same fallback to the next one (see `alarm-sound`). It SHALL play at the phone's alarm volume as it is, never change that volume, and leave out the ramp and the maximum volume, as the maximum volume can make an alarm louder than what is heard here. It plays for up to 10 seconds.

#### Scenario: Volume unchanged
- **WHEN** the sound plays with a maximum volume of 100% and a ramp of 30 s
- **THEN** it plays at the phone's alarm volume as it is, without the ramp, and the phone's alarm volume is not changed

### Requirement: When the preview stops
The sound played with the play button SHALL stop at Stop, after 10 seconds, when a call starts, when another sound is chosen or the file is given up, when the screen is left or hidden (also by a ringing alarm, or while it is rebuilt after a rotation), and when an alarm starts to ring.

#### Scenario: Ten seconds
- **WHEN** the sound has played for 10 seconds
- **THEN** it stops

#### Scenario: Alarm starts during the preview
- **WHEN** the sound plays and an alarm starts to ring
- **THEN** the preview stops

#### Scenario: Call starts during the preview
- **WHEN** the sound plays and a call starts
- **THEN** the preview stops

#### Scenario: Rotation
- **WHEN** the sound plays and the phone is rotated, so that the screen is rebuilt
- **THEN** the preview stops

#### Scenario: Another sound chosen
- **WHEN** the sound plays and the user chooses another sound or gives up the file
- **THEN** the preview stops

### Requirement: Line under the buttons while the sound plays
While the sound plays, a line in `onSurfaceVariant` (`bodyMedium`) below the two buttons SHALL say: "Playing at the phone's alarm volume, without the ramp or the maximum volume. Stops after 10 s." If the sound can't start, the line SHALL say why instead: "The sound can't play during a call." or "The sound can't play while an alarm rings." The button then still plays, and the line goes when the sound is played again or the screen is left.

#### Scenario: Played during a call
- **WHEN** the user taps the play button during a call
- **THEN** no sound plays and the line says "The sound can't play during a call."
- **AND** the button still shows play

#### Scenario: Played while an alarm rings
- **WHEN** the user taps the play button while an alarm rings
- **THEN** no sound plays and the line says "The sound can't play while an alarm rings."

#### Scenario: Line goes
- **WHEN** the line "The sound can't play during a call." is shown and the user taps play again or leaves the screen
- **THEN** the line goes

### Requirement: News row
The "News" row SHALL say "Off", or the kind and the feed's own title ("RSS · Der Tag"), which is stored when the feed is found. A feed stored before titles were is named by its host name, without "www.", until screen 6 is opened, which finds and stores its title.

#### Scenario: Feed with a stored title
- **WHEN** an RSS feed titled "Der Tag" is stored
- **THEN** the row says "RSS · Der Tag"

#### Scenario: Feed stored without a title
- **WHEN** an RSS feed at www.tagesschau.de was stored before titles were
- **THEN** the row says "RSS · tagesschau.de" until screen 6 is opened and stores the title

### Requirement: Weather row
The "Weather" row SHALL say "Off", the place ("Berlin"), or "Current location, else Berlin" when the current location is used (see `weather-screen`).

#### Scenario: Current location used
- **WHEN** the place is Berlin and "Use the current location" is on
- **THEN** the row says "Current location, else Berlin"
