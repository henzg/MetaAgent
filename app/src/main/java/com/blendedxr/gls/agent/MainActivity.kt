package com.blendedxr.gls.agent

import android.app.Activity
import android.os.Bundle
import android.widget.TextView
import android.os.Build
import android.widget.Button
import android.widget.Switch
import com.blendedxr.gls.agent.capabilities.CapabilityChecker
import com.blendedxr.gls.agent.config.AgentSettings
import com.blendedxr.gls.agent.debugging.WirelessDebugging
import com.blendedxr.gls.agent.service.AgentService

class MainActivity : Activity() {

    private lateinit var checker: CapabilityChecker
    private lateinit var statusText: TextView
    private lateinit var settings: AgentSettings
    private lateinit var debuggingSwitch: Switch

    private fun refresh() {
        val capabilities = checker.checkAll()

        statusText.text = capabilities.joinToString("\n") { capability ->
            val mark = if (capability.ok) "Y" else "N"
            "$mark ${capability.name}: ${capability.detail}"
        }

        debuggingSwitch.isChecked = settings.keepWirelessDebugging
        debuggingSwitch.isEnabled = WirelessDebugging.canChange(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_main)
        findViewById<Button>(R.id.refresh_button).setOnClickListener{refresh()}

        checker = CapabilityChecker(context = this)
        statusText = findViewById<TextView>(R.id.status_text)

        settings = AgentSettings(this)
        debuggingSwitch = findViewById(R.id.wireless_debugging_switch)
        debuggingSwitch.setOnCheckedChangeListener { _, checked ->
            settings.keepWirelessDebugging = checked
        }

        AgentService.start(this)
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }
}