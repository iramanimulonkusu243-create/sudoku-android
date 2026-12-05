# Audio system

* Code: `app/src/main/java/me/zakharenka/sudoku/audio/GameAudio.kt`.
* Settings (Settings → Audio): sound effects on/off + volume (default on, 65 %), ambient music
  on/off + volume (default off). Independent, saved in SharedPreferences.
* **Sound effects** are local files `app/src/main/res/raw/sfx_*.ogg` (20 files, preloaded in a
  `SoundPool`). The shipped files are *provisional* synthesised sounds produced by
  `tools/generate_sfx.py`; replace any file by your own `.ogg` with the same name.
* **Music** files are optional and not shipped yet. Add them as
  `music_menu.ogg` (Elegant Welcome), `music_game.ogg` (Deep Focus), `music_daily.ogg`
  (Daily Challenge) in `res/raw`; they loop and cross-fade (800 ms). Recommended levels are applied
  automatically (menu 38 %, game 22 %, daily 32 %, scaled by the user's music volume).
  Use `.ogg` (Vorbis) to keep the APK small.
* Redo has an effect file (`sfx_redo`) but the game has no redo action, so nothing triggers it.
* The timer warning plays 5 s before each star threshold (5, 7.5 and 10 min); no ticking.
