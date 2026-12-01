# My TV: TCL 65Q750G

The record of one TV's clean-up, kept in the repository so the whole thing can be recovered from a
`git pull` alone. The list, the theme and the wallpapers live in
[`examples/tcl-65q750g/`](../../examples/tcl-65q750g/); this folder is the evidence and the backups.

## Rolling everything back

Read [`examples/tcl-65q750g/README.md`](../../examples/tcl-65q750g/README.md) — it has the commands, in
order. The short version, from a fresh clone:

```bash
python3 -m venv tools/venv && tools/venv/bin/pip install -r tools/requirements.txt
TV_HOST=<tv ip> tools/restore.sh examples/tcl-65q750g/debloat.txt com.google.android.apps.tv.launcherx
TV_HOST=<tv ip> tools/theme.sh --reset
```

Nothing was uninstalled and nothing was flashed, so a factory reset undoes all of it too.

## Backups, taken before the first change

| File | What it is |
|---|---|
| [`backup/packages-all.txt`](backup/packages-all.txt) | Every package installed, 135 of them |
| [`backup/packages-disabled-before.txt`](backup/packages-disabled-before.txt) | What was already disabled: one package |
| [`backup/getprop.txt`](backup/getprop.txt) | The TV's properties. The serial numbers are redacted |
| [`backup/settings.txt`](backup/settings.txt) | `global`, `secure` and `system` settings. A MAC address and the Wi-Fi names are redacted |
| [`backup/disabled-before-reboot.txt`](backup/disabled-before-reboot.txt) | The 21 packages disabled, before the first reboot |
| [`backup/disabled-after-reboot.txt`](backup/disabled-after-reboot.txt) | The 19 still disabled after it: `com.tcl.usercenter` and `com.tcl.smartalexa` come back at every boot |

Identifiers are redacted even though this fork is private: a repository changes hands more easily than
a TV does, and `CODE_OF_CONDUCT.md` asks for it.

## How it went

| | |
|---|---|
| ![before](shots/01-before-stock-ads.jpg) | **Before.** The stock Google TV home: a promoted Haystack News panel and a Tubi advert across the top half |
| ![after debloat](shots/02-after-debloat.jpg) | **After the debloat**, before the launcher. TCL's rows are gone; the "Sponsored" banner that is left belongs to Google's own launcher and cannot be disabled piecemeal |
| ![first run](shots/03-launcher-first-run.jpg) | **The new launcher's first run**, still on the stock arrangement: greeting, clock, pills, dock |
| ![inputs](shots/04-inputs-menu-ps5.jpg) | **The Inputs menu**, which found the PlayStation 5 on HDMI 1 by name over CEC |
| ![clock screensaver](shots/05-clock-screensaver.jpg) | **Back on Home** opens the clock screensaver (`back_opens_clock`) |
| ![ridgeline](shots/06-night-ridgeline.jpg) | **The night theme**: moonlit ridgelines, a single frosted dock row, icon-only buttons |
| ![glass clock](shots/07-glass-clock-and-pills.jpg) | **The lock-screen header**: date and weather on top, the time on a frosted slab you can see the mountains through, and what is playing in a pill below |
| ![dock band](shots/08-dock-band-scrolled.jpg) | **The dock scrolled right** with `dock_band_all`, so the glass band runs behind every app instead of ending after the sixth |

Screenshots are resized and re-encoded; the originals stayed on the computer that took them.
