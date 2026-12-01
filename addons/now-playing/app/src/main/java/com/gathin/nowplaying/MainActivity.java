package com.gathin.nowplaying;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.drawable.GradientDrawable;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.KeyEvent;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import java.util.List;

/**
 * What is playing on this TV, with transport controls.
 *
 * <p>Everything comes from {@link MediaSessionManager}: the player app (Spotify, YouTube Music, any app
 * that publishes a session) already holds the track, the artwork and the position, so this app makes no
 * network request and keeps no state of its own. It polls only while it is on screen, once a second, and
 * stops in {@code onPause}.
 */
public class MainActivity extends Activity {

    /** One second is enough for a progress bar that shows minutes, and costs nothing while off screen. */
    private static final long TICK_MS = 1000L;

    private final Handler handler = new Handler(Looper.getMainLooper());

    private TextView title;
    private TextView artist;
    private TextView album;
    private TextView position;
    private TextView duration;
    private TextView hint;
    private ImageView art;
    private View progressFill;
    private View progressTrack;
    private View controls;
    private TextView playPause;

    private MediaSessionManager sessions;
    private ComponentName listener;

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            refresh();
            handler.postDelayed(this, TICK_MS);
        }
    };

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_main);

        title = findViewById(R.id.title);
        artist = findViewById(R.id.artist);
        album = findViewById(R.id.album);
        position = findViewById(R.id.position);
        duration = findViewById(R.id.duration);
        hint = findViewById(R.id.hint);
        art = findViewById(R.id.art);
        progressFill = findViewById(R.id.progressFill);
        progressTrack = findViewById(R.id.progressTrack);
        controls = findViewById(R.id.controls);
        playPause = findViewById(R.id.playPause);

        sessions = (MediaSessionManager) getSystemService(MEDIA_SESSION_SERVICE);
        listener = new ComponentName(this, SessionAccessService.class);
    }

    @Override
    protected void onResume() {
        super.onResume();
        handler.post(tick);
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Nothing runs while the card is off screen.
        handler.removeCallbacks(tick);
    }

    /** The one session worth showing: playing first, then any that exists. */
    private MediaController current() {
        if (sessions == null) return null;
        List<MediaController> active;
        try {
            active = sessions.getActiveSessions(listener);
        } catch (SecurityException notEnabledYet) {
            // The owner has not enabled the listener; the screen says so rather than crashing.
            return null;
        }
        if (active == null || active.isEmpty()) return null;
        for (MediaController c : active) {
            PlaybackState s = c.getPlaybackState();
            if (s != null && s.getState() == PlaybackState.STATE_PLAYING) return c;
        }
        return active.get(0);
    }

    private void refresh() {
        MediaController c = current();
        if (c == null) {
            showEmpty(hasListenerAccess()
                    ? getString(R.string.nothing_playing)
                    : getString(R.string.needs_access));
            return;
        }
        MediaMetadata m = c.getMetadata();
        PlaybackState s = c.getPlaybackState();
        if (m == null) {
            showEmpty(getString(R.string.nothing_playing));
            return;
        }

        controls.setVisibility(View.VISIBLE);
        progressTrack.setVisibility(View.VISIBLE);
        hint.setVisibility(View.GONE);

        setText(title, m.getString(MediaMetadata.METADATA_KEY_TITLE));
        setText(artist, m.getString(MediaMetadata.METADATA_KEY_ARTIST));
        setText(album, m.getString(MediaMetadata.METADATA_KEY_ALBUM));

        Bitmap cover = m.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART);
        if (cover == null) cover = m.getBitmap(MediaMetadata.METADATA_KEY_ART);
        if (cover != null) {
            art.setImageBitmap(cover);
            art.setVisibility(View.VISIBLE);
        } else {
            art.setVisibility(View.INVISIBLE);
        }

        long total = m.getLong(MediaMetadata.METADATA_KEY_DURATION);
        long at = s == null ? 0L : s.getPosition();
        boolean playing = s != null && s.getState() == PlaybackState.STATE_PLAYING;
        playPause.setText(playing ? R.string.pause : R.string.play);

        position.setText(Clock.mmss(at));
        duration.setText(total > 0 ? Clock.mmss(total) : "");
        setProgress(Clock.fraction(at, total));
    }

    private boolean hasListenerAccess() {
        String enabled = Settings.Secure.getString(getContentResolver(), "enabled_notification_listeners");
        return enabled != null && enabled.contains(getPackageName());
    }

    private void showEmpty(String message) {
        title.setText(R.string.app_name);
        artist.setText("");
        album.setText("");
        position.setText("");
        duration.setText("");
        art.setVisibility(View.INVISIBLE);
        controls.setVisibility(View.GONE);
        progressTrack.setVisibility(View.GONE);
        hint.setText(message);
        hint.setVisibility(View.VISIBLE);
        setProgress(0f);
    }

    private void setText(TextView view, String value) {
        view.setText(value == null ? "" : value);
    }

    private void setProgress(float fraction) {
        View parent = progressTrack;
        int width = parent.getWidth();
        if (width <= 0) return;
        android.view.ViewGroup.LayoutParams lp = progressFill.getLayoutParams();
        lp.width = Math.round(width * fraction);
        progressFill.setLayoutParams(lp);
    }

    /** Play/pause, previous and next on the D-pad, so the remote drives the player directly. */
    @Override
    public boolean onKeyDown(int code, KeyEvent event) {
        MediaController c = current();
        if (c != null) {
            MediaController.TransportControls t = c.getTransportControls();
            PlaybackState s = c.getPlaybackState();
            boolean playing = s != null && s.getState() == PlaybackState.STATE_PLAYING;
            switch (code) {
                case KeyEvent.KEYCODE_DPAD_CENTER:
                case KeyEvent.KEYCODE_ENTER:
                case KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE:
                    if (playing) t.pause(); else t.play();
                    handler.post(tick);
                    return true;
                case KeyEvent.KEYCODE_DPAD_LEFT:
                case KeyEvent.KEYCODE_MEDIA_PREVIOUS:
                    t.skipToPrevious();
                    handler.post(tick);
                    return true;
                case KeyEvent.KEYCODE_DPAD_RIGHT:
                case KeyEvent.KEYCODE_MEDIA_NEXT:
                    t.skipToNext();
                    handler.post(tick);
                    return true;
                case KeyEvent.KEYCODE_DPAD_UP:
                    // Up opens the player itself, for everything this screen does not do.
                    Intent open = getPackageManager().getLeanbackLaunchIntentForPackage(c.getPackageName());
                    if (open == null) open = getPackageManager().getLaunchIntentForPackage(c.getPackageName());
                    if (open != null) startActivity(open);
                    return true;
                default:
                    break;
            }
        } else if (code == KeyEvent.KEYCODE_DPAD_CENTER && !hasListenerAccess()) {
            // Nothing to control yet: send the owner to the switch that grants access.
            try {
                startActivity(new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"));
            } catch (Exception noSuchScreen) {
                // Some TV builds have no such screen; the README gives the ADB command instead.
            }
            return true;
        }
        return super.onKeyDown(code, event);
    }
}
