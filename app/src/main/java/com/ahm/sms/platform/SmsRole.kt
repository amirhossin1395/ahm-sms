package com.ahm.sms.platform

import android.app.Activity
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.os.Build

object SmsRole {
    fun isDefault(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
        val manager = context.getSystemService(RoleManager::class.java)
        return manager?.isRoleHeld(RoleManager.ROLE_SMS) == true
    }

    fun requestIntent(context: Context): Intent? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        val manager = context.getSystemService(RoleManager::class.java) ?: return null
        if (!manager.isRoleAvailable(RoleManager.ROLE_SMS) ||
            manager.isRoleHeld(RoleManager.ROLE_SMS)
        ) return null
        return manager.createRequestRoleIntent(RoleManager.ROLE_SMS)
    }
}
