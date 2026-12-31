package com.example

import com.example.data.model.ScheduleDaysHelper
import com.example.data.model.SourcePlatform
import com.example.ui.components.formatDuration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class RadioLogicUnitTest {

    @Test
    fun `formatDuration formats milliseconds accurately`() {
        assertEquals("00:00", formatDuration(0L))
        assertEquals("00:00", formatDuration(-500L))
        assertEquals("00:09", formatDuration(9_000L))
        assertEquals("01:05", formatDuration(65_000L))
        assertEquals("12:34", formatDuration(754_000L))
    }

    @Test
    fun `schedule days bitmask toggles and formats correctly`() {
        assertEquals("Todos os dias", ScheduleDaysHelper.formatMask(ScheduleDaysHelper.ALL_DAYS))
        assertEquals("Seg a Sex", ScheduleDaysHelper.formatMask(ScheduleDaysHelper.WEEKDAYS))
        assertEquals("Sáb e Dom", ScheduleDaysHelper.formatMask(ScheduleDaysHelper.WEEKEND))
        assertEquals("Nenhum dia", ScheduleDaysHelper.formatMask(0))

        // Toggle Monday (bit 1) off from weekdays
        val withoutMon = ScheduleDaysHelper.toggleDay(ScheduleDaysHelper.WEEKDAYS, 1)
        assertFalse(ScheduleDaysHelper.isDayEnabled(withoutMon, 1))
        assertTrue(ScheduleDaysHelper.isDayEnabled(withoutMon, 2))
        assertEquals("Ter, Qua, Qui, Sex", ScheduleDaysHelper.formatMask(withoutMon))

        // Calendar SUNDAY -> 0, SATURDAY -> 6
        assertEquals(0, ScheduleDaysHelper.calendarDayToBitIndex(Calendar.SUNDAY))
        assertEquals(1, ScheduleDaysHelper.calendarDayToBitIndex(Calendar.MONDAY))
        assertEquals(6, ScheduleDaysHelper.calendarDayToBitIndex(Calendar.SATURDAY))
    }

    @Test
    fun `external source platforms distinguish direct stream from authorized app handoff`() {
        assertTrue(SourcePlatform.ICECAST.directStreamCapable)
        assertTrue(SourcePlatform.SHOUTCAST.directStreamCapable)
        assertTrue(SourcePlatform.ONLINE_RADIO.directStreamCapable)
        assertTrue(SourcePlatform.DIRECT_AUDIO.directStreamCapable)

        assertFalse(SourcePlatform.YOUTUBE.directStreamCapable)
        assertFalse(SourcePlatform.YOUTUBE_MUSIC.directStreamCapable)
        assertFalse(SourcePlatform.SPOTIFY.directStreamCapable)
    }
}
