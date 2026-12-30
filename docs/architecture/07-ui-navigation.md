# 07 - UI and Navigation

## Navigation graph

Navigation Compose with type-safe `@Serializable` route objects (`core/ui/navigation/TopLevelRoutes.kt`).
Cross-feature navigation is passed as lambdas from `app/TichuApp.kt`.

```
TichuNavHost (start = Home)
├── Home                              feature:game     current game, "Start a new game"
├── Groups (PlayersGraph)             feature:players  group selector, members of active group
│   └── PlayerEdit(personId: String)                   edit existing person
├── GroupCreate                       feature:groups   create group (name only)
├── GroupEdit(groupId: String)        feature:groups   rename, members, archive/unarchive
├── GameSetup(abandonCurrent)         feature:game     fill 4 slots (members or guests)
├── Scoring(gameId: String)           feature:scoring  live game
│   └── SwapPlayer(gameId, seat)      dialog destination (PlayerPickerDialog)
├── HistoryGraph                      feature:history
│   ├── GameList
│   └── GameDetail(gameId: String)
├── StatisticsGraph                   feature:statistics
│   └── Leaderboard (placeholder)
├── Settings                          feature:settings
├── BugReport                         feature:bugreport
└── Rules                             feature:rules    Tichu cheat sheet
```

Bottom navigation on top-level destinations: **Play** (Home), **Groups**
(PlayersGraph), **History**, **Stats**, **Rules**. Labels are string resources.
The bottom bar is hidden on Scoring, Settings, BugReport and nested screens.
Settings is reached via the gear icon on Play.

Every screen top bar shares `TopBarActionsMenu` (⋮): screen-specific items are
passed in, and **Report a bug** always lives inside the ⋮ menu.

**Active group**: stored in DataStore (`active_group_id`). `Groups` and
`History` show a `GroupSelectorBar` with an inline dropdown (width matches the
bar) listing groups; archived groups are marked `(archived)` and can be
selected to reach `GroupEdit` and unarchive them. The Groups bar has a separate
edit button next to it. Play has no group selector; the running game card shows
its own group.

**Game group**: Setup has an explicit group dropdown in the player-picker
header (default: the active group, then the first group). The player picker
lists only that group's members; changing the group clears the filled seats.
The `Show all groups` chip expands the picker to all groups so non-members can
join the game without changing its group.

**Guest players**: any seat can be filled with a guest; guests are italic and
have no dots or statistics.

## Screens

### Home / Play

```
+--------------------------------------------------+
| Play                                    [⚙] [⋮]  |
+--------------------------------------------------+
|  ┌────────────────────────────────────────────┐  |
|  │ 👥 Tuesday Club                            │  |
|  │      TEAM A     :     TEAM B               │  |
|  │        390     :       310                 │  |
|  │  Anna · Ben         Cleo · Dan             │  |
|  │ Round 4                      [ ▶ CONTINUE ] │  |
|  │ Started today 19:32                        │  |
|  └────────────────────────────────────────────┘  |
|  [ ▶ START A NEW GAME ]                          |
+--------------------------------------------------+
| ○ Play   ○ Groups   ○ History   ○ Stats          |
+--------------------------------------------------+
```

- Shows the single `IN_PROGRESS` game (with its group name) or "No game in
  progress"; round and start time are stacked left of the Continue button.
- "Start a new game" asks to abandon the current game first when one is
  running.

### Groups (formerly Players)

```
+--------------------------------------------------+
| Groups                [+ New group]       [⋮]    |
+--------------------------------------------------+
| [ 👥 Tuesday Club              ▾ ]   [ ✎ ]       |  dropdown / separate edit
+--------------------------------------------------+
| ● Anna      12 games                             |
| ● Ben        9 games                           🎮 |
| ● Eva        0 games                             |
|                                   ( + )          |
+--------------------------------------------------+
| ○ Play   ● Groups   ○ History   ○ Stats          |
+--------------------------------------------------+
```

- No search field in the list; rows show only game count (+ "archived"; 🎮 when
  seated in the running game).
- `⋮`: Show/Hide archived (n), Report a bug.
- `+` opens `PlayerPickerDialog` ("Add player" + search icon):
  - "New player" name field + "Add new player" button (creates in active group),
  - divider "or select existing", then `GroupedPlayerPicker` over other
    groups (active group hidden, existing members filtered);
  - tapping an existing player adds membership immediately.
- Empty state without group offers "Create a group".

### GroupCreate

Single name field + Create button; creates the group, sets it active and
returns to the caller (`popBackStack`).

### GroupEdit

```
+--------------------------------------------------+
| <  Edit group                          [⋮] [Save]|
+--------------------------------------------------+
| Name [ Tuesday club                        ]     |
| MEMBERS (3)                                      |
| ● Anna                                [×]        |
| ● Ben   (in current game)            [ ]         |
| [ Select existing player ]   [ New player ]      |
| [ Archive group ]                                |
+--------------------------------------------------+
```

- Save stores the current name (changed or not) and closes the screen.
- `Select existing player` opens `PlayerPickerDialog` titled "Select player"
  with search; current group hidden, existing members filtered.
- `New player` creates a person directly in this group.
- Members cannot be edited here; `×` removes from the group (disabled while
  seated in the running game). Archive/unarchive toggles; archiving clears the
  active group.

### PlayerEdit

Edit existing person only (new players are created from the Add-player dialog
or GroupEdit). Name + group membership chips are saved together with Save.
Archive/delete are immediate (delete asks for confirmation and is only shown
when the player never played). Seated players in the running game are locked
(read-only banner). Avatar colour is not shown in the UI.

### GameSetup

```
+--------------------------------------------------+
| <  New game                                  [⋮] |
+--------------------------------------------------+
|    TEAM A ✎        |        TEAM B ✎             |
|  [Anna        ✎×]  |  [Guest 3           ✎×]     |
|  [Guest 2        ×]|  [Ben               ✎×]     |
| Select player from [ Tuesday Club ▾ ]       🔍     |
| GroupedPlayerPicker (selected group; seated        |
| candidates disabled)                               |
|            [ Show all groups ]                     |
| Target score                     [ 1000 ▾ ]       |
| [ START GAME ]                                     |
+--------------------------------------------------+
```

- Slots default to auto-guests; picking a person fills the selected/next seat;
  team names and guest names editable via dialogs.
- Bottom bar shows target score (default from preferences) and Start.

### Scoring

```
+--------------------------------------------------+
| ← Round 4              ↶  ↷  [⋮]                 |
+--------------------------------------------------+
|  TEAM A  :  TEAM B                               |
|   390        310                                 |
+--------------------------------------------------+
| T✓  60 → 60      | 1 |       40 → 40             |  running totals toggle in ⋮
| ...                                              |
+--------------------------------------------------+
| [Anna ▾][Cleo ▾] | [Ben ▾][Dan ▾]                |  player cells / Tichu
| [ Double win A ][ Double win B ]                 |
| [ 60 : 40 ]                                      |
| [7][8][9][⌫]   [4][5][6][+/-] [1][2][3][ OK ]   |
| [  0      ] [⌄ klein]                            |  collapse button bottom right
+--------------------------------------------------+
```

- `⋮`: Show/Hide running totals, Abandon game, Report a bug.
- Round rows show each team's signed points centred in the team cell, with the
  running total near the round number in smaller muted type from round 2 on.
- Small collapse button hides Tichu/player entry, score input and keypad to
  give the history more room; collapsed state shows the same small button in a
  narrow bottom bar.
- Player cell: tap opens the Tichu sheet (No call / Tichu / Grand, made/lost),
  which has a full-width **Swap player** button; long-press cycles Small Tichu.
- Finished dialog: New game / Close; Close collapses the input panel. No Home
  button and no draw. Fade-out/undo/redo behave as before.

### SwapPlayer

Reuses `PlayerPickerDialog`:

- Title `Replace <Name>` + search icon.
- Field "Guest player" (prefilled `Guest n`) + "Swap in guest" button.
- Divider "or select existing" + grouped picker over all non-archived groups
  (game group first, active group next); seated players disabled.

### History

```
+--------------------------------------------------+
| History                                   [⋮]    |
+--------------------------------------------------+
| [ 👥 Tuesday club                ▾ ]             |
+--------------------------------------------------+
| FINISHED · 2                                     |
|  | Anna ... 1010 : 850 ... Cleo |                 |
|  | 8 rounds                  3 days ago |        |  rounds left, date right
+--------------------------------------------------+
```

- Shows only `FINISHED` games; abandoned games can be shown via `⋮` (Show/Hide
  abandoned, ✓ when active). In-progress games live on Play. Mac OS/Windows
  style swipe-left or long-press deletes a game after confirmation.
- GameDetail: two-column team names under `TeamHeader`, history table with
  running totals toggle in `⋮`.

### Statistics

Placeholder tab: "Statistics are coming soon." (no group hint points to the
Groups tab).

### Settings

Sections: **Game** (default target score), **Display** (theme), **About**
(version, credits), and on debug builds **Debug** with demo data sets
(Empty / Small / Full) that replace all data after confirmation. No active
group, finish-on-tie, haptic or keep-screen settings.

### BugReport

Form for description, optional screenshot and crash log; opens an e-mail
intent. Bottom navigation is hidden.

### Rules

Static cheat sheet with a fixed 3-tab row: **Combinations** (combination
cards with card images cropped to the top half, how-to-beat note, full special
cards), **Flow** (numbered vertical timeline grouped into Before play,
Playing, Scoring & end, plus double win) and **Points** (card values, round
total, Small/Grand Tichu calls). Top bar has only the `⋮` bug report menu. No
ViewModel or repository.

## Components (core:ui)

- `GroupSelectorBar` + `GroupOption`: bar with measured-width dropdown.
- `GroupedPlayerPicker`: searchable grouped candidate cards.
- `PlayerPickerDialog`: shared dialog with optional new-entry section.
- `TopBarActionsMenu`: ⋮ menu with Report a bug.
- `RoundHistoryTable`: team header, round/swap rows, optional running totals.
- `Keypad`: 3x4 keypad with optional `trailingAction` slot.
- `EmptyState`, `TichuBadge`, `TeamColumnDivider`.
