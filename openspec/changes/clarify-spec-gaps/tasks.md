# Tasks

## 1. Fail-safe wording (Q-S1)

- [ ] 1.1 Decide Q-S1 with the project owner and record the answer in design.md; verify the decision is written under Decisions
- [ ] 1.2 Update `notifications` and `home-screen` with a delta (and the texts in `domain` if they change, with their unit tests); verify with `openspec validate clarify-spec-gaps --strict` and the domain tests

## 2. Feed unavailable notification (Q-S2)

- [ ] 2.1 Decide Q-S2 and update `notifications` with a delta; verify with `openspec validate clarify-spec-gaps --strict`

## 3. Calendar line on screens 3 and 7 (Q-S3)

- [ ] 3.1 Decide Q-S3 and update `settings-screen` and `diagnostics-screen` with deltas; verify with `openspec validate clarify-spec-gaps --strict`

## 4. Home footer (Q-S4)

- [ ] 4.1 Decide Q-S4 and update `home-screen` with a delta; verify with `openspec validate clarify-spec-gaps --strict` and that `HomeTest` covers each rule

## 5. Limits (Q-S5)

- [ ] 5.1 Decide Q-S5 and update `news-feeds` and `weather` with deltas; verify with `openspec validate clarify-spec-gaps --strict` and that the numbers match the constants in `FeedParser.kt`, `Feed.kt` and `OpenMeteoWeatherService.kt`

## Workflow follow-up

- Remove `skip_specs` from `.openspec.yaml` once the first delta exists.
- Archive the change once every question is answered (`openspec archive clarify-spec-gaps`).
