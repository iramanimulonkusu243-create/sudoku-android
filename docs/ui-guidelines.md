# UI guidelines

## Header and top bar

- The header is one row: a hand-drawn icon and the app name.
- There is no "Logic without rush" slogan.
- The in-game top bar is one row:
  - on the left, one block: difficulty, mistakes (only when errors are shown)
    and timer;
  - on the right, two square unlabelled buttons: pause and new game.
- Icon buttons must have a `contentDescription` from string resources.
- "Rules", "History" and "Settings" live in the header and are not duplicated
  in settings. "Records" opens from the History dialog header, next to Close.
- Dialog headers accept extra action buttons before the Close button; History
  uses this for Records.

## New game dialog

- The new-game button (the rightmost icon in the top bar) opens a dialog.
- Tapping the current difficulty in the top bar also opens this dialog.
- In the dialog, tapping a difficulty only **selects** it.
- The game starts only with the **Start** button.
- "Cancel" closes the dialog without changes.
- The dialog must explain that the current game will be saved to history.
- The dialog has a **Show mistakes** checkbox. Its value becomes the default
  for the next new game (`show_errors` in SharedPreferences) and is stored in
  the game data for the whole game.
- Do not bring back starting a game immediately when a difficulty row is tapped.

## Settings

- Settings contain only the theme, board line style, same-digit highlight,
  language, data import/export, "About" and a link to the developer website
  `https://zakharenka.me`.
- The 9×9 board uses straight grid lines by default. The settings toggle can
  switch them back to hand-drawn wobbly lines; this affects only the board, not
  buttons, panels or icons.
- Same-digit highlighting can be disabled. This removes the highlight and the
  special text colour from cells with the selected digit and from matching note
  digits; peer highlighting remains.
- In fast mode the armed digit is highlighted on the board immediately, without
  waiting for a cell tap. A matching note highlights only that note digit, not
  the whole cell. The same note-digit highlight applies in normal mode when a
  filled cell is selected.
- Notes use a 3×3 mini-grid inside the cell, with each digit in its standard
  position. Note digits are hand-written like board digits, centred in their
  mini-cell and sized to fit. Highlighting a note paints the background of that
  digit only.
- The selected cell uses a light accent wash with a subtle hand-drawn hatch,
  and its digits and notes stay in ink. A selected mistake uses the light
  danger wash with red content. Peer cells use a weaker accent wash. Do not
  draw an outline square around the selected cell.
- The language is changed only through the native Android screen
  (`android.settings.APP_LOCALE_SETTINGS`), with no in-app language picker.
- Import and export use the system file picker (SAF).

## Game controls

- The action row has five buttons: Undo, Erase, Notes, Fast mode and Hint.
- It uses one row of five when the row is at least `600.dp` wide; otherwise it
  is a three-column grid with the second row centred. Action labels auto-size
  to one line, so the row keeps the same structure at every font scale.
- The fast mode button stays highlighted while the mode is on and
  its `contentDescription` spells out the full name.
- The chosen digit is highlighted on the number pad, and its
  `contentDescription` changes to "selected".

## Font scaling

- Support system font scale up to `2.0`.
- UI text uses `sp` and must wrap instead of being clipped. Do not give
  text-bearing rows a fixed height; use `heightIn(min = ...)` and vertical
  padding.
- Single-line titles use auto-sizing to keep the full word or dialog title
  visible.
- Game glyphs — board digits and number-pad digits — are vector drawings sized
  from their cell or key, not from the system font scale.
- Counts inside number-pad keys use a fixed `14 dp` physical size and bold
  weight, like the hint badge; they do not scale with the system font.
- The game top bar stays on one line at every font scale; the difficulty title
  auto-sizes. Never disable system font scaling globally.

## Keyboard

- Digits `1–9` on the main row and numpad enter the selected digit.
- `0`, Backspace and Delete erase the selected cell.
- Arrow keys move the selection one cell and stop at the board edges.
- Keyboard input is ignored while a dialog is open, during loading, pause or
  victory.
- Focus must return to the board after a dialog closes and after resume.

## Tablets

- At widths of `900.dp` and above, use the two-column layout: board on the
  left, keypad and actions on the right.
- Below `900.dp` — a single centred column (phones and portrait tablets).
- The panel is capped at `1120.dp` on wide screens and `720.dp` in compact
  mode. On tablet widths (`600.dp` and above) it is also capped at 90 % of the
  available width, up to `720.dp`, so the board and the 3+2 action grid fit
  vertically on a 7-inch screen without scrolling.
- In wide mode the board size is limited by width, height and a maximum of
  `760.dp`: `min(760.dp, availableWidth * 0.56, availableHeight - 160.dp)`,
  so the bottom row is not clipped on 7-inch tablets in landscape.
- Test changes on a 7-inch profile (`1200 x 1920`, `320 dpi`, `600 x 960 dp`)
  and on `Medium_Tablet` (`2560 x 1600`, `320 dpi`) in portrait and landscape.

## Theme and style

- The interface identity is **Sudoku Premium Minimal**: modern, restrained,
  elegant and easy to read, with a clear visual hierarchy and no unnecessary
  decoration.
- Use one consistent family of clean vector icons throughout the app. Do not
  mix emoji, 3D icons, unrelated icon packs or different illustration styles.
- Keep icon geometry, visual weight, sizing and alignment consistent. Icons
  must remain recognizable at small sizes and use the app theme's semantic
  colours.
- Use `SudokuTheme.colors` and `HandFont`, not default Material colours.
- For panels, buttons, lines and overlays, use the helpers in
  `ui/sketch/Sketch.kt`; for icons, use `ui/sketch/SketchIcons.kt`.
- Keep the interface uncluttered and readable in light, dark and scenic themes.
  Avoid decorative effects that compete with the Sudoku board.
- Do not add Material Icons or a second icon library. Extend the existing
  vector icon family so the visual language stays unified.
- All large digits (board cells and number-pad keys) are drawn by
  `ui/sketch/HandwrittenDigits.kt` and animate on input and erase. There is no
  plain-text digit mode and no handwritten-digits setting.
- The number-pad key shows the large handwritten digit with its remaining count
  centered underneath; zero is shown and the key stays disabled.

## Button colour palette

- Primary actions use a royal-blue fill (`#3867E8` light, `#7C9BFF` dark) with a high-contrast foreground. Icons, tabs and accents outside the board use the `brand` token of the same blue; the board keeps its own colours.
- Secondary actions use an opaque theme surface, blue-tinted foreground and a
  quiet semantic outline; they must not look transparent over the wallpaper.
- Selected or active controls use a restrained blue wash, blue icon/text and a
  stronger blue outline.
- Pressed controls use a darker or more saturated semantic button colour for
  immediate feedback.
- Disabled controls use a muted theme-specific colour and reduced emphasis,
  while keeping labels and icons readable.
- Define button colours as semantic tokens in `SketchColors` and provide
  light, dark and lake-theme values. Do not hard-code button colours in screens.
- Keep the existing board-selection, peer-highlight and mistake colours
  independent from the button palette.

## Button shapes and dimensions

- All buttons use a `14.dp` rounded-rectangle shape (no capsules or circles). Home primary action minimum height is `54.dp` and secondary action minimum height is `48.dp`; every touch target is at least `44.dp`.
- Top-bar icon buttons are `44.dp` rounded squares carrying a `24.dp` icon.
- Number-pad keys use a rounded-square shape with `14.dp` corner radius. Their height remains responsive to the game layout; do not alter the 9×9 board dimensions.
- In-game action icons use `48.dp` rounded-square buttons and `24.dp` icons, with their text label below.
- Dialog buttons use a `14.dp` rounded rectangle and at least `52.dp` height. Overlay actions use the same shape and at least `48.dp` height.
- Keep button shapes and dimensions in `ButtonMetrics`; avoid introducing isolated corner radii or sizes in screen code.
- Preserve adequate touch targets, text scaling and existing button behavior while applying geometry changes.

## Button interaction states

- **Default:** use the existing role colour and outline; do not add extra decoration.
- **Pressed:** change the surface immediately to the semantic `buttonPressed` colour and show a restrained accent outline. Keep the control's dimensions fixed; no jump, scale or layout shift. Preserve the standard touch indication.
- **Selected / active:** keep the `buttonSelected` wash and a clear primary outline for as long as the option is active. Expose selected state to accessibility services. Pressed feedback may temporarily replace the selected fill, but must not clear the selection.
- **Disabled:** do not respond to taps or keyboard activation. Use the theme's disabled surface and readable muted content; never rely on transparency alone. Completed number keys remain disabled and visible.
- **Keyboard focus:** show a distinct `buttonFocused` outline (about 2.5 dp) in light, dark and lake themes. Focus may coexist with selected state and must not change the button's size.
- **Loading / processing:** prevent duplicate activation while an operation is in progress. If the operation takes noticeable time, show a small progress indicator and restore the normal state when it finishes; do not show loading for instantaneous actions.
- **Error feedback:** do not turn ordinary buttons red for a Sudoku mistake. Keep error red reserved for the selected erroneous cell and relevant error feedback; button state and board error state remain separate.

State priority for visual feedback: disabled > pressed > selected > default for the surface; focus is a separate outline and remains visible when applicable. Keep all state colours in `SketchColors`, never hard-code them inside screen composables.

## Screen-specific button treatment

- **Home:** the daily-challenge feature card is a wide, quiet surface with a `20.dp` corner radius and a `96.dp` minimum height. The continue/new-game actions remain full-width capsules; continue is primary and new game is secondary when both are shown.
- **Daily challenge:** the month previous/next controls are circular `44.dp` touch targets with `22.dp` arrow glyphs. The play/done action uses the shared primary-button treatment and is disabled when the selected date cannot be played.
- **Statistics:** difficulty selectors remain tabs rather than raised buttons. Each tab gets at least a `48.dp` touch height; the active difficulty is indicated by the accent text and underline, not a filled button.
- **Main bottom navigation:** each tab keeps a minimum `64.dp` touch height, a `24.dp` icon and the existing active underline. Do not turn the navigation into large pill buttons.
- **Gameplay:** header controls use the shared circular `44.dp` button and `22.dp` icon. Undo, erase, notes and hint use the shared circular `48.dp` action buttons. Number-pad keys remain rounded squares and adapt to available vertical space.
- Keep these screen-specific values in `ButtonMetrics`; preserve each control's current action, enabled state, accessibility role and selected-state semantics.

## App icon

- The icon is adaptive: light, dark and monochrome layers.
- The foreground content is scaled to 80% around the centre
  (`scaleX`/`scaleY` = 0.8, `pivotX`/`pivotY` = 54) so masks do not clip the
  artwork. Do not remove this padding without a visual check.
- The monochrome layer must contain a digit.

## Localization

All user-facing text must come from resource files. See
[`languages.md`](languages.md) for the supported languages and the checklist for
adding a new one.


## Step 7 — What must not change

This step defines protected invariants for future visual refinement. Unless a separate feature request explicitly authorizes a change, UI polish must not alter the following:

- **Sudoku board and rules:** keep the 9×9 grid, its 3×3 regions, valid-solution logic, conflict rules, digit placement, note behavior, and win/lose conditions unchanged.
- **Game state and saved data:** do not change the data model, SharedPreferences keys, persistence format, save/resume behavior, game history, records, daily-challenge progress, or import/export compatibility.
- **Existing features and navigation:** every existing screen, dialog, menu, setting, and control keeps its purpose, destination, and action. Do not remove, rename, duplicate, or silently repurpose features.
- **Control behavior:** preserve tap, long-press (where already supported), keyboard, enabled/disabled, selected, pause/resume, undo, erase, notes, fast mode, hint, and new-game behavior. A visual state change must not change the action or game state.
- **Board semantics and colours:** preserve the established meanings of selected cell, matching digits, peers, and mistakes. Button-state colours must remain separate from Sudoku error/highlight colours.
- **Visual identity:** retain the existing Sudoku Premium Minimal direction, HandFont/handwritten digits, unified custom vector icon family, and current theme palette. Do not introduce emoji, unrelated icon packs, 3D artwork, or a new visual theme without approval.
- **Layout and accessibility:** do not distort the board or change its 9×9 proportions; preserve responsive phone/tablet layouts, touch targets, content descriptions, selected/disabled semantics, system font scaling, and readable text.
- **Themes and localization:** preserve light, dark, and lake themes and all existing language resources. User-facing strings remain localized in resource files.

### Step 7 acceptance checklist

Before accepting a visual change, verify that it changes presentation only; all controls still perform the same actions; a game can be started, paused, resumed, completed, saved and restored; history and settings remain intact; the board remains 9×9; and the app still builds successfully. If a requested design conflicts with one of these invariants, stop and ask before changing the protected behavior.

## Home screen (latest)

- Layout: gear at top-left; `SUDOKU` large and centred, the rest of the app name below it, smaller; logo cards; the daily-challenge card in the middle; Continue and New game pinned at the bottom centre.
- Daily challenge card: coral gradient `#FF9A80` to `#FF7B68` (135 degrees), soft shadow, dark text.
- Continue: royal-blue (`#3867E8`) capsule with a light vertical gradient, bold white text; below it a thin small line with the difficulty on the left and the elapsed game time on the right.
- New game: white capsule with a royal-blue outline and blue text, same height (`64.dp`) and shape as Continue.
- Icons can be replaced without code: see [`custom-icons.md`](custom-icons.md).
