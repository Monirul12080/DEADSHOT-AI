package com.deadshot.ai

import com.deadshot.ai.core.device.DeviceOwnerCommand
import com.deadshot.ai.core.device.DeviceOwnerCommandParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DeviceOwnerCommandParserTest {
    @Test
    fun parsesExactEnglishNavigationCommands() {
        assertEquals(DeviceOwnerCommand.BACK, DeviceOwnerCommandParser.parse("Deadshot, go back"))
        assertEquals(DeviceOwnerCommand.HOME, DeviceOwnerCommandParser.parse("deadshot go home"))
        assertEquals(DeviceOwnerCommand.RECENTS, DeviceOwnerCommandParser.parse("deadshot open recent apps"))
        assertEquals(DeviceOwnerCommand.NOTIFICATIONS, DeviceOwnerCommandParser.parse("phone: notifications"))
        assertEquals(DeviceOwnerCommand.QUICK_SETTINGS, DeviceOwnerCommandParser.parse("deadshot open quick settings"))
        assertEquals(DeviceOwnerCommand.INSPECT_SCREEN, DeviceOwnerCommandParser.parse("deadshot inspect screen"))
    }

    @Test
    fun parsesBanglaNavigationCommands() {
        assertEquals(DeviceOwnerCommand.BACK, DeviceOwnerCommandParser.parse("ডেডশট পিছনে যাও"))
        assertEquals(DeviceOwnerCommand.INSPECT_SCREEN, DeviceOwnerCommandParser.parse("ডেডশট، স্ক্রিন দেখো"))
        assertEquals(DeviceOwnerCommand.HOME, DeviceOwnerCommandParser.parse("ডেডশট হোমে যাও"))
        assertEquals(DeviceOwnerCommand.RECENTS, DeviceOwnerCommandParser.parse("ডেডশট রিসেন্ট অ্যাপস খোলো"))
        assertEquals(DeviceOwnerCommand.NOTIFICATIONS, DeviceOwnerCommandParser.parse("ডেডশট নোটিফিকেশন দেখাও"))
        assertEquals(DeviceOwnerCommand.INSPECT_SCREEN, DeviceOwnerCommandParser.parse("ডেডশট স্ক্রিনে কী আছে বলো"))
    }

    @Test
    fun ordinaryQuestionsAndQuotedCommandsDoNotTriggerActions() {
        assertNull(DeviceOwnerCommandParser.parse("How do I go back to the previous screen?"))
        assertNull(DeviceOwnerCommandParser.parse("Please explain the phrase 'deadshot go home'."))
        assertNull(DeviceOwnerCommandParser.parse("go back"))
        assertNull(DeviceOwnerCommandParser.parse("deadshot delete my files"))
    }
}
