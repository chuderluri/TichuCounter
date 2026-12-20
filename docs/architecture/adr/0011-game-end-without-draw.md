# ADR-0011: Game end without finish-on-tie draw

- Status: Accepted
- Date: 2026-12-20

## Context

The rules kept a `finishOnTie` preference that could end a game as a draw when
both teams reached the target score in the same round. The table rule is
simpler: the game ends when the target is reached unless both teams are tied
at or above the target.

## Decision

- Remove `finishOnTie` from `RuleSet`, preferences and settings.
- After each round:
  - no team reached the target -> continue;
  - exactly one team reached the target -> that team wins;
  - both teams reached the target with different scores -> higher score wins;
  - both teams reached the target with equal scores -> play another round;
    the next non-tied round decides the winner.
- No finished game can be a draw.

## Consequences

- `ScoringEngine.winner` always continues on a tie, even above the target.
- The draw branch in the finished dialog and its string are gone.
- Old DataStore key `finish_on_tie` is ignored.

## Alternatives considered

- Keeping the draw option: contradicts the house rules and adds an unused
  settings toggle.
