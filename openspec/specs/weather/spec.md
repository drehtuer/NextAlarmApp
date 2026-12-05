# weather Specification

## Purpose
Today's weather forecast as one spoken sentence at the end of the wake-up automation's news step (see `wake-up-automation`), made by the app from Open-Meteo's daily values for a chosen place or the current location. It is set up on the weather screen (see `weather-screen`).

## Requirements

### Requirement: Weather after the feed
When the weather is on (the "Weather" row of the alarm settings screen, screen 5, which opens the weather screen), the news step SHALL say today's weather forecast after the feed. With no feed set, the weather alone makes the news step.

#### Scenario: Feed and weather
- **WHEN** a feed is set, the weather is on and the feed ends
- **THEN** the forecast is spoken after the feed

#### Scenario: Weather without a feed
- **WHEN** no feed is set and the weather is on
- **THEN** the news step consists of the forecast alone

#### Scenario: Weather off
- **WHEN** the weather is off
- **THEN** no forecast is spoken

### Requirement: The forecast sentence
The forecast SHALL be one sentence, made by the app from Open-Meteo's daily values (the day's weather, lowest and highest temperature and chance of rain), in English or German, with temperatures in degrees Celsius. An example in English: "The weather in Berlin today: light rain, 4 to 9 degrees, with an 80 percent chance of rain."

#### Scenario: Rainy day in Berlin
- **WHEN** the place is Berlin and today's forecast is light rain, 4 to 9 °C and an 80 percent chance of rain, in English
- **THEN** the sentence is "The weather in Berlin today: light rain, 4 to 9 degrees, with an 80 percent chance of rain."

### Requirement: Open-Meteo as the source
The forecast SHALL come from Open-Meteo, which needs no key, no account and no proprietary library, so that the app stays fit for F-Droid. The forecast uses `api.open-meteo.com/v1/forecast` (the day's weather code, highest and lowest temperature and chance of rain, in the place's own time zone); the place search uses `geocoding-api.open-meteo.com/v1/search` (five places, English names).

#### Scenario: Forecast request
- **WHEN** the forecast for a place is fetched
- **THEN** it asks `api.open-meteo.com/v1/forecast` for the day's weather code, highest and lowest temperature and chance of rain, in the place's own time zone

#### Scenario: Place search
- **WHEN** the user searches for a place
- **THEN** `geocoding-api.open-meteo.com/v1/search` is asked for five places with English names

### Requirement: Download limits for the weather
The weather requests SHALL go through the same downloader as the feeds (see `news-feeds`), over https only, with a limit of 64 KB.

#### Scenario: Oversized answer
- **WHEN** an Open-Meteo answer is larger than 64 KB
- **THEN** no more than 64 KB of it are downloaded

#### Scenario: Not over plain http
- **WHEN** a weather request would use plain http
- **THEN** it is not made

### Requirement: The place
The place of the forecast SHALL be chosen by a search on the weather screen and stored with its name and coordinates.

#### Scenario: Place chosen
- **WHEN** the user picks a place from the search results
- **THEN** its name and coordinates are stored as the place of the forecast

### Requirement: Current location
"Use the current location" SHALL be off by default. Turning it on asks for `ACCESS_COARSE_LOCATION`, and it stays off if the permission is refused. When it is on, the forecast is for the newest last known location of any provider (`LocationManager.getLastKnownLocation`); nothing waits for a fix. Before the first unlock the location service still answers.

#### Scenario: Permission refused
- **WHEN** the user turns on "Use the current location" and refuses the location permission
- **THEN** the setting stays off

#### Scenario: Location known
- **WHEN** "Use the current location" is on and two providers have a last known location
- **THEN** the forecast is for the newer of the two, without waiting for a fix

### Requirement: Fallback to the chosen place
If there is no last known location, or the app may not read it (no permission, or the app in the background without while-in-use access, as after a dismissal from the notification), the forecast SHALL be for the chosen place.

#### Scenario: No last known location
- **WHEN** "Use the current location" is on and no provider has a last known location
- **THEN** the forecast is for the chosen place

#### Scenario: Dismissed from the notification
- **WHEN** the alarm was dismissed from its notification and the app has no while-in-use access
- **THEN** the forecast is for the chosen place

#### Scenario: Permission withdrawn
- **WHEN** "Use the current location" is on but the location permission has been withdrawn
- **THEN** the forecast is for the chosen place

### Requirement: Language of the forecast
The language of the sentence SHALL be chosen on the weather screen: "Auto" (the phone's language), English or German. Any other language gets English. The sentence is spoken in that language.

#### Scenario: Phone in German
- **WHEN** the language is "Auto" and the phone's language is German
- **THEN** the sentence is made and spoken in German

#### Scenario: Phone in another language
- **WHEN** the language is "Auto" and the phone's language is French
- **THEN** the sentence is made and spoken in English

### Requirement: Fetching the forecast in time
The forecast SHALL be fetched as soon as the news step starts, so that it is usually ready when the feed ends. If it is not, the automation waits up to 15 seconds more for it. A forecast that can't be had is left out without a word: unlike the feed, it is no content the user chose to hear.

#### Scenario: Forecast late
- **WHEN** the feed ends and the forecast is not there yet
- **THEN** the automation waits up to 15 seconds more for it

#### Scenario: Forecast can't be had
- **WHEN** the forecast can't be had, or is still not there 15 seconds after the feed ended
- **THEN** it is left out without a word

### Requirement: Time limits of the weather
The feed's maximum duration SHALL also end the weather; the weather alone, with no feed, stops after 2 minutes. A call ends the news step as before, without the weather.

#### Scenario: Limit reached during the weather
- **WHEN** the feed's maximum duration runs out while the forecast is spoken
- **THEN** the weather ends

#### Scenario: Weather alone
- **WHEN** no feed is set and the weather has not ended 2 minutes after the start of the news step
- **THEN** the weather stops

#### Scenario: Call during the news
- **WHEN** a call ends the news step
- **THEN** the weather is not spoken

### Requirement: Pause before the weather
When there is no feed, the pause after the title SHALL come before the weather; when there is a feed, the same pause separates the weather from the feed.

#### Scenario: Weather after a feed
- **WHEN** the feed ends and the forecast is ready
- **THEN** the pause set on the news screen comes before the forecast

#### Scenario: Weather without a feed
- **WHEN** a title was spoken and there is no feed
- **THEN** the pause after the title comes before the forecast

### Requirement: Weather settings in the snapshot
The weather settings (place name, coordinates, current location, language) SHALL be part of the settings and of each alarm's snapshot, so they change like the news: a change asks for a new plan, which refreshes the snapshots.

#### Scenario: Place changed
- **WHEN** the user chooses another place on the weather screen
- **THEN** a new plan is asked for, and the alarms' snapshots get the new place
