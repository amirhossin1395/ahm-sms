package com.ahm.sms.store

import org.junit.Assert.assertEquals
import org.junit.Test

class MyketReviewLauncherTest {
    @Test
    fun reviewLinkTargetsThisApplicationInMyket() {
        assertEquals("com.ahm.sms.pro", MyketReviewLauncher.APP_PACKAGE)
        assertEquals("myket://comment?id=com.ahm.sms.pro", MyketReviewLauncher.REVIEW_URI)
        assertEquals("ir.mservices.market", MyketReviewLauncher.MYKET_MARKET_PACKAGE)
    }

    @Test
    fun webFallbackOpensThisApplicationsListing() {
        assertEquals("https://myket.ir/app/com.ahm.sms.pro", MyketReviewLauncher.LISTING_URI)
    }
}
