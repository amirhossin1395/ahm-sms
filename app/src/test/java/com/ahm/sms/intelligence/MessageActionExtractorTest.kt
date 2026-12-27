package com.ahm.sms.intelligence

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MessageActionExtractorTest {
    @Test fun extractsLabeledTrackingCode() {
        val actions = MessageActionExtractor.extract("کد رهگیری: AB-123456")
        assertEquals(1, actions.size)
        assertEquals(MessageActionType.TRACKING_CODE, actions.single().type)
        assertEquals("AB-123456", actions.single().value)
    }

    @Test fun extractsPhoneAndIsoDate() {
        val actions = MessageActionExtractor.extract("تماس: +989121234567 تاریخ 2026-12-27")
        assertTrue(actions.any { it.type == MessageActionType.PHONE_NUMBER })
        assertTrue(actions.any { it.type == MessageActionType.DATE && it.value == "2026-12-27" })
        assertEquals(1, actions.count { it.type == MessageActionType.PHONE_NUMBER })
    }

    @Test fun ignoresUnlabeledRandomCodesAndEmptyText() {
        assertTrue(MessageActionExtractor.extract("AB123456").isEmpty())
        assertTrue(MessageActionExtractor.extract("   ").isEmpty())
    }

    @Test fun removesDuplicateActions() {
        val actions = MessageActionExtractor.extract("رهگیری: ZX-12345 و رهگیری: ZX-12345")
        assertEquals(1, actions.count { it.type == MessageActionType.TRACKING_CODE })
    }
}
