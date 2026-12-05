# alarm-sound Specification

## Purpose
Which sound an alarm plays: the phone's default, one of the phone's own sounds or a picked audio file, how the app keeps copies of them so they play before the first unlock, the fallback order that makes every alarm ring, and the preview of the sound on the alarm settings screen. How the sound is started, ramped and stopped is in `alarm-ringing`.

## Requirements

### Requirement: Phone's default alarm sound by default
By default an alarm SHALL play the phone's default alarm sound. The system setting SHALL be read when the alarm rings, so that changing it there applies straight away.

#### Scenario: Default changed in the system settings
- **WHEN** no sound is chosen in the app and the user changes the phone's default alarm sound in the system settings
- **THEN** the next alarm plays the new default sound

### Requirement: Picking an audio file
The user SHALL be able to pick an audio file with the Android file picker (`ACTION_OPEN_DOCUMENT`) limited to the MIME types `audio/mpeg`, `audio/wav`, `audio/x-wav`, `audio/ogg`, `audio/mp4` and `audio/x-m4a`, i.e. MP3, WAV, OGG and M4A. Unsupported or unreadable files SHALL be rejected in the picker flow. The user's original file SHALL never be changed.

#### Scenario: MP3 picked
- **WHEN** the user picks an MP3 file
- **THEN** it becomes the alarm sound

#### Scenario: Unsupported or unreadable file
- **WHEN** the user picks a file whose type is not one of the listed MIME types, or that cannot be read
- **THEN** it is rejected in the picker flow and the previous sound stays

### Requirement: Picking one of the phone's own sounds
The user SHALL be able to pick one of the sounds that come with the phone with Android's own picker (`RingtoneManager.ACTION_RINGTONE_PICKER`, `TYPE_ALARM`), showing the "Default" entry and without "None"; these sounds live in the media store's internal storage, which the file picker does not show. Its "Default" entry (`Settings.System.DEFAULT_ALARM_ALERT_URI`) means the phone's default sound, so it SHALL be stored as that and not copied.

#### Scenario: Default entry chosen
- **WHEN** the user chooses "Default" in the phone's sound picker
- **THEN** the alarm sound is stored as the phone's default sound and nothing is copied

### Requirement: Phone sounds handled like picked files
A phone sound other than "Default" SHALL go the same way as a picked file: the type the resolver reports for it must be one of the supported MIME types (the phone's own sounds are OGG, `audio/ogg`), and it SHALL be named by its media title (`MediaStore.MediaColumns.TITLE`), else by its display name.

#### Scenario: Phone sound chosen
- **WHEN** the user chooses one of the phone's own alarm sounds
- **THEN** it is checked and copied like a picked file
- **AND** it is named by its media title, or by its display name if it has none

#### Scenario: Phone sound of an unsupported type
- **WHEN** the resolver reports a type for the chosen phone sound that is not supported
- **THEN** it is rejected like an unsupported file

### Requirement: Chosen sound is copied into device-protected storage
The app SHALL copy a picked file or phone sound into its device-protected storage, so that it can be played before the first unlock and keeps working if the original file is moved or deleted. A phone sound is copied for the same reason: the media store may not be readable before the first unlock. The copy's name SHALL include the file's own name, for the alarm settings to show.

#### Scenario: Original deleted
- **WHEN** the user deletes or moves the original file after picking it
- **THEN** the alarm still plays the copy

#### Scenario: Before the first unlock
- **WHEN** an alarm with a picked sound rings after a reboot and before the first unlock
- **THEN** it plays the copy from device-protected storage

### Requirement: Lifetime of a sound copy
A copy SHALL live as long as its sound is selected: unselecting or replacing the sound SHALL save the settings first and then delete the copy. A snoozed alarm whose copy was deleted this way SHALL ring with the next sound in the fallback order.

#### Scenario: Sound replaced
- **WHEN** the user picks a new sound while another file is selected
- **THEN** the settings with the new sound are saved first
- **AND** the old copy is deleted afterwards

#### Scenario: Snoozed alarm loses its copy
- **WHEN** an alarm is snoozed and the user unselects its sound before the snooze ends
- **THEN** at the end of the snooze it rings with the next sound in the fallback order

### Requirement: Copy of the phone's default sound
The app SHALL also copy the phone's default alarm sound, as `phone-default` next to the picked files, together with the address it was copied from. Each planning run and each refresh of the visible app (both happen only after the first unlock) SHALL copy it again if the default has changed. A copy of a sound that is no longer the default SHALL never be played.

#### Scenario: Default changed
- **WHEN** the phone's default alarm sound has changed and a planning run or a refresh of the visible app happens
- **THEN** the new default is copied as `phone-default` together with its address

#### Scenario: Stale copy
- **WHEN** the stored copy was made from a sound that is no longer the phone's default
- **THEN** that copy is never played

### Requirement: Default sound that cannot be copied
If the phone's default alarm sound cannot be copied (unreadable, or not playable), the alarm settings SHALL say so below the sound's buttons, as the bundled sound may then ring before the first unlock (wording in `alarm-settings-screen`).

#### Scenario: Default cannot be copied
- **WHEN** the phone's default sound is unreadable or not playable
- **THEN** the alarm settings say so below the sound's buttons

### Requirement: Fallback order of sounds
If a sound cannot be played, or takes more than 5 seconds to get ready, the next one SHALL be used, in this order: the picked file, then the phone's default alarm sound, then its copy, then a sound bundled with the app. An alarm therefore always rings, also if the phone's default is set to silent. If asking for the sources fails or takes too long, the bundled sound SHALL be played.

#### Scenario: Picked file cannot be played
- **WHEN** the picked file's copy cannot be played
- **THEN** the phone's default alarm sound plays

#### Scenario: Source hangs
- **WHEN** a sound source is not ready after 5 seconds
- **THEN** the next source in the order is tried

#### Scenario: Phone default set to silent
- **WHEN** the phone's default alarm sound is silent and no file is picked
- **THEN** the alarm still rings with a later source in the order

#### Scenario: Sources cannot be listed
- **WHEN** asking for the sources fails or takes too long
- **THEN** the bundled sound plays

### Requirement: Sounds before the first unlock
Before the first unlock the phone's default alarm sound is not readable, so its copy SHALL be played instead, and the bundled sound only if there is no copy of the current default.

#### Scenario: Before the first unlock with a copy
- **WHEN** an alarm with the phone's default sound rings before the first unlock and there is a copy of the current default
- **THEN** that copy plays

#### Scenario: Before the first unlock without a copy
- **WHEN** an alarm with the phone's default sound rings before the first unlock and there is no copy of the current default
- **THEN** the bundled sound plays

### Requirement: No sound at all
If not even the bundled sound plays, this SHALL be logged, the "An alarm couldn't play a sound" notification SHALL be posted, and the alarm SHALL go on silently until its timeout, with its vibration if it has one.

#### Scenario: Nothing plays
- **WHEN** every source, including the bundled sound, fails to play
- **THEN** the failure is logged and "An alarm couldn't play a sound" is posted
- **AND** the alarm keeps ringing silently until its timeout, vibrating if its settings say so

### Requirement: Sound preview plays like an alarm
The play button of the "Alarm sound" row on the alarm settings screen (screen 5) SHALL play the selected sound, so that what is heard is what will ring. It SHALL play with `USAGE_ALARM` and try the same sources in the same order, with the same 5 second limit per source and the bundled sound as the last resort: a copy that cannot be played is heard as the phone's default, and that as the bundled sound.

#### Scenario: Preview of a picked file
- **WHEN** the user taps the play button with a picked file selected
- **THEN** the copy of that file plays

#### Scenario: Preview of a broken copy
- **WHEN** the user taps the play button and the selected copy cannot be played
- **THEN** the phone's default sound plays, or the bundled sound if that fails too

### Requirement: Preview reads the stored sound
The sound the preview plays SHALL be read from the stored settings when the play button is tapped. If none of the sources plays, this SHALL be logged and the preview ends.

#### Scenario: Sound changed just before tapping play
- **WHEN** the user has just chosen a new sound and taps the play button
- **THEN** the preview plays the sound now in the stored settings

#### Scenario: Nothing plays in the preview
- **WHEN** no source plays
- **THEN** this is logged and the preview ends

### Requirement: Preview volume
The preview's player gain SHALL be 1 with no ramp. The preview SHALL never change the phone's alarm stream (`STREAM_ALARM`), so it plays at the phone's alarm volume as it is, and the maximum volume does not apply. The screen SHALL say so while it plays (wording in `alarm-settings-screen`).

#### Scenario: Maximum volume set
- **WHEN** a maximum volume is set and the user plays the preview
- **THEN** the preview plays at the phone's current alarm volume, at full gain and without a ramp
- **AND** the alarm stream is not changed

### Requirement: Preview audio focus
The preview SHALL take the audio focus for a moment, like an alarm (`USAGE_ALARM`, `AUDIOFOCUS_GAIN_TRANSIENT`, a request of its own), and SHALL give it up when it stops. Other audio that takes the focus for good SHALL stop it.

#### Scenario: Other app takes the focus for good
- **WHEN** the preview plays and another app takes the audio focus for good
- **THEN** the preview stops and gives up its focus

### Requirement: Preview and calls
The preview SHALL detect calls as an alarm does (see `alarm-ringing`). During a call it SHALL NOT start, and the screen SHALL say why. A call that starts SHALL stop it.

#### Scenario: Play tapped during a call
- **WHEN** the user taps the play button during a call
- **THEN** the preview does not start and the screen says why

#### Scenario: Call starts during the preview
- **WHEN** a call starts while the preview plays
- **THEN** the preview stops

### Requirement: When the preview stops
The preview SHALL stop at Stop, after 10 seconds, when another sound is chosen or the file is given up, when the screen is left (whichever way), and when the activity stops, which happens when the app is hidden, when the screen is covered by the alarm screen and while the activity is rebuilt after a rotation, as for the test on the news screen. A preview that is stopped before the stored sound has been read SHALL NOT start.

#### Scenario: Ten second limit
- **WHEN** the preview has played for 10 seconds
- **THEN** it stops

#### Scenario: Stop tapped
- **WHEN** the user taps the stop button while the preview plays
- **THEN** it stops

#### Scenario: Sound replaced during the preview
- **WHEN** the user chooses another sound or gives up the file while the preview plays
- **THEN** the preview stops

#### Scenario: Screen left or app hidden
- **WHEN** the user leaves the screen, hides the app, rotates the phone, or the alarm screen covers it while the preview plays
- **THEN** the preview stops

#### Scenario: Stopped before the sound was read
- **WHEN** the preview is stopped before the stored sound has been read
- **THEN** it does not start

### Requirement: Preview never plays with an alarm
The preview SHALL NOT start while any alarm rings, and an alarm that joins the ringing, including an emergency alarm, SHALL stop it right after joining. With that order there is no moment in which both can sound: a preview that starts before the join is stopped by it, one that starts after it sees the ringing alarm. The alarm's sound only starts when its service is up, which is later still.

#### Scenario: Play tapped while an alarm rings
- **WHEN** an alarm rings and the play button is tapped
- **THEN** the preview does not start

#### Scenario: Alarm fires during the preview
- **WHEN** an alarm or an emergency alarm joins the ringing while the preview plays
- **THEN** the preview stops before the alarm's sound starts

### Requirement: Preview needs no service
The preview SHALL only play while screen 5 can be seen, so the visible activity lets Android play it without a foreground service.

#### Scenario: Screen visible
- **WHEN** the preview plays on the visible alarm settings screen
- **THEN** it is heard without any foreground service running
