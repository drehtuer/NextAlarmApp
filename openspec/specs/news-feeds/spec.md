# news-feeds Specification

## Purpose
Fetching and reading the feed that the user chose as the news source: telling an RSS feed from a podcast, finding what to read or play, test playback on the news screen, and the limits that protect the app from hostile feeds. The wake-up automation (`wake-up-automation`) and the news screen (`news-screen`) both use it.

## Requirements

### Requirement: What a feed fetch returns
Fetching a feed SHALL return what is at an address: the kind (RSS or podcast), the name, the entries and the latest episode, or the reason there is none. The wake-up automation and the news screen both fetch feeds this one way.

#### Scenario: Readable RSS feed
- **WHEN** an address that serves an RSS feed is fetched
- **THEN** the result has the kind RSS, the feed's name and its entries

#### Scenario: Nothing usable at the address
- **WHEN** an address yields no feed or no episode
- **THEN** the result gives the reason there is none

### Requirement: Podcast or RSS
A feed with an audio enclosure SHALL be a podcast; any other feed is an RSS feed. A podcast's latest episode is the one with the newest date, or the first one if it has no dates.

#### Scenario: Feed with audio enclosures
- **WHEN** a feed's entries have audio enclosures with dates
- **THEN** the feed is a podcast and its latest episode is the one with the newest date

#### Scenario: Podcast without dates
- **WHEN** a podcast feed's episodes have no dates
- **THEN** its latest episode is the first one in the feed

#### Scenario: Feed without audio
- **WHEN** a feed has no audio enclosure
- **THEN** it is an RSS feed

### Requirement: Feed formats
The app SHALL understand RSS 2.0, RSS 1.0 and Atom.

#### Scenario: Atom feed
- **WHEN** the address serves an Atom feed
- **THEN** it is read like an RSS 2.0 feed

### Requirement: What is read aloud
For an RSS feed, the title and the description of each entry SHALL be read aloud, as plain text, in the order of the feed.

#### Scenario: Entries with markup
- **WHEN** an entry's description contains HTML markup
- **THEN** its title and description are read as plain text, without the markup

#### Scenario: Order of the entries
- **WHEN** a feed has several entries
- **THEN** they are read in the order of the feed

### Requirement: Test playback
Test playback on the news screen SHALL play by the same rules as an alarm, because it runs on the same code: it plays the feed it has just fetched as the news of an alarm that exists nowhere else. So it uses the media stream, the same limits and the same fallbacks, but none of the automation's state, its notification or its foreground service. That is enough, as a test only runs while the screen can be seen.

#### Scenario: Test plays like an alarm
- **WHEN** the user starts a test on the news screen
- **THEN** the feed plays on the media stream with the same maximum duration and fallbacks as at an alarm
- **AND** no media notification is posted and the automation's state is not touched

### Requirement: Failed test
A test SHALL count as failed if the news ended before anything was heard (no entry was read to its end and no episode started) and before the limit, unless a call or other audio ended it. A test ended by a call or by other audio before anything was heard is no failure of the feed, so it ends without a banner.

#### Scenario: Test in which nothing was heard
- **WHEN** a test ends before any entry was read to its end or any episode started, before the limit, and not because of a call or other audio
- **THEN** the test counts as failed

#### Scenario: Test that reached the limit
- **WHEN** a test is ended by the maximum duration
- **THEN** it does not count as failed

#### Scenario: Test ended by a call
- **WHEN** a call or other audio ends a test before anything was heard
- **THEN** the test does not count as failed and ends without a banner

### Requirement: No DOCTYPE
Feeds come from servers the user does not control, so they SHALL be treated as hostile. A document with a DOCTYPE is refused, which rules out entity expansion and external entities. The refusal works the same on the JVM and on the phone.

#### Scenario: Feed with a DOCTYPE
- **WHEN** a feed document contains a DOCTYPE
- **THEN** the feed is refused and nothing in it is expanded or loaded

### Requirement: Size limits
At most 16 MiB of a feed SHALL be downloaded, counted after decompression, and the text and the number of entries are limited.

#### Scenario: Oversized feed
- **WHEN** a feed is larger than 16 MiB after decompression
- **THEN** no more than 16 MiB are downloaded

#### Scenario: Compressed feed
- **WHEN** a feed is served compressed and its decompressed size is over 16 MiB
- **THEN** the limit applies to the decompressed size

### Requirement: Allowed addresses
Only http and https addresses SHALL reach the network or the media player, also for redirects and enclosures. A feed cannot make the player open a local file.

#### Scenario: Enclosure pointing to a local file
- **WHEN** a feed's enclosure is a `file:` or `content:` address
- **THEN** the media player does not open it

#### Scenario: Redirect to another scheme
- **WHEN** a feed address redirects to an address that is neither http nor https
- **THEN** the redirect is not followed

### Requirement: Plain http for podcasts only
Plain http SHALL be allowed for podcast feeds and their episodes only. Many podcast feeds and their audio still use it, so the app allows cleartext traffic (`usesCleartextTraffic`), which Android can only do for all of the app, and sets the limit itself. Nothing but public feeds travels over plain http.

#### Scenario: Podcast over http
- **WHEN** a podcast feed and its episode are at plain http addresses
- **THEN** the feed is read and the episode plays

### Requirement: Insecure RSS feed refused
Every address on the way to a feed SHALL count: a feed that turns out to be RSS or Atom is refused as an insecure feed if any of them was plain http, whether the first one or a redirect, even if the last one was https. Everything that fetches a feed goes through this check, so a stored address gets no way around it: when the alarm comes, the news step ends with `NewsDone` (failed), like for any feed that can't be read.

#### Scenario: RSS feed over http
- **WHEN** an RSS or Atom feed is at a plain http address
- **THEN** the feed is refused as an insecure feed

#### Scenario: http redirect to https
- **WHEN** a plain http address redirects to an https address that serves an RSS feed
- **THEN** the feed is refused as an insecure feed

#### Scenario: Stored insecure address at the alarm
- **WHEN** the stored news source is an RSS feed reached over plain http and the alarm's news step starts
- **THEN** the news step ends with `NewsDone` (failed), like for any feed that can't be read

### Requirement: Network time limits
A feed download SHALL be given 10 seconds to connect, 15 seconds per read and 60 seconds for the whole download, and follow at most 5 redirects.

#### Scenario: Slow server
- **WHEN** a server takes longer than 60 seconds to deliver the whole feed
- **THEN** the download is given up

#### Scenario: Too many redirects
- **WHEN** an address redirects more than 5 times
- **THEN** the fetch fails

#### Scenario: Server that does not answer
- **WHEN** the connection is not made within 10 seconds, or a read waits longer than 15 seconds
- **THEN** the download is given up
