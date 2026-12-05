# planner-state-machine Specification

## Purpose
The planner state machine, one per app, tracks whether a valid plan exists: it starts planning runs, applies their results and falls back to keeping the existing alarms when a run fails. Its per-state transition requirements specify every (state, event) pair.

## Requirements

### Requirement: No undefined transitions
Every (state, event) pair of the planner state machine SHALL be defined. The transition requirements are the specification; the diagram only shows the transitions that change something.

- An entry "ignore" is a defined transition: the state stays the same, no action runs, and nothing is logged. It is used for events that are stale or not meaningful in that state.
- Guards (`[condition]`) always come with an `else` branch, so a guarded transition is also total.

#### Scenario: Ignored event
- **WHEN** the machine receives an event whose entry for the current state is "ignore"
- **THEN** the state stays the same, no action runs, and nothing is logged

### Requirement: Persisted planner state
The planner state SHALL be persisted. After process death the state is read back and the machine continues; there is no implicit "unknown" state.

#### Scenario: Process death
- **WHEN** the app's process dies and is started again
- **THEN** the planner state is read back and the machine continues from it

### Requirement: One planner machine per app
The app SHALL have exactly one planner state machine, with the states `Unconfigured`, `Planning`, `Planned` and `FailSafe`, and SHALL run the entry action of a state each time it enters it, also when it enters the state it is already in.

#### Scenario: Re-entering Planning
- **WHEN** the machine is `Planning` and a transition leads to `Planning`
- **THEN** the entry action of `Planning` runs again

### Requirement: Unconfigured state
`Unconfigured` SHALL mean that onboarding is not finished. No alarms are managed. It has no entry action.

#### Scenario: Before onboarding
- **WHEN** onboarding is not finished
- **THEN** the planner is `Unconfigured` and manages no alarms

### Requirement: Planning state
`Planning` SHALL mean that a planning run is in progress. Its entry action increments `generation`, cancels any running planning job, and starts a new one tagged with `generation`.

#### Scenario: Entering Planning
- **WHEN** the machine enters `Planning` while a planning job is running
- **THEN** `generation` is incremented, the running job is cancelled and a new job tagged with the new `generation` starts

### Requirement: Planned state
`Planned` SHALL mean that the last planning run succeeded and the alarms match the plan. Its entry action diffs the plan against the alarm instances, sends `Create` / `Refresh` / `Remove` to the alarm machines, registers the `AlarmManager` alarms, and removes the fail-safe warning if it is shown (see `alarm-planning`).

#### Scenario: Entering Planned
- **WHEN** the machine enters `Planned`
- **THEN** the plan is diffed against the alarm instances, the commands are sent to the alarm machines, and the alarms are registered with `AlarmManager`
- **AND** the fail-safe warning is removed if it is shown

### Requirement: FailSafe state
`FailSafe` SHALL mean that the last planning run failed. Its entry action keeps all existing alarm instances (the last successful plan) unchanged, shows a persistent warning notification and schedules a retry with backoff (see `planning-triggers` and `notifications`).

#### Scenario: Entering FailSafe
- **WHEN** the machine enters `FailSafe`
- **THEN** all existing alarm instances stay unchanged
- **AND** a persistent warning notification is shown and a retry with backoff is scheduled

### Requirement: FailSafe adds no alarms
In `FailSafe`, no alarms SHALL be added: alarms beyond the planned 48 h stay in the calendar, so a failure that lasts longer than the horizon leaves no alarms, and the warning notification says so.

#### Scenario: Failure longer than the horizon
- **WHEN** the planner stays in `FailSafe` for longer than 48 hours
- **THEN** the alarms beyond the last planned 48 h are not planned and do not ring
- **AND** the warning notification says so

### Requirement: Planner events
The planner state machine SHALL react to exactly these events:

| Event | Source |
| --- | --- |
| `SetupCompleted` | Onboarding finished (or re-run) with the required permissions |
| `ReplanRequested` | Any re-planning trigger (see `planning-triggers`) |
| `PlanSucceeded(generation)` | Planning job finished |
| `PlanFailed(generation)` | Planning job threw (e.g. calendar permission revoked, an alarm calendar gone, none chosen, provider error) |

#### Scenario: Onboarding re-run
- **WHEN** the user finishes onboarding again with the required permissions
- **THEN** the machine receives `SetupCompleted`

### Requirement: Stale results
`generation` SHALL identify the planning run. A result whose `generation` differs from the current one is stale.

#### Scenario: Stale result
- **WHEN** `PlanSucceeded` or `PlanFailed` arrives with a `generation` that differs from the current one
- **THEN** the result is stale and changes nothing

### Requirement: Planner transitions
The planner state machine SHALL make exactly the transitions in the following per-state requirements, where `g` is the event's generation, and no others. The diagram shows those that change something.

```mermaid
stateDiagram-v2
    [*] --> Unconfigured
    Unconfigured --> Planning: SetupCompleted
    Planning --> Planning: ReplanRequested (restart)
    Planning --> Planned: PlanSucceeded [current generation]
    Planning --> FailSafe: PlanFailed [current generation]
    Planned --> Planning: ReplanRequested / SetupCompleted
    FailSafe --> Planning: ReplanRequested / SetupCompleted
```

#### Scenario: Initial state
- **WHEN** the app starts for the first time
- **THEN** the planner is `Unconfigured`

### Requirement: Transitions from Unconfigured
In `Unconfigured`, the planner SHALL transition as follows:

| Event | Result |
| --- | --- |
| `SetupCompleted` | → `Planning` |
| `ReplanRequested` | ignore |
| `PlanSucceeded(g)` | ignore |
| `PlanFailed(g)` | ignore |

#### Scenario: Unconfigured + SetupCompleted
- **WHEN** the machine is `Unconfigured` and receives `SetupCompleted`
- **THEN** it enters `Planning`

#### Scenario: Unconfigured ignores the other events
- **WHEN** the machine is `Unconfigured` and receives `ReplanRequested`, `PlanSucceeded(g)` or `PlanFailed(g)`
- **THEN** it ignores the event and stays `Unconfigured`

### Requirement: Transitions from Planning
In `Planning`, the planner SHALL transition as follows:

| Event | Result |
| --- | --- |
| `SetupCompleted` | → `Planning` |
| `ReplanRequested` | → `Planning` (restart) |
| `PlanSucceeded(g)` | [g = current] → `Planned`; [else] ignore |
| `PlanFailed(g)` | [g = current] → `FailSafe`; [else] ignore |

#### Scenario: Planning + SetupCompleted
- **WHEN** the machine is `Planning` and receives `SetupCompleted`
- **THEN** it enters `Planning` again and re-runs the entry action

#### Scenario: Planning + ReplanRequested
- **WHEN** the machine is `Planning` and receives `ReplanRequested`
- **THEN** it restarts: it enters `Planning` again, increments `generation`, cancels the running planning job and starts a new one

#### Scenario: Planning + current PlanSucceeded
- **WHEN** the machine is `Planning` and receives `PlanSucceeded(g)` with `g` equal to the current generation
- **THEN** it enters `Planned`

#### Scenario: Planning + stale PlanSucceeded
- **WHEN** the machine is `Planning` and receives `PlanSucceeded(g)` with `g` different from the current generation
- **THEN** it ignores the event and stays `Planning`

#### Scenario: Planning + current PlanFailed
- **WHEN** the machine is `Planning` and receives `PlanFailed(g)` with `g` equal to the current generation
- **THEN** it enters `FailSafe`

#### Scenario: Planning + stale PlanFailed
- **WHEN** the machine is `Planning` and receives `PlanFailed(g)` with `g` different from the current generation
- **THEN** it ignores the event and stays `Planning`

### Requirement: Transitions from Planned
In `Planned`, the planner SHALL transition as follows:

| Event | Result |
| --- | --- |
| `SetupCompleted` | → `Planning` |
| `ReplanRequested` | → `Planning` |
| `PlanSucceeded(g)` | ignore |
| `PlanFailed(g)` | ignore |

#### Scenario: Planned + SetupCompleted or ReplanRequested
- **WHEN** the machine is `Planned` and receives `SetupCompleted` or `ReplanRequested`
- **THEN** it enters `Planning`

#### Scenario: Planned ignores results
- **WHEN** the machine is `Planned` and receives `PlanSucceeded(g)` or `PlanFailed(g)`
- **THEN** it ignores the event and stays `Planned`

### Requirement: Transitions from FailSafe
In `FailSafe`, the planner SHALL transition as follows:

| Event | Result |
| --- | --- |
| `SetupCompleted` | → `Planning` |
| `ReplanRequested` | → `Planning` |
| `PlanSucceeded(g)` | ignore |
| `PlanFailed(g)` | ignore |

#### Scenario: FailSafe + SetupCompleted or ReplanRequested
- **WHEN** the machine is `FailSafe` and receives `SetupCompleted` or `ReplanRequested`
- **THEN** it enters `Planning`

#### Scenario: FailSafe ignores results
- **WHEN** the machine is `FailSafe` and receives `PlanSucceeded(g)` or `PlanFailed(g)`
- **THEN** it ignores the event and stays `FailSafe`

### Requirement: Newest data wins
A transition from `Planning` to `Planning` SHALL re-run the entry action, so that the newest data always wins.

#### Scenario: Calendar edited during a run
- **WHEN** a planning run is in progress and the calendar changes
- **THEN** the running job is cancelled and a new run with a new `generation` starts
- **AND** only the new run's result can move the machine to `Planned` or `FailSafe`

### Requirement: No way back to Unconfigured
The planner state machine SHALL have no transition back to `Unconfigured`. Resetting the app clears its data, which restarts the machine.

#### Scenario: App data cleared
- **WHEN** the user clears the app's data
- **THEN** the machine starts again in `Unconfigured`

### Requirement: Revoked calendar permission leads to FailSafe
A revoked calendar permission SHALL surface as `PlanFailed` on the next run and lead to `FailSafe`.

#### Scenario: Permission revoked
- **WHEN** the user revokes the calendar permission while the machine is `Planned`
- **THEN** the next run ends with `PlanFailed` and the machine enters `FailSafe`
- **AND** the planned alarms stay
