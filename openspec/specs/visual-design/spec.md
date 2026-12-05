# visual-design Specification

## Purpose
The visual language of every NextAlarm screen: direction, themes, colours, type, shapes, spacing, sizes and icons, taken from the design system Cloudsync, which NextAlarm shares with NextGallery. Sources, for reference only (private claude.ai artifacts of the project owner; this specification is complete without them): the design system Cloudsync at https://claude.ai/artifact/X3aFsDXLL1qTFopup2nsA4 and the clickable prototype of all nine screens, with every state in its Tweaks panel, and a notifications board, at https://claude.ai/artifact/Uzr6b5Y178x4HHngg47TNL.

## Requirements

### Requirement: Calm Material 3 direction
The app SHALL look like calm, native Material 3 on neutral greys, with one brand blue, and SHALL use colour only where it carries meaning: the next alarm, warnings and outcomes.

The app has to say "you can trust this" at a glance, mostly half asleep in a dark room.

#### Scenario: Colour carries meaning
- **WHEN** a screen element is neither the next alarm, a warning nor an outcome
- **THEN** it is drawn in the neutral greys of the scheme, not in an accent colour

### Requirement: Themes follow the system except at night
Screens 1 to 7 SHALL follow the system light/dark setting (the phone runs dark), and screens 8 (`alarm-screen`) and 9 (`wake-up-screen`) SHALL always use the night theme, true black, whatever the system setting.

Black has no glare in a dark room and saves power on the OLED screen. Screens 8 and 9 use a dark colour scheme built from the night colours.

#### Scenario: Light system setting on a configuration screen
- **WHEN** the system is set to light and the user opens screens 1 to 7
- **THEN** they use the light scheme

#### Scenario: Dark system setting on a configuration screen
- **WHEN** the system is set to dark and the user opens screens 1 to 7
- **THEN** they use the dark scheme

#### Scenario: Alarm screen with a light system setting
- **WHEN** an alarm rings while the system is set to light
- **THEN** screen 8 uses the night colours on a true black background

#### Scenario: Wake-up screen with a light system setting
- **WHEN** screen 9 opens while the system is set to light
- **THEN** it uses the night colours on a true black background

### Requirement: Night screens never flash
The windows of screens 8 and 9 SHALL be black from the start, so that nothing flashes before their content is drawn.

#### Scenario: Alarm screen opens in a dark room
- **WHEN** screen 8 opens while the system is set to light
- **THEN** no non-black frame is shown before the screen's content is drawn

### Requirement: Window theme matches the app theme
The window theme SHALL match the in-app theme in both light and dark mode: the same background colours and transparent system bars.

#### Scenario: Window background before the content is drawn
- **WHEN** a screen of 1 to 7 opens in dark mode
- **THEN** the window background shown before the content is drawn is the dark `background` colour
- **AND** the system bars are transparent

### Requirement: No dynamic colour
The app SHALL NOT use dynamic colour; it SHALL use the fixed palette of this specification.

Warning and outcome colours must look the same on every wallpaper.

#### Scenario: Wallpaper change
- **WHEN** the user changes the wallpaper
- **THEN** every colour in the app stays the same

### Requirement: Fixed Material 3 colour scheme
The Material 3 light and dark colour schemes SHALL use exactly the values of the colour role requirements below; Material roles that are not listed keep the Material 3 baseline derived from these.

#### Scenario: Unlisted role
- **WHEN** a Material 3 role that no colour role requirement lists is used
- **THEN** it has the Material 3 baseline value derived from the listed colours

### Requirement: Primary colour roles
The primary roles SHALL have these values.

| Role | Light | Dark | Used for |
|---|---|---|---|
| `primary` | `#00639B` | `#99CBFF` | Filled buttons, section headers, links, switches |
| `onPrimary` | `#FFFFFF` | `#003354` | Text on primary |
| `primaryContainer` | `#CFE5FF` | `#004A76` | Next-alarm hero card, "Snoozed" chip, tonal buttons |
| `onPrimaryContainer` | `#001D33` | `#CFE5FF` | Text on primaryContainer |

#### Scenario: Light primary
- **WHEN** a filled button is drawn in the light theme
- **THEN** its fill is `#00639B` and its label `#FFFFFF`

#### Scenario: Dark hero card
- **WHEN** the next-alarm hero card is drawn in the dark theme
- **THEN** its background is `#004A76` and its text `#CFE5FF`

### Requirement: Secondary colour roles
The secondary roles SHALL have these values.

| Role | Light | Dark | Used for |
|---|---|---|---|
| `secondary` | `#8A5100` | `#FFB870` | Rare warm accent |
| `onSecondary` | `#FFFFFF` | `#4A2800` | |
| `secondaryContainer` | `#FFDCBE` | `#693C00` | Warnings that are not errors: low volume, full-screen alarms denied, late, not answered |
| `onSecondaryContainer` | `#2C1600` | `#FFDCBE` | Text on secondaryContainer |

#### Scenario: Warning that is not an error
- **WHEN** the low-volume banner is drawn in the light theme
- **THEN** its background is `#FFDCBE` and its text `#2C1600`

### Requirement: Surface colour roles
The surface roles SHALL have these values.

| Role | Light | Dark | Used for |
|---|---|---|---|
| `surface` / `background` | `#F8F8F8` | `#121212` | Screen background |
| `surfaceContainer` | `#EDEDED` | `#1E1E1E` | Alarm lists, empty states, permission cards |

#### Scenario: Dark screen background
- **WHEN** a screen of 1 to 7 is drawn in the dark theme
- **THEN** its background is `#121212`

### Requirement: Raised surface colour roles
The roles for raised and neutral surfaces SHALL have these values.

| Role | Light | Dark | Used for |
|---|---|---|---|
| `surfaceContainerHigh` | `#E4E4E4` | `#2A2A2A` | Dialogs, menus, switch track when off, disabled button fill |
| `surfaceVariant` | `#E2E2E2` | `#303030` | Neutral outcome chip ("Event moved or deleted before it rang") |

#### Scenario: Dialog in light
- **WHEN** a dialog is shown in the light theme
- **THEN** its background is `#E4E4E4`

### Requirement: Text colour roles
The roles for text and icons on surfaces SHALL have these values.

| Role | Light | Dark | Used for |
|---|---|---|---|
| `onSurface` / `onBackground` | `#1B1B1B` | `#E6E6E6` | Main text |
| `onSurfaceVariant` | `#474747` | `#C6C6C6` | Secondary text, icons in top bars |

#### Scenario: Secondary text in light
- **WHEN** a secondary line is drawn in the light theme
- **THEN** its colour is `#474747`

### Requirement: Outline colour roles
The outline roles SHALL have these values.

| Role | Light | Dark | Used for |
|---|---|---|---|
| `outline` | `#767676` | `#929292` | Field and outlined-button borders, radio rings, switch thumb when off |
| `outlineVariant` | `#C6C6C6` | `#474747` | Dividers, progress tracks |

#### Scenario: Divider in dark
- **WHEN** a divider is drawn in the dark theme
- **THEN** its colour is `#474747`

### Requirement: Inverse and scrim colour roles
The inverse roles and the scrim SHALL have these values.

| Role | Light | Dark | Used for |
|---|---|---|---|
| `inverseSurface` | `#303030` | `#E6E6E6` | Snackbars |
| `inverseOnSurface` | `#F1F1F1` | `#303030` | Text on snackbars |
| `inversePrimary` | `#99CBFF` | `#00639B` | Snackbar action |
| `scrim` | `#000000` | `#000000` | Behind sheets and dialogs |

#### Scenario: Snackbar in light
- **WHEN** a snackbar with an action is shown in the light theme
- **THEN** its background is `#303030`, its text `#F1F1F1` and its action `#99CBFF`

### Requirement: Error colour roles
The error roles SHALL have these values.

| Role | Light | Dark | Used for |
|---|---|---|---|
| `error` | `#A3161A` | `#FF8E84` | Error text and icons (sound file rejected, feed test failed) |
| `onError` | `#FFFFFF` | `#690005` | |
| `errorContainer` | `#FFDAD6` | `#93000A` | "New alarms aren't being added" banner, "No calendar chosen", "Last check failed", "Missed" chip |
| `onErrorContainer` | `#410002` | `#FFDAD6` | Text on errorContainer |

#### Scenario: Dark error container
- **WHEN** the "New alarms aren't being added" banner is drawn in the dark theme
- **THEN** its background is `#93000A` and its text `#FFDAD6`

### Requirement: Extra colours
The app SHALL provide these colours beyond the Material 3 scheme through a `CompositionLocal`, with a light and a dark set like the scheme.

| Name | Light | Dark | Used for |
|---|---|---|---|
| `success` | `#1E6E3C` | `#7FD99A` | "Allowed" next to a granted permission |
| `successContainer` | `#C8EFD2` | `#0B3D1E` | "Alarms are planned" card, "Dismissed" chip |
| `onSuccessContainer` | `#0B3D1E` | `#C8EFD2` | Text on successContainer |

#### Scenario: Granted permission in dark mode
- **WHEN** a granted permission shows "Allowed" in the dark theme
- **THEN** "Allowed" is drawn in `#7FD99A`

### Requirement: Night surface colours
Screens 8 and 9 SHALL use these night surface colours in both themes; all night colours are provided through the same `CompositionLocal` as the extra colours.

| Name | Value | Used for |
|---|---|---|
| `nightSurface` | `#000000` | Background, edge to edge |
| `nightSurfaceContainer` | `#1A1A1A` | Snooze button fill, "now playing" card |
| `nightOutline` | `#474747` | Snooze button border (2 dp), playback track |

#### Scenario: Snooze button
- **WHEN** screen 8 draws Snooze
- **THEN** its fill is `#1A1A1A` and its 2 dp border `#474747`, in either system theme

### Requirement: Night text colours
Screens 8 and 9 SHALL use these night text colours in both themes.

| Name | Value | Used for |
|---|---|---|
| `nightOnSurface` | `#E6E6E6` | Time, titles, Snooze label |
| `nightOnSurfaceVariant` | `#A8A8A8` | Date, "Rings again at …", secondary lines |

#### Scenario: Snooze label and date
- **WHEN** screen 8 shows the date and the Snooze label
- **THEN** the date is `#A8A8A8` and the label `#E6E6E6`, in either system theme

### Requirement: Night accent colours
Screens 8 and 9 SHALL use these night accent colours in both themes.

| Name | Value | Used for |
|---|---|---|
| `nightPrimary` | `#99CBFF` | Dismiss and Stop fill, playback progress |
| `nightOnPrimary` | `#003354` | Dismiss and Stop label |
| `nightBadge` | `#004A76` on `#CFE5FF` | Icon disc on the "now playing" card |

#### Scenario: Dismiss button
- **WHEN** screen 8 draws Dismiss
- **THEN** its fill is `#99CBFF` and its label `#003354`, in either system theme

### Requirement: Contrast
Every text colour of this specification SHALL reach a contrast of at least 4.5:1 on the background it is used on, and colours below 4.5:1 SHALL only be used for borders, which need 3:1.

`outline` on `surface` in the light theme is 4.3:1, which is enough because it is only used for borders.

#### Scenario: Outline used as a border
- **WHEN** `outline` is used on `surface` in the light theme
- **THEN** it is a border, such as a field or outlined-button border, and never text

### Requirement: Screens take every value from the theme
Screens SHALL read colours, type and shapes only from the theme (the Material 3 scheme and the `CompositionLocal` with the extra and night colours), never from values of their own.

#### Scenario: A screen needs a warning colour
- **WHEN** a screen shows a warning that is not an error
- **THEN** it takes `secondaryContainer` from the theme instead of a colour value of its own

### Requirement: System font
Every type style SHALL use the system font (Roboto on the Pixel) through `FontFamily.Default`, and the app SHALL NOT ship font files.

No downloads, nothing to license.

#### Scenario: App package
- **WHEN** the app is built
- **THEN** it contains no font files

### Requirement: Text sizes in sp
Text sizes SHALL be given in `sp`, so that the user's font size setting applies.

#### Scenario: Larger font setting
- **WHEN** the user raises the phone's font size
- **THEN** every text in the app grows with it

### Requirement: Display type styles
The display roles SHALL use these values (size and line height in sp).

| Role | Size / line height | Weight | Used for |
|---|---|---|---|
| `displayLarge` | 112 / 120 | 400 | Alarm screen time; tabular figures; letter spacing −0.02 em |
| `displayMedium` | 72 / 80 | 400 | Next-alarm time on home; tabular figures |
| `displaySmall` | 64 / 72 | 400 | Wake-up screen time |

#### Scenario: Alarm screen time
- **WHEN** screen 8 shows the time
- **THEN** it uses 112 / 120 at weight 400 with letter spacing −0.02 em

### Requirement: Headline type styles
The headline roles SHALL use these values (size and line height in sp); a long title on screen 8 drops to 24 / 32.

| Role | Size / line height | Weight | Used for |
|---|---|---|---|
| `headlineMedium` | 32 / 40 | 400 | Onboarding titles; a single alarm title on screen 8 (weight 500) |
| `headlineSmall` | 26 / 34 | 500 | Several titles on screens 8 and 9 |

#### Scenario: Single alarm title
- **WHEN** screen 8 shows the title of a single alarm
- **THEN** it uses 32 / 40 at weight 500

#### Scenario: Long title on screen 8
- **WHEN** screen 8 shows a long title
- **THEN** it uses 24 / 32

### Requirement: Title type styles
The title roles SHALL use these values (size and line height in sp).

| Role | Size / line height | Weight | Used for |
|---|---|---|---|
| `titleLarge` | 22 / 28 | 400 | Top bar titles, empty-state titles |
| `titleMedium` | 18 / 26 | 400 | Hero card title; "now playing" line (500) |

#### Scenario: Top bar title
- **WHEN** a top bar shows its title
- **THEN** it uses 22 / 28 at weight 400

### Requirement: Body type styles
The body roles SHALL use these values (size and line height in sp); times in lists use 20 / 28 at weight 500.

| Role | Size / line height | Weight | Used for |
|---|---|---|---|
| `bodyLarge` | 16 / 24 | 400 | List rows, body text |
| `bodyMedium` | 14 / 20 | 400 | Secondary lines, banners |
| `bodySmall` | 13 / 18 | 400 | Footers ("Checked today at 19:58") |

#### Scenario: Time in a list
- **WHEN** an alarm time is shown in a list
- **THEN** it is 20 / 28 at weight 500

#### Scenario: Footer
- **WHEN** a footer such as "Checked today at 19:58" is shown
- **THEN** it uses 13 / 18 at weight 400

### Requirement: Label type styles
The label roles SHALL use these values (size and line height in sp).

| Role | Size / line height | Weight | Used for |
|---|---|---|---|
| `labelLarge` | 14 / 20 | 500 | Buttons, section headers |
| `labelMedium` | 12 / 16 | 500 | Chips, field labels |

#### Scenario: Chip
- **WHEN** a chip such as "Snoozed until 06:10" is shown
- **THEN** its label uses 12 / 16 at weight 500

### Requirement: Tabular figures for times
Every time SHALL be set with tabular figures (`FontFeatureSettings("tnum")`), so that digits line up.

#### Scenario: Times in a column
- **WHEN** "06:00" and "11:11" are listed one above the other
- **THEN** their digits line up

### Requirement: Shapes
Shapes SHALL use these corner radii, and every button SHALL be fully rounded (a pill).

| Token | Value | Used for |
|---|---|---|
| `shapes.small` | 8 dp | Chips, text fields |
| `shapes.medium` | 12 dp | Icon tiles, small cards |
| `shapes.large` | 16 dp | Lists, banners, permission cards |
| `shapes.extraLarge` | 28 dp | Next-alarm hero card, empty states |
| Buttons | Fully rounded (pill) | Every button |

#### Scenario: Button shape
- **WHEN** any button is drawn
- **THEN** its ends are fully rounded

### Requirement: Spacing
Gaps SHALL use the spacing steps 4, 8, 12, 16 and 24 dp, and the screen side margin SHALL be 16 dp for cards and 24 dp for text and rows.

#### Scenario: Card on a screen
- **WHEN** a card is placed on a screen
- **THEN** it is 16 dp from the screen's sides

#### Scenario: Text on a screen
- **WHEN** text or a row is placed directly on a screen
- **THEN** it is 24 dp from the screen's sides

### Requirement: Sizes
Touch targets SHALL be at least 48 dp; list rows SHALL be 56 to 72 dp; top bars SHALL be 64 dp with 48 dp icon buttons; switches SHALL be 52 × 32 dp.

#### Scenario: Small icon
- **WHEN** an icon button shows a 24 dp icon
- **THEN** its touch target is still at least 48 dp

### Requirement: Snooze and Dismiss differ in every way
On screen 8, Snooze SHALL be the large outlined button in the middle of the lower half, 112 dp tall, and Dismiss SHALL be filled light blue, 80 dp tall, with a stop icon, at the bottom, 48 dp below Snooze; both are full width minus 24 dp margins.

They differ in fill, size, position and lightness. A sleepy thumb lands on Snooze, and an accidental snooze is far less harmful than an accidental dismiss. See `alarm-screen`.

#### Scenario: Thumb in the middle of the screen
- **WHEN** a half-asleep user taps the middle of the lower half of screen 8
- **THEN** the tap lands on Snooze, not on Dismiss

### Requirement: Low alarm volume hint
Screen 5 SHALL show a banner when the phone's alarm stream volume is at or below 2 of its steps.

A very quiet phone volume is the most likely reason an alarm fails to wake someone. The banner's wording is in `alarm-settings-screen`.

#### Scenario: Volume at two steps
- **WHEN** the alarm stream volume is 2 of 7 steps
- **THEN** screen 5 shows the low-volume banner

#### Scenario: Volume at three steps
- **WHEN** the alarm stream volume is 3 of 7 steps
- **THEN** screen 5 shows no low-volume banner

### Requirement: Edge to edge
Every screen SHALL draw its background behind the status bar and the gesture bar and pad its content with the safe drawing insets (`WindowInsets.safeDrawing`), and content SHALL scroll between the top bar and the bottom inset.

On the Pixel 10a the insets are about 58 dp at the top and 24 dp at the bottom.

#### Scenario: Long list
- **WHEN** a screen's content is taller than the space between the top bar and the bottom inset
- **THEN** the content scrolls in that space and none of it stays hidden under the gesture bar

### Requirement: Icon style
In-app icons SHALL be inline vector drawables in the Material Symbols style, stroke icons on a 24 dp grid with a 2 dp stroke and round caps, and the app SHALL NOT use an icon font.

The shapes are already open-licensed.

#### Scenario: App package
- **WHEN** the app is built
- **THEN** its in-app icons are vector drawables and it contains no icon font

### Requirement: In-app icon set
The app SHALL provide these in-app icons: settings (sliders), back arrow, chevron, external link, calendar, repeat, bin, warning, error (circle with exclamation mark), check, muted speaker, bell, refresh, clock, cross, play, stop, microphone (podcast), RSS and speaker (speech).

#### Scenario: Settings button
- **WHEN** a screen offers the settings
- **THEN** its button shows the sliders icon

### Requirement: Content descriptions
Every icon-only button SHALL have a content description.

#### Scenario: Icon-only button
- **WHEN** a button shows only an icon
- **THEN** it has a content description for screen readers

### Requirement: Launcher and status icon
The launcher icon SHALL be an adaptive icon with a `primary` background and the "calendar bell" foreground, whose monochrome layer has the bell cut out of the calendar page; the notification and quick settings tile icon SHALL be a white 24 dp calendar bell.

#### Scenario: Themed icons
- **WHEN** the launcher shows themed (monochrome) icons
- **THEN** NextAlarm's icon shows a calendar page with the bell cut out

### Requirement: Times and dates
Times and dates SHALL be shown in the device time zone and in the 24-hour format, as in the examples of the screen specifications.

#### Scenario: Evening time
- **WHEN** a time of 7:58 pm is shown
- **THEN** it reads "19:58"
