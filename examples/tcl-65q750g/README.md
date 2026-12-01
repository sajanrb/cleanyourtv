# TCL 65Q750G (Smart TV Pro, G05)

Everything one TV needed, kept together so it can be put back: the debloat list, the launcher theme and
its wallpapers, and what was done in what order. The backups taken before the first change, and the
before-and-after screenshots, are in [`docs/my-tv/`](../../docs/my-tv/README.md).

- **Set:** TCL 65Q750G, sold as TCL Smart TV Pro. Device `G05`, product `G05_4K_US`, board `C05`,
  MediaTek MT5889, 2.7 GB RAM.
- **Software:** Google TV 11 (SDK 30), firmware `AR2101`, incremental **`AR67`**.
- **Network:** Wi-Fi.

The 55" sibling is [tcl-g05-google-tv](../tcl-g05-google-tv/), on the same board. This folder exists
because `AR67` is not one of the builds that list reports, and the two halves behave differently by
build there: `AR65` and `AR71` kept the new launcher as Home, `AR68` did not. **`AR67` behaves like
`AR65`/`AR71`:** both halves worked.

## What was done, in order

1. **Backed up** the package list, the disabled list, `getprop` and all settings.
2. **Debloated** in four batches with a screenshot between each, 21 packages
   ([`debloat.txt`](debloat.txt)). Rebooted after a `sync` and a 15 second wait.
   19 held; `com.tcl.usercenter` and `com.tcl.smartalexa` come back at every boot, as the G05 list says.
3. **Handed the Wi-Fi network over.** `dumpsys wifi` showed the saved network belonged to
   `com.google.android.tungsten.setupwraith`, so disabling it would have deleted the network and taken
   the TV off Wi-Fi and ADB. Forgetting it in the TV's own Settings is reported not to take on this
   board; `cmd wifi forget-network <id>` did. Re-joining it in Settings with the password gave it to
   `com.android.tv.settings`, and the network survived the next step.
4. **Disabled setupwraith**, then ran `launcher/build-and-install.sh`, which starts the new launcher and
   only then disables the stock one. Its first run, before the handover, correctly refused and rolled
   `launcherx` back, which is the guard working.
5. **Pushed the theme** in [`config.json`](config.json) with `tools/theme.sh`.

## Putting it back

```bash
# every package re-enabled (the stock launcher here is launcherx, not the script's default)
TV_HOST=<tv ip> tools/restore.sh examples/tcl-65q750g/debloat.txt com.google.android.apps.tv.launcherx

# the launcher's built-in look, instead of this theme
TV_HOST=<tv ip> tools/theme.sh --reset

# the stock Google TV home back in charge
TV_HOST=<tv ip> tools/venv/bin/python tools/tv.py "pm enable com.google.android.apps.tv.launcherx"
TV_HOST=<tv ip> tools/venv/bin/python tools/tv.py "pm enable com.google.android.tungsten.setupwraith"
TV_HOST=<tv ip> tools/venv/bin/python tools/tv.py "cmd package set-home-activity com.google.android.apps.tv.launcherx/.home.HomeActivity"
```

A factory reset undoes all of it too. Nothing here was uninstalled and nothing was flashed.

## The theme

[`config.json`](config.json) is a night look built from existing keys, pushed with
`tools/theme.sh examples/tcl-65q750g`:

- Five moonlit ridgeline wallpapers in [`wallpapers/`](wallpapers/), by time of day, rotating every
  30 minutes. They are the `ridgelines` theme's pictures, drawn in code and CC0; see
  [CREDITS.md](CREDITS.md).
- One frosted-glass dock row of six apps and no grid (`single_row`), no hero app name, and the app's own
  colour in the focus halo.
- No Inputs or Wi-Fi pill: this set's remote has an Input button, and Settings covers the rest. The
  top right keeps the app-library and Settings buttons.
- Back on Home opens the clock screensaver, and so do five idle minutes.

[`make_wallpaper.py`](make_wallpaper.py) draws the abstract backdrop used before the ridgelines; it is
kept because it needs no photo and no licence, for anyone who wants a plain dark field instead.

The launcher also carries a **lock-screen header** for this TV, which is a change to the launcher layout
on this branch rather than something a theme can set: the date on top, the time under it at 150sp on a
frosted slab (`drawable/clock_glass.xml`: a translucent white gradient over a hairline rim, so the
wallpaper shows through both the panel and the numerals), the whole block centred.

Two **glance pills** sit with it, both off by default and set here in `config.json`:

- `glance_media` on the date line's row below the clock: what is playing, as "Artist · Title", read from
  the media session of any player on the TV. No network. A paused track still shows, so the pill does
  not vanish the moment you press pause - Spotify sits at `STATE_PAUSED` with the track still loaded.
- `glance_weather` beside the date: the temperature now, with `weather_latitude`/`weather_longitude`.

`glance_media` needs the launcher's notification listener allowed, which is the only way a non-system
app may read another app's session. On this TV, writing `enabled_notification_listeners` by hand looked
like it worked and never bound the service, and the written value was gone after a reboot. This is what
worked, and held:

```bash
TV_HOST=<tv ip> tools/venv/bin/python tools/tv.py \
  "cmd notification allow_listener com.gathin.tvhome/com.gathin.tvhome.MediaGlanceService"
# check the list that actually decides:
TV_HOST=<tv ip> tools/venv/bin/python tools/tv.py \
  'dumpsys notification | grep -A4 "Allowed notification listeners:"'
```

Undo with `disallow_listener` and the same component.

`glance_weather` is the one place this launcher uses the network, and the fork carries the `INTERNET`
permission only for it: one request to Open-Meteo (no account, no key) every 30 minutes, while Home is
on screen, for those coordinates and nothing else. Upstream's launcher declares no network permission at
all, and `tests/test_launcher_no_network.py` still holds that line for every other file and permission -
its docstring says what this fork changed and why.

## Add-ons on this set

| Add-on | Why |
|---|---|
| [`addons/weather`](../../addons/weather/) | The forecast as a card. Open-Meteo, no account or key |
| [`addons/now-playing`](../../addons/now-playing/) | What is playing, with the remote as the transport. No network; written for this TV |

## Not done, on purpose

- **The app library and Settings are top-right buttons, not tiles in the dock.** Putting them in the
  scrolling row was wanted and not built: `AppAdapter` is built on `ResolveInfo`, one real Android
  activity per tile, so a synthetic "open the library" entry needs its own item type threaded through
  the sorting, the saved order, focus and launching - the Home path, which is the part of this launcher
  that strands a TV on a black screen when it goes wrong. `dock_band_all` fixed the thing that was
  actually broken (the glass band stopped after the sixth app while the row scrolled on), and the two
  round buttons are one Up press away.
- **ADB is still open on this TV.** Port 5555, plaintext, no authentication for anything already on the
  network. Close it when the work stops: Settings > System > Developer options, Network debugging and
  USB debugging off, then
  `TV_HOST=<tv ip> tools/venv/bin/python tools/adb-closed.py <tv ip>` - only that tool reporting the
  port closed counts, not how the toggle looks.

## Measured here

| | |
|---|---|
| Launcher memory | 35 MB PSS (of 2.7 GB) |
| Cold start | 594-765 ms |
| Launcher APK | 581,013 B, under the 576 KB gate |
| Home after a cold reboot | `com.gathin.tvhome`, no `RecoveryActivity` in logcat |
| Remote | Input, Settings, the app buttons and held volume all work, with no key service enabled |
