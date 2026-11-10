package com.blendedxr.gls.agent.debugging

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.util.Log
import com.blendedxr.gls.agent.BuildConfig

object WirelessDebugging {
    private const val TAG = "${BuildConfig.AGENT_NAME}:WirelessDebugger"
    private const val SETTING = "adb_wifi_enabled"

    fun isOn(context: Context): Boolean {
        return Settings.Global.getInt(context.contentResolver, SETTING, 0) == 1
    }

    fun canChange(context: Context): Boolean {
        return context.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED
    }

    fun set(context: Context, on: Boolean): Boolean {
        try {
            return Settings.Global.putInt(context.contentResolver, SETTING, if (on) 1 else 0)
        } catch (e: SecurityException) {
            Log.w(TAG, "Can't set wireless debugging to $on: WRITE_SECURE_SETTINGS not granted")
            return false
        }
    }

    fun uri(): Uri {
        return Settings.Global.getUriFor(SETTING)
    }

}