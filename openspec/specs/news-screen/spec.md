# news-screen Specification

## Purpose
Screen 6, "News", reached from the "News" row of the alarm settings: the user gives the address of an RSS or podcast feed, tests it, and sets how long and how the news plays after an alarm is dismissed. How feeds are fetched and played is defined in `news-feeds` and `wake-up-automation`.

## Requirements

### Requirement: Top bar and lead
The screen SHALL show the top bar "News" and the lead "After you dismiss an alarm, NextAlarm can read an RSS feed aloud, or play the latest episode of a podcast."

#### Scenario: Screen opened
- **WHEN** the user opens the news screen
- **THEN** the top bar says "News" and the lead text is shown

### Requirement: Feed address field
The screen SHALL have an outlined text field labelled "Feed address", with the placeholder "https://…". Its helper text SHALL be "Paste the address of an RSS or podcast feed.", then "RSS feed found." or "Podcast found." once one is detected.

#### Scenario: Empty field
- **WHEN** the field is empty
- **THEN** it shows the placeholder "https://…" and the helper text "Paste the address of an RSS or podcast feed."

#### Scenario: Podcast detected
- **WHEN** the address in the field is detected as a podcast feed
- **THEN** the helper text says "Podcast found."

### Requirement: Feed detection while typing
Detection SHALL start 0.8 seconds after the typing has paused, for anything that is an http or https address. An address that gives no feed SHALL NOT be complained about, as it may still be being typed. Only "Test playback" shows the failed state.

#### Scenario: Typing paused on an address
- **WHEN** the user types an https address and stops typing for 0.8 seconds
- **THEN** detection starts for that address

#### Scenario: Address without a feed
- **WHEN** detection finds no feed at the address
- **THEN** the field shows no error and no failure banner is shown

#### Scenario: Not a web address
- **WHEN** the field holds text that is not an http or https address
- **THEN** no detection starts

### Requirement: Detected feed card
A detected feed SHALL be shown on a `surfaceContainer` card with a `primaryContainer` icon tile, with three lines: the kind ("RSS feed · read aloud" or "Podcast · latest episode plays"), the feed name, and a detail line ("12 headlines today" or "Deutschlandfunk · today, 18 min").

#### Scenario: RSS feed detected
- **WHEN** an RSS feed is detected
- **THEN** the card shows "RSS feed · read aloud", the feed's name and its detail line

### Requirement: Detail line of the feed card
For an RSS feed, the detail line SHALL count the entries of today ("12 headlines today"), or all of them ("12 headlines") if there are none of today or the feed has no dates. A podcast SHALL show what its feed gives of "Deutschlandfunk · today, 18 min", with "yesterday" or "4 November" as the day, and no line if it gives nothing.

#### Scenario: RSS feed without dates
- **WHEN** an RSS feed with 12 entries has no dates
- **THEN** the detail line says "12 headlines"

#### Scenario: RSS feed with nothing from today
- **WHEN** none of the 12 entries of an RSS feed is from today
- **THEN** the detail line says "12 headlines"

#### Scenario: Podcast episode from yesterday
- **WHEN** a podcast's latest episode is from yesterday and 18 min long, from the publisher Deutschlandfunk
- **THEN** the detail line says "Deutschlandfunk · yesterday, 18 min"

#### Scenario: Podcast feed gives nothing
- **WHEN** a podcast feed gives no publisher, day or length
- **THEN** the card has no detail line

### Requirement: Storing a found feed
A feed that was found, by detection or by a test, SHALL be stored at once together with its title, and SHALL ask for a new plan (`ReplanRequested`, see `planner-state-machine`). A broken address SHALL never be stored. A feed with nothing in it to read or play counts as broken.

#### Scenario: Feed detected
- **WHEN** detection finds a podcast feed
- **THEN** the feed and its title are stored at once and `ReplanRequested` is sent

#### Scenario: Empty feed
- **WHEN** the feed at the address has nothing in it to read or play
- **THEN** it is not stored

### Requirement: Maximum duration
The screen SHALL have the row "Maximum duration" / "Playback stops after this", with a − / + stepper showing the value, for example "15 min". The stepper SHALL go from 1 to 60 min in steps of 1, with 15 min as the default. A stored value outside that range is taken back into it.

#### Scenario: Default
- **WHEN** no maximum duration has been set
- **THEN** the stepper shows "15 min"

#### Scenario: Upper end
- **WHEN** the stepper shows "60 min"
- **THEN** "+" does not raise it further

#### Scenario: Stored value out of range
- **WHEN** the stored maximum duration is 90 min
- **THEN** the stepper shows "60 min"

### Requirement: When a feed setting counts
A change of the maximum duration, the pause or the language SHALL count for the stored feed at once. Without a stored feed, it SHALL be kept for the feed that is found next. The stepper SHALL be disabled while a test runs, and the test keeps the limit it started with.

#### Scenario: Change without a stored feed
- **WHEN** no feed is stored and the user sets the maximum duration to 20 min, then a feed is found
- **THEN** the feed is stored with a maximum duration of 20 min

#### Scenario: Stepper during a test
- **WHEN** a test is running
- **THEN** the stepper is disabled and the test stops at the limit it started with

### Requirement: Pause after the title
The screen SHALL have the row "Pause after the title" / "Silence before the feed, and before the weather", with the value on the right: "None", "0.5 s", "1 s" (the default), and so on up to "5 s". It opens a list to pick from, like the pickers of `alarm-settings-screen`.

#### Scenario: Default pause
- **WHEN** no pause has been set
- **THEN** the row shows "1 s"

### Requirement: Language of an RSS feed
The screen SHALL have the row "Language" / "For RSS feeds read aloud", with the value on the right: "Auto: as the feed says" (the default), or a language by its English name, such as "German (Germany)". Its list SHALL have auto first, then the languages of the phone's speech engine, by name.

#### Scenario: List opened
- **WHEN** the user taps "Language"
- **THEN** the list shows "Auto: as the feed says" first, then the languages of the phone's speech engine by their English names, by name

### Requirement: Test playback button
The screen SHALL have a filled "Test playback" button with a play icon, disabled while the address is empty. While the test plays, the button SHALL read "Stop test", with a progress bar and a progress line such as "Playing “Der Tag” · 0:42 of 15:00".

#### Scenario: Empty address
- **WHEN** the address field is empty
- **THEN** "Test playback" is disabled

#### Scenario: Test running
- **WHEN** the user taps "Test playback" and the feed plays
- **THEN** the button reads "Stop test" and the progress bar and line are shown

### Requirement: Progress line of the test
While the feed is on its way, the progress line SHALL say "Getting the news · tagesschau.de" (with the feed's host). An episode shorter than the maximum duration SHALL count up to its own end: "Playing “Der Tag” · 0:42 of 10:00". The bar SHALL move without a value until the sound has started.

#### Scenario: Feed on its way
- **WHEN** a test has started and the feed is still being fetched
- **THEN** the line says "Getting the news · tagesschau.de" and the bar moves without a value

#### Scenario: Short episode
- **WHEN** a test plays an episode of 10 min with a maximum duration of 15 min
- **THEN** the line counts up to "10:00"

### Requirement: When the test stops
The test SHALL stop at "Stop test", on leaving the screen, when the screen is hidden (also by a ringing alarm), when the address changes, and at the maximum duration.

#### Scenario: Alarm rings during a test
- **WHEN** a test plays and an alarm starts to ring
- **THEN** the test stops

#### Scenario: Address changed
- **WHEN** a test plays and the user changes the address
- **THEN** the test stops

### Requirement: Interrupted test is no failure
A call or other audio that ends a test, or a call that keeps one from starting, SHALL NOT count as a failure of the feed: the test just ends, without a banner.

#### Scenario: Call during a test
- **WHEN** a call comes in while a test plays
- **THEN** the test ends and no failure banner is shown

#### Scenario: Test during a call
- **WHEN** the user taps "Test playback" during a call
- **THEN** the test doesn't start and no failure banner is shown

### Requirement: Test failed
When a test fails, the field SHALL show a 2 dp `error` border and the helper text "This address didn't return a feed.", and an `errorContainer` banner SHALL read: "Test failed. The server answered “404 Not Found”. Check the address, then try again. Until it works, alarms skip the news.", with "Test failed." in bold.

#### Scenario: Server answers 404
- **WHEN** the test gets the answer “404 Not Found” and no other feed is stored
- **THEN** the field has the error border and the helper text "This address didn't return a feed."
- **AND** the banner reads "Test failed. The server answered “404 Not Found”. Check the address, then try again. Until it works, alarms skip the news."

### Requirement: End of the failure banner
A failed test SHALL leave what is stored alone, so the end of the banner depends on it. If a different feed is stored, the banner SHALL end with "Until it works, alarms keep using tagesschau.de." (with the stored feed's name) instead of "Until it works, alarms skip the news.", as those alarms do not skip the news.

#### Scenario: Different feed stored
- **WHEN** tagesschau.de is stored and a test of another address fails
- **THEN** tagesschau.de stays stored
- **AND** the banner ends with "Until it works, alarms keep using tagesschau.de."

### Requirement: Failure reasons of the address and the server
The banner of a failed test SHALL name the reason, followed by "Check the address, then try again." and the end of the banner. For the address and the server, the reasons are:

- Not a web address: "This isn't a web address: it has to start with https:// or http://."
- An answer from the server: "The server answered “404 Not Found”."
- No message from the server: "The server answered “500”."
- No connection: "The server can't be reached, or the phone has no connection."

#### Scenario: No connection
- **WHEN** a test fails because the server can't be reached
- **THEN** the banner reads "Test failed. The server can't be reached, or the phone has no connection. Check the address, then try again." followed by the end of the banner

#### Scenario: Status without a message
- **WHEN** the server answers with status 500 and no message
- **THEN** the banner says "The server answered “500”."

### Requirement: Failure reasons of the answer
For an answer that can't be used, the banner of a failed test SHALL name the reason, followed by "Check the address, then try again." and the end of the banner:

- Too large: "The answer is too large to be read as a feed."
- Not a feed: "The answer isn't a feed NextAlarm can read."
- Nothing in it: "The feed has nothing in it to play."

#### Scenario: Answer is a web page
- **WHEN** the address returns something that isn't a feed NextAlarm can read
- **THEN** the banner says "The answer isn't a feed NextAlarm can read. Check the address, then try again." followed by the end of the banner

#### Scenario: Feed without entries
- **WHEN** the feed has nothing in it to play
- **THEN** the banner says "The feed has nothing in it to play." and the feed is not stored

### Requirement: RSS feed over plain http
An RSS feed over plain http (at its address or at a redirect) SHALL NOT be used, as plain http is only allowed for podcasts (see `news-feeds`). The helper text SHALL be "RSS feeds need an https address.", the field SHALL show its error border, and the banner SHALL be titled "This feed can't be used." and read "This RSS feed uses plain http, which NextAlarm only allows for podcasts. Use its https address.", followed by the end of the banner.

#### Scenario: Test of an http RSS feed
- **WHEN** the user tests an http address that gives an RSS feed
- **THEN** the feed is not stored, and the helper text says "RSS feeds need an https address."
- **AND** the banner titled "This feed can't be used." is shown

#### Scenario: Redirect to plain http
- **WHEN** an https address redirects to an RSS feed over plain http
- **THEN** the feed is treated as an RSS feed over plain http

### Requirement: Plain http shown by detection
Unlike other failures, detection SHALL show the plain-http failure too, without a test: the address is complete, and it also explains why alarms skip a feed that was stored before this rule.

#### Scenario: Detection of an http RSS feed
- **WHEN** detection finds an RSS feed over plain http
- **THEN** the helper text, the error border and the banner "This feed can't be used." are shown without a test

### Requirement: Feed that won't play
When a test finds the feed but it won't play, the screen SHALL keep the feed's card and the helper text of a found feed, and the field SHALL have no error border. The feed stays stored, as the failure can be the phone's. The banner reads, followed by the end:

- RSS: "The feed was found, but the phone couldn't read it aloud. Check its text-to-speech settings, then try again."
- Podcast: "The podcast was found, but its latest episode wouldn't play. Check the connection, then try again."

#### Scenario: Speech engine fails
- **WHEN** a test finds an RSS feed but the phone can't read it aloud
- **THEN** the card and "RSS feed found." stay, the field has no error border, and the feed stays stored
- **AND** the banner says "The feed was found, but the phone couldn't read it aloud. Check its text-to-speech settings, then try again."

### Requirement: Turn off news
The screen SHALL have a text button "Turn off news", which empties the field and stores no news. It SHALL be disabled when there is nothing to turn off. Emptying the field SHALL NOT turn the news off: only the button does. Coming back to the screen shows what is stored.

#### Scenario: News turned off
- **WHEN** a feed is stored and the user taps "Turn off news"
- **THEN** the field is emptied, no news is stored, and the "News" row of the alarm settings says "Off"

#### Scenario: Field emptied by hand
- **WHEN** a feed is stored and the user empties the field and leaves the screen
- **THEN** the feed stays stored, and coming back shows it in the field

#### Scenario: Nothing to turn off
- **WHEN** no news is stored
- **THEN** "Turn off news" is disabled
