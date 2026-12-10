package com.kbseyam.prayertimes

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MainActivityWidgetTypeTest {

    @Test
    fun `parseWidgetType accepts known widget type constants`() {
        assertEquals(
            MainActivity.WIDGET_TYPE_HORIZONTAL,
            MainActivity.parseWidgetType(MainActivity.WIDGET_TYPE_HORIZONTAL),
        )
        assertEquals(
            MainActivity.WIDGET_TYPE_VERTICAL,
            MainActivity.parseWidgetType(MainActivity.WIDGET_TYPE_VERTICAL),
        )
    }

    @Test
    fun `parseWidgetType rejects null or arbitrary untrusted extras`() {
        assertNull(MainActivity.parseWidgetType(null))
        assertNull(MainActivity.parseWidgetType(""))
        assertNull(MainActivity.parseWidgetType("spoofed_type"))
    }
}
