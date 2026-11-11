package com.blendedxr.gls.agent.capabilities

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Context
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.view.accessibility.AccessibilityManager
import com.blendedxr.gls.agent.BuildConfig
import com.blendedxr.gls.agent.accessibility.AgentAccessibilityService
import com.blendedxr.gls.agent.admin.AdminReceiver
import com.blendedxr.gls.agent.config.AgentSettings
import com.blendedxr.gls.agent.debugging.WirelessDebugging
import com.blendedxr.gls.agent.doubletap.DoubleTap
import com.blendedxr.gls.agent.hub.HubStatus

class CapabilityChecker(private val context: Context) {
    // member variables
    private val policyManager = context.getSystemService(DevicePolicyManager::class.java)
    private val accessibilityManager = context.getSystemService(AccessibilityManager::class.java)
    private val adminComponent = ComponentName(context, AdminReceiver::class.java)

    fun checkAll(): List<Capability> = listOf(checkHub(), checkAccessibility(), checkDeviceAdmin(),
        checkSecureSettings(), checkDoubleTap())

    // helper functs to populate checkAll
    private fun checkHub(): Capability {
        val hubUrl = AgentSettings(context).hubUrl
        val isConnected = HubStatus.connected
        val hubDetail = when {
            hubUrl.isNullOrBlank() -> "Not configured"
            isConnected -> "Connected to $hubUrl"
            else -> "Connecting to $hubUrl"
        }

        return Capability(name = "Hub", ok = isConnected, detail = hubDetail)
    }

    private fun checkDeviceAdmin(): Capability {
        val isAdmin = policyManager.isAdminActive(adminComponent)
        val deviceAdminName = "Device Admin"
        val deviceAdminDetail = if(isAdmin) "${BuildConfig.AGENT_NAME} is an admin" else "Not an admin (optional)"
        return Capability(name = deviceAdminName, ok = isAdmin, detail = deviceAdminDetail)
    }

    private fun checkAccessibility(): Capability {
        val enabledServices = accessibilityManager.getEnabledAccessibilityServiceList(
            AccessibilityServiceInfo.FEEDBACK_ALL_MASK
        )
        val serviceComponent = ComponentName(context, AgentAccessibilityService::class.java)
        val isAccessibilityEnabled = enabledServices.any { info ->
            ComponentName(info.resolveInfo.serviceInfo.packageName, info.resolveInfo.serviceInfo.name) ==
                    serviceComponent
        }
        val accessibilityName = "Accessibility"
        val accessibilityDetail = if(isAccessibilityEnabled) "Enabled" else "Disabled"

        return Capability(name = accessibilityName, ok = isAccessibilityEnabled, detail = accessibilityDetail)
    }

    private fun checkSecureSettings(): Capability {
        val canChange = WirelessDebugging.canChange(context)
        val state = if (WirelessDebugging.isOn(context)) "on" else "off"
        val detail = if (canChange) "Granted, wireless debugging $state"
                     else "Not granted, wireless debugging $state"

        return Capability(name = "Secure Settings", ok = canChange, detail = detail)
    }
    private fun checkDoubleTap(): Capability {
        val offBoot = AgentSettings(context).doubleTapOffBoot
        val isOff = offBoot != -1 && offBoot == DoubleTap.currentBoot(context)
        val wasUndone = offBoot != -1 && !isOff

        val doubleTapName = "Double Tap"
        val doubleTapDetail = when {
            isOff -> "Off, turned off by the MDM"
            wasUndone -> "On, a reboot undid it. Waiting for the MDM"
            else -> "On, not turned off for this headset"
        }

        return Capability(name = doubleTapName, ok = !wasUndone, detail = doubleTapDetail)
    }

}