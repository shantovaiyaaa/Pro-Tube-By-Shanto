package com.shanto.protube

import com.shanto.protube.ui.components.formatCompactCount
import com.shanto.protube.ui.components.formatDuration
import org.junit.Assert.assertEquals
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun formatDuration_formatsMinutesAndHours() {
        assertEquals("1:05", formatDuration(65))
        assertEquals("1:01:05", formatDuration(3665))
    }

    @Test
    fun formatCompactCount_formatsThousandsAndMillions() {
        assertEquals("1.5K", formatCompactCount(1500))
        assertEquals("2.3M", formatCompactCount(2_300_000))
    }
}
