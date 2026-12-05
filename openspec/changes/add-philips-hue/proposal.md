# Proposal

## Why

An alarm wakes the user with sound alone. With the Philips Hue lights in the bedroom, a light that rises slowly with the alarm, or a little before it like a sunrise, makes waking up gentler. The Hue app's own wake-up automations cannot do this for NextAlarm, because they run on the bridge on their own schedule and would not follow the calendar.

## What Changes

- Pair NextAlarm once with the Hue bridge in the home network, through the bridge's local API, without a Hue account, cloud access or proprietary SDK.
- With an alarm, recall a Hue scene chosen from those stored on the bridge, with a ramp-up and a maximum brightness set in NextAlarm. The colours come from the scene.
- An optional lead time starts the scene before the alarm, for a sunrise effect.
- A silent alarm turns the light off at a set time; the light is never turned off automatically otherwise.
- The light never holds up an alarm: if the bridge cannot be reached, the alarm rings as normal.

## Capabilities

### New Capabilities

- `philips-hue`: pairing with the Hue bridge, the scene recalled with an alarm, its ramp-up, maximum brightness and lead time, and the silent alarm that turns the light off.

### Modified Capabilities

None yet. The silent alarm (Q-H5 in design.md) will modify how alarms come from the calendars (`alarm-calendars`, `alarm-planning`) once it is decided; its delta is added then.

## Impact

- New settings screen for Hue, reached from the alarm settings (`alarm-settings-screen`), and new settings and snapshot fields (`settings-storage`, with a schema migration).
- A second exact alarm before an alarm with a lead time (`alarm-ringing`).
- Network access in the home network, also before the first unlock; the bridge address, application key and light settings in device-protected storage.
- No new proprietary dependency: the bridge's local REST API (CLIP v2) over HTTPS.
