package com.gathin.tvhome;

import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.TextView;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.List;
import java.util.Locale;

/**
 * The two pills under the clock: the weather, and what is playing.
 *
 * <p>Both are off unless a theme turns them on, and each hides its own pill when it has nothing to say,
 * so a TV that sets neither draws nothing extra and allocates nothing.
 *
 * <p><b>What is playing</b> is read from {@link MediaSessionManager} and costs no network. It needs the
 * launcher to be an enabled notification listener, which is the only way a non-system app may read
 * another app's session; without it this half stays quiet rather than asking for anything.
 *
 * <p><b>The weather</b> is the one place this launcher touches the network. One request to Open-Meteo,
 * which needs no account or key, at most every {@link #WEATHER_REFRESH_MS}, on a background thread, with
 * the last reading kept so a restart shows something immediately. It asks for the current temperature and
 * nothing else: no location lookup, no identifier, no analytics. The coordinates come from the theme, so
 * the TV never reports where it is.
 */
final class HomeGlance {

    /** Half an hour. The forecast does not move faster, and the TV should not either. */
    private static final long WEATHER_REFRESH_MS = 30 * 60 * 1000L;
    /** How often the media pill re-reads the session while Home is on screen. Reading it is a local call. */
    private static final long MEDIA_TICK_MS = 3000L;
    /** A media session that has been opened but never played has no metadata; it reads as nothing. */
    private static final String PREFS = "glance";

    private final Context context;
    private final View row;
    private final TextView weatherPill;
    private final TextView mediaPill;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final SharedPreferences cache;

    private final boolean wantWeather;
    private final boolean wantMedia;
    private final String latitude;
    private final String longitude;
    private final boolean fahrenheit;

    private MediaSessionManager sessions;
    private ComponentName listener;
    private long weatherFetchedAt;
    private Thread weatherThread;

    HomeGlance(Context context, View row, TextView weatherPill, TextView mediaPill, Config cfg) {
        this.context = context;
        this.row = row;
        this.weatherPill = weatherPill;
        this.mediaPill = mediaPill;
        this.cache = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        this.wantMedia = cfg.glanceMedia;
        this.latitude = cfg.weatherLatitude;
        this.longitude = cfg.weatherLongitude;
        this.fahrenheit = cfg.weatherFahrenheit;
        // Without a place there is nothing to ask for, so the weather half stays off rather than guessing.
        this.wantWeather = cfg.glanceWeather && !latitude.isEmpty() && !longitude.isEmpty();
        if (wantMedia) {
            sessions = (MediaSessionManager) context.getSystemService(Context.MEDIA_SESSION_SERVICE);
            listener = new ComponentName(context, MediaGlanceService.class);
        }
        if (wantWeather) {
            // Show the last reading at once; the network can take seconds, and a stale degree beats a gap.
            String last = cache.getString("weather", "");
            if (!last.isEmpty()) setPill(weatherPill, last);
        }
    }

    /**
     * Called when Home comes forward. The media pill then follows the player on its own: a track changes
     * whenever the owner says so, not on the clock's minute, so it is re-read every
     * {@link #MEDIA_TICK_MS} while Home is on screen and never while it is not.
     */
    void refresh() {
        if (wantMedia) {
            main.removeCallbacks(mediaTick);
            main.post(mediaTick);
        }
        if (wantWeather) refreshWeather();
        updateRow();
    }

    /** Nothing of ours runs while Home is not on screen. */
    void stop() {
        main.removeCallbacks(mediaTick);
        Thread running = weatherThread;
        if (running != null) running.interrupt();
        weatherThread = null;
    }

    private final Runnable mediaTick = new Runnable() {
        @Override
        public void run() {
            refreshMedia();
            updateRow();
            main.postDelayed(this, MEDIA_TICK_MS);
        }
    };

    private void refreshMedia() {
        String text = nowPlaying();
        if (text == null) {
            mediaPill.setVisibility(View.GONE);
        } else {
            setPill(mediaPill, text);
        }
    }

    /**
     * "Artist · Title" for the track on screen, or null when there is none to name.
     *
     * <p>A paused track counts. Spotify sits at {@code STATE_PAUSED} with the track still loaded the
     * moment you stop it, and an owner looking at Home wants to see what is cued up, not a pill that
     * disappears the instant they press pause. Only a session with no usable metadata is skipped, and a
     * playing one is preferred over a paused one when both exist.
     */
    private String nowPlaying() {
        if (sessions == null) return null;
        List<MediaController> active;
        try {
            active = sessions.getActiveSessions(listener);
        } catch (SecurityException notAListener) {
            // The owner has not enabled the listener. Ask for nothing and show nothing.
            return null;
        }
        if (active == null) return null;
        String paused = null;
        for (MediaController controller : active) {
            PlaybackState state = controller.getPlaybackState();
            if (state == null) continue;
            int code = state.getState();
            boolean playing = code == PlaybackState.STATE_PLAYING;
            boolean holding = code == PlaybackState.STATE_PAUSED || code == PlaybackState.STATE_BUFFERING;
            if (!playing && !holding) continue;
            String label = label(controller.getMetadata());
            if (label == null) continue;
            if (playing) return label;
            if (paused == null) paused = label;
        }
        return paused;
    }

    /** "Artist · Title", "Title" without an artist, or null when the session names neither. */
    private static String label(MediaMetadata meta) {
        if (meta == null) return null;
        String title = meta.getString(MediaMetadata.METADATA_KEY_TITLE);
        if (title == null || title.isEmpty()) return null;
        String artist = meta.getString(MediaMetadata.METADATA_KEY_ARTIST);
        if (artist == null || artist.isEmpty()) artist = meta.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST);
        if (artist == null || artist.isEmpty()) return title;
        return artist + "  ·  " + title;
    }

    private void refreshWeather() {
        long now = System.currentTimeMillis();
        if (now - weatherFetchedAt < WEATHER_REFRESH_MS) return;
        if (weatherThread != null && weatherThread.isAlive()) return;
        weatherFetchedAt = now;
        weatherThread = new Thread(this::fetchWeather, "glance-weather");
        weatherThread.setDaemon(true);
        weatherThread.start();
    }

    /** One short GET on a background thread. Any failure leaves the last reading on screen. */
    private void fetchWeather() {
        HttpURLConnection connection = null;
        try {
            String unit = fahrenheit ? "fahrenheit" : "celsius";
            URL url = new URL("https://api.open-meteo.com/v1/forecast?latitude=" + latitude
                    + "&longitude=" + longitude
                    + "&current=temperature_2m&temperature_unit=" + unit
                    + "&forecast_days=1");
            connection = (HttpURLConnection) url.openConnection();
            connection.setConnectTimeout(8000);
            connection.setReadTimeout(8000);
            connection.setRequestProperty("Accept", "application/json");
            if (connection.getResponseCode() != 200) return;
            StringBuilder body = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(connection.getInputStream(), "UTF-8"))) {
                String line;
                while ((line = reader.readLine()) != null) body.append(line);
            }
            String text = Weather.pill(body.toString(), fahrenheit);
            if (text == null) return;
            cache.edit().putString("weather", text).apply();
            main.post(() -> {
                setPill(weatherPill, text);
                updateRow();
            });
        } catch (Exception offline) {
            // No network, no DNS, a timeout: the pill keeps whatever it had. Nothing is reported anywhere.
        } finally {
            if (connection != null) connection.disconnect();
        }
    }

    private void setPill(TextView pill, String text) {
        pill.setText(text);
        pill.setVisibility(View.VISIBLE);
    }

    /**
     * The row goes when every pill inside it is hidden, so the clock keeps its spacing.
     *
     * <p>Which pills those are depends on the layout: the default one puts the weather on the date line
     * above the clock and leaves only the media pill here, while {@code layout-iw} keeps the stock
     * right-to-left header and holds both. Asking the row what it actually contains covers both without
     * either layout having to tell this class which one it is.
     */
    private void updateRow() {
        boolean any = false;
        if (row instanceof android.view.ViewGroup) {
            android.view.ViewGroup group = (android.view.ViewGroup) row;
            for (int i = 0; i < group.getChildCount() && !any; i++) {
                any = group.getChildAt(i).getVisibility() == View.VISIBLE;
            }
        } else {
            any = mediaPill.getVisibility() == View.VISIBLE;
        }
        row.setVisibility(any ? View.VISIBLE : View.GONE);
    }

    /** Formatting kept apart from the network and the views, so it can be tested on the JVM. */
    static final class Weather {

        private Weather() {
        }

        /**
         * "12°" from Open-Meteo's answer, or null when there is no temperature in it.
         *
         * <p>Parsed by hand rather than with a JSON library: the launcher ships no dependencies, and the
         * one number wanted is easier to read out than a parser is to justify in the APK budget.
         */
        static String pill(String json, boolean fahrenheit) {
            if (json == null) return null;
            // The key appears twice: once in "current_units", where the value is the string "°C", and once
            // in "current" with the reading. Take the first one whose value is a number, so neither the
            // order of the blocks nor the units line can be mistaken for a temperature.
            int at = json.indexOf("\"temperature_2m\"");
            while (at >= 0) {
                String value = numberAfter(json, at);
                if (value != null) {
                    try {
                        return String.format(Locale.US, "%d°%s",
                                Math.round(Double.parseDouble(value)), fahrenheit ? "F" : "");
                    } catch (NumberFormatException notANumber) {
                        return null;
                    }
                }
                at = json.indexOf("\"temperature_2m\"", at + 1);
            }
            return null;
        }

        /** The number after this key's colon, or null when what follows is not one. */
        private static String numberAfter(String json, int keyAt) {
            int colon = json.indexOf(':', keyAt);
            if (colon < 0) return null;
            int start = colon + 1;
            while (start < json.length() && json.charAt(start) == ' ') start++;
            int end = start;
            while (end < json.length() && "-+.0123456789".indexOf(json.charAt(end)) >= 0) end++;
            return end > start ? json.substring(start, end) : null;
        }
    }
}
