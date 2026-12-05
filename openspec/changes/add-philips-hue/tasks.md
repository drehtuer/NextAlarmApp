# Tasks

## 1. Decisions

- [ ] 1.1 Decide Q-H5 (how a silent alarm is marked) with the project owner, record the answer in design.md and add the delta for the silent alarm to `specs/` (`philips-hue`, and `alarm-calendars` / `alarm-planning` if they change); verify with `openspec validate add-philips-hue --strict`

## 2. Pairing

- [ ] 2.1 Discover the bridge address in the home network and pair through the link button, behind a thin interface in `domain`; verify with unit tests of the pairing flow against a fake bridge (success, link button not pressed, bridge unreachable)
- [ ] 2.2 Store the bridge address and application key in device-protected storage; verify with a Robolectric test that they survive a restart and are readable before the first unlock
- [ ] 2.3 Hue settings screen, from the alarm settings: pair, choose a scene, ramp-up, maximum brightness, lead time; verify with Compose UI tests of every state, and add its wording to the specs

## 3. Scene recall

- [ ] 3.1 (device) Test the bridge's limit on the transition time with a 30-minute ramp and answer Q-H4 in design.md
- [ ] 3.2 Recall the chosen scene with the alarm, with the ramp-up as transition and the maximum brightness, in one request; verify with unit tests of the request and of the fail-safe path (bridge unreachable, timeout: the alarm rings unchanged)
- [ ] 3.3 Add the light settings to the settings and the alarm snapshot, with a Room migration that keeps existing data; verify with a migration test

## 4. Lead time

- [ ] 4.1 Register an exact alarm for the lead time before the alarm, and cancel or move it with the alarm; verify with unit tests of planning, refresh and removal, and of a lead time of 0

## 5. Silent alarm

- [ ] 5.1 Implement the silent alarm as decided in 1.1, which turns the light off and does nothing else; verify with unit tests and, if a state machine changes, a test for every (state, event) pair

## 6. On the phone

- [ ] 6.1 (device) Pair with the real bridge, ring an alarm with a scene and a lead time, and reboot before an alarm without unlocking; verify the light comes up and the alarm rings when the bridge is switched off

## Workflow follow-up

- Archive the change once it is merged and checked on the phone (`openspec archive add-philips-hue`).
