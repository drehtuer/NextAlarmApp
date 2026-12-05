# Design

## Context

The specs in `openspec/specs` were moved from the earlier documents without changing their meaning. Where those documents were unclear, the specs keep the unclear wording. Each question below gives that wording, what the code does today, and a proposed answer.

## Goals / Non-Goals

**Goals:**

- Every question answered and the specs exact.

**Non-Goals:**

- Other changes to the wording or the behaviour.

## Decisions

None yet; see Open Questions.

## Risks / Trade-offs

- [A spec that follows the code may freeze an accident] → Each question is decided on its own, not by copying the code.

## Open Questions

- **Q-S1: Fail-safe wording when the alarms could not be updated.** `notifications` ("Fail-safe warning") and `home-screen` (fail-safe banner) have their own texts for `CALENDAR_GONE` and `NO_CALENDAR`, and "In general" otherwise: "NextAlarm can't read your calendar. Alarms already planned will still ring." The code uses that general text for `NO_PERMISSION`, `READ_FAILED` and `APPLY_FAILED`. With `APPLY_FAILED` the calendar was read, but the alarms couldn't be updated, which diagnostics already words differently ("the alarms couldn't be updated", "NextAlarm keeps trying. If this lasts, restart the phone."). Proposed: a text of its own for `APPLY_FAILED` on the notification and the banner, matching diagnostics; this is a code change too.
- **Q-S2: When the "Feed unavailable" notification appears.** `notifications` has its wording ("The feed isn't available", the feed's title, "Open history"), but no source said when it is posted; the spec says "when a feed couldn't be loaded after an alarm". The code posts it when the news step ends because the feed can't be had (no network, unreadable, empty, no episode), under one fixed notification id, so a new one replaces the last. Proposed: specify exactly that, and cross-reference `wake-up-automation` ("Feed that can't be had").
- **Q-S3: The calendar line on screen 3 and screen 7.** `settings-screen` says its "Alarm calendars" line is the same as "Calendar" on screen 7, and `diagnostics-screen` says that line sums up the calendars as on screen 3; only screen 7 lists the variants "Can't be read right now", "No longer on this phone. Untick and choose again" and "NextAlarm · DAVx⁵. 1 no longer on this phone". The code builds both lines with the same function, so screen 3 shows the variants too. Proposed: define the line once, with every variant, in `settings-screen`, and have `diagnostics-screen` refer to it.
- **Q-S4: The home footer.** `home-screen` gives only examples: "From the calendar “NextAlarm” (DAVx⁵). Checked today at 19:58." and, with several, "From the calendars “NextAlarm” (DAVx⁵) and “Special cases”.". The code puts the account in brackets only for a DAVx⁵ calendar, adds "Checked …" after every variant once the planner has run, and leaves out the "From the calendar …" sentence when no chosen calendar is on the phone (the footer is then only "Checked …", or nothing). Proposed: specify these three rules.
- **Q-S5: Download and text limits.** `news-feeds` says "text and the number of entries are limited" without numbers, and `weather` says "64 KB". The code limits a feed to 100 entries, an entry's title to 500 characters and its summary to 3,000 (raw text read to 32,000), the feed's name to 200, and an Open-Meteo answer to 64 KiB (65,536 bytes; the feed limit is 16 MiB). Proposed: put these numbers into the specs, with KiB/MiB.
