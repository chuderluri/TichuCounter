# ADR-0010: Remove quick play and redesign game setup

- Status: Accepted
- Date: 2026-12-15
- Supersedes: ADR-0008 (quick play part)

## Context

Quick play mode complicated group onboarding and the redesigned game setup
screen without being used regularly. At the same time, regular groups often
swap players between rounds and sometimes play with people from different
groups.

## Decision

- Remove quick play mode from the UI (Home, GroupPicker, Players, History,
  Statistics, GameSetup, SwapPlayer). A game always belongs to a group.
- Guest players remain: an empty seat in game setup is automatically an
  editable guest (`Guest n`, no statistics).
- Groups only filter player lists and scope statistics; they are not a hard
  membership constraint for games. GameSetup keeps slots when switching the
  selected group, so players from multiple groups can share a line-up.
  `StartGameUseCase` and `SwapPlayerUseCase` accept any registered person;
  the in-game swap dialog lists all registered persons.
- There is no group selector in game setup. The active group's players are
  listed first under the group name as title, followed by all other groups
  and their players as sections. Search filters across all groups.
- Team names are optional fields on `LineUp` (`teamNameA`, `teamNameB`) and
  are shown in the scoring header and game detail.
- Game setup player selection is compact, alphabetical and searchable; adding
  new persons is done in the Players screen, not in selection lists.
- The `StartGameUseCase` no longer validates group membership for each seated
  registered player.

## Consequences

- No new code should branch on quick play; `groupId == null` only remains for
  data compatibility with old games.
- Mixed-group games record statistics under the game's selected group and its
  participants projection; games from other groups may not appear in that
  group's history unless filtered accordingly.
- Guests still require no registration and produce no statistics.

## Alternatives considered

- Keeping quick play in parallel: unnecessary UI and ViewModel complexity.
- Clearing slots on group switch: rejected because mixed-group line-ups are a
  common real-world case.
