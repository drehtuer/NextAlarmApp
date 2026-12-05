# weather-screen Specification

## Purpose
Screen 6b, "Weather", reached from the "Weather" row of the alarm settings: the user chooses the place, the language and whether to use the current location for the forecast that is said after the news. How the forecast is fetched and said is defined in `weather` and `wake-up-automation`.

## Requirements

### Requirement: Top bar and lead
The screen SHALL show the top bar "Weather" and the lead "After the news, NextAlarm can say today's weather forecast. It comes from Open-Meteo."

#### Scenario: Screen opened
- **WHEN** the user opens the weather screen
- **THEN** the top bar says "Weather" and the lead names Open-Meteo as the source

### Requirement: Chosen place
Once a place is chosen, the screen SHALL show "Forecast for Berlin" (with the chosen place) in `titleMedium`.

#### Scenario: Place chosen
- **WHEN** Berlin is the chosen place
- **THEN** the screen shows "Forecast for Berlin"

#### Scenario: No place chosen
- **WHEN** no place is chosen
- **THEN** no "Forecast for" line is shown

### Requirement: Place search field
The screen SHALL have an outlined text field labelled "Place", or "Another place" once a place is chosen. A search SHALL start 0.8 seconds after the typing has paused, from 2 letters on. Tapping a place found SHALL store it at once and clear the search.

#### Scenario: One letter
- **WHEN** the user types one letter and pauses
- **THEN** no search starts

#### Scenario: Two letters
- **WHEN** the user types "Be" and pauses for 0.8 seconds
- **THEN** a search starts

#### Scenario: Place tapped
- **WHEN** the user taps "Berlin, Land Berlin, Germany" in the list of places found
- **THEN** Berlin is stored at once and the search is cleared
- **AND** the field is labelled "Another place"

### Requirement: Helper text of the search
The helper text of the search field SHALL be "Type the name of a town or city.", "Searching…" while the search runs, "Choose one of these." with the places found listed below it (for example "Berlin, Land Berlin, Germany"), "No place of this name was found.", or, with the field in `error`, "The search didn't work. Check the phone's connection."

#### Scenario: Search running
- **WHEN** a search runs
- **THEN** the helper text says "Searching…"

#### Scenario: Nothing found
- **WHEN** a search finds no place
- **THEN** the helper text says "No place of this name was found."

#### Scenario: Search failed
- **WHEN** the search fails
- **THEN** the field is in `error` and the helper text says "The search didn't work. Check the phone's connection."

### Requirement: Use the current location
The screen SHALL have the row "Use the current location" / "Where the phone was last, else the place above", with a switch. The switch SHALL be disabled until a place is chosen. Turning it on SHALL ask for the location permission first; a refusal leaves it off.

#### Scenario: No place chosen
- **WHEN** no place is chosen
- **THEN** the switch is disabled

#### Scenario: Permission refused
- **WHEN** the user turns the switch on and refuses the location permission
- **THEN** the switch stays off

#### Scenario: Permission granted
- **WHEN** the user turns the switch on and allows the location permission
- **THEN** the switch is on

### Requirement: Language of the forecast
The screen SHALL have the row "Language" / "Of the forecast", with the value on the right: "Auto: the phone's language" (the default), "English" or "German". It opens a list like the pickers of `alarm-settings-screen`.

#### Scenario: Default language
- **WHEN** no language has been chosen
- **THEN** the row shows "Auto: the phone's language"

### Requirement: Show the forecast
The screen SHALL have an outlined button "Show the forecast", disabled until a place is chosen. Below it, in `onSurfaceVariant` (`bodyMedium`), a line SHALL say "Getting the forecast…", then the sentence the next alarm would say, or "The forecast can't be had right now. Check the phone's connection." A new choice removes the line.

#### Scenario: Forecast shown
- **WHEN** the user taps "Show the forecast" and the forecast arrives
- **THEN** the line says "Getting the forecast…" and then the sentence the next alarm would say

#### Scenario: Forecast fails
- **WHEN** the forecast can't be got
- **THEN** the line says "The forecast can't be had right now. Check the phone's connection."

#### Scenario: New choice
- **WHEN** a forecast line is shown and the user changes the place, the language or the location switch
- **THEN** the line is removed

### Requirement: Turn off weather
The screen SHALL have a text button "Turn off weather", disabled while the weather is off. It SHALL forget the place.

#### Scenario: Weather turned off
- **WHEN** a place is chosen and the user taps "Turn off weather"
- **THEN** the place is forgotten and the "Weather" row of the alarm settings says "Off"

#### Scenario: Weather already off
- **WHEN** the weather is off
- **THEN** "Turn off weather" is disabled

### Requirement: A change asks for a new plan
Every change on the screen SHALL send `ReplanRequested` to the planner (see `planner-state-machine`).

#### Scenario: Place stored
- **WHEN** a place is stored
- **THEN** `ReplanRequested` is sent

### Requirement: Weather row of the alarm settings
The "Weather" row of `alarm-settings-screen` SHALL say "Off", the place ("Berlin"), or "Current location, else Berlin" when the current location is used.

#### Scenario: Place without the current location
- **WHEN** Berlin is chosen and "Use the current location" is off
- **THEN** the row says "Berlin"

### Requirement: Weather on the wake-up screen
On the wake-up screen and in the media notification, the weather SHALL show as "The weather" with the place, while it is got after the feed and while it is said (see `wake-up-screen` and `notifications`).

#### Scenario: Weather being said
- **WHEN** the forecast for Berlin is got or said after the feed
- **THEN** the wake-up screen and the media notification show "The weather" with "Berlin"
