package com.gathin.tvhome;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

/** The weather pill's text, read out of Open-Meteo's answer by hand (the launcher ships no JSON library). */
public class HomeGlanceWeatherTest {

    private static final String REAL = "{\"latitude\":37.76,\"longitude\":-122.4,"
            + "\"current_units\":{\"time\":\"iso8601\",\"temperature_2m\":\"°C\"},"
            + "\"current\":{\"time\":\"2026-12-01T09:00\",\"interval\":900,\"temperature_2m\":12.4}}";

    @Test
    public void reads_the_temperature_out_of_a_real_answer() {
        assertEquals("12°", HomeGlance.Weather.pill(REAL, false));
    }

    @Test
    public void rounds_to_whole_degrees() {
        assertEquals("13°", HomeGlance.Weather.pill("{\"current\":{\"temperature_2m\":12.6}}", false));
        assertEquals("12°", HomeGlance.Weather.pill("{\"current\":{\"temperature_2m\":12.4}}", false));
    }

    @Test
    public void keeps_a_below_zero_reading_negative() {
        assertEquals("-4°", HomeGlance.Weather.pill("{\"current\":{\"temperature_2m\":-3.7}}", false));
    }

    @Test
    public void fahrenheit_says_so_since_the_number_alone_is_ambiguous() {
        assertEquals("54°F", HomeGlance.Weather.pill("{\"current\":{\"temperature_2m\":54.1}}", true));
    }

    @Test
    public void a_space_after_the_colon_is_still_read() {
        assertEquals("7°", HomeGlance.Weather.pill("{\"current\": {\"temperature_2m\": 7.0}}", false));
    }

    @Test
    public void anything_without_a_temperature_is_null_rather_than_a_guess() {
        assertNull(HomeGlance.Weather.pill(null, false));
        assertNull(HomeGlance.Weather.pill("", false));
        assertNull(HomeGlance.Weather.pill("{\"error\":true,\"reason\":\"no such place\"}", false));
        assertNull(HomeGlance.Weather.pill("{\"current\":{\"temperature_2m\":}}", false));
        assertNull(HomeGlance.Weather.pill("{\"current\":{\"temperature_2m\":\"warm\"}}", false));
    }
}
