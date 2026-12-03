# Changing icons without editing code

Every icon is drawn by `ui/sketch/SketchIcons.kt`. To replace one, add a
drawable with the matching name to `app/src/main/res/drawable/`; the app uses it
automatically everywhere that icon appears, and falls back to the built-in icon
when no file exists. Delete the file to go back to the original.

- Format: Android vector drawable (`.xml`, recommended), or `.png` / `.webp`.
- Size: 24 x 24 dp viewport, outline style, 2 dp stroke. Keep the artwork inside
  a 2 dp margin.
- Colour: the app tints the icon with the theme colour, so draw it in a single
  colour (any colour is replaced).
- Names (lowercase, no spaces):

| File name (without extension) | Icon |
|---|---|
| `ic_custom_undo` | Undo |
| `ic_custom_erase` | Erase |
| `ic_custom_notes` | Notes |
| `ic_custom_hint` | Hint |
| `ic_custom_pause` | Pause |
| `ic_custom_play` | Play |
| `ic_custom_plus` | Plus |
| `ic_custom_refresh` | Refresh |
| `ic_custom_trophy` | Trophy |
| `ic_custom_info` | Info |
| `ic_custom_settings` | Settings |
| `ic_custom_clock` | Clock |
| `ic_custom_close` | Close |
| `ic_custom_language` | Language |
| `ic_custom_history` | History |
| `ic_custom_export` | Export |
| `ic_custom_import` | Import |
| `ic_custom_check` | Check |
| `ic_custom_home` | Home |
| `ic_custom_calendar` | Calendar |
| `ic_custom_stats` | Stats |
| `ic_custom_back` | Back |
| `ic_custom_user` | User |
| `ic_custom_rotate` | Rotate |

Example: to change the settings gear, upload `ic_custom_settings.xml` to
`app/src/main/res/drawable/` on GitHub. The next build shows it.

A free source of outline icons: export an SVG from any icon set whose licence you
accept, then convert it with Android Studio's *Vector Asset* tool or an online
SVG-to-Android-vector converter.
