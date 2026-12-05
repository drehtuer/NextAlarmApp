# Proposal

## Why

Everything in the specs is implemented and unit tested, and most of it has been checked on the Pixel 10a with the project owner. A few checks on the phone are still open. They need someone at the phone, and some of them need real mornings, so they are kept here until they are done.

## What Changes

- Check a local aCalendar calendar as an alarm calendar (DAVx⁵ and the `Instances` range are already checked).
- Use the app over several real mornings.
- See the quick settings tile in the phone's real System UI.
- Hear the pause between the feed and the weather.

No behaviour changes. A check that finds a fault starts a change of its own, with the specs it affects.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

None: this change only verifies behaviour the specs already describe.

## Impact

None on the code. Done on the Pixel 10a with wireless debugging, see `docs/development.adoc#running-on-the-pixel-10a`.
