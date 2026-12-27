package com.ahm.sms.store

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri

/**
 * Opens AHM SMS Pro's Myket review screen when the Myket app is installed.
 * If the native review route is unavailable, opens the public listing page.
 */
object MyketReviewLauncher {
    const val APP_PACKAGE = "com.ahm.sms.pro"
    const val MYKET_MARKET_PACKAGE = "ir.mservices.market"
    const val REVIEW_URI = "myket://comment?id=$APP_PACKAGE"
    const val LISTING_URI = "https://myket.ir/app/$APP_PACKAGE"

    fun open(context: Context) {
        val reviewIntent = Intent(Intent.ACTION_VIEW, Uri.parse(REVIEW_URI)).apply {
            setPackage(MYKET_MARKET_PACKAGE)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(reviewIntent)
        } catch (_: ActivityNotFoundException) {
            val listingIntent = Intent(Intent.ACTION_VIEW, Uri.parse(LISTING_URI)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(listingIntent)
            } catch (_: ActivityNotFoundException) {
                // No compatible store or browser is installed. Keep the app usable.
            }
        }
    }
}
