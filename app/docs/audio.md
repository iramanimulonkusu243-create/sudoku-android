# Audio system

* Code: `app/src/main/java/me/zakharenka/sudoku/audio/GameAudio.kt`.
* Settings (Settings → Audio): sound effects on/off + volume (default on, 65 %), ambient music
  on/off + volume (default off). Independent, saved in SharedPreferences.
* **Sound effects and music files are not shipped**: add your own `.ogg` files (Vorbis keeps the
  APK small) in `app/src/main/res/raw` with these exact names; any missing file is simply skipped.
  * Effects (20): `sfx_click`, `sfx_correct`, `sfx_error`, `sfx_victory`, `sfx_stars`,
    `sfx_timer_warning`, `sfx_hint`, `sfx_erase`, `sfx_undo`, `sfx_redo`, `sfx_pause`,
    `sfx_resume`, `sfx_open`, `sfx_close`, `sfx_unlock`, `sfx_record`, `sfx_daily_complete`,
    `sfx_wheel_start`, `sfx_wheel_tick`, `sfx_wheel_result`.
  * Music (loops, cross-fade 800 ms): `music_menu` (Elegant Welcome), `music_game` (Deep Focus),
    `music_daily` (Daily Challenge). Levels applied automatically: menu 38 %, game 22 %,
    daily 32 %, scaled by the user's music volume.
* Redo has an effect file (`sfx_redo`) but the game has no redo action, so nothing triggers it.
* The timer warning plays 5 s before each star threshold (5, 7.5 and 10 min); no ticking.
