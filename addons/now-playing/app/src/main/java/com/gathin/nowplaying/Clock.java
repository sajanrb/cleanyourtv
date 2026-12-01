package com.gathin.nowplaying;

import java.util.Locale;

/**
 * Track times, kept apart from the Activity so they can be tested on the JVM.
 *
 * <p>A media session reports milliseconds, and reports them badly when it does not know: a live stream
 * has no duration, and a session that has not started yet answers -1. Both have to read as something
 * sensible rather than as a negative time or a full progress bar.
 */
final class Clock {

    private Clock() {
    }

    /** "3:07", or "1:02:40" once a track runs past the hour. Anything unknown or negative is "0:00". */
    static String mmss(long ms) {
        if (ms <= 0L) return "0:00";
        long total = ms / 1000L;
        long seconds = total % 60L;
        long minutes = (total / 60L) % 60L;
        long hours = total / 3600L;
        if (hours > 0L) {
            return String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds);
        }
        return String.format(Locale.US, "%d:%02d", minutes, seconds);
    }

    /**
     * How far through the track, 0 to 1. An unknown duration (a live stream, or -1 before playback
     * starts) is 0, so the bar stays empty instead of filling or running off the end.
     */
    static float fraction(long positionMs, long durationMs) {
        if (durationMs <= 0L || positionMs <= 0L) return 0f;
        if (positionMs >= durationMs) return 1f;
        return (float) positionMs / (float) durationMs;
    }
}
