package com.moneytree.game.engine

import com.moneytree.game.data.WeatherParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WeatherParserTest {

    @Test fun rainAmountMeansRaining() {
        assertEquals(true, WeatherParser.isRaining("""{"current":{"rain":0.4,"precipitation":0.4,"weather_code":61}}"""))
    }

    @Test fun clearSkyIsNotRaining() {
        assertEquals(false, WeatherParser.isRaining("""{"current":{"rain":0.0,"precipitation":0.0,"weather_code":1}}"""))
    }

    @Test fun thunderstormCodeCountsEvenWithZeroRain() {
        assertEquals(true, WeatherParser.isRaining("""{"current":{"rain":0.0,"precipitation":0.0,"weather_code":95}}"""))
    }

    @Test fun snowIsNotRain() {
        assertEquals(false, WeatherParser.isRaining("""{"current":{"rain":0.0,"precipitation":0.0,"weather_code":73}}"""))
    }

    @Test fun badResponsesGiveNull() {
        assertNull(WeatherParser.isRaining("{}"))
        assertNull(WeatherParser.isRaining("not json"))
        assertNull(WeatherParser.isRaining(""))
    }
}
