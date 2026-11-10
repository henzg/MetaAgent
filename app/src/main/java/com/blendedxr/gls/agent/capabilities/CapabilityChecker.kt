package com.blendedxr.gls.agent.capabilities

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Context
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.view.accessibility.AccessibilityManager
import com.blendedxr.gls.agent.BuildConfig
import com.blendedxr.gls.agent.accessibility.AgentAccessibilityService
import com.blendedxr.gls.agent.admin.AdminReceiver
import com.blendedxr.gls.agent.debugging.WirelessDebugging

class CapabilityChecker(private val context: Context) {
    // member variables
    private val policyManager = context.getSystemService(DevicePolicyManager::class.java)
    private val accessibilityManager = context.getSystemService(AccessibilityManager::class.java)
    private val adminComponent = ComponentName(context, AdminReceiver::class.java)

    fun checkAll(): List<Capability> = listOf(checkDeviceAdmin(), checkAccessibility(),
        checkSecureSettings())

    // helper functs to populate checkAll
    private fun checkDeviceAdmin(): Capability {
        val isAdmin = policyManager.isAdminActive(adminComponent)
        val deviceAdminName = "Admin Priv"
        val deviceAdminDetail = if(isAdmin) "${BuildConfig.AGENT_NAME} is and Admin" else "${BuildConfig.AGENT_NAME} is not an Admin."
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
        val accessibilityName = "Security Clearance"
        val accessibilityDetail = if(isAccessibilityEnabled) "Accessibility Enabled" else "Accessibility Disabled"

        return Capability(name = accessibilityName, ok = isAccessibilityEnabled, detail = accessibilityDetail)
    }

    private fun checkSecureSettings(): Capability {
        val canChange = WirelessDebugging.canChange(context)
        val state = if (WirelessDebugging.isOn(context)) "on" else "off"
        val detail = if (canChange) "Can manage wireless debugging (currently $state"
                     else "Missing WRITE_SECURE_SETTINGS grant (wireless debugging $state)"

        return Capability(name = "Secure Settings", ok = canChange, detail = detail)

    }

}