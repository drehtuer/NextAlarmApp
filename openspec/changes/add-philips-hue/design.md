# Design

## Context

See proposal.md for why. Alarms are planned from the calendar and ring from a self-contained snapshot in device-protected storage, also before the first unlock after a reboot (`alarm-reliability`). Anything added to an alarm must keep that: it may not hold up the ringing, and it must work from the snapshot alone.

## Goals / Non-Goals

**Goals:**

- One request to the bridge per alarm, at the start of the ramp.
- Works before the first unlock, like the wake-up automation.

**Non-Goals:**

- Setting colours: they come from the scene, made in the Hue app.
- The Hue app's wake-up automations, a Hue account or remote (cloud) access.
- Turning the light off on Dismiss or at the end of the wake-up automation.

## Decisions

- **Interface: the bridge's local REST API (CLIP v2, HTTPS in the home network).** The app pairs once by asking the user to press the bridge's link button and stores the returned application key. No Hue account, no cloud access and no proprietary SDK are needed, so the app stays fit for F-Droid. Alternative: the Hue cloud API, which needs an account and works through a third party.
- **Scenes come from the bridge.** Scenes are stored on the bridge, not in the Hue app, so NextAlarm can list them and recall one. A recall can carry a transition duration and a brightness, so the ramp-up and the maximum brightness come from NextAlarm while the colours come from the scene. Alternative: NextAlarm sets the lights itself, which would duplicate the Hue app's scene editor.
- **The bridge runs the transition.** The phone sends one request at the start and nothing during the ramp, so the ramp goes on even if the phone sleeps or loses the network. Whether the bridge's limit on the transition time suffices is Q-H4.
- **Lead time: an exact alarm of its own** before the actual one, registered and cancelled together with it. At the default of 0 the scene starts with the alarm.
- **Storage:** the bridge address, the application key and the light settings in device-protected storage, and the light settings in each alarm's snapshot, like the news and the weather.
- **Failure:** the request needs the home network. If the bridge cannot be reached, the alarm rings normally (fail-safe); the light is left out without holding anything up.

## Risks / Trade-offs

- [The bridge limits a recall's transition time, so a long ramp (e.g. 30 min) may not fit in one request] → Test against the bridge first (Q-H4); step the brightness from the phone only if needed.
- [The home network may not be up before the first unlock] → The alarm does not depend on the light; the scene is left out.
- [The application key grants control of the lights] → Kept in the app's device-protected storage only, never logged or exported.

## Open Questions

- **Q-H4:** The bridge limits the transition time of a recall. Is that enough for long ramps (e.g. 30 min), or does the app have to step the brightness itself? Proposed: test against the bridge during implementation (task 3.1); step manually only if needed.
- **Q-H5:** A second, silent alarm turns the light off, but every event in the alarm calendars is a normal alarm and event fields carry no format. How is a silent alarm marked? Proposed: a separate calendar, chosen in the Hue settings, whose events only turn the light off. This keeps the rule that titles and descriptions have no format. This changes the specs (`alarm-calendars`, `alarm-planning`), so it must be decided before group 5 (task 1.1).
