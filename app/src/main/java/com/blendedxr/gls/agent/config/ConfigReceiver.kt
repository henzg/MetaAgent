package com.blendedxr.gls.agent.config

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.blendedxr.gls.agent.BuildConfig
import com.blendedxr.gls.agent.accessibility.AgentAccessibilityService
import com.blendedxr.gls.agent.debugging.WirelessDebugging
import com.blendedxr.gls.agent.doubletap.DoubleTap
import com.blendedxr.gls.agent.hub.HubStatus

class ConfigReceiver: BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_CONFIGURE -> configure(context, intent)
            ACTION_STATUS -> reportStatus(context)
        }
        resultCode = Activity.RESULT_OK
    }

    private fun configure(context: Context, intent: Intent) {
        val settings = AgentSettings(context)

        intent.getStringExtra(AgentSettings.KEY_HUB_URL)?.let {
            settings.hubUrl = it
        }
        intent.getStringExtra(AgentSettings.KEY_DEVICE_ID)?.let {
            settings.deviceId = it
        }
        intent.getStringExtra(AgentSettings.KEY_DEVICE_NAME)?.let {
            settings.deviceName = it
        }
        intent.getStringExtra(AgentSettings.KEY_AUTO_LAUNCH_PACKAGE)?.let{
            settings.autoLaunchPackage = it
        }

        if (intent.hasExtra(AgentSettings.KEY_KEEP_WIRELESS_DEBUGGING)) {
            settings.keepWirelessDebugging = intent.getBooleanExtra(AgentSettings.KEY_KEEP_WIRELESS_DEBUGGING, false)
        }

        if (intent.hasExtra(AgentSettings.KEY_DOUBLE_TAP_OFF)) {
            settings.doubleTapOffBoot = if (intent.getBooleanExtra(AgentSettings.KEY_DOUBLE_TAP_OFF, false)) {
                DoubleTap.currentBoot(context)
            }
            else -1
        }

        Log.i(TAG, "Configured: hub=${settings.hubUrl}|id=${settings.deviceId}|" +
                "name=${settings.deviceName}|waitingroom=${settings.autoLaunchPackage}|" +
                "keepWifiDebug=${settings.keepWirelessDebugging}|doubletapOffBoot=${settings.doubleTapOffBoot}")
    }

    private fun reportStatus(context: Context) {
        val hub = if (HubStatus.connected) 1 else 0
        val accessibility = if (AgentAccessibilityService.instance != null)
            1 else 0
        val wifiDebug = if (WirelessDebugging.isOn(context)) 1 else 0
        val wifiDebugKeep = if (AgentSettings(context).keepWirelessDebugging) 1 else 0
        val secureSettings = if (WirelessDebugging.canChange(context)) 1 else 0
        val doubleTapOff = if (DoubleTap.isOff(context, AgentSettings(context))) 1 else 0

        // MDMs check-in step search for this
        resultData = "hub=$hub accessibility=$accessibility wifiDebug=$wifiDebug" +
                " wifiDebugKeep=$wifiDebugKeep secureSettings=$secureSettings" +
                " doubleTapOff=$doubleTapOff"
    }
    companion object {
        private const val TAG = "${BuildConfig.AGENT_NAME}:ConfigReceiver"
        const val ACTION_CONFIGURE = "com.blendedxr.gls.agent.CONFIGURE"
        const val ACTION_STATUS = "com.blendedxr.gls.agent.STATUS"
    }


}