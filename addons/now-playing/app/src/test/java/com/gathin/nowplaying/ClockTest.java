package com.gathin.nowplaying;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class ClockTest {

    @Test
    public void formats_minutes_and_seconds() {
        assertEquals("0:00", Clock.mmss(0L));
        assertEquals("0:07", Clock.mmss(7_000L));
        assertEquals("3:07", Clock.mmss(187_000L));
        assertEquals("59:59", Clock.mmss(3_599_000L));
    }

    @Test
    public void formats_hours_for_a_long_track() {
        assertEquals("1:00:00", Clock.mmss(3_600_000L));
        assertEquals("1:02:40", Clock.mmss(3_760_000L));
    }

    @Test
    public void a_session_that_does_not_know_its_position_reads_as_zero() {
        // MediaSession answers -1 before playback starts; a negative time must not print as one.
        assertEquals("0:00", Clock.mmss(-1L));
        assertEquals("0:00", Clock.mmss(Long.MIN_VALUE));
    }

    @Test
    public void fraction_is_zero_until_both_numbers_are_known() {
        // A live stream has no duration: the bar stays empty rather than full.
        assertEquals(0f, Clock.fraction(10_000L, 0L), 0.0001f);
        assertEquals(0f, Clock.fraction(10_000L, -1L), 0.0001f);
        assertEquals(0f, Clock.fraction(-1L, 200_000L), 0.0001f);
    }

    @Test
    public void fraction_tracks_the_position() {
        assertEquals(0.5f, Clock.fraction(100_000L, 200_000L), 0.0001f);
        assertEquals(0.25f, Clock.fraction(50_000L, 200_000L), 0.0001f);
    }

    @Test
    public void fraction_never_runs_past_the_end() {
        // Some players report a position a little past the duration as a track ends.
        assertEquals(1f, Clock.fraction(201_000L, 200_000L), 0.0001f);
    }
}
