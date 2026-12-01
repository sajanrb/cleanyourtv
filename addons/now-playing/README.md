# Now Playing

What is playing on this TV, with the remote as the transport: the track, the artist, the album, the
artwork and a progress bar, over the same near-black as the launcher's dark themes. For the
[Clean Your TV](../../README.md) launcher it declares a [module card](../../docs/modules.md), so once you
answer **Show card** its tile reads "Now Playing" with a green glow; on any other Android TV home it is an
ordinary app.

Works with any app that publishes a media session: Spotify, YouTube Music, a podcast player, anything
using `MediaSession`. Nothing is Spotify-specific.

## No network, ever

The app declares **no `INTERNET` permission**. Everything on screen is read from the media session of a
player already running on this TV, through `MediaSessionManager`. There is no API, no account, no key and
no request. It polls once a second **only while it is on screen** and stops in `onPause`, so nothing runs
in the background.

## Permissions

**None.** The manifest declares no `uses-permission` at all, `INTERNET` included.

What it does need is one switch the owner turns on: **notification access**. Reading another app's media
session needs either `MEDIA_CONTENT_CONTROL`, which only a system app can hold, or an enabled
**notification listener**. This app takes the second route: it ships a `NotificationListenerService` that
does nothing at all with notifications (`SessionAccessService` is an empty subclass) and exists only so
`MediaSessionManager` will answer `getActiveSessions`. Until it is enabled the app shows a message
instead of a track, and it reads no notification either way.

Enable it once, either way:

- **On the TV:** open Now Playing and press OK on the message, which opens the notification-access screen,
  then switch Now Playing on. Some TV builds have no such screen; use the command below.
- **Over ADB**, with the command that asks Android to allow it:

  ```bash
  TV_HOST=<tv ip> tools/venv/bin/python tools/tv.py \
    "cmd notification allow_listener com.gathin.nowplaying/com.gathin.nowplaying.SessionAccessService"
  ```

  Undo with `disallow_listener` and the same component, or uninstall the app.

  **Use that command, not `settings put secure enabled_notification_listeners`.** Writing the setting by
  hand looks like it works - the value reads back with the component in it - while Android never binds
  the service, so the app keeps saying it has no permission. On a TCL 65Q750G (Google TV 11) the written
  value also disappeared at the next boot, leaving only the stock launcher's own listener. The
  `cmd notification` route went through at once and held:
  `dumpsys notification | grep -A4 "Allowed notification listeners:"` is where to check, and it is the
  list that decides, not the setting.

## The remote

| Key | What it does |
|---|---|
| OK | Play or pause |
| Left | Previous track |
| Right | Next track |
| Up | Open the player app itself (Spotify and so on) |
| Back | Leave |

The media keys (`MEDIA_PLAY_PAUSE`, `MEDIA_NEXT`, `MEDIA_PREVIOUS`) work too, where the remote has them.

## When it shows nothing

"Nothing is playing" means the sessions were read and none is playing. A player that has been opened but
never started a track publishes a session with no metadata and `state=0`; it reads as nothing playing,
which is correct. Start a track in the player and come back.

"Now Playing needs permission" means the notification listener is not enabled yet; see above.

## Build

```bash
cd addons/now-playing
./gradlew assembleRelease
```

JDK 17, Android SDK platform 34, build-tools 34.0.0, as the launcher needs. The release APK is signed
with the debug key, like the launcher: it is sideloaded over ADB, never published.

Install it the way the launcher is installed, over the shell rather than `adb install`, which can hang
waiting for an on-screen confirmation on Android 14:

```bash
TV_HOST=<tv ip> tools/venv/bin/python tools/b64push.py \
  addons/now-playing/app/build/outputs/apk/release/app-release.apk /data/local/tmp/nowplaying.apk
TV_HOST=<tv ip> tools/venv/bin/python tools/tv.py "pm install -r /data/local/tmp/nowplaying.apk"
```

## Tested on

A TCL 65Q750G (Smart TV Pro, G05 board, Google TV 11, firmware AR67), with Spotify
(`com.spotify.tv.android`). Release APK 15 KB.
