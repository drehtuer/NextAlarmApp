# wake-up-screen Specification

## Purpose
Screen 9, the wake-up screen: the night screen shown while the wake-up automation runs after an alarm is dismissed, with the event title, what is playing and a Stop button. What plays and when it ends is defined in `wake-up-automation`.

## Requirements

### Requirement: Shown over the lock screen
The wake-up screen SHALL be a separate activity that can be shown over the lock screen, also before the first unlock after a reboot, and SHALL NOT require unlocking the phone. It SHALL follow when Dismiss on the alarm screen starts the wake-up automation; after a Dismiss on a notification, the media notification opens it. The wake-up automation can also be controlled through the media notification (see `notifications`).

#### Scenario: Dismiss on the alarm screen
- **WHEN** the user taps Dismiss on the alarm screen and the wake-up automation starts
- **THEN** the wake-up screen is shown over the lock screen

#### Scenario: Dismiss on the notification
- **WHEN** the user dismisses an alarm from its notification and the wake-up automation starts
- **THEN** tapping the media notification opens the wake-up screen

### Requirement: Night look in portrait
The wake-up screen SHALL always use the night colours, true black, whatever the system's light or dark setting (see `visual-design`). It SHALL stay in portrait, whatever the phone's rotation, so that no button can be cut off.

#### Scenario: Phone rotated
- **WHEN** the phone is turned to landscape while the wake-up screen is shown
- **THEN** the screen stays in portrait

### Requirement: Greeting and time
The screen SHALL start with a greeting that fits the local time, with the date: "Good morning" from 05:00, "Good afternoon" from 12:00, "Good evening" from 18:00 and "Hello" from midnight, for example "Good morning · Saturday 7 November", in `titleMedium` and `nightOnSurfaceVariant`. Then the time SHALL follow in `displaySmall`. The media notification greets the same way while nothing plays yet.

#### Scenario: Morning
- **WHEN** the wake-up screen is shown at 06:00 on Saturday 7 November
- **THEN** it says "Good morning · Saturday 7 November"

#### Scenario: Afternoon
- **WHEN** the wake-up screen is shown at 12:00
- **THEN** the greeting is "Good afternoon"

#### Scenario: Evening
- **WHEN** the wake-up screen is shown at 18:00
- **THEN** the greeting is "Good evening"

#### Scenario: Night
- **WHEN** the wake-up screen is shown at 04:59
- **THEN** the greeting is "Hello"

### Requirement: Titles
The title or titles SHALL follow, centred, in `headlineSmall`. An event without a title shows as on the alarm screen: "Alarm (event has no title)" (see `alarm-screen`). Only the titles scroll.

#### Scenario: Untitled event
- **WHEN** the dismissed alarm's event has no title
- **THEN** the screen shows "Alarm (event has no title)"

### Requirement: Now playing card
A "now playing" card (`nightSurfaceContainer`, 24 dp corners) SHALL show what is playing, with a 40 dp icon disc (speaker for speech, RSS for a feed, microphone for a podcast), a kind line in `bodyMedium` and `nightOnSurfaceVariant`, a main line of at most two lines, a progress bar and the times in `bodySmall` with tabular figures.

#### Scenario: Podcast plays
- **WHEN** a podcast episode plays
- **THEN** the card shows the microphone disc, the kind line, the episode title as the main line, the progress bar and the times

### Requirement: Card contents by what is playing
The card's contents SHALL depend on what is playing:

| Playing | Kind line | Main line | Times |
| --- | --- | --- | --- |
| Speech | "Speaking the title" (or "Speaking the titles") | The title being spoken, or "2 of 3: Take morning medication" | Seconds |
| RSS | "Reading the news · tagesschau.de" | "Headline 3 of 12" | "1:48" / "up to 15:00" |
| Podcast | "Podcast · Deutschlandfunk" | The episode title, for example "Der Tag, 6 November" | "4:12" / "18:30" |

#### Scenario: Three titles spoken
- **WHEN** the second of three titles is spoken
- **THEN** the kind line says "Speaking the titles" and the main line "2 of 3: Take morning medication"

#### Scenario: RSS feed read
- **WHEN** the third of 12 headlines of tagesschau.de is read with a maximum duration of 15 min
- **THEN** the kind line says "Reading the news · tagesschau.de", the main line "Headline 3 of 12", and the end time "up to 15:00"

### Requirement: Time of speech
Speech has no known length, so its time SHALL be what has passed ("0:03"), with no end time and a moving progress bar.

#### Scenario: Title spoken for three seconds
- **WHEN** the title has been spoken for three seconds
- **THEN** the card shows "0:03", no end time and a moving bar

### Requirement: Feed on its way
While the feed is on its way, the card SHALL have no times, a moving bar, the kind line "Getting the news" and the address's host as the main line. While the pause after the title runs, the card is that of the feed on its way. Between two steps, for a moment, there is no card.

#### Scenario: Feed being fetched
- **WHEN** the feed of tagesschau.de is being fetched
- **THEN** the card says "Getting the news" and "tagesschau.de", with a moving bar and no times

#### Scenario: Pause after the title
- **WHEN** the pause after the title runs
- **THEN** the card is the one of the feed on its way

### Requirement: Length of an episode
For an episode the length SHALL come from the player, or from the feed until the player knows; if neither knows, the second time is "up to 15:00" (the maximum duration).

#### Scenario: Length unknown
- **WHEN** neither the player nor the feed knows the episode's length, and the maximum duration is 15 min
- **THEN** the second time says "up to 15:00"

### Requirement: Feed not available
When the feed can't be had, the card SHALL have no times, the kind line "The feed isn't available" and the feed's title as the main line, while "The feed isn't available." is said.

#### Scenario: Feed fails
- **WHEN** the feed "Der Tag" can't be loaded after the alarm
- **THEN** the card says "The feed isn't available" and "Der Tag", without times, while "The feed isn't available." is said

### Requirement: Weather on the card
While the weather is got after the feed and while it is said, the screen SHALL show it as "The weather" with the place (see `weather-screen`).

#### Scenario: Forecast said
- **WHEN** the forecast for Berlin is said
- **THEN** the screen shows "The weather" with "Berlin"

### Requirement: Podcast name and publisher
A podcast feed gives "Der Tag" as its name and "Deutschlandfunk" as its publisher (`itunes:author`); the kind line SHALL use the publisher, and without a publisher the name.

#### Scenario: Podcast without publisher
- **WHEN** the podcast feed "Der Tag" has no `itunes:author`
- **THEN** the kind line says "Podcast · Der Tag"

### Requirement: Unlocking doesn't stop it
Below the card, a small line in `bodyMedium` and `nightOnSurfaceVariant` SHALL say "Unlocking the phone won't stop it."

#### Scenario: Line shown
- **WHEN** the wake-up screen is shown
- **THEN** it says "Unlocking the phone won't stop it."

### Requirement: Stop button
The screen SHALL end with Stop: a filled pill, the same as Dismiss on the alarm screen. Stop SHALL send `StopWakeUp` (see `alarm-state-machine`).

#### Scenario: Stop tapped
- **WHEN** the user taps Stop
- **THEN** `StopWakeUp` is sent and the wake-up automation ends
