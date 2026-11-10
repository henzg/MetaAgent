package com.blendedxr.gls.agent

import android.app.Activity
import android.content.res.ColorStateList
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import com.blendedxr.gls.agent.capabilities.Capability
import com.blendedxr.gls.agent.capabilities.CapabilityChecker
import com.blendedxr.gls.agent.config.AgentSettings
import com.blendedxr.gls.agent.debugging.WirelessDebugging
import com.blendedxr.gls.agent.service.AgentService

class MainActivity : Activity() {

    private lateinit var checker: CapabilityChecker
    private lateinit var settings: AgentSettings
    private lateinit var capabilityList: LinearLayout
    private lateinit var deviceInfo: TextView
    private lateinit var debuggingSwitch: Switch

    private val handler = Handler(Looper.getMainLooper())
    private val autoRefresh = object : Runnable {
        override fun run() {
            refresh()
            handler.postDelayed(this, REFRESH_INTERVAL_MS)
        }
    }

    private fun refresh() {
        showCapabilities(checker.checkAll())

        deviceInfo.text = if (settings.isConfigured) {
            getString(R.string.device_info, settings.deviceName ?: settings.deviceId, settings.deviceId)
        } else {
            getString(R.string.device_not_configured)
        }

        debuggingSwitch.isChecked = settings.keepWirelessDebugging
        debuggingSwitch.isEnabled = WirelessDebugging.canChange(this)
    }

    private fun showCapabilities(capabilities: List<Capability>) {
        capabilityList.removeAllViews()

        for (capability in capabilities) {
            val row = layoutInflater.inflate(R.layout.item_capability, capabilityList, false)
            val color = getColor(if (capability.ok) R.color.bxp_success else R.color.bxp_error)

            row.findViewById<View>(R.id.status_dot).backgroundTintList = ColorStateList.valueOf(color)
            row.findViewById<TextView>(R.id.capability_name).text = capability.name
            row.findViewById<TextView>(R.id.capability_detail).text = capability.detail
            capabilityList.addView(row)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_main)
        findViewById<Button>(R.id.refresh_button).setOnClickListener { refresh() }

        checker = CapabilityChecker(context = this)
        settings = AgentSettings(this)
        capabilityList = findViewById(R.id.capability_list)
        deviceInfo = findViewById(R.id.device_info)

        findViewById<TextView>(R.id.agent_name).text = BuildConfig.AGENT_NAME
        findViewById<TextView>(R.id.version_text).text = getString(R.string.version, BuildConfig.VERSION_NAME)

        debuggingSwitch = findViewById(R.id.wireless_debugging_switch)
        debuggingSwitch.setOnCheckedChangeListener { _, checked ->
            settings.keepWirelessDebugging = checked
        }

        AgentService.start(this)
    }

    override fun onResume() {
        super.onResume()
        handler.post(autoRefresh)
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(autoRefresh)
    }

    companion object {
        private const val REFRESH_INTERVAL_MS = 3_000L
    }
}
