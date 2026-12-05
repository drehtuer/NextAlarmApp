# wake-up-automation Specification

## Purpose
The wake-up automation speaks the titles of the dismissed alarms and then plays the news (an RSS feed read aloud or the latest podcast episode, followed by the weather), over the lock screen and on the media stream. It runs after an alarm is dismissed; the alarm itself is in `alarm-ringing`, feeds in `news-feeds` and the forecast in `weather`.

## Requirements

### Requirement: Start on dismissal, not on unlock
The wake-up automation SHALL start when the alarm is dismissed, not when the phone is unlocked. The phone is usually still locked at that moment, which is why the automation has to work over the lock screen, before the first unlock and without the user unlocking.

#### Scenario: Alarm dismissed on the locked phone
- **WHEN** an alarm with a title to speak or a news source is dismissed while the phone is locked
- **THEN** the wake-up automation starts at once
- **AND** the phone does not have to be unlocked first

### Requirement: Speaking the title
The automation SHALL speak the event title with Android's `TextToSpeech` API, using the device's default engine, language and voice. Only the event title is spoken; nothing is added to it.

#### Scenario: Title announced
- **WHEN** the automation starts for an alarm whose event is titled "Flight to Hamburg" and speaking the title is on
- **THEN** the default TTS engine speaks "Flight to Hamburg" and nothing else

### Requirement: News source
The news source SHALL be either an RSS feed, read aloud with `TextToSpeech`, or a podcast feed, of which the latest episode is played (see `news-feeds`). The feed's content is up to the user, so it need not be news.

#### Scenario: RSS feed as the news
- **WHEN** the news step starts and the news source is an RSS feed
- **THEN** its entries are read aloud with `TextToSpeech`

#### Scenario: Podcast feed as the news
- **WHEN** the news step starts and the news source is a podcast feed
- **THEN** its latest episode is played

### Requirement: Maximum duration of the news
The news SHALL stop at a configurable maximum duration of 1 to 60 minutes, default 15, for an RSS feed and a podcast alike. The maximum duration counts from the start of the news step, including the time the feed takes to download, so that "stops by 06:16 at the latest" holds. An episode that has not started 45 seconds after the start of its news step has failed.

#### Scenario: Long episode cut off
- **WHEN** the news step starts at 06:01 with a maximum duration of 15 minutes and the episode is longer
- **THEN** the news stops by 06:16 at the latest

#### Scenario: Slow download counts against the limit
- **WHEN** the feed takes 2 minutes to download and the maximum duration is 15 minutes
- **THEN** the news has 13 minutes left to play

#### Scenario: Episode that does not start
- **WHEN** a podcast episode has not started 45 seconds after the start of the news step
- **THEN** the news step has failed

### Requirement: Language of an RSS feed
An RSS feed SHALL be read in the language set on the news screen (screen 6, see `news-screen`). "Auto", the default, is the language the feed declares (RSS `<language>`, Dublin Core `dc:language`, else `xml:lang` on the feed), and the phone's language if the feed declares none.

#### Scenario: Feed declares its language
- **WHEN** the language is "Auto" and the RSS feed declares `<language>de</language>`
- **THEN** the feed is read in German

#### Scenario: Feed declares no language
- **WHEN** the language is "Auto" and the feed declares no language by `<language>`, `dc:language` or `xml:lang`
- **THEN** the feed is read in the phone's language

#### Scenario: Language set on the news screen
- **WHEN** a language other than "Auto" is set on the news screen
- **THEN** the feed is read in that language, whatever the feed declares

### Requirement: Languages on offer
The languages offered for an RSS feed SHALL be those of the speech engine's installed voices (`TextToSpeech.getVoices`, without voices marked `KEY_FEATURE_NOT_INSTALLED`), besides "Auto".

#### Scenario: Voice not installed
- **WHEN** the engine lists a voice that is marked `KEY_FEATURE_NOT_INSTALLED`
- **THEN** its language is not offered unless an installed voice has it

### Requirement: Language fallback
A language the engine can't speak SHALL fall back to the engine's default, and so does the title, which is the user's own text and is always spoken in the engine's default. A text spoken without a language of its own uses the engine's default voice, even right after a text in another language.

#### Scenario: Language the engine can't speak
- **WHEN** the chosen or declared language of a feed is one the engine can't speak
- **THEN** the feed is read in the engine's default language

#### Scenario: Title after a feed in another language
- **WHEN** a title is spoken after feed text in a set language
- **THEN** the title is spoken with the engine's default voice

### Requirement: Pause between title and news
A pause SHALL separate the titles from the news: 1 second by default, set on the news screen from 0 to 5 seconds. It counts from the start of the news step, so a download that takes as long adds nothing to it. There is no pause before the news when no title was spoken. The same pause comes between the feed and the weather (see `weather`).

#### Scenario: Pause after the title
- **WHEN** the title has been spoken, the pause is 1 second and the feed downloads in 0.3 seconds
- **THEN** the news starts 1 second after the start of the news step

#### Scenario: Download longer than the pause
- **WHEN** the title has been spoken, the pause is 1 second and the feed takes 3 seconds to download
- **THEN** the news starts as soon as the feed is there, with no further pause

#### Scenario: No title
- **WHEN** no title is spoken before the news
- **THEN** the news starts without a pause

### Requirement: Media stream
All wake-up audio, speech and news alike, SHALL use the media stream (`USAGE_MEDIA`), so that the volume keys work as expected. Unlike the alarm sound, it follows the media volume and is subject to Do Not Disturb. It pauses other audio and doesn't play during a call (see the requirements on audio focus and calls below).

#### Scenario: Volume keys during the news
- **WHEN** the user presses a volume key while the news plays
- **THEN** the media volume changes and the news follows it

#### Scenario: Do Not Disturb
- **WHEN** Do Not Disturb silences media
- **THEN** the wake-up audio is subject to it, unlike the alarm sound

### Requirement: Over the lock screen
The alarm screen and the wake-up screen SHALL be shown over the lock screen (`showWhenLocked`, `turnScreenOn`). Dismissing an alarm does not require unlocking; neither does stopping the wake-up automation, which is also possible from the media notification on the lock screen.

#### Scenario: Stop on the locked phone
- **WHEN** the automation plays and the phone is locked
- **THEN** the user can stop it from the wake-up screen or from the media notification on the lock screen without unlocking

### Requirement: Unlocking does not stop the automation
Unlocking the phone SHALL NOT stop the automation. It keeps playing until it ends or the user taps Stop.

#### Scenario: Phone unlocked during the news
- **WHEN** the user unlocks the phone while the news plays
- **THEN** the news goes on playing

### Requirement: Before the first unlock
The automation SHALL work when the phone has not been unlocked since boot (direct boot), as after a reboot during the night for a system update. The wake-up service and the wake-up screen are therefore `directBootAware`, and everything they need (title, news source, TTS settings) is part of the alarm snapshot in device-protected storage.

#### Scenario: Alarm after a reboot at night
- **WHEN** the phone rebooted during the night and has not been unlocked when the alarm is dismissed
- **THEN** the automation runs with the title, news source and TTS settings from the alarm snapshot in device-protected storage

### Requirement: Feed that can't be had
The news needs network access; Wi-Fi usually connects before the first unlock. If the feed can't be had (no network, an unreadable feed, nothing in it, a podcast address without an episode), the automation SHALL say "The feed isn't available.", post a warning notification that names the feed, and end the news step with `NewsDone` (failed). Playback that fails once it has started ends the news without a word.

#### Scenario: No network
- **WHEN** the news step starts and there is no network
- **THEN** the automation says "The feed isn't available."
- **AND** a warning notification that names the feed is posted
- **AND** the news step ends with `NewsDone` (failed)

#### Scenario: Podcast without an episode
- **WHEN** the podcast address yields no episode
- **THEN** the automation says "The feed isn't available.", posts the warning notification and ends the news step with `NewsDone` (failed)

#### Scenario: Playback fails after it started
- **WHEN** an episode or a reading has started and then fails
- **THEN** the news ends without a word

### Requirement: Speech engine not available
The TTS engine is a separate app and may not be available before the first unlock. If it is not available, the announcement SHALL be skipped (`AnnouncementDone`, failed) and the automation continues with the news. An RSS feed needs TTS too, so its news step ends with `NewsDone` (failed); a podcast episode still plays. The manifest declares the `TTS_SERVICE` intent in `queries`, as Android hides the engines from the app otherwise.

#### Scenario: No TTS, podcast
- **WHEN** the TTS engine is not available and the news source is a podcast
- **THEN** the announcement is skipped with `AnnouncementDone` (failed)
- **AND** the podcast episode plays

#### Scenario: No TTS, RSS feed
- **WHEN** the TTS engine is not available and the news source is an RSS feed
- **THEN** the announcement is skipped with `AnnouncementDone` (failed)
- **AND** the news step ends with `NewsDone` (failed)

### Requirement: Speech engine that does not answer
A speech engine that does not answer SHALL be given up on after 30 seconds plus 0.2 seconds per character of the text, so that it cannot hold up the automation.

#### Scenario: Engine hangs on a title
- **WHEN** the engine does not answer while speaking a 100 character title
- **THEN** the title is given up on after 50 seconds and the automation goes on

### Requirement: Foreground service
The automation SHALL run in a foreground service (the wake-up service) that keeps the process alive, holds the media notification and is what lets its audio be heard, as Android 17 silences background audio without it. A partial wake lock is held while the automation runs, as nothing else plays between two utterances.

#### Scenario: Automation runs with the screen off
- **WHEN** the automation plays while the screen is off
- **THEN** the wake-up service keeps the process alive and holds a partial wake lock, so the audio goes on between two utterances

### Requirement: While-in-use capability for wake-up audio
As wake-up audio is `USAGE_MEDIA`, it SHALL get no waiver like the alarm sound: the wake-up service needs while-in-use capability, which it gets if the automation started from the alarm screen or from a tap on a notification, and may not get otherwise. Speech and podcasts are held back until the service is in the foreground, for at most 3 seconds. If Android refuses the service, the notification is posted as usual and the audio goes ahead, but it is likely not heard.

#### Scenario: Service comes up quickly
- **WHEN** the service is in the foreground 0.5 seconds after the audio was due
- **THEN** the speech starts then

#### Scenario: Service slow to start
- **WHEN** the service is not in the foreground 3 seconds after the audio was due
- **THEN** the audio goes ahead anyway

#### Scenario: Android refuses the service
- **WHEN** Android refuses to start the wake-up service in the foreground
- **THEN** the media notification is posted as usual and the audio goes ahead, though it is likely not heard

### Requirement: Several alarms share one automation
Several alarms SHALL share one automation, and only one thing plays at a time. All titles are spoken one after the other, and each alarm gets its `AnnouncementDone`. The news then plays once, also for an alarm that was still waiting for the titles or that joins later, and all of them get `NewsDone` when it ends. If their news sources differ (the settings changed between two alarms), the first alarm's is played.

#### Scenario: Two alarms dismissed together
- **WHEN** two alarms are dismissed at once
- **THEN** both titles are spoken one after the other and each alarm gets its `AnnouncementDone`
- **AND** the news plays once and both alarms get `NewsDone` when it ends

#### Scenario: Different news sources
- **WHEN** the alarms in the automation have different news sources
- **THEN** the first alarm's news source is played

#### Scenario: Alarm joins during the news
- **WHEN** another alarm joins the automation while the news plays
- **THEN** it gets `NewsDone` when the news ends, together with the others

### Requirement: One voice at a time
A title to speak while news plays SHALL stop the news, which starts again from the beginning after the title, so that two voices never talk at once.

#### Scenario: Title arrives during the news
- **WHEN** an alarm with a title to speak joins the automation while the news plays
- **THEN** the news stops, the new title is spoken, and the news starts again from the beginning
- **AND** every alarm gets `NewsDone` when the news ends

### Requirement: Stop
Stop SHALL end every alarm in the automation, from the wake-up screen, the media notification and the `MediaSession`. After that, it ends whatever still plays, so that Stop also works when the alarms can't be read, and for an emergency alarm, which is not stored. Other audio that the user starts ends the automation the same way, with one `StopWakeUp` per alarm.

#### Scenario: Stop from the media notification
- **WHEN** the user taps Stop in the media notification
- **THEN** every alarm in the automation gets `StopWakeUp` and nothing plays any more

#### Scenario: Stop when the alarms can't be read
- **WHEN** the user taps Stop and the alarms can't be read, or the automation is for an emergency alarm
- **THEN** whatever plays still stops

### Requirement: A ringing alarm ends the automation
An alarm that starts to ring SHALL end the automation: what plays stops at once, and each alarm in it gets `StopWakeUp`, so that the new alarm is heard on its own. Dismissing the new alarm starts the automation again, with its own title and news.

#### Scenario: Alarm rings during the news
- **WHEN** another alarm starts to ring while the automation plays
- **THEN** the automation stops at once and each of its alarms gets `StopWakeUp`

#### Scenario: New alarm dismissed
- **WHEN** that alarm is then dismissed
- **THEN** the automation starts again with its title and news

### Requirement: Test playback is independent
A test on the news screen and the automation SHALL NOT know of each other. Both can be heard at once if a test is started while the automation plays. That is left as it is: the user has just asked for the test, and Stop ends either.

#### Scenario: Test during the automation
- **WHEN** the user starts a test on the news screen while the automation plays
- **THEN** both play, and Stop on either ends that one

### Requirement: Wake-up screen follows the alarm screen
The wake-up screen (screen 9) SHALL follow the alarm screen (screen 8) when the alarm is dismissed there. Android does not let an app in the background open an activity, so when an alarm is dismissed from its notification, the automation runs without opening the screen; the media notification opens it.

#### Scenario: Dismissed on the alarm screen
- **WHEN** the alarm is dismissed on the alarm screen
- **THEN** the wake-up screen is shown

#### Scenario: Dismissed from the notification
- **WHEN** the alarm is dismissed from its notification
- **THEN** the automation runs without opening the wake-up screen
- **AND** a tap on the media notification opens it

### Requirement: Audio focus of wake-up audio
Wake-up audio (speech, RSS, podcasts, and the test on the news screen) SHALL take the audio focus before it first plays (`USAGE_MEDIA`, `AUDIOFOCUS_GAIN`), and give it up when the automation ends.

#### Scenario: Other audio paused
- **WHEN** music plays and the automation starts
- **THEN** the automation takes the focus with `AUDIOFOCUS_GAIN` before it first plays, and the music pauses

#### Scenario: Focus given up
- **WHEN** the automation ends
- **THEN** it gives up the focus

### Requirement: Call when wake-up audio would start
Wake-up audio SHALL NOT start during a call. What counts as a call is the same as for the alarm (see `alarm-ringing`). A title or an RSS feed that would start during a call is skipped with `AnnouncementDone` or `NewsDone`, and the automation goes on to the end. A podcast that would start during a call is skipped with `NewsDone`, and the automation goes on to the end; so is an episode when a call starts before it has started.

#### Scenario: Call active when speech would start
- **WHEN** a call is active when a title or an RSS feed would start
- **THEN** it is skipped with `AnnouncementDone` or `NewsDone`, and the automation goes on to the end

#### Scenario: Call active when a podcast would start
- **WHEN** a call is active when the podcast would start
- **THEN** it is skipped with `NewsDone`, and the automation goes on to the end

#### Scenario: Call before the episode started
- **WHEN** a call starts after the news step started but before the podcast episode has started
- **THEN** the episode counts as skipped

### Requirement: Call during speech
A call that starts while a title or an RSS feed is spoken SHALL stop the speech, and the other titles and the news are skipped. When the call ends, nothing happens: the speech has ended.

#### Scenario: Call starts during speech
- **WHEN** a call starts while a title or an RSS feed is spoken
- **THEN** the speech stops and the other titles and the news are skipped

#### Scenario: Call ends after speech was stopped
- **WHEN** the call that stopped the speech ends
- **THEN** nothing happens, as the speech has ended

### Requirement: Call during a podcast
A call that starts while a podcast plays SHALL pause it, and the focus goes; the time limit keeps running. When the call ends, the podcast resumes, with the focus, unless the limit has ended it.

#### Scenario: Call starts during a podcast
- **WHEN** a call starts while the podcast plays
- **THEN** the podcast pauses and the focus goes
- **AND** the maximum duration keeps running

#### Scenario: Call ends during a podcast
- **WHEN** the call ends and the maximum duration has not run out
- **THEN** the podcast resumes, with the focus

#### Scenario: Call outlasts the limit
- **WHEN** the call ends after the maximum duration has run out
- **THEN** the podcast does not resume, as the limit has ended it

### Requirement: Loss of the audio focus
When the user starts other audio (`AUDIOFOCUS_LOSS`), the automation SHALL end (`StopWakeUp`), for speech and podcast alike. When something takes the focus for a moment, the speech or podcast goes on. An internet call can take the focus for good: if a call is active when that happens, the call rules apply; if the focus goes just before the audio mode shows the call, the automation ends.

#### Scenario: User starts other audio
- **WHEN** the user starts other audio and the automation loses the focus (`AUDIOFOCUS_LOSS`)
- **THEN** the automation ends with `StopWakeUp`, for speech and podcast alike

#### Scenario: Focus taken for a moment
- **WHEN** something takes the focus for a moment
- **THEN** the speech or podcast goes on

#### Scenario: Internet call takes the focus for good during a call
- **WHEN** an internet call takes the focus for good while a call is active
- **THEN** the call rules apply

#### Scenario: Focus lost just before the call mode changes
- **WHEN** an internet call takes the focus for good just before the audio mode shows a call
- **THEN** the automation ends

### Requirement: Test ended by a call or other audio
A test on the news screen ended by a call or by other audio before anything was heard SHALL NOT count as a failure of the feed, so it ends without a banner (see `news-feeds`).

#### Scenario: Test ended by a call
- **WHEN** a test on the news screen is ended by a call or by other audio before anything was heard
- **THEN** the test ends without a banner, as it is no failure of the feed
