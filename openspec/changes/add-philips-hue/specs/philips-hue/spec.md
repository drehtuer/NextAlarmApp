# Spec Delta

## Purpose

Lets an alarm bring up the bedroom's Philips Hue lights with a scene, a ramp-up and a maximum brightness, optionally before the alarm for a sunrise effect, without making the alarm depend on the light.

## ADDED Requirements

### Requirement: Local pairing with the bridge
The app SHALL pair with the Hue bridge once, through the bridge's local API in the home network, by asking the user to press the bridge's link button, and SHALL store the returned application key. It MUST NOT need a Hue account, cloud access or a proprietary SDK, so that the app stays fit for F-Droid.

#### Scenario: Pairing
- **WHEN** the user starts pairing and presses the bridge's link button
- **THEN** the app stores the bridge's application key and can list the bridge's scenes

#### Scenario: Link button not pressed
- **WHEN** the user starts pairing and does not press the link button
- **THEN** no key is stored and the app is not paired

### Requirement: Scene with ramp-up and maximum brightness
With an alarm, the app SHALL recall a scene chosen from those stored on the bridge, with the ramp-up as the transition duration and the maximum brightness set in NextAlarm. The colours SHALL come from the scene; NextAlarm MUST NOT set colours itself. The Hue app's own wake-up automations SHALL NOT be used, as they would not follow the calendar.

#### Scenario: Alarm with a scene
- **WHEN** an alarm starts and a scene is chosen
- **THEN** the app recalls the scene with the configured transition and brightness, in one request

### Requirement: Lead time
The scene SHALL start the configured lead time before the alarm, for a sunrise effect. The default lead time SHALL be 0, at which the scene starts with the alarm.

#### Scenario: Lead time set
- **WHEN** an alarm at 06:30 has a lead time of 20 minutes
- **THEN** the scene is recalled at 06:10 and the alarm rings at 06:30

#### Scenario: Default lead time
- **WHEN** no lead time is set
- **THEN** the scene is recalled when the alarm starts

### Requirement: The light is never turned off automatically
The app MUST NOT turn the light off on Dismiss, on Snooze or at the end of the wake-up automation. The light is turned off only by a silent alarm made for that.

#### Scenario: Dismiss
- **WHEN** the user dismisses an alarm that recalled a scene
- **THEN** the light stays as it is

### Requirement: The light never holds up an alarm
If the bridge cannot be reached, or does not answer, the alarm SHALL ring normally, without the light (fail-safe).

#### Scenario: Bridge unreachable
- **WHEN** an alarm starts and the bridge cannot be reached
- **THEN** the alarm rings as it would without Hue

### Requirement: Works before the first unlock
The bridge address, the application key and the light settings SHALL be stored in device-protected storage and be part of the alarm's snapshot, so that the scene is recalled also before the first unlock after a reboot.

#### Scenario: Reboot during the night
- **WHEN** the phone rebooted and has not been unlocked when an alarm with a scene starts
- **THEN** the app recalls the scene from the stored settings
